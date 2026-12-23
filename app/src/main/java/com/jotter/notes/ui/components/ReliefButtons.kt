package com.jotter.notes.ui.components

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import com.jotter.notes.ui.theme.zAccentWell
import com.jotter.notes.ui.theme.zRecessed
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.jotter.notes.ui.theme.JotterSecondaryLabel
import com.jotter.notes.ui.theme.OpaqueSurfaceContainer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.jotter.notes.ui.theme.LocalRelief
import com.jotter.notes.ui.theme.instantPress
import com.jotter.notes.ui.theme.rememberPressState
import com.jotter.notes.ui.theme.zRaised

private val ButtonShape = RoundedCornerShape(14.dp)
private const val DisabledAlpha = 0.4f

/** Dasar tombol relief: tanpa riak, langsung cekung saat disentuh; nonaktif = pudar dan diam. */
@Composable
private fun Modifier.reliefButton(
    shape: Shape,
    enabled: Boolean,
    onClick: () -> Unit,
    face: Color = LocalRelief.current.raised,
    role: Role = Role.Button
): Modifier {
    val press = rememberPressState()
    return alpha(if (enabled) 1f else DisabledAlpha)
        .then(if (enabled) Modifier.instantPress(press) else Modifier)
        .zRaised(LocalRelief.current, shape, face = face, depth = 3.dp, pressed = { enabled && press.value })
        .clickable(interactionSource = null, indication = null, enabled = enabled, role = role, onClick = onClick)
}

/** Pengganti TextButton / Button / FilledTonalButton. */
@Composable
fun ReliefTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .heightIn(min = 48.dp)
            .reliefButton(ButtonShape, enabled, onClick, if (primary) LocalRelief.current.accent else LocalRelief.current.raised)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides if (primary) Color.White else scheme.primary) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
        }
    }
}

/** Pengganti IconButton. */
@Composable
fun ReliefIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .padding(4.dp)
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .reliefButton(CircleShape, enabled, onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

/** Pengganti tombol mengambang: lempeng berwarna aksen. */
@Composable
fun ReliefFab(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .heightIn(min = 56.dp)
            .reliefButton(ButtonShape, true, onClick, LocalRelief.current.accent)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
        }
    }
}

/** Pengganti DropdownMenuItem berisi teks saja. */
@Composable
fun ReliefMenuItem(label: String, onClick: () -> Unit) {
    ReliefTextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)
    ) { Text(label) }
}

/** Pengganti FilterChip / InputChip / AssistChip. Terpilih = warna aksen. */
@Composable
fun ReliefChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val face = if (selected) LocalRelief.current.accent else LocalRelief.current.raised
    Row(
        modifier
            .padding(vertical = 3.dp)
            .semantics { this.selected = selected }
            .heightIn(min = 40.dp)
            .reliefButton(ButtonShape, true, onClick, face)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides if (selected) Color.White else JotterSecondaryLabel) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                leadingIcon?.invoke()
                label()
                trailingIcon?.invoke()
            }
        }
    }
}

/** SnackbarHost dengan tombol aksi (mis. "Urungkan") bergaya relief. */
@Composable
fun ReliefSnackbarHost(state: SnackbarHostState) {
    SnackbarHost(state) { data ->
        Snackbar(
            containerColor = OpaqueSurfaceContainer,
            contentColor = Color.White,
            action = data.visuals.actionLabel?.let { label ->
                { ReliefTextButton(onClick = data::performAction) { Text(label) } }
            }
        ) { Text(data.visuals.message) }
    }
}

/** Pengganti Switch: alur cekung + kenop timbul, berpindah seketika. */
@Composable
fun ReliefSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) {
    val relief = LocalRelief.current
    val toggle = if (onCheckedChange == null) {
        Modifier
    } else {
        Modifier.toggleable(
            value = checked,
            interactionSource = null,
            indication = null,
            role = Role.Switch,
            onValueChange = onCheckedChange
        )
    }
    Box(toggle.sizeIn(minWidth = 56.dp, minHeight = 48.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(width = 56.dp, height = 32.dp)
                .then(
                    if (checked) {
                        Modifier.zAccentWell(relief, CircleShape)
                    } else {
                        Modifier.zRecessed(relief, CircleShape, inset = 3.dp)
                    }
                )
                .padding(3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(Modifier.size(26.dp).zRaised(relief, CircleShape, face = relief.bevel, depth = 2.dp))
        }
    }
}

/** Baris daftar. Dengan [onClick] ia menjadi lempeng timbul yang langsung cekung saat disentuh. */
@Composable
fun ReliefListItem(
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClick: (() -> Unit)? = null
) {
    val pressable = if (onClick == null) {
        Modifier
    } else {
        Modifier.padding(vertical = 7.dp).reliefButton(ButtonShape, enabled, onClick, role = role)
    }
    ListItem(
        headlineContent = headlineContent,
        modifier = modifier.then(pressable),
        supportingContent = supportingContent,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

/** Pengganti AlertDialog: lempeng timbul berlatar opak, tombol boleh turun baris. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReliefDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null
) {
    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        Column(
            Modifier
                .zRaised(LocalRelief.current, MaterialTheme.shapes.extraLarge)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                title?.let { ProvideTextStyle(MaterialTheme.typography.headlineSmall, it) }
                text?.let {
                    Box(Modifier.weight(1f, fill = false)) { ProvideTextStyle(MaterialTheme.typography.bodyMedium, it) }
                }
            }
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                dismissButton?.invoke()
                confirmButton()
            }
        }
    }
}

val FieldShape = RoundedCornerShape(14.dp)

/** Kolom teks cekung: garis tepi hanya muncul saat fokus. Pasangkan dengan `zRecessed(FieldShape)`. */
@Composable
fun reliefFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = Color.Transparent
)
