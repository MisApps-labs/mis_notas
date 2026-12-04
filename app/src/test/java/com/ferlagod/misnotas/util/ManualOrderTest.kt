// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ManualOrderTest {

    @Test
    fun movesToTarget() {
        assertEquals(listOf("b", "c", "a", "d"), ManualOrder.moveTo(listOf("a", "b", "c", "d"), "a", "c"))
        assertEquals(listOf("d", "a", "b", "c"), ManualOrder.moveTo(listOf("a", "b", "c", "d"), "d", "a"))
    }

    @Test
    fun mergesViewIntoGlobal() {
        // La vista (b, d) se reordena a (d, b): ocupa el sitio donde empezaba.
        assertEquals(listOf("a", "d", "b", "c"), ManualOrder.merge(listOf("a", "b", "c", "d"), listOf("d", "b")))
        // Ids nuevos de la vista entran también.
        assertEquals(listOf("x", "a"), ManualOrder.merge(listOf("a"), listOf("x")))
    }

    @Test
    fun swapsNeighbours() {
        assertEquals(listOf("b", "a", "c"), ManualOrder.swapWithNeighbour(listOf("a", "b", "c"), "b", up = true))
        assertNull(ManualOrder.swapWithNeighbour(listOf("a", "b"), "a", up = true))
    }
}
