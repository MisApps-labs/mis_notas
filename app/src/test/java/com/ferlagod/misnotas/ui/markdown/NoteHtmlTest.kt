// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.ui.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteHtmlTest {

    @Test
    fun inlineFormatting() {
        assertEquals("<b>negrita</b> y <i>cursiva</i> y <s>no</s>", NoteHtml.inline("**negrita** y *cursiva* y ~~no~~"))
        assertEquals("<code>a **b**</code>", NoteHtml.inline("`a **b**`"))
        assertEquals("<a href=\"https://x.org\">web</a> y Compra", NoteHtml.inline("[web](https://x.org) y [[Compra]]"))
        assertEquals("1 &lt; 2", NoteHtml.inline("1 < 2"))
    }

    @Test
    fun rendersBlocks() {
        val html = NoteHtml.render("Lista", "# Hoy\n- [x] Pan\n- [ ] Leche\n<script>")
        assertTrue(html.contains("<h1 class=\"title\">Lista</h1>"))
        assertTrue(html.contains("<h1>Hoy</h1>"))
        assertTrue(html.contains("☑ Pan"))
        assertTrue(html.contains("☐ Leche"))
        assertFalse(html.contains("<script>"))
    }
}
