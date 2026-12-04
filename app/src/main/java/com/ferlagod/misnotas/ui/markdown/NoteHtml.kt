// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.ui.markdown

/**
 * Convierte una nota en HTML para exportarla a PDF (con la impresión del sistema). Usa el mismo
 * análisis de bloques que el modo lectura, así que el PDF se parece a lo que se ve en la app.
 */
object NoteHtml {

    private fun escape(text: String) = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private val BOLD = Regex("""\*\*(.+?)\*\*|__(.+?)__""")
    private val ITALIC = Regex("""(?<![*\w])\*(?!\s)(.+?)(?<!\s)\*(?!\*)|(?<![_\w])_(?!\s)(.+?)(?<!\s)_(?!\w)""")
    private val STRIKE = Regex("""~~(.+?)~~""")
    private val CODE = Regex("""`([^`]+)`""")
    private val LINK = Regex("""\[([^\]]+)]\(([^)\s]+)\)""")
    private val NOTE_LINK = Regex("""\[\[([^\]|]+)(?:\|([^\]]+))?]]""")

    /** Formato en línea: negrita, cursiva, tachado, código y enlaces. */
    fun inline(text: String): String {
        // El código en línea se aparta antes para que su contenido no se interprete.
        val codes = mutableListOf<String>()
        var s = CODE.replace(text) { codes += it.groupValues[1]; "\u0000${codes.size - 1}\u0000" }
        s = escape(s)
        s = NOTE_LINK.replace(s) { it.groupValues[2].ifEmpty { it.groupValues[1] } }
        s = LINK.replace(s) { m ->
            val url = m.groupValues[2]
            if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("mailto:")) "<a href=\"$url\">${m.groupValues[1]}</a>"
            else m.groupValues[1]
        }
        s = BOLD.replace(s) { "<b>${it.groupValues[1].ifEmpty { it.groupValues[2] }}</b>" }
        s = STRIKE.replace(s) { "<s>${it.groupValues[1]}</s>" }
        s = ITALIC.replace(s) { "<i>${it.groupValues[1].ifEmpty { it.groupValues[2] }}</i>" }
        return Regex("\u0000(\\d+)\u0000").replace(s) { "<code>${escape(codes[it.groupValues[1].toInt()])}</code>" }
    }

    /**
     * HTML completo de la nota. [imageSource] traduce la dirección de cada imagen (p. ej. un
     * adjunto) a algo que el navegador pueda cargar, o null para omitirla.
     */
    fun render(title: String, markdown: String, imageSource: (String) -> String? = { null }): String = buildString {
        append("<!doctype html><html><head><meta charset=\"utf-8\"><style>")
        append(
            "body{font-family:sans-serif;font-size:12pt;line-height:1.5;color:#1c1c1c;margin:0}" +
                "h1.title{font-size:22pt;margin:0 0 12pt}h1{font-size:18pt}h2{font-size:15pt}h3,h4,h5,h6{font-size:13pt}" +
                "p{margin:4pt 0}ul{margin:4pt 0;padding-left:18pt}li.task{list-style:none;margin-left:-16pt}" +
                "li.done{color:#777;text-decoration:line-through}blockquote{border-left:3pt solid #8fae6b;margin:6pt 0;padding-left:8pt;color:#555;font-style:italic}" +
                "pre{background:#f2f2f2;padding:8pt;border-radius:4pt;white-space:pre-wrap;font-size:10pt}code{background:#f2f2f2;padding:0 2pt;font-size:10pt}" +
                "table{border-collapse:collapse;margin:6pt 0}td,th{border:1px solid #ccc;padding:3pt 6pt}th{background:#f2f2f2}" +
                "img{max-width:100%}hr{border:0;border-top:1px solid #ccc;margin:10pt 0}"
        )
        append("</style><title>").append(escape(title)).append("</title></head><body>")
        if (title.isNotBlank()) append("<h1 class=\"title\">").append(escape(title)).append("</h1>")
        for (block in parseBlocks(markdown)) {
            when (block) {
                is MdBlock.Heading -> append("<h${block.level}>").append(inline(block.text)).append("</h${block.level}>")
                is MdBlock.Paragraph -> append("<p>").append(inline(block.text)).append("</p>")
                is MdBlock.Quote -> append("<blockquote>").append(inline(block.text)).append("</blockquote>")
                is MdBlock.Task -> append("<ul style=\"margin-left:${block.indent * 16}pt\"><li class=\"task${if (block.checked) " done" else ""}\">")
                    .append(if (block.checked) "☑ " else "☐ ").append(inline(block.text)).append("</li></ul>")
                is MdBlock.Bullet -> append("<ul style=\"margin-left:${block.indent * 16}pt\"><li>").append(inline(block.text)).append("</li></ul>")
                is MdBlock.Numbered -> append("<p style=\"margin-left:${block.indent * 16 + 4}pt\">").append(escape(block.number)).append(". ")
                    .append(inline(block.text)).append("</p>")
                is MdBlock.Code -> append("<pre>").append(escape(block.text)).append("</pre>")
                is MdBlock.Image -> imageSource(ImageSizing.stripSize(block.source))?.let {
                    append("<p><img src=\"").append(escape(it)).append("\" alt=\"").append(escape(block.alt)).append("\"></p>")
                }
                is MdBlock.Table -> {
                    append("<table><tr>")
                    block.header.forEach { append("<th>").append(inline(it)).append("</th>") }
                    append("</tr>")
                    block.rows.forEach { row ->
                        append("<tr>")
                        row.forEach { append("<td>").append(inline(it)).append("</td>") }
                        append("</tr>")
                    }
                    append("</table>")
                }
                MdBlock.Rule -> append("<hr>")
                MdBlock.Blank -> Unit
            }
        }
        append("</body></html>")
    }
}
