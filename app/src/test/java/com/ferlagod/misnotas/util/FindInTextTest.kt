// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FindInTextTest {

    @Test
    fun findsIgnoringCaseAndAccents() {
        assertEquals(listOf(0 until 7, 10 until 17), FindInText.matches("Canción y cancion", "cancion"))
        assertEquals(emptyList<IntRange>(), FindInText.matches("abc", ""))
    }

    @Test
    fun doesNotOverlap() {
        assertEquals(listOf(0 until 2, 2 until 4), FindInText.matches("aaaa", "aa"))
    }

    @Test
    fun replacesAll() {
        assertEquals("té y té", FindInText.replaceAll("café y Cafe", "cafe", "té"))
    }
}
