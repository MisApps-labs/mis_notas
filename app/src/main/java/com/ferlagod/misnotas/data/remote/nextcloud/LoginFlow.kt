// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.data.remote.nextcloud

import com.ferlagod.misnotas.data.local.pref.ServerUrl
import com.ferlagod.misnotas.data.remote.webdav.WebDavException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Inicio de sesión de Nextcloud en el navegador ("Login Flow v2").
 *
 * 1. [start] pide al servidor una sesión de inicio y devuelve la dirección que hay que abrir en
 *    el navegador. Allí el usuario entra con su cuenta (también con 2FA o SSO) y autoriza la app.
 * 2. [poll] pregunta cada pocos segundos hasta que el servidor entrega una contraseña de
 *    aplicación nueva, exclusiva para este dispositivo y revocable desde Nextcloud.
 *
 * Así el usuario no tiene que crear ni copiar la contraseña de aplicación a mano.
 * Referencia: https://docs.nextcloud.com/server/latest/developer_manual/client_apis/LoginFlow/
 */
class LoginFlow(http: OkHttpClient) {

    /** Nunca se pasa de HTTPS a HTTP (ni al revés) por una redirección. */
    private val http: OkHttpClient = http.newBuilder().followSslRedirects(false).build()

    /** [server] es la dirección que ha respondido: fija si se exige HTTPS (ver [secureUrl]). */
    data class Session(val server: String, val loginUrl: String, val pollEndpoint: String, val token: String)

    data class Result(val server: String, val loginName: String, val appPassword: String)

    /** El servidor no ofrece Login Flow v2 (no es Nextcloud, o es muy antiguo). */
    class NotSupportedException : Exception("Login Flow v2 not available")

    /** El servidor da una dirección sin cifrar por la que viajaría la contraseña. */
    class InsecureException : Exception("The server returned an unencrypted address")

    suspend fun start(serverUrl: String): Session = withContext(Dispatchers.IO) {
        val base = ServerUrl.normalize(serverUrl).substringBefore("/remote.php").trimEnd('/')
        require(ServerUrl.isAllowed(base)) { "Unencrypted HTTP is only allowed on the local network" }
        val request = Request.Builder()
            .url("$base$LOGIN_PATH")
            .post(FormBody.Builder().build())
            .header("User-Agent", DEVICE_NAME)
            .build()
        http.newCall(request).execute().use { response ->
            if (response.code == 404 || response.code == 405) throw NotSupportedException()
            if (!response.isSuccessful) throw WebDavException(response.code, "Login flow failed (${response.code})")
            val json = try {
                JSONObject(response.body?.string().orEmpty())
            } catch (_: Exception) {
                throw NotSupportedException()
            }
            val poll = json.optJSONObject("poll") ?: throw NotSupportedException()
            // Es la dirección escrita, salvo que el servidor haya redirigido a otra.
            val server = response.request.url.toString().removeSuffix(LOGIN_PATH).trimEnd('/')
            if (!ServerUrl.isAllowed(server)) throw InsecureException()
            Session(
                server = server,
                loginUrl = secureUrl(json.getString("login"), server),
                pollEndpoint = secureUrl(poll.getString("endpoint"), server),
                token = poll.getString("token")
            )
        }
    }

    /**
     * Espera a que el usuario autorice la app en el navegador. Se cancela con la corrutina.
     * El servidor invalida la sesión a los 20 minutos.
     */
    suspend fun poll(session: Session, intervalMs: Long = 2_000L, timeoutMs: Long = 20 * 60_000L): Result {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            pollOnce(session)?.let { return it }
            delay(intervalMs)
        }
        throw java.util.concurrent.TimeoutException("Login flow expired")
    }

    private suspend fun pollOnce(session: Session): Result? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(session.pollEndpoint)
            .post(FormBody.Builder().add("token", session.token).build())
            .header("User-Agent", DEVICE_NAME)
            .build()
        try {
            http.newCall(request).execute().use { response ->
                // 404 mientras el usuario no ha terminado.
                if (!response.isSuccessful) return@withContext null
                val json = JSONObject(response.body?.string().orEmpty())
                // No se usa el "server" de la respuesta: en servidores detrás de un proxy o en Docker
                // puede ser un nombre interno que el móvil no encuentra. El de la sesión ya respondió.
                Result(
                    server = session.server,
                    loginName = json.getString("loginName"),
                    appPassword = json.getString("appPassword")
                )
            }
        } catch (_: java.io.IOException) {
            // Un corte de red momentáneo no debe cancelar el inicio de sesión.
            null
        }
    }

    companion object {
        private const val LOGIN_PATH = "/index.php/login/v2"

        /**
         * Comprueba una dirección dada por el servidor antes de usarla: por ella viaja la
         * contraseña de aplicación. Si se conectó por HTTPS ([base]), todo debe ir por HTTPS.
         * Detrás de un proxy mal configurado Nextcloud devuelve direcciones `http://`: si son del
         * mismo servidor se corrigen; si son de otro, se rechazan. Sin HTTPS solo se continúa si
         * el usuario escribió una dirección `http://` de su red local.
         */
        internal fun secureUrl(raw: String, base: String): String {
            val url = raw.toHttpUrlOrNull() ?: throw NotSupportedException()
            if (url.isHttps) return raw
            val server = base.toHttpUrlOrNull() ?: throw NotSupportedException()
            if (!server.isHttps) {
                if (ServerUrl.isAllowed(raw)) return raw
                throw InsecureException()
            }
            if (!url.host.equals(server.host, ignoreCase = true)) throw InsecureException()
            return url.newBuilder().scheme("https").port(server.port).build().toString()
        }

        /** Nombre con el que aparece el dispositivo en Nextcloud → Seguridad → Dispositivos. */
        val DEVICE_NAME: String = "Mis Notas (${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL})"
            .replace(Regex("[^\\x20-\\x7E]"), "")
    }
}
