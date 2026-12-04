// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.util

import java.text.Normalizer

/**
 * Buscar y reemplazar dentro de una nota. Ignora mayúsculas y acentos ("cancion" encuentra
 * "Canción") sin cambiar las posiciones: se compara carácter a carácter.
 */
object FindInText {

    private fun fold(c: Char): Char {
        if (c.code < 128) return c.lowercaseChar()
        val base = Normalizer.normalize(c.toString(), Normalizer.Form.NFD).firstOrNull() ?: c
        return base.lowercaseChar()
    }

    /** Tramos [start, end) donde aparece [query], sin solaparse. */
    fun matches(text: String, query: String): List<IntRange> {
        if (query.isEmpty() || query.length > text.length) return emptyList()
        val q = CharArray(query.length) { fold(query[it]) }
        val result = mutableListOf<IntRange>()
        var i = 0
        while (i <= text.length - q.size) {
            var k = 0
            while (k < q.size && fold(text[i + k]) == q[k]) k++
            if (k == q.size) {
                result += i until i + q.size
                i += q.size
            } else {
                i++
            }
        }
        return result
    }

    /** Sustituye todas las apariciones de [query] por [replacement]. */
    fun replaceAll(text: String, query: String, replacement: String): String {
        val found = matches(text, query)
        if (found.isEmpty()) return text
        val sb = StringBuilder(text)
        for (range in found.asReversed()) sb.replace(range.first, range.last + 1, replacement)
        return sb.toString()
    }
}
