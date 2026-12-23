package com.jotter.notes.ui.screens

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jotter.notes.ui.components.ReliefDialog
import androidx.activity.compose.BackHandler
import com.jotter.notes.ui.components.JotterHeader
import com.jotter.notes.ui.components.SelectionAction
import com.jotter.notes.ui.components.SelectionBar
import com.jotter.notes.ui.components.SelectionTopBar
import com.jotter.notes.ui.components.ReliefSnackbarHost
import com.jotter.notes.ui.components.ReliefTextButton
import com.jotter.notes.ui.components.ReliefIconButton
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jotter.notes.data.Note
import com.jotter.notes.ui.components.NoteCard
import com.jotter.notes.viewmodel.NotesViewModel
import kotlinx.coroutines.launch

enum class FilteredMode { ARCHIVE, TRASH }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilteredNotesScreen(
    mode: FilteredMode,
    viewModel: NotesViewModel = viewModel(),
    onOpenNote: (String) -> Unit,
    onBack: () -> Unit
) {
    val isArchive = mode == FilteredMode.ARCHIVE
    val notes by (if (isArchive) viewModel.archivedNotes else viewModel.trashedNotes).collectAsStateWithLifecycle()
    var pendingPermanentDelete by remember { mutableStateOf<List<Note>>(emptyList()) }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    val chosen = notes.filter { it.id in selectedIds }
    val selecting = chosen.isNotEmpty()
    BackHandler(enabled = selecting) { selectedIds = emptySet() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Umpan balik Snackbar utk aksi Restore/Unarchive/Hapus(→sampah) — sebelumnya senyap total.
    // Tombol "Urungkan" hanya utk aksi reversible; hapus permanen (di bawah) sengaja TANPA undo.
    fun showUndo(message: String, onUndo: () -> Unit) {
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Urungkan",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    Scaffold(
        snackbarHost = { ReliefSnackbarHost(snackbarHostState) },
        topBar = {
            if (selecting) {
                SelectionTopBar(
                    count = chosen.size,
                    total = notes.size,
                    onClose = { selectedIds = emptySet() },
                    onSelectAll = { selectedIds = notes.map { it.id }.toSet() }
                )
            } else {
                JotterHeader(title = if (isArchive) "Arsip" else "Sampah") {
                    ReliefIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
                }
            }
        },
        bottomBar = {
            if (selecting) {
                val ids = chosen.map { it.id }
                SelectionBar(
                    listOf(
                        SelectionAction(
                            if (isArchive) "Buka Arsip" else "Pulihkan",
                            if (isArchive) Icons.Default.Unarchive else Icons.Default.RestoreFromTrash
                        ) {
                            selectedIds = emptySet()
                            if (isArchive) {
                                ids.forEach { viewModel.unarchiveNote(it) }
                                showUndo("${ids.size} catatan dikeluarkan dari arsip") { ids.forEach { viewModel.archiveNote(it) } }
                            } else {
                                ids.forEach { viewModel.restoreNote(it) }
                                showUndo("${ids.size} catatan dipulihkan") { ids.forEach { viewModel.trashNote(it) } }
                            }
                        },
                        SelectionAction(if (isArchive) "Hapus" else "Hapus Permanen", Icons.Default.Delete) {
                            if (isArchive) {
                                selectedIds = emptySet()
                                ids.forEach { viewModel.trashNote(it) }
                                showUndo("${ids.size} catatan dipindah ke sampah") { ids.forEach { viewModel.restoreNote(it) } }
                            } else {
                                pendingPermanentDelete = chosen
                            }
                        }
                    )
                )
            }
        }
    ) { padding ->
        if (notes.isEmpty()) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (isArchive) "Arsip kosong" else "Sampah kosong", color = Color.Gray)
            }
        } else {
            LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(notes, key = { it.id }) { note ->
                    val toggle = { selectedIds = if (note.id in selectedIds) selectedIds - note.id else selectedIds + note.id }
                    NoteCard(
                        note = note,
                        onTap = { if (selecting) toggle() else onOpenNote(note.id) },
                        onLongPress = toggle,
                        selected = note.id in selectedIds
                    )
                }
            }
        }
    }

    // Hapus permanen (Sampah) tidak bisa dibatalkan — WAJIB konfirmasi eksplisit dulu, tidak
    // boleh langsung jalan sekali ketuk. Judul note terkunci tetap disamarkan di sini,
    // konsisten dgn masking di NoteCard/CalendarScreen (tidak membocorkan isi lewat dialog).
    pendingPermanentDelete.takeIf { it.isNotEmpty() }?.let { doomed ->
        ReliefDialog(
            onDismissRequest = { pendingPermanentDelete = emptyList() },
            title = { Text("Hapus Permanen?") },
            text = {
                Text("${doomed.size} catatan akan dihapus permanen dan tidak bisa dipulihkan lagi.")
            },
            confirmButton = {
                ReliefTextButton(onClick = {
                    doomed.forEach { viewModel.permanentDelete(it.id) }
                    pendingPermanentDelete = emptyList()
                    selectedIds = emptySet()
                    scope.launch { snackbarHostState.showSnackbar("Catatan dihapus permanen", duration = SnackbarDuration.Short) }
                }) { Text("Hapus Permanen", color = Color(0xFFFF3B30)) }
            },
            dismissButton = {
                ReliefTextButton(onClick = { pendingPermanentDelete = emptyList() }) { Text("Batal") }
            }
        )
    }
}
