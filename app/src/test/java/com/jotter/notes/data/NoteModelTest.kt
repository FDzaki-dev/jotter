package com.jotter.notes.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteModelTest {

    private val converters = Converters()

    @Test
    fun checklist_bolak_balik_menjaga_semua_field() {
        val items = listOf(
            ChecklistItem(id = "a", text = "Beli susu", isChecked = false),
            ChecklistItem(id = "b", text = "Kirim \"laporan\" & lampiran", isChecked = true)
        )
        assertEquals(items, converters.toChecklist(converters.fromChecklist(items)))
    }

    @Test
    fun checklist_kosong_dan_string_kosong_menjadi_list_kosong() {
        assertEquals("[]", converters.fromChecklist(emptyList()))
        assertTrue(converters.toChecklist("").isEmpty())
        assertTrue(converters.toChecklist("   ").isEmpty())
    }

    @Test
    fun tipe_catatan_tidak_dikenal_jatuh_ke_TEXT() {
        assertEquals(NoteType.CHECKLIST, converters.toNoteType("CHECKLIST"))
        assertEquals(NoteType.TEXT, converters.toNoteType("TEXT"))
        assertEquals(NoteType.TEXT, converters.toNoteType("sesuatu-yang-tidak-dikenal"))
        assertEquals("CHECKLIST", converters.fromNoteType(NoteType.CHECKLIST))
    }

    @Test
    fun catatan_baru_punya_nilai_awal_aman() {
        val note = Note()
        assertEquals(NoteType.TEXT, note.type)
        assertFalse(note.isArchived || note.isDeleted || note.isLocked || note.isPinned)
        assertEquals(null, note.reminderAt)
        assertTrue(note.id.isNotBlank())
        assertTrue(Note().id != note.id)
    }

    @Test
    fun searchableText_huruf_kecil_dan_mencakup_checklist() {
        val note = Note(
            title = "Rapat PROYEK",
            content = "Agenda Mingguan",
            checklistItems = listOf(ChecklistItem(id = "1", text = "Siapkan SLIDE"))
        )
        val text = note.searchableText()
        assertEquals(text, text.lowercase())
        assertTrue("rapat proyek" in text)
        assertTrue("agenda mingguan" in text)
        assertTrue("siapkan slide" in text)
    }

    @Test
    fun catatan_terkunci_tidak_bisa_dicari() {
        val locked = Note(title = "rahasia", content = "isi", labels = "kerja", isLocked = true)
        assertEquals("", locked.searchableText())
    }
}
