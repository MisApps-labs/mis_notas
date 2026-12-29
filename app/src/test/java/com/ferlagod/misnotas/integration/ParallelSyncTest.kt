// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.integration

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ferlagod.misnotas.data.local.AppDatabase
import com.ferlagod.misnotas.data.local.entity.NoteEntity
import com.ferlagod.misnotas.data.local.model.SyncStatus
import com.ferlagod.misnotas.data.local.pref.AuthPreferences
import com.ferlagod.misnotas.data.local.pref.NextcloudCredentials
import com.ferlagod.misnotas.data.local.pref.ServerKind
import com.ferlagod.misnotas.data.sync.Manifest
import com.ferlagod.misnotas.data.sync.RemoteCodec
import com.ferlagod.misnotas.data.sync.RemoteRecord
import com.ferlagod.misnotas.data.sync.SyncRepository
import com.ferlagod.misnotas.data.sync.SyncState
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Muchas notas en los dos sentidos: las transferencias en paralelo no pierden ni duplican nada. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ParallelSyncTest {

    private lateinit var server: MockWebServer
    private lateinit var dav: FakeWebDav
    private lateinit var repo: SyncRepository
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SyncRepository.resetForTesting()
        context.deleteDatabase("misnotas.db")
        AuthPreferences.installForTesting(context.getSharedPreferences("test_auth_parallel", Context.MODE_PRIVATE))
        dav = FakeWebDav("/dav/Notas")
        server = MockWebServer().apply { dispatcher = dav; start() }
        repo = SyncRepository.getInstance(context)
        db = AppDatabase.getInstance(context)
    }

    @After
    fun tearDown() = server.shutdown()

    private fun connect(encrypted: Boolean) = runBlocking {
        val url = server.url("/dav/Notas").toString()
        val result = repo.connectAccount(NextcloudCredentials(url, "ana", "x", ServerKind.WEBDAV, encrypted = encrypted), "contraseña maestra")
        assertTrue("connect: ${result.exceptionOrNull()}", result.isSuccess)
    }

    private fun sync() = runBlocking {
        val result = repo.synchronize()
        assertTrue("sync: ${result.exceptionOrNull()}", result.isSuccess)
        assertEquals(0, (repo.syncState.value as SyncState.Success).warnings)
    }

    private fun addLocal(count: Int) = runBlocking {
        repeat(count) { db.noteDao().upsertNote(NoteEntity(id = "l$it", title = "Local $it", content = "texto $it", syncStatus = SyncStatus.PENDING_UPLOAD)) }
    }

    private fun encryptedRoundTrip() = runBlocking {
        val ring = repo.authPreferences.getKeyring()!!
        addLocal(40)
        repeat(40) {
            dav.put("note_r$it.json", RemoteCodec.encodeNote(NoteEntity(id = "r$it", title = "Remota $it", content = "remoto $it"), ring, 1).toByteArray())
        }
        sync()

        val notes = db.noteDao().getAll()
        assertEquals("ni pérdidas ni duplicados", 80, notes.size)
        assertTrue(notes.all { it.syncStatus == SyncStatus.SYNCED })
        for (note in notes) {
            assertEquals(dav.files.getValue("note_${note.id}.json").etag, note.remoteEtag)
            val remote = RemoteCodec.decodeNote(dav.text("note_${note.id}.json")!!, note.id, ring) as RemoteRecord.Live
            assertEquals(note.content, remote.entity.content)
        }
    }

    @Test
    fun manyEncryptedNotesBothWaysInParallel() {
        connect(encrypted = true)
        dav.latencyMs = 20
        encryptedRoundTrip()
        assertTrue("va en paralelo", dav.peak.get() > 1)
        assertTrue("sin pasar del límite: ${dav.peak.get()}", dav.peak.get() <= 6)

        // Sin cambios basta con el listado y la clave.
        dav.requests.set(0)
        sync()
        assertEquals(2, dav.requests.get())
    }

    @Test
    fun saturatedServerFallsBackToOneByOne() {
        connect(encrypted = true)
        dav.latencyMs = 10
        // El listado y la clave van a la vez, así que se admiten dos.
        dav.maxConcurrent = 2
        encryptedRoundTrip()
        assertTrue("el servidor llegó a rechazar peticiones", dav.rejected.get() > 0)
    }

    @Test
    fun manifestKeepsEveryRevisionInV3() = runBlocking {
        connect(encrypted = true)
        repo.withVault { client, ring -> repo.vault.upgradeToV3(client, ring, "contraseña maestra", withRecovery = false) }
        repo.reencryptAll()
        dav.latencyMs = 5
        encryptedRoundTrip()
        val manifest = Manifest.decode(dav.text(Manifest.FILE_NAME)!!, repo.authPreferences.getKeyring()!!)
        assertEquals(80, manifest.revs.count { it.key.startsWith("note_") && it.value == 1L })
    }

    @Test
    fun manyPlainNotesBothWaysInParallel() = runBlocking {
        connect(encrypted = false)
        addLocal(40)
        repeat(40) { dav.put("Carpeta ${it % 4}/Remota $it.md", "remoto $it\n".toByteArray()) }
        dav.latencyMs = 10
        sync()

        val notes = db.noteDao().getAll()
        assertEquals(80, notes.size)
        assertTrue(notes.all { it.syncStatus == SyncStatus.SYNCED })
        repeat(40) {
            assertEquals("texto $it\n", dav.text("Local $it.md"))
            assertEquals("remoto $it", notes.single { n -> n.title == "Remota $it" }.content)
        }
        assertEquals(80, dav.files.size)
        assertEquals(4, db.folderDao().getAll().size)
        assertTrue(dav.peak.get() > 1)
    }
}
