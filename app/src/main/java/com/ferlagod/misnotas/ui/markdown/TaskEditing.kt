// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.ui.markdown

/**
 * Operaciones sobre las tareas (`- [ ] …`) de una nota, por número de línea.
 *
 * Una tarea arrastra consigo sus subtareas: las líneas siguientes con más sangría forman su
 * "bloque". Son funciones puras para poder probarlas sin Android.
 */
/** Acciones del menú de una tarea (pulsación larga) y del arrastre. */
enum class TaskAction { MOVE_UP, MOVE_DOWN, DUPLICATE, TO_TEXT, DELETE }

object TaskEditing {

    /**
     * Aplica [action] a la tarea de la línea [index]. Devuelve el texto nuevo y la línea donde
     * queda la tarea (o null si la acción no cambia nada).
     */
    fun apply(markdown: String, index: Int, action: TaskAction): Pair<String, Int>? = when (action) {
        TaskAction.MOVE_UP -> move(markdown, index, down = false)
        TaskAction.MOVE_DOWN -> move(markdown, index, down = true)
        TaskAction.DUPLICATE -> duplicate(markdown, index)
        TaskAction.TO_TEXT -> toText(markdown, index).takeIf { it != markdown }?.let { it to index }
        TaskAction.DELETE -> delete(markdown, index).takeIf { it != markdown }?.let { it to index }
    }

    private val TASK = Regex("""^(\s*)[-*+] \[( |x|X)] (.*)$""")

    private fun indentOf(line: String) = line.takeWhile { it == ' ' || it == '\t' }.length

    fun isTask(line: String) = TASK.matches(line)

    fun isChecked(line: String) = TASK.find(line)?.groupValues?.get(2)?.isNotBlank() == true

    /** Líneas que ocupa la tarea de [index] junto con sus subtareas. */
    fun blockRange(lines: List<String>, index: Int): IntRange {
        val indent = indentOf(lines[index])
        var end = index
        while (end + 1 < lines.size && lines[end + 1].isNotBlank() && indentOf(lines[end + 1]) > indent) end++
        return index..end
    }

    /** Tarea hermana anterior (mismo nivel, sin salir de la lista) o null. */
    private fun previousSibling(lines: List<String>, index: Int): Int? {
        val indent = indentOf(lines[index])
        var i = index - 1
        while (i >= 0 && lines[i].isNotBlank() && isTask(lines[i])) {
            val ind = indentOf(lines[i])
            if (ind == indent) return i
            if (ind < indent) return null
            i--
        }
        return null
    }

    /**
     * Sube o baja la tarea de [index] (con sus subtareas) un puesto entre sus hermanas.
     * Devuelve el texto nuevo y la línea donde queda la tarea, o null si no se puede mover.
     */
    fun move(markdown: String, index: Int, down: Boolean): Pair<String, Int>? {
        val lines = markdown.lines()
        if (index !in lines.indices || !isTask(lines[index])) return null
        val first: IntRange
        val second: IntRange
        if (down) {
            first = blockRange(lines, index)
            val next = first.last + 1
            if (next !in lines.indices || !isTask(lines[next]) || indentOf(lines[next]) != indentOf(lines[index])) return null
            second = blockRange(lines, next)
        } else {
            val prev = previousSibling(lines, index) ?: return null
            first = blockRange(lines, prev)
            second = blockRange(lines, index)
        }
        val result = lines.subList(0, first.first) +
            lines.subList(second.first, second.last + 1) +
            lines.subList(first.first, first.last + 1) +
            lines.subList(second.last + 1, lines.size)
        val newIndex = if (down) first.first + (second.last - second.first + 1) else first.first
        return result.joinToString("\n") to newIndex
    }

    /**
     * En cada lista de tareas, pasa las marcadas al final conservando el orden relativo.
     * Cada tarea se mueve con sus subtareas; dentro de ellas también se ordena.
     */
    fun moveCheckedToEnd(markdown: String): String {
        val lines = markdown.lines()
        val out = ArrayList<String>(lines.size)
        var i = 0
        while (i < lines.size) {
            if (!isTask(lines[i])) {
                out += lines[i]; i++; continue
            }
            var end = i
            while (end + 1 < lines.size && lines[end + 1].isNotBlank() &&
                (isTask(lines[end + 1]) || indentOf(lines[end + 1]) > indentOf(lines[i]))
            ) end++
            out += sortRun(lines.subList(i, end + 1))
            i = end + 1
        }
        return out.joinToString("\n")
    }

    private fun sortRun(run: List<String>): List<String> {
        if (run.isEmpty()) return run
        val level = run.minOf { indentOf(it) }
        val blocks = mutableListOf<List<String>>()
        var i = 0
        // Lo que haya antes de la primera tarea del nivel se queda delante.
        val lead = mutableListOf<String>()
        while (i < run.size && !(indentOf(run[i]) == level && isTask(run[i]))) lead += run[i++]
        while (i < run.size) {
            var end = i
            while (end + 1 < run.size && indentOf(run[end + 1]) > level) end++
            val head = run[i]
            val children = run.subList(i + 1, end + 1)
            blocks += listOf(head) + if (children.isEmpty()) emptyList() else sortRun(children)
            i = end + 1
        }
        val (checked, open) = blocks.partition { isChecked(it.first()) }
        return lead + (open + checked).flatten()
    }

    /** Duplica la tarea (con sus subtareas) justo debajo. Devuelve el texto y la línea de la copia. */
    fun duplicate(markdown: String, index: Int): Pair<String, Int>? {
        val lines = markdown.lines()
        if (index !in lines.indices || !isTask(lines[index])) return null
        val range = blockRange(lines, index)
        val copy = lines.subList(range.first, range.last + 1)
        val result = lines.subList(0, range.last + 1) + copy + lines.subList(range.last + 1, lines.size)
        return result.joinToString("\n") to range.last + 1
    }

    /** Borra la línea de la tarea; sus subtareas suben un nivel. */
    fun delete(markdown: String, index: Int): String {
        val lines = markdown.lines()
        if (index !in lines.indices || !isTask(lines[index])) return markdown
        val range = blockRange(lines, index)
        val result = lines.toMutableList()
        for (i in range.last downTo range.first + 1) {
            result[i] = result[i].removePrefix(INDENT_UNIT)
        }
        result.removeAt(index)
        return result.joinToString("\n")
    }

    /** Convierte la tarea en texto normal (conserva la sangría). */
    fun toText(markdown: String, index: Int): String {
        val lines = markdown.lines().toMutableList()
        if (index !in lines.indices) return markdown
        val m = TASK.find(lines[index]) ?: return markdown
        lines[index] = m.groupValues[1] + m.groupValues[3]
        return lines.joinToString("\n")
    }

    /** ¿Hay alguna tarea marcada que no esté ya al final de su lista? */
    fun hasCheckedToMove(markdown: String) = moveCheckedToEnd(markdown) != markdown
}
