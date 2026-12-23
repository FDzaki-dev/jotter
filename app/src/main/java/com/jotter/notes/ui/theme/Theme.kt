package com.jotter.notes.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// v2_Batch51: user minta alternatif dari AMOLED hardcode - 3 tema gradasi baru ditambah,
// AMOLED tetap default (0 perubahan visual bagi user yang gak pernah buka pemilih tema).
enum class AppTheme(val label: String, val previewSwatch: List<Color>) {
    AMOLED("AMOLED Klasik", listOf(Color(0xFF14171F), Color(0xFF1D222D))),
    AURORA("Aurora", listOf(Color(0xFF0F0C29), Color(0xFF302B63), Color(0xFF24243E))),
    SUNSET("Senja", listOf(Color(0xFF1A0B2E), Color(0xFF5C1A45), Color(0xFF8B2F5C))),
    OCEAN("Samudra", listOf(Color(0xFF001220), Color(0xFF063C4B), Color(0xFF0B5E6B))),
    BURGUNDY("Burgundy", listOf(Color(0xFF6B1422), Color(0xFF4A0E17), Color(0xFF210509))),
    REGATTA("Regatta", listOf(Color(0xFF16304F), Color(0xFF0B1A2E), Color(0xFF9E2B32)))
}

// Singleton ringan (bukan ViewModel penuh) - state tema perlu diakses dari 2 tempat yang gak
// ada hubungan parent-child langsung (JotterTheme di root vs SettingsScreen di dalam NavGraph),
// jadi StateFlow di object lebih simpel drpd nembus ViewModel lewat banyak layer. Reuse
// SharedPreferences "ui_prefs" - file yang sama dipakai view_mode/swipe_hint_dismissed.
object ThemeManager {
    private val lock = Any()

    // @Volatile + double-checked locking: inisialisasi pertama aman dari balapan antar-thread
    // (SpotBugs ST_WRITE_TO_STATIC_FROM_INSTANCE_METHOD, P1).
    @Volatile
    private var themeFlow: MutableStateFlow<AppTheme>? = null

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE)

    @JvmStatic
    fun flow(context: Context): StateFlow<AppTheme> =
        themeFlow ?: synchronized(lock) {
            themeFlow ?: run {
                val saved = prefs(context).getString("app_theme", AppTheme.AMOLED.name)
                MutableStateFlow(runCatching { AppTheme.valueOf(saved ?: "") }.getOrDefault(AppTheme.AMOLED))
                    .also { themeFlow = it }
            }
        }

    @JvmStatic
    fun setTheme(context: Context, theme: AppTheme) {
        prefs(context).edit { putString("app_theme", theme.name) }
        flow(context) // pastikan sudah diinisialisasi
        themeFlow?.value = theme
    }
}

// Old Money Burgundy (varian gelap): anggur tua, emas sampanye, gading.
internal val ChampagneGold = Color(0xFFC5A059)
internal val BurgundyImperial = Color(0xFF4A0E17)
internal val ObsidianVelvet = Color(0xFF120B0D)
internal val EspressoMahogany = Color(0xFF1D1215)

private val BurgundyScheme = darkColorScheme(
    primary = Color(0xFFE5B8BE),
    onPrimary = Color(0xFF2B060C),
    primaryContainer = BurgundyImperial,
    onPrimaryContainer = Color(0xFFF5EFE6),
    secondary = ChampagneGold,
    onSecondary = Color(0xFF261A04),
    secondaryContainer = Color(0xFF473514),
    onSecondaryContainer = Color(0xFFF3E7CE),
    tertiary = Color(0xFFD99B9B),
    onTertiary = Color(0xFF2B060C),
    background = Color.Transparent,
    onBackground = Color(0xFFF5EFE6),
    surface = EspressoMahogany,
    onSurface = Color(0xFFF5EFE6),
    surfaceVariant = Color(0xFF2C1B20),
    onSurfaceVariant = Color(0xFFB8A9AC),
    surfaceContainer = Color(0xFF25161A),
    outline = Color(0xFF3A2429),
    outlineVariant = Color(0x4DC5A059),
)

// Midnight Regatta: biru dongker, perak, merah bendera.
internal val RegattaNavy = Color(0xFF0B1A2E)
internal val RegattaDeep = Color(0xFF07111F)
internal val RegattaSilver = Color(0xFFB8C2CC)
internal val RegattaRed = Color(0xFF9E2B32)

private val RegattaScheme = darkColorScheme(
    primary = Color(0xFFD5DEE8),
    onPrimary = RegattaNavy,
    primaryContainer = RegattaRed,
    onPrimaryContainer = Color.White,
    secondary = RegattaSilver,
    onSecondary = RegattaNavy,
    background = Color.Transparent,
    onBackground = Color(0xFFF2F5F8),
    surface = Color(0xFF12243B),
    onSurface = Color(0xFFF2F5F8),
    surfaceVariant = Color(0xFF1B314E),
    onSurfaceVariant = RegattaSilver,
    surfaceContainer = Color(0xFF12243B),
    outline = Color(0xFF34495F),
)

private fun colorSchemeFor(theme: AppTheme) = if (theme == AppTheme.REGATTA) {
    RegattaScheme
} else if (theme == AppTheme.BURGUNDY) {
    BurgundyScheme
} else if (theme == AppTheme.AMOLED) {
    darkColorScheme(
        primary = Color(0xFF007AFF),
        background = reliefFor(theme).canvas,
        surface = reliefFor(theme).raised,
        surfaceVariant = JotterSurfaceElevated,
        surfaceContainer = reliefFor(theme).raised,
        onBackground = JotterLabel,
        onSurface = JotterLabel,
    )
} else {
    // Tema gradasi: background/surface DIBUAT TRANSPARAN/semi-transparan supaya gradient Box di
    // JotterTheme() nembus ke semua Scaffold (yang defaultnya pakai colorScheme.background APA
    // ADANYA, 0 screen lain perlu diubah). Surface semi-transparan putih = efek glassmorphism -
    // sekalian menuhin requirement "iOS-look glassmorphism" yang dari awal proyek ini emang wajib
    // tapi belum pernah benar2 ada wujud nyatanya (AMOLED lama 100% flat, 0 glass).
    darkColorScheme(
        primary = Color(0xFF0A84FF),
        background = Color.Transparent,
        surface = Color(0x1FFFFFFF),
        surfaceVariant = Color(0x33FFFFFF),
        onBackground = Color.White,
        onSurface = Color.White,
        // [Batch53] WAJIB dioverride juga - NavigationBar (bottom tab bar), ModalBottomSheet,
        // dan Card TIDAK pakai colorScheme.background/surface polos, tapi token terpisah
        // surfaceContainer* (default M3, beda dari surface biasa demi "elevation layering").
        // Kalau gak dioverride, token ini diam2 fallback ke baseline M3 gelap solid (bukan
        // Color.Transparent/turunan surface di atas) - itu sebabnya bottom nav bar & sheet
        // (sort HomeScreen, color-picker+reminder NoteEditorScreen) tetap hitam pekat gak
        // nembus gradient sama sekali, padahal Scaffold/TopAppBar di sekitarnya sudah benar.
        surfaceContainerLowest = Color.Transparent,
        surfaceContainerLow = Color(0x1FFFFFFF),
        surfaceContainer = Color(0x1FFFFFFF),
        surfaceContainerHigh = Color(0x33FFFFFF),
        surfaceContainerHighest = Color(0x33FFFFFF),
    )
}

internal fun gradientFor(theme: AppTheme): List<Color> =
    when (theme) {
        AppTheme.AMOLED -> List(2) { reliefFor(theme).canvas }
        AppTheme.BURGUNDY -> listOf(EspressoMahogany, ObsidianVelvet)
        AppTheme.REGATTA -> listOf(RegattaNavy, RegattaDeep)
        else -> theme.previewSwatch
    }

val JotterShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val JotterTypography = Typography(
    // 5 role di bawah SUDAH ADA sejak awal & dipakai di beberapa tempat (LargeTopAppBar
    // collapsed, ModalBottomSheet title, dst) - NILAINYA TIDAK DIUBAH sama sekali.
    headlineLarge = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    // P2.10 (perkuat typography hierarchy): 10 role di bawah SEBELUMNYA TIDAK DIDEFINISIKAN -
    // otomatis jatuh ke default generik Material3 (Roboto standar Android, ukuran/weight beda
    // sendiri dari skala Jotter di atas). Efeknya nyata & gak keliatan dari kode: LargeTopAppBar
    // pas EXPANDED pakai role `headlineMedium`, dan SEMUA teks Button/TextButton di app pakai
    // `labelLarge` - keduanya diam2 render pakai style asing yg gak nyambung sama 5 role custom
    // di atas. Sekarang dilengkapi jadi 1 skala turun yang koheren, TANPA ubah fontFamily
    // (di luar scope "hierarchy" - itu soal ukuran/weight relatif, bukan jenis huruf).
    displayLarge = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.Bold),
    displayMedium = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Bold),
    displaySmall = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodySmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
)

private val BurgundyShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

private fun serif(size: Int, line: Int, weight: FontWeight, spacing: Double) = TextStyle(
    fontFamily = FontFamily.Serif,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    letterSpacing = spacing.sp
)

private fun sans(size: Int, line: Int, weight: FontWeight, spacing: Double) =
    serif(size, line, weight, spacing).copy(fontFamily = FontFamily.SansSerif)

private val BurgundyTypography = JotterTypography.copy(
    displayLarge = serif(40, 48, FontWeight.Normal, -0.5),
    headlineLarge = serif(28, 36, FontWeight.SemiBold, 0.25),
    headlineMedium = serif(22, 28, FontWeight.Medium, 0.15),
    headlineSmall = serif(22, 28, FontWeight.SemiBold, 0.15),
    titleLarge = serif(18, 24, FontWeight.SemiBold, 0.5),
    titleMedium = sans(15, 20, FontWeight.SemiBold, 0.8),
    bodyLarge = sans(15, 24, FontWeight.Normal, 0.25),
    bodyMedium = sans(13, 20, FontWeight.Normal, 0.2),
    labelLarge = sans(12, 16, FontWeight.SemiBold, 1.5),
    labelSmall = serif(11, 14, FontWeight.Normal, 0.5).copy(fontStyle = FontStyle.Italic),
)

private val RegattaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp),
)

// Sans berjarak lebar pada judul dan label; isi catatan tetap rapat agar nyaman dibaca.
private val RegattaTypography = JotterTypography.copy(
    headlineSmall = JotterTypography.headlineSmall.copy(letterSpacing = 0.8.sp),
    titleLarge = JotterTypography.titleLarge.copy(letterSpacing = 1.2.sp),
    titleMedium = JotterTypography.titleMedium.copy(letterSpacing = 0.8.sp),
    titleSmall = JotterTypography.titleSmall.copy(letterSpacing = 0.8.sp),
    labelLarge = JotterTypography.labelLarge.copy(letterSpacing = 0.8.sp),
    labelSmall = JotterTypography.labelSmall.copy(letterSpacing = 0.5.sp),
)

// Brush latar dibuat sekali per tema, bukan di setiap komposisi.
private val RootBrushes = AppTheme.entries.associateWith { Brush.verticalGradient(gradientFor(it)) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JotterTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val theme by ThemeManager.flow(context).collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalRelief provides reliefFor(theme)) {
        MaterialTheme(
            colorScheme = colorSchemeFor(theme),
            shapes = when (theme) {
                AppTheme.BURGUNDY -> BurgundyShapes
                AppTheme.REGATTA -> RegattaShapes
                else -> JotterShapes
            },
            typography = when (theme) {
                AppTheme.BURGUNDY -> BurgundyTypography
                AppTheme.REGATTA -> RegattaTypography
                else -> JotterTypography
            },
        ) {
            // Aturan user: tanpa riak dan tanpa efek regang gulir bawaan, di seluruh app.
            CompositionLocalProvider(LocalRippleConfiguration provides null, LocalOverscrollFactory provides null) {
                // Gradient (atau solid hitam utk AMOLED) digambar SEKALI di sini, di root - semua
                // screen anak otomatis "tembus" lihat ini krn Scaffold mereka pakai
                // colorScheme.background apa adanya (transparent utk tema gradasi), 0 screen lain
                // perlu disentuh satu2.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(RootBrushes.getValue(theme))
                ) {
                    content()
                }
            }
        }
    }
}
