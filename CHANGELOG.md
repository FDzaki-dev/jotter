# CHANGELOG

## [v2_Batch133] - 2026-12-22
### Added
- Panduan penggunaan: tombol "Panduan" di Pengaturan membuka hub berisi 8 topik

## [v2_Batch132] - 2026-12-22
### Fixed
- Tips di tab Catatan tidak lagi hilang permanen: bisa diurungkan dan dipanggil lagi dari sheet Tampilan
### Changed
- Umpan balik kecil: animasi saat tips ditutup, haptic pada pilihan urutan/tampilan, pemberitahuan saat ganti tampilan
### Verified
- Run 64 (Batch131): semua LULUS (tes 60, SpotBugs 0)

## [v2_Batch131] - 2026-12-22
### Fixed
- Pratinjau Recents tidak lagi disembunyikan di seluruh app; hanya saat catatan terkunci sedang dibuka
- SpotBugs: 2 temuan dari kode inline LazyColumn difilter
### Added
- Menu item checklist: Sunting, Hapus, Sisipkan item di bawah, Pencarian Web, Salin; tahan item di mode sunting: Sisipkan di bawah, Salin
- Menu catatan di editor: Kembalikan, Kirim, Arsip, Hapus
### Verified
- Run 63 (Batch130): semua LULUS kecuali SpotBugs 2

## [v2_Batch130] - 2026-12-22
### Changed
- Checklist punya mode lihat dan mode sunting: Tambah Barang, seret untuk mengurutkan, hapus, urung/ulang
### Verified
- Run 62 (Batch129): semua LULUS (tes 60)

## [v2_Batch129] - 2026-12-22
### Changed
- Pengingat berbunyi tepat waktu di Android 14+ tanpa perlu memberi izin manual
- Pratinjau Recents disembunyikan saat PIN aktif (Android 13+); screenshot tetap bisa
### Verified
- Run 61 (Batch128): semua LULUS (tes 60)

## [v2_Batch128] - 2026-12-22
### Fixed (debugging cacat bawaan: privasi dan pin)
- Catatan terkunci tidak lagi muncul di hasil pencarian
- Pin dari backup atau impor langsung tampil di status bar
### Verified
- Run 60 (Batch127): semua LULUS (tes 59)

## [v2_Batch127] - 2026-12-22
### Fixed (debugging cacat bawaan, Fase 4: pengingat bulanan)
- Pengingat bulanan tanggal 29–31 kembali ke tanggal asli setelah melewati bulan pendek
### Verified
- Run 59 (Batch126): semua LULUS (tes 58)

## [v2_Batch126] - 2026-12-22
### Fixed (debugging cacat bawaan, Fase 4: updater)
- Membatalkan pemasangan tidak lagi membuat pembaruan dianggap sudah terpasang
### Verified
- Run 58 (Batch125): semua LULUS (tes 55)

## [v2_Batch125] - 2026-12-22
### Fixed (debugging cacat bawaan, Fase 4 bagian 2)
- Garis warna di sisi kartu catatan kini tampil
- Membuka aplikasi dari Recents tidak lagi mengimpor ulang teks yang pernah dibagikan
### Verified
- Run 57 (Batch124): semua LULUS (tes 55)

## [v2_Batch124] - 2026-12-22
### Fixed (debugging cacat bawaan, Fase 4 bagian 1)
- Menyimpan dari editor tidak lagi menimpa pin atau pengingat yang berubah dari notifikasi
- Penyimpanan tidak lagi terpotong saat layar editor ditutup
### Verified
- Run 56 (Batch123): semua LULUS (tes 52)

## [v2_Batch123] - 2026-12-22
### Fixed (debugging cacat bawaan, Fase 3/4: kunci dan privasi)
- PIN diminta lagi setelah aplikasi ditinggalkan lebih dari 30 detik (juga setelah proses dipulihkan sistem)
- Membuat PIN tidak lagi membangun ulang tumpukan layar
- Ketuk kembali dua kali cepat tidak menutup dua layar
- Tombol hapus bekerja saat konfirmasi PIN
- Lima PIN salah = jeda 30 detik
### Verified
- Run 55 (Batch122): semua LULUS (tes 52, SpotBugs 0)

## [v2_Batch122] - 2026-12-22
### Fixed (debugging cacat bawaan, Fase 2/4: notifikasi dan pengingat)
- Izin notifikasi kini diminta saat aplikasi dibuka
- Pengingat aktif kembali setelah catatan dipulihkan dari Sampah atau backup
- Menyunting catatan di Sampah tidak lagi memasang alarm
- Isi pengingat dibatasi 500 karakter
- CI: filter false-positive SpotBugs mengikuti nama fungsi backup yang baru
### Verified
- Run 54 (Batch121): build, tes 52, lint 0/0, detekt 0 baru, guard 8/8 LULUS; SpotBugs 1 false-positive (diperbaiki di batch ini)

## [v2_Batch121] - 2026-12-22
### Fixed (debugging cacat bawaan, Fase 1/4: kehilangan data)
- Pulihkan backup tidak lagi menimpa catatan terkunci dengan placeholder kosong
- Catatan disimpan otomatis saat aplikasi ditinggalkan
- Teks item checklist yang belum ditambahkan ikut tersimpan
- Mengunci catatan tanpa PIN ditolak; mengunci tidak lagi langsung memunculkan layar PIN
- Pengingat jam 00:00–07:59 tidak lagi mundur satu hari; pengingat waktu lampau ditolak
- Ganti Teks/Checklist tidak menyembunyikan isi
- Backup/pulihkan berjalan di luar thread utama; file backup gagal tidak ditinggalkan

## [v2_Batch120] - 2026-12-22
### Fixed
- Kedip/tembus saat ganti filter di layar utama
- Ganti filter kini selalu menampilkan daftar dari atas
### Verified
- Run 52 (Batch119): semua LULUS (tes 52). Batch120 NOT_VERIFIED sampai run CI

## [v2_Batch119] - 2026-12-22
### Changed
- Daftar catatan bergeser halus saat isi/urutan berubah; item checklist beranimasi saat tambah/hapus
- Chip filter aktif bertanda centang; getar halus pada chip dan pemilih warna
- Pemilih warna lebih besar (48dp) dengan centang pada warna aktif

## [v2_Batch118] - 2026-12-22
### Changed
- Kartu catatan: efek tekan halus, getar dan label aksi saat geseran cukup jauh, judul panjang tidak lagi dipotong
- Checklist di editor: ketuk seluruh baris, item selesai dicoret, Enter menambah item
### Verified
- Run 50 (Batch117): semua LULUS (tes 52). Batch118 NOT_VERIFIED sampai run CI

## [v2_Batch117] - 2026-12-22
### Changed
- Impor Google Keep: label masuk ke label Jotter, tidak lagi ditulis sebagai `#label` di isi catatan
### Verified
- Run 49 (Batch116): semua LULUS (tes 52). Batch117 NOT_VERIFIED sampai run CI

## [v2_Batch116] - 2026-12-22
### Added
- Filter catatan menurut label di layar utama
- Ekspor Markdown/Teks menyertakan label
### Verified
- Run 48 (Batch115): semua LULUS (tes 49). Batch116 NOT_VERIFIED sampai run CI

## [v2_Batch115] - 2026-12-22
### Added
- Label catatan, tahap 2: tambah/hapus label di editor, label tampil di kartu catatan
### Verified
- Run 47 (Batch114): semua LULUS (tes 49). Batch115 NOT_VERIFIED sampai run CI

## [v2_Batch114] - 2026-12-22
### Added
- Label catatan, tahap 1 backend: kolom `labels` + migrasi DB 3→4, ikut backup/restore dan pencarian. UI menyusul
### Verified
- Run 46 (Batch113): semua LULUS (tes 46). Batch114 NOT_VERIFIED sampai run CI

## [v2_Batch113] - 2026-12-22
### Fixed
- Kalender: tanggal tidak lagi bergeser satu kolom terhadap nama hari
### Added
- Kalender: pengingat berulang tampil di tanggal-tanggal berikutnya (titik penanda + daftar dengan label Harian/Mingguan/Bulanan, urut jam)
### Verified
- Run 45 (Batch112): semua LULUS (SpotBugs 0, detekt 0 baru, lint 0/0, tes 43, guard 8/8). Batch113 NOT_VERIFIED sampai run CI

## [v2_Batch112] - 2026-12-21
### Added
- Kalender: tombol "Tambah pengingat di tanggal ini" (membuka editor dengan pengingat 09:00 pada tanggal terpilih; tidak muncul untuk tanggal lampau)
### Fixed
- Kalender: tombol "Hari Ini" kini juga muncul saat tanggal terpilih bukan hari ini di bulan yang sedang tampil
### Verified
- Run 44 (Batch111): semua LULUS (SpotBugs 0, detekt 0 baru, lint 0/0, tes 39, guard 8/8); UI pengulangan pengingat lolos build. Batch112 NOT_VERIFIED sampai run CI

## [v2_Batch111] - 2026-12-21
### Added
- Pengingat berulang, tahap 2 (UI): pilihan Sekali/Harian/Mingguan/Bulanan di pemilih pengingat editor; badge kartu mode Daftar menyebut pengulangan (mis. "14:30 · Harian")
### Verified
- Run 43 (Batch110): semua LULUS (SpotBugs 0, detekt 0 baru, lint 0/0, tes 39, guard 8/8); kolom baru + migrasi DB 2→3 lolos build. Batch111 NOT_VERIFIED sampai run CI

## [v2_Batch110] - 2026-12-21
### Added
- Pengingat berulang (harian/mingguan/bulanan), tahap 1 backend: kolom `reminderRepeat` + migrasi DB 2→3, penggeseran otomatis ke kemunculan berikutnya setelah berbunyi, pengguliran bila terlewat, ikut backup/restore. UI pemilih menyusul di batch berikutnya
### Verified
- Run 42 (Batch109): semua LULUS (SpotBugs 0, detekt 0 baru, lint 0/0, tes 34, guard 8/8); aksi Tunda lolos build. Batch110 NOT_VERIFIED sampai run CI

## [v2_Batch109] - 2026-12-21
### Added
- Notifikasi pengingat: tombol "Tunda 10 mnt" dan "Tunda 1 jam" (alarm baru, catatan terkunci tetap tampil generik)
### Verified
- Run 41 (Batch108): semua LULUS (SpotBugs 0, detekt 0 baru, lint 0/0, tes 34, guard 8/8); impor sampah ColorNote lolos build. Batch109 NOT_VERIFIED sampai run CI

## [v2_Batch108] - 2026-12-21
### Added
- Impor ColorNote: catatan di sampah ColorNote kini ikut diimpor ke Sampah Jotter (bisa dipulihkan); sampah terenkripsi tetap dilewati
- Pesan hasil impor menyebut "N di antaranya masuk ke Sampah"
### Verified
- Run 40 (Batch107): semua LULUS (SpotBugs 0, detekt 0 baru, lint 0/0, tes 32, guard 8/8); baca `.backup` + ZIP lolos build. Batch108 NOT_VERIFIED sampai run CI

## [v2_Batch107] - 2026-12-21
### Fixed
- Impor ColorNote: file `.backup` yang dibungkus ZIP (mis. `colornote-YYYYMMDD.zip`) kini terbaca langsung; sebelumnya ditolak "bukan cadangan ColorNote"
- Pesan gagal "bukan cadangan ColorNote" menyertakan ukuran dan awal byte file untuk diagnosis
### Verified
- Run 39 (Batch106): semua LULUS (SpotBugs 0, detekt 0 baru, lint 0/0, tes 30, guard 8/8). Batch107 NOT_VERIFIED sampai run CI

## [v2_Batch106] - 2026-12-21
### Fixed
- Impor ColorNote: pesan hasil kini menyebut `Penyebab:` bila file gagal (bukan cadangan ColorNote, sandi bukan bawaan, isi tak dikenali, atau nama error)
- Impor ColorNote: header cadangan dibaca fleksibel (offset sejajar blok AES, dipilih yang rekamannya terbanyak)
- Impor: satu catatan yang gagal disimpan tidak lagi menggagalkan seluruh file (dilaporkan sebagai "gagal disimpan")
### Verified
- Run 38 (Batch105): semua LULUS (SpotBugs 0, detekt 0 baru, lint 0/0, tes 26, guard 8/8); impor `.backup` lolos build. Batch106 NOT_VERIFIED sampai run CI

## [v2_Batch105] - 2026-12-21
### Added
- Impor dari ColorNote (Pengaturan > Cadangan): file `.backup` berkata sandi bawaan; checklist, warna, arsip, waktu; sampah dan catatan terkunci dilewati; pengingat tidak diimpor
### Fixed
- detekt TooManyFunctions pada `NoteImporter`; filter false-positive SpotBugs `boxInt`
### Verified
- Run 37 (Batch104): build lulus, tes 24; Batch105 NOT_VERIFIED sampai run CI

## [v2_Batch104] - 2026-12-21
### Fixed
- Build Batch103 gagal (run 36): KDoc `NoteImporter` berisi `/*` yang membuka komentar bersarang tak tertutup → "Unclosed comment" + referensi `NoteImporter` tak ditemukan. Kalimat ditulis ulang; seluruh `*.kt` dipindai tanpa komentar tak tertutup lain
### Verified
- Batch103 GAGAL build (run 36); Batch104 NOT_VERIFIED sampai run CI

## [v2_Batch103] - 2026-12-21
### Added
- Impor dari Google Keep (Pengaturan > Cadangan): ZIP Google Takeout atau file .json; teks, daftar centang, warna, pin, arsip, waktu; label jadi `#tag`; sampah Keep dilewati; lampiran tidak diimpor
- Impor file teks / Markdown (ColorNote dll): satu file = satu catatan; baris `[ ]`/`[V]`/`[x]` jadi checklist. Cadangan biner `.backup` ColorNote belum didukung (terenkripsi, butuh contoh file)
- Impor idempoten: impor ulang melewati catatan yang sudah ada; `NoteImporterTest` 7 tes
### Verified
- Run 35 (Batch102): semua LULUS (SpotBugs 0, detekt 0 baru, lint 0/0, tes 17, guard 8/8); backup otomatis lolos build. Batch103 NOT_VERIFIED sampai run CI

## [v2_Batch102] - 2026-12-21
### Added
- Backup otomatis mingguan (Pengaturan > Cadangan > switch): WorkManager, tanpa jaringan, hanya simpan 4 file otomatis terakhir (`jotter_autobackup_*.json`); backup manual tidak pernah dihapus otomatis; DB kosong dilewati
### Changed
- `BackupManager.backup` menerima `filePrefix` (default lama tak berubah); `BackupManager.pruneBackups` baru
### Verified
- Run 34 (Batch101): semua LULUS (SpotBugs 0, detekt 0 baru, lint 0/0, tes 17, guard 8/8); ekspor Markdown/Teks lolos build. Batch102 NOT_VERIFIED sampai run CI

## [v2_Batch101] - 2026-12-21
### Added
- Ekspor catatan ke satu file Markdown (.md) atau Teks (.txt) dari Pengaturan > Cadangan (lokasi dipilih lewat file picker); isi = catatan aktif + arsip; catatan terkunci dilewati dan jumlahnya dilaporkan
- `NoteExporterTest`: 5 tes kontrak format ekspor
### Verified
- Run 33 (Batch100): semua LULUS (SpotBugs 0, detekt 0 baru, lint 0/0, tes 12, guard 8/8); widget + buka catatan + fontScale lolos build. Batch101 NOT_VERIFIED sampai run CI

## [v2_Batch100] - 2026-12-21
### Fixed
- Widget: jumlah baris kini memperhitungkan ukuran font sistem (`fontScale`) sehingga baris terbawah tidak terpotong; header tidak lagi tinggi tetap
- Widget dihitung ulang saat ukuran font / ukuran tampilan / orientasi berubah (`MainApplication.onConfigurationChanged`)
### Verified
- Batch99 NOT_VERIFIED; Batch100 NOT_VERIFIED sampai run CI

## [v2_Batch99] - 2026-12-21
### Added
- Widget layar utama (retensi A2): daftar 1–5 catatan terbaru (mengikuti tinggi widget) + tombol "+ Catatan" dan "Checklist"; catatan terkunci tampil generik; menyegar otomatis saat catatan berubah
- Ketuk notifikasi pin / reminder / baris widget kini membuka catatan terkait (sebelumnya extra `openNoteId` dikirim tetapi tidak pernah dibaca, hanya membuka app)
### Changed
- `AndroidManifest.xml` (receiver widget), `MainActivity.kt` (`LaunchAction.OpenNote`), `MainApplication.kt` (pengamat refresh widget), `NavGraph.kt` (cabang OpenNote); `FILE_MANIFEST.txt` diregenerasi
- Tanpa dependensi baru (RemoteViews/AppWidgetProvider); DB/Note/Dao tidak diubah
### Verified
- Run 32 (Batch97): semua LULUS, SpotBugs 0 temuan, build debug/release, ArchUnit 7/7, detekt 0 baru, lint 0/0, tes unit 12, guard 8/8. Batch99 NOT_VERIFIED sampai run CI. (Batch98 docs-only dibatalkan; isinya digabung di sini)

## [v2_Batch97] - 2026-12-21
### Changed
- SpotBugs tahap 4: 81 temuan (run 31) dipetakan ke 3 pola hasil generator Kotlin/Compose dan difilter di `exclude.xml` dengan alasan per entri: `BC_VACUOUS_INSTANCEOF` (cek Applier Compose), `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE` (codegen `remember` / hasil suspend call), `EI_EXPOSE_STATIC_REP2` (singleton Room)
- Filter dibatasi ke kelas `*Kt`, metode `invokeSuspend`, dan fungsi suspend bernama; bukan pola global
- Hanya `config/spotbugs/exclude.xml`; kode app, Manifest, DB, skrip CI TIDAK diubah
### Verified
- Run 31 (Batch96): gerbang PASS, auxclasspath berhasil (kelas tak ditemukan 495 → 5), SpotBugs 81 temuan, lainnya LULUS. Batch97 NOT_VERIFIED sampai run CI

## [v2_Batch96] - 2026-12-20
### Changed
- SpotBugs tahap 3: analisis kini memakai `-auxclasspath` (android.jar + classpath runtime debug lewat init script Gradle) sehingga hirarki kelas Android/library terbaca; sebelumnya 495 kelas tidak ditemukan
- Status SpotBugs di ringkasan CI menyertakan jumlah kelas yang tidak ditemukan
- Hanya skrip CI (`gate-analysis.sh`, `aux-classpath.init.gradle` baru); kode app, Manifest, DB TIDAK diubah
### Verified
- Run 30 (Batch95): semua LULUS, SpotBugs 0 temuan (dengan 495 kelas tak ditemukan). Batch96 NOT_VERIFIED sampai run CI

## [v2_Batch95] - 2026-12-20
### Fixed
- `ThemeManager`: inisialisasi aliran tema kini thread-safe (`@Volatile` + double-checked locking); sebelumnya dua thread bisa menginisialisasi bersamaan
- `MainApplication`: kegagalan menulis crash log kini dicatat (`Log.e`), tidak lagi ditelan diam-diam
- SpotBugs tahap 2: temuan false-positive khas Kotlin/Compose (`$stable`, cast Collection→List, accessor sintetis, nama composable, state machine coroutine) difilter dengan alasan tercatat di `exclude.xml`
### Changed
- Halaman Summary run CI: ringkasan Gradle per-job (build/lint/spotbugs/tes) dimatikan; hanya summary gate (fan-in) yang tampil (`add-job-summary: never` di `android-ci.yml` dan `release.yml`)
- 2 file kode (`Theme.kt`, `MainApplication.kt`) + 2 workflow + `exclude.xml`
### Verified
- Run 28 (Batch94): gerbang PASS, SpotBugs 44 temuan (turun dari 54), lainnya LULUS. Batch95 NOT_VERIFIED sampai run CI; detekt lokal 0 temuan baru

## [v2_Batch94] - 2026-12-20
### Fixed
- SpotBugs tahap 1: `AuthManager` memakai satu `SecureRandom` bersama (bukan membuat baru tiap pembuatan salt)
- SpotBugs tahap 1: `ReleaseDownloader` kini memakai hasil `mkdirs()`/`delete()`; folder unduhan yang gagal dibuat melaporkan error, bukan lanjut diam-diam
### Changed
- CI menulis `analysis-spotbugs.txt`: daftar ringkas semua temuan SpotBugs (tipe, kelas, metode, baris, pesan) agar tidak terpotong di laporan
- Filter SpotBugs: `REC_CATCH_EXCEPTION` dan `NP_NONNULL_PARAM_VIOLATION` pada kelas state-machine coroutine dikecualikan (false-positive Kotlin)
- 2 file kode (`AuthManager.kt`, `ReleaseDownloader.kt`) + skrip CI + `exclude.xml`
### Verified
- Run 27 (Batch93): gerbang PASS; ArchUnit 7/7, detekt, lint, tes unit 12, kompilator Kotlin, guard LULUS; SpotBugs 54 temuan. Batch94 NOT_VERIFIED sampai run CI

## [v2_Batch93] - 2026-12-20
### Added
- Tes unit (`NoteModelTest`) dan ArchUnit (`ArchitectureTest`, 7 aturan arsitektur antar-paket)
- detekt (CLI, baseline 37 temuan lama; hanya temuan baru yang gagal) dan SpotBugs (CLI, filter kode generated) di CI
- Ringkasan CI menampilkan ArchUnit, SpotBugs, detekt, lintDebug, Tes unit, kompilator Kotlin, Guard dengan status LULUS / GAGAL / BELUM TERVERIFIKASI
### Changed
- Matriks `analysis` di `android-ci.yml`: lint, guard, test, detekt, spotbugs (non-blocking)
- `app/build.gradle.kts`: hanya `testImplementation` (junit, org.json, archunit); kode app TIDAK diubah
### Verified
- detekt lokal: 0 temuan baru; skrip `bash -n` OK, dry-run ringkasan OK; tes/ArchUnit/SpotBugs NOT_VERIFIED sampai run CI

## [v2_Batch92] - 2026-12-20
### Changed
- Ringkasan CI (Summary run + `laporan-untuk-claude.txt`) kini diawali blok \"🔎 Laporan untuk Claude\": satu baris per pemeriksaan dengan status LULUS / GAGAL / BELUM TERVERIFIKASI (Gerbang, Build debug/release, lintDebug, Guard invarian, peringatan kompilator Kotlin, nama artifact); tabel detail lama tetap ada di bawahnya
- ArchUnit, SpotBugs, detekt, dan tes unit ditampilkan \"TIDAK DIPASANG\" (belum ada di Jotter)
- 1 file (`.github/scripts/gate-summary.sh`); workflow, kode app, Manifest, DB TIDAK diubah
### Verified
- Dry-run lokal skrip (kasus PASS dan FAIL) OK; Batch92 NOT_VERIFIED sampai run CI nyata

## [v2_Batch91] - 2026-12-20
### Added
- Share sheet: bagikan teks/tautan dari app mana pun ke Jotter → tersimpan sebagai catatan baru dan langsung terbuka di editor (PIN tetap diminta lebih dulu bila aktif)
- Shortcut ikon app (tahan ikon Jotter): "Catatan baru" dan "Checklist baru" untuk mulai menulis dalam satu ketukan
### Changed
- Editor menerima mode awal checklist (rute `editor_new_checklist`)
- 4 file (`AndroidManifest.xml`, `MainActivity.kt`, `NavGraph.kt`, `NoteEditorScreen.kt`); DB, DAO, ViewModel, izin, CI TIDAK diubah
### Verified
- Batch91 NOT_VERIFIED: perlu run CI + cek device

## [v2_Batch90] - 2026-12-20
### Fixed
- Build Batch89 gagal (`Unresolved reference 'OpaqueSurfaceContainer'` di `SettingsScreen.kt`, 4 dialog konfirmasi): import dikembalikan
### Changed
- `release.yml` (Protected, atas permintaan user): artifact kegagalan build APK dinamai `logs_fail_Jotter_batch<N>_run<N>` (N batch dibaca dari heading teratas `CHANGELOG.md`, fallback `unknown`)
- 1 file kode (`SettingsScreen.kt`) + `release.yml`; Manifest, DAO, DB, ViewModel TIDAK diubah
### Verified
- Batch90 NOT_VERIFIED: perlu run CI + cek device (lihat Batch89)

## [v2_Batch89] - 2026-12-20
### Fixed
- Teks terpotong di ujung bawah Pengaturan: footer "Jotter · 100% offline…" kini hanya digambar bila muat penuh (tidak lagi tertutup bar tab)
- Bottom sheet tidak lagi tampil setengah layar: semua sheet (Keamanan, Cadangan, Urutkan, Tampilan, Warna, Pengingat) langsung terbuka penuh lewat `JotterSheet`
- Salah gestur navigasi vs aksi kartu: arsip/hapus lewat geser kartu kini hanya berjalan bila digeser jauh (>= 45% lebar); geser pendek atau flick cepat dibatalkan, latar aksi redup sampai siap
### Added
- Navbar: drag horizontal pada bar bawah berpindah antar tab (Catatan / Kalender / Pengaturan) dengan umpan haptic; ketuk tetap berfungsi
### Changed
- Petunjuk geser di Home diperbarui sesuai perilaku baru
- 6 file kode (`ScreenChrome.kt`, `SettingsScreen.kt`, `HomeScreen.kt`, `NoteEditorScreen.kt`, `NoteCard.kt`, `NavGraph.kt`); Manifest, DAO, DB, ViewModel, CI TIDAK diubah
### Verified
- Batch89 NOT_VERIFIED: perlu run CI (build, lintDebug, detekt, guard) + cek device

## [v2_Batch88] - 2026-12-20
### Fixed
- Header atas dan bar bawah oversize: inset status bar/navigation bar sebelumnya dihitung dua kali (Scaffold luar + dalam) dan komponen M3 memaksa tinggi 64dp/80dp; kini header kompak (`JotterHeader`) dan bar tab kompak (`CompactTabBar`) dengan tinggi mengikuti isi
- Teks terpotong/patah di Pengaturan: status ubin tidak lagi terpotong; judul "Pembaruan" tidak patah jadi "Pembarua/n" (kartu Pembaruan disusun ulang)
- Transisi antar layar menumpuk (mis. Arsip di atas Pengaturan saat kembali): NavHost root kini slide posisi dengan latar opak per layar, bukan swap instan
### Changed
- Kalender: header ikut gaya baru (subjudul jumlah pengingat), teks sekunder tidak lagi abu-abu gelap
- Guard CI #6 diperbarui: larang animasi alpha pada NavGraph, wajib semua destinasi lewat `screen()`
- 6 file kode (`NavGraph.kt`, `SettingsScreen.kt`, `HomeScreen.kt`, `CalendarScreen.kt`, `Theme.kt`, `ScreenChrome.kt` baru) + `gate-analysis.sh`; Manifest, DAO, DB, ViewModel TIDAK diubah
### Verified
- Batch88 NOT_VERIFIED: perlu run CI (build, lintDebug, detekt, guard) + cek device

## [v2_Batch87] - 2026-12-20
### Added
- Pengaturan: hub premium tanpa tumpukan menu vertikal — kartu Tampilan (pemilih tema 4 kolom), ubin navigasi 2x2 (Keamanan, Cadangan, Arsip, Sampah dengan jumlah catatan live), kartu Pembaruan dengan tombol "Cek" langsung dan pintasan rilis GitHub
- Keamanan (PIN, biometrik) dan Cadangan (backup, pulihkan, pilih file manual) dibuka lewat bottom sheet; Arsip dan Sampah tetap layar penuh
- Navbar: geser kiri/kanan di isi tab untuk berpindah Catatan / Kalender / Pengaturan (`HorizontalPager`), ketuk navbar tetap berfungsi
### Changed
- NavHost tab diganti `HorizontalPager` (state tiap tab dipertahankan); tombol back dari tab lain kembali ke Catatan dulu seperti sebelumnya
- Pengaturan: layar mode compact (tinggi < 560dp / font besar) menyembunyikan teks status ubin, bukan menjadi bisa di-scroll
- Snackbar sukses pada toggle biometrik dihapus (tertutup sheet; switch sudah memberi umpan balik); konfirmasi PIN/backup/restore TIDAK berubah
- 2 file kode berubah (`NavGraph.kt`, `SettingsScreen.kt`); Manifest, DAO, DB, ViewModel, tema, CI TIDAK diubah
### Known
- Geser horizontal yang dimulai di atas kartu Catatan tetap memicu arsip/hapus (bukan pindah tab); pindah tab lewat geser dari header/pencarian/area kosong atau ketuk navbar
### Verified
- Batch87 NOT_VERIFIED: perlu run CI (build, lintDebug, detekt, guard) + cek device

## [v2_Batch86] - 2026-12-20
### Added
- Home: chip filter cepat (Semua / Disematkan / Pengingat / Checklist / Terkunci) dengan jumlah; tombol "Catatan baru" (FAB); ringkasan di header ("N catatan · M disematkan · K pengingat"); empty state dengan ikon dan aksi (belum ada catatan, tanpa hasil pencarian, filter kosong)
- Pin status bar selesai: tahan kartu (long-press, haptic) untuk menyematkan/melepas dengan Snackbar Urungkan; ikon pin di kartu; notifikasi pin dipasang ulang setelah reboot (`BootReceiver`)
### Changed
- Home: header kompak (TopAppBar) menggantikan LargeTopAppBar, pencarian bergaya pill, ruang bawah daftar agar tidak tertutup FAB, tombol "+" pindah ke FAB
- Petunjuk gestur kini juga menjelaskan long-press (tampil sekali lagi: key `gesture_hint_dismissed_v2`)
- 3 file kode berubah (`HomeScreen.kt`, `NoteCard.kt`, `BootReceiver.kt`); Manifest, DAO, DB, NavGraph, tema, `release.yml` TIDAK diubah

### Verified
- Laporan CI run19 (Batch85): build debug/release PASS, lint error=0 warning=0, guard PASS 8/8
- Rekaman layar user: pergantian tab instan tanpa ghosting (invarian NavHost None/None utuh)
- Batch86 NOT_VERIFIED: perlu run CI + cek device

## [v2_Batch85] - 2026-12-20
### Added
- Pin catatan ke status bar (Slice 2/3 + trigger editor): ikon pin di editor menyematkan catatan sebagai notifikasi ongoing (channel baru `jotter_pinned`, tanpa suara) dengan aksi "Lepas Pin"; catatan terkunci menampilkan teks generik; checklist tampil sebagai daftar ☐/☑
- `PinnedNotificationManager` + `UnpinActionReceiver` (receiver baru di Manifest, tanpa permission baru)
- Notifikasi pin yang hilang (digeser user) diposting ulang saat app dibuka
### Changed
- `NotesViewModel`: `saveNote` menyinkronkan notifikasi pin; arsip/sampah/hapus permanen melepas pin; `setPinned(id, value)` disiapkan untuk long-press
- 4 file kode berubah (1 baru + Manifest Protected + ViewModel + editor); DAO, DB, `MainActivity`, `MainApplication`, `release.yml` TIDAK diubah

### Verified
- Laporan CI run18 (Batch84): build debug/release PASS, lint error=0 warning=0, guard PASS 8/8 (lifecycle 2.10.0 terverifikasi build)
- Keputusan user: upgrade dependensi tanpa pengaruh signifikan dilewati (core-ktx 1.18+, lifecycle 2.11.x, navigation-compose 2.10.x, OkHttp 5.x, Compose BOM, targetSdk 36)
- Batch85 NOT_VERIFIED: perlu run CI + tes device

## [v2_Batch84] - 2026-12-20
### Changed
- Tahap 2d pembaruan dependensi bertahap (dipersempit): androidx.lifecycle:lifecycle-runtime-ktx & lifecycle-viewmodel-compose 2.9.4 -> 2.10.0 (API yang berganti nama di 2.10 tidak dipakai di source)
- lifecycle 2.11.x SENGAJA ditahan: 2.11.0 menaikkan Compose compileSdk ke 37 dan mensyaratkan AGP >= 9.2.0 (proyek AGP 8.13.2, compileSdk 36); perlu keputusan upgrade AGP/compileSdk terpisah
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

### Verified
- Laporan CI run17 (Batch83): build debug/release PASS, lint error=0 warning=0, guard PASS 8/8 (hint activity-compose hilang)
- Device: user konfirmasi gesture back aman setelah activity-compose 1.13.1

## [v2_Batch83] - 2026-12-20
### Changed
- Tahap 2c pembaruan dependensi bertahap (dipersempit): androidx.activity:activity-compose 1.11.0 -> 1.13.1 (rilis stabil; activity 1.12+ menulis ulang OnBackPressed di atas NavigationEvent, kompatibel mundur)
- core-ktx SENGAJA tetap 1.17.0: core >= 1.18.0 mensyaratkan compileSdk 36.1 (proyek compileSdk 36); ditunda sampai ada keputusan compileSdk
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

### Verified
- Laporan CI run16 (Batch82): build debug/release PASS, lint error=0 warning=0, guard PASS 8/8 (hint work-runtime/okio hilang)

## [v2_Batch82] - 2026-12-20
### Changed
- Tahap 2b pembaruan dependensi bertahap: androidx.work:work-runtime-ktx 2.11.0 -> 2.12.0, com.squareup.okio:okio 3.16.0 -> 3.18.2 (minor/patch; API yang dipakai tidak diubah)
- `PROJECT_STATE.md`: larangan keras ZIP docs-only dikodifikasi sebagai aturan permanen (bagian 1)
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

### Verified
- Laporan CI run15 (Batch81): build debug/release PASS (termasuk KSP Room 2.8.5), lint error=0 warning=0, guard PASS 8/8

## [v2_Batch81] - 2026-12-20
### Changed
- Tahap 2a pembaruan dependensi bertahap: androidx.room runtime/ktx/compiler 2.8.3 -> 2.8.5 (rilis patch; versi ketiganya tetap seragam; skema DB v2 dan Migration(1,2) tidak diubah)
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah
- Dokumen run14 digabung di sini (Batch80 docs-only tidak dirilis sebagai ZIP): `docs/PLANNING.md` ditandai

### Verified
- Laporan CI run14 (Batch79): build debug/release PASS, lint error=0 warning=0, guard PASS 8/8 (`BootReceiver` terkompilasi). Device: notifikasi reminder tampil normal; jalur reboot belum dikonfirmasi

## [v2_Batch80] - 2026-12-20
### Changed
- Docs-only: `PROJECT_STATE.md` dan `CHANGELOG.md` disinkronkan dengan run14; `docs/PLANNING.md` ditandai
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

### Verified
- Laporan CI run14 (Batch79): build debug/release PASS (3 APK per ABI valid), lint error=0 warning=0, guard PASS 8/8
- Device (parsial): notifikasi reminder tampil normal; jalur reboot BELUM dikonfirmasi

## [v2_Batch79] - 2026-12-20
### Fixed
- Reminder hilang setelah reboot sampai app dibuka: `BootReceiver` kini membaca note ber-reminder dari Room dan memanggil `ReminderScheduler.schedule` ulang saat `BOOT_COMPLETED` (`goAsync`, Dispatchers.IO, timeout 8 dtk, error ditelan agar boot aman). Reminder lewat dilewati scheduler; note terkunci tetap teks generik
### Changed
- `release.yml`: checkout v4->v5, setup-java v4->v5, setup-gradle v4->v5, upload-artifact v4->v6, softprops/action-gh-release v2->v3 (hapus 2 warning deprecation Node 20 / setup-java v4 terakhir); logika build/rilis tidak diubah
- 1 file kode aplikasi diubah (`BootReceiver.kt`); DAO, DB, Manifest TIDAK diubah

### Verified
- Run13 (Batch77): PASS, lint 0, guard 8/8. Batch79 belum diverifikasi (perlu run CI + tes reboot di device)

## [v2_Batch78] - 2026-12-20
### Added
- `docs/PLANNING.md`: rencana bertahap (Fase 0 verifikasi, 1 perbaikan reminder boot, 2 dependensi lanjutan, 3 targetSdk 36, 4 fitur menunggu keputusan, 5 CI/dokumen) + urutan usulan
### Changed
- `docs/FILE_MANIFEST.txt` disinkronkan dengan isi repo
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

### Verified
- Laporan CI run13 (Batch77): build debug/release PASS (3 APK per ABI valid), lint error=0 warning=0, guard PASS 8/8

## [v2_Batch77] - 2026-12-20
### Changed
- `android-ci.yml`: action dinaikkan ke versi Node 24 untuk menghapus 8 annotation warning (run12): checkout v4->v5, setup-java v4->v5, setup-gradle v4->v5, upload-artifact v4->v6, download-artifact v4->v7. Input (`cache-read-only`, `pattern`, `merge-multiple`, `overwrite`) tidak diubah
- `release.yml` TIDAK diubah (masih action v4); 0 file kode aplikasi diubah

### Verified
- Belum: perlu run CI berikutnya (annotation harus 0, build/lint/guard tetap PASS)

## [v2_Batch76] - 2026-12-20
### Changed
- Docs-only: `PROJECT_STATE.md` ([RESUME POINT], tahap 4b, riwayat) dan `CHANGELOG.md` disinkronkan dengan hasil run12
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

### Verified
- Laporan CI run12 (Batch75): build debug/release PASS (3 APK per ABI valid), lint error=0 warning=0, guard PASS 8/8; log kompilasi tanpa warning `AuthManager` (10 warning deprecation sebelumnya hilang)

## [v2_Batch75] - 2026-12-20
### Fixed
- 10 warning deprecation `EncryptedSharedPreferences`/`MasterKey` di `AuthManager.kt` (muncul setelah security-crypto 1.1.0): `@file:Suppress("DEPRECATION")` terbatas pada file itu; nama file prefs, skema enkripsi, dan logika PIN/biometrik TIDAK diubah (PIN lama tetap valid)
### Changed
- 1 file kode aplikasi diubah (hanya anotasi + komentar); `release.yml` TIDAK diubah

### Verified
- Laporan CI run11 (Batch74): build debug/release PASS, lint warning=0, guard PASS 8/8; kompilasi menampilkan 10 warning deprecation (dibersihkan di batch ini)

## [v2_Batch74] - 2026-12-20
### Changed
- Tahap 4b pembaruan dependensi bertahap: androidx.security-crypto 1.1.0-alpha06 -> 1.1.0 (rilis stabil; `AuthManager` tidak diubah, nama file prefs dan skema enkripsi sama sehingga PIN lama tetap valid)
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

### Verified
- Laporan CI run10 (Batch73): build debug/release PASS, lint warning=0, guard PASS 8/8

## [v2_Batch73] - 2026-12-20
### Changed
- Tahap 4a pembaruan dependensi bertahap: androidx.biometric 1.2.0-alpha05 -> 1.4.0 (rilis stabil; API `BiometricPrompt`/`BiometricManager` di `AuthManager` tidak diubah)
- Sengaja ditunda ke batch terpisah: security-crypto (menyimpan PIN; perlu cek deprecation) dan navigation-compose
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

### Verified
- Laporan CI run9 (Batch72): build debug/release PASS (termasuk KSP Room 2.8.3), lint warning=0, guard PASS 8/8

## [v2_Batch72] - 2026-12-20
### Changed
- Tahap 3c pembaruan dependensi bertahap: Room runtime/ktx/compiler 2.7.0 -> 2.8.3 (ketiganya seragam; DB versi 2 dan Migration(1,2) tidak diubah, tanpa file kode berubah)
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

### Verified
- Laporan CI run8 (Batch71): build debug/release PASS, lint warning=0, guard PASS 8/8

## [v2_Batch71] - 2026-12-20
### Changed
- Tahap 3b pembaruan dependensi bertahap: work-runtime-ktx 2.10.0 -> 2.11.0 (belum dipakai di kode), okio 3.9.0 -> 3.16.0 (streaming download updater)
- Sengaja ditunda: navigation-compose (risiko ghosting transisi, perlu device) dan Room (perlu uji migrasi di device)
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

### Verified
- Laporan CI run7 (Batch70): build debug/release PASS, lint warning=0, guard PASS 8/8

## [v2_Batch70] - 2026-12-20
### Changed
- Tahap 3a pembaruan dependensi bertahap: core-ktx 1.15.0 -> 1.17.0, lifecycle-runtime-ktx & lifecycle-viewmodel-compose 2.8.7 -> 2.9.4, activity-compose 1.9.3 -> 1.11.0 (pin `androidx.fragment` 1.9.2, Room, Compose BOM, navigation tidak disentuh)
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

### Verified
- Laporan CI run6 (Batch69): build debug/release PASS, lint warning=0, guard PASS, tidak ada warning deprecation Gradle di log build

## [v2_Batch69] - 2026-12-20
### Fixed
- 5 warning deprecation `Locale(String, String)` (muncul setelah compileSdk 36): format tanggal tetap Bahasa Indonesia via `Locale.forLanguageTag("id-ID")`
### Changed
- Android Gradle Plugin 8.11.1 -> 8.13.2 (tahap 2 pembaruan bertahap; Gradle 8.14 tetap)
- `release.yml` TIDAK diubah

## [v2_Batch68] - 2026-12-20
### Fixed
- Warning build: `jvmTarget` deprecated (kini DSL `compilerOptions`) dan "Unable to strip libandroidx.graphics.path.so" (keep eksplisit)
### Changed
- compileSdk 35 -> 36 (targetSdk tetap 35, perilaku runtime tidak berubah); langkah awal pembaruan dependensi bertahap
- 0 file kode aplikasi diubah; `release.yml` TIDAK diubah

## [v2_Batch67] - 2026-12-20
### Fixed
- Semua warning dari laporan CI run3 dibersihkan: 32 lint + 5 deprecation Kotlin (ikon panah/urut/daftar/buka-baru kini AutoMirrored, edit SharedPreferences dan Uri pakai KTX)
- `BootReceiver` hanya memproses BOOT_COMPLETED; manifest: `dataExtractionRules`, `tools:targetApi`; ikon launcher dipindah ke `mipmap-anydpi` dan ditambah ikon monochrome (ikon tema Android 13+)
- 4 dialog/sheet sisa (Hapus Permanen, Pulihkan Catatan, pemilih warna & sheet editor) kini berlatar solid
### Changed
- desugar_jdk_libs 2.1.5, androidx.fragment 1.9.2; `app/lint.xml`: pemberitahuan versi baru dependensi/targetSdk jadi informasional
- CI: build dan lint memakai `--warning-mode all`; guard ratchet dialog/sheet baseline 0
- `release.yml` TIDAK diubah

## [v2_Batch66] - 2026-12-20
### Fixed
- Gerbang CI: validasi minSdk salah baca keluaran aapt2 (`sdkVersion` vs `minSdkVersion`) sehingga build debug/release selalu FAIL padahal minSdk benar 31
### Changed
- Artifact tunggal gerbang CI memakai nama `LogFail_Jotter_debug_run<N>` bila gerbang tidak PASS (FAIL/NOT_VERIFIED); PASS tetap `Jotter_laporan-untuk-claude_run<N>`
- `release.yml` TIDAK diubah; 0 file kode aplikasi diubah

## [v2_Batch65] - 2026-12-20
### Fixed
- Gerbang CI (`android-ci.yml`): artifact keluaran kini TEPAT 1, bernama `Jotter_laporan-untuk-claude_run<N>` dan hanya berisi `laporan-untuk-claude.txt` (sebelumnya `gate-report-<N>` berisi banyak file)
- `gate-cleanup.sh`: menghapus semua artifact lain milik run (bukan hanya `lf-part-*`), verifikasi ulang + retry sampai tersisa 1
### Changed
- `gate-summary.sh`: merakit laporan tunggal (marker proyek, status, tabel, timeline, log per bagian; cap 600 KB)
- `release.yml` TIDAK diubah; 0 file kode aplikasi diubah

## [v2_Batch64] - 2026-12-20
### Added
- Workflow `android-ci.yml` (Android CI Gate), berdampingan dengan `release.yml`: fan-out matrix build debug/release (blocking) dan analisis lint/guard (non-blocking), fan-in job gate yang menggabungkan hasil, membuat laporan + timeline, dan menghapus artifact sementara
- `.github/scripts/*.sh`: logika gerbang (build + validasi APK/manifest/R8 mapping, analisis, ringkasan, cleanup)
### Changed
- `release.yml` TIDAK diubah; 0 file kode diubah

## [v2_Batch63] - 2026-12-20
### Changed
- README.md ditulis ulang: badge CI/rilis, fitur, instalasi, build, teknologi, struktur repositori, tautan dokumentasi
- Dokumen dirapikan ke `docs/`: `MAIN_GOALS.md`, `FILE_MANIFEST.txt`; `AUDIT_ISSUES.md` dipindah ke `docs/archive/`
### Added
- `.editorconfig`, template issue (bug/fitur) dan pull request di `.github/`
- 0 file kode diubah

## [v2_Batch62] - 2026-12-20
### Changed
- Dokumentasi: `PROJECT_STATE.md` direstrukturisasi (880 baris/212 KB -> ringkas): aturan permanen, arsitektur & stack terverifikasi dari source, invarian desain, spec fitur Pin status bar, pending queue aktif, indeks batch
- Riwayat lengkap v2_Batch1-61 dan Flutter v1 dipindah verbatim ke `docs/archive/` (PROJECT_STATE_v2_Batch1-61.md, PROJECT_STATE_v1_Flutter.md)
- `AUDIT_ISSUES.md`: pointer detail batch diarahkan ke arsip; `FILE_MANIFEST.txt`: tambah entri docs/archive
- 0 file kode diubah

## [v2_Batch61] - 2026-09-18
### Fixed
- Ikon mode tampilan "Petak" dan "Petak Besar" (di menu Tampilan) kini sesuai - sebelumnya ikonnya tertukar antara keduanya

## [v2_Batch60] - 2026-09-16
### Fixed
- REVERT DARURAT: perubahan transisi di versi sebelumnya (v2_Batch59) ternyata menyebabkan tampilan dua layar bertumpuk penuh saat berpindah tab - dikembalikan ke transisi instan (v2_Batch58) yang sudah terbukti tidak bermasalah

## [v2_Batch59] - 2026-09-14
### Changed
- Transisi berpindah tab dan kembali dari layar catatan kini pakai fade halus singkat (bukan instan kaku seperti sebelumnya), tanpa memunculkan lagi masalah tampilan bertumpuk

## [v2_Batch58] - 2026-09-14
### Fixed
- Dialog pembaruan aplikasi ("Sudah Terbaru" dan lainnya di bagian Pembaruan/Download) kini punya latar solid - sebelumnya tembus pandang di tema gradasi
- Dialog konfirmasi lain (Pulihkan dari Backup, Matikan Kunci PIN, Backup Sekarang, Pulihkan dari File) juga diperbaiki dengan masalah yang sama
- Transisi berpindah tab (Catatan/Kalender/Pengaturan) dan kembali dari layar catatan kini instan - sebelumnya sempat menampilkan konten layar sebelumnya bertumpuk transparan selama animasi

## [v2_Batch57] - 2026-09-14
### Fixed
- Sheet "Tampilan" dan "Urutkan" (muncul dari beranda) kini punya latar solid - sebelumnya nyaris tembus pandang di tema gradasi (Aurora/Senja/Samudra) sehingga tulisan menu bertumpuk dengan konten di belakangnya dan sulit dibaca

## [v2_Batch56] - 2026-09-14
### Fixed
- Latar kartu note kini selalu 100% opak (bug di versi sebelumnya membuat latar kartu tembus pandang di tema gradasi Aurora/Senja/Samudra, sehingga warna dan kontras jadi tidak konsisten)
- Kontras teks sekunder (isi catatan, tanggal, badge pengingat) ditingkatkan - sebelumnya memakai abu-abu yang didesain untuk latar terang, tidak cocok untuk aplikasi bertema gelap
- Judul catatan kini selalu putih terang, tidak lagi tergantung warna bawaan yang tidak konsisten
- Warna kategori per-catatan diperkuat lagi agar lebih mudah dibedakan

## [v2_Batch55] - 2026-09-14
### Fixed
- Mode tampilan Petak: kolom dikoreksi dari 2 menjadi 3 sesuai referensi asli
- Mode tampilan Petak Besar: kolom dikoreksi menjadi 2 (kartu lebih besar, bukan lebih banyak teks)
- Kartu di mode Petak/Petak Besar disederhanakan (judul + isi saja) - sebelumnya kelebihan muatan (tanggal, badge waktu pengingat) sehingga sesak dan sulit dibaca
- Warna latar kartu kini mengikuti tema aktif (sebelumnya selalu memakai basis warna gelap default, tidak konsisten di tema non-default)
- Kontras warna kategori per-catatan diperkuat agar lebih mudah dibedakan

## [v2_Batch54] - 2026-09-14
### Added
- Beranda: tanggal terakhir diubah kini tampil di setiap kartu catatan (sebelumnya tidak pernah dirender)
- Beranda: mode tampilan diperluas dari 2 (Daftar/Petak) menjadi 4 (Daftar, Detail, Petak, Petak Besar) - dipilih lewat sheet "Tampilan"
- Kartu checklist yang seluruh itemnya tercentang kini tampil abu-abu + coret (strikethrough) dengan badge centang
### Changed
- README.md: deskripsi fitur beranda diperbarui (grid/list -> 4 mode tampilan + tanggal per-kartu)

## [v2_Batch53] - 2026-08-29
### Fixed
- Theme.kt: tambah override `surfaceContainer*` (Lowest/Low/-/High/Highest) di color scheme tema gradasi - token ini sebelumnya gak disentuh & fallback ke baseline M3 gelap solid, menyebabkan bottom navigation bar (dan ModalBottomSheet) tetap hitam pekat gak nembus gradient di tema Aurora/Senja/Samudra

## [v2_Batch25] - 2026-08-26
### Changed
- NoteCard.kt: replace uniform border + header dot with left accent-color bar (4dp) + 14% background tint (lerp) - stronger per-note color identity matching original ColorNote-style spec (P2.12 color/border treatment)

## [v2_Batch24] - 2026-08-26
### Changed
- NoteCard.kt: apply titleMedium/bodySmall typography tokens (P2.10) to title/content/checklist text; card padding 12dp->14dp, header spacing 6dp->8dp, checklist item spacing added (P2.11 spacing/proportion)

## [v2_Batch3] - 2026-08-25
### Fixed
- CalendarScreen.kt, FilteredNotesScreen.kt, LockScreen.kt, SettingsScreen.kt: add missing @OptIn(ExperimentalMaterial3Api::class) for TopAppBar
- NoteEditorScreen.kt: fix fully-qualified items() call not resolving LazyListScope receiver (root cause of 6 cascading "Unresolved reference" errors) - proper import instead

## [v2_Batch2] - 2026-08-25
### Fixed
- app/build.gradle.kts: Room 2.6.1 -> 2.7.0 (confirmed google/ksp#2957 - KSP2 bug with Room suspend-Unit DAO methods)
### Added
- release.yml: failure-log artifact pathway `logs_fail_<version>_<run-number>_<sha>` via actions/upload-artifact, auto-uploads on build failure

## [v2_Batch1] - 2026-08-25 — ARSITEKTUR PIVOT
### Changed
- REWRITE TOTAL: Flutter -> Native Kotlin + Jetpack Compose (koreksi ke preferensi permanen "Anti-Flutter" yang terlewat di awal)
- Semua fitur v1_Batch21 di-porting: notes (teks/checklist), 9 warna, kalender, sort+search, archive/trash, PIN+biometric lock, grid/list, swipe actions, reminder, crash logger
- Root cause bug gesture/back (flutter/flutter#138624) TIDAK ADA lagi di arsitektur ini - Navigation Compose + BackHandler pakai OnBackPressedDispatcher asli Android, bukan shim framework
- Keystore signing di-reuse (bukan baru) - APK native ini bisa update over install Flutter lama
- CI: ganti dari Flutter toolchain ke native Gradle (gradle/actions/setup-gradle, tanpa Flutter SDK setup)

### Known limitations (lihat PROJECT_STATE.md)
- Boot receiver reminder belum diimplementasi penuh (placeholder)
- Kalender hand-rolled (bukan library sekomplit sebelumnya)
- Belum di-compile/verifikasi CI (initial commit arsitektur baru)

---
# ARSIP: CHANGELOG lengkap versi Flutter (v1_Batch1 - v1_Batch21, dihentikan)

## [v1_Batch21] - 2026-08-24
### Docs
- PROJECT_STATE.md: tambah section ATURAN PERMANEN - jotter (lowercase) untuk path/folder/repo/package, Jotter (capital) untuk nama file ZIP

## [v1_Batch20] - 2026-08-24
### Fixed
- note_editor_screen.dart: onPopInvoked -> onPopInvokedWithResult (confirmed Flutter bug flutter/flutter#138624 - old API never fires for gesture-triggered back when canPop=false, causing swipe-back to silently do nothing)

## [v1_Batch19] - 2026-08-24
### Fixed
- AndroidManifest.xml: enableOnBackInvokedCallback true→false — back button/gesture jadi non-fungsional ("kosmetik") krn konflik predictive-back Android (Material-only) dgn CupertinoPageRoute yang dipakai app ini
### Milestone
- CI confirmed GREEN pertama kali (3 APK + source archives berhasil publish ke GitHub Release)
### Queued
- Penamaan APK unik per rilis (Jotter-<arsitektur>-<version>-<run_number>.apk) — next batch

## [v1_Batch18] - 2026-08-24
### Fixed
- lock_screen.dart + settings_screen.dart: feedback jelas saat biometric gagal/tidak tersedia (dialog di Settings, error message + tombol "Gunakan Biometrik" di Lock Screen) (verdict P0.3 + AUDIT Medium #9 resolved)

## [v1_Batch17] - 2026-08-24
### Fixed
- calendar_screen.dart: tab Kalender kini reaktif — otomatis refresh reminder saat ada perubahan note dari tab lain (listener ke NotesProvider) (AUDIT High #6 / verdict P0.2 resolved)

## [v1_Batch16] - 2026-08-24
### Added
- AUDIT_ISSUES.md: tanam verdict eksternal UX/UI Polish (P0/P1/P2), cross-ref ke item audit existing, sisanya jadi Pending Queue baru. Dokumentasi murni.

## [v1_Batch15] - 2026-08-24
### Fixed
- note_card.dart + calendar_screen.dart: judul note terkunci kini ikut disamarkan jadi "Catatan Terkunci" (sebelumnya cuma isi yg disamarkan, judul polos) (AUDIT High #5 resolved)

## [v1_Batch14] - 2026-08-24
### Fixed
- notification_service.dart: notification ID pakai hash FNV-1a 32-bit manual (bukan String.hashCode bawaan Dart) — jamin selalu muat int32 Android (AUDIT Critical #4 resolved, seluruh 4 Critical kini RESOLVED)

## [v1_Batch13] - 2026-08-24
### Fixed
- notes_provider.dart + app.dart: reminder di-reschedule ulang tiap app dibuka (mitigasi hilangnya alarm setelah reboot HP; AUDIT Critical #3 resolved via reschedule-on-open)

## [v1_Batch12] - 2026-08-24
### Fixed
- notes_provider.dart + note_repository.dart: reminder alarm dibatalkan saat note di-trash / permanent-delete / trash dikosongkan (AUDIT Critical #2 resolved)

## [v1_Batch11] - 2026-08-24
### Fixed
- notification_service.dart: scheduleReminder() no longer leaks locked note title/content into notification tray (AUDIT Critical #1 resolved)

## [v1_Batch10] - 2026-08-24
### Added
- AUDIT_ISSUES.md: audit inspeksi mendalam, 12 cacat tercatat (4 Critical, 3 High, 3 Medium, 2 Low). Belum ada fix kode - dokumentasi murni.

## [v1_Batch9] - 2026-08-24
### Fixed
- MainActivity.kt: FlutterActivity -> FlutterFragmentActivity (local_auth's BiometricPrompt requires a FragmentActivity host; biometric toggle was a no-op without this)

## [v1_Batch8] - 2026-08-23
### Fixed
- release.yml: --split-per-abi flag - stops shipping a fat APK with all CPU architectures bundled, ~3x size reduction per download

## [v1_Batch7] - 2026-08-23
### Fixed
- android/app/build.gradle.kts: enable core library desugaring + add desugar_jdk_libs dependency (required by flutter_local_notifications)

## [v1_Batch6] - 2026-08-23
### Fixed
- pubspec.yaml: flutter_timezone 1.0.8 -> 5.1.0 (1.0.8 used removed Flutter v1 plugin embedding API)
- notification_service.dart: adapt to flutter_timezone 5.x API change (getLocalTimezone() now returns TimezoneInfo, not String)
- Confirmed via pub.dev docs (web search), not guesswork

## [v1_Batch5] - 2026-08-23
### Fixed
- lib/app.dart: import material.dart for Material/MaterialType (Cupertino builder wrapper)
- lib/services/notification_service.dart: restore required uiLocalNotificationDateInterpretation param for zonedSchedule
- Toolchain (Gradle/AGP/Kotlin) now passes; these are the first real Dart compiler errors reached

## [v1_Batch4] - 2026-08-23
### Fixed
- CI build failure: bump Kotlin 1.9.24 -> 2.2.20 (Flutter stable 3.47.1 requires Kotlin >= 2.2.20)

## [v1_Batch3] - 2026-08-23
### Fixed
- CI build failure: bump AGP 8.3.2 -> 8.11.1 (Flutter stable 3.47.1 requires AGP >= 8.11.1)

## [v1_Batch2] - 2026-08-23
### Fixed
- CI build failure: bump Gradle wrapper 8.6 -> 8.14 (Flutter stable 3.47.1 requires Gradle >= 8.14.0)

## [v1_Batch1] - 2026-08-23
### Added
- Initial release: catatan teks & checklist, 9 warna, kalender+pengingat, arsip, sampah, kunci PIN/biometrik, grid/list toggle, pencarian & 4 mode urutan
- Cupertino UI penuh (large title, frosted tab bar, swipe actions, blur bawaan)
- Crash logger native (Application uncaught handler) + Dart (FlutterError/runZonedGuarded) -> MediaStore, retensi FIFO 50 log
- CI: GitHub Actions build+sign+release otomatis dgn stale-run guard (anti-desync)
- Signing keystore (PKCS12) di-generate, credentials dikirim via GitHub Secrets
