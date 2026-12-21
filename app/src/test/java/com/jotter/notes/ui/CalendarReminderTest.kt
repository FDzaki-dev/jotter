package com.jotter.notes.ui

import com.jotter.notes.data.Note
import com.jotter.notes.data.ReminderRepeat
import com.jotter.notes.ui.screens.calendarDayIsPast
import com.jotter.notes.ui.screens.calendarDefaultReminder
import com.jotter.notes.ui.screens.calendarEntries
import com.jotter.notes.ui.screens.calendarMarkedDays
import com.jotter.notes.ui.screens.calendarStartOffset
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
    fun grid_dimulai_hari_senin() {
        assertEquals(1, calendarStartOffset(at(2026, 12, 1)))
        assertEquals(0, calendarStartOffset(at(2027, 2, 1)))
        assertEquals(6, calendarStartOffset(at(2026, 11, 1)))
    }

    @Test
    fun pengingat_berulang_muncul_di_tanggal_berikutnya_saja() {
        val note = Note(
            reminderAt = at(2026, 12, 10, 8).timeInMillis,
            reminderRepeat = ReminderRepeat.WEEKLY.code
        )
        assertEquals(setOf(10, 17, 24, 31), calendarMarkedDays(at(2026, 12, 1), listOf(note)))
        assertEquals(at(2026, 12, 24, 8).timeInMillis, calendarEntries(at(2026, 12, 24, 23), listOf(note)).single().second)
        assertEquals(emptySet<Int>(), calendarMarkedDays(at(2026, 11, 1), listOf(note)))
    }

    @Test
    fun sekali_dan_tanpa_pengingat_serta_urutan_waktu() {
        val late = Note(reminderAt = at(2026, 12, 5, 20).timeInMillis)
        val early = Note(reminderAt = at(2026, 12, 5, 6).timeInMillis)
        val notes = listOf(late, Note(), early)
        assertEquals(listOf(early.id, late.id), calendarEntries(at(2026, 12, 5), notes).map { it.first.id })
        assertEquals(setOf(5), calendarMarkedDays(at(2026, 12, 1), notes))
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
