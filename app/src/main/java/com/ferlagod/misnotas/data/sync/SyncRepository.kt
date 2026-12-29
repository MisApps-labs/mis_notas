// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.data.sync

import android.content.Context
import androidx.annotation.StringRes
import com.ferlagod.misnotas.R
import com.ferlagod.misnotas.util.LanguageManager
import android.util.Base64
import android.util.Log
import androidx.room.withTransaction
import com.ferlagod.misnotas.data.attachment.AttachmentStore
import com.ferlagod.misnotas.data.backup.BackupManager
import com.ferlagod.misnotas.data.local.AppDatabase
import com.ferlagod.misnotas.data.local.entity.AttachmentEntity
import com.ferlagod.misnotas.data.local.entity.FolderEntity
import com.ferlagod.misnotas.data.local.entity.NoteEntity
import com.ferlagod.misnotas.data.local.entity.NoteRevisionEntity
import com.ferlagod.misnotas.data.local.entity.NoteSyncBaseEntity
import com.ferlagod.misnotas.data.local.entity.RemoteRevEntity
import com.ferlagod.misnotas.data.local.entity.RemoteTombstoneEntity
import com.ferlagod.misnotas.data.local.model.NoteContentParser
import com.ferlagod.misnotas.data.local.model.SyncStatus
import com.ferlagod.misnotas.data.local.pref.AuthPreferences
import com.ferlagod.misnotas.data.local.pref.NextcloudCredentials
import com.ferlagod.misnotas.data.remote.http.HttpClientProvider
import com.ferlagod.misnotas.data.remote.webdav.ConnectionDiagnostics
import com.ferlagod.misnotas.data.remote.webdav.RemoteFileMeta
import com.ferlagod.misnotas.data.remote.webdav.WebDavAuthException
import com.ferlagod.misnotas.data.remote.webdav.WebDavClient
import com.ferlagod.misnotas.data.remote.webdav.WebDavException
import com.ferlagod.misnotas.data.remote.webdav.WebDavPreconditionFailedException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.GeneralSecurityException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import com.ferlagod.misnotas.security.Keyring
import javax.net.ssl.SSLException

enum class SyncStage(@StringRes val labelRes: Int) {
    CONNECTING(R.string.sync_stage_connecting),
    DOWNLOADING(R.string.sync_stage_downloading),
    UPLOADING(R.string.sync_stage_uploading)
}

sealed interface SyncState {
    data object Idle : SyncState
    data class Syncing(val stage: SyncStage = SyncStage.CONNECTING) : SyncState
    /**
     * @param warnings ficheros remotos que no se pudieron leer.
     * @param protectedNotes notas que el servidor quería retirar en bloque y se han conservado
     *   (ver [SyncMerger.isMassRemoval]).
     */
    data class Success(
        val timestamp: Long = System.currentTimeMillis(),
        val warnings: Int = 0,
        val protectedNotes: Int = 0,
        /** Ficheros que el servidor devolvió en una versión anterior a la conocida (bóveda v3). */
        val rollbacks: Int = 0
    ) : SyncState
    data class Error(val message: String, val cause: Throwable? = null) : SyncState
}

/**
 * Sincronización bidireccional local-first con Nextcloud (WebDAV) y cifrado E2EE.
 *
 * Cada ronda:
 * 1. Comprueba credenciales y que la clave local coincide con `keyinfo.json`.
 * 2. Lista los ficheros remotos con sus ETags.
 * 3. Descarga lo que cambió en remoto y lo fusiona (ver [SyncMerger]).
 * 4. Sube adjuntos, carpetas y notas pendientes usando If-Match / If-None-Match.
 *
 * Las transferencias van en paralelo (ver [forEachParallel]), pero lo descargado se fusiona de uno
 * en uno y las fases mantienen su orden: primero se baja y se fusiona todo, y después se suben
 * carpetas, adjuntos y notas.
 *
 * Es un singleton para que la app y el WorkManager compartan el mismo cerrojo.
 */
class SyncRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    private val folderDao = database.folderDao()
    private val noteDao = database.noteDao()
    private val attachmentDao = database.attachmentDao()
    private val tombstoneDao = database.remoteTombstoneDao()
    private val historyDao = database.noteHistoryDao()
    private val revDao = database.remoteRevDao()
    private val attachmentStore = AttachmentStore(appContext)

    val authPreferences = AuthPreferences.getInstance(appContext)
    val vault = VaultManager(authPreferences)

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val syncMutex = Mutex()

    @Volatile
    private var rerunRequested = false
    private val warnings = AtomicInteger()
    private var protectedNotes = 0
    private var rollbacks = 0
    /** `rev` más alto conocido de cada fichero (bóveda v3), cargado al empezar cada ronda. */
    private val knownRevs = ConcurrentHashMap<String, Long>()
    @Volatile
    private var revsDirty = false

    companion object {
        private const val TAG = "SyncRepository"
        const val FOLDER_PREFIX = "folder_"
        const val NOTE_PREFIX = "note_"
        const val ATTACHMENT_PREFIX = "att_"
        const val JSON_EXT = ".json"
        const val BIN_EXT = ".bin"
        private const val MAX_ROUNDS = 3
        private const val ORPHAN_ATTACHMENT_GRACE_MS = 24L * 60 * 60 * 1000

        @Volatile
        private var INSTANCE: SyncRepository? = null

        fun getInstance(context: Context): SyncRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SyncRepository(context).also { INSTANCE = it }
            }

        /** Pruebas: olvida la instancia (y la base de datos) para empezar de cero. */
        @androidx.annotation.VisibleForTesting
        fun resetForTesting() {
            synchronized(this) { INSTANCE = null }
            AppDatabase.resetForTesting()
        }

        private fun noteFile(id: String) = "$NOTE_PREFIX$id$JSON_EXT"
        private fun folderFile(id: String) = "$FOLDER_PREFIX$id$JSON_EXT"
        private fun attachmentFile(id: String) = "$ATTACHMENT_PREFIX$id$BIN_EXT"

    }

    /** Traduce excepciones técnicas a mensajes comprensibles en el idioma de la app. */
    fun friendlyMessage(e: Throwable): String {
        val res = LanguageManager.localizedContext(appContext)
        return when (e) {
            is WrongMasterPasswordException -> res.getString(
                when (e.reason) {
                    WrongMasterPasswordException.Reason.WRONG -> R.string.err_wrong_master
                    WrongMasterPasswordException.Reason.MISMATCH_EXISTING -> R.string.err_master_mismatch_existing
                    WrongMasterPasswordException.Reason.CHANGED_ON_SERVER -> R.string.err_master_changed
                    WrongMasterPasswordException.Reason.VAULT_UPGRADED -> R.string.err_vault_upgraded
                    WrongMasterPasswordException.Reason.BAD_RECOVERY_KEY -> R.string.err_bad_recovery
                }
            )
            is VaultException -> res.getString(
                when (e.reason) {
                    VaultException.Reason.LEGACY_NO_SALT -> R.string.err_legacy_no_salt
                    VaultException.Reason.NO_LOCAL_DATA -> R.string.err_no_local_vault
                    VaultException.Reason.KEYINFO_MISSING -> R.string.err_keyinfo_missing
                    VaultException.Reason.KEYINFO_DOWNGRADED -> R.string.err_keyinfo_downgraded
                    VaultException.Reason.ALREADY_V3 -> R.string.err_already_v3
                    VaultException.Reason.NOT_V3 -> R.string.err_not_v3
                    VaultException.Reason.CONCURRENT_CHANGE -> R.string.err_vault_concurrent
                }
            )
            is PlainModeException -> res.getString(R.string.err_plain_vault_folder)
            is WebDavAuthException -> res.getString(R.string.err_auth)
            is UnknownHostException -> res.getString(R.string.err_unknown_host)
            is SocketTimeoutException -> res.getString(R.string.err_timeout)
            is SSLException -> res.getString(
                when (ConnectionDiagnostics.networkIssue(e)) {
                    ConnectionDiagnostics.Issue.CERT_UNTRUSTED -> R.string.err_ssl_untrusted
                    ConnectionDiagnostics.Issue.CERT_HOSTNAME -> R.string.err_ssl_hostname
                    else -> R.string.err_ssl
                }
            )
            is IllegalArgumentException -> if (e.message?.contains("HTTP", ignoreCase = true) == true) {
                res.getString(R.string.err_https_required)
            } else {
                e.localizedMessage ?: res.getString(R.string.err_unknown)
            }
            is WebDavException ->
                if (e.reason == WebDavException.Reason.PATH_NOT_FOUND) res.getString(R.string.err_path_not_found)
                else res.getString(R.string.err_server, e.code)
            is java.io.IOException -> res.getString(
                R.string.err_network,
                e.localizedMessage ?: res.getString(R.string.err_no_connection)
            )
            else -> e.localizedMessage ?: res.getString(R.string.err_unknown)
        }
    }

    fun resetSyncState() {
        _syncState.value = SyncState.Idle
    }

    fun createClient(credentials: NextcloudCredentials): WebDavClient = WebDavClient(
        baseUrl = authPreferences.buildWebDavRootUrl(credentials),
        username = credentials.username,
        appPassword = credentials.appPassword,
        okHttpClient = HttpClientProvider.get(appContext)
    )

    // ==================================================================
    // Conexión de cuenta
    // ==================================================================

    /**
     * Conecta una cuenta: valida credenciales, desbloquea o crea la bóveda y prepara los datos
     * locales para subirse completos en la primera sincronización.
     *
     * Antes de tocar nada guarda una copia ZIP de las notas (ver [BackupManager.exportSafetyCopy]).
     * El estado local se prepara antes de guardar las credenciales y con el cerrojo de la
     * sincronización tomado, para que ninguna ronda pueda ver la cuenta nueva con el estado viejo.
     */
    suspend fun connectAccount(credentials: NextcloudCredentials, masterPassword: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val client = createClient(credentials)
                client.ensureRootFolder()
                if (!credentials.encrypted) return@withContext connectPlain(client, credentials)
                val (ring, _) = vault.unlockRemote(client, masterPassword)

                try {
                    val untitled = LanguageManager.localizedContext(appContext).getString(R.string.untitled)
                    BackupManager(appContext).exportSafetyCopy(untitled)
                } catch (e: Exception) {
                    // La copia es una red de seguridad; si falla, la sincronización sigue protegida
                    // por las reglas de fusión y el freno de borrados masivos.
                    Log.w(TAG, "No se pudo guardar la copia previa a la sincronización", e)
                }

                syncMutex.withLock {
                    // Puede ser otra cuenta u otra bóveda: se olvida el estado remoto previo.
                    database.withTransaction {
                        noteDao.resetSyncMetadata()
                        folderDao.resetSyncMetadata()
                        attachmentDao.markAllPendingUpload()
                        tombstoneDao.clear()
                        historyDao.clearBases()
                        revDao.clear()
                    }
                    authPreferences.setManifestSeq(0)
                    authPreferences.saveCredentials(credentials)
                    authPreferences.saveKeyring(ring)
                }
                Result.success(Unit)
            } catch (e: Exception) {
                Log.w(TAG, "connectAccount", e)
                Result.failure(Exception(friendlyMessage(e), e))
            }
        }

    /** Modo sin cifrar: no hay bóveda. Nunca se usa una carpeta que ya tenga notas cifradas. */
    private suspend fun connectPlain(client: WebDavClient, credentials: NextcloudCredentials): Result<Unit> {
        if (client.downloadOrNull(KeyInfo.FILE_NAME) != null) throw PlainModeException()
        try {
            val untitled = LanguageManager.localizedContext(appContext).getString(R.string.untitled)
            BackupManager(appContext).exportSafetyCopy(untitled)
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo guardar la copia previa a la sincronización", e)
        }
        syncMutex.withLock {
            database.withTransaction {
                noteDao.resetSyncMetadata()
                folderDao.resetSyncMetadata()
                tombstoneDao.clear()
                historyDao.clearBases()
                revDao.clear()
                database.plainFileDao().clear()
            }
            authPreferences.clearDerivedKey()
            authPreferences.clearVaultParams()
            authPreferences.saveCredentials(credentials)
        }
        return Result.success(Unit)
    }

    /** La carpeta elegida para el modo sin cifrar ya contiene una bóveda cifrada. */
    class PlainModeException : Exception("Folder contains an encrypted vault")

    /**
     * Desbloqueo con el servidor (si hay conexión): así se recoge una bóveda que otro
     * dispositivo haya actualizado a v3. Sin conexión se usa la copia local.
     */
    suspend fun unlock(masterPassword: String): Keyring = withContext(Dispatchers.IO) {
        val credentials = authPreferences.getCredentials()
        if (credentials != null) {
            try {
                return@withContext vault.unlockRemote(createClient(credentials), masterPassword).first
            } catch (e: java.io.IOException) {
                if (e is WebDavAuthException) throw e
                Log.w(TAG, "Sin conexión: desbloqueo local", e)
            }
        }
        vault.unlockLocal(masterPassword)
    }

    /** Ejecuta una operación de la bóveda con el cerrojo de la sincronización tomado. */
    suspend fun <T> withVault(block: suspend (WebDavClient, Keyring) -> T): T = withContext(Dispatchers.IO) {
        val credentials = authPreferences.getCredentials() ?: throw VaultException(VaultException.Reason.NO_LOCAL_DATA)
        syncMutex.withLock {
            val ring = authPreferences.getKeyring() ?: throw VaultException(VaultException.Reason.NO_LOCAL_DATA)
            block(createClient(credentials), ring)
        }
    }

    // ==================================================================
    // Sincronización
    // ==================================================================

    suspend fun synchronize(): Result<Unit> = withContext(Dispatchers.IO) {
        val credentials = authPreferences.getCredentials()
        if (credentials != null && !credentials.encrypted) return@withContext synchronizePlain(credentials)
        val ring = authPreferences.getKeyring()
        if (credentials == null || ring == null) {
            _syncState.value = SyncState.Idle
            return@withContext Result.success(Unit)
        }

        if (!syncMutex.tryLock()) {
            rerunRequested = true
            return@withContext Result.success(Unit)
        }

        try {
            val client = createClient(credentials)
            warnings.set(0)
            protectedNotes = 0
            rollbacks = 0
            var rounds = 0
            do {
                rerunRequested = false
                runRound(client, ring)
                rounds++
            } while (rerunRequested && rounds < MAX_ROUNDS)

            val now = System.currentTimeMillis()
            authPreferences.setLastSync(now)
            _syncState.value = SyncState.Success(now, warnings.get(), protectedNotes, rollbacks)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "synchronize", e)
            _syncState.value = SyncState.Error(friendlyMessage(e), e)
            Result.failure(e)
        } finally {
            syncMutex.unlock()
        }
    }

    private suspend fun synchronizePlain(credentials: NextcloudCredentials): Result<Unit> {
        if (!syncMutex.tryLock()) {
            rerunRequested = true
            return Result.success(Unit)
        }
        try {
            val res = LanguageManager.localizedContext(appContext)
            val engine = PlainSync(database, attachmentStore, res.getString(R.string.conflict_suffix), res.getString(R.string.untitled))
            val client = createClient(credentials)
            var total = PlainSync.Result(false, 0, 0)
            var rounds = 0
            do {
                rerunRequested = false
                _syncState.value = SyncState.Syncing(SyncStage.DOWNLOADING)
                val r = engine.round(client)
                total = PlainSync.Result(r.rerun, total.warnings + r.warnings, total.protectedNotes + r.protectedNotes)
                rounds++
            } while ((r.rerun || rerunRequested) && rounds < MAX_ROUNDS)
            historyDao.deleteOrphanBases()
            val now = System.currentTimeMillis()
            authPreferences.setLastSync(now)
            _syncState.value = SyncState.Success(now, total.warnings, total.protectedNotes)
            return Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "synchronizePlain", e)
            _syncState.value = SyncState.Error(friendlyMessage(e), e)
            return Result.failure(e)
        } finally {
            syncMutex.unlock()
        }
    }

    private val reencrypting: Boolean get() = authPreferences.isReencryptPending()

    /**
     * Tras actualizar la bóveda a v3 o rotar la clave: vuelve a subir todas las notas, carpetas y
     * adjuntos con la clave actual (así en el servidor no queda nada cifrado con la anterior).
     */
    suspend fun reencryptAll() {
        database.withTransaction {
            noteDao.markAllForReupload()
            folderDao.markAllForReupload()
            attachmentDao.markAllPendingUpload()
        }
        authPreferences.setReencryptPending(true)
    }

    private suspend fun runRound(client: WebDavClient, ring: Keyring) {
        _syncState.value = SyncState.Syncing(SyncStage.CONNECTING)
        // El listado y la clave se piden a la vez; el listado crea la carpeta si no existe.
        val (listing, keyInfo) = coroutineScope {
            val key = async { vault.downloadKeyInfo(client) }
            client.listOrCreateRoot() to key.await()
        }
        val (current, restored) = vault.verifyRemoteKey(client, ring, keyInfo)
        @Suppress("NAME_SHADOWING") val ring = current
        if (restored) {
            // La bóveda se ha restaurado en una carpeta vacía o incompleta: se vuelve a subir
            // todo lo que tiene este dispositivo, sin interpretar lo que falta como borrados.
            database.withTransaction {
                noteDao.resetSyncMetadata()
                folderDao.resetSyncMetadata()
                attachmentDao.markAllPendingUpload()
                tombstoneDao.clear()
                historyDao.clearBases()
            }
        }

        val remote = (if (restored) client.listRemoteFiles() else listing).associateBy { it.name }
        if (ring.isV3) readManifest(client, ring, remote[Manifest.FILE_NAME])

        _syncState.value = SyncState.Syncing(SyncStage.DOWNLOADING)
        pullFolders(client, ring, remote)
        pullNotes(client, ring, remote)
        migrateLegacyImages()
        downloadMissingAttachments(client, ring, remote)

        _syncState.value = SyncState.Syncing(SyncStage.UPLOADING)
        pushFolders(client, ring, remote)
        pushAttachments(client, ring)
        pushNotes(client, ring, remote)

        if (reencrypting && !rerunRequested && warnings.get() == 0) {
            authPreferences.setReencryptPending(false)
        }
        if (ring.isV3) writeManifest(client, ring, remote[Manifest.FILE_NAME])
        cleanupOrphanAttachments(client, remote)
        historyDao.deleteOrphanBases()
        tombstoneDao.getAll().filter { it.fileName !in remote }.forEach { tombstoneDao.delete(it.fileName) }
    }

    // ------------------------------------------------------------------
    // Protección contra vueltas atrás (v3)
    // ------------------------------------------------------------------

    private suspend fun readManifest(client: WebDavClient, ring: Keyring, meta: RemoteFileMeta?) {
        knownRevs.clear()
        revDao.getAll().forEach { knownRevs[it.fileName] = it.rev }
        revsDirty = false
        if (meta == null) {
            // Sin manifiesto (bóveda recién actualizada) o borrado: se crea con lo que se sabe.
            revsDirty = true
            return
        }
        val manifest = downloadRecord(Manifest.FILE_NAME) { Manifest.decode(client.downloadText(Manifest.FILE_NAME), ring) } ?: return
        if (manifest.seq < authPreferences.getManifestSeq()) {
            Log.w(TAG, "El servidor devuelve un manifiesto anterior (${manifest.seq} < ${authPreferences.getManifestSeq()})")
            rollbacks++
            revsDirty = true
        } else {
            authPreferences.setManifestSeq(manifest.seq)
        }
        for ((name, rev) in manifest.revs) {
            if (rev > (knownRevs[name] ?: 0L)) knownRevs[name] = rev
        }
        if (manifest.revs.keys != knownRevs.keys || knownRevs.any { (k, v) -> manifest.revs[k] != v }) revsDirty = true
        saveRevs()
    }

    private suspend fun saveRevs() {
        revDao.upsertAll(knownRevs.map { RemoteRevEntity(it.key, it.value) })
    }

    /**
     * true si [rev] (de un fichero v3) es anterior al último conocido: el servidor está
     * devolviendo una versión vieja. Los ficheros v2 (rev 0) que aún no se han reescrito no cuentan.
     */
    private fun isRollback(ring: Keyring, name: String, rev: Long): Boolean {
        if (!ring.isV3) return false
        val known = knownRevs[name] ?: return false
        if (rev < known) {
            Log.w(TAG, "Vuelta atrás en $name: rev $rev < $known")
            rollbacks++
            return true
        }
        return false
    }

    @Synchronized
    private fun seenRev(ring: Keyring, name: String, rev: Long) {
        if (!ring.isV3 || rev <= (knownRevs[name] ?: 0L)) return
        knownRevs[name] = rev
        revsDirty = true
    }

    private fun nextRev(name: String): Long = (knownRevs[name] ?: 0L) + 1

    private suspend fun writeManifest(client: WebDavClient, ring: Keyring, meta: RemoteFileMeta?) {
        saveRevs()
        if (!revsDirty) return
        val seq = authPreferences.getManifestSeq() + 1
        val body = Manifest(seq, knownRevs.toMap()).encode(ring)
        try {
            client.uploadText(Manifest.FILE_NAME, body, ifMatch = meta?.etag, ifNoneMatch = meta?.etag == null)
            authPreferences.setManifestSeq(seq)
            revsDirty = false
        } catch (_: WebDavPreconditionFailedException) {
            // Otro dispositivo lo actualizó a la vez: se combina en la siguiente ronda.
            rerunRequested = true
        }
    }

    // ------------------------------------------------------------------
    // Descarga
    // ------------------------------------------------------------------

    private fun idsWithPrefix(remote: Map<String, RemoteFileMeta>, prefix: String, ext: String) =
        remote.values.filter { it.name.startsWith(prefix) && it.name.endsWith(ext) }
            .associateBy { it.name.removePrefix(prefix).removeSuffix(ext) }

    private suspend fun pullFolders(client: WebDavClient, ring: Keyring, remote: Map<String, RemoteFileMeta>) {
        val remoteFolders = idsWithPrefix(remote, FOLDER_PREFIX, JSON_EXT)
        val knownTombstones = tombstoneDao.getAll().associate { it.fileName to it.etag }

        val localEtags = folderDao.getAll().associate { it.id to it.remoteEtag }
        val changed = remoteFolders.filter { (id, meta) ->
            if (id in localEtags) localEtags[id] == null || localEtags[id] != meta.etag
            else meta.etag == null || knownTombstones[meta.name] != meta.etag
        }

        // Se descargan varias a la vez, pero se fusionan de una en una.
        val mergeLock = Mutex()
        forEachParallel(changed.entries, PARALLEL_DOWNLOADS) { (id, meta) ->
            val record = downloadRecord(meta.name) { RemoteCodec.decodeFolder(client.downloadText(meta.name), id, ring) }
                ?: return@forEachParallel
            mergeLock.withLock { mergeFolder(ring, id, meta, record) }
        }

        for (local in folderDao.getAll()) {
            if (local.id in remoteFolders) continue
            when (SyncMerger.resolveMissingRemoteFolder(local.syncStatus, local.remoteEtag)) {
                MissingRemoteAction.DELETE_LOCAL -> deleteFolderAndDetachLocally(local.id)
                MissingRemoteAction.MARK_FOR_UPLOAD -> folderDao.updateSyncStatus(local.id, SyncStatus.PENDING_UPLOAD)
                MissingRemoteAction.FORGET_ETAG -> folderDao.setRemoteEtag(local.id, null)
                MissingRemoteAction.REUPLOAD -> {
                    Log.w(TAG, "La carpeta ${local.id} desapareció del servidor sin lápida; se vuelve a subir")
                    folderDao.setRemoteEtag(local.id, null)
                    folderDao.updateSyncStatus(local.id, SyncStatus.PENDING_UPLOAD)
                }
                MissingRemoteAction.NOTHING, MissingRemoteAction.TRASH_AND_REUPLOAD -> Unit
            }
        }
    }

    private suspend fun mergeFolder(ring: Keyring, id: String, meta: RemoteFileMeta, record: RemoteRecord<FolderEntity>) {
        val folderRev = revOf(record)
        if (isRollback(ring, meta.name, folderRev)) {
            val local = folderDao.getFolderById(id)
            // No se aplica: si la carpeta existe aquí, se vuelve a subir encima.
            if (local != null) {
                folderDao.setRemoteEtag(id, meta.etag)
                folderDao.updateSyncStatus(id, SyncStatus.PENDING_UPLOAD)
            }
            return
        }
        seenRev(ring, meta.name, folderRev)

        if (record is RemoteRecord.Tombstone) tombstoneDao.upsert(RemoteTombstoneEntity(meta.name, meta.etag))

        database.withTransaction {
            val current = folderDao.getFolderById(id)
            val action = if (record is RemoteRecord.Live && record.legacy) {
                SyncMerger.resolveLegacyFolder(current, record.entity, meta.etag)
            } else {
                SyncMerger.resolveFolder(current, record, meta.etag)
            }
            when (action) {
                is MergeAction.SaveRemote -> folderDao.upsertFolder(action.entity)
                is MergeAction.KeepLocal -> folderDao.setRemoteEtag(id, action.etag)
                is MergeAction.Reupload -> {
                    folderDao.setRemoteEtag(id, action.etag)
                    folderDao.updateSyncStatus(id, SyncStatus.PENDING_UPLOAD)
                }
                MergeAction.DeleteLocal, is MergeAction.TrashLocal -> deleteFolderAndDetachInTx(id)
                else -> Unit
            }
        }
    }

    private suspend fun deleteFolderAndDetachInTx(id: String) {
        val folder = folderDao.getFolderById(id)
        noteDao.detachFromFolder(id)
        if (folder != null) {
            folderDao.reparentChildren(id, folder.parentId)
        }
        folderDao.deletePermanently(id)
    }

    private suspend fun deleteFolderAndDetachLocally(id: String) {
        database.withTransaction { deleteFolderAndDetachInTx(id) }
    }

    private suspend fun pullNotes(client: WebDavClient, ring: Keyring, remote: Map<String, RemoteFileMeta>) {
        val remoteNotes = idsWithPrefix(remote, NOTE_PREFIX, JSON_EXT)
        val res = LanguageManager.localizedContext(appContext)
        val conflictSuffix = res.getString(R.string.conflict_suffix)
        val untitled = res.getString(R.string.untitled)
        val knownTombstones = tombstoneDao.getAll().associate { it.fileName to it.etag }

        // Retiradas de notas visibles: se aplican al final, y solo si no son un borrado en bloque.
        val pendingRemovals = mutableListOf<PendingRemoval>()

        val localEtags = noteDao.getEtags().associate { it.id to it.remoteEtag }
        val changed = remoteNotes.filter { (id, meta) ->
            if (id in localEtags) localEtags[id] == null || localEtags[id] != meta.etag
            else meta.etag == null || knownTombstones[meta.name] != meta.etag
        }

        // Se descargan varias a la vez, pero se fusionan de una en una.
        val mergeLock = Mutex()
        forEachParallel(changed.entries, PARALLEL_DOWNLOADS) { (id, meta) ->
            val record = downloadRecord(meta.name) { RemoteCodec.decodeNote(client.downloadText(meta.name), id, ring) }
                ?: return@forEachParallel
            mergeLock.withLock { mergeNote(ring, id, meta, record, pendingRemovals, conflictSuffix, untitled) }
        }

        for (local in noteDao.getAll()) {
            if (local.id in remoteNotes) continue
            when (SyncMerger.resolveMissingRemoteNote(local.syncStatus, local.remoteEtag)) {
                MissingRemoteAction.TRASH_AND_REUPLOAD ->
                    if (local.isDeleted) noteDao.trashForReupload(local.id)
                    else pendingRemovals += PendingRemoval.Missing(local.id)
                MissingRemoteAction.DELETE_LOCAL -> noteDao.deletePermanently(local.id)
                MissingRemoteAction.MARK_FOR_UPLOAD -> noteDao.updateSyncStatus(local.id, SyncStatus.PENDING_UPLOAD)
                MissingRemoteAction.FORGET_ETAG -> noteDao.setRemoteEtag(local.id, null)
                MissingRemoteAction.NOTHING, MissingRemoteAction.REUPLOAD -> Unit
            }
        }

        if (pendingRemovals.isEmpty()) return

        if (SyncMerger.isMassRemoval(pendingRemovals.size, noteDao.countLive())) {
            Log.w(TAG, "El servidor retiraría ${pendingRemovals.size} notas a la vez; se conservan y se vuelven a subir")
            database.withTransaction {
                for (removal in pendingRemovals) {
                    val current = noteDao.getNoteById(removal.id) ?: continue
                    if (current.syncStatus == SyncStatus.PENDING_DELETE) continue
                    // Con el ETag de la lápida, la subida la sobrescribe; sin fichero, se crea de nuevo.
                    val etag = (removal as? PendingRemoval.Tombstone)?.etag
                    noteDao.setRemoteEtag(removal.id, etag)
                    noteDao.updateSyncStatus(removal.id, SyncStatus.PENDING_UPLOAD)
                }
            }
            protectedNotes += pendingRemovals.size
            return
        }

        for (removal in pendingRemovals) {
            database.withTransaction {
                // Se vuelve a decidir con el estado actual: la nota pudo editarse durante la descarga.
                val current = noteDao.getNoteById(removal.id) ?: return@withTransaction
                when (removal) {
                    is PendingRemoval.Tombstone -> applyNoteAction(
                        removal.id,
                        SyncMerger.resolveNote(current, removal.record, removal.etag, { UUID.randomUUID().toString() }, conflictSuffix, untitled)
                    )
                    is PendingRemoval.Missing ->
                        if (SyncMerger.resolveMissingRemoteNote(current.syncStatus, current.remoteEtag) == MissingRemoteAction.TRASH_AND_REUPLOAD) {
                            Log.w(TAG, "La nota ${current.id} desapareció del servidor sin lápida; se mueve a la papelera")
                            noteDao.trashForReupload(current.id)
                        }
                }
            }
        }
    }

    private suspend fun mergeNote(
        ring: Keyring,
        id: String,
        meta: RemoteFileMeta,
        record: RemoteRecord<NoteEntity>,
        pendingRemovals: MutableList<PendingRemoval>,
        conflictSuffix: String,
        untitled: String
    ) {
        val noteRev = revOf(record)
        if (isRollback(ring, meta.name, noteRev)) {
            val local = noteDao.getNoteById(id)
            // No se aplica: si la nota existe aquí, se vuelve a subir encima de la versión vieja.
            if (local != null && local.syncStatus != SyncStatus.PENDING_DELETE) {
                noteDao.setRemoteEtag(id, meta.etag)
                noteDao.updateSyncStatus(id, SyncStatus.PENDING_UPLOAD)
            }
            return
        }
        seenRev(ring, meta.name, noteRev)

        if (record is RemoteRecord.Tombstone) tombstoneDao.upsert(RemoteTombstoneEntity(meta.name, meta.etag))

        database.withTransaction {
            val current = noteDao.getNoteById(id)
            if (record is RemoteRecord.Live && record.legacy) {
                // Formato v1 sin autenticar: nunca sustituye ni retira una nota local.
                applyNoteAction(
                    id,
                    SyncMerger.resolveLegacyNote(current, record.entity, meta.etag, { UUID.randomUUID().toString() }, conflictSuffix, untitled)
                )
                return@withTransaction
            }
            val base = historyDao.getBase(id)
            val action = SyncMerger.resolveNote(current, record, meta.etag, { UUID.randomUUID().toString() }, conflictSuffix, untitled, base)
            // Lo que hay ahora en el servidor es la nueva versión común para futuras fusiones.
            if (record is RemoteRecord.Live) historyDao.upsertBase(NoteSyncBaseEntity(id, record.entity.title, record.entity.content))
            if (current != null && !current.isDeleted && (action is MergeAction.DeleteLocal || action is MergeAction.TrashLocal)) {
                pendingRemovals += PendingRemoval.Tombstone(id, record, meta.etag)
            } else {
                applyNoteAction(id, action)
            }
        }
    }

    /** Nota visible que el servidor quiere retirar; se decide al final de [pullNotes]. */
    private sealed interface PendingRemoval {
        val id: String
        class Tombstone(override val id: String, val record: RemoteRecord<NoteEntity>, val etag: String?) : PendingRemoval
        class Missing(override val id: String) : PendingRemoval
    }

    private suspend fun applyNoteAction(id: String, action: MergeAction<NoteEntity>) {
        when (action) {
            is MergeAction.SaveRemote -> {
                // El texto local que se va a sustituir queda en el historial.
                noteDao.getNoteById(id)?.let { current ->
                    if (current.title != action.entity.title || current.content != action.entity.content) {
                        snapshot(current, NoteRevisionEntity.Reason.BEFORE_SYNC)
                    }
                }
                noteDao.upsertNote(action.entity)
            }
            is MergeAction.Merged -> {
                noteDao.getNoteById(id)?.let { snapshot(it, NoteRevisionEntity.Reason.BEFORE_MERGE) }
                noteDao.upsertNote(action.entity)
            }
            is MergeAction.KeepLocal -> noteDao.setRemoteEtag(id, action.etag)
            is MergeAction.Conflict -> {
                noteDao.upsertNote(action.main)
                noteDao.upsertNote(action.copy)
            }
            is MergeAction.Reupload -> {
                noteDao.setRemoteEtag(id, action.etag)
                noteDao.updateSyncStatus(id, SyncStatus.PENDING_UPLOAD)
            }
            MergeAction.DeleteLocal -> noteDao.deletePermanently(id)
            is MergeAction.TrashLocal -> noteDao.trashFromRemote(id, action.etag)
            MergeAction.Skip -> Unit
        }
    }

    /**
     * Descarga y descodifica un fichero. Un fichero corrupto o de una versión futura se omite
     * (se cuenta como aviso) en lugar de detener toda la sincronización.
     */
    private suspend fun <T> downloadRecord(name: String, block: suspend () -> T): T? = try {
        block()
    } catch (e: WebDavException) {
        if (e.code == 404) null else throw e
    } catch (e: GeneralSecurityException) {
        Log.w(TAG, "No se pudo descifrar $name", e); warnings.incrementAndGet(); null
    } catch (e: JSONException) {
        Log.w(TAG, "JSON no válido en $name", e); warnings.incrementAndGet(); null
    } catch (e: IllegalArgumentException) {
        Log.w(TAG, "Fichero no válido $name", e); warnings.incrementAndGet(); null
    }

    private suspend fun downloadMissingAttachments(
        client: WebDavClient,
        ring: Keyring,
        remote: Map<String, RemoteFileMeta>
    ) {
        val contents = noteDao.getAllLiveContents()
        val referenced = contents.flatMapTo(mutableSetOf()) { AttachmentStore.referencedIds(it) }
        // Los ficheros (no imágenes) llevan su nombre en el enlace: de ahí sale su tipo.
        val fileNames = HashMap<String, String>().apply { contents.forEach { putAll(AttachmentStore.fileNames(it)) } }
        val missing = referenced.filter { !attachmentStore.exists(it) && attachmentFile(it) in remote }
        forEachParallel(missing, PARALLEL_ATTACHMENTS) { id ->
            val name = attachmentFile(id)
            val bytes = downloadRecord(name) { RemoteCodec.decryptAttachment(client.download(name), id, ring) }
                ?: return@forEachParallel
            attachmentStore.write(id, bytes)
            attachmentDao.upsert(
                AttachmentEntity(
                    id = id,
                    mimeType = fileNames[id]?.let { AttachmentStore.mimeForName(it) }
                        ?: AttachmentStore.detectMimeType(bytes, fallback = if (id in fileNames) "application/octet-stream" else "image/webp"),
                    size = bytes.size.toLong(),
                    isUploaded = true
                )
            )
        }
    }

    // ------------------------------------------------------------------
    // Subida
    // ------------------------------------------------------------------

    private suspend fun pushFolders(client: WebDavClient, ring: Keyring, remote: Map<String, RemoteFileMeta>) {
        uploadEach(folderDao.getFoldersBySyncStatus(SyncStatus.PENDING_UPLOAD)) { folder ->
            val name = folderFile(folder.id)
            val rev = nextRev(name)
            val etag = putGuarded(client, name, RemoteCodec.encodeFolder(folder, ring, rev), folder.remoteEtag) ?: return@uploadEach
            seenRev(ring, name, rev)
            if (folderDao.markSynced(folder.id, folder.updatedAt, etag.value) == 0) {
                folderDao.setRemoteEtag(folder.id, etag.value)
            }
        }

        uploadEach(folderDao.getFoldersBySyncStatus(SyncStatus.PENDING_DELETE)) { folder ->
            val name = folderFile(folder.id)
            val knownEtag = folder.remoteEtag ?: remote[name]?.etag
            if (knownEtag == null) {
                folderDao.deletePermanently(folder.id)
                return@uploadEach
            }
            val rev = nextRev(name)
            val etag = putGuarded(client, name, RemoteCodec.encodeTombstone(RemoteCodec.TYPE_FOLDER, folder.id, folder.updatedAt, ring, rev), knownEtag)
                ?: return@uploadEach
            seenRev(ring, name, rev)
            tombstoneDao.upsert(RemoteTombstoneEntity(name, etag.value))
            folderDao.deletePermanently(folder.id)
        }
    }

    private suspend fun pushAttachments(client: WebDavClient, ring: Keyring) {
        uploadEach(attachmentDao.getPendingUpload(), PARALLEL_ATTACHMENTS) { attachment ->
            if (!attachmentStore.exists(attachment.id)) {
                attachmentDao.delete(attachment.id)
                return@uploadEach
            }
            val encrypted = RemoteCodec.encryptAttachment(attachmentStore.read(attachment.id), attachment.id, ring)
            try {
                // Al volver a cifrar (rotación de clave) se sobrescribe; si no, son inmutables.
                client.upload(attachmentFile(attachment.id), encrypted, "application/octet-stream", ifNoneMatch = !reencrypting)
            } catch (_: WebDavPreconditionFailedException) {
                // Ya existe en el servidor: los adjuntos son inmutables.
            }
            attachmentDao.markUploaded(attachment.id)
        }
    }

    private suspend fun pushNotes(client: WebDavClient, ring: Keyring, remote: Map<String, RemoteFileMeta>) {
        uploadEach(noteDao.getNotesBySyncStatus(SyncStatus.PENDING_UPLOAD)) { note ->
            val name = noteFile(note.id)
            val rev = nextRev(name)
            val etag = putGuarded(client, name, RemoteCodec.encodeNote(note, ring, rev), note.remoteEtag) ?: return@uploadEach
            seenRev(ring, name, rev)
            historyDao.upsertBase(NoteSyncBaseEntity(note.id, note.title, note.content))
            if (noteDao.markSynced(note.id, note.updatedAt, etag.value) == 0) {
                // El usuario editó la nota mientras se subía: sigue pendiente, pero con el ETag nuevo.
                noteDao.setRemoteEtag(note.id, etag.value)
            }
        }

        uploadEach(noteDao.getNotesBySyncStatus(SyncStatus.PENDING_DELETE)) { note ->
            val name = noteFile(note.id)
            val knownEtag = note.remoteEtag ?: remote[name]?.etag
            if (knownEtag == null) {
                noteDao.deletePermanently(note.id)
                return@uploadEach
            }
            val rev = nextRev(name)
            val etag = putGuarded(client, name, RemoteCodec.encodeTombstone(RemoteCodec.TYPE_NOTE, note.id, note.updatedAt, ring, rev), knownEtag)
                ?: return@uploadEach
            seenRev(ring, name, rev)
            tombstoneDao.upsert(RemoteTombstoneEntity(name, etag.value))
            noteDao.deletePermanently(note.id)
        }
    }

    private fun revOf(record: RemoteRecord<*>): Long = when (record) {
        is RemoteRecord.Live -> record.rev
        is RemoteRecord.Tombstone -> record.rev
    }

    private suspend fun snapshot(note: NoteEntity, reason: NoteRevisionEntity.Reason) {
        if (note.title.isBlank() && note.content.isBlank()) return
        historyDao.insertRevision(NoteRevisionEntity(noteId = note.id, title = note.title, content = note.content, reason = reason.key))
    }

    /**
     * Sube [items] en paralelo. Una subida empezada no se cancela a medias: si el servidor la
     * acepta hay que anotar su ETag, o la siguiente ronda la tomaría por un cambio ajeno.
     */
    private suspend fun <T> uploadEach(items: List<T>, workers: Int = PARALLEL_UPLOADS, block: suspend (T) -> Unit) =
        forEachParallel(items, workers) { item -> withContext(NonCancellable) { block(item) } }

    private class Etag(val value: String?)

    /**
     * PUT con control de concurrencia. Devuelve null si el servidor rechazó la subida porque
     * el fichero cambió (se pedirá otra ronda para fusionar primero).
     */
    private suspend fun putGuarded(client: WebDavClient, name: String, body: String, knownEtag: String?): Etag? {
        return try {
            val etag = client.uploadText(name, body, ifMatch = knownEtag, ifNoneMatch = knownEtag == null)
            Etag(etag ?: client.fetchEtag(name))
        } catch (_: WebDavPreconditionFailedException) {
            rerunRequested = true
            null
        }
    }

    // ------------------------------------------------------------------
    // Mantenimiento
    // ------------------------------------------------------------------

    /**
     * Convierte las imágenes Base64 incrustadas de la v1.0 en adjuntos independientes.
     */
    suspend fun migrateLegacyImages() = withContext(Dispatchers.IO) {
        for (note in noteDao.getNotesWithLegacyImages()) {
            val payload = NoteContentParser.parse(note.content)
            if (payload.images.isEmpty()) continue

            var text = payload.text
            for ((legacyKey, dataUri) in payload.images) {
                val base64 = dataUri.substringAfter("base64,", missingDelimiterValue = "")
                if (base64.isEmpty()) continue
                val bytes = try {
                    Base64.decode(base64, Base64.DEFAULT)
                } catch (_: IllegalArgumentException) {
                    continue
                }
                val id = UUID.randomUUID().toString()
                attachmentStore.write(id, bytes)
                attachmentDao.upsert(AttachmentEntity(id = id, mimeType = "image/webp", size = bytes.size.toLong()))
                text = text.replace("($legacyKey)", "(${AttachmentStore.reference(id)})")
            }
            noteDao.upsertNote(
                note.copy(
                    content = text,
                    updatedAt = System.currentTimeMillis(),
                    syncStatus = if (note.syncStatus == SyncStatus.PENDING_DELETE) note.syncStatus else SyncStatus.PENDING_UPLOAD
                )
            )
        }
    }

    /** Borra en local y en remoto los adjuntos que ya no usa ninguna nota (tras un periodo de gracia). */
    private suspend fun cleanupOrphanAttachments(client: WebDavClient, remote: Map<String, RemoteFileMeta>) {
        val referenced = noteDao.getAllLiveContents().flatMapTo(mutableSetOf()) { AttachmentStore.referencedIds(it) }
        val threshold = System.currentTimeMillis() - ORPHAN_ATTACHMENT_GRACE_MS
        val localIds = HashSet<String>()
        for (attachment in attachmentDao.getAll()) {
            localIds += attachment.id
            if (attachment.id !in referenced && attachment.createdAt < threshold) {
                val remoteName = attachmentFile(attachment.id)
                if (remote.containsKey(remoteName) && warnings.get() == 0) {
                    try {
                        client.delete(remoteName)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "No se pudo borrar adjunto remoto ${attachment.id}", e)
                        continue
                    }
                }
                attachmentStore.delete(attachment.id)
                attachmentDao.delete(attachment.id)
            }
        }
        if (warnings.get() == 0) {
            for (meta in remote.values) {
                if (!meta.name.startsWith(ATTACHMENT_PREFIX) || !meta.name.endsWith(BIN_EXT)) continue
                val id = meta.name.removePrefix(ATTACHMENT_PREFIX).removeSuffix(BIN_EXT)
                if (id !in referenced && id !in localIds && meta.lastModified in 1 until threshold) {
                    try {
                        client.delete(meta.name)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "No se pudo borrar adjunto remoto huérfano ${meta.name}", e)
                    }
                }
            }
        }
    }
}
