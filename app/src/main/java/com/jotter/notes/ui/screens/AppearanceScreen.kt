package com.jotter.notes.ui.screens

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jotter.notes.ui.components.FitText
import com.jotter.notes.ui.components.JotterHeader
import com.jotter.notes.ui.components.ReliefIconButton
import com.jotter.notes.ui.theme.AppTheme
import com.jotter.notes.ui.theme.JotterSecondaryLabel
import com.jotter.notes.ui.theme.LocalRelief
import com.jotter.notes.ui.theme.ThemeManager
import com.jotter.notes.ui.theme.instantPress
import com.jotter.notes.ui.theme.rememberPressState
import com.jotter.notes.ui.theme.zRaised

private val CardShape = RoundedCornerShape(20.dp)
private val PreviewShape = RoundedCornerShape(14.dp)
private val DescriptionMinHeight = 560.dp
private val PreviewBrushes = AppTheme.entries.associateWith { Brush.verticalGradient(it.previewSwatch) }

private fun describe(theme: AppTheme): String = when (theme) {
    AppTheme.AMOLED -> "Abu-biru sangat gelap, aksen biru"
    AppTheme.AURORA -> "Gradasi nila dan ungu malam"
    AppTheme.SUNSET -> "Gradasi ungu ke merah muda senja"
    AppTheme.OCEAN -> "Gradasi biru laut ke toska"
    AppTheme.BURGUNDY -> "Anggur tua, emas, huruf klasik"
    AppTheme.REGATTA -> "Biru dongker, perak, merah bendera"
}

/** Layar penuh pemilih tema: satu kartu lega per tema, membagi tinggi layar tanpa gulir. */
@Composable
fun AppearanceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val current by ThemeManager.flow(context).collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            JotterHeader(title = "Tampilan", subtitle = "Tema ${current.label}") {
                ReliefIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
            }
        }
    ) { padding ->
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            val showDescription = maxHeight >= DescriptionMinHeight
            Column(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppTheme.entries.forEach { theme ->
                    ThemeOption(
                        theme = theme,
                        isSelected = theme == current,
                        showDescription = showDescription,
                        onSelect = { ThemeManager.setTheme(context, theme) },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeOption(
    theme: AppTheme,
    isSelected: Boolean,
    showDescription: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier
) {
    val press = rememberPressState()
    Row(
        modifier
            .semantics { selected = isSelected }
            .instantPress(press)
            .zRaised(LocalRelief.current, CardShape, depth = 4.dp, pressed = { press.value })
            .clickable(interactionSource = null, indication = null, role = Role.RadioButton, onClick = onSelect)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val frame = if (isSelected) {
            Modifier.border(3.dp, MaterialTheme.colorScheme.primary, PreviewShape)
        } else {
            Modifier
        }
        Box(
            Modifier
                .width(88.dp)
                .fillMaxHeight()
                .clip(PreviewShape)
                .background(PreviewBrushes.getValue(theme))
                .then(frame),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) Icon(Icons.Default.Check, "Aktif", tint = Color.White)
        }
        Column(Modifier.weight(1f)) {
            FitText(theme.label, MaterialTheme.typography.titleLarge, Color.White)
            if (showDescription) {
                Text(describe(theme), style = MaterialTheme.typography.bodyMedium, color = JotterSecondaryLabel)
            }
        }
    }
}
