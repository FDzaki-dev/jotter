package com.jotter.notes.backup

import android.content.Context
import android.net.Uri
import com.jotter.notes.data.AppDatabase
import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteLabels
import com.jotter.notes.data.NoteType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Format file ekspor catatan yang bisa dibaca aplikasi lain (beda dari backup JSON yang untuk pemulihan di Jotter). */
enum class ExportFormat(val extension: String, val mimeType: String) {
    MARKDOWN("md", "text/markdown"),
    TEXT("txt", "text/plain")
}

/** Hasil [NoteExporter.render]: teks siap tulis + jumlah catatan yang diekspor / dilewati karena terkunci. */
data class ExportDocument(val text: String, val exportedCount: Int, val skippedLockedCount: Int)

sealed class ExportResult {
    data class Success(val noteCount: Int, val skippedLockedCount: Int) : ExportResult()
    data class Error(val message: String) : ExportResult()
}

/**
 * Ekspor catatan ke satu file Markdown/Teks lewat Storage Access Framework (user memilih lokasi; tanpa izin tambahan).
 *
 * Kontrak:
 * - Isi = catatan aktif + arsip. Sampah TIDAK ikut. Urut `modifiedAt` terbaru.
 * - Catatan terkunci DILEWATI sepenuhnya (isi asli tidak pernah ditulis ke file yang bisa dibuka app lain — sama
 *   prinsipnya dengan [BackupManager]); jumlahnya dilaporkan ke user.
 * - [render] murni (tanpa Android/DB) supaya format bisa diuji unit; I/O hanya di [export].
 * - Isi catatan ditulis apa adanya (tanpa escape Markdown).
 */
object NoteExporter {
    private const val EMPTY_TITLE = "(Tanpa judul)"
    private const val TXT_SEPARATOR = "----------------------------------------"

    fun suggestedFileName(format: ExportFormat, now: Long = System.currentTimeMillis()): String {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(now)
        return "jotter_catatan_$ts.${format.extension}"
    }

    fun render(
        notes: List<Note>,
        format: ExportFormat,
        exportedAt: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): ExportDocument {
        val visible = notes.filter { !it.isDeleted }
        val exportable = visible.filter { !it.isLocked }.sortedByDescending { it.modifiedAt }
        val skipped = visible.size - exportable.size
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { this.timeZone = timeZone }
        val sb = StringBuilder()
        val header = "Diekspor: ${dateFormat.format(exportedAt)} · ${exportable.size} catatan"
        if (format == ExportFormat.MARKDOWN) {
            sb.append("# Jotter — Ekspor Catatan\n\n").append(header).append("\n\n---\n\n")
        } else {
            sb.append("JOTTER — EKSPOR CATATAN\n").append(header).append("\n\n").append(TXT_SEPARATOR).append("\n\n")
        }
        exportable.forEach { appendNote(sb, it, format, dateFormat) }
        return ExportDocument(sb.toString(), exportable.size, skipped)
    }

    private fun appendNote(sb: StringBuilder, note: Note, format: ExportFormat, dateFormat: SimpleDateFormat) {
        val markdown = format == ExportFormat.MARKDOWN
        val title = note.title.trim().ifEmpty { EMPTY_TITLE }
        val meta = mutableListOf("Diubah: ${dateFormat.format(note.modifiedAt)}", "Dibuat: ${dateFormat.format(note.createdAt)}")
        if (note.isPinned) meta.add("Disematkan")
        if (note.isArchived) meta.add("Diarsipkan")
        note.reminderAt?.let { meta.add("Pengingat: ${dateFormat.format(it)}") }
        val labels = NoteLabels.parse(note.labels)
        if (labels.isNotEmpty()) meta.add("Label: ${labels.joinToString(", ")}")
        val metaLine = meta.joinToString(" · ")

        sb.append(if (markdown) "## $title\n" else "$title\n")
        sb.append(if (markdown) "_${metaLine}_\n\n" else "$metaLine\n\n")
        if (note.content.isNotBlank()) sb.append(note.content.trimEnd()).append("\n\n")
        if (note.type == NoteType.CHECKLIST && note.checklistItems.isNotEmpty()) {
            note.checklistItems.forEach { item ->
                val box = if (item.isChecked) "[x]" else "[ ]"
                val text = item.text.replace('\n', ' ')
                sb.append(if (markdown) "- $box $text\n" else "$box $text\n")
            }
            sb.append("\n")
        }
        sb.append(if (markdown) "---\n\n" else "$TXT_SEPARATOR\n\n")
    }

    /** Ambil catatan dari DB, render, lalu tulis ke [uri] (hasil `CreateDocument`; mode "wt" = timpa isi). */
    suspend fun export(context: Context, uri: Uri, format: ExportFormat): ExportResult {
        return try {
            withContext(Dispatchers.IO) {
                val notes = AppDatabase.getInstance(context).noteDao().getAllForBackup()
                val doc = render(notes, format, System.currentTimeMillis())
                val stream = context.applicationContext.contentResolver.openOutputStream(uri, "wt")
                if (stream == null) {
                    ExportResult.Error("Gagal membuka file tujuan")
                } else {
                    stream.use { it.write(doc.text.toByteArray(Charsets.UTF_8)) }
                    ExportResult.Success(doc.exportedCount, doc.skippedLockedCount)
                }
            }
        } catch (e: Exception) {
            ExportResult.Error(e.message ?: "Gagal mengekspor catatan")
        }
    }
}
