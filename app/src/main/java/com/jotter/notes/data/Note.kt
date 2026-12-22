package com.jotter.notes.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

enum class NoteType { TEXT, CHECKLIST }

/**
 * Pengulangan pengingat. Kode disimpan di kolom `reminderRepeat`: JANGAN ubah angkanya.
 * Kolom itu = kode + 10 x tanggal jangkar; jangkar hanya diisi pada pengingat Bulanan yang sudah digulirkan.
 */
enum class ReminderRepeat(val code: Int, val label: String) {
    NONE(0, "Sekali"), DAILY(1, "Harian"), WEEKLY(2, "Mingguan"), MONTHLY(3, "Bulanan");

    /**
     * Waktu pengingat berikutnya yang LEBIH BESAR dari [now]; [from] sendiri bila sudah di masa depan atau tak berulang.
     * Setiap langkah dihitung dari [from] (bukan dari hasil sebelumnya) agar tanggal 31 tidak "menyusut" ke 28.
     */
    fun next(from: Long, now: Long, anchorDay: Int = 0): Long {
        if (this == NONE || from > now) return from
        var step = 1
        var candidate = shifted(from, step, anchorDay)
        while (candidate <= now && step < MAX_STEPS) {
            step++
            candidate = shifted(from, step, anchorDay)
        }
        return candidate
    }

    /** Waktu kemunculan pada tanggal [day] (mulai dari [from]), atau null bila tidak ada di tanggal itu. */
    fun occurrenceOn(from: Long, day: Calendar, anchorDay: Int = 0): Long? {
        val start = (day.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val candidate = next(from, start.timeInMillis - 1, anchorDay)
        return candidate.takeIf { it >= start.timeInMillis && it < end.timeInMillis }
    }

    /** Isi kolom `reminderRepeat` setelah digulirkan dari [from]: tanggal asli Bulanan ikut disimpan. */
    fun rolledCode(storedCode: Int, from: Long): Int {
        if (this != MONTHLY) return code
        val anchor = anchorDay(storedCode).takeIf { it > 0 }
            ?: Calendar.getInstance().apply { timeInMillis = from }.get(Calendar.DAY_OF_MONTH)
        return code + anchor * ANCHOR_SHIFT
    }

    private fun shifted(from: Long, step: Int, anchorDay: Int): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = from }
        when (this) {
            DAILY -> cal.add(Calendar.DAY_OF_YEAR, step)
            WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, step * DAYS_PER_WEEK)
            else -> {
                cal.add(Calendar.MONTH, step)
                if (anchorDay > 0) {
                    cal.set(Calendar.DAY_OF_MONTH, minOf(anchorDay, cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
                }
            }
        }
        return cal.timeInMillis
    }

    companion object {
        private const val MAX_STEPS = 20_000
        private const val DAYS_PER_WEEK = 7

        private const val ANCHOR_SHIFT = 10

        fun fromCode(code: Int): ReminderRepeat = entries.firstOrNull { it.code == code % ANCHOR_SHIFT } ?: NONE

        fun anchorDay(code: Int): Int = code / ANCHOR_SHIFT
    }
}

/** Label kata per catatan, disimpan di kolom `labels` sebagai satu label per baris. */
object NoteLabels {
    private const val SEPARATOR = "\n"
    private const val MAX_LENGTH = 30
    private const val MAX_COUNT = 10
    private val whitespace = Regex("\\s+")

    fun parse(stored: String): List<String> = stored.split(SEPARATOR).filter { it.isNotBlank() }

    /** Rapikan masukan: buang `#` di depan, satukan spasi, batasi panjang/jumlah, hapus duplikat tanpa beda huruf besar. */
    fun encode(labels: List<String>): String = labels
        .map { it.replace(whitespace, " ").trim().trimStart('#').trim().take(MAX_LENGTH).trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
        .take(MAX_COUNT)
        .joinToString(SEPARATOR)
}

data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    var text: String,
    var isChecked: Boolean = false
)

class Converters {
    @TypeConverter
    fun fromChecklist(items: List<ChecklistItem>): String {
        val arr = JSONArray()
        items.forEach {
            val obj = JSONObject()
            obj.put("id", it.id)
            obj.put("text", it.text)
            obj.put("isChecked", it.isChecked)
            arr.put(obj)
        }
        return arr.toString()
    }

    @TypeConverter
    fun toChecklist(data: String): List<ChecklistItem> {
        if (data.isBlank()) return emptyList()
        val arr = JSONArray(data)
        return (0 until arr.length()).map {
            val obj = arr.getJSONObject(it)
            ChecklistItem(obj.getString("id"), obj.getString("text"), obj.getBoolean("isChecked"))
        }
    }

    @TypeConverter
    fun fromNoteType(type: NoteType): String = type.name

    @TypeConverter
    fun toNoteType(value: String): NoteType = if (value == "CHECKLIST") NoteType.CHECKLIST else NoteType.TEXT
}

@Entity(tableName = "notes")
@TypeConverters(Converters::class)
data class Note(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    var title: String = "",
    var content: String = "",
    var type: NoteType = NoteType.TEXT,
    var checklistItems: List<ChecklistItem> = emptyList(),
    var colorIndex: Int = 0,
    var createdAt: Long = System.currentTimeMillis(),
    var modifiedAt: Long = System.currentTimeMillis(),
    var reminderAt: Long? = null,
    var isArchived: Boolean = false,
    var isDeleted: Boolean = false,
    var isLocked: Boolean = false,
    var isPinned: Boolean = false,
    var reminderRepeat: Int = 0,
    var labels: String = ""
) {
    /** Kosong untuk catatan terkunci: isinya tidak boleh bisa ditebak lewat pencarian. */
    fun searchableText(): String = if (isLocked) "" else
        (title + " " + content + " " + checklistItems.joinToString(" ") { it.text } + " " + labels).lowercase()
}
