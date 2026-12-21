package com.jotter.notes.backup

import com.jotter.notes.data.ChecklistItem
import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

/** Kontrak format ekspor (v2_Batch101): terkunci dilewati, sampah tidak ikut, urut terbaru, checklist, dua format. */
class NoteExporterTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun render(notes: List<Note>, format: ExportFormat) = NoteExporter.render(notes, format, 0L, utc)

    @Test
    fun terkunci_dilewati_dan_dihitung_isinya_tidak_bocor() {
        val locked = Note(id = "l", title = "Rahasia", content = "isi-rahasia", isLocked = true)
        val open = Note(id = "o", title = "Terbuka", content = "isi-terbuka")
        val doc = render(listOf(locked, open), ExportFormat.MARKDOWN)
        assertEquals(1, doc.exportedCount)
        assertEquals(1, doc.skippedLockedCount)
        assertTrue(doc.text.contains("isi-terbuka"))
        assertFalse(doc.text.contains("Rahasia"))
        assertFalse(doc.text.contains("isi-rahasia"))
    }

    @Test
    fun sampah_tidak_ikut_dan_tidak_dihitung_sebagai_terkunci() {
        val trashed = Note(id = "t", title = "Buang", isDeleted = true, isLocked = true)
        val doc = render(listOf(trashed), ExportFormat.TEXT)
        assertEquals(0, doc.exportedCount)
        assertEquals(0, doc.skippedLockedCount)
        assertFalse(doc.text.contains("Buang"))
    }

    @Test
    fun urut_modifiedAt_terbaru_dan_arsip_diberi_tanda() {
        val lama = Note(id = "a", title = "Lama", modifiedAt = 1_000L)
        val baru = Note(id = "b", title = "Baru", modifiedAt = 2_000L, isArchived = true)
        val text = render(listOf(lama, baru), ExportFormat.MARKDOWN).text
        assertTrue(text.indexOf("## Baru") in 0 until text.indexOf("## Lama"))
        assertTrue(text.contains("Diarsipkan"))
    }

    @Test
    fun checklist_markdown_dan_teks_memakai_kotak_centang() {
        val note = Note(
            id = "c", title = "Belanja", type = NoteType.CHECKLIST,
            checklistItems = listOf(ChecklistItem(id = "1", text = "Susu", isChecked = true), ChecklistItem(id = "2", text = "Roti"))
        )
        val md = render(listOf(note), ExportFormat.MARKDOWN).text
        assertTrue(md.contains("- [x] Susu"))
        assertTrue(md.contains("- [ ] Roti"))
        val txt = render(listOf(note), ExportFormat.TEXT).text
        assertTrue(txt.contains("[x] Susu"))
        assertFalse(txt.contains("- [x]"))
    }

    @Test
    fun label_ditulis_di_baris_meta() {
        val note = Note(id = "lb", title = "Berlabel", labels = "Kerja\nRumah")
        assertTrue(render(listOf(note), ExportFormat.TEXT).text.contains("Label: Kerja, Rumah"))
        assertFalse(render(listOf(Note(id = "x")), ExportFormat.TEXT).text.contains("Label:"))
    }

    @Test
    fun judul_kosong_diganti_dan_tanggal_memakai_zona_waktu_yang_diberikan() {
        val doc = render(listOf(Note(id = "n", content = "halo", modifiedAt = 0L, createdAt = 0L)), ExportFormat.MARKDOWN)
        assertTrue(doc.text.contains("## (Tanpa judul)"))
        assertTrue(doc.text.contains("Diubah: 1970-01-01 00:00"))
        assertTrue(NoteExporter.suggestedFileName(ExportFormat.TEXT, 0L).endsWith(".txt"))
    }
}
