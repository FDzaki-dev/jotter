package com.jotter.notes.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.jotter.notes.LaunchActions
import com.jotter.notes.MainActivity
import com.jotter.notes.R
import com.jotter.notes.data.AppDatabase
import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteType
import com.jotter.notes.ui.theme.noteColorFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Id view satu baris catatan di `widget_notes.xml`. */
private class RowIds(val row: Int, val dot: Int, val title: Int, val snippet: Int)

private val ROWS = listOf(
    RowIds(R.id.widget_row0, R.id.widget_dot0, R.id.widget_item_title0, R.id.widget_item_snippet0),
    RowIds(R.id.widget_row1, R.id.widget_dot1, R.id.widget_item_title1, R.id.widget_item_snippet1),
    RowIds(R.id.widget_row2, R.id.widget_dot2, R.id.widget_item_title2, R.id.widget_item_snippet2),
    RowIds(R.id.widget_row3, R.id.widget_dot3, R.id.widget_item_title3, R.id.widget_item_snippet3),
    RowIds(R.id.widget_row4, R.id.widget_dot4, R.id.widget_item_title4, R.id.widget_item_snippet4)
)

private const val TAG = "NoteWidget"
private const val REFRESH_TIMEOUT_MS = 8_000L
private const val DEFAULT_HEIGHT_DP = 180
private const val PADDING_HEIGHT_DP = 24
private const val HEADER_MIN_DP = 40
private const val HEADER_TEXT_DP = 16
private const val HEADER_EXTRA_DP = 12
private const val ROW_MIN_DP = 44
private const val ROW_TEXT_DP = 34
private const val MAX_TEXT_CHARS = 120
private const val REQ_OPEN_APP = 1
private const val REQ_NEW_NOTE = 2
private const val REQ_NEW_CHECKLIST = 3
private const val EMPTY_TITLE = "(Tanpa judul)"
private const val LOCKED_TITLE = "\uD83D\uDD12 Catatan terkunci"

/**
 * Widget layar utama (retensi A2): daftar catatan terbaru + tombol "Catatan baru"/"Checklist baru".
 *
 * Kontrak:
 * - Hanya catatan aktif (bukan arsip/sampah), urut `modifiedAt` terbaru; pin TIDAK mengubah urutan.
 * - Catatan terkunci → teks generik; isi/judul asli TIDAK pernah masuk widget (sama seperti notifikasi pin).
 * - Ketuk baris → `openNoteId` (editor, gerbang PIN catatan terkunci tetap di editor);
 *   tombol → `LaunchActions.ACTION_NEW_NOTE`/`ACTION_NEW_CHECKLIST` (gerbang PIN aplikasi tetap berlaku).
 * - Jumlah baris mengikuti tinggi widget (1–5). Penyegaran: [refresh] dipanggil `MainApplication` saat data berubah.
 */
class NoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refreshAsync(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        refreshAsync(context)
    }

    private fun refreshAsync(context: Context) {
        val appContext = context.applicationContext
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // Batas waktu < batas goAsync (~10 dtk) agar receiver selalu di-finish.
                withTimeoutOrNull(REFRESH_TIMEOUT_MS) { refresh(appContext) }
            } catch (e: Exception) {
                Log.e(TAG, "Gagal memperbarui widget", e)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** Bangun ulang semua widget terpasang dari DB. Murah bila belum ada widget (langsung kembali). */
        suspend fun refresh(context: Context) {
            val ctx = context.applicationContext
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = manager.getAppWidgetIds(ComponentName(ctx, NoteWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val notes = withContext(Dispatchers.IO) {
                AppDatabase.getInstance(ctx).noteDao().observe(archived = false, deleted = false).first()
            }.sortedByDescending { it.modifiedAt }.take(ROWS.size)
            for (id in ids) {
                val rows = visibleRows(ctx, manager.getAppWidgetOptions(id))
                manager.updateAppWidget(id, buildViews(ctx, notes.take(rows)))
            }
        }

        /**
         * Jumlah baris yang muat. Tinggi widget (dp) sudah bebas-densitas; tinggi teks (sp) ikut `fontScale`
         * (Pengaturan > Ukuran font), jadi tinggi header & baris diperkirakan ulang agar baris terbawah tidak terpotong.
         */
        private fun visibleRows(ctx: Context, options: Bundle): Int {
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, DEFAULT_HEIGHT_DP)
            val fontScale = ctx.resources.configuration.fontScale.coerceAtLeast(1f)
            val header = maxOf(HEADER_MIN_DP.toFloat(), HEADER_TEXT_DP * fontScale + HEADER_EXTRA_DP)
            val row = maxOf(ROW_MIN_DP.toFloat(), ROW_TEXT_DP * fontScale)
            return ((heightDp - PADDING_HEIGHT_DP - header) / row).toInt().coerceIn(1, ROWS.size)
        }

        private fun buildViews(ctx: Context, notes: List<Note>): RemoteViews {
            val views = RemoteViews(ctx.packageName, R.layout.widget_notes)
            views.setTextViewText(R.id.widget_title, "Jotter")
            views.setTextViewText(R.id.widget_new_note, "+ Catatan")
            views.setTextViewText(R.id.widget_new_checklist, "\u2611 Checklist")
            views.setTextViewText(R.id.widget_empty, "Belum ada catatan. Ketuk + Catatan untuk mulai menulis.")
            views.setOnClickPendingIntent(R.id.widget_title, activityIntent(ctx, REQ_OPEN_APP, null, null))
            views.setOnClickPendingIntent(
                R.id.widget_new_note, activityIntent(ctx, REQ_NEW_NOTE, LaunchActions.ACTION_NEW_NOTE, null)
            )
            views.setOnClickPendingIntent(
                R.id.widget_new_checklist, activityIntent(ctx, REQ_NEW_CHECKLIST, LaunchActions.ACTION_NEW_CHECKLIST, null)
            )
            views.setViewVisibility(R.id.widget_empty, if (notes.isEmpty()) View.VISIBLE else View.GONE)
            for (i in ROWS.indices) {
                val note = notes.getOrNull(i)
                if (note == null) {
                    views.setViewVisibility(ROWS[i].row, View.GONE)
                } else {
                    bindRow(ctx, views, ROWS[i], note)
                }
            }
            return views
        }

        private fun bindRow(ctx: Context, views: RemoteViews, ids: RowIds, note: Note) {
            val (title, snippet) = describe(note)
            views.setViewVisibility(ids.row, View.VISIBLE)
            views.setTextViewText(ids.dot, "\u25CF")
            views.setTextColor(ids.dot, noteColorFor(note.colorIndex).toArgb())
            views.setTextViewText(ids.title, title)
            views.setTextViewText(ids.snippet, snippet)
            views.setViewVisibility(ids.snippet, if (snippet.isEmpty()) View.GONE else View.VISIBLE)
            views.setOnClickPendingIntent(
                ids.row, activityIntent(ctx, "widget:${note.id}".hashCode(), null, note.id)
            )
        }

        /** Judul + cuplikan satu baris. Catatan terkunci → generik (tidak membocorkan isi). */
        private fun describe(note: Note): Pair<String, String> {
            if (note.isLocked) return LOCKED_TITLE to ""
            if (note.type == NoteType.CHECKLIST) {
                val total = note.checklistItems.size
                val done = note.checklistItems.count { it.isChecked }
                val first = note.checklistItems.firstOrNull()?.text?.trim().orEmpty()
                val title = note.title.trim().ifEmpty { first.ifEmpty { EMPTY_TITLE } }
                val progress = if (total == 0) "" else "$done/$total selesai"
                return title.take(MAX_TEXT_CHARS) to progress
            }
            val lines = note.content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.take(2).toList()
            val head = note.title.trim()
            val result = if (head.isNotEmpty()) {
                head to lines.getOrNull(0).orEmpty()
            } else {
                (lines.getOrNull(0) ?: EMPTY_TITLE) to lines.getOrNull(1).orEmpty()
            }
            return result.first.take(MAX_TEXT_CHARS) to result.second.take(MAX_TEXT_CHARS)
        }

        private fun activityIntent(ctx: Context, requestCode: Int, intentAction: String?, noteId: String?): PendingIntent {
            val intent = Intent(ctx, MainActivity::class.java).apply {
                if (intentAction != null) action = intentAction
                if (noteId != null) putExtra(LaunchActions.EXTRA_OPEN_NOTE_ID, noteId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                ctx, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
