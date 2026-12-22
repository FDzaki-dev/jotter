package com.jotter.notes.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteType
import com.jotter.notes.data.ReminderRepeat

object ReminderScheduler {
    // Isi ikut dikirim sebagai extra alarm dan notifikasi: catatan panjang bisa melampaui batas Binder.
    private const val MAX_BODY_CHARS = 500

    fun schedule(context: Context, note: Note) {
        // Catatan di Sampah tidak boleh memasang alarm (mis. disunting lalu disimpan dari layar Sampah).
        val stored = note.reminderAt?.takeUnless { note.isDeleted } ?: return
        val now = System.currentTimeMillis()
        // Pengingat berulang yang terlewat (HP mati/app tak dibuka) digulirkan ke kemunculan berikutnya.
        val reminderAt = ReminderRepeat.fromCode(note.reminderRepeat).next(stored, now, ReminderRepeat.anchorDay(note.reminderRepeat))
        if (reminderAt < now) return
        val title = if (note.isLocked) "Jotter" else note.title.ifEmpty { "Jotter" }
        val body = when {
            note.isLocked -> "Catatan terkunci memiliki pengingat"
            note.type == NoteType.CHECKLIST -> "Anda memiliki checklist yang perlu diselesaikan"
            else -> note.content.take(MAX_BODY_CHARS)
        }
        scheduleAt(context, note.id, title, body, reminderAt)
    }

    /** Memasang satu alarm pengingat pada [triggerAt]; dipakai jadwal normal dan aksi Tunda. */
    fun scheduleAt(context: Context, noteId: String, title: String, body: String, triggerAt: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_NOTE_ID, noteId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, noteId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } catch (e: SecurityException) {
            // exact alarm permission not granted - fall back to inexact
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context, noteId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, noteId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
