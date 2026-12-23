package com.jotter.notes.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.jotter.notes.ui.theme.zClickable
import com.jotter.notes.ui.theme.instantPress
import com.jotter.notes.ui.theme.rememberPressState
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteLabels
import com.jotter.notes.data.NoteType
import com.jotter.notes.data.ReminderRepeat
import com.jotter.notes.ui.theme.JotterSecondaryLabel
import com.jotter.notes.ui.theme.LocalRelief
import com.jotter.notes.ui.theme.zRaised
import com.jotter.notes.ui.theme.noteColorFor
import java.util.Calendar
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

// v2_Batch61: local `OpaqueCardBase` (nilai 0xFF1C1C1E, alasan lengkap kenapa harus opaque - lihat
// Batch56 - dipindah ke Color.kt) dikonsolidasi ke `JotterSurface` yang sudah ada di Color.kt,
// nilai literalnya PERSIS SAMA - 0 perubahan visual, cuma hapus duplikat.
enum class CardDensity { COMPACT, DETAIL, GRID, GRID_LARGE }

private val CardShape = RoundedCornerShape(16.dp)
private val AccentWidth = 4.dp

// Tanpa geser (pola ColorNote): ketuk membuka, tekan lama memilih; aksi ada di bar bawah.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    note: Note,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    selected: Boolean = false,
    density: CardDensity = CardDensity.DETAIL
) {
    val haptic = LocalHapticFeedback.current
    val accentColor = noteColorFor(note.colorIndex)
    // v2_Batch56: base warna kartu SELALU opaque (bukan MaterialTheme.colorScheme.surface yg
    // transparan di tema gradasi - lihat riwayat Batch56 di PROJECT_STATE.md utk detail lengkap).
    // v2_Batch61: sumbernya `JotterSurface` (Color.kt, dikonsolidasi dari local OpaqueCardBase,
    // nilai sama). Fraksi lerp 0.32 - identitas warna kategori makin jelas dibedakan.
    val relief = LocalRelief.current
    val cardBackground = lerp(relief.raised, accentColor, 0.32f)

    // Checklist "semua item tercentang" - treatment visual grayed-out+strikethrough + badge
    // centang, meniru kartu "Daftar barang" di video showcase (berlaku di semua mode termasuk grid).
    val isFullyChecked = note.type == NoteType.CHECKLIST &&
        note.checklistItems.isNotEmpty() &&
        note.checklistItems.all { it.isChecked } &&
        !note.isLocked

    val isGrid = density == CardDensity.GRID || density == CardDensity.GRID_LARGE
    val contentPadding = when (density) {
        CardDensity.COMPACT -> 10.dp
        CardDensity.GRID -> 10.dp
        CardDensity.GRID_LARGE -> 14.dp
        CardDensity.DETAIL -> 14.dp
    }
    val titleStyle = if (density == CardDensity.GRID_LARGE) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium
    val previewTextMaxLines = when (density) {
        CardDensity.GRID -> 3
        CardDensity.GRID_LARGE -> 5
        else -> 4
    }
    val previewChecklistMaxItems = when (density) {
        CardDensity.GRID -> 4
        CardDensity.GRID_LARGE -> 6
        else -> 3
    }

    // v2_Batch56: SEMUA teks/icon "sekunder" di kartu (preview, item checklist, tanggal, badge
    // reminder, placeholder terkunci) sekarang SATU sumber warna: JotterSecondaryLabel (abu TERANG
    // ala iOS dark-mode, lihat Color.kt) - GANTI TOTAL dari `Color.Gray` (abu medium generik Compose,
    // kontrasnya lemah di atas kartu gelap+tinted). Judul pakai Color.White eksplisit (bukan
    // Color.Unspecified/inherit) - predictable 100%, gak gantung ke resolusi ambient content-color
    // yang secara teori sama tapi gak pernah benar2 diverifikasi via compile di sandbox ini.
    val secondaryColor = JotterSecondaryLabel

    // Ditekan = kartu masuk jadi cekung (pengganti ripple). State dibaca saat menggambar.
    val interaction = remember { MutableInteractionSource() }
    val press = rememberPressState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .instantPress(press)
            .zRaised(
                relief,
                CardShape,
                face = if (selected) lerp(cardBackground, Color.White, SelectedTint) else cardBackground,
                pressed = { press.value }
            )
            .then(if (selected) Modifier.border(2.dp, Color.White, CardShape) else Modifier)
            .semantics { this.selected = selected }
            // Digambar (bukan Box fillMaxHeight): di daftar, tinggi Row tak terbatas sehingga Box setinggi 0.
            .drawBehind { drawRect(accentColor, size = Size(AccentWidth.toPx(), size.height)) }
            // v2_Batch86: long-press = sematkan ke status bar (onLongPress null di layar lain = perilaku lama).
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onTap,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            )
    ) {
        Spacer(Modifier.width(AccentWidth))
        Column(modifier = Modifier.weight(1f).padding(contentPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (note.isLocked) Icon(Icons.Default.Lock, null, tint = secondaryColor, modifier = Modifier.size(14.dp))
            if (note.isPinned) {
                if (note.isLocked) Spacer(Modifier.width(4.dp))
                Icon(Icons.Default.PushPin, "Disematkan", tint = secondaryColor, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.weight(1f))
            note.reminderAt?.let { reminderAt ->
                if (note.isLocked) {
                    Icon(Icons.Default.Notifications, null, tint = secondaryColor, modifier = Modifier.size(14.dp))
                } else {
                    val isOverdue = reminderAt < System.currentTimeMillis()
                    val reminderColor = if (isOverdue) Color(0xFFFF3B30) else secondaryColor
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, null, tint = reminderColor, modifier = Modifier.size(14.dp))
                        if (!isGrid) {
                            Spacer(Modifier.width(3.dp))
                            val repeat = ReminderRepeat.fromCode(note.reminderRepeat)
                            val badge = formatReminderBadge(reminderAt) + if (repeat == ReminderRepeat.NONE) "" else " · ${repeat.label}"
                            Text(badge, color = reminderColor, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (isFullyChecked) {
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Default.CheckCircle, "Checklist selesai", tint = secondaryColor, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        if (note.title.isNotEmpty() && !note.isLocked) {
            Text(
                note.title,
                style = titleStyle,
                color = if (isFullyChecked) secondaryColor else Color.White,
                textDecoration = if (isFullyChecked) TextDecoration.LineThrough else null
            )
        } else if (note.isLocked) {
            Text("Catatan Terkunci", style = titleStyle, color = secondaryColor)
        }

        // "Daftar" (COMPACT): 0 preview sama sekali, cuma judul+tanggal - densitas tertinggi.
        if (density != CardDensity.COMPACT) {
            Spacer(Modifier.height(6.dp))
            when {
                note.isLocked -> Text("•••••••", color = secondaryColor, style = MaterialTheme.typography.bodySmall)
                note.type == NoteType.CHECKLIST -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    note.checklistItems.take(previewChecklistMaxItems).forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (item.isChecked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                null, tint = secondaryColor, modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                item.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = secondaryColor,
                                textDecoration = if (item.isChecked) TextDecoration.LineThrough else null,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                else -> Text(note.content, maxLines = previewTextMaxLines, overflow = TextOverflow.Ellipsis, color = secondaryColor, style = MaterialTheme.typography.bodySmall)
            }
        }

        // Label: tanpa elipsis (teks membungkus); disembunyikan untuk catatan terkunci.
        if (!note.isLocked && note.labels.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            val labelText = remember(note.labels) { NoteLabels.parse(note.labels).joinToString("  ") { "#$it" } }
            Text(labelText, color = secondaryColor, style = MaterialTheme.typography.labelSmall)
        }

        // Tanggal terakhir diubah - cuma di Daftar & Detail (lihat isGrid, tetap dari Batch55).
        if (!note.isLocked && !isGrid) {
            Spacer(Modifier.height(if (density == CardDensity.COMPACT) 2.dp else 8.dp))
            Text(formatCardDate(note.modifiedAt), color = secondaryColor, style = MaterialTheme.typography.labelSmall)
        }
        }
    }
}

// DateTimeFormatter immutable: aman dibuat sekali, tidak dialokasikan per kartu.
private val DayMonthFormat = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id-ID"))
private val DayMonthYearFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

private fun DateTimeFormatter.formatMillis(millis: Long): String =
    format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

/** "14:30" kalau hari ini, "26 Agu 14:30" kalau bukan — dipakai di Daftar/Detail (grid cuma pakai icon). */
private fun formatReminderBadge(reminderAt: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = reminderAt }
    val now = Calendar.getInstance()
    val timeStr = "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    val isToday = cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    if (isToday) return timeStr
    return "${DayMonthFormat.formatMillis(reminderAt)} $timeStr"
}

/** Tanggal terakhir diubah di footer kartu (Daftar/Detail doang) - "10 Sep" tahun berjalan, "26 Mei 2025" beda tahun. */
private fun formatCardDate(modifiedAt: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = modifiedAt }
    val now = Calendar.getInstance()
    val sameYear = cal.get(Calendar.YEAR) == now.get(Calendar.YEAR)
    val formatter = if (sameYear) DayMonthFormat else DayMonthYearFormat
    return formatter.formatMillis(modifiedAt)
}

private const val SelectedTint = 0.22f

/** Bar atas mode pilih: tutup, "terpilih/total", pilih semua. */
@Composable
fun SelectionTopBar(count: Int, total: Int, onClose: () -> Unit, onSelectAll: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ReliefIconButton(onClick = onClose) { Icon(Icons.Default.Close, "Batal memilih") }
        FitText("$count/$total", MaterialTheme.typography.titleLarge, Color.White, Modifier.weight(1f).padding(start = 12.dp))
        ReliefIconButton(onClick = onSelectAll) { Icon(Icons.Default.SelectAll, "Pilih semua") }
    }
}

class SelectionAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/** Bar aksi bawah ala ColorNote; [more] masuk ke menu "Lainnya". */
@Composable
fun SelectionBar(actions: List<SelectionAction>, more: List<SelectionAction> = emptyList()) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .background(LocalRelief.current.raised)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        actions.forEach { SelectionTile(it, Modifier.weight(1f)) }
        if (more.isNotEmpty()) {
            Box(Modifier.weight(1f)) {
                SelectionTile(SelectionAction("Lainnya", Icons.Default.MoreVert) { open = true }, Modifier.fillMaxWidth())
                DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = LocalRelief.current.raised) {
                    more.forEach { item ->
                        ReliefMenuItem(item.label) {
                            open = false
                            item.onClick()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionTile(action: SelectionAction, modifier: Modifier) {
    Column(
        modifier
            .zClickable(RoundedCornerShape(12.dp), action.onClick, depth = 3.dp)
            .padding(horizontal = 2.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(action.icon, contentDescription = null, tint = Color.White)
        FitText(action.label, MaterialTheme.typography.labelSmall, Color.White)
    }
}
