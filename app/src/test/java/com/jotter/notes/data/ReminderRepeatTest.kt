package com.jotter.notes.data

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderRepeatTest {
    private fun at(year: Int, month: Int, day: Int, hour: Int = 9): Long =
        Calendar.getInstance().apply { clear(); set(year, month - 1, day, hour, 0, 0) }.timeInMillis

    @Test
    fun tanpa_pengulangan_atau_sudah_di_masa_depan_tidak_digeser() {
        assertEquals(at(2026, 1, 1), ReminderRepeat.NONE.next(at(2026, 1, 1), at(2026, 6, 1)))
        assertEquals(at(2026, 3, 1), ReminderRepeat.DAILY.next(at(2026, 3, 1), at(2026, 1, 1)))
    }

    @Test
    fun harian_loncat_ke_besok_pada_jam_yang_sama() {
        assertEquals(at(2026, 1, 4), ReminderRepeat.DAILY.next(at(2026, 1, 1), at(2026, 1, 3, 10)))
        assertEquals(at(2026, 1, 2), ReminderRepeat.DAILY.next(at(2026, 1, 1), at(2026, 1, 1, 9)))
    }

    @Test
    fun mingguan_loncat_kelipatan_tujuh_hari() {
        assertEquals(at(2026, 1, 22), ReminderRepeat.WEEKLY.next(at(2026, 1, 1), at(2026, 1, 20)))
    }

    @Test
    fun bulanan_tanggal_31_tidak_menyusut_ke_28() {
        val from = at(2026, 1, 31)
        assertEquals(at(2026, 2, 28), ReminderRepeat.MONTHLY.next(from, at(2026, 2, 10)))
        assertEquals(at(2026, 3, 31), ReminderRepeat.MONTHLY.next(from, at(2026, 3, 1)))
    }

    @Test
    fun bulanan_yang_digulirkan_kembali_ke_tanggal_31() {
        val monthly = ReminderRepeat.MONTHLY
        val code = monthly.rolledCode(monthly.code, at(2026, 1, 31))
        assertEquals(monthly, ReminderRepeat.fromCode(code))
        assertEquals(31, ReminderRepeat.anchorDay(code))
        assertEquals(code, monthly.rolledCode(code, at(2026, 2, 28)))
        assertEquals(at(2026, 3, 31), monthly.next(at(2026, 2, 28), at(2026, 2, 28), ReminderRepeat.anchorDay(code)))
    }

    @Test
    fun kode_tak_dikenal_dianggap_tidak_berulang() {
        assertEquals(ReminderRepeat.NONE, ReminderRepeat.fromCode(99))
        assertEquals(ReminderRepeat.WEEKLY, ReminderRepeat.fromCode(2))
    }
}
