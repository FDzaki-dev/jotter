<div align="center">

# Jotter

**Catatan Android yang 100% offline.** Tanpa akun, tanpa cloud.

[![Build and Release APK](https://github.com/FDzaki-dev/jotter/actions/workflows/release.yml/badge.svg)](https://github.com/FDzaki-dev/jotter/actions/workflows/release.yml)
[![Android CI Gate](https://github.com/FDzaki-dev/jotter/actions/workflows/android-ci.yml/badge.svg)](https://github.com/FDzaki-dev/jotter/actions/workflows/android-ci.yml)
[![Latest release](https://img.shields.io/github/v/release/FDzaki-dev/jotter?label=release)](https://github.com/FDzaki-dev/jotter/releases/latest)
![Platform](https://img.shields.io/badge/Android-12%2B%20(API%2031)-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.20-7F52FF)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)

[**Unduh APK**](https://github.com/FDzaki-dev/jotter/releases/latest) · [Lapor bug](https://github.com/FDzaki-dev/jotter/issues/new?template=bug_report.md) · [Usul fitur](https://github.com/FDzaki-dev/jotter/issues/new?template=feature_request.md) · [Changelog](CHANGELOG.md)

</div>

## Pintasan

| Pengguna | Pengembang |
|---|---|
| [Rilis terbaru](https://github.com/FDzaki-dev/jotter/releases/latest) | [Android CI Gate](https://github.com/FDzaki-dev/jotter/actions/workflows/android-ci.yml) |
| [Semua rilis](https://github.com/FDzaki-dev/jotter/releases) | [Build dan rilis](https://github.com/FDzaki-dev/jotter/actions/workflows/release.yml) |
| [Daftar isu](https://github.com/FDzaki-dev/jotter/issues) | [Status fitur](docs/MAIN_GOALS.md) |
| [Kebijakan keamanan](SECURITY.md) | [Panduan kontribusi](CONTRIBUTING.md) |

## Instalasi

Unduh APK dari [Releases](https://github.com/FDzaki-dev/jotter/releases/latest). Bila ragu, pilih `arm64-v8a`. Butuh Android 12 atau lebih baru.

## Fitur

<details open>
<summary><b>Menulis</b></summary>

- Catatan teks dan checklist (mode lihat dan sunting, seret untuk mengurutkan)
- Warna, label, pencarian, empat mode tampilan dan pengurutan
- Panduan penggunaan di dalam app: Pengaturan > Panduan

</details>

<details>
<summary><b>Pengingat dan akses cepat</b></summary>

- Kalender, pengingat sekali atau berulang, pin ke status bar
- Widget layar utama, pintasan ikon app, terima teks dari menu Bagikan

</details>

<details>
<summary><b>Privasi dan data</b></summary>

- Kunci PIN atau biometrik, kunci per catatan
- Arsip dan Sampah dengan Urungkan
- Backup lokal (manual dan mingguan), impor Google Keep, ColorNote, teks; ekspor Markdown dan teks

</details>

## Untuk pengembang

<details>
<summary><b>Build</b></summary>

Push ke `main` membangun, menandatangani, dan menerbitkan APK lewat GitHub Actions. Build manual butuh JDK 17, Android SDK, dan Gradle 8.14 (tanpa wrapper):

```bash
gradle :app:assembleRelease
```

</details>

<details>
<summary><b>Kualitas</b></summary>

CI menjalankan build debug dan release, Android Lint, tes unit, ArchUnit, detekt, SpotBugs, dan pemeriksaan invarian repo.

</details>

<details>
<summary><b>Teknologi dan struktur</b></summary>

Kotlin 2.2.20, Jetpack Compose (Material 3), Navigation Compose, Room 2.8.5, WorkManager, AGP 8.13.2, minSdk 31, targetSdk 35.

```
app/         modul aplikasi (com.jotter.notes)
config/      aturan detekt dan SpotBugs
docs/        dokumentasi dan arsip
.github/     workflow, skrip CI, template
```

</details>

Indeks dokumen: [docs/README.md](docs/README.md)
