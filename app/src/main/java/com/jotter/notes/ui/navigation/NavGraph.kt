package com.jotter.notes.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jotter.notes.LaunchAction
import com.jotter.notes.LaunchActions
import com.jotter.notes.auth.AuthManager
import com.jotter.notes.data.AppDatabase
import com.jotter.notes.data.Note
import com.jotter.notes.ui.components.JotterScreenBackground
import com.jotter.notes.ui.components.NoWindowInsets
import com.jotter.notes.ui.theme.JotterSecondaryLabel
import com.jotter.notes.ui.screens.*
import kotlinx.coroutines.launch
import kotlin.math.abs

private object Routes {
    const val EDITOR = "editor/{noteId}"
    const val EDITOR_CHECKLIST = "editor_new_checklist"
    const val EDITOR_REMINDER = "editor_new_reminder/{reminderAt}"
    const val ARCHIVE = "archive"
    const val TRASH = "trash"
    const val LOCK_SETUP = "lock_setup"
    const val LOCK_VERIFY = "lock_verify"
    const val UNLOCKED_ROOT = "unlocked_root"
}

private class TabItem(val label: String, val icon: ImageVector)

private const val PAGE_HOME = 0
private const val PAGE_CALENDAR = 1

private val tabs = listOf(
    TabItem("Catatan", Icons.Default.Description),
    TabItem("Kalender", Icons.Default.CalendarMonth),
    TabItem("Pengaturan", Icons.Default.Settings),
)

private val TabBarDivider = Color.White.copy(alpha = 0.08f)
private val TabIndicatorShape = RoundedCornerShape(14.dp)

// v2_Batch87: bar tab kompak. NavigationBar M3 memaksa tinggi minimum 80dp + label besar; di sini
// tinggi mengikuti isi (ikon + 1 baris label) dan inset navigation bar ditambahkan SEKALI.
@Composable
private fun CompactTabBar(selectedPage: Int, onSelect: (Int) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val currentOnSelect by rememberUpdatedState(onSelect)
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(TabBarDivider))
        Row(
            Modifier
                .fillMaxWidth()
                // v2_Batch89: drag horizontal di navbar = "scrub" antar tab (jari bergeser ke zona tab
                // lain -> pindah). Ketuk tetap lewat selectable di bawah. Gestur ini hanya hidup di
                // navbar sehingga tidak pernah bentrok dengan geser aksi kartu catatan.
                .pointerInput(Unit) {
                    var last = -1
                    fun zone(x: Float): Int = (x / size.width * tabs.size).toInt().coerceIn(0, tabs.size - 1)
                    detectHorizontalDragGestures(
                        onDragStart = { start -> last = zone(start.x) },
                        onDragEnd = { last = -1 },
                        onDragCancel = { last = -1 },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val z = zone(change.position.x)
                            if (z != last) {
                                last = z
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnSelect(z)
                            }
                        }
                    )
                }
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = selectedPage == index
                Column(
                    Modifier
                        .weight(1f)
                        .selectable(
                            selected = selected,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(index) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .clip(TabIndicatorShape)
                            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent)
                            .padding(horizontal = 18.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = if (selected) Color.White else JotterSecondaryLabel
                        )
                    }
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Color.White else JotterSecondaryLabel
                    )
                }
            }
        }
    }
}

// v2_Batch87: tab utama = HorizontalPager (geser kiri/kanan di isi tab ATAU ketuk navbar).
// Menggantikan NavHost tab. Tiap halaman bersebelahan (bukan bertumpuk), jadi invarian ghosting
// (NavHost root memakai slide + latar opak) tidak terlibat. Semua halaman dipertahankan di komposisi
// (beyondViewportPageCount) agar state Kalender/pencarian tidak hilang saat berpindah tab.
@Composable
fun MainTabScaffold(rootNavController: androidx.navigation.NavHostController) {
    val pagerState = rememberPagerState(initialPage = PAGE_HOME, pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val selectedPage by remember { derivedStateOf { pagerState.currentPage } }

    // Perilaku back sama seperti sebelumnya: dari tab lain kembali ke Catatan dulu, baru keluar.
    BackHandler(enabled = selectedPage != PAGE_HOME) {
        scope.launch { pagerState.animateScrollToPage(PAGE_HOME) }
    }

    Scaffold(
        // Inset bawah ditangani CompactTabBar; inset atas oleh JotterHeader tiap tab (tanpa inset ganda).
        contentWindowInsets = NoWindowInsets,
        bottomBar = {
            CompactTabBar(
                selectedPage = selectedPage,
                onSelect = { index ->
                    scope.launch {
                        // Loncat langsung bila lebih dari 1 halaman (hindari menyapu halaman tengah).
                        if (abs(index - pagerState.currentPage) > 1) pagerState.scrollToPage(index)
                        else pagerState.animateScrollToPage(index)
                    }
                }
            )
        }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            beyondViewportPageCount = tabs.size - 1,
            key = { it }
        ) { page ->
            when (page) {
                PAGE_HOME -> HomeScreen(onOpenNote = { id -> rootNavController.navigate("editor/${id ?: "new"}") })
                PAGE_CALENDAR -> CalendarScreen(
                    onOpenNote = { id -> rootNavController.navigate("editor/$id") },
                    onNewReminder = { at -> rootNavController.navigate("editor_new_reminder/$at") }
                )
                else -> SettingsScreen(
                    onOpenLockSetup = { rootNavController.navigate(Routes.LOCK_SETUP) },
                    onOpenArchive = { rootNavController.navigate(Routes.ARCHIVE) },
                    onOpenTrash = { rootNavController.navigate(Routes.TRASH) }
                )
            }
        }
    }
}

private const val NAV_DURATION_MS = 300
private val NavSpec = tween<IntOffset>(NAV_DURATION_MS, easing = FastOutSlowInEasing)

// v2_Batch87: SEMUA destinasi root wajib lewat screen() = latar gradient OPAK per layar. Dengan latar
// opak, slide posisi tidak menampakkan layar di bawahnya (akar ghosting Batch58-60 adalah surface
// transparan + animasi alpha). Dilarang: animasi alpha (fade/crossfade) pada NavHost.
private fun NavGraphBuilder.screen(route: String, content: @Composable (NavBackStackEntry) -> Unit) {
    composable(route) { entry -> JotterScreenBackground { content(entry) } }
}

@Composable
fun JotterNavGraph() {
    val context = LocalContext.current
    val auth = remember { AuthManager(context) }
    val rootNavController = rememberNavController()
    val startDestination = if (auth.hasPinSet()) Routes.LOCK_VERIFY else Routes.UNLOCKED_ROOT

    // v2_Batch91: aksi dari share sheet / shortcut ikon app. Ditahan selama layar kunci (PIN) aktif;
    // dikonsumsi sekali begitu rute berpindah ke layar yang sudah terbuka. Share disimpan LANGSUNG ke DB
    // (suspend, selesai sebelum editor dibuka) supaya teks yang dibagikan tidak hilang walau editor ditutup.
    val pendingAction by LaunchActions.pending.collectAsState()
    val currentRoute = rootNavController.currentBackStackEntryAsState().value?.destination?.route
    LaunchedEffect(pendingAction, currentRoute) {
        val action = pendingAction ?: return@LaunchedEffect
        if (currentRoute == null || currentRoute == Routes.LOCK_VERIFY || currentRoute == Routes.LOCK_SETUP) return@LaunchedEffect
        LaunchActions.pending.value = null
        when (action) {
            is LaunchAction.NewNote ->
                rootNavController.navigate(if (action.checklist) Routes.EDITOR_CHECKLIST else "editor/new")
            is LaunchAction.Share -> {
                val note = Note(title = action.title, content = action.text)
                AppDatabase.getInstance(context).noteDao().upsert(note)
                rootNavController.navigate("editor/${note.id}")
            }
            // Hanya buka bila catatan masih ada (bisa sudah dihapus permanen sejak widget/notifikasi dibuat).
            is LaunchAction.OpenNote -> {
                val exists = AppDatabase.getInstance(context).noteDao().getById(action.noteId) != null
                if (exists) rootNavController.navigate("editor/${action.noteId}")
            }
        }
    }

    // Push: layar baru masuk dari kanan, layar lama bergeser pelan ke kiri (parallax 1/4).
    // Pop: kebalikannya. Gerakan sama dipakai untuk gestur back prediktif.
    NavHost(
        navController = rootNavController,
        startDestination = startDestination,
        enterTransition = { slideInHorizontally(NavSpec) { it } },
        exitTransition = { slideOutHorizontally(NavSpec) { -it / 4 } },
        popEnterTransition = { slideInHorizontally(NavSpec) { -it / 4 } },
        popExitTransition = { slideOutHorizontally(NavSpec) { it } }
    ) {
        screen(Routes.UNLOCKED_ROOT) { MainTabScaffold(rootNavController) }

        screen(Routes.LOCK_VERIFY) {
            LockScreen(mode = LockMode.VERIFY, onResult = { success ->
                if (success) {
                    rootNavController.navigate(Routes.UNLOCKED_ROOT) {
                        popUpTo(Routes.LOCK_VERIFY) { inclusive = true }
                    }
                }
            })
        }

        screen(Routes.LOCK_SETUP) {
            LockScreen(mode = LockMode.SETUP, onResult = { success -> rootNavController.popBackStack() })
        }

        screen(Routes.EDITOR) { backStackEntry ->
            val noteIdArg = backStackEntry.arguments?.getString("noteId")
            NoteEditorScreen(
                noteId = if (noteIdArg == "new") null else noteIdArg,
                onBack = { rootNavController.popBackStack() }
            )
        }

        screen(Routes.EDITOR_REMINDER) { backStackEntry ->
            NoteEditorScreen(
                noteId = null,
                startReminderAt = backStackEntry.arguments?.getString("reminderAt")?.toLongOrNull(),
                onBack = { rootNavController.popBackStack() }
            )
        }

        screen(Routes.EDITOR_CHECKLIST) {
            NoteEditorScreen(
                noteId = null,
                startAsChecklist = true,
                onBack = { rootNavController.popBackStack() }
            )
        }

        screen(Routes.ARCHIVE) {
            FilteredNotesScreen(
                mode = FilteredMode.ARCHIVE,
                onOpenNote = { id -> rootNavController.navigate("editor/$id") },
                onBack = { rootNavController.popBackStack() }
            )
        }

        screen(Routes.TRASH) {
            FilteredNotesScreen(
                mode = FilteredMode.TRASH,
                onOpenNote = { id -> rootNavController.navigate("editor/$id") },
                onBack = { rootNavController.popBackStack() }
            )
        }
    }
}
