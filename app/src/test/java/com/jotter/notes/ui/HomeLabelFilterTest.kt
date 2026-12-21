package com.jotter.notes.ui

import com.jotter.notes.data.Note
import com.jotter.notes.ui.screens.availableLabels
import com.jotter.notes.ui.screens.notesWithLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLabelFilterTest {
    private val work = Note(id = "a", labels = "Kerja\nrumah")
    private val home = Note(id = "b", labels = "Rumah")
    private val locked = Note(id = "c", labels = "Rahasia\nKerja", isLocked = true)
    private val notes = listOf(work, home, locked, Note(id = "d"))

    @Test
    fun label_unik_urut_dan_tanpa_milik_catatan_terkunci() {
        assertEquals(listOf("Kerja", "rumah"), availableLabels(notes))
    }

    @Test
    fun filter_label_tidak_beda_huruf_besar_dan_null_berarti_semua() {
        assertEquals(listOf("a", "b"), notesWithLabel(notes, "RUMAH").map { it.id })
        assertEquals(listOf("a"), notesWithLabel(notes, "Kerja").map { it.id })
        assertEquals(notes, notesWithLabel(notes, null))
    }
}
