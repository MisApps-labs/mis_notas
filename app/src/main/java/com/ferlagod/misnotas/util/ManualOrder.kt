// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.util

/**
 * Orden manual de notas y carpetas: una lista de ids guardada en el dispositivo.
 *
 * Lo que no está en la lista (notas nuevas, o que llegan de otro dispositivo) va delante.
 */
object ManualOrder {

    /** Posición de cada id en [order]. */
    fun positions(order: List<String>): Map<String, Int> = order.withIndex().associate { it.value to it.index }

    /** Mueve [id] para que quede en la posición de [targetId] dentro de [ids]. */
    fun moveTo(ids: List<String>, id: String, targetId: String): List<String> {
        if (id == targetId) return ids
        val from = ids.indexOf(id)
        val to = ids.indexOf(targetId)
        if (from < 0 || to < 0) return ids
        val result = ids.toMutableList()
        result.removeAt(from)
        result.add(to, id)
        return result
    }

    /**
     * Integra el nuevo orden de una vista ([viewOrder], un subconjunto) en el orden global:
     * los ids de la vista ocupan, en su nuevo orden, el sitio donde empezaba la vista.
     */
    fun merge(global: List<String>, viewOrder: List<String>): List<String> {
        val inView = viewOrder.toHashSet()
        val firstIndex = global.indexOfFirst { it in inView }.let { if (it < 0) 0 else it }
        val rest = global.filterNot { it in inView }
        val insertAt = global.subList(0, firstIndex).count { it !in inView }
        return rest.subList(0, insertAt) + viewOrder + rest.subList(insertAt, rest.size)
    }

    /** Intercambia [id] con su vecino anterior o siguiente en [siblings]; null si no puede. */
    fun swapWithNeighbour(siblings: List<String>, id: String, up: Boolean): List<String>? {
        val i = siblings.indexOf(id)
        val j = if (up) i - 1 else i + 1
        if (i < 0 || j !in siblings.indices) return null
        val result = siblings.toMutableList()
        result[i] = siblings[j]
        result[j] = id
        return result
    }
}
