// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Notas — https://github.com/MisApps-labs/mis_notas

package com.ferlagod.misnotas.data.local

import com.ferlagod.misnotas.data.local.entity.ReminderRepeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderRepeatTest {

    private val zone = TimeZone.getTimeZone("Europe/Madrid")

    private fun at(y: Int, m: Int, d: Int, h: Int = 9) = Calendar.getInstance(zone).apply {
        clear(); set(y, m - 1, d, h, 0)
    }.timeInMillis

    @Test
    fun nextDailyAndWeekly() {
        assertEquals(at(2026, 12, 5), ReminderRepeat.next(at(2026, 12, 4), ReminderRepeat.DAILY, at(2026, 12, 4, 10), zone))
        assertEquals(at(2026, 12, 11), ReminderRepeat.next(at(2026, 12, 4), ReminderRepeat.WEEKLY, at(2026, 12, 4, 10), zone))
    }

    @Test
    fun skipsMissedPeriods() {
        // Apagado tres días: el siguiente aviso es mañana, no se acumulan.
        assertEquals(at(2026, 12, 8), ReminderRepeat.next(at(2026, 12, 4), ReminderRepeat.DAILY, at(2026, 12, 7, 10), zone))
    }

    @Test
    fun monthlyKeepsTheDay() {
        assertEquals(at(2027, 2, 28), ReminderRepeat.next(at(2027, 1, 31), ReminderRepeat.MONTHLY, at(2027, 2, 1), zone))
        assertEquals(at(2027, 3, 31), ReminderRepeat.next(at(2027, 1, 31), ReminderRepeat.MONTHLY, at(2027, 3, 1), zone))
    }

    @Test
    fun noRepeat() {
        assertNull(ReminderRepeat.next(at(2026, 12, 4), ReminderRepeat.NONE, at(2026, 12, 5), zone))
    }
}
