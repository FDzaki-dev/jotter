package com.jotter.notes.backup

import com.jotter.notes.data.NoteType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kontrak pemetaan impor (v2_Batch103): warna, waktu, label, checklist gaya ColorNote, idempotensi id, pesan ringkasan. */
class NoteImporterTest {
    private fun keep(
        title: String = "T", text: String = "isi", items: List<com.jotter.notes.data.ChecklistItem> = emptyList(),
        color: String? = "DEFAULT", labels: List<String> = emptyList()
    ) = KeepFields(title, text, items, color, pinned = true, archived = true, trashed = false,
        createdUsec = 2_000_000L, editedUsec = 5_000_000L, labels = labels, hasAttachments = false)

    @Test
    fun warna_keep_dipetakan_ke_palet_jotter() {
        assertEquals(0, NoteImporter.keepColorIndex("RED"))
        assertEquals(4, NoteImporter.keepColorIndex("TEAL"))
        assertEquals(6, NoteImporter.keepColorIndex("CERULEAN"))
        assertEquals(8, NoteImporter.keepColorIndex("pink"))
        assertEquals(0, NoteImporter.keepColorIndex("DEFAULT"))
        assertEquals(0, NoteImporter.keepColorIndex(null))
    }

    @Test
    fun catatan_keep_membawa_waktu_pin_arsip_dan_label() {
        val note = NoteImporter.buildKeepNote(keep(labels = listOf("kerja", "ide baru")), now = 99L)
        assertEquals(2_000L, note.createdAt)
        assertEquals(5_000L, note.modifiedAt)
        assertTrue(note.isPinned && note.isArchived)
        assertEquals("isi\n\n#kerja #ide_baru", note.content)
        assertEquals(NoteType.TEXT, note.type)
    }

    @Test
    fun waktu_nol_memakai_fallback_dan_daftar_keep_jadi_checklist() {
        val items = listOf(com.jotter.notes.data.ChecklistItem(text = "a", isChecked = true))
        val note = NoteImporter.buildKeepNote(keep(items = items).copy(createdUsec = 0L, editedUsec = 0L), now = 77L)
        assertEquals(77L, note.createdAt)
        assertEquals(77L, note.modifiedAt)
        assertEquals(NoteType.CHECKLIST, note.type)
        assertEquals(1, note.checklistItems.size)
    }

    @Test
    fun id_deterministik_untuk_isi_sama_dan_beda_untuk_isi_beda() {
        val a1 = NoteImporter.buildKeepNote(keep(), now = 1L).id
        val a2 = NoteImporter.buildKeepNote(keep(), now = 2L).id
        val b = NoteImporter.buildKeepNote(keep(title = "Lain"), now = 1L).id
        assertEquals(a1, a2)
        assertNotEquals(a1, b)
        assertEquals(NoteImporter.stableId("txt", "x", "y"), NoteImporter.stableId("txt", "x", "y"))
    }

    @Test
    fun checklist_gaya_colornote_dan_markdown_dikenali_hanya_bila_semua_baris_cocok() {
        val items = NoteImporter.parseChecklistLines("[ ] Susu\n[V] Roti\n- [x] Telur\n\n")!!
        assertEquals(listOf("Susu", "Roti", "Telur"), items.map { it.text })
        assertEquals(listOf(false, true, true), items.map { it.isChecked })
        assertNull(NoteImporter.parseChecklistLines("[ ] Susu\nCatatan biasa"))
        assertNull(NoteImporter.parseChecklistLines("   \n"))
    }

    @Test
    fun catatan_teks_memakai_nama_file_sebagai_judul() {
        val note = NoteImporter.buildTextNote("Belanja Mingguan.txt", "Beli susu\nBeli roti\n", now = 10L)
        assertEquals("Belanja Mingguan", note.title)
        assertEquals("Beli susu\nBeli roti", note.content)
        assertEquals(NoteType.TEXT, note.type)
        val list = NoteImporter.buildTextNote("Daftar.md", "[ ] a\n[V] b", now = 10L)
        assertEquals(NoteType.CHECKLIST, list.type)
        assertEquals("", list.content)
    }

    @Test
    fun pesan_ringkasan_menyebut_hanya_bagian_yang_ada() {
        assertEquals("Tidak ada catatan yang bisa diimpor dari file itu", NoteImporter.describe(ImportSummary(0, 0, 0, 0, 0)))
        val msg = NoteImporter.describe(ImportSummary(3, 1, 0, 2, 0))
        assertTrue(msg.startsWith("Impor selesai — 3 catatan ditambahkan"))
        assertTrue(msg.contains("1 sudah ada") && msg.contains("2 punya lampiran"))
        assertTrue(!msg.contains("sampah") && !msg.contains("tidak terbaca"))
    }
}
