# CHANGELOG

## [v2_Batch161] - 2026-12-23
### Fixed
- Catatan yang dipulihkan dari Arsip/Sampah kembali ke posisi semula, tidak melompat ke paling atas

## [v2_Batch160] - 2026-12-23
### Changed
- Checklist lebih hemat saat digambar ulang

## [v2_Batch159] - 2026-12-23
### Changed
- Papan PIN lebih hemat saat digambar ulang

## [v2_Batch158] - 2026-12-23
### Changed
- Daftar catatan dan pemilih tanggal lebih hemat saat digambar ulang

## [v2_Batch157] - 2026-12-23
### Changed
- Latar layar dan layar Tampilan berhenti mengamati tema saat aplikasi tidak terlihat

## [v2_Batch156] - 2026-12-23
### Changed
- Navigasi, Arsip, dan Sampah berhenti mengamati data saat aplikasi tidak terlihat

## [v2_Batch155] - 2026-12-23
### Changed
- Tema dan Kalender lebih hemat saat digambar ulang atau tidak terlihat

## [v2_Batch154] - 2026-12-23
### Changed
- Beranda dan Pengaturan berhenti mengamati data saat aplikasi tidak terlihat
### Fixed
- Temuan detekt dan lint dari run 86

## [v2_Batch153] - 2026-12-23
### Changed
- Jarak antar tombol, menu, chip, dan isi dialog dibuat lebih lega
- Nama artifact CI menjadi `JTR_batch<B>_run<N>`

## [v2_Batch152] - 2026-12-23
### Changed
- Seluruh tampilan diperkecil 10%, dan pembesaran font sistem dibatasi 1,15x di dalam app

## [v2_Batch151] - 2026-12-22
### Changed
- Pengingat bisa dipasang langsung dari Kalender tanpa menulis catatan
### Fixed
- Pengingat pada catatan kosong tidak lagi hilang

## [v2_Batch150] - 2026-12-22
### Changed
- Pemilih tanggal dan jam baru bergaya relief
- Kolom label, bar atas Panduan dan PIN, dialog hapus permanen, dan latar menu mengikuti tema

## [v2_Batch149] - 2026-12-22
### Added
- Tema Midnight Regatta

## [v2_Batch148] - 2026-12-22
### Changed
- Pemilih tema pindah ke layar Tampilan tersendiri yang lebih lega

## [v2_Batch147] - 2026-12-22
### Added
- Tema Burgundy: anggur tua dan emas, huruf serif, bingkai ganda, garis ornamen

## [v2_Batch146] - 2026-12-22
### Changed
- Dialog pembaruan dirapikan: kartu versi, catatan rilis bersih, bar unduhan
- Kolom teks editor dan checklist serta pilihan Teks/Checklist bergaya relief

## [v2_Batch145] - 2026-12-22
### Changed
- Geser kartu dihapus; tahan kartu untuk memilih lalu Arsip, Hapus, Warna, Pengingat, atau Lainnya

## [v2_Batch144] - 2026-12-22
### Fixed
- Menu editor kini selalu dua baris rapi

## [v2_Batch143] - 2026-12-22
### Fixed
- Judul editor tidak lagi pecah per huruf
- Tombol cek pembaruan tidak lagi terpotong
- Judul layar dan label tab menyesuaikan ukuran agar tidak turun baris

## [v2_Batch142] - 2026-12-22
### Changed
- Dialog di Beranda, Pengaturan, checklist, dan pembaruan bergaya relief

## [v2_Batch141] - 2026-12-22
### Changed
- Saklar, baris menu, kolom cari, dan notifikasi Pengaturan bergaya relief
### Fixed
- Efek cekung pada baris pengingat Kalender kini terlihat

## [v2_Batch140] - 2026-12-22
### Changed
- Chip, menu editor, tombol "Hari Ini", dan tombol Urungkan bergaya relief

## [v2_Batch139] - 2026-12-22
### Changed
- Tombol di checklist, Sampah/Arsip, layar kunci, panduan, dan menu item checklist bergaya relief

## [v2_Batch138] - 2026-12-22
### Changed
- Tombol di Beranda, editor, Pengaturan, dan dialog pembaruan bergaya relief dengan efek tekan instan

## [v2_Batch137] - 2026-12-22
### Changed
- Efek riak dan regang gulir bawaan dimatikan di seluruh app
- Panduan dan Kalender bergaya relief

## [v2_Batch136] - 2026-12-22
### Fixed
- Efek tekan langsung muncul saat disentuh, tidak perlu ditahan
### Changed
- Tombol PIN, header, dan panel bawah bergaya relief

## [v2_Batch135] - 2026-12-22
### Added
- Mesin relief 3D (timbul/cekung) bersama untuk semua tema
### Changed
- Kartu catatan, ubin Pengaturan, dan bar tab bergaya timbul/cekung
- Latar tema AMOLED menjadi abu-biru sangat gelap agar kedalaman terlihat

## [v2_Batch134] - 2026-12-22
### Changed
- Repository dirapikan: README baru dengan pintasan, panduan kontribusi, kebijakan keamanan, indeks dokumentasi, riwayat lama diarsipkan
- Ringkasan CI dan rilis lebih pendek dan bisa diciutkan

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

Riwayat lebih lama: [`docs/archive/CHANGELOG_sampai_Batch119.md`](docs/archive/CHANGELOG_sampai_Batch119.md).
