package com.jotter.notes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import com.jotter.notes.ui.theme.JotterSecondaryLabel
import com.jotter.notes.ui.theme.LocalRelief
import com.jotter.notes.ui.theme.zAccentWell
import com.jotter.notes.ui.theme.zRecessed
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jotter.notes.ui.theme.OpaqueSurfaceContainer
import com.jotter.notes.updater.ReleaseAsset
import com.jotter.notes.viewmodel.UpdaterUiState
import java.io.File

// v2_Batch58: FIX bug "regresi visual di tab download" - dialog updater gak pernah di-set
// `containerColor`, jatuh ke token M3 transparan di tema gradasi (akar sama dgn NoteCard.kt
// Batch56 & ModalBottomSheet Batch57). v2_Batch61: constant-nya (`OpaqueDialogContainer`, dulu
// SENGAJA diduplikasi lokal) sekarang dikonsolidasi ke `OpaqueSurfaceContainer` di Color.kt.

/**
 * Dialog rounded/minimal (cupertino-look, konsisten dgn JotterShapes bawaan AlertDialog Material3)
 * utk seluruh alur in-app updater — dipanggil dari SettingsScreen berdasarkan [UpdaterUiState]
 * milik SettingsViewModel. Sengaja TIDAK render apapun utk Idle/Checking (Checking ditampilkan
 * sbg spinner inline di baris "Cek Pembaruan" milik SettingsScreen, bukan dialog).
 */
@Composable
fun UpdateDialog(
    state: UpdaterUiState,
    installedVersionName: String,
    onDismiss: () -> Unit,
    onStartDownload: (asset: ReleaseAsset, tagName: String) -> Unit,
    onInstall: (file: File, tagName: String) -> Unit
) {
    when (state) {
        is UpdaterUiState.Available -> ReliefDialog(
            onDismissRequest = onDismiss,
            title = { Text("Pembaruan tersedia") },
            text = { ReleaseOverview(installedVersionName, state.release.tagName, state.release.body, state.asset.size) },
            confirmButton = {
                ReliefTextButton(onClick = { onStartDownload(state.asset, state.release.tagName) }, primary = true) {
                    Text("Unduh & pasang")
                }
            },
            dismissButton = { ReliefTextButton(onClick = onDismiss) { Text("Nanti") } }
        )

        is UpdaterUiState.NoMatchingAsset -> ReliefDialog(
            onDismissRequest = onDismiss,
            title = { Text("Pembaruan Tersedia") },
            text = { Text("Rilis ${state.release.tagName} ditemukan, tapi tidak ada APK yang cocok dengan arsitektur perangkat ini.") },
            confirmButton = { ReliefTextButton(onClick = onDismiss) { Text("OK") } }
        )

        is UpdaterUiState.Downloading -> ReliefDialog(
            onDismissRequest = {}, // non-dismissable selama unduhan berjalan
            title = { Text("Mengunduh Pembaruan") },
            text = {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    if (state.totalBytes > 0) {
                        DownloadProgress(state.bytesRead, state.totalBytes)
                    } else {
                        CircularProgressIndicator()
                    }
                }
            },
            confirmButton = {}
        )

        is UpdaterUiState.ReadyToInstall -> ReliefDialog(
            onDismissRequest = onDismiss,
            title = { Text("Siap Dipasang") },
            text = { Text("Pembaruan sudah selesai diunduh. Lanjutkan proses instalasi?") },
            confirmButton = {
                ReliefTextButton(onClick = { onInstall(state.file, state.tagName) }) { Text("Pasang") }
            },
            dismissButton = { ReliefTextButton(onClick = onDismiss) { Text("Batal") } }
        )

        is UpdaterUiState.UpToDate -> ReliefDialog(
            onDismissRequest = onDismiss,
            title = { Text("Sudah Terbaru") },
            text = { Text("Kamu sudah memakai versi terbaru Jotter.") },
            confirmButton = { ReliefTextButton(onClick = onDismiss) { Text("OK") } }
        )

        is UpdaterUiState.CheckError -> ReliefDialog(
            onDismissRequest = onDismiss,
            title = { Text("Gagal Memeriksa Pembaruan") },
            text = { Text(state.message) },
            confirmButton = { ReliefTextButton(onClick = onDismiss) { Text("OK") } }
        )

        is UpdaterUiState.DownloadError -> ReliefDialog(
            onDismissRequest = onDismiss,
            title = { Text("Gagal Mengunduh") },
            text = { Text(state.message) },
            confirmButton = { ReliefTextButton(onClick = onDismiss) { Text("OK") } }
        )

        UpdaterUiState.Idle, UpdaterUiState.Checking -> Unit
    }
}

@Composable
private fun ReleaseOverview(installed: String, tag: String, body: String, size: Long) {
    val notes = remember(body) { releaseNotes(body) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VersionTile("Terpasang", buildLabel(installed), false, Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "menjadi", tint = JotterSecondaryLabel)
            VersionTile("Terbaru", buildLabel(tag), true, Modifier.weight(1f))
        }
        Text("Ukuran unduhan ${formatSize(size)}", style = MaterialTheme.typography.labelSmall, color = JotterSecondaryLabel)
        Text("Yang baru", style = MaterialTheme.typography.titleSmall)
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .zRecessed(LocalRelief.current, FieldShape)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            notes.forEach { Text(if (notes.size > 1) "•  $it" else it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun VersionTile(caption: String, value: String, highlight: Boolean, modifier: Modifier) {
    val relief = LocalRelief.current
    val well = if (highlight) Modifier.zAccentWell(relief, FieldShape) else Modifier.zRecessed(relief, FieldShape)
    Column(modifier.then(well).padding(vertical = 10.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        FitText(caption, MaterialTheme.typography.labelSmall, Color.White)
        FitText(value, MaterialTheme.typography.titleLarge, Color.White)
    }
}

@Composable
private fun DownloadProgress(read: Long, total: Long) {
    val fraction = (read.toFloat() / total).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FitText("${(fraction * 100).toInt()}%", MaterialTheme.typography.titleLarge, Color.White)
        Box(Modifier.fillMaxWidth().height(16.dp).zRecessed(LocalRelief.current, CircleShape, inset = 2.dp).padding(3.dp)) {
            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(LocalRelief.current.accent, CircleShape))
        }
        Text("${formatSize(read)} dari ${formatSize(total)}", style = MaterialTheme.typography.labelSmall, color = JotterSecondaryLabel)
    }
}

/** Nomor build dari `2.0.0-build160` (terpasang) atau `build-20261222-161` (tag rilis). */
internal fun buildLabel(versionOrTag: String): String =
    Regex("(?:build|-)(\\d+)$").find(versionOrTag)?.let { "#" + it.groupValues[1] } ?: versionOrTag

/** Body rilis GitHub -> catatan bersih: tanpa markdown, hash commit, awalan Batch, dan daftar APK. */
internal fun releaseNotes(body: String): List<String> = body
    .substringBefore("### APK per arsitektur")
    .lines()
    .map { it.trim() }
    .filterNot { it.startsWith("#") || it.startsWith("**Build:**") }
    .map {
        it.replace(Regex("^\\*\\*Commit:\\*\\*\\s*`[0-9a-f]+`\\s*—\\s*"), "")
            .replace("**", "")
            .replace("`", "")
            .replace(Regex("^Batch\\s+\\S+:\\s*"), "")
            .replace(Regex("^[-*]\\s+"), "")
    }
    .filter { it.isNotEmpty() }
    .ifEmpty { listOf("Tidak ada catatan rilis.") }

private fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var unitIndex = 0
    while (value >= 1024 && unitIndex < units.size - 1) {
        value /= 1024
        unitIndex++
    }
    return "%.1f %s".format(value, units[unitIndex])
}
