// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.data.remote

import com.ferlagod.misnotas.data.remote.nextcloud.LoginFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LoginFlowTest {

    @Test
    fun httpsAddressesAreKept() {
        val url = "https://login.example.org/index.php/login/v2/flow/abc"
        assertEquals(url, LoginFlow.secureUrl(url, "https://cloud.example.org"))
    }

    @Test
    fun httpFromAMisconfiguredProxyIsUpgraded() {
        assertEquals(
            "https://cloud.example.org:8443/login/v2/poll",
            LoginFlow.secureUrl("http://cloud.example.org/login/v2/poll", "https://cloud.example.org:8443/nextcloud")
        )
        // También en la red local: si se conectó por HTTPS, no se baja a HTTP.
        assertEquals("https://nas.local/poll", LoginFlow.secureUrl("http://nas.local/poll", "https://nas.local"))
    }

    @Test
    fun httpToAnotherServerIsRejected() {
        for (base in listOf("https://cloud.example.org", "http://192.168.1.10")) {
            assertThrows(LoginFlow.InsecureException::class.java) {
                LoginFlow.secureUrl("http://otro.example.org/login/v2/poll", base)
            }
        }
    }

    @Test
    fun httpIsKeptOnlyIfTheUserChoseItOnTheLocalNetwork() {
        val url = "http://192.168.1.10/login/v2/poll"
        assertEquals(url, LoginFlow.secureUrl(url, "http://192.168.1.10"))
    }
}
