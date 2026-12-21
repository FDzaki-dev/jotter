package com.jotter.notes.backup

import com.jotter.notes.data.NoteType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Cadangan sintetis (tanpa data asli): sampah/terkunci/sistem tersaring, checklist, arsip, warna. */
class ColorNoteBackupTest {
    private fun md5(vararg parts: ByteArray) = MessageDigest.getInstance("MD5").run {
        parts.forEach { update(it) }
        digest()
    }

    private fun backup(vararg records: String, header: Int = 28): ByteArray {
        val plain = ByteArrayOutputStream()
        DataOutputStream(plain).use { out ->
            out.write(ByteArray(16))
            records.forEach {
                val bytes = it.toByteArray()
                out.writeInt(bytes.size)
                out.write(bytes)
            }
        }
        val pass = "0000".toByteArray()
        val salt = "ColorNote Fixed Salt".toByteArray()
        val key = md5(pass, salt)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(md5(key, pass, salt)))
        return "NOTE".toByteArray(Charsets.UTF_16BE).copyOf(header) + cipher.doFinal(plain.toByteArray())
    }

    private fun record(id: Int, type: Int = 0, state: Int = 0, locked: Int = 0, space: Int = 0, note: String = "isi") =
        """{"_id":$id,"uuid":"u$id","title":"T$id","note":"$note","type":$type,"active_state":$state,""" +
            """"encrypted":$locked,"space":$space,"color_index":4,"created_date":1000,"modified_date":2000}"""

    @Test
    fun rekaman_dipetakan_dan_disaring() {
        val data = backup(
            """{"auth_token":"rahasia"}""",
            record(1),
            record(2, type = 16, space = 16, note = "[ ] a\\n[V] b"),
            record(3, state = 16),
            record(4, locked = 1),
            record(5, type = 256)
        )
        val result = ColorNoteBackup.read(data, now = 9L)!!
        assertEquals(listOf("T1", "T2"), result.notes.map { it.title })
        assertEquals(1, result.trashed)
        assertEquals(listOf("T3"), result.trashedNotes.map { it.title })
        assertEquals(true, result.trashedNotes[0].isDeleted)
        assertEquals(false, result.notes[0].isDeleted)
        assertEquals(1, result.locked)
        assertEquals(3, result.notes[0].colorIndex)
        assertEquals(2_000L, result.notes[0].modifiedAt)
        assertEquals(NoteType.CHECKLIST, result.notes[1].type)
        assertEquals(listOf(false, true), result.notes[1].checklistItems.map { it.isChecked })
        assertEquals(true, result.notes[1].isArchived)
    }

    @Test
    fun bukan_cadangan_colornote_ditolak() {
        assertNull(ColorNoteBackup.read("halo dunia, ini bukan cadangan apa pun".toByteArray(), now = 1L))
    }

    @Test
    fun header_lebih_pendek_tetap_terbaca_utuh() {
        val result = ColorNoteBackup.read(backup(record(1), record(2), record(3), header = 12), now = 9L)!!
        assertEquals(listOf("T1", "T2", "T3"), result.notes.map { it.title })
    }

    @Test
    fun header_standar_tidak_kehilangan_rekaman() {
        val result = ColorNoteBackup.read(backup(record(1), record(2)), now = 9L)!!
        assertEquals(listOf("T1", "T2"), result.notes.map { it.title })
    }

    @Test
    fun alasan_gagal_dilaporkan() {
        val garbage = "NOTE".toByteArray(Charsets.UTF_16BE).copyOf(28) + ByteArray(48) { it.toByte() }
        assertEquals(ColorNoteFailure.NOT_BACKUP, ColorNoteBackup.readDetailed("bukan cadangan".toByteArray(), now = 1L).failure)
        val outcome = ColorNoteBackup.readDetailed(garbage, now = 1L)
        assertNull(outcome.result)
        assertNotNull(outcome.failure)
    }

    @Test
    fun pesan_menyebut_penyebab_bila_file_gagal() {
        val msg = NoteImporter.describe(ImportSummary(0, 0, 0, 0, 1, reason = ColorNoteBackup.explain(ColorNoteFailure.UNDECRYPTABLE)))
        assertTrue(msg.contains("1 file tidak terbaca") && msg.contains("Penyebab: cadangan tidak bisa dibuka"))
    }

    private fun zipOf(name: String, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(name))
            zip.write(content)
            zip.closeEntry()
        }
        return out.toByteArray()
    }

    @Test
    fun cadangan_dibungkus_zip_tetap_terbaca() {
        val result = ColorNoteBackup.read(zipOf("colornote.backup", backup(record(1), record(2))), now = 9L)!!
        assertEquals(listOf("T1", "T2"), result.notes.map { it.title })
    }

    @Test
    fun zip_tanpa_cadangan_dilaporkan_beserta_awal_file() {
        val data = zipOf("catatan.txt", "halo".toByteArray())
        val outcome = ColorNoteBackup.readDetailed(data, now = 1L)
        assertEquals(ColorNoteFailure.NOT_BACKUP, outcome.failure)
        assertTrue(ColorNoteBackup.explain(outcome.failure, data).contains("504b0304"))
    }

    @Test
    fun sampah_terkunci_dihitung_terkunci_dan_arsip_di_sampah_tidak_tersembunyi() {
        val data = backup(record(1, state = 16, locked = 1), record(2, state = 16, space = 16))
        val result = ColorNoteBackup.read(data, now = 9L)!!
        assertEquals(1, result.locked)
        assertEquals(listOf("T2"), result.trashedNotes.map { it.title })
        assertEquals(false, result.trashedNotes[0].isArchived)
    }

    @Test
    fun pesan_menyebut_jumlah_yang_masuk_sampah() {
        val msg = NoteImporter.describe(ImportSummary(29, 0, 0, 0, 0, importedToTrash = 5))
        assertTrue(msg.startsWith("Impor selesai — 29 catatan ditambahkan"))
        assertTrue(msg.contains("5 di antaranya masuk ke Sampah"))
    }
}
