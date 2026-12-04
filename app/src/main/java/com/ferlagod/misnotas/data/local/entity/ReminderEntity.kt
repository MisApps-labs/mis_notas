// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Recordatorio de una nota (uno por nota). Es local: avisa en el dispositivo donde se puso,
 * no se sincroniza, para no recibir el mismo aviso en todos los dispositivos.
 */
@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey
    @ColumnInfo(name = "noteId")
    val noteId: String,

    @ColumnInfo(name = "triggerAt")
    val triggerAt: Long,

    /** Repetición: ver [ReminderRepeat]. 0 = una sola vez. */
    @ColumnInfo(name = "repeatMode", defaultValue = "0")
    val repeatMode: Int = ReminderRepeat.NONE
)

/** Cada cuánto se repite un recordatorio. */
object ReminderRepeat {
    const val NONE = 0
    const val DAILY = 1
    const val WEEKLY = 2
    const val MONTHLY = 3
    const val YEARLY = 4

    val ALL = listOf(NONE, DAILY, WEEKLY, MONTHLY, YEARLY)

    /**
     * Siguiente aviso de un recordatorio que se repite: el primero posterior a [now] contando
     * desde [from] (si el móvil estuvo apagado varios periodos, no se acumulan avisos).
     */
    fun next(from: Long, repeat: Int, now: Long, zone: java.util.TimeZone = java.util.TimeZone.getDefault()): Long? {
        val field = when (repeat) {
            DAILY -> java.util.Calendar.DAY_OF_YEAR
            WEEKLY -> java.util.Calendar.WEEK_OF_YEAR
            MONTHLY -> java.util.Calendar.MONTH
            YEARLY -> java.util.Calendar.YEAR
            else -> return null
        }
        val start = java.util.Calendar.getInstance(zone).apply { timeInMillis = from }
        var steps = 1
        while (true) {
            // Se suma desde el inicio cada vez: así el día 31 no se queda en 28 tras pasar por febrero.
            val candidate = (start.clone() as java.util.Calendar).apply { add(field, steps) }.timeInMillis
            if (candidate > now) return candidate
            steps++
        }
    }
}
