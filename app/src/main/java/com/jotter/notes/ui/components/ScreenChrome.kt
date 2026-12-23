package com.jotter.notes.ui.components

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jotter.notes.ui.theme.Ornament
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.width
import com.jotter.notes.ui.theme.LocalRelief
import com.jotter.notes.ui.theme.zExtruded
import com.jotter.notes.ui.theme.zGroove
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jotter.notes.ui.theme.AppTheme
import com.jotter.notes.ui.theme.JotterSecondaryLabel
import com.jotter.notes.ui.theme.ThemeManager
import com.jotter.notes.ui.theme.gradientFor

// v2_Batch87: kerangka layar bersama.
// Inset ganda adalah akar header/bar bawah "oversize": Scaffold luar (tab) DAN Scaffold dalam
// (Catatan/Kalender/Pengaturan) sama-sama menambah padding status bar/navigation bar. Scaffold di
// dalam pager kini memakai [NoWindowInsets]; inset status bar ditangani header, inset bawah oleh
// bar tab.
val NoWindowInsets = WindowInsets(0, 0, 0, 0)

private val ScreenBrushes = AppTheme.entries.associateWith { Brush.verticalGradient(gradientFor(it)) }

/**
 * Latar OPAK per destinasi (gradient tema yang sama persis dengan root). Wajib agar transisi slide
 * antar layar tidak menampakkan layar di bawahnya (ghosting) — surface tema gradasi transparan.
 */
@Composable
fun JotterScreenBackground(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val theme by ThemeManager.flow(context).collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(ScreenBrushes.getValue(theme))) { content() }
}

/** Header kompak: tinggi mengikuti isi (bukan 64dp tetap), teks tidak dipotong. */
@Composable
fun JotterHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Column {
        Row(
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                FitText(title, MaterialTheme.typography.titleLarge.zExtruded(LocalRelief.current), Color.White)
                if (subtitle != null) {
                    Text(keepSegments(subtitle), style = MaterialTheme.typography.labelSmall, color = JotterSecondaryLabel)
                }
            }
            actions()
        }
        when (LocalRelief.current.ornament) {
            Ornament.DIAMOND -> OrnamentDivider()
            Ornament.DOUBLE_LINE -> DoubleLineDivider()
            Ornament.NONE -> Unit
        }
    }
}

/**
 * v2_Batch89: bottom sheet standar app. `skipPartiallyExpanded = true` -> sheet langsung terbuka
 * penuh (setinggi isinya, maksimum tinggi layar), TANPA state setengah layar yang harus ditarik
 * naik. Latar tetap opak (invarian 2). Isi yang bisa melebihi layar wajib `verticalScroll`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JotterSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val relief = LocalRelief.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = relief.raised,
        dragHandle = { Box(Modifier.padding(vertical = 16.dp).width(40.dp).zGroove(relief)) },
        content = content
    )
}

/** Pengaman 1: teks satu baris yang mengecil sampai muat; kata tidak pernah pecah atau diberi elipsis. */
@Composable
fun FitText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color),
        softWrap = false,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp)
    )
}

/** Pengaman 2: baris hanya boleh turun di pemisah " · ", bukan di tengah frasa. */
private fun keepSegments(text: String): String =
    text.split(" · ").joinToString(" · ") { it.replace(' ', '\u00A0') }

private const val DiamondDegrees = 45f

/** Pemisah klasik: dua garis rambut dengan berlian emas di tengah. */
@Composable
private fun OrnamentDivider() {
    val color = LocalRelief.current.accentRim
    Canvas(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(12.dp)) {
        val mid = center.y
        val gap = 12.dp.toPx()
        val line = 0.75.dp.toPx()
        val faded = color.copy(alpha = 0.35f)
        drawLine(faded, Offset(0f, mid), Offset(center.x - gap, mid), line)
        drawLine(faded, Offset(center.x + gap, mid), Offset(size.width, mid), line)
        val half = 4.dp.toPx()
        rotate(DiamondDegrees) { drawRect(color, Offset(center.x - half, center.y - half), Size(half * 2, half * 2)) }
    }
}

/** Pemisah bahari: garis perak tebal di atas garis merah tipis. */
@Composable
private fun DoubleLineDivider() {
    val relief = LocalRelief.current
    Canvas(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(10.dp)) {
        val top = 3.dp.toPx()
        val bottom = 7.dp.toPx()
        drawLine(relief.accentRim, Offset(0f, top), Offset(size.width, top), 1.5.dp.toPx())
        drawLine(relief.accent, Offset(0f, bottom), Offset(size.width, bottom), 1.dp.toPx())
    }
}
