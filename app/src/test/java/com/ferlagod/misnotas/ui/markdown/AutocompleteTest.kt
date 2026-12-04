// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.ui.markdown

import com.ferlagod.misnotas.ui.markdown.Autocomplete.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutocompleteTest {

    @Test
    fun detectsNoteLinks() {
        assertEquals(Autocomplete.Query(Kind.NOTE, 4, "Comp"), Autocomplete.queryAt("Ver [[Comp", 10))
        assertNull(Autocomplete.queryAt("Ver [[Compra]] y", 16))
    }

    @Test
    fun detectsTags() {
        assertEquals(Autocomplete.Query(Kind.TAG, 5, "tra"), Autocomplete.queryAt("hola #tra", 9))
        assertEquals(Autocomplete.Query(Kind.TAG, 0, ""), Autocomplete.queryAt("#", 1))
        assertNull(Autocomplete.queryAt("a#tra", 5))
        assertNull(Autocomplete.queryAt("# Título", 8))
        assertNull(Autocomplete.queryAt("#1", 2))
    }

    @Test
    fun appliesSuggestions() {
        val link = Autocomplete.apply("Ver [[Comp", 10, Autocomplete.Query(Kind.NOTE, 4, "Comp"), "Compra")
        assertEquals("Ver [[Compra]]", link.text)
        assertEquals(14, link.selectionStart)
        val tag = Autocomplete.apply("hola #tra", 9, Autocomplete.Query(Kind.TAG, 5, "tra"), "trabajo")
        assertEquals("hola #trabajo ", tag.text)
        assertEquals(14, tag.selectionStart)
    }

    @Test
    fun filtersWithoutAccents() {
        val result = Autocomplete.filter(listOf("Canción", "Mi canción", "Otra"), "cancion", { it.lowercase().replace("ó", "o") })
        assertEquals(listOf("Mi canción"), result)
        assertEquals(listOf("Canción", "Mi canción"), Autocomplete.filter(listOf("Mi canción", "Canción"), "can", { it.lowercase().replace("ó", "o") }))
    }
}
