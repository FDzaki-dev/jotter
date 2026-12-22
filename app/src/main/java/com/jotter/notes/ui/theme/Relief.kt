package com.jotter.notes.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.isSpecified
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Mesin relief 3D (+Z timbul / -Z cekung) untuk SEMUA tema. Tanpa blur; path dihitung sekali di
 * drawWithCache. Tidak mengatur bentuk, font, atau warna khas tema: semuanya lewat parameter.
 */
@Immutable
data class ReliefPalette(
    val cavity: Color,
    val recessed: Color,
    val canvas: Color,
    val raised: Color,
    val bevel: Color,
    val rim: Color,
    val wall: Color,
    val accent: Color = Color(0xFF3B82F6),
    val accentWall: Color = Color(0xFF1D4ED8),
    val accentRim: Color = Color(0xFF93C5FD),
    /** Radius khas tema untuk semua bidang non-lingkaran; Unspecified = ikut pemanggil. */
    val corner: Dp = Dp.Unspecified,
    /** Bingkai dalam (garis ganda) pada lempeng besar; Unspecified = tanpa bingkai. */
    val frame: Color = Color.Unspecified,
    val ornament: Ornament = Ornament.NONE,
)

/** Pemisah di bawah judul layar. */
enum class Ornament { NONE, DIAMOND, DOUBLE_LINE }

private val BurgundyRelief = ReliefPalette(
    cavity = Color(0xFF070304),
    recessed = Color(0xFF12090B),
    canvas = EspressoMahogany,
    raised = Color(0xFF2C1B20),
    bevel = lerp(Color(0xFF2C1B20), ChampagneGold, 0.65f),
    rim = lerp(Color(0xFF2C1B20), ChampagneGold, 0.3f),
    wall = Color(0xFF0B0405),
    accent = Color(0xFF6B1422),
    accentWall = BurgundyImperial,
    accentRim = ChampagneGold,
    corner = 6.dp,
    frame = ChampagneGold.copy(alpha = 0.25f),
    ornament = Ornament.DIAMOND,
)

private val RegattaRelief = ReliefPalette(
    cavity = Color(0xFF030810),
    recessed = Color(0xFF07111F),
    canvas = RegattaNavy,
    raised = Color(0xFF142740),
    bevel = lerp(Color(0xFF142740), RegattaSilver, 0.55f),
    rim = lerp(Color(0xFF142740), RegattaSilver, 0.25f),
    wall = Color(0xFF040B15),
    accent = RegattaRed,
    accentWall = Color(0xFF5E171D),
    accentRim = RegattaSilver,
    corner = 10.dp,
    frame = RegattaSilver.copy(alpha = 0.22f),
    ornament = Ornament.DOUBLE_LINE,
)

private fun ReliefPalette.shapeFor(shape: Shape): Shape =
    if (corner.isSpecified && shape != CircleShape) RoundedCornerShape(corner) else shape

private val NeutralRelief = ReliefPalette(
    cavity = Color(0xFF050608),
    recessed = Color(0xFF0C0E12),
    canvas = Color(0xFF14171F),
    raised = Color(0xFF1D222D),
    bevel = Color(0xFF3C4454),
    rim = Color(0xFF2C3340),
    wall = Color(0xFF080A0E),
)

/** Tema gradasi: tangga luminansi diturunkan dari warna gradasinya sendiri. */
private fun tinted(colors: List<Color>): ReliefPalette {
    val dark = colors.minBy { it.luminance() }
    val light = colors.maxBy { it.luminance() }
    val raised = lerp(light, Color.White, 0.08f)
    return ReliefPalette(
        cavity = lerp(dark, Color.Black, 0.7f),
        recessed = lerp(dark, Color.Black, 0.4f),
        canvas = light,
        raised = raised,
        bevel = lerp(raised, Color.White, 0.22f),
        rim = lerp(raised, Color.White, 0.1f),
        wall = lerp(dark, Color.Black, 0.6f),
    )
}

private val Palettes = AppTheme.entries.associateWith {
    when (it) {
        AppTheme.AMOLED -> NeutralRelief
        AppTheme.BURGUNDY -> BurgundyRelief
        AppTheme.REGATTA -> RegattaRelief
        else -> tinted(it.previewSwatch)
    }
}

fun reliefFor(theme: AppTheme): ReliefPalette = Palettes.getValue(theme)

val LocalRelief = staticCompositionLocalOf { NeutralRelief }

/** Sabit tepi: bentuk dikurangi salinannya yang digeser (dx, dy). */
private fun edge(base: Path, dx: Float, dy: Float): Path =
    Path.combine(PathOperation.Difference, base, Path().apply { addPath(base, Offset(dx, dy)) })

private class Well(base: Path, inset: Float, lip: Float) {
    val shadow = edge(base, inset, inset)
    val rim = edge(base, -lip, -lip)
}

private fun DrawScope.drawWell(base: Path, well: Well, face: Color, cavity: Color, rim: Color) {
    drawPath(base, face)
    drawPath(well.shadow, cavity)
    drawPath(well.rim, rim)
}

/**
 * [1][2][4] Lempeng timbul. Bila [pressed] true ia masuk menjadi cekung; state dibaca saat
 * menggambar (tanpa recomposition). Ruang ekstrusi [depth] disisihkan di kanan-bawah.
 */
fun Modifier.zRaised(
    palette: ReliefPalette,
    shape: Shape,
    face: Color = palette.raised,
    wall: Color = palette.wall,
    bevel: Color = palette.bevel,
    depth: Dp = 5.dp,
    pressed: () -> Boolean = { false },
): Modifier = this
    .padding(end = depth, bottom = depth)
    .drawWithCache {
        val themed = palette.shapeFor(shape)
        val base = Path().apply { addOutline(themed.createOutline(size, layoutDirection, this@drawWithCache)) }
        val gap = 4.dp.toPx()
        val framed = palette.frame.isSpecified && shape != CircleShape && size.height >= 64.dp.toPx()
        val frame = if (framed) {
            val inner = Size(size.width - gap * 2, size.height - gap * 2)
            Path().apply {
                addOutline(themed.createOutline(inner, layoutDirection, this@drawWithCache))
                translate(Offset(gap, gap))
            }
        } else {
            null
        }
        val hairline = Stroke(0.75.dp.toPx())
        val light = edge(base, 1.5.dp.toPx(), 1.5.dp.toPx())
        val shade = edge(base, -2.dp.toPx(), -2.dp.toPx())
        val well = Well(base, 3.dp.toPx(), 1.5.dp.toPx())
        val total = depth.toPx()
        val step = 1.dp.toPx()
        onDrawBehind {
            if (pressed()) {
                translate(total, total) { drawWell(base, well, palette.recessed, palette.cavity, palette.rim) }
            } else {
                translate(total, total) { drawPath(base, palette.rim) }
                var offset = total - step
                while (offset > 0f) {
                    translate(offset, offset) { drawPath(base, wall) }
                    offset -= step
                }
                drawPath(base, face)
                drawPath(light, bevel)
                drawPath(shade, palette.cavity)
                if (frame != null) drawPath(frame, palette.frame, style = hairline)
            }
        }
    }
    .graphicsLayer {
        val shift = if (pressed()) depth.toPx() else 0f
        translationX = shift
        translationY = shift
    }
    .clip(palette.shapeFor(shape))

/** [2] Cekungan. Isi warna aksen lewat parameter untuk [3] cekungan aksen. */
fun Modifier.zRecessed(
    palette: ReliefPalette,
    shape: Shape,
    face: Color = palette.recessed,
    cavity: Color = palette.cavity,
    rim: Color = palette.rim,
    inset: Dp = 5.dp,
): Modifier = this
    .clip(palette.shapeFor(shape))
    .drawWithCache {
        val themed = palette.shapeFor(shape)
        val base = Path().apply { addOutline(themed.createOutline(size, layoutDirection, this@drawWithCache)) }
        val well = Well(base, inset.toPx(), 1.5.dp.toPx())
        onDrawBehind { drawWell(base, well, face, cavity, rim) }
    }

/** [3] Cekungan berwarna aksen tema. */
fun Modifier.zAccentWell(palette: ReliefPalette, shape: Shape, inset: Dp = 3.dp): Modifier =
    zRecessed(palette, shape, palette.accent, palette.accentWall, palette.accentRim, inset)

/** [5] Alur pahatan: parit gelap dengan bibir bawah terang. */
fun Modifier.zGroove(palette: ReliefPalette): Modifier = this
    .fillMaxWidth()
    .height(3.dp)
    .drawBehind {
        val lip = 1.dp.toPx()
        drawRect(palette.cavity, size = Size(size.width, size.height - lip))
        drawRect(palette.rim, topLeft = Offset(0f, size.height - lip), size = Size(size.width, lip))
    }

/** [6] Teks timbul. Radius 0.1 (bukan 0) agar bayangan tetap digambar dan tetap tajam. */
fun TextStyle.zExtruded(palette: ReliefPalette): TextStyle =
    copy(shadow = Shadow(palette.cavity, Offset(3f, 3f), 0.1f))

/** [6] Teks pahat tenggelam; kontrasnya rendah, hanya untuk hiasan, bukan informasi. */
fun TextStyle.zEtched(palette: ReliefPalette): TextStyle =
    copy(color = palette.cavity, shadow = Shadow(palette.bevel, Offset(2f, 2f), 0.1f))

private const val PressHoldMillis = 120L

@Composable
fun rememberPressState(): MutableState<Boolean> = remember { mutableStateOf(false) }

/**
 * Efek tekan INSTAN: menyala sejak jari menyentuh. `clickable` di dalam daftar/pager menunda status
 * tekan, jadi sentuhan dibaca langsung di sini (tanpa mengonsumsi event). Setelah dilepas efek
 * ditahan sebentar agar ketukan cepat tetap terlihat; geseran membatalkannya.
 */
fun Modifier.instantPress(state: MutableState<Boolean>): Modifier = pointerInput(state) {
    coroutineScope {
        val scope = this
        var release: Job? = null
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            release?.cancel()
            state.value = true
            val up = waitForUpOrCancellation()
            release = scope.launch {
                if (up != null) delay(PressHoldMillis)
                state.value = false
            }
        }
    }
}

/** Tombol relief siap pakai: timbul saat diam, langsung cekung saat disentuh, tanpa riak. */
@Composable
fun Modifier.zClickable(shape: Shape, onClick: () -> Unit, depth: Dp = 4.dp): Modifier {
    val press = rememberPressState()
    return instantPress(press)
        .zRaised(LocalRelief.current, shape, depth = depth, pressed = { press.value })
        .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
}
