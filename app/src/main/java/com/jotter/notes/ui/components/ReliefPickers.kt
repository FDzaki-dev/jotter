package com.jotter.notes.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jotter.notes.ui.theme.JotterSecondaryLabel
import com.jotter.notes.ui.theme.LocalRelief
import com.jotter.notes.ui.theme.instantPress
import com.jotter.notes.ui.theme.rememberPressState
import com.jotter.notes.ui.theme.zAccentWell
import com.jotter.notes.ui.theme.zRecessed
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private const val DaysPerWeek = 7
private const val MondayOffset = 5
private const val HoursPerDay = 24
private const val MinutesPerHour = 60
private const val MinuteStep = 5
private val CellShape = RoundedCornerShape(10.dp)
private val Weekdays = listOf("S", "S", "R", "K", "J", "S", "M")

private fun utc(millis: Long): Calendar =
    Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }

@Composable
private fun PickCell(label: String, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val press = rememberPressState()
    val relief = LocalRelief.current
    val surface = when {
        isSelected -> Modifier.zAccentWell(relief, CellShape)
        press.value -> Modifier.zRecessed(relief, CellShape, inset = 3.dp)
        else -> Modifier
    }
    Box(
        modifier
            .height(44.dp)
            .semantics { selected = isSelected }
            .instantPress(press)
            .then(surface)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White, softWrap = false)
    }
}

/** Kisi bulan. [selectedMillis] = tengah malam UTC, format yang sama dengan pemilih tanggal Material. */
@Composable
fun ReliefDatePicker(selectedMillis: Long, onSelect: (Long) -> Unit) {
    var monthOffset by remember { mutableIntStateOf(0) }
    val month = utc(selectedMillis).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, monthOffset)
    }
    val title = remember(month.get(Calendar.YEAR), month.get(Calendar.MONTH)) {
        SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID"))
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(month.time)
    }
    val lead = (month.get(Calendar.DAY_OF_WEEK) + MondayOffset) % DaysPerWeek
    val cells = List<Int?>(lead) { null } + (1..month.getActualMaximum(Calendar.DAY_OF_MONTH)).toList()

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ReliefIconButton(onClick = { monthOffset-- }) { Icon(Icons.Default.ChevronLeft, "Bulan sebelumnya") }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                FitText(title, MaterialTheme.typography.titleMedium, Color.White)
            }
            ReliefIconButton(onClick = { monthOffset++ }) { Icon(Icons.Default.ChevronRight, "Bulan berikutnya") }
        }
        Row {
            Weekdays.forEach {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = JotterSecondaryLabel)
                }
            }
        }
        cells.chunked(DaysPerWeek).forEach { week ->
            Row {
                repeat(DaysPerWeek) { column ->
                    val day = week.getOrNull(column)
                    if (day == null) {
                        Box(Modifier.weight(1f))
                    } else {
                        val millis = (month.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }.timeInMillis
                        PickCell(day.toString(), millis == selectedMillis, Modifier.weight(1f)) {
                            monthOffset = 0
                            onSelect(millis)
                        }
                    }
                }
            }
        }
    }
}

/** Jam dan menit sekali ketuk; tombol -1/+1 untuk menit di antara kelipatan lima. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReliefTimePicker(hour: Int, minute: Int, onChange: (Int, Int) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ReliefTextButton(onClick = { onChange(hour, (minute + MinutesPerHour - 1) % MinutesPerHour) }) { Text("−1") }
            Text(
                String.format(Locale.ROOT, "%02d:%02d", hour, minute),
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                softWrap = false
            )
            ReliefTextButton(onClick = { onChange(hour, (minute + 1) % MinutesPerHour) }) { Text("+1") }
        }
        Text("Jam", style = MaterialTheme.typography.labelLarge)
        FlowRow(maxItemsInEachRow = 6) {
            repeat(HoursPerDay) { value ->
                PickCell(value.toString(), value == hour, Modifier.weight(1f).width(48.dp)) { onChange(value, minute) }
            }
        }
        Text("Menit", style = MaterialTheme.typography.labelLarge)
        FlowRow(maxItemsInEachRow = 6) {
            List(MinutesPerHour / MinuteStep) { it * MinuteStep }.forEach { value ->
                PickCell(value.toString(), value == minute, Modifier.weight(1f).width(48.dp)) { onChange(hour, value) }
            }
        }
    }
}
