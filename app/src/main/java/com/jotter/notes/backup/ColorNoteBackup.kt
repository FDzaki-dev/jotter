package com.jotter.notes.backup

import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteType
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import java.util.zip.ZipInputStream

internal data class ColorNoteResult(val notes: List<Note>, val trashedNotes: List<Note>, val locked: Int) {
    val trashed: Int get() = trashedNotes.size
}

/** Alasan sebuah cadangan ColorNote tak bisa dibaca; dipakai untuk pesan yang jelas ke pengguna. */
internal enum class ColorNoteFailure { NOT_BACKUP, UNDECRYPTABLE, NO_RECORDS }

internal data class ColorNoteOutcome(val result: ColorNoteResult?, val failure: ColorNoteFailure?)

/** Pembungkus ZIP di sekitar cadangan ColorNote + cuplikan awal file untuk pesan gagal. */
internal object ColorNoteArchive {
    private const val HEAD_PEEK = 4
    private const val MAX_UNZIPPED = 20_000_000
    private const val READ_BUFFER = 8192
    private val ZIP_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

    /** Bila [data] berupa ZIP (cadangan dibungkus), ambil entri pertama yang cadangan ColorNote; selain itu apa adanya. */
    fun unwrap(data: ByteArray): ByteArray {
        val zipped = data.size > ZIP_MAGIC.size && data.copyOf(ZIP_MAGIC.size).contentEquals(ZIP_MAGIC)
        return if (zipped) firstBackupIn(data) ?: data else data
    }

    private fun firstBackupIn(data: ByteArray): ByteArray? {
        var found: ByteArray? = null
        ZipInputStream(ByteArrayInputStream(data)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null && found == null) {
                val bytes = if (entry.isDirectory) null else readLimited(zip)
                if (bytes != null && ColorNoteBackup.isBackup(bytes)) found = bytes
                entry = if (found == null) zip.nextEntry else null
            }
        }
        return found
    }

    private fun readLimited(stream: InputStream): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(READ_BUFFER)
        var tooBig = false
        while (!tooBig) {
            val n = stream.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            tooBig = out.size() > MAX_UNZIPPED
        }
        return if (tooBig) null else out.toByteArray()
    }

    fun headHex(data: ByteArray?): String =
        if (data == null) "" else " [awal file ${data.size} byte: " + data.take(HEAD_PEEK).joinToString("") { "%02x".format(it) } + "]"
}

/**
 * Pembaca cadangan `.backup` ColorNote dengan kata sandi bawaan. Format: header 28 byte ("NOTE" UTF-16),
 * lalu AES-128-CBC (turunan kunci MD5 gaya OpenSSL). Hasil dekripsi: awalan yang
 * dilewati, lalu rekaman [panjang 4 byte][JSON] (dicari dengan sinkron ulang, tak bergantung panjang awalan). Catatan di sampah ColorNote ikut sebagai catatan terhapus (masuk Sampah Jotter). Rekaman pengaturan (berisi token akun) dan rekaman sistem tidak pernah diambil.
 */
internal object ColorNoteBackup {
    private const val HEADER_BYTES = 28
    private const val PASSWORD = "0000"
    private const val SALT = "ColorNote Fixed Salt"
    private const val TYPE_CHECKLIST = 16
    private const val TYPE_SYSTEM = 256
    private const val SPACE_ARCHIVE = 16
    private const val MAX_CHARS = 200_000
    private const val AES_BLOCK = 16
    private const val MAX_HEADER_SCAN = 64
    private val MAGIC = "NOTE".toByteArray(Charsets.UTF_16BE)

    /** Warna ColorNote 1..6 (merah, oranye, kuning, hijau, biru, ungu) ke palet Jotter; lainnya 0. */
    private val COLOR_INDEX = mapOf(1 to 0, 2 to 1, 3 to 2, 4 to 3, 5 to 5, 6 to 7)

    fun isBackup(data: ByteArray): Boolean = data.size > HEADER_BYTES && data.copyOf(MAGIC.size).contentEquals(MAGIC)

    /** null = bukan cadangan ColorNote, kata sandi cadangan bukan bawaan, atau file rusak. */
    fun read(data: ByteArray, now: Long): ColorNoteResult? = readDetailed(data, now).result

    /** Seperti [read], tapi menyertakan alasan gagal bila hasilnya null. */
    fun readDetailed(raw: ByteArray, now: Long): ColorNoteOutcome {
        val data = ColorNoteArchive.unwrap(raw)
        val backup = isBackup(data)
        val records = if (backup) recordsFrom(data) else null
        return when {
            !backup -> ColorNoteOutcome(null, ColorNoteFailure.NOT_BACKUP)
            records == null -> ColorNoteOutcome(null, ColorNoteFailure.UNDECRYPTABLE)
            records.isEmpty() -> ColorNoteOutcome(null, ColorNoteFailure.NO_RECORDS)
            else -> ColorNoteOutcome(build(records, now), null)
        }
    }

    /** Kalimat alasan gagal untuk Snackbar; null = file terlalu besar / tak terbaca. [data] dipakai untuk menampilkan awal file. */
    fun explain(failure: ColorNoteFailure?, data: ByteArray? = null): String = when (failure) {
        ColorNoteFailure.NOT_BACKUP -> "file ini bukan cadangan ColorNote (.backup)" + ColorNoteArchive.headHex(data)
        ColorNoteFailure.UNDECRYPTABLE -> "cadangan tidak bisa dibuka, kemungkinan memakai kata sandi sendiri (bukan bawaan)"
        ColorNoteFailure.NO_RECORDS -> "cadangan terbuka tapi isinya tidak dikenali (versi ColorNote berbeda)"
        null -> "file terlalu besar atau tidak terbaca"
    }

    private fun build(records: List<JSONObject>, now: Long): ColorNoteResult {
        val user = records.filter { it.optInt("type") != TYPE_SYSTEM }
        val (trash, kept) = user.partition { it.optInt("active_state") != 0 }
        val (trashLocked, trashOpen) = trash.partition { it.optInt("encrypted") != 0 }
        val (locked, open) = kept.partition { it.optInt("encrypted") != 0 }
        return ColorNoteResult(
            open.mapNotNull { toNote(it, now, deleted = false) },
            trashOpen.mapNotNull { toNote(it, now, deleted = true) },
            locked.size + trashLocked.size
        )
    }

    /** Coba awal data terenkripsi di 28 dulu, lalu offset lain yang sejajar blok AES (header versi lain). */
    private fun headerOffsets(size: Int): List<Int> =
        (MAGIC.size..MAX_HEADER_SCAN)
            .filter { size - it > 0 && (size - it) % AES_BLOCK == 0 }
            .sortedBy { if (it == HEADER_BYTES) 0 else 1 }

    /**
     * null = tak satu pun offset bisa didekripsi; kosong = terdekripsi tapi tak ada rekaman catatan. Offset yang salah
     * hanya merusak blok pertama, jadi dipilih offset dengan rekaman TERBANYAK (seri = urutan [headerOffsets]).
     */
    private fun recordsFrom(data: ByteArray): List<JSONObject>? =
        headerOffsets(data.size).mapNotNull { decrypt(data, it) }.map { records(it) }.maxByOrNull { it.size }

    private fun derive(previous: ByteArray): ByteArray {
        val md5 = MessageDigest.getInstance("MD5")
        md5.update(previous)
        md5.update(PASSWORD.toByteArray(Charsets.UTF_8))
        md5.update(SALT.toByteArray(Charsets.UTF_8))
        return md5.digest()
    }

    private fun decrypt(data: ByteArray, offset: Int): ByteArray? = try {
        val key = derive(ByteArray(0))
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(derive(key)))
        cipher.doFinal(data, offset, data.size - offset)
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

    private fun toNote(record: JSONObject, now: Long, deleted: Boolean): Note? {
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
            isArchived = !deleted && record.optInt("space") == SPACE_ARCHIVE,
            isDeleted = deleted
        )
    }
}
