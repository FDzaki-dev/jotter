package com.jotter.notes.ui.screens

import com.jotter.notes.ui.components.ReliefDatePicker
import com.jotter.notes.ui.components.ReliefTimePicker
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import com.jotter.notes.ui.components.FieldShape
import com.jotter.notes.ui.components.reliefFieldColors
import com.jotter.notes.ui.theme.LocalRelief
import com.jotter.notes.ui.theme.zRecessed
import com.jotter.notes.ui.components.FitText
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import com.jotter.notes.ui.components.ReliefSnackbarHost
import com.jotter.notes.ui.components.ReliefChip
import com.jotter.notes.ui.components.ReliefMenuItem
import com.jotter.notes.ui.components.ReliefTextButton
import com.jotter.notes.ui.components.ReliefIconButton
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jotter.notes.auth.AuthManager
import com.jotter.notes.data.ChecklistItem
import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteLabels
import com.jotter.notes.data.NoteType
import com.jotter.notes.data.ReminderRepeat
import com.jotter.notes.notification.PinnedNotificationManager
import com.jotter.notes.ui.components.ChecklistEditList
import com.jotter.notes.ui.components.ChecklistViewList
import com.jotter.notes.ui.components.JotterSheet
import com.jotter.notes.ui.theme.NoteColors
import com.jotter.notes.ui.theme.noteColorFor
import com.jotter.notes.viewmodel.NotesViewModel
import java.util.Calendar
import java.util.TimeZone
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

// Uses BackHandler (native Android predictive-back integration via OnBackPressedDispatcher) -
// this REPLACES Flutter's PopScope+onPopInvoked, which had a confirmed framework bug where the
// callback never fired for gesture-triggered back when canPop=false. BackHandler has no such
// issue: it hooks directly into the system back callback, works identically for gesture AND
// button/system-bar back, since Android itself (not a cross-platform shim) owns the mechanism.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    noteId: String?,
    viewModel: NotesViewModel = viewModel(),
    startAsChecklist: Boolean = false,
    startReminderAt: Long? = null,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var note by remember {
        mutableStateOf(Note(type = if (startAsChecklist) NoteType.CHECKLIST else NoteType.TEXT, reminderAt = startReminderAt))
    }
    var originalNote by remember { mutableStateOf<Note?>(if (noteId == null) note else null) }
    var isNew by remember { mutableStateOf(noteId == null) }
    var loaded by remember { mutableStateOf(noteId == null) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showReminderPicker by remember { mutableStateOf(false) }
    var showLabelSheet by remember { mutableStateOf(false) }
    // Checklist lama dibuka di mode lihat; catatan baru langsung mode sunting.
    var editingList by remember(noteId) { mutableStateOf(noteId == null) }
    val snackbarHostState = remember { SnackbarHostState() }
    // PIN/biometrik ulang WAJIB sebelum konten note terkunci dirender — sebelumnya TIDAK ADA
    // gerbang apapun di sini: isLocked cuma dipakai utk MASKING title/content di list (NoteCard,
    // CalendarScreen), tapi begitu note di-tap, layar ini langsung render isi asli tanpa syarat.
    // `unlocked` di-keyed ke noteId biar reset tiap kali buka note (locked) yang beda.
    var unlocked by remember(noteId) { mutableStateOf(false) }
    // Gerbang ditentukan oleh status kunci SAAT DIBUKA. Mengunci catatan yang sedang disunting tidak boleh
    // langsung memunculkan PIN (dulu: batal di layar PIN = suntingan dan kuncinya hilang).
    var lockedAtOpen by remember(noteId) { mutableStateOf(false) }
    var autoSaved by remember(noteId) { mutableStateOf(false) }
    var exiting by remember(noteId) { mutableStateOf(false) }
    // Keadaan sebelum sesi sunting sekarang, untuk menu "Kembalikan".
    var beforeEdit by remember(noteId) { mutableStateOf<Note?>(if (noteId == null) note else null) }

    LaunchedEffect(noteId) {
        if (noteId != null) {
            val stored = viewModel.getById(noteId)
            if (stored == null) {
                // Catatan sudah tidak ada: editor kosong akan membuang ketikan diam-diam.
                onBack()
            } else {
                note = stored
                isNew = false
                originalNote = stored
                beforeEdit = stored
                lockedAtOpen = stored.isLocked
                editingList = stored.checklistItems.isEmpty()
                loaded = true
            }
        }
    }

    // Dirty-check (audit High #7 / verdict P1.4): hanya panggil saveNote() kalau memang ada
    // perubahan dari state awal. Sebelumnya, buka catatan lama lalu langsung back TANPA
    // edit apapun tetap memicu save -> modifiedAt ke-bump padahal isinya identik.
    fun persist() {
        val isEmptyNew = isNew && !autoSaved &&
            note.title.isBlank() && note.content.isBlank() && note.checklistItems.isEmpty() && note.labels.isEmpty() && note.reminderAt == null
        val hasChanges = originalNote != null && note != originalNote
        if (!isEmptyNew && hasChanges) {
            // Pengingat tanpa teks tetap disimpan, diberi judul bawaan.
            val reminderOnly = note.reminderAt != null && note.title.isBlank() &&
                note.content.isBlank() && note.checklistItems.isEmpty()
            viewModel.saveNote(if (reminderOnly) note.copy(title = "Pengingat") else note.copy(), originalNote)
            originalNote = note
            autoSaved = true
        }
    }

    // Selesai menyunting checklist: simpan, kembali ke mode lihat.
    fun finishEditing() {
        val changed = note != originalNote
        persist()
        beforeEdit = note
        editingList = false
        if (changed) Toast.makeText(context, "Disimpan", Toast.LENGTH_SHORT).show()
    }

    fun saveAndExit() {
        // Ketuk "kembali" dua kali cepat tidak boleh menutup dua layar.
        if (exiting) return
        exiting = true
        persist()
        onBack()
    }

    // Simpan saat app ditinggalkan: tanpa ini ketikan hilang bila sistem mematikan app di latar belakang.
    val currentPersist by rememberUpdatedState({ persist() })
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity) {
        val observer = object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                currentPersist()
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    // Pratinjau Recents disembunyikan HANYA selama catatan terkunci sedang dibuka (Android 13+).
    DisposableEffect(activity, note.isLocked) {
        if (note.isLocked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity?.setRecentsScreenshotEnabled(false)
        }
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) activity?.setRecentsScreenshotEnabled(true)
        }
    }

    // Arsip / buang dari editor: simpan dulu, lalu pindahkan.
    fun closeNote(toTrash: Boolean) {
        if (exiting) return
        exiting = true
        persist()
        viewModel.closeNoteAfterSave(note.id, toTrash)
        Toast.makeText(context, if (toTrash) "Dipindah ke Sampah" else "Diarsipkan", Toast.LENGTH_SHORT).show()
        onBack()
    }

    // Kembalikan isi ke keadaan sebelum disunting; kunci/pin/pengingat tidak ikut diubah.
    fun revert() {
        val base = beforeEdit ?: return
        val current = note
        note = note.copy(
            title = base.title,
            content = base.content,
            type = base.type,
            checklistItems = base.checklistItems,
            colorIndex = base.colorIndex,
            labels = base.labels
        )
        scope.launch {
            val result = snackbarHostState.showSnackbar("Perubahan dikembalikan", actionLabel = "Urungkan")
            if (result == SnackbarResult.ActionPerformed) note = current
        }
    }

    val requiresUnlock = lockedAtOpen
    // Selama gerbang PIN/biometrik belum lolos, konten note tidak pernah dirender -> tidak ada
    // yang perlu di-"save" kalau user batal (BackHandler cukup onBack() polos, bukan saveAndExit()).
    val isChecklist = note.type == NoteType.CHECKLIST
    val viewingList = isChecklist && !editingList
    BackHandler(enabled = true) {
        when {
            requiresUnlock && !unlocked -> onBack()
            isChecklist && editingList && noteId != null && note.checklistItems.isNotEmpty() -> finishEditing()
            else -> saveAndExit()
        }
    }

    if (!loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    if (requiresUnlock && !unlocked) {
        LockScreen(mode = LockMode.VERIFY, onResult = { success -> if (success) unlocked = true else onBack() })
        return
    }

    Scaffold(
        snackbarHost = { ReliefSnackbarHost(snackbarHostState) },
        topBar = {
            // Dua baris tetap: judul di atas, ubin menu di bawah (tidak ada tombol yang jatuh sendirian).
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ReliefIconButton(onClick = { saveAndExit() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
                    FitText(
                        "Catatan",
                        MaterialTheme.typography.titleLarge,
                        Color.White,
                        Modifier.weight(1f).padding(start = 12.dp)
                    )
                }
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    if (isChecklist) {
                        ReliefIconButton(onClick = {
                            if (editingList) {
                                finishEditing()
                            } else {
                                beforeEdit = note
                                editingList = true
                            }
                        }) {
                            Icon(
                                if (editingList) Icons.Default.Check else Icons.Default.Edit,
                                if (editingList) "Selesai menyunting" else "Sunting checklist"
                            )
                        }
                    }
                    ReliefIconButton(onClick = { showColorPicker = true }) {
                        Box(
                            Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(noteColorFor(note.colorIndex))
                                .semantics { contentDescription = "Pilih warna catatan" }
                        )
                    }
                    ReliefIconButton(onClick = { showReminderPicker = true }) {
                        Icon(if (note.reminderAt != null) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone, "Pengingat")
                    }
                    ReliefIconButton(onClick = {
                        // Pin status bar: sama seperti Kunci/Pengingat — berlaku setelah catatan disimpan
                        // (saveNote memposting/membatalkan notifikasi sesuai note.isPinned).
                        val newPinned = !note.isPinned
                        note = note.copy(isPinned = newPinned)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = when {
                                    !newPinned -> "Pin dilepas — berlaku setelah catatan disimpan"
                                    !PinnedNotificationManager.canNotify(context) ->
                                        "Pin diatur, tetapi notifikasi Jotter dimatikan — aktifkan di pengaturan sistem"
                                    else -> "Pin ke status bar diatur — aktif setelah catatan disimpan"
                                },
                                duration = SnackbarDuration.Short
                            )
                        }
                    }) {
                        Icon(
                            if (note.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                            if (note.isPinned) "Lepas pin status bar" else "Sematkan ke status bar"
                        )
                    }
                    ReliefIconButton(onClick = {
                        val newLocked = !note.isLocked
                        // Tanpa PIN, catatan terkunci tidak akan pernah bisa dibuka lagi.
                        val needsPin = newLocked && !AuthManager(context).hasPinSet()
                        if (!needsPin) note = note.copy(isLocked = newLocked)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = when {
                                    needsPin -> "Buat PIN dulu di Pengaturan > Keamanan untuk mengunci catatan"
                                    newLocked -> "Catatan dikunci"
                                    else -> "Catatan tidak lagi dikunci"
                                },
                                duration = SnackbarDuration.Short
                            )
                        }
                    }) {
                        Icon(if (note.isLocked) Icons.Default.Lock else Icons.Default.LockOpen, "Kunci")
                    }
                    EditorOverflow(
                        canRevert = !viewingList && beforeEdit?.let { it != note } == true,
                        isSaved = !isNew,
                        onRevert = { revert() },
                        onSend = { sendNote(context, note) },
                        onArchive = { closeNote(toTrash = false) },
                        onTrash = { closeNote(toTrash = true) }
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp)) {
            if (viewingList) {
                val allDone = note.checklistItems.isNotEmpty() && note.checklistItems.all { it.isChecked }
                Text(
                    note.title,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    textDecoration = if (allDone) TextDecoration.LineThrough else null,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                OutlinedTextField(
                    value = note.title,
                    onValueChange = { note = note.copy(title = it) },
                    placeholder = { Text("Judul") },
                    textStyle = MaterialTheme.typography.headlineLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.fillMaxWidth().zRecessed(LocalRelief.current, FieldShape),
                    shape = FieldShape,
                    colors = reliefFieldColors(),
                    singleLine = true
                )
            }
            Spacer(Modifier.height(8.dp))

            LabelRow(
                labels = NoteLabels.parse(note.labels),
                onRemove = { removed -> note = note.copy(labels = NoteLabels.encode(NoteLabels.parse(note.labels) - removed)) },
                onAdd = { showLabelSheet = true }
            )

            if (isNew) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Teks" to NoteType.TEXT, "Checklist" to NoteType.CHECKLIST).forEach { (label, type) ->
                        ReliefChip(
                            onClick = { note = note.asType(type) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f),
                            selected = note.type == type
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (isChecklist) {
                val onItems = { items: List<ChecklistItem> -> note = note.copy(checklistItems = items) }
                val checklist = remember(note.checklistItems) { note.checklistItems.toImmutableList() }
                if (editingList) {
                    ChecklistEditList(checklist, onItems, Modifier.weight(1f))
                } else {
                    ChecklistViewList(checklist, onItems, Modifier.weight(1f))
                }
            } else {
                OutlinedTextField(
                    value = note.content,
                    onValueChange = { note = note.copy(content = it) },
                    placeholder = { Text("Tulis catatan...") },
                    modifier = Modifier.fillMaxWidth().weight(1f).zRecessed(LocalRelief.current, FieldShape),
                    shape = FieldShape,
                    colors = reliefFieldColors()
                )
            }
        }
    }

    if (showColorPicker) {
        JotterSheet(onDismiss = { showColorPicker = false }) {
            FlowRowColors(selectedIndex = note.colorIndex) { index ->
                note = note.copy(colorIndex = index)
                showColorPicker = false
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showLabelSheet) {
        LabelSheet(
            labels = NoteLabels.parse(note.labels),
            onChange = { note = note.copy(labels = NoteLabels.encode(it)) },
            onDismiss = { showLabelSheet = false }
        )
    }

    if (showReminderPicker) {
        ReminderPickerSheet(
            initial = note.reminderAt,
            initialRepeat = note.reminderRepeat,
            onClear = {
                val hadReminder = note.reminderAt != null
                note = note.copy(reminderAt = null, reminderRepeat = ReminderRepeat.NONE.code)
                showReminderPicker = false
                if (hadReminder) {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            message = "Pengingat dihapus dari catatan ini",
                            duration = SnackbarDuration.Short
                        )
                    }
                }
            },
            onConfirm = { millis, repeat ->
                // Pengingat sekali jalan di waktu lampau tidak akan pernah berbunyi.
                val expired = repeat == ReminderRepeat.NONE.code && millis <= System.currentTimeMillis()
                // Selesai tanpa mengubah apa pun: pertahankan jangkar tanggal Bulanan.
                val unchanged = millis == note.reminderAt &&
                    ReminderRepeat.fromCode(repeat) == ReminderRepeat.fromCode(note.reminderRepeat)
                if (!expired && !unchanged) note = note.copy(reminderAt = millis, reminderRepeat = repeat)
                showReminderPicker = false
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = if (expired) {
                            "Waktu itu sudah lewat — pengingat tidak diubah"
                        } else {
                            "Pengingat diatur — aktif setelah catatan disimpan"
                        },
                        duration = SnackbarDuration.Short
                    )
                }
            },
            onDismiss = { showReminderPicker = false }
        )
    }
}

@Composable
private fun EditorOverflow(
    canRevert: Boolean,
    isSaved: Boolean,
    onRevert: () -> Unit,
    onSend: () -> Unit,
    onArchive: () -> Unit,
    onTrash: () -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        ReliefIconButton(onClick = { open = true }) { Icon(Icons.Default.MoreVert, "Menu catatan") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = LocalRelief.current.raised) {
            val pick: (() -> Unit) -> Unit = { action -> open = false; action() }
            if (canRevert) ReliefMenuItem("Kembalikan") { pick(onRevert) }
            ReliefMenuItem("Kirim") { pick(onSend) }
            if (isSaved) {
                ReliefMenuItem("Arsip") { pick(onArchive) }
                ReliefMenuItem("Hapus") { pick(onTrash) }
            }
        }
    }
}

private fun sendNote(context: Context, note: Note) = sendNotes(context, listOf(note))

/** Gabungkan satu atau beberapa catatan menjadi teks untuk dibagikan. */
internal fun sendNotes(context: Context, notes: List<Note>) {
    val text = notes.map { shareText(it) }.filter { it.isNotEmpty() }.joinToString("\n\n———\n\n")
    if (text.isEmpty()) {
        Toast.makeText(context, "Catatan masih kosong", Toast.LENGTH_SHORT).show()
        return
    }
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Kirim catatan"))
}

private fun shareText(note: Note): String {
    val body = if (note.type == NoteType.CHECKLIST) {
        note.checklistItems.joinToString("\n") { (if (it.isChecked) "[x] " else "[ ] ") + it.text }
    } else {
        note.content
    }
    return listOf(note.title, body).filter { it.isNotBlank() }.joinToString("\n\n")
}

/** Ganti jenis tanpa menyembunyikan isi: baris teks menjadi item checklist, dan sebaliknya. */
private fun Note.asType(target: NoteType): Note = when {
    type == target -> this
    target == NoteType.CHECKLIST -> copy(
        type = target,
        content = "",
        checklistItems = checklistItems + content.lines().filter { it.isNotBlank() }.map { ChecklistItem(text = it.trim()) }
    )
    else -> copy(
        type = target,
        content = (listOf(content) + checklistItems.map { it.text }).filter { it.isNotBlank() }.joinToString("\n"),
        checklistItems = emptyList()
    )
}

/** DatePicker Material3 bekerja dalam UTC: kirim tengah malam UTC dari tanggal LOKAL pengingat. */
internal fun pickerDateMillis(localMillis: Long, zone: TimeZone = TimeZone.getDefault()): Long {
    val local = Calendar.getInstance(zone).apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

/** Gabungkan tanggal pilihan DatePicker (UTC) dengan jam/menit lokal, tepat di detik nol. */
internal fun reminderFromPicker(dateUtcMillis: Long, hour: Int, minute: Int, zone: TimeZone = TimeZone.getDefault()): Long {
    val date = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = dateUtcMillis }
    return Calendar.getInstance(zone).apply {
        clear()
        set(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH), hour, minute)
    }.timeInMillis
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LabelRow(labels: List<String>, onRemove: (String) -> Unit, onAdd: (() -> Unit)?) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        labels.forEach { label ->
            ReliefChip(
                selected = false,
                onClick = { onRemove(label) },
                label = { Text(label) },
                trailingIcon = {
                    Icon(Icons.Default.Close, contentDescription = "Hapus label $label", modifier = Modifier.size(InputChipDefaults.IconSize))
                }
            )
        }
        if (onAdd != null) {
            ReliefChip(
                onClick = onAdd,
                label = { Text("Label") },
                leadingIcon = { Icon(Icons.Default.Add, contentDescription = "Tambah label", modifier = Modifier.size(AssistChipDefaults.IconSize)) }
            )
        }
    }
}

/** Teks yang masih di kolom input ikut ditambahkan saat sheet ditutup, supaya tidak hilang diam-diam. */
@Composable
private fun LabelSheet(labels: List<String>, onChange: (List<String>) -> Unit, onDismiss: () -> Unit) {
    var input by remember { mutableStateOf("") }

    fun commit() {
        if (input.isNotBlank()) onChange(labels + input)
        input = ""
    }

    JotterSheet(onDismiss = { commit(); onDismiss() }) {
        Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Nama label") },
                trailingIcon = {
                    ReliefIconButton(onClick = { commit() }) { Icon(Icons.Default.AddCircle, "Tambah label") }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commit() }),
                modifier = Modifier.fillMaxWidth().zRecessed(LocalRelief.current, FieldShape),
                shape = FieldShape,
                colors = reliefFieldColors(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            Text("Maksimal 10 label, 30 karakter per label", style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(8.dp))
            LabelRow(labels = labels, onRemove = { onChange(labels - it) }, onAdd = null)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowColors(selectedIndex: Int, onPick: (Int) -> Unit) {
    val haptic = LocalHapticFeedback.current
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth().padding(20.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NoteColors.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(option.color)
                    .then(
                        if (selected) Modifier.border(2.dp, Color.White, CircleShape) else Modifier
                    )
                    .selectable(
                        selected = selected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPick(index)
                        },
                        role = Role.RadioButton
                    )
                    .semantics { contentDescription = "Warna ${option.label}" },
                contentAlignment = Alignment.Center
            ) {
                // Pilihan aktif tidak hanya dibedakan oleh garis tepi: ada centang yang kontras dengan warnanya.
                if (selected) {
                    Icon(Icons.Default.Done, contentDescription = null, tint = if (option.color.luminance() > 0.5f) Color.Black else Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ReminderPickerSheet(
    initial: Long?,
    initialRepeat: Int,
    onClear: () -> Unit,
    onConfirm: (Long, Int) -> Unit,
    onDismiss: () -> Unit,
    titleField: (@Composable () -> Unit)? = null
) {
    var repeat by remember { mutableStateOf(ReminderRepeat.fromCode(initialRepeat)) }
    val cal = Calendar.getInstance()
    initial?.let { cal.timeInMillis = it }
    var dateMillis by remember { mutableLongStateOf(pickerDateMillis(cal.timeInMillis)) }
    var hour by remember { mutableIntStateOf(cal.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(cal.get(Calendar.MINUTE)) }

    JotterSheet(onDismiss = onDismiss) {
        Column(
            Modifier
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ReliefTextButton(onClick = onClear) { Text("Hapus Pengingat") }
                ReliefTextButton(onClick = { onConfirm(reminderFromPicker(dateMillis, hour, minute), repeat.code) }) {
                    Text("Selesai")
                }
            }
            titleField?.invoke()
            ReliefDatePicker(dateMillis) { dateMillis = it }
            Spacer(Modifier.height(16.dp))
            ReliefTimePicker(hour, minute) { newHour, newMinute ->
                hour = newHour
                minute = newMinute
            }
            Spacer(Modifier.height(16.dp))
            Text("Ulangi", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp))
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ReminderRepeat.entries.forEach { option ->
                    val selected = option == repeat
                    ReliefChip(
                        selected = selected,
                        onClick = { repeat = option },
                        label = { Text(option.label) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Filled.Done, contentDescription = "Dipilih", modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                        } else {
                            null
                        }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
