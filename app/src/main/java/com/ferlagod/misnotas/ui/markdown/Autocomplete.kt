// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.ui.markdown

/**
 * Autocompletado mientras se escribe: `[[` sugiere notas para enlazar y `#` sugiere etiquetas.
 */
object Autocomplete {

    enum class Kind { NOTE, TAG }

    /** Lo que se está escribiendo: tipo, dónde empieza (`[[` o `#`) y el texto tras el marcador. */
    data class Query(val kind: Kind, val start: Int, val text: String)

    private const val MAX_QUERY = 60

    private fun isTagChar(c: Char) = c.isLetterOrDigit() || c == '_' || c == '-' || c == '/'

    /** Consulta activa con el cursor en [cursor], o null si no se está escribiendo un enlace ni una etiqueta. */
    fun queryAt(text: String, cursor: Int): Query? {
        if (cursor < 1 || cursor > text.length) return null
        val lineStart = text.lastIndexOf('\n', cursor - 1) + 1
        val before = text.substring(lineStart, cursor)

        val open = before.lastIndexOf("[[")
        if (open >= 0) {
            val typed = before.substring(open + 2)
            if ("]]" !in typed && '|' !in typed && typed.length <= MAX_QUERY) {
                return Query(Kind.NOTE, lineStart + open, typed)
            }
        }

        var i = cursor
        while (i > lineStart && isTagChar(text[i - 1])) i--
        if (i > lineStart && text[i - 1] == '#') {
            val hash = i - 1
            val prev = text.getOrNull(hash - 1)
            val typed = text.substring(i, cursor)
            val validStart = hash == lineStart || prev == null || prev.isWhitespace() || prev == '('
            if (validStart && (typed.isEmpty() || typed[0].isLetter()) && typed.length <= MAX_QUERY) {
                return Query(Kind.TAG, hash, typed)
            }
        }
        return null
    }

    /** Sustituye lo escrito desde el marcador por la sugerencia elegida. */
    fun apply(text: String, cursor: Int, query: Query, value: String): TextEdit {
        val end = cursor.coerceIn(query.start, text.length)
        return when (query.kind) {
            Kind.NOTE -> {
                // Si ya estaba el cierre (p. ej. se está corrigiendo un enlace), no se duplica.
                val tailEnd = if (text.startsWith("]]", end)) end + 2 else end
                val snippet = "[[" + value + "]]"
                TextEdit(text.replaceRange(query.start, tailEnd, snippet), query.start + snippet.length)
            }
            Kind.TAG -> {
                val hasSpace = text.getOrNull(end)?.isWhitespace() == true
                val snippet = "#" + value + if (hasSpace) "" else " "
                TextEdit(text.replaceRange(query.start, end, snippet), query.start + snippet.length + if (hasSpace) 1 else 0)
            }
        }
    }

    /** Hasta [limit] candidatos que contienen lo escrito (sin acentos ni mayúsculas), los que empiezan igual primero. */
    fun filter(candidates: List<String>, typed: String, normalize: (String) -> String, limit: Int = 8): List<String> {
        val q = normalize(typed)
        return candidates.asSequence()
            .distinct()
            .map { it to normalize(it) }
            .filter { (_, n) -> n.contains(q) && n != q }
            .sortedWith(compareBy({ !it.second.startsWith(q) }, { it.second }))
            .take(limit)
            .map { it.first }
            .toList()
    }
}
