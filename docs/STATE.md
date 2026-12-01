# Project State & Session Memory — Slauncher

## Status Saat Ini
- **Fase Aktif:** Fase 1 + Fase 2 SELESAI (CI hijau); Fase 3 (folder, gesture, hide app, icon pack picker, backup/restore) SELESAI (kode, belum push — pantau CI run baru sampai hijau)
- **Versi Terakhir:** v1.0.0 (versionCode: 10000)
- **Status CI Terakhir:** Run 46583337183 (commit ec6c92ac, Fase 3) FAILED di `:app:compileReleaseKotlin` — `HomeScreen.kt:34 Unresolved reference 'Velocity'` (import dari package yang salah, lihat Pola Kegagalan CI). Perbaikan sudah diterapkan, push berikutnya memuatnya.
- **Repo GitHub:** https://github.com/arbdevai/slauncher (public, main, head 8ad6f5c91cd00f469be98468ed9c0bec0d602e8a).
- **Keystore/Secrets:** Release keystore di keystore/slauncher-release.keystore (gitignored), kredensial di ~/.slauncher-release-signing.env (600, jangan hilang). 4 secrets (KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD) sudah di-set via PAT + sealed-box. keytool dari Temurin JRE 17 tarball via curl+proxy (/tmp/jre17) karena apt-get di VM ini hang (apt tidak pakai proxy).

## Keputusan Terkunci (2026-12-01)
- Nama Slauncher, package com.arbdevai.slauncher, minSdk 30 / targetSdk 36 / compileSdk 36, buildTools 36.0.0, APK universal.
- Native Kotlin + Compose, Rust opsional nanti, Go ditolak.
- Liquid Glass engine: Kyant0 Backdrop 2.0.0-alpha03 (Fase 2, sudah dipakai — token GlassDock/GlassSheet/GlassSearchBar/GlassFolder).
- Hilt 2.53.1 (naik dari 2.52 karena metadata Kotlin 2.2; lihat catatan lama di bawah bila perlu).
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
- [x] Build config produksi: versionCode 10000, Hilt 2.53.1 + KSP 2.2.20-2.0.4 + Room 2.6.1 + Backdrop 2.0.0-alpha03, workflow rename APK ke Slauncher-<abi>-v<version>.apk (commit ab086e20; Hilt 2.53.1 di commit 7f70809f)
- [x] Fase 1 data layer: AppRepository via LauncherApps, fuzzy search, DataStore settings, Hilt modules (commit aa602530)
- [x] Fase 1 IconEngine: glass squircle seragam, icon pack (ADW), disk cache 64 MB, AppIcon composable (commit aa602530)
- [x] Fase 1 UI: MainActivity + NavHost (home/drawer/search/settings), tema OLED gelap + terang netral, Home (grid + dock + skeleton), Drawer, Search + shortcut, Settings (grid/tema/glass/hemat/icon pack picker) (commit 42b6d196)
- [x] Fase 1 widget host: AppWidgetHost (id 1024), tambah/hapus/resize dasar, placement DataStore, WidgetArea di Home (commit 42b6d196)
- [x] Fase 2 Liquid Glass: token GlassDock/GlassSheet/GlassSearchBar/GlassFolder di ui/theme/Glass.kt (Backdrop 2.0.0-alpha03, lens AGSL + blur), GlassSurface generik, CompositionLocal mode + backdrop sekali di MainActivity, wallpaper sistem via WallpaperManager di Home + Search (fallback solid bila tidak ada), fallback satu titik GlassCapabilities.resolveGlassMode (API 33+ refraksi, 31-32 blur, 30 solid; solid juga bila glassEnabled false / powerSaver / low-RAM <= 4 GB), DockBar -> GlassDock, SearchScreen -> GlassSearchBar, menu long-press -> permukaan frosted (containerColor + border kaca)
- [x] Fase 3 folder/gesture/hide/Room/backup (2026-12-01, belum push): Room `launcher.db` v1 (Folder, FolderApp, HiddenApp; DAO DELETE/UPDATE suspend return Int; fallbackToDestructiveMigration karena v1 belum rilis), LauncherDataRepository (satu aplikasi hanya di satu folder; hapus folder = aplikasi kembali ke grid), folder di grid Home sebagai satu item (GlassFolder + mini-grid 2x2 ikon kecil), sheet folder kaca (GlassSheet + ModalBottomSheet: ganti nama, hapus folder, tambah/keluarkan aplikasi), gesture Home (NestedScrollConnection: geser ke atas di ujung bawah grid -> drawer, geser ke bawah di ujung atas grid -> search; ketuk dua kali area kosong -> kunci layar bila admin aktif, fallback buka search), hide app dari long-press (hilang dari Home/drawer/search; kelola + unhide di Settings), backup/restore JSON via SAF (merge: pengaturan hanya field yang ada di file, folder digabung per nama, hidden digabung; tanpa library baru, kotlinx-serialization), icon pack picker TERVERIFIKASI + DIPERBAIKI (lihat catatan di bawah)
- [x] Helper push PAT diperbaiki: tree dibuat bottom-up + PATCH ref retry (lihat Pola Kegagalan Push)

## Catatan Bug Terselesaikan & Workaround
- **Icon pack picker putus di dua titik (Fase 3, diperbaiki 2026-12-01)** — Rantai Settings -> selectIconPack -> setIconPack (DataStore) + IconEngine.setIconPack -> invalidateAll sudah benar, TAPI: (1) AppIcon memakai produceState dengan kunci packageName/componentName/versionCode/sizePx saja, jadi setelah ganti pack ikon di layar TIDAK berubah sampai restart aplikasi — perbaikan: IconEngine kini mengekspos `iconGeneration: StateFlow<Long>` (naik di invalidateAll) dan AppIcon memakainya sebagai kunci produceState (collectAsStateWithLifecycle). (2) Pack tersimpan tidak pernah diterapkan ke IconEngine saat proses restart (activeIconPack hanya di memori, reset ke null) — perbaikan: HomeViewModel mengumpulkan settings.iconPackPackage (distinctUntilChanged) dan memanggil iconEngine.setIconPack. Kunci cache sudah menyertakan pack (IconCache.cacheKey), jadi tidak ada bentrok cache antar pack.
- **Menu long-press tidak bisa refraksi penuh (Fase 2)** — DropdownMenu tampil di jendela popup terpisah; koordinat lapisan backdrop tidak memetakan antar-jendela, jadi menunya memakai permukaan frosted translusen (alpha 0.88) dari token yang sama, bukan drawBackdrop. Bukan bug; bila suatu saat menu diganti overlay di dalam layout utama, baru bisa memakai GlassSurface penuh.
- **Nilai lens/alpha kaca belum dicek visual di HP (Fase 2)** — refractionHeight/Amount dan alpha fallback 0.45/0.92 dipilih dari semantik shader (satuan px) dan perlu dicek di Pixel 9 Pro XL (refraksi) serta Redmi 9C (mode solid).
- **Gesture Home memakai sisa scroll, bukan drag mentah (Fase 3)** — NestedScrollConnection.onPostScroll/onPostFling hanya bereaksi pada sisa scroll/fling yang tidak termakan grid (ambang 72dp / 1000 px/dtk), jadi scroll grid dan long-press tidak terganggu. Double-tap dipasang di Box terluar Home lewat detectTapGestures: tap pada item aplikasi dikonsumsi combinedClickable sehingga tidak memicu kunci layar; hanya area kosong yang sampai ke handler.

## Pola Kegagalan CI (CI Failure Patterns)
Pola-pola berikut SUDAH menjadi rule deterministik di `verify_kotlin_syntax.py` (di-upgrade 2026-12-01) — validator menangkapnya sebelum push, jadi tidak ditulis panjang lagi di sini: hex Int overflow pada `: Int =`, import `ShortcutQuery` yang salah, siklus Dagger `@Provides` (provider mengambil tipe yang sama), Compose `Path` di `android.graphics.Canvas` (pakai `createAndroidSquirclePath()`), Hilt vs Kotlin metadata (Hilt 2.52 maks metadata 2.1.0 vs Kotlin 2.2.20 -> Hilt 2.53.1), Backdrop vs compileSdk (2.0.0+ butuh compileSdk 37, pin 2.0.0-alpha03), dan false positive KDoc di cross-reference check.
- **Modifier.weight di luar ColumnScope/RowScope** — Run 46578948814 (commit 42b6d196) gagal di `:app:compileReleaseKotlin`: `HomeScreen.kt:185 Unresolved reference 'weight'`. Penyebab: `HomeSkeletonGrid` dipisah jadi fungsi `@Composable` sendiri sehingga `Modifier.weight(1f)` di dalam `LazyVerticalGrid` tidak lagi berada dalam `ColumnScope` (weight hanya tersedia sebagai extension RowScope/ColumnScope). Perbaikan: beri parameter `modifier: Modifier = Modifier` pada fungsi skeleton, terapkan `.weight(1f)` di call site yang masih di dalam `Column`.
- **Import dari package yang salah (validator tidak menangkap)** — Run 46583337183 (commit ec6c92ac, Fase 3) gagal di `:app:compileReleaseKotlin`: `HomeScreen.kt:34 Unresolved reference 'Velocity'` + `'onPostFling' overrides nothing`. Penyebab: `import androidx.compose.ui.geometry.Velocity` — class `Velocity` untuk `NestedScrollConnection.onPostFling` ada di `androidx.compose.ui.unit.Velocity`, bukan `geometry` (di `geometry` hanya ada `Offset`). Perbaikan: ganti import ke `androidx.compose.ui.unit.Velocity`. CELAH VALIDATOR: `verify_kotlin_syntax.py` lolos 0 hard error dengan import salah ini (ia hanya memeriksa class yang direferensikan punya baris import, bukan package-nya benar) — bila menulis API Compose baru, periksa package import secara manual, terutama class yang namanya mirip di beberapa package (`Velocity`, `Offset`, `Rect`, `Size`).
- **Resolusi plugin Hilt 2.53.1 gagal di attempt 1, lolos di attempt 2 (transient)** — Run 46579721961 (commit 7f70809f) attempt 1 gagal di 11 detik: `Plugin [id: 'com.google.dagger.hilt.android', version: '2.53.1'] was not found`. Artefak marker + plugin jar 2.53.1 terverifikasi ADA di Maven Central (HTTP 200) — bukan artefak hilang. Rerun via API `POST /actions/runs/<id>/rerun-failed-jobs` (201) lolos resolusi plugin dan lanjut sampai `hiltJavaCompileRelease`. Kesimpulan: gangguan jaringan/cache Gradle sesaat di runner, BUKAN versi salah. Bila terulang: rerun dulu sebelum mengubah versi.

## Pola Kegagalan Push (GitHub git-data API, 2026-12-01)
- **Flat POST /git/trees + base_tree menghilangkan subtree** — Push Wave 2 (58 file) membuat commit 6275cb27/8403999d tapi PATCH ref selalu gagal: 422 `Object does not exist`, lalu 500. Diagnosis: GET rekursif tree 943be612 menunjukkan 6 subtree 404 saat diambil satu per satu (`app/src/main`, `app/src/main/java`, `app/src/main/java/com/arbdevai`, `.../slauncher/data`, `.../ui/home`, `.../ui/theme`) — flat POST mengembalikan root tree yang mereferensikan subtree yang tidak pernah tersimpan GitHub. Commit dengan tree lama (probe 45a1de6b) bisa di-PATCH (200), commit dengan tree baru selalu gagal — isolasi A/B membuktikan tree-nya yang rusak, bukan pesan commit. Perbaikan: bangun tree bottom-up — POST tiap direktori dari yang terdalam ke root (SHA hasil identik, git content-addressed), lalu buat commit + PATCH; PATCH ke 42b6d196 berhasil 200. Helper `github_pat_slauncher.py` sudah diperbaiki: `create_tree_bottom_up()` + `patch_ref_with_retry()` (3x, jeda 30 dtk untuk 422/500). Jangan kembali ke flat POST + base_tree.
- **Catatan**: GET /git/trees untuk 6 subtree itu tetap 404 bahkan SETELAH bottom-up rebuild + PATCH sukses — GET tersebut bukan sumber kebenaran; yang menentukan adalah PATCH ref berhasil dan `verify` menunjukkan head baru.

## Tugas Aktif Selanjutnya (Next Actions)
1. Push Fase 3 + STATE.md ini — pantau CI run baru sampai hijau.
2. Cek visual kaca di Pixel 9 Pro XL dan Redmi 9C (nilai lens/alpha Fase 2 + folder sheet Fase 3).
3. Fase 4: Performance pass + R8 evaluasi + smoke test, lalu commit `Release v1.0.0` dan pantau CI rilis.
4. Jalankan `python3 ~/workspace/custom-skills/android-compose-builder/scripts/verify_kotlin_syntax.py .` sebelum push apa pun.
