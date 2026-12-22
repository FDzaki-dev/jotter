package com.jotter.notes.ui.screens

import androidx.compose.material.icons.automirrored.filled.HelpOutline
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jotter.notes.auth.AuthManager
import com.jotter.notes.backup.AutoBackupScheduler
import com.jotter.notes.backup.BackupFileInfo
import com.jotter.notes.backup.BackupManager
import com.jotter.notes.backup.BackupResult
import com.jotter.notes.backup.ExportFormat
import com.jotter.notes.backup.ExportResult
import com.jotter.notes.backup.ImportSource
import com.jotter.notes.backup.NoteExporter
import com.jotter.notes.backup.NoteImporter
import com.jotter.notes.backup.RestoreResult
import com.jotter.notes.data.AppDatabase
import com.jotter.notes.ui.theme.JotterSecondaryLabel
import com.jotter.notes.ui.components.JotterHeader
import com.jotter.notes.ui.components.JotterSheet
import com.jotter.notes.ui.components.NoWindowInsets
import com.jotter.notes.ui.components.UpdateDialog
import com.jotter.notes.ui.theme.AppTheme
import com.jotter.notes.ui.theme.OpaqueSurfaceContainer
import com.jotter.notes.ui.theme.ThemeManager
import com.jotter.notes.updater.UpdateChecker
import com.jotter.notes.viewmodel.SettingsViewModel
import com.jotter.notes.viewmodel.UpdaterUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// v2_Batch58: sama akar bug dgn OpaqueDialogContainer (UpdateDialog.kt) & OpaqueSheetContainer
// (HomeScreen.kt) - AlertDialog konfirmasi/backup di layar ini butuh containerColor eksplisit
// (default token M3 transparan di tema gradasi). v2_Batch61: dikonsolidasi ke
// `OpaqueSurfaceContainer` di Color.kt.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    onOpenLockSetup: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val context = LocalContext.current
    val auth = remember { AuthManager(context) }
    val isLockEnabled by viewModel.isLockEnabled.collectAsState()
    val isBiometricEnabled by viewModel.isBiometricEnabled.collectAsState()
    val updaterState by viewModel.updaterState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val currentVersionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "—"
    }
    // Backup/restore (Batch40 — wiring UI dari logic Batch38/39). BackupManager itu `object`
    // stateless, dipanggil langsung dari sini (bukan lewat SettingsViewModel) — pola sama dgn
    // toggle PIN/Biometrik di file ini yang juga manggil AuthManager langsung, TANPA nambah
    // state machine StateFlow spt updater (yg genuinely butuh multi-step: check→download→install).
    var isBackingUp by remember { mutableStateOf(false) }
    var isRestoring by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    // v2_Batch102 (B2): status backup otomatis = ada tidaknya pekerjaan unik WorkManager (tanpa pref sendiri).
    val autoBackupEnabled by remember(context) { AutoBackupScheduler.isEnabledFlow(context) }.collectAsState(initial = false)
    var pendingRestore by remember { mutableStateOf<BackupFileInfo?>(null) }
    // [Batch46] Guard aksi konsekuensial dari touch gak sengaja (senggol dikit → langsung jalan,
    // 0 konfirmasi). 3 titik ini SEBELUMNYA eksekusi langsung di dalam clickable/onCheckedChange:
    // matikan PIN (destroy kredensial), Backup Data (I/O + overwrite file lama), restore manual
    // SAF (bisa nimpa catatan ID sama — sama beratnya dgn restore auto-detect yg SUDAH pakai
    // pendingRestore di bawah). Pola: clickable/toggle cuma SET state ini, eksekusi asli pindah
    // ke confirmButton AlertDialog terpisah di bawah root Column.
    var pendingDisablePin by remember { mutableStateOf(false) }
    var showBackupConfirm by remember { mutableStateOf(false) }
    var pendingManualRestoreUri by remember { mutableStateOf<Uri?>(null) }
    // v2_Batch87: hub Pengaturan = tab TANPA scroll vertikal. Kontrol cepat (Keamanan, Cadangan)
    // dibuka lewat ModalBottomSheet; Arsip/Sampah = layar penuh; Pembaruan = kartu aksi langsung.
    var activeSheet by remember { mutableStateOf<HubSheet?>(null) }
    val currentTheme by ThemeManager.flow(context).collectAsState()
    // Jumlah Arsip/Sampah dibaca langsung dari DAO (pola sama BootReceiver/PinnedNotificationManager),
    // BUKAN dari NotesViewModel: aliran VM ikut terfilter query pencarian Home.
    val dao = remember { AppDatabase.getInstance(context).noteDao() }
    val archivedCount by remember(dao) { dao.observe(archived = true, deleted = false).map { it.size } }
        .collectAsState(initial = 0)
    val trashedCount by remember(dao) { dao.observe(archived = false, deleted = true).map { it.size } }
        .collectAsState(initial = 0)
    val sheetItemColors = ListItemDefaults.colors(containerColor = Color.Transparent)
    val summary = remember(currentTheme, isLockEnabled) {
        "Tema ${currentTheme.label} · ${if (isLockEnabled) "PIN aktif" else "Tanpa PIN"}"
    }

    // Sama persis BackupManager.restore() yang dipakai dialog konfirmasi di bawah — diekstrak
    // jadi 1 fungsi krn sekarang ada 2 entry point (auto-detect findLatestBackup() DAN SAF picker
    // manual di bawah), biar pesan Snackbar hasil restore konsisten & gak diketik 2x.
    suspend fun performRestore(uri: Uri): String {
        val result = BackupManager.restore(context, uri)
        return when (result) {
            is RestoreResult.Success -> {
                val base = "Berhasil memulihkan ${result.restoredCount} catatan"
                if (result.lockedPlaceholderCount > 0) {
                    "$base (${result.lockedPlaceholderCount} di antaranya catatan terkunci — isinya placeholder, bukan konten asli, sesuai desain keamanan backup)"
                } else base
            }
            is RestoreResult.Error -> "Pulihkan gagal: ${result.message}"
        }
    }

    // Fallback SAF (Storage Access Framework) — risiko dicatat eksplisit sejak Batch39: query
    // MediaStore (findLatestBackup) ada di area abu2 scoped storage API 29+ pasca app
    // uninstall+instal-ulang, TIDAK 100% pasti selalu bisa nemu balik file yang app sendiri buat
    // di sesi SEBELUMNYA di semua versi Android/OEM. ACTION_OPEN_DOCUMENT SELALU jalan tanpa
    // permission tambahan apapun (user pilih file lewat picker bawaan OS, dapat izin baca
    // sementara ke URI itu otomatis) — 1 tap ekstra dari user, tapi 0 ketergantungan ke
    // kemungkinan query MediaStore gagal. TIDAK butuh takePersistableUriPermission krn file
    // langsung dibaca sekali saat itu juga (bukan disimpan buat dipakai lagi nanti).
    val restoreFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingManualRestoreUri = uri
        }
    }

    // v2_Batch101 (B1): ekspor Markdown/Teks. File tujuan dipilih user lewat SAF (CreateDocument = user sendiri yang
    // menentukan lokasi/nama, jadi tidak perlu dialog konfirmasi tambahan). Catatan terkunci dilewati (lihat NoteExporter).
    fun startExport(uri: Uri?, format: ExportFormat) {
        if (uri == null) return
        isExporting = true
        scope.launch {
            val message = when (val result = NoteExporter.export(context, uri, format)) {
                is ExportResult.Success -> {
                    val base = "Ekspor berhasil — ${result.noteCount} catatan"
                    if (result.skippedLockedCount > 0) "$base (${result.skippedLockedCount} catatan terkunci dilewati)" else base
                }
                is ExportResult.Error -> "Ekspor gagal: ${result.message}"
            }
            isExporting = false
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Long)
        }
    }
    // v2_Batch103 (B3): impor Keep (ZIP Takeout / .json) dan file teks/Markdown (ColorNote dll). Aditif & idempoten
    // (catatan yang sudah ada dilewati), jadi tanpa dialog konfirmasi.
    fun startImport(uris: List<Uri>, source: ImportSource) {
        if (uris.isEmpty()) return
        isImporting = true
        scope.launch {
            val message = NoteImporter.describe(NoteImporter.importFiles(context, uris, source))
            isImporting = false
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Long)
        }
    }
    val importKeepPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        startImport(uris, ImportSource.KEEP)
    }
    val importTextPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        startImport(uris, ImportSource.TEXT)
    }
    val importColorNotePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        startImport(uris, ImportSource.COLORNOTE)
    }
    val exportMarkdownPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFormat.MARKDOWN.mimeType)
    ) { uri -> startExport(uri, ExportFormat.MARKDOWN) }
    val exportTextPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ExportFormat.TEXT.mimeType)
    ) { uri -> startExport(uri, ExportFormat.TEXT) }

    LaunchedEffect(Unit) { viewModel.refresh() }

    fun openReleasePage() {
        val url = "https://github.com/${UpdateChecker.REPO}/releases/latest"
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    }

    Scaffold(
        contentWindowInsets = NoWindowInsets,
        topBar = {
            JotterHeader(title = "Pengaturan", subtitle = summary) {
                TextButton(onClick = onOpenGuide) {
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Panduan")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            // Layar pendek / font besar: sembunyikan teks status sekunder alih-alih membuat tab bisa di-scroll.
            val compact = maxHeight < CompactHeight
            Column(
                Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ThemeCard(current = currentTheme, onSelect = { ThemeManager.setTheme(context, it) })

                // Tinggi ubin mengikuti isi (IntrinsicSize.Min menyamakan tinggi 2 ubin sebaris), BUKAN
                // dipaksa weight: teks status tidak pernah terpotong.
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HubTile(
                        accent = AccentSecurity,
                        icon = Icons.Default.Lock,
                        title = "Keamanan",
                        status = when {
                            !isLockEnabled -> "Belum dikunci"
                            isBiometricEnabled -> "PIN + biometrik aktif"
                            else -> "PIN aktif"
                        },
                        compact = compact,
                        onClick = { activeSheet = HubSheet.SECURITY },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    HubTile(
                        accent = AccentBackup,
                        icon = Icons.Default.Backup,
                        title = "Cadangan",
                        status = when {
                            isBackingUp -> "Mencadangkan…"
                            isRestoring -> "Memulihkan…"
                            else -> "Backup dan pulihkan"
                        },
                        compact = compact,
                        onClick = { activeSheet = HubSheet.BACKUP },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HubTile(
                        accent = AccentArchive,
                        icon = Icons.Default.Archive,
                        title = "Arsip",
                        status = "$archivedCount catatan",
                        compact = compact,
                        onClick = onOpenArchive,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    HubTile(
                        accent = AccentTrash,
                        icon = Icons.Default.Delete,
                        title = "Sampah",
                        status = "$trashedCount catatan",
                        compact = compact,
                        onClick = onOpenTrash,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }

                UpdateCard(
                    versionName = currentVersionName,
                    isChecking = updaterState is UpdaterUiState.Checking,
                    onCheck = viewModel::checkForUpdate,
                    onOpenReleases = { openReleasePage() }
                )

                // v2_Batch89: footer menempati sisa tinggi (weight) dan HANYA digambar bila muat penuh.
                // Sebelumnya Spacer weight + Text non-weight: bila isi sudah memenuhi layar, footer
                // terdorong ke bawah dan terpotong bar tab.
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Text(
                        "Jotter · 100% offline, semua catatan tersimpan di perangkat ini",
                        modifier = Modifier.fillMaxWidth().showOnlyIfFits(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = JotterSecondaryLabel
                    )
                }
            }
        }
    }

    if (activeSheet == HubSheet.SECURITY) {
        JotterSheet(onDismiss = { activeSheet = null }) {
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp).verticalScroll(rememberScrollState())
            ) {
                Text("Keamanan", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                ListItem(
                    colors = sheetItemColors,
                    headlineContent = { Text("Kunci Aplikasi (PIN)") },
                    supportingContent = { Text("Minta PIN setiap aplikasi dibuka") },
                    leadingContent = { Icon(Icons.Default.Lock, null) },
                    trailingContent = {
                        Switch(checked = isLockEnabled, onCheckedChange = { v ->
                            activeSheet = null
                            if (v) {
                                onOpenLockSetup()
                            } else {
                                pendingDisablePin = true
                            }
                        })
                    }
                )
                if (isLockEnabled) {
                    ListItem(
                        colors = sheetItemColors,
                        headlineContent = { Text("Gunakan Biometrik") },
                        supportingContent = { Text("Buka kunci dengan sidik jari atau wajah") },
                        leadingContent = { Icon(Icons.Default.Fingerprint, null) },
                        trailingContent = {
                            Switch(checked = isBiometricEnabled, onCheckedChange = { v ->
                                if (v) {
                                    val unavailableReason = auth.biometricUnavailableReason()
                                    if (unavailableReason == null) {
                                        viewModel.setBiometricEnabled(true)
                                    } else {
                                        // Snackbar berada di bawah sheet: tutup sheet dulu agar pesan terlihat.
                                        activeSheet = null
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                message = unavailableReason,
                                                duration = SnackbarDuration.Long
                                            )
                                        }
                                    }
                                } else {
                                    viewModel.setBiometricEnabled(false)
                                }
                            })
                        }
                    )
                }
            }
        }
    }

    if (activeSheet == HubSheet.BACKUP) {
        JotterSheet(onDismiss = { activeSheet = null }) {
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp).verticalScroll(rememberScrollState())
            ) {
                Text("Cadangan Data", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                ListItem(
                    colors = sheetItemColors,
                    headlineContent = { Text("Backup Data") },
                    supportingContent = { Text("Simpan salinan semua catatan ke Documents/Jotter/backup (catatan terkunci disimpan tanpa isi asli, demi keamanan)") },
                    leadingContent = { Icon(Icons.Default.Backup, null) },
                    modifier = Modifier.clickable(enabled = !isBackingUp) {
                        activeSheet = null
                        showBackupConfirm = true
                    }
                )
                ListItem(
                    colors = sheetItemColors,
                    headlineContent = { Text("Pulihkan dari Backup") },
                    supportingContent = { Text("Ambil catatan dari file backup paling baru di Documents/Jotter/backup") },
                    leadingContent = { Icon(Icons.Default.Restore, null) },
                    modifier = Modifier.clickable(enabled = !isRestoring) {
                        activeSheet = null
                        scope.launch {
                            val info = withContext(Dispatchers.IO) { BackupManager.findLatestBackup(context, "Jotter") }
                            if (info == null) {
                                snackbarHostState.showSnackbar(
                                    message = "Tidak ketemu otomatis di Documents/Jotter/backup. Kalau kamu yakin sudah pernah backup, coba \"Pilih File Backup Manual\" di menu Cadangan.",
                                    duration = SnackbarDuration.Long
                                )
                            } else {
                                pendingRestore = info
                            }
                        }
                    }
                )
                ListItem(
                    colors = sheetItemColors,
                    headlineContent = { Text("Pilih File Backup Manual") },
                    supportingContent = { Text("Kalau deteksi otomatis tidak menemukan file, pilih manual lewat file picker") },
                    leadingContent = { Icon(Icons.Default.FolderOpen, null) },
                    modifier = Modifier.clickable(enabled = !isRestoring) {
                        activeSheet = null
                        restoreFilePicker.launch(arrayOf("application/json"))
                    }
                )
                ListItem(
                    colors = sheetItemColors,
                    headlineContent = { Text("Backup otomatis mingguan") },
                    supportingContent = { Text("Salinan ke Documents/Jotter/backup tiap 7 hari, 4 terakhir disimpan (terkunci tanpa isi asli)") },
                    leadingContent = { Icon(Icons.Default.Schedule, null) },
                    trailingContent = { Switch(checked = autoBackupEnabled, onCheckedChange = null) },
                    modifier = Modifier.clickable(role = Role.Switch) {
                        val enable = !autoBackupEnabled
                        if (enable) AutoBackupScheduler.enable(context) else AutoBackupScheduler.disable(context)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (enable) "Backup otomatis aktif — dijalankan segera, lalu tiap 7 hari" else "Backup otomatis dimatikan"
                            )
                        }
                    }
                )
                ListItem(
                    colors = sheetItemColors,
                    headlineContent = { Text("Impor dari Google Keep") },
                    supportingContent = { Text("Pilih ZIP Google Takeout (atau file .json Keep). Label jadi #tag, lampiran tidak ikut") },
                    leadingContent = { Icon(Icons.Default.FolderOpen, null) },
                    modifier = Modifier.clickable(enabled = !isImporting) {
                        activeSheet = null
                        importKeepPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/json", "application/octet-stream"))
                    }
                )
                ListItem(
                    colors = sheetItemColors,
                    headlineContent = { Text("Impor dari ColorNote") },
                    supportingContent = { Text("Pilih file .backup ColorNote (atau ZIP-nya). Catatan sampah masuk ke Sampah Jotter; pengingat tidak ikut") },
                    leadingContent = { Icon(Icons.Default.FolderOpen, null) },
                    modifier = Modifier.clickable(enabled = !isImporting) {
                        activeSheet = null
                        importColorNotePicker.launch(arrayOf("*/*"))
                    }
                )
                ListItem(
                    colors = sheetItemColors,
                    headlineContent = { Text("Impor file teks / Markdown") },
                    supportingContent = { Text("Satu file .txt/.md = satu catatan; baris [ ] / [V] jadi checklist") },
                    leadingContent = { Icon(Icons.Default.Description, null) },
                    modifier = Modifier.clickable(enabled = !isImporting) {
                        activeSheet = null
                        importTextPicker.launch(arrayOf("text/*", "application/zip", "application/x-zip-compressed", "application/octet-stream"))
                    }
                )
                ListItem(
                    colors = sheetItemColors,
                    headlineContent = { Text("Ekspor ke Markdown (.md)") },
                    supportingContent = { Text("Simpan catatan aktif dan arsip jadi satu file .md untuk aplikasi lain (catatan terkunci dilewati)") },
                    leadingContent = { Icon(Icons.Default.Description, null) },
                    modifier = Modifier.clickable(enabled = !isExporting) {
                        activeSheet = null
                        exportMarkdownPicker.launch(NoteExporter.suggestedFileName(ExportFormat.MARKDOWN))
                    }
                )
                ListItem(
                    colors = sheetItemColors,
                    headlineContent = { Text("Ekspor ke Teks (.txt)") },
                    supportingContent = { Text("Sama seperti di atas, dalam teks biasa tanpa format Markdown") },
                    leadingContent = { Icon(Icons.Default.Description, null) },
                    modifier = Modifier.clickable(enabled = !isExporting) {
                        activeSheet = null
                        exportTextPicker.launch(NoteExporter.suggestedFileName(ExportFormat.TEXT))
                    }
                )
            }
        }
    }

    pendingRestore?.let { info ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            containerColor = OpaqueSurfaceContainer,
            title = { Text("Pulihkan dari Backup?") },
            text = {
                val dateStr = java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale.forLanguageTag("id-ID"))
                    .format(java.util.Date(info.dateAddedSeconds * 1000L))
                Text("File backup ditemukan dari $dateStr. Catatan dari file ini akan ditambahkan ke catatan yang ada sekarang (catatan dengan ID sama akan ditimpa versi backup). Lanjutkan?")
            },
            confirmButton = {
                TextButton(onClick = {
                    val uri = info.uri
                    pendingRestore = null
                    isRestoring = true
                    scope.launch {
                        val message = performRestore(uri)
                        isRestoring = false
                        snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Long)
                    }
                }) { Text("Pulihkan") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("Batal") }
            }
        )
    }

    if (pendingDisablePin) {
        AlertDialog(
            onDismissRequest = { pendingDisablePin = false },
            containerColor = OpaqueSurfaceContainer,
            title = { Text("Matikan Kunci PIN?") },
            text = { Text("Aplikasi tidak lagi meminta PIN/biometrik saat dibuka. Catatan yang masih terkunci butuh PIN baru lagi nanti untuk dibuka. Lanjutkan?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDisablePin = false
                    auth.clearPin()
                    viewModel.refresh()
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            message = "Kunci PIN dinonaktifkan. Kalau ada catatan yang masih terkunci, atur PIN baru lagi untuk membukanya.",
                            duration = SnackbarDuration.Long
                        )
                    }
                }) { Text("Matikan", color = Color(0xFFFF3B30)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDisablePin = false }) { Text("Batal") }
            }
        )
    }

    if (showBackupConfirm) {
        AlertDialog(
            onDismissRequest = { showBackupConfirm = false },
            containerColor = OpaqueSurfaceContainer,
            title = { Text("Backup Sekarang?") },
            text = { Text("Simpan salinan semua catatan ke Documents/Jotter/backup. Catatan terkunci disimpan tanpa isi asli, demi keamanan. Lanjutkan?") },
            confirmButton = {
                TextButton(onClick = {
                    showBackupConfirm = false
                    isBackingUp = true
                    scope.launch {
                        val result = BackupManager.backup(context, "Jotter")
                        isBackingUp = false
                        val message = when (result) {
                            is BackupResult.Success -> "Backup berhasil — ${result.noteCount} catatan disimpan (${result.fileName})"
                            is BackupResult.Error -> "Backup gagal: ${result.message}"
                        }
                        snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Long)
                    }
                }) { Text("Backup") }
            },
            dismissButton = {
                TextButton(onClick = { showBackupConfirm = false }) { Text("Batal") }
            }
        )
    }

    pendingManualRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingManualRestoreUri = null },
            containerColor = OpaqueSurfaceContainer,
            title = { Text("Pulihkan dari File Ini?") },
            text = { Text("Catatan dari file yang dipilih akan ditambahkan ke catatan yang ada sekarang (catatan dengan ID sama akan ditimpa versi backup). Lanjutkan?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingManualRestoreUri = null
                    isRestoring = true
                    scope.launch {
                        val message = performRestore(uri)
                        isRestoring = false
                        snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Long)
                    }
                }) { Text("Pulihkan") }
            },
            dismissButton = {
                TextButton(onClick = { pendingManualRestoreUri = null }) { Text("Batal") }
            }
        )
    }

    UpdateDialog(
        state = updaterState,
        installedVersionName = currentVersionName,
        onDismiss = viewModel::dismissUpdaterDialog,
        onStartDownload = { asset, tagName -> viewModel.startDownload(asset, tagName) },
        onInstall = { file, _ ->
            val apkUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            viewModel.dismissUpdaterDialog()
        }
    )
}

// ---- v2_Batch87: komponen hub Pengaturan. Semua konstanta visual dihitung SEKALI di top-level. ----

private enum class HubSheet { SECURITY, BACKUP }

private val TileShape = RoundedCornerShape(20.dp)
private val SwatchShape = RoundedCornerShape(16.dp)
private val CompactHeight = 520.dp
private val TileBrush = Brush.linearGradient(
    listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.05f))
)
private val TileBorderBrush = Brush.linearGradient(
    listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f))
)
private val SwatchBrushes = AppTheme.entries.associateWith { Brush.verticalGradient(it.previewSwatch) }

private class HubAccent(val solid: Color) {
    val tint: Color = solid.copy(alpha = 0.18f)
}

private val AccentSecurity = HubAccent(Color(0xFF34C759))
private val AccentBackup = HubAccent(Color(0xFF0A84FF))
private val AccentArchive = HubAccent(Color(0xFFFF9500))
private val AccentTrash = HubAccent(Color(0xFFFF3B30))
private val AccentUpdate = HubAccent(Color(0xFFAF52DE))

/** Tidak menggambar apa pun (ukuran 0) bila tinggi isi melebihi ruang yang tersedia — mencegah teks terpotong. */
private fun Modifier.showOnlyIfFits(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
    if (placeable.height > constraints.maxHeight) layout(0, 0) {} else layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

@Composable
private fun HubTile(
    accent: HubAccent,
    icon: ImageVector,
    title: String,
    status: String,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier
            .graphicsLayer {
                val scale = if (pressed) 0.97f else 1f
                scaleX = scale
                scaleY = scale
            }
            .clip(TileShape)
            .background(TileBrush)
            .border(1.dp, TileBorderBrush, TileShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(accent.tint), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = accent.solid)
            }
            Icon(Icons.Default.ChevronRight, null, tint = JotterSecondaryLabel)
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
        if (!compact) {
            Text(status, style = MaterialTheme.typography.labelSmall, color = JotterSecondaryLabel)
        }
    }
}

@Composable
private fun ThemeCard(current: AppTheme, onSelect: (AppTheme) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(TileShape)
            .background(TileBrush)
            .border(1.dp, TileBorderBrush, TileShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("TAMPILAN", style = MaterialTheme.typography.labelSmall, color = JotterSecondaryLabel)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            AppTheme.entries.forEach { theme ->
                val isSelected = theme == current
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { onSelect(theme) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.8f)
                            .aspectRatio(1f)
                            .clip(SwatchShape)
                            .background(SwatchBrushes.getValue(theme))
                            .then(
                                if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, SwatchShape)
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) Icon(Icons.Default.Check, "Aktif", tint = Color.White)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        theme.label,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        color = if (isSelected) Color.White else JotterSecondaryLabel
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateCard(
    versionName: String,
    isChecking: Boolean,
    onCheck: () -> Unit,
    onOpenReleases: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(TileShape)
            .background(TileBrush)
            .border(1.dp, TileBorderBrush, TileShape)
            .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(AccentUpdate.tint), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.SystemUpdate, null, tint = AccentUpdate.solid)
            }
            Column(Modifier.weight(1f)) {
                Text("Pembaruan", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("Terpasang: $versionName", style = MaterialTheme.typography.labelSmall, color = JotterSecondaryLabel)
            }
            IconButton(onClick = onOpenReleases) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, "Buka halaman rilis di GitHub")
            }
        }
        FilledTonalButton(
            onClick = onCheck,
            enabled = !isChecking,
            modifier = Modifier.fillMaxWidth().padding(end = 8.dp)
        ) {
            if (isChecking) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Memeriksa…")
            } else {
                Text("Cek Pembaruan")
            }
        }
    }
}
