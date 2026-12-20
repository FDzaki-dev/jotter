package com.jotter.notes.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.jotter.notes.auth.AuthManager
import com.jotter.notes.ui.screens.*
import kotlinx.coroutines.launch
import kotlin.math.abs

private object Routes {
    const val EDITOR = "editor/{noteId}"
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

// v2_Batch87: tab utama = HorizontalPager (geser kiri/kanan di isi tab ATAU ketuk navbar).
// Menggantikan NavHost tab. Tiap halaman bersebelahan (bukan bertumpuk), jadi invarian ghosting
// (NavHost root tetap transisi None/None) tidak terlibat. Semua halaman dipertahankan di komposisi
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
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedPage == index,
                        onClick = {
                            scope.launch {
                                // Loncat langsung bila lebih dari 1 halaman (hindari menyapu halaman tengah).
                                if (abs(index - pagerState.currentPage) > 1) pagerState.scrollToPage(index)
                                else pagerState.animateScrollToPage(index)
                            }
                        },
                        icon = { Icon(tab.icon, tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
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
                PAGE_CALENDAR -> CalendarScreen(onOpenNote = { id -> rootNavController.navigate("editor/$id") })
                else -> SettingsScreen(
                    onOpenLockSetup = { rootNavController.navigate(Routes.LOCK_SETUP) },
                    onOpenArchive = { rootNavController.navigate(Routes.ARCHIVE) },
                    onOpenTrash = { rootNavController.navigate(Routes.TRASH) }
                )
            }
        }
    }
}

@Composable
fun JotterNavGraph() {
    val context = LocalContext.current
    val auth = remember { AuthManager(context) }
    val rootNavController = rememberNavController()
    val startDestination = if (auth.hasPinSet()) Routes.LOCK_VERIFY else Routes.UNLOCKED_ROOT

    // v2_Batch60: revert sama persis dgn NavHost tab di atas - lihat komentar di sana.
    NavHost(
        navController = rootNavController,
        startDestination = startDestination,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        composable(Routes.UNLOCKED_ROOT) { MainTabScaffold(rootNavController) }

        composable(Routes.LOCK_VERIFY) {
            LockScreen(mode = LockMode.VERIFY, onResult = { success ->
                if (success) {
                    rootNavController.navigate(Routes.UNLOCKED_ROOT) {
                        popUpTo(Routes.LOCK_VERIFY) { inclusive = true }
                    }
                }
            })
        }

        composable(Routes.LOCK_SETUP) {
            LockScreen(mode = LockMode.SETUP, onResult = { success -> rootNavController.popBackStack() })
        }

        composable(Routes.EDITOR) { backStackEntry ->
            val noteIdArg = backStackEntry.arguments?.getString("noteId")
            NoteEditorScreen(
                noteId = if (noteIdArg == "new") null else noteIdArg,
                onBack = { rootNavController.popBackStack() }
            )
        }

        composable(Routes.ARCHIVE) {
            FilteredNotesScreen(
                mode = FilteredMode.ARCHIVE,
                onOpenNote = { id -> rootNavController.navigate("editor/$id") },
                onBack = { rootNavController.popBackStack() }
            )
        }

        composable(Routes.TRASH) {
            FilteredNotesScreen(
                mode = FilteredMode.TRASH,
                onOpenNote = { id -> rootNavController.navigate("editor/$id") },
                onBack = { rootNavController.popBackStack() }
            )
        }
    }
}
