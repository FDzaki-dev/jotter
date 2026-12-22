# PLANNING — Jotter (disusun v2_Batch78, 2026-12-20)

Status dasar (terverifikasi): Batch77 → run13 = PASS (build debug+release, lint error=0 warning=0, guard 8/8). Tahap dependensi 1–4b selesai & terverifikasi CI. Belum ada konfirmasi DEVICE untuk Batch61 dan Batch70–77.
Aturan: ZIP docs-only DILARANG (tiap ZIP wajib memuat perubahan kode). Satu tahap per batch, verifikasi lewat run CI berikutnya. Urutan di bawah = USULAN; user yang memilih (AI tidak boleh mengasumsikan).

## Wishlist bertahap (permintaan user, dari gambar "Fitur Premium", Batch130)
Satu tahap per batch, mulai hanya atas instruksi user. Jotter belum punya fitur di bawah ini.

| Tahap | Fitur | Isi | Perlu diputuskan / risiko |
|---|---|---|---|
| W1 (Batch130, menunggu CI) | Mekanisme checklist | Mode lihat/sunting seperti video | — |
| W2 | Format teks | Tebal, miring, garis bawah, coret; lalu H1, H2, tautan, stabilo | Format penyimpanan (markup di `content`); ekspor/pencarian ikut terdampak |
| W3 | Folder | Buat/warnai folder, jumlah isi, pindahkan catatan | Kolom/tabel DB + migrasi + format backup |
| W4 | Ikon | Stiker (bintang, hati, kue) pada tanggal kalender | Kolom DB + migrasi; aset gambar sendiri |
| W5 | Tata bahasa & ejaan | Periksa dan perbaiki ejaan | Pemeriksa ejaan sistem (offline, terbatas) atau layanan daring |
| W6 | Asisten penulisan AI | Sunting, tulis ulang, ubah gaya | Butuh internet, kunci API (dilarang hardcode), biaya, kebijakan privasi |
| W7 | Buat item checklist dari tujuan (AI) | Hasil ditinjau lalu disunting | Bergantung pada W6 |

## Fase 0 — Verifikasi (tanpa kode, prioritas pertama)
| # | Tugas | Pelaksana | Kriteria selesai |
|---|---|---|---|
| 0a | Buka halaman run13 di GitHub → Annotations | User | 0 warning "Node.js 20" / "setup-java v4" (jika `gradle` masih disebut → Batch: setup-gradle v5→v6, terima Gradle ToU) |
| 0b | Install APK terbaru DI ATAS versi lama (tanpa uninstall) | User | PIN lama valid, sidik jari OK, note terkunci minta verifikasi, tidak minta uninstall |
| 0c | Cek visual NavHost: pindah tab Kalender/Catatan/Pengaturan | User | tidak ada ghosting (invarian transisi None/None) |
| 0d | Backup → Pulihkan manual (SAF) + dialog konfirmasi; scroll Settings; sheet reminder bisa di-scroll | User | semua OK (menutup pending #1/#4) |

## Fase 1 — Perbaikan fungsional tanpa keputusan UX (usulan paling bernilai)
- **1a. [BUILD VERIFIED run14 (Batch79) — menunggu tes reboot device] BootReceiver reschedule reminder** (pending #3, GAP nyata): `BootReceiver.kt` kosong → alarm reminder hilang setelah reboot sampai app dibuka. Rencana: pada `ACTION_BOOT_COMPLETED` baca note ber-`reminderAt` > sekarang dari Room (di `goAsync()` + `Dispatchers.IO`), panggil `ReminderScheduler` ulang. File: `BootReceiver.kt` (+ mungkin 1 query di `NoteDao` = Protected, alasan 1 baris). Risiko: sedang (DB di luar Activity; note terkunci tetap notifikasi generik). Verifikasi: CI + device (reboot).
- **1b. Perbarui MAIN_GOALS.md** (terakhir Batch61): sinkronkan status ✅/🔧 dengan hasil verifikasi Fase 0. Docs-only.

## Fase 2 — Dependensi lanjutan (tiap butir = 1 batch, `app/build.gradle.kts` saja)
Sumber target: lint hint run13.
| Tahap | Perubahan | Risiko | Gerbang |
|---|---|---|---|
| 2a [VERIFIED run15, Batch81] | Room 2.8.3 → 2.8.5 (runtime+ktx+compiler harus sama) | Rendah (patch) | CI |
| 2b [VERIFIED run16, Batch82] | work-runtime-ktx 2.11.0 → 2.12.0, okio 3.16.0 → 3.18.2 | Rendah | CI |
| 2c [SEBAGIAN VERIFIED run17 Batch83 + gesture back OK di device] | activity-compose 1.11.0 → 1.13.1 (SELESAI kode). core-ktx 1.17.0 → 1.20.0 DITAHAN: core ≥1.18 butuh compileSdk 36.1 (perlu keputusan compileSdk/AGP terpisah) | Sedang | CI + cek back gesture di device |
| 2d [SEBAGIAN v2_Batch84, menunggu run CI] | lifecycle-runtime-ktx & viewmodel-compose 2.9.4 → 2.10.0 (SELESAI kode). 2.11.x DITAHAN: Compose compileSdk 37 + AGP ≥ 9.2.0 | Sedang | CI + device ringan |
| 2e | navigation-compose 2.8.5 → 2.10.x | **TINGGI**: invarian NavHost None/None (PROJECT_STATE §3 poin 3) | CI + WAJIB cek visual ghosting di device |
| 2f | Compose BOM 2025.06.00 → terbaru (hanya bila perlu) | Sedang | CI + device |
| — | OkHttp 5.x (mayor) tetap DITUNDA; `androidx.fragment` tetap pin 1.9.2 | — | hanya bila user minta |

## Blocker bersama (butuh keputusan user)
core-ktx ≥ 1.18 (compileSdk 36.1) dan lifecycle 2.11.x (Compose compileSdk 37, AGP ≥ 9.2.0) tertahan di versi compileSdk/AGP. Opsi: (a) tetap di versi sekarang (stabil); (b) satu batch khusus upgrade AGP 9.x + compileSdk (RISIKO tinggi: AGP mayor, KSP/Kotlin plugin, build script) — hanya bila user minta.

## Fase 3 — Platform
- **3a. targetSdk 35 → 36** (Android 16): perilaku runtime berubah (mis. predictive back default → cek `BackHandler`/NavHost, penegakan edge-to-edge/insets, batasan job/alarm). Wajib Fase 0b/0c lebih dulu; lalu verifikasi device (back gesture, reminder exact alarm, updater install). Menghilangkan hint `OldTargetApi`.
- **3b. Baseline Profile + R8 check** (pedoman RELEASE): tambah hanya bila user minta (menyentuh struktur modul).

## Fase 4 — Fitur (MENUNGGU KEPUTUSAN USER)
- **4a. Pin ke status bar Slice 2/3 + 3/3** — keputusan user: long-press DAN ikon; note terkunci = generik. Batch85: Slice 2/3 + ikon editor (NOT_VERIFIED); sisa long-press kartu + re-post saat boot. Rancangan awal: channel `jotter_pinned`, `PinnedNotificationManager`, `UnpinActionReceiver` (daftar di Manifest — Protected), re-post saat boot (bisa digabung dengan 1a).
- **4b. Kandidat riset** (bukan goal sampai diminta): label/tag, backup note terkunci terenkripsi, readability `Color.Gray` (Arsip/Sampah/Kalender), transisi slide, lisensi (LICENSE), screenshot README.
- **4c. Migrasi `EncryptedSharedPreferences` (deprecated)**: RISIKO TINGGI (PIN lama hilang tanpa migrasi data). Hanya bila user minta; butuh desain migrasi + tes device.

## Fase 5 — CI & dokumen (opsional)
- [SELESAI v2_Batch79, menunggu run CI] `release.yml` (Protected) sebelumnya memakai action v4 → warning Node 20 tetap muncul di workflow rilis. Perlu izin user untuk menaikkan. Catatan: `release.yml` jalan di SETIAP push `main` (termasuk batch docs-only) — itu perilaku yang sudah ada.
- `CHANGELOG.md` backfill Batch4–23 & 26–52 hanya bila diminta.

## Urutan usulan
0a–0d → 1a → 2a → 2b → 2c → 2d → 3a → 2e (setelah 3a stabil) → keputusan Fase 4.
Alasan: tutup utang verifikasi dulu, perbaiki gap reminder, lalu dependensi risiko rendah→tinggi, targetSdk sebelum navigation karena keduanya menyentuh back/transisi dan sebaiknya diverifikasi terpisah.

## Keputusan yang dibutuhkan dari user
1. Lanjut 1a (BootReceiver) sebagai batch berikutnya? 2. Naikkan `release.yml` ke action Node 24? 3. UX pin status bar (long-press / ikon)? 4. Izin menyentuh `NoteDao`/Manifest bila 1a/4a membutuhkannya.
