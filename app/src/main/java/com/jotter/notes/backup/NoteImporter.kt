package com.jotter.notes.backup

import android.content.ContentResolver
import android.content.Context
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.provider.OpenableColumns
import com.jotter.notes.data.AppDatabase
import com.jotter.notes.data.ChecklistItem
import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteDao
import com.jotter.notes.data.NoteType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipInputStream

/** Sumber impor. KEEP = Google Keep (Takeout: ZIP atau file .json). TEXT = file teks/Markdown. COLORNOTE = cadangan .backup. */
enum class ImportSource { KEEP, TEXT, COLORNOTE }

data class ImportSummary(
    val imported: Int,
    val skippedExisting: Int,
    val skippedTrashed: Int,
    val attachmentsIgnored: Int,
    val unreadableFiles: Int,
    val skippedLocked: Int = 0,
    val failedNotes: Int = 0,
    val reason: String? = null,
    val importedToTrash: Int = 0
)

/** Field Google Keep (Takeout JSON) yang dipakai; dipisah dari parsing org.json agar pemetaan bisa diuji unit. */
internal data class KeepFields(
    val title: String,
    val text: String,
    val items: List<ChecklistItem>,
    val color: String?,
    val pinned: Boolean,
    val archived: Boolean,
    val trashed: Boolean,
    val createdUsec: Long,
    val editedUsec: Long,
    val labels: List<String>,
    val hasAttachments: Boolean
)

private class Counter {
    var imported = 0
    var existing = 0
    var trashed = 0
    var attachments = 0
    var unreadable = 0
    var locked = 0
    var failed = 0
    var toTrash = 0
    var reason: String? = null
}

private const val MAX_NOTES = 5_000
private const val MAX_ENTRY_BYTES = 5_000_000
private const val MAX_BACKUP_BYTES = 20_000_000
private const val MAX_TEXT_CHARS = 200_000
private const val MAX_REASON_CHARS = 80

/** Ringkas sebuah error jadi satu baris untuk pesan ke pengguna. */
private fun reasonOf(e: Throwable): String = "${e.javaClass.simpleName}: ${e.message.orEmpty().take(MAX_REASON_CHARS)}"
private const val READ_BUFFER_BYTES = 8_192
private const val USEC_PER_MS = 1_000L
private const val COLOR_DEFAULT = 0
private const val ID_TEXT_PREFIX_CHARS = 200

/** Warna Keep → indeks `NoteColors` Jotter (Merah, Oranye, Kuning, Hijau, Toska, Biru, Nila, Ungu, Merah Muda). */
private val KEEP_COLOR_INDEX = mapOf(
    "RED" to 0, "ORANGE" to 1, "BROWN" to 1, "YELLOW" to 2, "GREEN" to 3, "TEAL" to 4,
    "BLUE" to 5, "CERULEAN" to 6, "DARK_BLUE" to 6, "PURPLE" to 7, "PINK" to 8
)
private val ZIP_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
private val CHECKLIST_LINE = Regex("""^\s*(?:[-*]\s*)?\[([ xXvV])]\s?(.*)$""")

/** Pemetaan murni Google Keep → [Note]. */
internal object KeepNotes {

    internal fun parseKeepJson(text: String): KeepFields? {
        val obj = try {
            JSONObject(text)
        } catch (e: JSONException) {
            return null
        }
        if (!obj.has("textContent") && !obj.has("listContent") && !obj.has("title")) return null
        val list = obj.optJSONArray("listContent")
        val items: List<ChecklistItem> = if (list == null) emptyList() else (0 until list.length()).mapNotNull { i ->
            val item = list.optJSONObject(i)
            val itemText = item?.optString("text", "").orEmpty()
            if (item == null || itemText.isBlank()) null else ChecklistItem(text = itemText, isChecked = item.optBoolean("isChecked", false))
        }
        val labelArray = obj.optJSONArray("labels")
        val labels: List<String> = if (labelArray == null) emptyList() else (0 until labelArray.length()).mapNotNull { i ->
            labelArray.optJSONObject(i)?.optString("name", "")?.takeIf { it.isNotBlank() }
        }
        val attachments = obj.optJSONArray("attachments")
        return KeepFields(
            title = obj.optString("title", ""),
            text = obj.optString("textContent", ""),
            items = items,
            color = obj.optString("color", "DEFAULT"),
            pinned = obj.optBoolean("isPinned", false),
            archived = obj.optBoolean("isArchived", false),
            trashed = obj.optBoolean("isTrashed", false),
            createdUsec = obj.optLong("createdTimestampUsec", 0L),
            editedUsec = obj.optLong("userEditedTimestampUsec", 0L),
            labels = labels,
            hasAttachments = attachments != null && attachments.length() > 0
        )
    }

    /** Warna Keep → indeks palet Jotter (`NoteColors`). Tak dikenal/DEFAULT/GRAY → warna bawaan catatan baru Jotter (0). */
    internal fun keepColorIndex(name: String?): Int = KEEP_COLOR_INDEX[name?.uppercase()] ?: COLOR_DEFAULT

    internal fun usecToMs(usec: Long, fallback: Long): Long = if (usec > 0) usec / USEC_PER_MS else fallback

    internal fun buildKeepNote(f: KeepFields, now: Long): Note {
        val created = usecToMs(f.createdUsec, now)
        val modified = usecToMs(f.editedUsec, created)
        val labelLine = f.labels.joinToString(" ") { "#" + it.trim().replace(' ', '_') }
        val body = f.text.trimEnd()
        val content = listOf(body, labelLine).filter { it.isNotEmpty() }.joinToString("\n\n").take(MAX_TEXT_CHARS)
        val id = stableId("keep", f.createdUsec.toString(), f.title, f.text.take(ID_TEXT_PREFIX_CHARS), f.items.size.toString())
        return Note(
            id = id,
            title = f.title.trim().take(MAX_TEXT_CHARS),
            content = content,
            type = if (f.items.isNotEmpty()) NoteType.CHECKLIST else NoteType.TEXT,
            checklistItems = f.items,
            colorIndex = keepColorIndex(f.color),
            createdAt = created,
            modifiedAt = modified,
            isArchived = f.archived,
            isPinned = f.pinned
        )
    }
}

/** Id deterministik (UUID v3) dari bagian-bagian isi: impor ulang menghasilkan id yang sama. */
internal fun stableId(vararg parts: String): String =
    UUID.nameUUIDFromBytes(parts.joinToString("\u0001").toByteArray(Charsets.UTF_8)).toString()

/**
 * Impor catatan dari aplikasi lain (retensi B3). File dipilih user lewat SAF (tanpa izin tambahan).
 *
 * Kontrak:
 * - KEEP: Google Takeout (semua file .json di folder Keep, dalam ZIP atau terpisah). Teks, daftar centang, warna, pin, arsip,
 *   waktu buat/ubah diambil; label ditambahkan sebagai baris `#label` di akhir isi (Jotter belum punya label);
 *   catatan SAMPAH Keep dilewati; lampiran (gambar/audio) TIDAK diimpor, hanya dihitung.
 * - TEXT: satu file .txt/.md = satu catatan (judul = nama file); file/ZIP berisi baris `[ ]`/`[V]`/`[x]`
 *   (gaya ColorNote & Markdown) semuanya → jadi checklist.
 * - COLORNOTE: cadangan `.backup` berkata sandi bawaan, lihat [ColorNoteBackup].
 * - Idempoten: id catatan diturunkan deterministik dari isi, jadi impor ulang file yang sama MELEWATI catatan yang
 *   sudah ada (tidak menimpa suntingan di Jotter, tidak menggandakan).
 * - Batas: 5.000 catatan per impor, 5 MB per file, isi 200.000 karakter per catatan.
 */
object NoteImporter {

    private const val EMPTY_FALLBACK = ""

    suspend fun importFiles(context: Context, uris: List<Uri>, source: ImportSource): ImportSummary =
        withContext(Dispatchers.IO) {
            val dao = AppDatabase.getInstance(context).noteDao()
            val resolver = context.applicationContext.contentResolver
            val counter = Counter()
            val now = System.currentTimeMillis()
            for (uri in uris) {
                if (counter.imported + counter.existing >= MAX_NOTES) break
                try {
                    importUri(resolver, dao, uri, source, now, counter)
                } catch (e: Exception) {
                    counter.unreadable++
                    counter.reason = counter.reason ?: reasonOf(e)
                }
            }
            ImportSummary(
                counter.imported, counter.existing, counter.trashed, counter.attachments, counter.unreadable, counter.locked,
                counter.failed, counter.reason, counter.toTrash
            )
        }

    fun describe(summary: ImportSummary): String {
        if (summary == ImportSummary(0, 0, 0, 0, 0)) return "Tidak ada catatan yang bisa diimpor dari file itu"
        val parts = mutableListOf("Impor selesai — ${summary.imported} catatan ditambahkan")
        if (summary.importedToTrash > 0) parts.add("${summary.importedToTrash} di antaranya masuk ke Sampah")
        if (summary.skippedExisting > 0) parts.add("${summary.skippedExisting} sudah ada (dilewati)")
        if (summary.skippedTrashed > 0) parts.add("${summary.skippedTrashed} di sampah dilewati")
        if (summary.skippedLocked > 0) parts.add("${summary.skippedLocked} terkunci di ColorNote dilewati")
        if (summary.attachmentsIgnored > 0) parts.add("${summary.attachmentsIgnored} punya lampiran (lampiran tidak diimpor)")
        if (summary.unreadableFiles > 0) parts.add("${summary.unreadableFiles} file tidak terbaca")
        if (summary.failedNotes > 0) parts.add("${summary.failedNotes} catatan gagal disimpan")
        summary.reason?.let { parts.add("Penyebab: $it") }
        return parts.joinToString(" · ")
    }

    private suspend fun importUri(
        resolver: ContentResolver, dao: NoteDao, uri: Uri, source: ImportSource, now: Long, counter: Counter
    ) {
        val displayName = queryDisplayName(resolver, uri)
        val raw = resolver.openInputStream(uri)
        if (raw == null) {
            counter.unreadable++
            return
        }
        raw.use { input ->
            if (source == ImportSource.COLORNOTE) {
                importColorNote(dao, input, now, counter)
                return
            }
            val buffered = BufferedInputStream(input)
            buffered.mark(ZIP_MAGIC.size)
            val head = ByteArray(ZIP_MAGIC.size)
            val read = buffered.read(head)
            buffered.reset()
            if (read == ZIP_MAGIC.size && head.contentEquals(ZIP_MAGIC)) {
                importZip(dao, buffered, source, now, counter)
            } else {
                val bytes = readCapped(buffered)
                if (bytes == null) counter.unreadable++ else importEntry(dao, source, displayName, bytes, now, counter)
            }
        }
    }

    private suspend fun importZip(dao: NoteDao, input: InputStream, source: ImportSource, now: Long, counter: Counter) {
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null && counter.imported + counter.existing < MAX_NOTES) {
                val name = entry.name
                if (!entry.isDirectory && acceptsEntry(source, name)) {
                    val bytes = readCapped(zip)
                    if (bytes == null) {
                        counter.unreadable++
                    } else {
                        importEntry(dao, source, name.substringAfterLast('/'), bytes, now, counter)
                    }
                }
                entry = zip.nextEntry
            }
        }
    }

    private fun acceptsEntry(source: ImportSource, name: String): Boolean {
        val lower = name.lowercase()
        return when (source) {
            ImportSource.KEEP -> lower.endsWith(".json")
            ImportSource.COLORNOTE -> false
            ImportSource.TEXT -> lower.endsWith(".txt") || lower.endsWith(".md") || lower.endsWith(".markdown")
        }
    }

    private suspend fun importEntry(
        dao: NoteDao, source: ImportSource, name: String, bytes: ByteArray, now: Long, counter: Counter
    ) {
        val text = String(bytes, Charsets.UTF_8)
        val note: Note? = when (source) {
            ImportSource.KEEP -> keepNoteOrCount(text, now, counter)
            ImportSource.COLORNOTE -> null
            ImportSource.TEXT -> if (text.isBlank()) null else buildTextNote(name, text, now)
        }
        if (note != null) save(dao, note, counter)
    }

    private suspend fun importColorNote(dao: NoteDao, input: InputStream, now: Long, counter: Counter) {
        val bytes = readCapped(input, MAX_BACKUP_BYTES)
        val outcome = bytes?.let { ColorNoteBackup.readDetailed(it, now) }
        val result = outcome?.result
        if (result == null) {
            counter.unreadable++
            counter.reason = counter.reason ?: ColorNoteBackup.explain(outcome?.failure, bytes)
            return
        }
        counter.locked += result.locked
        for (note in result.notes.take(MAX_NOTES)) save(dao, note, counter)
        for (note in result.trashedNotes.take(MAX_NOTES)) {
            val before = counter.imported
            save(dao, note, counter)
            if (counter.imported > before) counter.toTrash++
        }
    }

    private suspend fun save(dao: NoteDao, note: Note, counter: Counter) {
        try {
            if (dao.getById(note.id) != null) {
                counter.existing++
            } else {
                dao.upsert(note)
                counter.imported++
            }
        } catch (e: SQLiteException) {
            counter.failed++
            counter.reason = counter.reason ?: reasonOf(e)
        }
    }

    /** Parse satu JSON Keep → [Note], atau null (dan menaikkan penghitung yang sesuai) bila tak bisa/sampah. */
    private fun keepNoteOrCount(text: String, now: Long, counter: Counter): Note? {
        val fields = KeepNotes.parseKeepJson(text)
        return when {
            fields == null -> {
                counter.unreadable++
                null
            }
            fields.trashed -> {
                counter.trashed++
                null
            }
            else -> {
                if (fields.hasAttachments) counter.attachments++
                KeepNotes.buildKeepNote(fields, now)
            }
        }
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String {
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        return name ?: uri.lastPathSegment ?: EMPTY_FALLBACK
    }

    /** Baca penuh dengan batas [limit]; null bila melebihi batas. */
    private fun readCapped(stream: InputStream, limit: Int = MAX_ENTRY_BYTES): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(READ_BUFFER_BYTES)
        while (true) {
            val n = stream.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > limit) return null
        }
        return out.toByteArray()
    }

    /** `[ ] a` / `[V] b` / `- [x] c` pada SEMUA baris tak-kosong → daftar centang; selain itu null. */
    internal fun parseChecklistLines(text: String): List<ChecklistItem>? {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return null
        val items = lines.map { line ->
            val match = CHECKLIST_LINE.matchEntire(line) ?: return null
            ChecklistItem(text = match.groupValues[2].trim(), isChecked = match.groupValues[1].lowercase() in setOf("x", "v"))
        }
        return items.filter { it.text.isNotEmpty() }.ifEmpty { null }
    }

    internal fun titleFromFileName(name: String): String = name.substringBeforeLast('.', name).trim()

    internal fun buildTextNote(fileName: String, content: String, now: Long): Note {
        val items = parseChecklistLines(content)
        return Note(
            id = stableId("txt", fileName, content),
            title = titleFromFileName(fileName).take(MAX_TEXT_CHARS),
            content = if (items == null) content.trimEnd().take(MAX_TEXT_CHARS) else "",
            type = if (items == null) NoteType.TEXT else NoteType.CHECKLIST,
            checklistItems = items ?: emptyList(),
            createdAt = now,
            modifiedAt = now
        )
    }
}
