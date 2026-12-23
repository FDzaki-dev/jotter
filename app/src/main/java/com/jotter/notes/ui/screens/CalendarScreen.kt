package com.jotter.notes.ui.screens

import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.OutlinedTextField
import com.jotter.notes.ui.components.FieldShape
import com.jotter.notes.ui.components.reliefFieldColors
import com.jotter.notes.ui.components.ReliefListItem
import com.jotter.notes.ui.components.ReliefTextButton
import androidx.compose.foundation.shape.RoundedCornerShape
import com.jotter.notes.ui.theme.LocalRelief
import com.jotter.notes.ui.theme.instantPress
import com.jotter.notes.ui.theme.rememberPressState
import com.jotter.notes.ui.theme.zAccentWell
import com.jotter.notes.ui.theme.zClickable
import com.jotter.notes.ui.theme.zRecessed
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jotter.notes.data.Note
import com.jotter.notes.data.ReminderRepeat
import com.jotter.notes.ui.components.JotterHeader
import com.jotter.notes.ui.components.NoWindowInsets
import com.jotter.notes.ui.theme.JotterSecondaryLabel
import com.jotter.notes.ui.theme.noteColorFor
import com.jotter.notes.viewmodel.NotesViewModel
import java.util.Calendar
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun CalendarScreen(
    viewModel: NotesViewModel = viewModel(),
    onOpenNote: (String) -> Unit
) {
    val context = LocalContext.current
    var newReminderAt by remember { mutableStateOf<Long?>(null) }
    var newReminderTitle by remember { mutableStateOf("") }
    val reminders by viewModel.reminderNotes.collectAsStateWithLifecycle()
    var monthCursor by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedDay by remember { mutableStateOf(Calendar.getInstance()) }

    fun sameDay(a: Calendar, millis: Long): Boolean {
        val b = Calendar.getInstance().apply { timeInMillis = millis }
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }

    val dayEntries = remember(reminders, selectedDay) { calendarEntries(selectedDay, reminders) }
    val markedDays = remember(reminders, monthCursor) { calendarMarkedDays(monthCursor, reminders) }

    val summary = remember(dayEntries.size) {
        if (dayEntries.isEmpty()) "Tidak ada pengingat di tanggal ini" else "${dayEntries.size} pengingat di tanggal ini"
    }

    // Pasang pengingat langsung: tanpa membuka editor; judul boleh dikosongkan.
    newReminderAt?.let { initial ->
        ReminderPickerSheet(
            initial = initial,
            initialRepeat = ReminderRepeat.NONE.code,
            onClear = { newReminderAt = null },
            onConfirm = { millis, repeat ->
                if (repeat == ReminderRepeat.NONE.code && millis <= System.currentTimeMillis()) {
                    Toast.makeText(context, "Waktu itu sudah lewat", Toast.LENGTH_SHORT).show()
                } else {
                    val title = newReminderTitle.trim().ifEmpty { "Pengingat" }
                    viewModel.saveNote(Note(title = title, reminderAt = millis, reminderRepeat = repeat), null)
                    newReminderAt = null
                    Toast.makeText(context, "Pengingat diatur", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { newReminderAt = null },
            titleField = {
                OutlinedTextField(
                    value = newReminderTitle,
                    onValueChange = { newReminderTitle = it },
                    placeholder = { Text("Ingatkan apa? (opsional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .zRecessed(LocalRelief.current, FieldShape),
                    shape = FieldShape,
                    colors = reliefFieldColors(),
                    singleLine = true
                )
            }
        )
    }

    Scaffold(
        contentWindowInsets = NoWindowInsets,
        topBar = { JotterHeader(title = "Kalender", subtitle = summary) }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(52.dp)
                        .zClickable(CircleShape, { monthCursor = (monthCursor.clone() as Calendar).apply { add(Calendar.MONTH, -1) } }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ChevronLeft, "Bulan sebelumnya")
                }
                val monthFmt = remember {
                    java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.forLanguageTag("id-ID"))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(monthFmt.format(monthCursor.time), style = MaterialTheme.typography.titleLarge)
                    val today = Calendar.getInstance()
                    val isCurrentMonth = monthCursor.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                        monthCursor.get(Calendar.MONTH) == today.get(Calendar.MONTH)
                    if (!isCurrentMonth || !sameDay(selectedDay, System.currentTimeMillis())) {
                        ReliefTextButton(
                            onClick = { monthCursor = Calendar.getInstance(); selectedDay = Calendar.getInstance() }
                        ) { Text("Hari Ini", style = MaterialTheme.typography.labelMedium) }
                    }
                }
                Box(
                    Modifier
                        .size(52.dp)
                        .zClickable(CircleShape, { monthCursor = (monthCursor.clone() as Calendar).apply { add(Calendar.MONTH, 1) } }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ChevronRight, "Bulan berikutnya")
                }
            }

            val firstOfMonth = (monthCursor.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
            val startOffset = calendarStartOffset(firstOfMonth)
            val daysInMonth = monthCursor.getActualMaximum(Calendar.DAY_OF_MONTH)
            val cells = (0 until startOffset).map { null } + (1..daysInMonth).map { it }
            // Padding trailing null agar SEMUA baris (termasuk baris terakhir yg gak penuh) selalu
            // 7 elemen - weight(1f) di Row bawah bakal salah bagi lebar kalau baris terakhir cuma
            // berisi 2-3 sel (itu penyebab "anomali circle besar" yang dilaporkan: circle utk
            // tanggal 30-31 ke-render ~3.5x lebih lebar dari seharusnya).
            val paddedCells = cells + List((7 - cells.size % 7) % 7) { null }

            Column(Modifier.padding(horizontal = 12.dp)) {
                listOf("S", "S", "R", "K", "J", "S", "M").let {
                    Row(Modifier.fillMaxWidth()) {
                        it.forEach { d -> Text(d, Modifier.weight(1f), textAlign = TextAlign.Center, color = JotterSecondaryLabel) }
                    }
                }
                paddedCells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(4.dp), contentAlignment = Alignment.Center) {
                                if (day != null) {
                                    val cal = (monthCursor.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }
                                    val isSelected = sameDay(selectedDay, cal.timeInMillis)
                                    val hasReminder = day in markedDays
                                    val press = rememberPressState()
                                    val relief = LocalRelief.current
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .instantPress(press)
                                            .then(
                                                when {
                                                    isSelected -> Modifier.zAccentWell(relief, CircleShape)
                                                    press.value -> Modifier.zRecessed(relief, CircleShape, inset = 3.dp)
                                                    else -> Modifier
                                                }
                                            )
                                            .clickable(interactionSource = null, indication = null) { selectedDay = cal },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(day.toString())
                                            if (hasReminder) Box(Modifier.size(4.dp).clip(CircleShape).background(Color.Red))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            if (!calendarDayIsPast(selectedDay, System.currentTimeMillis())) {
                Row(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .zClickable(RoundedCornerShape(16.dp), {
                            newReminderTitle = ""
                            newReminderAt = calendarDefaultReminder(selectedDay, System.currentTimeMillis())
                        }),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Tambah pengingat di tanggal ini")
                }
                Spacer(Modifier.height(8.dp))
            }
            if (dayEntries.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Tidak ada pengingat", color = JotterSecondaryLabel)
                }
            } else {
                LazyColumn {
                    items(dayEntries, key = { it.first.id }, contentType = { "pengingat" }) { (n, time) ->
                        ReliefListItem(
                            leadingContent = { Box(Modifier.size(12.dp).clip(CircleShape).background(noteColorFor(n.colorIndex))) },
                            headlineContent = { Text(if (n.isLocked) "Catatan Terkunci" else n.title.ifEmpty { "(Tanpa judul)" }) },
                            supportingContent = {
                                val c = Calendar.getInstance().apply { timeInMillis = time }
                                val repeat = ReminderRepeat.fromCode(n.reminderRepeat)
                                val suffix = if (repeat == ReminderRepeat.NONE) "" else " · ${repeat.label}"
                                Text("%02d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)) + suffix)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                            onClick = { onOpenNote(n.id) }
                        )
                    }
                }
            }
        }
    }
}

private const val DEFAULT_REMINDER_HOUR = 9
private const val DAYS_IN_WEEK = 7

/** Jumlah sel kosong sebelum tanggal 1 pada grid yang dimulai hari Senin (sesuai header). */
internal fun calendarStartOffset(firstOfMonth: Calendar): Int =
    (firstOfMonth.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + DAYS_IN_WEEK) % DAYS_IN_WEEK

/** Pengingat yang jatuh pada [day], termasuk kemunculan pengingat berulang, urut waktu. */
internal fun calendarEntries(day: Calendar, notes: List<Note>): List<Pair<Note, Long>> =
    notes.mapNotNull { note ->
        val from = note.reminderAt ?: return@mapNotNull null
        ReminderRepeat.fromCode(note.reminderRepeat).occurrenceOn(from, day, ReminderRepeat.anchorDay(note.reminderRepeat))?.let { note to it }
    }.sortedBy { it.second }

/** Tanggal (1..31) di bulan [month] yang punya pengingat. */
internal fun calendarMarkedDays(month: Calendar, notes: List<Note>): Set<Int> =
    (1..month.getActualMaximum(Calendar.DAY_OF_MONTH)).filter { dayOfMonth ->
        val day = (month.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayOfMonth) }
        calendarEntries(day, notes).isNotEmpty()
    }.toSet()

/** Tanggal [day] sudah lewat (sebelum hari ini)? Pengingat di hari lampau tidak akan berbunyi, jadi tombol tambah disembunyikan. */
internal fun calendarDayIsPast(day: Calendar, now: Long): Boolean {
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val dayKey = day.get(Calendar.YEAR) * DAYS_KEY_FACTOR + day.get(Calendar.DAY_OF_YEAR)
    val todayKey = today.get(Calendar.YEAR) * DAYS_KEY_FACTOR + today.get(Calendar.DAY_OF_YEAR)
    return dayKey < todayKey
}

private const val DAYS_KEY_FACTOR = 1000

/** Waktu awal pengingat untuk catatan baru di [day]: jam 09:00; bila sudah lewat (hari ini), satu jam dari sekarang. */
internal fun calendarDefaultReminder(day: Calendar, now: Long): Long {
    val morning = (day.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, DEFAULT_REMINDER_HOUR)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return if (morning.timeInMillis > now) {
        morning.timeInMillis
    } else {
        Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
