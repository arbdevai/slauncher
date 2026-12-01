# Project State & Session Memory — Slauncher

## Status Saat Ini
- **Fase Aktif:** Fase 0 — Scaffold selesai, Fase 1 belum dimulai
- **Versi Terakhir:** v1.0.0 (versionCode: 1) — scaffold saja, belum ada fitur launcher
- **Status CI Terakhir:** Belum pernah di-push / belum ada run CI
- **Repo GitHub:** Belum dibuat. Lokal di ~/workspace/repos/arbdevai/slauncher, belum git init. Push pertama butuh persetujuan user sekali (aturan Muse).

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

## Tugas Aktif Selanjutnya (Next Actions)
1. Buat repo GitHub arbdevai/slauncher + setup keystore/secrets (butuh persetujuan push user).
2. Fase 1: AppList repository via LauncherApps + Home screen + Drawer + Search (vertical slice pertama).
3. Fase 1: IconEngine normalisasi squircle + cache disk.
4. Fase 1: Widget host dasar.
5. Jalankan `python3 ~/workspace/custom-skills/android-compose-builder/scripts/verify_kotlin_syntax.py .` sebelum push apa pun.
