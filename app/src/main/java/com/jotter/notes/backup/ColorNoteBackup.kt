package com.jotter.notes.backup

import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteType
import org.json.JSONException
import org.json.JSONObject
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

internal data class ColorNoteResult(val notes: List<Note>, val trashed: Int, val locked: Int)

/**
 * Pembaca cadangan `.backup` ColorNote dengan kata sandi bawaan. Format: header 28 byte ("NOTE" UTF-16),
 * lalu AES-128-CBC (turunan kunci MD5 gaya OpenSSL). Hasil dekripsi: awalan yang
 * dilewati, lalu rekaman [panjang 4 byte][JSON] (dicari dengan sinkron ulang, tak bergantung panjang awalan). Rekaman pengaturan (berisi token akun) dan rekaman sistem tidak pernah diambil.
 */
internal object ColorNoteBackup {
    private const val HEADER_BYTES = 28
    private const val PASSWORD = "0000"
    private const val SALT = "ColorNote Fixed Salt"
    private const val TYPE_CHECKLIST = 16
    private const val TYPE_SYSTEM = 256
    private const val SPACE_ARCHIVE = 16
    private const val MAX_CHARS = 200_000
    private val MAGIC = "NOTE".toByteArray(Charsets.UTF_16BE)

    /** Warna ColorNote 1..6 (merah, oranye, kuning, hijau, biru, ungu) ke palet Jotter; lainnya 0. */
    private val COLOR_INDEX = mapOf(1 to 0, 2 to 1, 3 to 2, 4 to 3, 5 to 5, 6 to 7)

    fun isBackup(data: ByteArray): Boolean = data.size > HEADER_BYTES && data.copyOf(MAGIC.size).contentEquals(MAGIC)

    /** null = bukan cadangan ColorNote, kata sandi cadangan bukan bawaan, atau file rusak. */
    fun read(data: ByteArray, now: Long): ColorNoteResult? {
        val plain = if (isBackup(data)) decrypt(data) else null
        val records = plain?.let { records(it) }.orEmpty()
        if (records.isEmpty()) return null
        val user = records.filter { it.optInt("type") != TYPE_SYSTEM }
        val (trash, kept) = user.partition { it.optInt("active_state") != 0 }
        val (locked, open) = kept.partition { it.optInt("encrypted") != 0 }
        return ColorNoteResult(open.mapNotNull { toNote(it, now) }, trash.size, locked.size)
    }

    private fun derive(previous: ByteArray): ByteArray {
        val md5 = MessageDigest.getInstance("MD5")
        md5.update(previous)
        md5.update(PASSWORD.toByteArray(Charsets.UTF_8))
        md5.update(SALT.toByteArray(Charsets.UTF_8))
        return md5.digest()
    }

    private fun decrypt(data: ByteArray): ByteArray? = try {
        val key = derive(ByteArray(0))
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(derive(key)))
        cipher.doFinal(data, HEADER_BYTES, data.size - HEADER_BYTES)
    } catch (e: GeneralSecurityException) {
        null
    }

    private fun records(plain: ByteArray): List<JSONObject> {
        val out = mutableListOf<JSONObject>()
        var pos = 0
        while (pos + Int.SIZE_BYTES < plain.size) {
            val length = lengthAt(plain, pos)
            val record = recordAt(plain, pos + Int.SIZE_BYTES, length)
            if (record != null) out.add(record)
            pos += if (record != null) Int.SIZE_BYTES + length else 1
        }
        return out.filter { it.has("_id") && it.has("note") }
    }

    private fun recordAt(plain: ByteArray, start: Int, length: Int): JSONObject? {
        val framed = length > 1 && plain[start] == '{'.code.toByte() && plain[start + length - 1] == '}'.code.toByte()
        return if (framed) parse(String(plain, start, length, Charsets.UTF_8)) else null
    }

    /** Panjang rekaman di [pos], atau 0 bila sudah habis / tidak masuk akal. */
    private fun lengthAt(plain: ByteArray, pos: Int): Int {
        val room = plain.size - pos - Int.SIZE_BYTES
        val length = if (room > 0) ByteBuffer.wrap(plain, pos, Int.SIZE_BYTES).int else 0
        return if (length in 1..room.coerceAtLeast(0)) length else 0
    }

    private fun parse(json: String): JSONObject? = try {
        JSONObject(json)
    } catch (e: JSONException) {
        null
    }

    private fun toNote(record: JSONObject, now: Long): Note? {
        val title = record.optString("title", "").trim()
        val body = record.optString("note", "").trimEnd()
        if (title.isEmpty() && body.isEmpty()) return null
        val items = if (record.optInt("type") == TYPE_CHECKLIST) NoteImporter.parseChecklistLines(body) else null
        val created = record.optLong("created_date", 0L).takeIf { it > 0 } ?: now
        val uuid = record.optString("uuid", "").ifEmpty { "$created $title" }
        return Note(
            id = stableId("colornote", uuid),
            title = title.take(MAX_CHARS),
            content = if (items == null) body.take(MAX_CHARS) else "",
            type = if (items == null) NoteType.TEXT else NoteType.CHECKLIST,
            checklistItems = items.orEmpty(),
            colorIndex = COLOR_INDEX[record.optInt("color_index")] ?: 0,
            createdAt = created,
            modifiedAt = record.optLong("modified_date", 0L).takeIf { it > 0 } ?: created,
            isArchived = record.optInt("space") == SPACE_ARCHIVE
        )
    }
}
