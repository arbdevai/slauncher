# Project State & Session Memory — Slauncher

## Status Saat Ini
- **Fase Aktif:** Fase 1 SELESAI; Fase 2 Liquid Glass SELESAI (kode, belum push — pantau CI run baru sampai hijau)
- **Versi Terakhir:** v1.0.0 (versionCode: 10000)
- **Status CI Terakhir:** Run 46579721961 (commit 7f70809f) attempt 1 FAILED resolusi plugin Hilt 2.53.1 (transient — attempt 2 lolos), attempt 2 FAILED di `:app:hiltJavaCompileRelease` — Dagger/DependencyCycle dari `provideSettingsRepository` (lihat Pola Kegagalan CI). Perbaikan sudah diterapkan, push berikutnya memuatnya.
- **Repo GitHub:** https://github.com/arbdevai/slauncher (public, main, head 42b6d196e2019cd5c1e2536d132585f744fb7369).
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
- [x] Fase 1 UI: MainActivity + NavHost (home/drawer/search/settings), tema OLED gelap + terang netral, Home (grid + dock + skeleton), Drawer, Search + shortcut, Settings (grid/tema/glass/hemat/icon pack picker) (commit 42b6d196)
- [x] Fase 1 widget host: AppWidgetHost (id 1024), tambah/hapus/resize dasar, placement DataStore, WidgetArea di Home (commit 42b6d196)
- [x] Fase 2 Liquid Glass: token GlassDock/GlassSheet/GlassSearchBar/GlassFolder di ui/theme/Glass.kt (Backdrop 2.0.0-alpha03, lens AGSL + blur), GlassSurface generik, CompositionLocal mode + backdrop sekali di MainActivity, wallpaper sistem via WallpaperManager di Home + Search (fallback solid bila tidak ada), fallback satu titik GlassCapabilities.resolveGlassMode (API 33+ refraksi, 31-32 blur, 30 solid; solid juga bila glassEnabled false / powerSaver / low-RAM <= 4 GB), DockBar -> GlassDock, SearchScreen -> GlassSearchBar, menu long-press -> permukaan frosted (containerColor + border kaca)
- [x] Helper push PAT diperbaiki: tree dibuat bottom-up + PATCH ref retry (lihat Pola Kegagalan Push)

## Catatan Bug Terselesaikan & Workaround
- **Menu long-press tidak bisa refraksi penuh (Fase 2)** — DropdownMenu tampil di jendela popup terpisah; koordinat lapisan backdrop tidak memetakan antar-jendela, jadi menunya memakai permukaan frosted translusen (alpha 0.88) dari token yang sama, bukan drawBackdrop. Bukan bug; bila suatu saat menu diganti overlay di dalam layout utama, baru bisa memakai GlassSurface penuh.
- **Nilai lens/alpha kaca belum dicek visual di HP (Fase 2)** — refractionHeight/Amount dan alpha fallback 0.45/0.92 dipilih dari semantik shader (satuan px) dan perlu dicek di Pixel 9 Pro XL (refraksi) serta Redmi 9C (mode solid).

## Pola Kegagalan CI (CI Failure Patterns)
- **Backdrop 2.0.0/2.0.1 butuh compileSdk 37** — Run 46576458545 (commit ab086e20) gagal di `:app:checkReleaseAarMetadata`: `Dependency 'io.github.kyant0:backdrop-android:2.0.0' requires libraries and applications that depend on it to compile against version 37 or later`. Terverifikasi dari aar-metadata.properties: 2.0.0-rc01/2.0.0/2.0.1 minCompileSdk=37, sedangkan 2.0.0-alpha03 minCompileSdk=36. Perbaikan: pin Backdrop ke 2.0.0-alpha03. JANGAN naikkan ke 2.0.0+ tanpa menaikkan compileSdk ke 37 + AGP ke versi yang mendukung 37.
- **Kotlin compile errors Wave 1** — Run 46576877876 (commit aa602530) gagal di `:app:compileReleaseKotlin`: (a) `androidx.compose.ui.graphics.Path` tidak bisa dipakai di `android.graphics.Canvas` — IconEngineImpl memakai `SquircleShape.createSquirclePath` (Compose Path); perbaikan: tambah `SquircleShape.createAndroidSquirclePath()` (android.graphics.Path, matematika sudut sama). (b) Literal hex `0xFF1E1E1E` melebihi Int — pakai `val PLATE_COLOR: Int = 0xFF1E1E1E.toInt()` (bukan `const val`). (c) `ShortcutQuery` adalah nested class `LauncherApps.ShortcutQuery` — import `android.content.pm.LauncherApps.ShortcutQuery`, bukan `android.content.pm.ShortcutQuery`.
- **Validator false positive nama class di KDoc** — `verify_kotlin_syntax.py` menandai nama class yang disebut di komentar KDoc sebagai referensi tanpa import (misal `MainActivity` di contoh `ComponentInfo{...}`, `SettingsRepository` di KDoc Theme.kt). Perbaikan: tulis ulang contoh/komentar tanpa nama class yang ada di package yang sama. JANGAN pakai `// @validator-ignore` untuk ini.
- **Modifier.weight di luar ColumnScope/RowScope** — Run 46578948814 (commit 42b6d196) gagal di `:app:compileReleaseKotlin`: `HomeScreen.kt:185 Unresolved reference 'weight'`. Penyebab: `HomeSkeletonGrid` dipisah jadi fungsi `@Composable` sendiri sehingga `Modifier.weight(1f)` di dalam `LazyVerticalGrid` tidak lagi berada dalam `ColumnScope` (weight hanya tersedia sebagai extension RowScope/ColumnScope). Perbaikan: beri parameter `modifier: Modifier = Modifier` pada fungsi skeleton, terapkan `.weight(1f)` di call site yang masih di dalam `Column`.
- **Hilt 2.52 tidak bisa membaca metadata Kotlin 2.2** — Run 46579341811 (commit ce0dbc5a) gagal di `:app:hiltJavaCompileRelease`: `[Hilt] Provided Metadata instance has version 2.2.0, while maximum supported version is 2.1.0`. Penyebab: Hilt 2.52 men-shade kotlinx-metadata-jvm lama (maks metadata 2.1.0), sedangkan Kotlin 2.2.20 menulis metadata 2.2.0. Perbaikan: naikkan Hilt 2.52 → 2.53.1 (terverifikasi di Maven Central; kombinasi Kotlin 2.2.0 + KSP 2.2.0 + AGP 8.13 + Hilt 2.53.1 dipakai dan jalan). JANGAN turunkan Kotlin ke 2.1 (Compose BOM 2025.09 butuh Kotlin 2.2). Alternatif bila suatu saat metadata naik lagi: naikkan Hilt mengikuti, atau tambah `ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:<versi kotlin>")` di annotation processor path.
- **Resolusi plugin Hilt 2.53.1 gagal di attempt 1, lolos di attempt 2 (transient)** — Run 46579721961 (commit 7f70809f) attempt 1 gagal di 11 detik: `Plugin [id: 'com.google.dagger.hilt.android', version: '2.53.1'] was not found`. Artefak marker + plugin jar 2.53.1 terverifikasi ADA di Maven Central (HTTP 200) — bukan artefak hilang. Rerun via API `POST /actions/runs/<id>/rerun-failed-jobs` (201) lolos resolusi plugin dan lanjut sampai `hiltJavaCompileRelease`. Kesimpulan: gangguan jaringan/cache Gradle sesaat di runner, BUKAN versi salah. Bila terulang: rerun dulu sebelum mengubah versi.
- **Dagger DependencyCycle dari @Provides yang mengambil tipe yang sama** — Run 46579721961 attempt 2 gagal di `:app:hiltJavaCompileRelease`: `[Dagger/DependencyCycle] SettingsRepository is injected at AppModule.provideSettingsRepository(impl)`. Penyebab: `SettingsRepository` adalah class KONKRET dengan `@Singleton @Inject constructor` (Hilt bisa membangunnya langsung), tapi `AppModule` punya `@Provides fun provideSettingsRepository(impl: SettingsRepository): SettingsRepository = impl` — provider meminta tipe yang sama dengan yang disediakannya = siklus diri. Perbaikan: HAPUS provider itu (dan import-nya); pola `@Provides fun provideX(impl: ConcreteX): InterfaceX` hanya benar bila `X` adalah interface dan `ConcreteX` class konkret yang berbeda (contoh yang benar di repo ini: `provideAppRepository(impl: LauncherAppsRepository): AppRepository`, `provideIconEngine(impl: IconEngineImpl): IconEngine`).

## Pola Kegagalan Push (GitHub git-data API, 2026-12-01)
- **Flat POST /git/trees + base_tree menghilangkan subtree** — Push Wave 2 (58 file) membuat commit 6275cb27/8403999d tapi PATCH ref selalu gagal: 422 `Object does not exist`, lalu 500. Diagnosis: GET rekursif tree 943be612 menunjukkan 6 subtree 404 saat diambil satu per satu (`app/src/main`, `app/src/main/java`, `app/src/main/java/com/arbdevai`, `.../slauncher/data`, `.../ui/home`, `.../ui/theme`) — flat POST mengembalikan root tree yang mereferensikan subtree yang tidak pernah tersimpan GitHub. Commit dengan tree lama (probe 45a1de6b) bisa di-PATCH (200), commit dengan tree baru selalu gagal — isolasi A/B membuktikan tree-nya yang rusak, bukan pesan commit. Perbaikan: bangun tree bottom-up — POST tiap direktori dari yang terdalam ke root (SHA hasil identik, git content-addressed), lalu buat commit + PATCH; PATCH ke 42b6d196 berhasil 200. Helper `github_pat_slauncher.py` sudah diperbaiki: `create_tree_bottom_up()` + `patch_ref_with_retry()` (3x, jeda 30 dtk untuk 422/500). Jangan kembali ke flat POST + base_tree.
- **Catatan**: GET /git/trees untuk 6 subtree itu tetap 404 bahkan SETELAH bottom-up rebuild + PATCH sukses — GET tersebut bukan sumber kebenaran; yang menentukan adalah PATCH ref berhasil dan `verify` menunjukkan head baru.

## Tugas Aktif Selanjutnya (Next Actions)
1. Push perbaikan siklus `provideSettingsRepository` + STATE.md ini — pantau CI run baru sampai hijau.
2. Fase 2 SELESAI (kode): push + pantau CI sampai hijau; cek visual kaca di Pixel 9 Pro XL dan Redmi 9C.
4. Fase 3: Folder, gesture, hide app, icon pack picker, backup/restore JSON.
5. Fase 4: Performance pass + R8 evaluasi + smoke test, lalu commit `Release v1.0.0` dan pantau CI rilis.
6. Jalankan `python3 ~/workspace/custom-skills/android-compose-builder/scripts/verify_kotlin_syntax.py .` sebelum push apa pun.
