# PROJECT_STATE — Jotter (Native Kotlin + Jetpack Compose)
[BRANDING_NAME: Jotter]
[TERMUX_ROOT: jotter]

> Direstrukturisasi v2_Batch62 (2026-12-20): 880 baris/212 KB → dokumen aktif ringkas. Riwayat lengkap v2_Batch1–61 dipindah VERBATIM ke `docs/archive/PROJECT_STATE_v2_Batch1-61.md`; Flutter v1 ke `docs/archive/PROJECT_STATE_v1_Flutter.md`. Isi arsip bisa stale — yang berlaku adalah file ini + source.
> Prioritas sumber: source terbaru > file ini > README > CHANGELOG. Status fitur per-item → `docs/MAIN_GOALS.md`.

## [RESUME POINT]
- FEAT/BUG: v2_Batch61 (fix ikon Petak/Petak Besar + konsolidasi constant opaque) → STATUS: kode DONE, belum diverifikasi CI/device. v2_Batch62 (restrukturisasi state) & v2_Batch63 (rapikan repo) = docs-only, 0 file kode diubah.
- NEXT (belum dipilih user — AI DILARANG mengasumsikan): (a) user verifikasi Batch61 di device lalu tentukan task baru; (b) putuskan UX "Pin ke status bar" (long-press vs ikon eksplisit) → baru kerjakan Slice 2/3 + 3/3; (c) instruksi lain.

## 1. ATURAN PERMANEN
- `jotter` (kecil) = folder lokal / repo GitHub / package (`com.jotter.notes`). `Jotter` (kapital) = branding / nama ZIP: `Jotter_v2_BatchN.zip`. Jangan ditukar (Termux case-sensitive).
- **Packaging ZIP**: ZIP harus FLAT (isi project langsung di root ZIP, `app/src/main/AndroidManifest.xml` ada di root — dicek script DAILY_UPDATE). DILARANG exclude generik (`zip -x ".*"`): `.gitattributes`, `.gitignore`, `.github/workflows/release.yml` WAJIB ikut (insiden Batch4: ketiganya terhapus dari GitHub). Boleh exclude: `.git/`, `build/`, `.gradle/`. Verifikasi `unzip -l` sebelum dikirim.
- **Secrets**: `release.keystore` di-preserve oleh script DAILY_UPDATE (jangan masuk ZIP). `key.properties` gitignored → tetap ikut ZIP supaya salinan lokal tidak terhapus oleh wipe-and-replace (tidak ikut commit karena `.gitignore`). Jangan pernah commit keduanya.
- **Versioning Lock**: DILARANG bump `versionCode`/`versionName` manual. CI inject dari `GITHUB_RUN_NUMBER` (`-PappVersionCode`, `-PappVersionName`) → `2.0.0-buildN`; fallback lokal `2.0.0-dev`. `jotterBaseVersion` di `gradle.properties` diubah HANYA untuk milestone besar.
- **Gradle wrapper TIDAK ada** (sengaja; binary jar tak bisa dibuat di sandbox). CI pakai `gradle/actions/setup-gradle@v4` (Gradle 8.14). Build lokal butuh Gradle terpasang.
- **Sandbox tanpa Android SDK**: semua perubahan kode berstatus NOT_VERIFIED sampai CI hijau / dites device. Validasi sandbox = sanity check (brace/paren, grep referensi).
- **Protected files** (sentuh hanya bila perlu + alasan 1 baris): `AndroidManifest.xml`, `build.gradle.kts` (root & app), `settings.gradle.kts`, `gradle.properties`, `MainActivity.kt`, `MainApplication.kt`, DB (`AppDatabase.kt`, `NoteDao.kt`, `Note.kt`), `.gitignore`, `.gitattributes`, `.github/workflows/release.yml`, `release.keystore`, `key.properties`.

## 1b. TATA LETAK REPO (v2_Batch63)
- Root hanya: `README.md`, `CHANGELOG.md`, `PROJECT_STATE.md` (WAJIB di root — script DAILY_UPDATE), `.editorconfig`, file Gradle, `app/`, `docs/`, `.github/`.
- `docs/MAIN_GOALS.md` (status fitur), `docs/FILE_MANIFEST.txt` (daftar file, regenerasi tiap batch yang menambah/menghapus file), `docs/archive/` (read-only: PROJECT_STATE lama v2 & Flutter, `AUDIT_ISSUES.md`).
- `.github/`: `workflows/release.yml` (Protected), `ISSUE_TEMPLATE/{bug_report,feature_request}.md`, `pull_request_template.md`.
- DAILY_UPDATE dijalankan dengan `git rm --cached` untuk `key.properties`/`release.keystore` sebelum `git add -A` (jaga-jaga bila pernah ter-track).

## 2. ARSITEKTUR & STACK (terverifikasi dari source, sesi Batch62)
- Package/appId `com.jotter.notes`; minSdk 31, compileSdk/targetSdk 35; JDK 17 (CI temurin 17).
- AGP 8.11.1, Kotlin 2.2.20, KSP 2.2.20-2.0.2, Compose BOM 2025.06.00, Material3, navigation-compose 2.8.5, lifecycle 2.8.7, activity-compose 1.9.3, **androidx.fragment 1.9.0 (pin eksplisit)**, Room 2.7.0 (runtime+ktx+compiler, versi harus sama), security-crypto 1.1.0-alpha06, biometric 1.2.0-alpha05, work-runtime-ktx 2.10.0, OkHttp 4.12.0, Okio 3.9.0, desugar_jdk_libs 2.1.4.
- Release: R8 minify + shrinkResources ON; ABI split `armeabi-v7a`/`arm64-v8a`/`x86_64` (tanpa universal). Signing dari `key.properties` (fallback debug bila tak ada).
- Room DB **version 2**: `Migration(1,2)` = `ALTER TABLE notes ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0` (non-destruktif; jangan ganti ke destructive migration).
- Manifest permissions: POST_NOTIFICATIONS, USE_BIOMETRIC, VIBRATE, SCHEDULE_EXACT_ALARM, RECEIVE_BOOT_COMPLETED, INTERNET, REQUEST_INSTALL_PACKAGES. Receiver: `ReminderReceiver`, `BootReceiver`.
- Source (`app/src/main/java/com/jotter/notes/`): `MainActivity` (FragmentActivity — wajib untuk BiometricPrompt), `MainApplication`, `CrashLogWriter`, `auth/AuthManager`, `backup/BackupManager`, `data/{AppDatabase,Note,NoteDao,NoteRepository}`, `notification/{ReminderScheduler,ReminderReceiver,BootReceiver}`, `updater/{UpdateChecker,ReleaseDownloader}`, `viewmodel/{NotesViewModel,SettingsViewModel}`, `ui/theme/{Color,Theme}`, `ui/navigation/NavGraph`, `ui/components/{NoteCard,UpdateDialog}`, `ui/screens/{Home,Calendar,FilteredNotes,Lock,NoteEditor,Settings}Screen`.
- CI (`release.yml`): push `main` → build+sign → GitHub Release (tag `build-YYYYMMDD-N`, APK `Jotter-v<ver>-<abi>.apk`, `generate_release_notes: true`). Gagal → artifact `logs_fail_<ver>_<run>_<sha>` (14 hari). Stale-run-guard berada SETELAH build (trade-off diterima). Secrets: `ANDROID_KEYSTORE_BASE64/PASSWORD`, `ANDROID_KEY_ALIAS/PASSWORD`. Repo (per riwayat Batch8/34): `FDzaki-dev/jotter`.
- Keystore: alias `jotter_release`, di-reuse dari era Flutter. Update antar-build Kotlin harus mulus tanpa uninstall; kalau diminta uninstall lagi → secret keystore salah (lihat Batch6).
- Perangkat uji user: INFINIX X6855 (XOS/Transsion, Android 16).

## 3. DESAIN & INVARIAN KODE (jangan dilanggar tanpa instruksi eksplisit)
1. **Tema gradasi = surface transparan.** `Theme.kt`: tema Aurora/Senja/Samudra memakai `background=Transparent`, `surface=0x1FFFFFFF` (putih alpha 12%), `surfaceContainer*` di-override. AMOLED = default. Gradient dirender sekali di root `JotterTheme`. **Wajib baca definisi token di `Theme.kt` (termasuk alpha) sebelum memakai token tema.**
2. **Komponen yang butuh latar solid harus eksplisit opaque**: kartu note → `JotterSurface` (`0xFF1C1C1E`, Color.kt); semua `ModalBottomSheet` & `AlertDialog` → `containerColor = OpaqueSurfaceContainer` (`0xFF242426`, Color.kt; 13 situs). Kedua shade SENGAJA terpisah. Teks sekunder = `JotterSecondaryLabel` (`0xFFAEAEB2`), judul kartu `Color.White`; hindari `Color.Gray`.
3. **Transisi NavHost = instan** (`EnterTransition.None`/`ExitTransition.None` di KEDUA NavHost). Fade/crossfade APAPUN menyebabkan 2 layar transparan bertumpuk (Batch58/59/60). Jangan dicoba lagi tanpa permintaan eksplisit; satu-satunya kandidat belum-diuji = slide (animasi posisi), usulkan dulu sebelum eksekusi.
4. **Note terkunci**: `NoteEditorScreen` menampilkan `LockScreen(VERIFY)` sebelum konten dirender (note baru dikecualikan). PIN dihapus setelah ada note terkunci → note tak bisa dibuka (deny-by-default, disengaja). Notifikasi reminder note terkunci = teks generik; judul+isi di-mask di NoteCard/Calendar.
5. **Aksi konsekuensial wajib konfirmasi** (Batch46): matikan PIN, Backup Data, restore (otomatis & manual SAF) → AlertDialog. Aksi reversibel (arsip/sampah/hapus item checklist) → Snackbar + Urungkan. Hapus permanen → dialog.
6. **Backup** (`BackupManager`, JSON via MediaStore `Documents/Jotter/backup/`, tanpa retention): note terkunci disimpan sebagai placeholder tanpa isi asli (keputusan keamanan; backup isi asli butuh desain enkripsi terpisah — belum dikerjakan). Restore = upsert by id. 3 jalur restore: dialog saran di Home saat DB kosong (`count()==0` + ada backup, sekali per proses), "Pulihkan dari Backup" (MediaStore), "Pilih File Backup Manual" (SAF `OpenDocument`, tanpa persistable permission). Auto-detect MediaStore TERBUKTI tidak andal di device user setelah "Hapus Data Aplikasi" → SAF adalah jalur utama bila gagal.
7. **In-app updater**: `UpdateChecker` membandingkan `tag_name` (equality) — JANGAN diganti ke `versionCode`. Ringkasan "Yang baru" = body rilis dipotong sebelum heading `### APK per arsitektur` (jangan ubah template body di `release.yml` tanpa menyesuaikan parser). Download WAJIB streaming (Okio), bukan `readBytes()`.
8. **Crash logger**: `CrashLogWriter` → MediaStore `Documents/Jotter/logs/`, FIFO 50, isi wajib `Version`, OS, Device, StackTrace. Pola MediaStore ini jadi acuan `BackupManager`.
9. **Compose gotchas yang pernah menggagalkan build/UI**: `TopAppBar` butuh `@OptIn(ExperimentalMaterial3Api::class)`; `items()` harus di-import (bukan fully-qualified inline); body screen butuh `fillMaxSize()`; kolom dengan `verticalScroll` tidak boleh pakai `Modifier.weight`; kalender: `cells` di-pad ke kelipatan 7 sebelum `chunked(7)`.
10. **Dependency pins yang jangan dilepas**: `androidx.fragment:1.9.0` (tanpa ini crash "Can only use lower 16 bits for requestCode" dari fragment lama transitif biometric — Batch43); Room ≥ 2.7.0 (KSP2 bug 2.6.1 — Batch2); `-dontwarn` Tink/errorprone/javax.annotation di `proguard-rules.pro` (R8 — Batch4).
11. **Scroll**: Settings = `Column` + `verticalScroll` (terverifikasi di source); layar daftar memakai LazyColumn/LazyVerticalGrid.
12. Mode tampilan beranda = 4 (`ViewMode` LIST/DETAIL/GRID/GRID_LARGE, persist `SharedPreferences "ui_prefs"`; string lama LIST/GRID tetap valid). Petak = 3 kolom, Petak Besar = 2 kolom; kartu grid = judul+isi saja (tanpa tanggal/teks jam). Tema & sort juga di `ui_prefs`.
13. Cloud sync SENGAJA tidak ada (app 100% offline). Font = Roboto sistem.

## 4. PIN CATATAN KE STATUS BAR (fitur aktif, 1 dari 3 slice selesai)
- Slice 1/3 (data layer) SELESAI Batch36, terverifikasi di source: `Note.isPinned`, DB v2 + Migration(1,2), `NoteDao.setPinned(id, value)`. Belum ada pemanggil `setPinned` di mana pun.
- Slice 2/3 (belum): `PinnedNotificationManager` (channel baru `jotter_pinned`, `setOngoing(true)`, aksi "Lepas Pin" via PendingIntent broadcast ke `UnpinActionReceiver` baru, reuse pola `ReminderReceiver`). `AndroidManifest.xml` perlu daftar receiver baru; TIDAK perlu permission baru. Re-post notifikasi setelah reboot/app open perlu dipikirkan (BootReceiver masih kosong).
- Slice 3/3 (belum): tombol pin di `NoteCard`/`NoteEditorScreen` → `NotesViewModel` → `NoteRepository` → `setPinned` + post/cancel notifikasi. `NoteRepository`/`NotesViewModel` belum punya fungsi pin (perlu dicek/ditambah).
- **BLOCKER keputusan user**: UX trigger (long-press vs ikon eksplisit) + perilaku untuk note terkunci (notifikasi harus generik).

## 5. PENDING QUEUE AKTIF
1. Verifikasi device Batch61: ikon Petak (`Apps`, 3×3) / Petak Besar (`GridView`, 2×2) benar; sheet/dialog/kartu tampil sama seperti sebelumnya (refactor murni).
2. Pin ke status bar Slice 2/3 + 3/3 (menunggu keputusan UX, bagian 4).
3. `BootReceiver` masih placeholder kosong (terverifikasi): reminder hanya di-reschedule saat `MainActivity.onCreate` (app dibuka), bukan saat boot.
4. Reconfirm device (belum ada konfirmasi eksplisit pasca-fix): Backup/Restore + SAF + dialog konfirmasi, scroll Settings, gerbang PIN/biometrik note terkunci, reminder sheet scroll, ikon launcher, tombol fingerprint di LockScreen, tema gradasi persist, tanggal kartu (Daftar/Detail), checklist tuntas (abu+coret).
5. LICENSE belum ada di repo — butuh keputusan user (jenis lisensi) sebelum ditambahkan; belum ada screenshot di README (tambahkan bila user menyediakan).
6. Kandidat (BUKAN goal sampai user minta): backup note terkunci dengan enkripsi; `Color.Gray` di `FilteredNotesScreen`/`CalendarScreen`/`HomeScreen` (readability Arsip/Sampah/Kalender belum disentuh — hanya jika user melapor); transisi slide; label/tag, media, lokasi (lihat `MAIN_GOALS.md`).
7. Operasional: simpan `storePassword`/`keyAlias` di password manager di luar chat (rekomendasi Batch34, belum dilakukan).
8. Dokumen: `CHANGELOG.md` tidak memuat v2_Batch4–23 & 26–52 (hanya 1–3, 24–25, 53+); detail ada di arsip. Backfill hanya bila diminta.

## 6. KEJADIAN OPERASIONAL (pelajaran tetap berlaku)
- `gh secret set` untuk string panjang (base64) WAJIB via file/stdin (`base64 -w0 release.keystore > f && gh secret set NAME < f`), jangan copy-paste manual dari terminal HP (Batch35: base64 korup → `Failed to read key`). Simpan file sementara di dalam folder project, bukan `/tmp` Termux.
- Sebelum `gh secret set`, verifikasi konteks: `gh repo view` → `FDzaki-dev/jotter` (Batch34: secret repo ini tertimpa milik proyek lain karena salah folder).
- Ambil ID run CI via `gh run list --json databaseId,conclusion -q '...'` (kolom ID tabel terpotong di Termux).
- Insiden ZIP Batch4 (dotfile terhapus) → lihat aturan packaging di bagian 1.
- Signature APK Kotlin awal ≠ APK Flutter lama (Batch6): biaya migrasi sekali, ditutup; sinyal bahaya = update Kotlin→Kotlin minta uninstall.

## 7. RIWAYAT TERBARU (ringkas; detail penuh di arsip)
- **v2_Batch63** (2026-12-20): rapikan repo — README profesional (badge CI/rilis, fitur, build, struktur), dokumen dipindah ke `docs/` (`MAIN_GOALS.md`, `FILE_MANIFEST.txt`, `archive/AUDIT_ISSUES.md`), `.editorconfig`, template issue/PR. 0 file kode.
- **v2_Batch62** (2026-12-20): restrukturisasi PROJECT_STATE (docs-only), arsip verbatim ke `docs/archive/`, update CHANGELOG, `AUDIT_ISSUES.md` (pointer arsip), `FILE_MANIFEST.txt`.
- **v2_Batch61** (09-18): ikon Petak/Petak Besar dibetulkan; koreksi temuan Batch58 ("4 salinan identik" tidak akurat → 2 grup: `OpaqueCardBase`≡`JotterSurface`; 3 salinan 0xFF242426 → `OpaqueSurfaceContainer`). 5 file kode.
- **v2_Batch60** (09-16): REVERT DARURAT transisi ke None+None; Batch59 salah menganggap `ExitTransition.None` = hilang seketika (overlap 100%). Dikonfirmasi user OK di Batch61.
- **v2_Batch59** (09-14): fade 150ms (regresi, di-revert Batch60). **v2_Batch58**: dialog updater + 4 dialog Settings opaque; transisi dimatikan (ghosting terkonfirmasi video). **v2_Batch57**: sheet Tampilan/Urutkan opaque. **v2_Batch56**: kartu opaque + kontras teks (akar: `surface` alpha 12%). **v2_Batch55**: Petak 3 kolom/Petak Besar 2, kartu grid minimalis, enum `CardDensity` 4 nilai. **v2_Batch54**: tanggal kartu, 4 mode tampilan, checklist tuntas.
- Batch53: `surfaceContainer*` override (bottom nav tembus gradient). Batch52: `fillMaxSize` Home/Filtered. Batch51: 3 tema gradasi + `ThemeManager`.

## 8. INDEKS BATCH LAMA (1 baris; detail → `docs/archive/PROJECT_STATE_v2_Batch1-61.md`)
- B50 ikon launcher final (vector, safe-zone terverifikasi) + tombol fingerprint LockScreen · B49 ikon v1 · B48 kalender pad 7 + "Hari Ini", viewMode persist, sort-sheet centang+snackbar · B47 sinkron MAIN_GOALS · B46 konfirmasi aksi konsekuensial (Settings) · B45 Settings `verticalScroll` · B44 pesan restore arahkan ke SAF (auto-detect gagal di XOS) · B43 pin `androidx.fragment` (crash requestCode) · B42 SAF restore manual · B41 dialog restore otomatis di Home · B40 UI backup/restore Settings · B39 `findLatestBackup`/`restore` · B38 `BackupManager` (export, locked-note placeholder) · B37 dialog update: komparasi build + "Yang baru" · B36 pin slice 1/3 + DB v2 · B35 fix keystore base64 (CI hijau) · B34 insiden secret tertimpa · B33 AUDIT_ISSUES diarsipkan · B32 merge riset kompetitor ke MAIN_GOALS · B31 Versioning Lock · B30 crash log field `Version` · B29 reminder sheet scroll · B28 shortcut rilis GitHub · B27 label aksesibilitas swatch (backlog polish CLOSED) · B26 footer Settings · B25 aksen kartu · B24 spacing kartu · B23 typography · B22 contentDescription color-picker · B21 checklist feedback · B20 swipe hint · B19 nama APK unik per rilis · B18 body rilis informatif · B17 reminder badge · B16 keputusan nonaktifkan PIN dgn note terkunci · B15 feedback reminder/lock · B14 gerbang kunci terkonfirmasi device · **B13 FIX KRITIS: note terkunci bisa dibuka tanpa PIN** · B12 action feedback (Snackbar+Urungkan) · B11 audit UX Kotlin · B10 UI updater · B9 logic downloader · B8 infra updater · B7 dirty-state editor · B6 anomali signature Flutter→Kotlin ditutup · **B5 build sukses pertama + jalan di device (fase MAINTENANCE)** · B4 R8 `-dontwarn` Tink · B3 fix compile (`@OptIn`, `items` import) · B2 Room 2.7.0 (KSP2) + artifact log gagal · **B1 rewrite total Flutter → Native Kotlin** (alasan: preferensi permanen user "WAJIB Native Kotlin + Compose, anti-hybrid"; Flutter v1_Batch1–21 dihentikan).
