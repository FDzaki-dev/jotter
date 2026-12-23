package com.jotter.notes.ui.components

import com.jotter.notes.ui.theme.LocalRelief
import com.jotter.notes.ui.theme.zRecessed
import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.collections.immutable.ImmutableList
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.jotter.notes.data.ChecklistItem

private val RowMinHeight = 52.dp
private const val MAX_HISTORY = 50

/** Dialog yang sedang terbuka: tambah item (di posisi [insertAt]) atau ubah item [editId]. */
private data class ItemDialog(val insertAt: Int = 0, val editId: String? = null, val text: String = "")

/** Mode lihat: ketuk baris untuk mencentang; urutan tidak berubah. */
@Composable
fun ChecklistViewList(
    items: ImmutableList<ChecklistItem>,
    onChange: (List<ChecklistItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    var dialog by remember { mutableStateOf<ItemDialog?>(null) }
    LazyColumn(modifier.fillMaxWidth()) {
        itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
            ViewRow(
                item = item,
                onToggle = { checked -> onChange(items.map { if (it.id == item.id) it.copy(isChecked = checked) else it }) },
                onEdit = { dialog = ItemDialog(editId = item.id, text = item.text) },
                onDelete = { onChange(items.filter { it.id != item.id }) },
                onInsertBelow = { dialog = ItemDialog(insertAt = index + 1) }
            )
            HorizontalDivider()
        }
    }
    dialog?.let { open -> ChecklistItemDialog(open, items, onChange, onDialog = { dialog = it }) }
}

@Composable
private fun ViewRow(
    item: ChecklistItem,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInsertBelow: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .toggleable(
                value = item.isChecked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Checkbox,
                onValueChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle(it)
                }
            )
    ) {
        ItemText(item, Modifier.weight(1f))
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (item.isChecked) {
                Icon(Icons.Default.Check, "Selesai", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                ReliefIconButton(onClick = { menuOpen = true }) { Icon(Icons.Default.MoreVert, "Menu item") }
                ItemMenu(
                    expanded = menuOpen,
                    title = item.text,
                    onDismiss = { menuOpen = false },
                    actions = listOf(
                        "Sunting" to onEdit,
                        "Hapus" to onDelete,
                        "Sisipkan item di bawah" to onInsertBelow,
                        "Pencarian Web" to { searchWeb(context, item.text) },
                        "Salin ke papan klip" to { copyText(context, item.text) }
                    )
                )
            }
        }
    }
}

@Composable
private fun ItemText(item: ChecklistItem, modifier: Modifier = Modifier) {
    Text(
        item.text,
        modifier = modifier.padding(vertical = 12.dp, horizontal = 4.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        textDecoration = if (item.isChecked) TextDecoration.LineThrough else null
    )
}

/** Menu satu item: baris pertama = teks item sebagai judul. */
@Composable
private fun ItemMenu(
    expanded: Boolean,
    title: String,
    onDismiss: () -> Unit,
    actions: List<Pair<String, () -> Unit>>
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = LocalRelief.current.raised) {
        Text(
            title,
            modifier = Modifier.widthIn(max = 260.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        actions.forEach { (label, action) ->
            ReliefMenuItem(label) { onDismiss(); action() }
        }
    }
}

private fun searchWeb(context: Context, query: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query)) }
        .onFailure { Toast.makeText(context, "Tidak ada aplikasi pencarian web", Toast.LENGTH_SHORT).show() }
}

private fun copyText(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Jotter", text))
    // Android 13+ sudah menampilkan konfirmasi salin sendiri.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, "Disalin", Toast.LENGTH_SHORT).show()
    }
}

/** Riwayat urung/ulang selama satu sesi sunting. */
private data class History(val undo: List<List<ChecklistItem>> = emptyList(), val redo: List<List<ChecklistItem>> = emptyList()) {
    fun record(current: List<ChecklistItem>) = History(undo = (undo + listOf(current)).takeLast(MAX_HISTORY))
}

/** Mode sunting: tambah (atas/bawah), seret untuk mengurutkan, hapus, ketuk teks untuk mengubah, urung/ulang. */
@Composable
fun ChecklistEditList(
    items: ImmutableList<ChecklistItem>,
    onChange: (List<ChecklistItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    var history by remember { mutableStateOf(History()) }
    var dialog by remember { mutableStateOf<ItemDialog?>(null) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()
    val latestItems by rememberUpdatedState(items)
    val latestOnChange by rememberUpdatedState(onChange)

    fun commit(next: List<ChecklistItem>) {
        history = history.record(latestItems)
        latestOnChange(next)
    }

    Column(modifier.fillMaxWidth()) {
        LazyColumn(Modifier.weight(1f), state = listState) {
            item(key = "tambah_atas") { AddRow { dialog = ItemDialog(insertAt = 0) } }
            itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                val dragged = draggingId == item.id
                Column(
                    if (dragged) {
                        Modifier.zIndex(1f).graphicsLayer { translationY = dragOffset }
                    } else {
                        Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
                    }
                ) {
                    EditRow(
                        item = item,
                        modifier = Modifier.pointerInput(item.id) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    history = history.record(latestItems)
                                    draggingId = item.id
                                    dragOffset = 0f
                                },
                                onDragEnd = { draggingId = null },
                                onDragCancel = { draggingId = null }
                            ) { change, amount ->
                                change.consume()
                                dragOffset += amount
                                val moved = moveIfPassed(latestItems, item.id, dragOffset, listState)
                                if (moved != null) {
                                    dragOffset -= moved.second
                                    latestOnChange(moved.first)
                                }
                            }
                        },
                        onEdit = { dialog = ItemDialog(editId = item.id, text = item.text) },
                        onDelete = { commit(latestItems.filter { it.id != item.id }) },
                        onInsertBelow = { dialog = ItemDialog(insertAt = index + 1) }
                    )
                    HorizontalDivider()
                }
            }
            item(key = "tambah_bawah") { AddRow { dialog = ItemDialog(insertAt = latestItems.size) } }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            ReliefIconButton(
                enabled = history.undo.isNotEmpty(),
                onClick = {
                    val previous = history.undo.last()
                    history = History(history.undo.dropLast(1), history.redo + listOf(items))
                    onChange(previous)
                }
            ) { Icon(Icons.AutoMirrored.Filled.Undo, "Urungkan") }
            Spacer(Modifier.width(32.dp))
            ReliefIconButton(
                enabled = history.redo.isNotEmpty(),
                onClick = {
                    val next = history.redo.last()
                    history = History(history.undo + listOf(items), history.redo.dropLast(1))
                    onChange(next)
                }
            ) { Icon(Icons.AutoMirrored.Filled.Redo, "Ulangi") }
        }
    }
    dialog?.let { open -> ChecklistItemDialog(open, items, { commit(it) }, onDialog = { dialog = it }) }
}

/** Daftar baru + tinggi tetangga bila item yang diseret sudah melewati separuh tetangganya; selain itu null. */
private fun moveIfPassed(
    items: List<ChecklistItem>,
    id: String,
    offset: Float,
    listState: LazyListState
): Pair<List<ChecklistItem>, Float>? {
    val from = items.indexOfFirst { it.id == id }
    val to = if (offset > 0) from + 1 else from - 1
    if (from < 0 || to !in items.indices) return null
    val neighbor = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == items[to].id } ?: return null
    if (kotlin.math.abs(offset) <= neighbor.size / 2f) return null
    val next = items.toMutableList().apply { add(to, removeAt(from)) }
    return next to if (offset > 0) neighbor.size.toFloat() else -neighbor.size.toFloat()
}

@Composable
private fun AddRow(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = RowMinHeight).clickable(onClick = onClick)
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { Icon(Icons.Default.AddCircle, null) }
        Text("Tambah Barang", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    HorizontalDivider()
}

@Composable
private fun EditRow(
    item: ChecklistItem,
    modifier: Modifier,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onInsertBelow: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = RowMinHeight)
    ) {
        Box(
            modifier.size(48.dp).semantics { contentDescription = "Seret untuk mengurutkan" },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.UnfoldMore, null) }
        // Ketuk = sunting teks; tahan = menu item.
        Box(Modifier.weight(1f)) {
            ItemText(
                item,
                Modifier.fillMaxWidth().combinedClickable(
                    onClick = onEdit,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    }
                )
            )
            ItemMenu(
                expanded = menuOpen,
                title = item.text,
                onDismiss = { menuOpen = false },
                actions = listOf(
                    "Sisipkan item di bawah" to onInsertBelow,
                    "Salin ke papan klip" to { copyText(context, item.text) }
                )
            )
        }
        ReliefIconButton(onClick = onDelete) {
            Icon(Icons.Default.Close, "Hapus item", tint = MaterialTheme.colorScheme.error)
        }
    }
}

/** "Selanjutnya" menambah lalu mengosongkan kolom; "Oke" menambah/menyimpan lalu menutup. */
@Composable
private fun ChecklistItemDialog(
    dialog: ItemDialog,
    items: List<ChecklistItem>,
    onChange: (List<ChecklistItem>) -> Unit,
    onDialog: (ItemDialog?) -> Unit
) {
    val focus = remember { FocusRequester() }
    val adding = dialog.editId == null

    fun apply() {
        val text = dialog.text.trim()
        if (text.isEmpty()) return
        if (adding) {
            val at = dialog.insertAt.coerceIn(0, items.size)
            onChange(items.toMutableList().apply { add(at, ChecklistItem(text = text)) })
        } else {
            onChange(items.map { if (it.id == dialog.editId) it.copy(text = text) else it })
        }
    }

    fun next() {
        if (dialog.text.isBlank()) return
        apply()
        onDialog(ItemDialog(insertAt = dialog.insertAt + 1))
    }

    fun done() {
        apply()
        onDialog(null)
    }

    // App ditinggalkan saat mengetik: teks dimasukkan dulu agar ikut tersimpan oleh editor.
    val latestDone by rememberUpdatedState({ done() })
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity) {
        val observer = object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                latestDone()
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    ReliefDialog(
        onDismissRequest = { onDialog(null) },
        title = { Text(if (adding) "Tambah Barang" else "Sunting") },
        text = {
            OutlinedTextField(
                value = dialog.text,
                onValueChange = { onDialog(dialog.copy(text = it)) },
                modifier = Modifier.fillMaxWidth().focusRequester(focus).zRecessed(LocalRelief.current, FieldShape),
                shape = FieldShape,
                colors = reliefFieldColors(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = if (adding) ImeAction.Next else ImeAction.Done),
                keyboardActions = KeyboardActions(onNext = { next() }, onDone = { done() })
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        },
        confirmButton = { ReliefTextButton(onClick = { done() }) { Text("Oke") } },
        dismissButton = {
            Row {
                if (adding) ReliefTextButton(onClick = { next() }) { Text("Selanjutnya") }
                ReliefTextButton(onClick = { onDialog(null) }) { Text("Batal") }
            }
        }
    )
}
