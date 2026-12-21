package com.jotter.notes.backup

import com.jotter.notes.data.NoteType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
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

    private fun backup(vararg records: String): ByteArray {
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
        return "NOTE".toByteArray(Charsets.UTF_16BE).copyOf(28) + cipher.doFinal(plain.toByteArray())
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
}
