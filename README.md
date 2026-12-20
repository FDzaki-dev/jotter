# Jotter

[![Build and Release APK](https://github.com/FDzaki-dev/jotter/actions/workflows/release.yml/badge.svg)](https://github.com/FDzaki-dev/jotter/actions/workflows/release.yml)
[![Android CI Gate](https://github.com/FDzaki-dev/jotter/actions/workflows/android-ci.yml/badge.svg)](https://github.com/FDzaki-dev/jotter/actions/workflows/android-ci.yml)
[![Latest release](https://img.shields.io/github/v/release/FDzaki-dev/jotter?label=release)](https://github.com/FDzaki-dev/jotter/releases/latest)
![Platform](https://img.shields.io/badge/Android-12%2B%20(API%2031)-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.20-7F52FF)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4)

Aplikasi catatan Android **100% offline**, ditulis native dengan Kotlin dan Jetpack Compose. Tampilan bergaya iOS, mode gelap, tanpa akun dan tanpa cloud.

## Fitur

- **Catatan teks dan checklist** dengan 9 warna kategori
- **Kalender dan pengingat** per catatan
- **Kunci catatan** dengan PIN atau biometrik
- **Arsip dan sampah**, swipe untuk arsip atau hapus, dengan Urungkan
- **4 mode tampilan** (Daftar, Detail, Petak, Petak Besar), pencarian, dan 4 mode pengurutan
- **Tema**: AMOLED dan tiga tema gradasi (Aurora, Senja, Samudra)
- **Backup dan restore lokal** (JSON) dengan pemulihan manual lewat file picker
- **Pembaruan dalam aplikasi** dari GitHub Releases
- **Crash logger** lokal (`Documents/Jotter/logs/`)

Status verifikasi tiap fitur ada di [`docs/MAIN_GOALS.md`](docs/MAIN_GOALS.md).

## Instalasi

Unduh APK dari halaman [Releases](https://github.com/FDzaki-dev/jotter/releases/latest). Bila ragu, pilih `arm64-v8a` (mayoritas HP 64-bit modern). Persyaratan: Android 12 atau lebih baru.

## Build

Build resmi berjalan otomatis lewat GitHub Actions: push ke `main` membangun, menandatangani, dan menerbitkan APK sebagai GitHub Release.

`Android CI Gate` memvalidasi hasil kompilasi (debug dan release, termasuk R8) di setiap PR dan push ke `main`, secara paralel dengan analisis lint dan pemeriksaan invarian repo.

Build manual membutuhkan JDK 17, Android SDK, dan Gradle 8.14 (proyek ini tidak menyertakan Gradle wrapper):

```bash
gradle :app:assembleRelease
```

APK per arsitektur ada di `app/build/outputs/apk/release/`. Tanpa `key.properties`, build release ditandatangani dengan kunci debug. Versi build lokal bernama `2.0.0-dev`; versi rilis (`2.0.0-buildN`) diberikan oleh CI.

## Teknologi

| Area | Pilihan |
|---|---|
| Bahasa / UI | Kotlin 2.2.20, Jetpack Compose (BOM 2025.06.00), Material 3 |
| Navigasi | Navigation Compose |
| Penyimpanan | Room 2.7.0 (KSP) |
| Keamanan | EncryptedSharedPreferences, BiometricPrompt |
| Jaringan | OkHttp, Okio (pembaruan aplikasi) |
| Build | AGP 8.11.1, minSdk 31, targetSdk 35, R8 aktif |

## Struktur repositori

```
app/                  modul aplikasi (com.jotter.notes)
.github/workflows/    release.yml (build + rilis), android-ci.yml (gerbang validasi)
.github/scripts/      logika gerbang CI
docs/                 dokumentasi proyek
  MAIN_GOALS.md       status fitur dan target
  archive/            riwayat lama (read-only)
PROJECT_STATE.md      status teknis, aturan, dan antrean kerja
CHANGELOG.md          riwayat perubahan per batch
```

## Dokumentasi

- [`PROJECT_STATE.md`](PROJECT_STATE.md): arsitektur, aturan proyek, dan pending queue
- [`docs/MAIN_GOALS.md`](docs/MAIN_GOALS.md): status fitur
- [`CHANGELOG.md`](CHANGELOG.md): riwayat perubahan
- [`docs/archive/`](docs/archive/): riwayat lengkap batch lama dan audit era Flutter

## Keamanan

`release.keystore` dan `key.properties` tidak pernah di-commit (lihat `.gitignore`). CI membaca kredensial penandatanganan dari GitHub Secrets.
