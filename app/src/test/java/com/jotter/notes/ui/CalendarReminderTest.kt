package com.jotter.notes.ui

import com.jotter.notes.ui.screens.calendarDayIsPast
import com.jotter.notes.ui.screens.calendarDefaultReminder
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarReminderTest {
    private fun at(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0): Calendar =
        Calendar.getInstance().apply { clear(); set(year, month - 1, day, hour, minute, 0) }

    @Test
    fun tanggal_depan_diberi_jam_sembilan_pagi() {
        val now = at(2026, 12, 21, 15).timeInMillis
        assertEquals(at(2026, 12, 25, 9).timeInMillis, calendarDefaultReminder(at(2026, 12, 25, 18, 30), now))
    }

    @Test
    fun hari_ini_setelah_jam_sembilan_memakai_jam_bulat_berikutnya() {
        val now = at(2026, 12, 21, 15, 20).timeInMillis
        assertEquals(at(2026, 12, 21, 16).timeInMillis, calendarDefaultReminder(at(2026, 12, 21), now))
    }

    @Test
    fun hari_ini_sebelum_jam_sembilan_tetap_jam_sembilan() {
        val now = at(2026, 12, 21, 7, 5).timeInMillis
        assertEquals(at(2026, 12, 21, 9).timeInMillis, calendarDefaultReminder(at(2026, 12, 21), now))
    }

    @Test
    fun hari_lampau_terdeteksi_dan_hari_ini_atau_depan_tidak() {
        val now = at(2026, 12, 21, 15).timeInMillis
        assertEquals(true, calendarDayIsPast(at(2026, 12, 20, 23), now))
        assertEquals(false, calendarDayIsPast(at(2026, 12, 21, 0), now))
        assertEquals(false, calendarDayIsPast(at(2027, 1, 2), now))
        assertEquals(true, calendarDayIsPast(at(2026, 1, 2), now))
    }
}
