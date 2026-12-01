# Project State & Session Memory — Slauncher

## Status Saat Ini
- **Fase Aktif:** Fase 1 — data layer + IconEngine selesai dan ter-push; UI + widget host sedang dikerjakan (2 agen paralel)
- **Versi Terakhir:** v1.0.0 (versionCode: 10000)
- **Status CI Terakhir:** Run 46576877876 (Build Android APK, push aa602530) in_progress — step "Build signed release APK" sedang jalan. Run sebelumnya 46576458545 FAILED (Backdrop 2.0.0 butuh compileSdk 37, lihat Pola Kegagalan CI).
- **Repo GitHub:** https://github.com/arbdevai/slauncher (public, main, head aa602530c3960d51cbff11da6e1bdf4fec29f51a).
- **Keystore/Secrets:** Release keystore di keystore/slauncher-release.keystore (gitignored), kredensial di ~/.slauncher-release-signing.env (600, jangan hilang). 4 secrets (KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD) sudah di-set via PAT + sealed-box. keytool dari Temurin JRE 17 tarball via curl+proxy (/tmp/jre17) karena apt-get di VM ini hang (apt tidak pakai proxy).

## Keputusan Terkunci (2026-12-01)
- Nama Slauncher, package com.arbdevai.slauncher, minSdk 30 / targetSdk 36 / compileSdk 36, buildTools 36.0.0, APK universal.
- Native Kotlin + Compose, Rust opsional nanti, Go ditolak.
- Liquid Glass engine: Kyant0 Backdrop 2.0.0 (rencana Fase 2, belum ditambahkan ke build.gradle).
- Ikon: Glass squircle seragam via satu IconEngine.
- Manifest: MainActivity sudah HOME + LAUNCHER, permission QUERY_ALL_PACKAGES ditambahkan.
- MVP inti: home + drawer + search + widget host + IconEngine + settings dasar.

## Fitur yang Selesai Tuntas (Vertical Slices)
- [x] Scaffold via init_compose_project.py (Slauncher / com.arbdevai.slauncher)
- [x] minSdk 26 -> 30, buildTools 36.0.0, APK universal
- [x] Manifest HOME launcher + QUERY_ALL_PACKAGES
- [x] docs/PRD.md ditulis ulang sesuai keputusan 2026-12-01
- [x] docs/STATE.md ini
- [x] Verifikasi sintaks: verify_kotlin_syntax.py 0 hard error (2 file Kotlin, 8 XML)
- [x] Repo GitHub arbdevai/slauncher dibuat + push pertama (commit 2575272ca7b3, CI 46574939923 SUCCESS)
- [x] Release keystore + 4 GitHub secrets (KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD)
- [x] Build config produksi: versionCode 10000, Hilt 2.52 + KSP 2.2.20-2.0.4 + Room 2.6.1 + Backdrop 2.0.0-alpha03, workflow rename APK ke Slauncher-<abi>-v<version>.apk (commit ab086e20)
- [x] Fase 1 data layer: AppRepository via LauncherApps, fuzzy search, DataStore settings, Hilt modules (commit aa602530)
- [x] Fase 1 IconEngine: glass squircle seragam, icon pack (ADW), disk cache 64 MB, AppIcon composable (commit aa602530)

## Catatan Bug Terselesaikan & Workaround
- Belum ada catatan bug.

## Pola Kegagalan CI (CI Failure Patterns)
- **Backdrop 2.0.0/2.0.1 butuh compileSdk 37** — Run 46576458545 (commit ab086e20) gagal di `:app:checkReleaseAarMetadata`: `Dependency 'io.github.kyant0:backdrop-android:2.0.0' requires libraries and applications that depend on it to compile against version 37 or later`. Terverifikasi dari aar-metadata.properties: 2.0.0-rc01/2.0.0/2.0.1 minCompileSdk=37, sedangkan 2.0.0-alpha03 minCompileSdk=36. Perbaikan: pin Backdrop ke 2.0.0-alpha03. JANGAN naikkan ke 2.0.0+ tanpa menaikkan compileSdk ke 37 + AGP ke versi yang mendukung 37.
- **Kotlin compile errors Wave 1** — Run 46576877876 (commit aa602530) gagal di `:app:compileReleaseKotlin`: (a) `androidx.compose.ui.graphics.Path` tidak bisa dipakai di `android.graphics.Canvas` — IconEngineImpl memakai `SquircleShape.createSquirclePath` (Compose Path); perbaikan: tambah `SquircleShape.createAndroidSquirclePath()` (android.graphics.Path, matematika sudut sama). (b) Literal hex `0xFF1E1E1E` melebihi Int — pakai `val PLATE_COLOR: Int = 0xFF1E1E1E.toInt()` (bukan `const val`). (c) `ShortcutQuery` adalah nested class `LauncherApps.ShortcutQuery` — import `android.content.pm.LauncherApps.ShortcutQuery`, bukan `android.content.pm.ShortcutQuery`.
- **Validator false positive nama class di KDoc** — `verify_kotlin_syntax.py` menandai nama class yang disebut di komentar KDoc sebagai referensi tanpa import (misal `MainActivity` di contoh `ComponentInfo{...}`, `SettingsRepository` di KDoc Theme.kt). Perbaikan: tulis ulang contoh/komentar tanpa nama class yang ada di package yang sama. JANGAN pakai `// @validator-ignore` untuk ini.

## Tugas Aktif Selanjutnya (Next Actions)
1. Tunggu CI run 46576877876 (commit aa602530) — bila gagal, baca log dan perbaiki via CI failure loop.
2. Fase 1: UI (Home/Drawer/Search/Settings + ViewModels + MainActivity + tema) dan widget host (AppWidgetHost + placement DataStore) — sedang dikerjakan 2 agen.
3. Fase 2: Liquid Glass (Backdrop 2.0.0-alpha03, API terverifikasi di ~/workspace/slauncher-backdrop-api/) + token GlassDock/GlassSheet/GlassSearchBar/GlassFolder + fallback per SDK.
4. Fase 3: Folder, gesture, hide app, icon pack picker, backup/restore JSON.
5. Fase 4: Performance pass + R8 evaluasi + smoke test, lalu commit `Release v1.0.0` dan pantau CI rilis.
6. Jalankan `python3 ~/workspace/custom-skills/android-compose-builder/scripts/verify_kotlin_syntax.py .` sebelum push apa pun.
