# Project State & Session Memory — Slauncher

## Status Saat Ini
- **Fase Aktif:** Fase 0 — Scaffold selesai + push pertama selesai, CI pertama sedang jalan, Fase 1 belum dimulai
- **Versi Terakhir:** v1.0.0 (versionCode: 1) — scaffold saja, belum ada fitur launcher
- **Status CI Terakhir:** Run 46574939923 (Build Android APK, push 2575272ca7b3) SUCCESS ~11:24 WIB, durasi ~5 menit, semua step sukses termasuk Decode release keystore + Build signed release APK. Artifact `app-release-2575272ca7b35d0f3525dba295d43c17f903e46d` ter-upload di halaman run. Release-notes + Publish steps skipped (bukan commit Release vX.Y.Z — benar).
- **Repo GitHub:** https://github.com/arbdevai/slauncher (public, main, head 2575272ca7b35d0f3525dba295d43c17f903e46d, 25 files). Push via PAT git-data helper ~/workspace/custom-connectors/custom.github-pat/bin/github_pat_slauncher.py (MCP create_repository 403 "Resource not accessible by integration"; PAT POST /user/repos berhasil; repo kosong tidak bisa terima blob via git-data API — commit awal README dibuat via MCP create_or_update_file dulu, commit 4f41d9a6).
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

## Catatan Bug Terselesaikan & Workaround
- Belum ada catatan bug.

## Pola Kegagalan CI (CI Failure Patterns)
- **Backdrop 2.0.0/2.0.1 butuh compileSdk 37** — Run 46576458545 (commit ab086e20) gagal di `:app:checkReleaseAarMetadata`: `Dependency 'io.github.kyant0:backdrop-android:2.0.0' requires libraries and applications that depend on it to compile against version 37 or later`. Terverifikasi dari aar-metadata.properties: 2.0.0-rc01/2.0.0/2.0.1 minCompileSdk=37, sedangkan 2.0.0-alpha03 minCompileSdk=36. Perbaikan: pin Backdrop ke 2.0.0-alpha03. JANGAN naikkan ke 2.0.0+ tanpa menaikkan compileSdk ke 37 + AGP ke versi yang mendukung 37.

## Tugas Aktif Selanjutnya (Next Actions)
1. Buat repo GitHub arbdevai/slauncher + setup keystore/secrets (butuh persetujuan push user).
2. Fase 1: AppList repository via LauncherApps + Home screen + Drawer + Search (vertical slice pertama).
3. Fase 1: IconEngine normalisasi squircle + cache disk.
4. Fase 1: Widget host dasar.
5. Jalankan `python3 ~/workspace/custom-skills/android-compose-builder/scripts/verify_kotlin_syntax.py .` sebelum push apa pun.
