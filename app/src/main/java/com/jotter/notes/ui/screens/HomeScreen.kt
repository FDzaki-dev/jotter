package com.jotter.notes.ui.screens

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.jotter.notes.auth.AuthManager
import com.jotter.notes.data.ReminderRepeat
import com.jotter.notes.ui.components.SelectionAction
import com.jotter.notes.ui.components.SelectionBar
import com.jotter.notes.ui.components.SelectionTopBar
import com.jotter.notes.ui.theme.NoteColors
import com.jotter.notes.ui.theme.noteColorFor
import java.util.UUID
import com.jotter.notes.ui.components.ReliefDialog
import com.jotter.notes.ui.components.ReliefListItem
import com.jotter.notes.ui.theme.LocalRelief
import com.jotter.notes.ui.theme.zRecessed
import com.jotter.notes.ui.components.ReliefSnackbarHost
import com.jotter.notes.ui.components.ReliefChip
import com.jotter.notes.ui.components.ReliefTextButton
import com.jotter.notes.ui.components.ReliefIconButton
import com.jotter.notes.ui.components.ReliefFab
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jotter.notes.backup.BackupFileInfo
import com.jotter.notes.backup.BackupManager
import com.jotter.notes.backup.RestoreResult
import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteLabels
import com.jotter.notes.data.NoteType
import com.jotter.notes.data.SortMode
import com.jotter.notes.ui.components.CardDensity
import com.jotter.notes.ui.components.JotterHeader
import com.jotter.notes.ui.components.JotterSheet
import com.jotter.notes.ui.components.NoWindowInsets
import com.jotter.notes.ui.components.NoteCard
import com.jotter.notes.ui.theme.JotterSecondaryLabel
import com.jotter.notes.ui.theme.OpaqueSurfaceContainer
import com.jotter.notes.viewmodel.NotesViewModel
import com.jotter.notes.viewmodel.ViewMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Sengaja top-level (bukan `remember`/ViewModel) — deteksi restore cuma boleh jalan SEKALI per
 * proses app (bukan tiap kali HomeScreen di-compose ulang pas navigasi balik dari layar lain),
 * biar gak nge-nag user berulang kali kalau mereka pilih "Nanti" tapi belum sempat bikin catatan
 * baru. Reset otomatis tiap proses app baru (cold start) — itu memang semantik yang diinginkan. */
private var restoreCheckDoneThisProcess = false

// v2_Batch57: FIX bug nyata "background text" - `ModalBottomSheet` ("Urutkan"/"Tampilan") gak
// pernah di-set `containerColor`, jatuh ke token M3 transparan (lihat riwayat Batch56-57 di
// PROJECT_STATE.md). v2_Batch61: constant-nya (`OpaqueSheetContainer`) dikonsolidasi ke
// `OpaqueSurfaceContainer` di Color.kt (nilai sama, 0xFF242426, dipakai bareng UpdateDialog.kt).

// v2_Batch86: konstanta visual Home dihitung SEKALI di top-level (bukan dalam @Composable).
private val SearchShape = RoundedCornerShape(28.dp)
private val EmptyIconBackdrop = Color.White.copy(alpha = 0.08f)
private val ListBottomPadding = 96.dp // ruang agar kartu terakhir tidak tertutup FAB

/** Filter cepat Home (state UI saja, tanpa perubahan DB). Dihitung dari daftar yang sudah
 * melewati pencarian+urutan, jadi jumlah di chip selalu cocok dengan isi daftar. */
private enum class HomeFilter(val label: String, val matches: (Note) -> Boolean) {
    ALL("Semua", { true }),
    PINNED("Disematkan", { it.isPinned }),
    REMINDER("Pengingat", { it.reminderAt != null }),
    CHECKLIST("Checklist", { it.type == NoteType.CHECKLIST }),
    LOCKED("Terkunci", { it.isLocked })
}

/** Label yang bisa dipilih di Home: unik tanpa beda huruf besar, urut abjad. Catatan terkunci tidak ikut (labelnya disembunyikan). */
internal fun availableLabels(notes: List<Note>): List<String> =
    notes.filter { !it.isLocked }
        .flatMap { NoteLabels.parse(it.labels) }
        .distinctBy { it.lowercase() }
        .sortedBy { it.lowercase() }

/** Catatan berlabel [label]; null = semua. */
internal fun notesWithLabel(notes: List<Note>, label: String?): List<Note> =
    if (label == null) {
        notes
    } else {
        notes.filter { note -> !note.isLocked && NoteLabels.parse(note.labels).any { it.equals(label, ignoreCase = true) } }
    }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: NotesViewModel = viewModel(),
    onOpenNote: (String?) -> Unit
) {
    val notes by viewModel.activeNotes.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    var showSortSheet by remember { mutableStateOf(false) }
    // v2_Batch54: dulu toggle langsung (1 tap = ganti ke mode lawan, cuma 2 kemungkinan). Sekarang
    // 4 mode (parity video showcase ColorNote "Lihat": Daftar/Detail/Petak/Petak Besar) gak muat
    // di pola toggle sederhana - butuh sheet pilihan, pola PERSIS sama dgn showSortSheet di atas.
    var showViewSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // Discoverability (sisa P1.8): swipe kiri/kanan di NoteCard utk arsip/hapus selama ini
    // TANPA petunjuk visual apapun - user baru gak bakal nemu sendiri. Dismiss PERMANEN
    // (SharedPreferences, bukan per-sesi) biar gak ganggu user yang udah tau caranya.
    val context = LocalContext.current
    val uiPrefs = remember { context.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE) }
    // v2_Batch86: key baru — petunjuk kini juga mengajarkan long-press (sematkan), tampil sekali lagi.
    var showSwipeHint by remember { mutableStateOf(!uiPrefs.getBoolean("gesture_hint_dismissed_v3", false)) }

    // Deteksi kandidat "app baru di-uninstall+instal ulang / DB corrupt" (Batch39/40 slice 2/2)
    // — Documents/<App>/backup TIDAK ikut kehapus pas uninstall (di luar sandbox app), beda dari
    // Room DB yang lenyap total. isEmpty() cek TOTAL notes tanpa filter (bukan activeNotes yg
    // bisa 0 padahal ada notes lain di arsip/sampah - itu false-positive).
    var restoreSuggestion by remember { mutableStateOf<BackupFileInfo?>(null) }
    LaunchedEffect(Unit) {
        if (restoreCheckDoneThisProcess) return@LaunchedEffect
        restoreCheckDoneThisProcess = true
        if (viewModel.isEmpty()) {
            val info = withContext(Dispatchers.IO) { BackupManager.findLatestBackup(context, "Jotter") }
            if (info != null) restoreSuggestion = info
        }
    }

    // Mode pilih (pola ColorNote): tekan lama memilih, ketuk menambah/mengurangi.
    var selectedIds by rememberSaveable(stateSaver = listSaver<List<String>, String>(save = { it }, restore = { it })) {
        mutableStateOf(emptyList<String>())
    }
    var showColorDialog by remember { mutableStateOf(false) }
    var showReminder by remember { mutableStateOf(false) }
    val selecting = selectedIds.isNotEmpty()
    val chosen = remember(notes, selectedIds) { notes.filter { it.id in selectedIds } }
    fun toggle(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }
    fun clearSelection() {
        selectedIds = emptyList()
    }
    BackHandler(enabled = selecting) { clearSelection() }

    fun notify(message: String, onUndo: (() -> Unit)? = null) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = onUndo?.let { "Urungkan" },
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) onUndo?.invoke()
        }
    }

    /** Terapkan perubahan ke semua yang terpilih, lalu keluar dari mode pilih. */
    fun updateChosen(message: String, change: (Note) -> Note) {
        chosen.forEach { viewModel.saveNote(change(it), it) }
        clearSelection()
        notify(message)
    }

    fun archiveChosen() {
        val ids = chosen.map { it.id }
        ids.forEach { viewModel.archiveNote(it) }
        clearSelection()
        notify("${ids.size} catatan diarsipkan") { ids.forEach { viewModel.unarchiveNote(it) } }
    }

    fun trashChosen() {
        val ids = chosen.map { it.id }
        ids.forEach { viewModel.trashNote(it) }
        clearSelection()
        notify("${ids.size} catatan dipindah ke sampah") { ids.forEach { viewModel.restoreNote(it) } }
    }

    fun moreActions(): List<SelectionAction> = buildList {
        if (chosen.isNotEmpty() && chosen.all { it.type == NoteType.CHECKLIST && !it.isLocked }) {
            add(SelectionAction("Centang", Icons.Default.CheckBox) {
                updateChosen("Checklist dicentang") { note ->
                    note.copy(checklistItems = note.checklistItems.map { it.copy(isChecked = true) })
                }
            })
        }
        add(SelectionAction("Duplikat", Icons.Default.ContentCopy) {
            chosen.forEach {
                viewModel.saveNote(it.copy(id = UUID.randomUUID().toString(), isPinned = false, reminderAt = null), null)
            }
            clearSelection()
            notify("Catatan diduplikat")
        })
        val pin = !chosen.all { it.isPinned }
        add(SelectionAction(if (pin) "Sematkan" else "Lepas sematan", Icons.Default.PushPin) {
            val ids = chosen.map { it.id }
            clearSelection()
            scope.launch {
                val shown = ids.map { viewModel.setPinned(it, pin) }.all { it }
                notify(
                    when {
                        !pin -> "Pin dilepas"
                        shown -> "Disematkan ke status bar"
                        else -> "Disematkan, tetapi notifikasi Jotter dimatikan — aktifkan di pengaturan sistem"
                    }
                )
            }
        })
        add(SelectionAction("Kirim", Icons.AutoMirrored.Filled.Send) {
            // Catatan terkunci tidak pernah ikut terkirim.
            val open = chosen.filterNot { it.isLocked }
            if (open.isEmpty()) notify("Catatan terkunci tidak bisa dikirim") else sendNotes(context, open)
            clearSelection()
        })
        add(SelectionAction("Kunci", Icons.Default.Lock) {
            // Membuka kunci tetap lewat editor (wajib PIN).
            if (AuthManager(context).hasPinSet()) {
                updateChosen("Catatan dikunci") { it.copy(isLocked = true) }
            } else {
                notify("Buat PIN dulu di Pengaturan > Keamanan untuk mengunci catatan")
            }
        })
    }

    // Tips bisa ditutup, diurungkan, dan dipanggil lagi dari sheet "Tampilan".
    fun setHintVisible(visible: Boolean) {
        showSwipeHint = visible
        uiPrefs.edit { putBoolean("gesture_hint_dismissed_v3", !visible) }
    }

    fun announce(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }

    fun dismissHint() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        setHintVisible(false)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Tips disembunyikan — buka lagi lewat tombol Tampilan",
                actionLabel = "Urungkan",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) setHintVisible(true)
        }
    }

    var filter by rememberSaveable { mutableStateOf(HomeFilter.ALL) }
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    // Ganti filter = mulai dari atas. Tanpa ini daftar bertahan di kartu lama dan kartu di atasnya tersembunyi.
    fun scrollToTop() {
        listState.requestScrollToItem(0)
        gridState.requestScrollToItem(0)
    }
    val counts = remember(notes) { HomeFilter.entries.associateWith { f -> notes.count { f.matches(it) } } }
    var pickedLabel by rememberSaveable { mutableStateOf<String?>(null) }
    val labels = remember(notes) { availableLabels(notes) }
    // Label yang sudah tidak dipakai catatan mana pun tidak lagi menyaring.
    val activeLabel = labels.firstOrNull { it.equals(pickedLabel, ignoreCase = true) }
    val labelNotes = remember(notes, activeLabel) { notesWithLabel(notes, activeLabel) }
    val labelCounts = remember(labelNotes) { HomeFilter.entries.associateWith { f -> labelNotes.count { f.matches(it) } } }
    val visibleNotes = remember(labelNotes, filter) {
        if (filter == HomeFilter.ALL) labelNotes else labelNotes.filter { filter.matches(it) }
    }
    val chipFilters = remember(labelCounts, filter) {
        HomeFilter.entries.filter { it == HomeFilter.ALL || it == filter || labelCounts.getValue(it) > 0 }
    }
    val summary = remember(notes, searchQuery, counts) {
        when {
            searchQuery.isNotBlank() -> "${notes.size} hasil pencarian"
            notes.isEmpty() -> "Mulai tulis sesuatu"
            else -> listOfNotNull(
                "${notes.size} catatan",
                counts.getValue(HomeFilter.PINNED).takeIf { it > 0 }?.let { "$it disematkan" },
                counts.getValue(HomeFilter.REMINDER).takeIf { it > 0 }?.let { "$it pengingat" }
            ).joinToString(" · ")
        }
    }

    Scaffold(
        contentWindowInsets = NoWindowInsets,
        snackbarHost = { ReliefSnackbarHost(snackbarHostState) },
        // v2_Batch87: JotterHeader (tinggi mengikuti isi) menggantikan TopAppBar 64dp + inset ganda.
        topBar = {
            if (selecting) {
                SelectionTopBar(
                    count = chosen.size,
                    total = visibleNotes.size,
                    onClose = { clearSelection() },
                    onSelectAll = { selectedIds = visibleNotes.map { it.id } }
                )
            } else JotterHeader(title = "Catatan", subtitle = summary) {
                ReliefIconButton(onClick = { showSortSheet = true }) { Icon(Icons.AutoMirrored.Filled.Sort, "Urutkan") }
                ReliefIconButton(onClick = { showViewSheet = true }) {
                    Icon(viewModeIcon(viewMode), "Tampilan")
                }
            }
        },
        bottomBar = {
            if (selecting) {
                SelectionBar(
                    actions = listOf(
                        SelectionAction("Arsip", Icons.Default.Archive) { archiveChosen() },
                        SelectionAction("Hapus", Icons.Default.Delete) { trashChosen() },
                        SelectionAction("Warna", Icons.Default.Palette) { showColorDialog = true },
                        SelectionAction("Pengingat", Icons.Default.Notifications) { showReminder = true }
                    ),
                    more = moreActions()
                )
            }
        },
        floatingActionButton = {
            if (!selecting) {
                ReliefFab(onClick = { onOpenNote(null) }) {
                    Icon(Icons.Default.Add, null)
                    Text("Catatan baru")
                }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Cari catatan", color = JotterSecondaryLabel) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = JotterSecondaryLabel) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        ReliefIconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Close, "Hapus pencarian")
                        }
                    }
                },
                shape = SearchShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .zRecessed(LocalRelief.current, SearchShape),
                singleLine = true
            )

            // Chip filter cepat: hanya yang punya isi (+ yang sedang aktif) supaya tidak ada chip mati.
            if (chipFilters.size > 1 || filter != HomeFilter.ALL) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    items(chipFilters, key = { it.name }) { f ->
                        ReliefChip(
                            selected = filter == f,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                filter = f
                                scrollToTop()
                            },
                            label = { Text("${f.label} ${labelCounts.getValue(f)}") },
                            leadingIcon = if (filter == f) {
                                { Icon(Icons.Default.Done, contentDescription = "Dipilih", modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                            } else {
                                null
                            },
                        )
                    }
                }
            }

            if (labels.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    items(labels, key = { it.lowercase() }) { label ->
                        val selected = label == activeLabel
                        ReliefChip(
                            selected = selected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pickedLabel = if (selected) null else label
                                scrollToTop()
                            },
                            label = { Text("#$label") },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Default.Done, contentDescription = "Dipilih", modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                            } else {
                                null
                            },
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showSwipeHint && notes.isNotEmpty(),
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Tahan kartu untuk memilih, lalu pakai bar bawah: Arsip, Hapus, Warna, Pengingat, Lainnya",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    ReliefIconButton(onClick = { dismissHint() }) {
                        Icon(Icons.Default.Close, "Tutup", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }

            when {
                notes.isEmpty() && searchQuery.isNotEmpty() -> HomeEmptyState(
                    icon = Icons.Default.SearchOff,
                    title = "Tidak ada hasil",
                    message = "Tidak ada catatan yang cocok dengan \"$searchQuery\"",
                    actionLabel = "Hapus pencarian",
                    onAction = { viewModel.setSearchQuery("") }
                )
                notes.isEmpty() -> HomeEmptyState(
                    icon = Icons.Default.EditNote,
                    title = "Belum ada catatan",
                    message = "Tulis ide, daftar belanja, atau pengingat pertama Anda.",
                    actionLabel = "Buat catatan",
                    onAction = { onOpenNote(null) }
                )
                visibleNotes.isEmpty() -> HomeEmptyState(
                    icon = Icons.Default.FilterList,
                    title = "Tidak ada catatan ${filter.label.lowercase()}",
                    message = "Belum ada catatan yang cocok dengan filter ini.",
                    actionLabel = "Tampilkan semua",
                    onAction = {
                        filter = HomeFilter.ALL
                        pickedLabel = null
                        scrollToTop()
                    }
                )
                viewMode == ViewMode.GRID || viewMode == ViewMode.GRID_LARGE -> {
                    // v2_Batch55: Petak = 3 kolom, Petak Besar = 2 kolom (bukti video showcase ColorNote).
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(if (viewMode == ViewMode.GRID_LARGE) 2 else 3),
                        contentPadding = PaddingValues(start = 12.dp, top = 4.dp, end = 12.dp, bottom = ListBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visibleNotes, key = { it.id }, contentType = { "catatan" }) { note ->
                            // Hanya pergeseran posisi: animasi alpha membuat kartu lama dan baru saling tembus (kedip).
                            Box(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) {
                                NoteCard(
                                    note = note,
                                    onTap = { if (selecting) toggle(note.id) else onOpenNote(note.id) },
                                    onLongPress = { toggle(note.id) },
                                    selected = note.id in selectedIds,
                                    density = if (viewMode == ViewMode.GRID_LARGE) CardDensity.GRID_LARGE else CardDensity.GRID
                                )
                            }
                        }
                    }
                }
                else -> {
                    // "Daftar" (COMPACT, 0 preview) & "Detail" (DETAIL, preview penuh + tanggal).
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(start = 12.dp, top = 4.dp, end = 12.dp, bottom = ListBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visibleNotes, key = { it.id }, contentType = { "catatan" }) { note ->
                            // Hanya pergeseran posisi: animasi alpha membuat kartu lama dan baru saling tembus (kedip).
                            Box(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) {
                                NoteCard(
                                    note = note,
                                    onTap = { if (selecting) toggle(note.id) else onOpenNote(note.id) },
                                    onLongPress = { toggle(note.id) },
                                    selected = note.id in selectedIds,
                                    density = if (viewMode == ViewMode.LIST) CardDensity.COMPACT else CardDensity.DETAIL
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showColorDialog) {
        ReliefDialog(
            onDismissRequest = { showColorDialog = false },
            title = { Text("Warna") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NoteColors.forEachIndexed { index, option ->
                        Box(
                            Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(noteColorFor(index))
                                .clickable(onClickLabel = option.label) {
                                    showColorDialog = false
                                    updateChosen("Warna diubah") { it.copy(colorIndex = index) }
                                }
                                .semantics { contentDescription = option.label }
                        )
                    }
                }
            },
            confirmButton = { ReliefTextButton(onClick = { showColorDialog = false }) { Text("Batal") } }
        )
    }

    if (showReminder) {
        val single = chosen.singleOrNull()
        ReminderPickerSheet(
            initial = single?.reminderAt,
            initialRepeat = single?.reminderRepeat ?: ReminderRepeat.NONE.code,
            onClear = {
                showReminder = false
                updateChosen("Pengingat dihapus") { it.copy(reminderAt = null, reminderRepeat = ReminderRepeat.NONE.code) }
            },
            onConfirm = { millis, repeat ->
                showReminder = false
                if (repeat == ReminderRepeat.NONE.code && millis <= System.currentTimeMillis()) {
                    notify("Waktu itu sudah lewat — pengingat tidak diubah")
                } else {
                    updateChosen("Pengingat diatur") { it.copy(reminderAt = millis, reminderRepeat = repeat) }
                }
            },
            onDismiss = { showReminder = false }
        )
    }

    restoreSuggestion?.let { info ->
        ReliefDialog(
            onDismissRequest = { restoreSuggestion = null },
            title = { Text("Pulihkan Catatan?") },
            text = {
                val dateStr = java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale.forLanguageTag("id-ID"))
                    .format(java.util.Date(info.dateAddedSeconds * 1000L))
                Text("Jotter tidak menemukan catatan tersimpan di perangkat ini, tapi ada file backup dari $dateStr. Ini bisa terjadi kalau aplikasi baru saja dipasang ulang. Mau pulihkan catatan dari backup itu?")
            },
            confirmButton = {
                ReliefTextButton(onClick = {
                    val uri = info.uri
                    restoreSuggestion = null
                    scope.launch {
                        val result = BackupManager.restore(context, uri)
                        val message = when (result) {
                            is RestoreResult.Success -> {
                                val base = "Berhasil memulihkan ${result.restoredCount} catatan"
                                if (result.lockedPlaceholderCount > 0) {
                                    "$base (${result.lockedPlaceholderCount} di antaranya catatan terkunci — isinya placeholder, bukan konten asli)"
                                } else base
                            }
                            is RestoreResult.Error -> "Pulihkan gagal: ${result.message}"
                        }
                        snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Long)
                    }
                }) { Text("Pulihkan") }
            },
            dismissButton = {
                ReliefTextButton(onClick = { restoreSuggestion = null }) { Text("Nanti") }
            }
        )
    }

    if (showSortSheet) {
        JotterSheet(onDismiss = { showSortSheet = false }) {
            Column(Modifier.padding(16.dp)) {
                Text("Urutkan berdasarkan", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                listOf(
                    "Waktu Diubah" to SortMode.MODIFIED,
                    "Waktu Dibuat" to SortMode.CREATED,
                    "Abjad" to SortMode.ALPHABETICAL,
                    "Warna" to SortMode.COLOR
                ).forEach { (label, mode) ->
                    val isActive = sortMode == mode
                    ReliefListItem(
                        headlineContent = { Text(label) },
                        trailingContent = { if (isActive) Icon(Icons.Default.Check, "Aktif") },
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setSortMode(mode)
                            showSortSheet = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Diurutkan berdasarkan $label", duration = SnackbarDuration.Short)
                            }
                        }
                    )
                }
            }
        }
    }

    // v2_Batch54: sheet pemilih mode tampilan - pola identik showSortSheet di atas (Column+ListItem),
    // 4 opsi sesuai menu "Lihat" di video showcase ColorNote (Daftar/Detail/Petak/Petak Besar).
    if (showViewSheet) {
        JotterSheet(onDismiss = { showViewSheet = false }) {
            Column(Modifier.padding(16.dp)) {
                Text("Tampilan", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                listOf(
                    "Daftar" to ViewMode.LIST,
                    "Detail" to ViewMode.DETAIL,
                    "Petak" to ViewMode.GRID,
                    "Petak Besar" to ViewMode.GRID_LARGE
                ).forEach { (label, mode) ->
                    val isActive = viewMode == mode
                    ReliefListItem(
                        leadingContent = { Icon(viewModeIcon(mode), null) },
                        headlineContent = { Text(label) },
                        trailingContent = { if (isActive) Icon(Icons.Default.Check, "Aktif") },
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setViewMode(mode)
                            showViewSheet = false
                            if (!isActive) announce("Tampilan: $label")
                        }
                    )
                }
                HorizontalDivider()
                ReliefListItem(
                    leadingContent = { Icon(Icons.Default.Info, null) },
                    headlineContent = { Text(if (showSwipeHint) "Sembunyikan tips" else "Tampilkan tips") },
                    onClick = {
                        showViewSheet = false
                        if (showSwipeHint) {
                            dismissHint()
                        } else {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            setHintVisible(true)
                            announce(if (notes.isEmpty()) "Tips tampil setelah ada catatan" else "Tips ditampilkan lagi")
                        }
                    }
                )
            }
        }
    }
}

/** v2_Batch54: icon representatif tiap mode - dipakai baik utk icon tombol app-bar (mode aktif)
 * maupun leading-icon tiap baris di sheet "Tampilan". ViewList/GridView sudah dipakai project ini
 * sebelumnya (toggle 2-mode lama, terverifikasi ada) - ViewHeadline & Apps murni ikon Material
 * standar lama (bukan tebakan versi/rename baru), reuse import wildcard `filled.*` yang sudah ada. */
// v2_Batch61: FIX temuan Batch58 - "Petak" (GRID, 3 kolom kecil) & "Petak Besar" (GRID_LARGE,
// 2 kolom besar) kepasang ikon kebalik (GridView = kesan 2x2 besar, Apps = kesan 3x3 kecil).
// Ditukar biar ikon match jumlah kolom sebenarnya.
private fun viewModeIcon(mode: ViewMode): androidx.compose.ui.graphics.vector.ImageVector = when (mode) {
    ViewMode.LIST -> Icons.Default.ViewHeadline
    ViewMode.DETAIL -> Icons.AutoMirrored.Filled.ViewList
    ViewMode.GRID -> Icons.Default.Apps
    ViewMode.GRID_LARGE -> Icons.Default.GridView
}

/** v2_Batch86: empty state dengan ikon, judul, penjelasan, dan satu aksi jelas (bukan teks abu-abu polos). */
@Composable
private fun HomeEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp).padding(bottom = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(72.dp).clip(CircleShape).background(EmptyIconBackdrop),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = JotterSecondaryLabel, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = JotterSecondaryLabel, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        ReliefTextButton(onClick = onAction) { Text(actionLabel) }
    }
}
