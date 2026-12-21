package com.jotter.notes.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteLabelsTest {
    @Test
    fun masukan_dirapikan_dan_duplikat_dibuang() {
        val stored = NoteLabels.encode(listOf("  #Kerja ", "kerja", "", "#", "Belanja\n  bulanan"))
        assertEquals(listOf("Kerja", "Belanja bulanan"), NoteLabels.parse(stored))
    }

    @Test
    fun panjang_dan_jumlah_label_dibatasi() {
        val stored = NoteLabels.encode(listOf("x".repeat(50)) + (1..20).map { "l$it" })
        assertEquals(10, NoteLabels.parse(stored).size)
        assertEquals(30, NoteLabels.parse(stored).first().length)
    }

    @Test
    fun kosong_tetap_kosong_dan_label_ikut_dicari() {
        assertTrue(NoteLabels.parse("").isEmpty())
        assertEquals("", Note().labels)
        assertTrue("kerja" in Note(labels = NoteLabels.encode(listOf("Kerja"))).searchableText())
    }
}
