// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.ui.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskEditingTest {

    private val list = """
        # Compra
        - [ ] Pan
        - [x] Leche
          - [ ] Entera
        - [ ] Huevos
        Fin
    """.trimIndent()

    @Test
    fun movesTaskWithSubtasks() {
        val (down, at) = TaskEditing.move(list, 2, down = true)!!
        assertEquals("# Compra\n- [ ] Pan\n- [ ] Huevos\n- [x] Leche\n  - [ ] Entera\nFin", down)
        assertEquals(3, at)
        val (up, upAt) = TaskEditing.move(list, 4, down = false)!!
        assertEquals("# Compra\n- [ ] Pan\n- [ ] Huevos\n- [x] Leche\n  - [ ] Entera\nFin", up)
        assertEquals(2, upAt)
    }

    @Test
    fun doesNotMoveOutOfTheList() {
        assertNull(TaskEditing.move(list, 1, down = false))
        assertNull(TaskEditing.move(list, 4, down = true))
        // Una subtarea no se mezcla con las tareas de nivel superior.
        assertNull(TaskEditing.move(list, 3, down = true))
    }

    @Test
    fun movesCheckedToEnd() {
        assertEquals(
            "# Compra\n- [ ] Pan\n- [ ] Huevos\n- [x] Leche\n  - [ ] Entera\nFin",
            TaskEditing.moveCheckedToEnd(list)
        )
        assertTrue(TaskEditing.hasCheckedToMove(list))
        assertFalse(TaskEditing.hasCheckedToMove("- [ ] a\n- [x] b"))
    }

    @Test
    fun sortsSubtasksToo() {
        assertEquals(
            "- [ ] a\n  - [ ] c\n  - [x] b",
            TaskEditing.moveCheckedToEnd("- [ ] a\n  - [x] b\n  - [ ] c")
        )
    }

    @Test
    fun duplicatesDeletesAndConverts() {
        assertEquals("- [ ] Pan\n- [ ] Pan\n- [ ] Huevos", TaskEditing.duplicate("- [ ] Pan\n- [ ] Huevos", 0)!!.first)
        assertEquals("# Compra\n- [ ] Pan\n- [ ] Entera\n- [ ] Huevos\nFin", TaskEditing.delete(list, 2))
        assertEquals("  Entera", TaskEditing.toText("- [ ] a\n  - [ ] Entera", 1).lines()[1])
    }
}
