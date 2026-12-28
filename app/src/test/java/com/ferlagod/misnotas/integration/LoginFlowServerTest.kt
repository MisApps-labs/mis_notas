// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.integration

import com.ferlagod.misnotas.data.remote.nextcloud.LoginFlow
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LoginFlowServerTest {

    /** Un Nextcloud detrás de un proxy puede dar su nombre interno, que el móvil no encuentra. */
    @Test
    fun internalServerNameIsIgnored() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            val base = server.url("/nextcloud").toString()
            server.enqueue(MockResponse().setBody("""{"poll":{"token":"t","endpoint":"$base/login/v2/poll"},"login":"$base/login/v2/flow/x"}"""))
            server.enqueue(MockResponse().setBody("""{"server":"https://nextcloud-interno","loginName":"ana","appPassword":"p"}"""))
            val flow = LoginFlow(OkHttpClient())
            val session = flow.start(base)
            assertEquals(base, session.server)
            assertEquals(LoginFlow.Result(base, "ana", "p"), flow.poll(session))
        }
    }
}
