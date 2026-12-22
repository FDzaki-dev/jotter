package com.jotter.notes.viewmodel

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jotter.notes.data.AppDatabase
import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteRepository
import com.jotter.notes.data.SortMode
import com.jotter.notes.notification.PinnedNotificationManager
import com.jotter.notes.notification.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// v2_Batch54: 2 -> 4 mode (parity dgn menu "Lihat" ColorNote dari video showcase user: Daftar/
// Detail/Petak/Petak Besar). Nama LIST/GRID sengaja TIDAK diubah (cuma nambah DETAIL & GRID_LARGE)
// - preferensi lama tersimpan sbg string "LIST"/"GRID" tetap valid lewat valueOf(), 0 migrasi data.
enum class ViewMode { LIST, DETAIL, GRID, GRID_LARGE }

class NotesViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = NoteRepository(AppDatabase.getInstance(application).noteDao())
    // Reuse "ui_prefs" - file preferensi yang sama dipakai HomeScreen.kt utk swipe_hint_dismissed.
    private val uiPrefs = application.getSharedPreferences("ui_prefs", Context.MODE_PRIVATE)

    val sortMode = MutableStateFlow(SortMode.MODIFIED)
    // Sebelumnya viewMode SELALU reset ke GRID tiap app process baru (in-memory doang, 0 persist) -
    // user pilih List, tapi begitu app di-kill/dibuka ulang balik ke Grid diam2 tanpa pemberitahuan
    // apapun ("selalu fallback ke persegi tanpa konfirmasi", laporan user). Sekarang dibaca dari
    // SharedPreferences saat ViewModel dibuat, ditulis balik tiap kali diubah lewat setViewMode().
    // valueOf() + try-catch (bukan cuma == "LIST" check spt sebelumnya) - aman kalau value tersimpan
    // gak dikenal (mis. dari versi app lebih baru yang di-downgrade), fallback diam2 ke GRID.
    val viewMode = MutableStateFlow(
        try {
            ViewMode.valueOf(uiPrefs.getString("view_mode", ViewMode.GRID.name) ?: ViewMode.GRID.name)
        } catch (e: IllegalArgumentException) {
            ViewMode.GRID
        }
    )
    val searchQuery = MutableStateFlow("")

    val activeNotes: StateFlow<List<Note>> = combine(
        repo.observeActive(), searchQuery, sortMode
    ) { notes, query, sort -> repo.sortAndFilter(notes, query, sort) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedNotes: StateFlow<List<Note>> = combine(
        repo.observeArchived(), searchQuery, sortMode
    ) { notes, query, sort -> repo.sortAndFilter(notes, query, sort) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedNotes: StateFlow<List<Note>> = combine(
        repo.observeTrashed(), searchQuery, sortMode
    ) { notes, query, sort -> repo.sortAndFilter(notes, query, sort) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminderNotes: StateFlow<List<Note>> = repo.observeWithReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Pin status bar: posting ulang notifikasi pin yang hilang (digeser user / belum ada setelah
        // boot). Idempoten — hanya yang belum tampil; gagal apapun tidak boleh mengganggu app.
        viewModelScope.launch {
            runCatching { PinnedNotificationManager.restoreMissing(application) }
        }
    }

    fun setSortMode(mode: SortMode) { sortMode.value = mode }
    fun setViewMode(mode: ViewMode) {
        viewMode.value = mode
        uiPrefs.edit { putString("view_mode", mode.name) }
    }
    fun setSearchQuery(q: String) { searchQuery.value = q }

    /**
     * Simpan hasil editor. [base] = isi catatan saat dibuka / terakhir disimpan editor; dipakai agar
     * perubahan dari luar (notifikasi) tidak tertimpa. Berjalan di [saveScope], bukan `viewModelScope`,
     * karena layar editor langsung ditutup setelah memanggil ini.
     */
    fun saveNote(note: Note, base: Note?) {
        val ctx = getApplication<Application>()
        saveScope.launch {
            saveMutex.withLock {
                val merged = mergeWithStored(note, base, repo.getById(note.id))
                repo.save(merged)
                if (merged.reminderAt != null) ReminderScheduler.schedule(ctx, merged)
                else ReminderScheduler.cancel(ctx, merged.id)
                // Sinkronkan notifikasi pin dengan state note yang baru disimpan (judul/isi/kunci/pin).
                if (merged.isPinned) PinnedNotificationManager.post(ctx, merged)
                else PinnedNotificationManager.cancel(ctx, merged.id)
            }
        }
    }

    /** Sematkan/lepas note ke status bar: update flag DB + notifikasi. Return false = notifikasi tidak bisa tampil. */
    suspend fun setPinned(id: String, value: Boolean): Boolean =
        PinnedNotificationManager.setPinned(getApplication(), id, value)

    // Arsip/sampah/hapus permanen = melepas pin (flag + notifikasi); Urungkan TIDAK menyematkan ulang.
    fun archiveNote(id: String) = viewModelScope.launch {
        repo.archive(id)
        PinnedNotificationManager.setPinned(getApplication(), id, false)
    }
    /** Arsip/buang dari editor: antre SETELAH simpan (mutex sama) dan tidak ikut batal saat editor ditutup. */
    fun closeNoteAfterSave(id: String, toTrash: Boolean) {
        val ctx = getApplication<Application>()
        saveScope.launch {
            saveMutex.withLock {
                if (toTrash) {
                    repo.trash(id)
                    ReminderScheduler.cancel(ctx, id)
                } else {
                    repo.archive(id)
                }
                PinnedNotificationManager.setPinned(ctx, id, false)
            }
        }
    }

    fun unarchiveNote(id: String) = viewModelScope.launch { repo.unarchive(id) }
    fun trashNote(id: String) = viewModelScope.launch {
        repo.trash(id)
        ReminderScheduler.cancel(getApplication(), id)
        PinnedNotificationManager.setPinned(getApplication(), id, false)
    }
    fun restoreNote(id: String) = viewModelScope.launch { repo.restore(id) }
    fun permanentDelete(id: String) = viewModelScope.launch {
        repo.permanentDelete(id)
        ReminderScheduler.cancel(getApplication(), id)
        PinnedNotificationManager.cancel(getApplication(), id)
    }
    fun setLocked(id: String, value: Boolean) = viewModelScope.launch { repo.setLocked(id, value) }
    suspend fun getById(id: String): Note? = repo.getById(id)
    /** Dipakai HomeScreen sekali per app-open utk deteksi kandidat "app baru di-uninstall+instal
     * ulang / DB corrupt" (lihat backup/BackupManager.kt) — 0 filter, beda dari activeNotes. */
    suspend fun isEmpty(): Boolean = repo.count() == 0

    private companion object {
        // Seumur proses: penyimpanan tidak boleh ikut batal saat layar (dan ViewModel-nya) ditutup.
        val saveScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val saveMutex = Mutex()
    }
}

/**
 * Gabung tiga arah untuk field yang bisa berubah di luar editor: bila editor tidak mengubahnya sejak
 * [base], nilai [stored] (database) yang menang. Waktu dan pengulangan pengingat diperlakukan satu paket.
 */
internal fun mergeWithStored(edited: Note, base: Note?, stored: Note?): Note {
    if (base == null || stored == null) return edited
    val keepReminder = edited.reminderAt == base.reminderAt && edited.reminderRepeat == base.reminderRepeat
    return edited.copy(
        isPinned = if (edited.isPinned == base.isPinned) stored.isPinned else edited.isPinned,
        reminderAt = if (keepReminder) stored.reminderAt else edited.reminderAt,
        reminderRepeat = if (keepReminder) stored.reminderRepeat else edited.reminderRepeat,
        isArchived = if (edited.isArchived == base.isArchived) stored.isArchived else edited.isArchived,
        isDeleted = if (edited.isDeleted == base.isDeleted) stored.isDeleted else edited.isDeleted,
    )
}
