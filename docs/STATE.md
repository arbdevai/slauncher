# Project State & Session Memory — Slauncher

## Status Saat Ini
- **Fase Aktif:** Fase 1 + Fase 2 + Fase 3 + Fase 4 SELESAI dan sudah push (CI hijau, run 46584850341). In-app updater SELESAI, push commit a099fafd, CI hijau run 46586105090. Rilis v1.0.0 TERBIT 2026-12-01: commit `Release v1.0.0` 96449931, CI hijau run 46587270869, GitHub Release v1.0.0 live dengan 5 APK. Berikutnya: smoke test di kedua HP setelah instal APK dari GitHub Release.
- **v1.1.0 — renovasi UI/UX (mode otonom, 2026-12-01):** Wave 1 gesture recent selesai (lihat "Gesture Recent / Quickstep" di bawah); Wave 2 wallpaper + Home baru + drawer 5x5 + animasi vertikal selesai, Wave 3 ikon kaca + tuning Liquid Glass SELESAI (push 8463c97e, CI hijau run 46603473758), Wave 4 diagnosis + perbaikan ghost touch SELESAI (push 0aa26bf4, CI gagal run 46605274835 karena `firstChange?.position.x` — perbaikan `?.` per tingkat, push dc2f0102, CI hijau run 46606292387), lalu PRD + version bump 10100/1.1.0, lalu rilis v1.1.0. R8 TETAP MATI di v1.1.0.
- **Status CI Wave 1:** push pertama commit 7f5cf1f8 (run 46597938406) FAILED di `:app:compileReleaseKotlin` — import `awaitPointerEvent`/`awaitPointerEventScope` tidak bisa di-resolve (lihat Pola Kegagalan CI). Perbaikan: hapus kedua import (keduanya fungsi member, dipanggil dari receiver scope); rule validator baru menangkap pola ini. Push perbaikan commit d9cab893, CI hijau run 46599004705.
- **Status Wave 2 (v1.1.0):** wallpaper + Home favorit + drawer 5x5 + animasi vertikal selesai (lihat "Wave 2" di bawah). Push pertama commit 2a31639a (run 46600718028) FAILED di `:app:compileReleaseKotlin` — import `dagger.hilt.EntryPointAccessors` salah package + `toBitmap` dipanggil sebagai fungsi biasa (lihat Pola Kegagalan CI). Perbaikan commit 54b9dceb, CI hijau run 46601668604.
- **Status Wave 3 (v1.1.0):** ikon kaca + tuning Liquid Glass selesai (lihat "Wave 3" di bawah). Validator `verify_kotlin_syntax.py` 0 hard error (56 file Kotlin, 10 XML). Slot kosong mini-grid folder (FolderGridItem) ikut diselaraskan ke plate kaca via `GlassIconPlaceholder` baru (die ekstrak dari AppIcon). Push commit 8463c97e, CI hijau run 46603473758.
- **Kesenjangan yang diketahui:** tidak ada kesenjangan terbuka untuk v1.0.0. Updater in-app yang sebelumnya tercatat di sini sudah diimplementasikan (lihat "In-App Updater").
- **v1.1.1 — hotfix (mode otonom, 2026-12-01):** feedback user dari screenshot smoke test v1.1.0 (15:43 WIB): drawer kosong, panel Home raksasa, judul tak terbaca, tidak ada menu log yang bisa di-copy. Diagnosis + perbaikan (lihat "Hotfix v1.1.1" di bawah) + layar Diagnostik/Log baru + gaya referensi Liquid Glass ("Liquid Glass Foundations": blur 24, highlight 12%, radius 16/10/20/24). Haze Glass GUGUR (minCompileSdk 37 vs compileSdk 36) — jalur tune Backdrop. R8 TETAP MATI di v1.1.1. RILIS v1.1.1 TERBIT 2026-12-01: commit `Release v1.1.1` e73be449, CI hijau run 46612767618, GitHub Release live dengan 5 APK.
- **v1.1.2 — hotfix per bagian (mode otonom, 2026-12-01):** feedback user dari screenshot smoke test v1.1.1 (16:13 WIB): load berat, ikon kotak putih, label terpotong, Settings jelek, log tak lengkap, widget tak support. Dikerjakan per bagian (lihat "Hotfix v1.1.2" di bawah): 1/4 performa (ed268c3f, CI 46615688786), 2/4 ikon + label (4907ac9f, CI 46617207358), 3/4 Settings UI/UX (b5b50548 + 106df22b, CI 46618110956 + 46618776447), 4/4 widget (85dbc6d9 + ad98acd9, CI 46619921723 + 46620867676), redo log (eec83dc5 + 80b8a4d4, CI 46621716664 + 46622703871). R8 TETAP MATI di v1.1.2. RILIS v1.1.2 TERBIT 2026-12-01: commit `Release v1.1.2` d56b4cb8, CI hijau run 46623315461, GitHub Release live dengan 5 APK.
- **v1.1.3 — arah desain baru (mode otonom, 2026-12-01):** palet OLED hitam + volt lime #C6F135 dikunci user ("ya gw mau ini", 17:35 WIB) sebagai house style arbdevai; menjawab 4 keluhan v1.1.2 (ikon masih kotak, kaca cuma glassmorphism, delay buka drawer, UI/UX kuno). Dikerjakan per bagian (lihat "v1.1.3" di bawah): 1/5 palet (33aaf7e8, CI 46628904362), 2/5 ikon bertema (e82c1565, CI 46630992270), 3/5 kaca real (d8da45ab, CI 46633188067), 4/5 delay drawer (a2e80ebb, CI 46635703196), 5/5 UI/UX fresh (1a161f74, CI 46638047361). R8 TETAP MATI di v1.1.3. RILIS v1.1.3 TERBIT 2026-12-01: commit `Release v1.1.3` 0dd0dc14, CI hijau run 46639138514, GitHub Release live dengan 5 APK.
- **v1.1.4 — cabut Liquid Glass, permukaan solid (mode otonom, 2026-12-01):** keputusan user 2026-12-01 19:48 WIB — hapus SEMUA efek blur + liquid glass, ganti permukaan solid (OLED hitam + volt lime); animasi drawer vertikal (buka bawah→atas, tutup atas→bawah). Dikerjakan per bagian (lihat "v1.1.4" di bawah): 1/3 hapus blur + liquid glass (commit 93252bad, CI hijau run 46650862974), 2/3 samakan semua permukaan ke solid (commit 246f3185, CI hijau run 46652956029), 3/3 animasi drawer vertikal — SUDAH mendarat lebih dulu di remote head e3de2a11 (commit e3de2a11, CI hijau run 46650332233). Rilis v1.1.4: lihat "Rilis v1.1.4" di bawah. R8 TETAP MATI di v1.1.4.
- **v1.1.5 — hotfix (mode otonom, 2026-12-02):** feedback user 02:43 WIB — drawer force close + masih ada gradien di dock/background aplikasi. Dikerjakan per bagian (lihat "v1.1.5" di bawah): Bagian 1/2 drawer force close (commit 30cc3f44, CI hijau run 46730932737); Bagian 2/2 hapus sisa gradien ke solid (commit 0ff82a80, CI hijau run 46734296449); Bagian 3/3 menu long-press area kosong Home (permintaan user 02:58 WIB, commit 924ae24f, CI hijau run 46737318373). Rilis v1.1.5: lihat "Rilis v1.1.5" di bawah. R8 TETAP MATI di v1.1.5.
- **v1.2.0 — rewrite UI dari nol (mode otonom, 2026-12-02):** keputusan user 2026-12-02 ~03:57 WIB — rewrite UI dari nol, bukan patch lagi dan bukan fork Lawnchair. Dikerjakan per bagian (lihat "v1.2.0" di bawah): Bagian 1/6 token desain baru + hapus Glass.kt (commit 7ec80612, CI hijau run 46744219805); Bagian 2/6 icon engine polos tanpa plate (commit 7c2b0c01, CI hijau run 46746096653); Bagian 3/6 Home baru tanpa tombol widget raksasa (commit 7aab6c2f, CI hijau run 46748348339). Bagian 4/6 Drawer + Search baru + single loadApps (commit 33cd0f26, CI hijau run 46751400084). Bagian 5/6 sheet/folder/Settings solid + wallpaper sistem (commit 0b87055b, CI hijau run 46754826164). Bagian 6/6 rilis (commit Release + CI rilis — lihat "Rilis v1.2.0" di bawah). R8 TETAP MATI di v1.2.0.
- **v1.2.1 — hotfix (mode otonom, 2026-12-02):** feedback user dari smoke test v1.2.0 (05:43–05:49 WIB): (1) gesture tutup drawer — swipe down hanya menutup kalau daftar di paling atas; (2) favorit & dock tidak bisa dihapus sampai nol; (3) posisi popup long-press acak; (4) scroll drawer masih patah. **Bagian 1 DIBATALKAN oleh user 2026-12-02 05:56 WIB** — fling ke bawah dari posisi mana pun rawan menutup drawer secara tidak sengaja saat scroll cepat. **KOREKSI user 2026-12-02 06:15 WIB:** drawer v1.2.0 ternyata TIDAK BISA ditutup pakai gesture sama sekali — satu-satunya cara menutup adalah tombol/gesture back Android; perilaku "geser ke bawah menutup kalau daftar sudah di paling atas" ternyata TIDAK BERFUNGSI. Diagnosis membuktikan perilaku itu memang tidak pernah ada di kode v1.2.0. Bagian 1/4 dikerjakan ulang dengan scope terkoreksi (drag ke bawah di paling atas menutup, fling tidak pernah menutup): lihat "v1.2.1 — Bagian 1/4 (dikoreksi)" di bawah. Bagian 2/4 favorit & dock bisa dihapus sampai nol: lihat "v1.2.1 — Bagian 2/4" di bawah. Bagian 3/4 popup long-press menempel di ikon + bentuk rapi: lihat "v1.2.1 — Bagian 3/4" di bawah. Bagian 4/4 scroll drawer mulus tanpa ikon blank: lihat "v1.2.1 — Bagian 4/4" di bawah. R8 TETAP MATI di v1.2.1.
- **Versi Terakhir:** v1.2.1 (versionCode: 10201)
- **v1.3.0 — Device Status "Volt" (mode otonom, 2026-12-02):** keputusan user 2026-12-02 11:10 WIB — desain Volt (DrxTool house style) dipilih dari 4 mockup; kartu Device Status bawaan di atas Home (data nyata BatteryManager + StatFs + ActivityManager; indikator "All systems OK" lime; peringatan bila baterai ≤15% atau penyimpanan ≥90%). Dikerjakan per bagian: Bagian 1/4 data Device Status (lihat "v1.3.0 — Bagian 1/4" di bawah). R8 TETAP MATI di v1.3.0.
- **Status CI Terakhir:** Run 46808667054 (commit ca76d352, v1.3.0 Bagian 1/4) SUCCESS.
- **Repo GitHub:** https://github.com/arbdevai/slauncher (public, main, head 964499312e7816667175df6f023390372ff6d26a).
- **Keystore/Secrets:** Release keystore di keystore/slauncher-release.keystore (gitignored), kredensial di ~/.slauncher-release-signing.env (600, jangan hilang). 4 secrets (KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD) sudah di-set via PAT + sealed-box. keytool dari Temurin JRE 17 tarball via curl+proxy (/tmp/jre17) karena apt-get di VM ini hang (apt tidak pakai proxy).

## Keputusan Terkunci (2026-12-01)
- Nama Slauncher, package com.arbdevai.slauncher, minSdk 30 / targetSdk 36 / compileSdk 36, buildTools 36.0.0, APK universal.
- Native Kotlin + Compose, Rust opsional nanti, Go ditolak.
- Liquid Glass engine: Kyant0 Backdrop 2.0.0-alpha03 (Fase 2, sudah dipakai — token GlassDock/GlassSheet/GlassSearchBar/GlassFolder). **DICABUT di v1.1.4 Bagian 1/3 (keputusan user 2026-12-01 19:48 WIB): dependensi + semua efek blur/refraksi dihapus, permukaan solid OLED + lime; lihat "v1.1.4 — Bagian 1/3".**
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
- [x] Fase 4 performance pass + R8 + smoke test (2026-12-01): cache ikon memori LRU + throttle trim disk, hoist menu long-press + contentType di semua lazy list, anggota folder dihitung sekali per perubahan data, dedup pemuatan awal LauncherApps, audit cold start (tidak ada kerja berat di main thread), 12 dependensi tak terpakai dihapus, R8 TETAP MATI di v1.0.0 (lihat "Keputusan R8 (Fase 4)" di bawah), draf keep rules di app/proguard-rules.pro, smoke test checklist di bawah. Push + CI hijau run 46584850341 (commit 5ac3c1ca).
- [x] In-app updater (2026-12-01): dependensi retrofit 3.0.0 / okhttp 5.1.0 / work-runtime-ktx 2.10.0 + converter kotlinx-serialization 1.0.0 dikembalikan; UpdateChecker (GitHub Release API, komparasi SemVer numerik, pilih aset per ABI dengan pembatas "-<abi>-"), UpdateDownloader (streaming OkHttp ke file `.part` di cacheDir/updates, buffer 64 KB, hapus `.part` saat gagal), UpdateInstaller (verifikasi APK 4 lapis persis referensi + instal via FileProvider), UpdateManager (StateFlow untuk Settings), UpdateCheckWorker (cek berkala 24 jam + notifikasi channel "slauncher_updates"), section "Pembaruan" di Settings, cek diam-diam sekali saat aplikasi dibuka via MainActivity. Push commit a099fafd, CI hijau run 46586105090. Lihat "In-App Updater" di bawah.
- [x] Helper push PAT diperbaiki: tree dibuat bottom-up + PATCH ref retry (lihat Pola Kegagalan Push)

## Fase 4 — Performance Pass (2026-12-01, audit kode + konfigurasi)

Semua evaluasi bersifat audit kode + konfigurasi: TIDAK ada emulator atau perangkat terhubung di VM, jadi tidak ada pengukuran runtime (cold start ms, frame time, ukuran APK) dan tidak ada klaim sudah diuji di HP.

### Ikon (core/icons/IconEngineImpl.kt, IconCache.kt)
- Cache memori LRU baru di `IconEngineImpl` (1/8 heap, ukuran dari `bitmap.byteCount`): sebelumnya setiap item grid/drawer yang masuk kembali ke layar saat scroll men-decode ulang bitmap dari disk; sekarang hit memori dulu, lalu disk, lalu render. Kunci sama dengan kunci disk; generasi cache tetap diperiksa; `invalidateAll()` mengosongkan memori + disk. Render tetap di `Dispatchers.Default`, IO cache di `Dispatchers.IO` — AppIcon sudah memuat di thread yang benar via `produceState` + `loadIcon` (suspend).
- `IconCache.trimToSize()` di-throttle 30 detik: sebelumnya setiap cache miss memicu satu pemindaian direktori penuh (`listFiles` + jumlah ukuran). Cache boleh melewati batas 64 MB sementara paling banyak beberapa ikon.
- Ukuran cache disk tetap 64 MB (tidak diubah: belum ada data pemakaian nyata untuk menaikkan/menurunkan).

### Scroll drawer / grid (DrawerScreen, HomeScreen, FolderSheet, SearchScreen, SettingsScreen)
- `contentType` ditambahkan ke semua `items()` lazy list yang sebelumnya tidak punya (drawer, grid Home app/folder, grid isi folder, daftar tambah-ke-folder, hasil search, aplikasi tersembunyi di Settings). Semua sudah punya `key` (packageName / app:/folder:) — key tidak diubah.
- Menu long-press (`AppLongPressMenu`) di-hoist: sebelumnya satu `DropdownMenu` dibuat per baris drawer, per item grid Home, per item dock, dan per item grid isi folder — ratusan komposisi saat scroll, walau hanya satu menu yang pernah terbuka. Sekarang satu menu per layar (drawer, Home grid+dock, sheet folder), di-render di luar lazy list. Perilaku dipertahankan: menu dock tetap menawarkan "Hapus dari dock", menu grid "Tambah ke dock" (dipilih dari keanggotaan dock saat menu dibuka); sebelumnya aplikasi dock bisa memicu DUA menu sekaligus (grid + dock), sekarang satu.
- Anggota folder di Home dihitung sekali per perubahan data (`remember(allApps, folders)` + `associateBy`): sebelumnya `allApps.filter { packageName in folder.packages }` berjalan di dalam lambda item grid dan di FolderSheet per rekomposisi (kuadratik); sekarang linear. Dipakai juga untuk `eligibleApps` sheet folder.

### Cold start (audit — tidak ada yang dipindah dari main thread karena tidak ada yang berat di sana)
- `SlauncherApp` tidak punya `onCreate` — hanya anotasi `@HiltAndroidApp`; tidak ada inisialisasi di Application.
- `LauncherAppsRepository` init: `registerReceiver` + `loadApps()` di `Dispatchers.Default` (scope sendiri); `getActivityList` + `getPackageInfo` per aplikasi sudah di luar main thread. `HomeViewModel` memanggil `refresh()` di `viewModelScope` (Main) tapi `refresh()` sendiri `withContext(Dispatchers.Default)`.
- Room: `Room.databaseBuilder().build()` di provider Hilt tidak membuka DB (buka saat query pertama, di executor Room); DAO Flow dikumpulkan di `viewModelScope`, query Room tidak berjalan di Main.
- DataStore: `preferencesDataStore` lazy; baca pertama terjadi saat `SettingsViewModel`/`HomeViewModel` mengumpulkan `settings` di komposisi pertama, bukan di `onCreate`.
- `WallpaperManager` di `WallpaperBackground`: `drawable?.toBitmap()` di `withContext(Dispatchers.Default)` (sudah benar).
- `GlassCapabilities.resolveGlassMode`: `getMemoryInfo` sekali, di-`remember` di MainActivity (murah, tidak dipindah).
- `WidgetHostManager` (`AppWidgetHost` id 1024): konstruktor murah; `startListening()` hanya saat `WidgetArea` tampil (`DisposableEffect`).
- Satu-satunya duplikasi yang ditemukan dan diperbaiki: pemuatan awal aplikasi berjalan DUA kali bersamaan saat cold start (init repository + `refresh()` dari `HomeViewModel`). `refresh()` sekarang melewati pemuatan bila satu pemuatan awal sudah selesai (`initialLoadCompleted`); receiver paket tetap selalu memuat ulang, jadi instalasi/hapus aplikasi tidak terlewat.
- Biaya refraksi: kaca hanya di permukaan mengambang (dock, search bar, sheet, folder); drawer/search list tidak memakai `drawBackdrop` per row. Mode SOLID di Redmi 9C (low-RAM <= 4 GB) mematikan refraksi sepenuhnya — tidak ada perubahan di sini, sudah benar sejak Fase 2.

### Dependensi yang dihapus (Fase 4 — audit grep import/pemakaian di app/src + build files)
Dihapus dari `app/build.gradle.kts` DAN entrinya di `gradle/libs.versions.toml` (versi + library): retrofit, retrofit-kotlinx-serialization-converter, okhttp, okhttp-logging-interceptor, coil-compose, coil-network-okhttp, zxing-core, work-runtime-ktx, lifecycle-viewmodel-compose, compose-ui-tooling-preview, compose-ui-tooling (debug), junit (testImplementation). Alasan per kelompok: tidak ada satu pun import/pemakaian di `app/src` (retrofit/okhttp/zxing/work: nol; coil: `AppIcon` sengaja TIDAK memakai Coil, hanya disebut di komentar; ui-tooling-preview: tidak ada `@Preview`; junit: tidak ada sumber test di `app/src/test` maupun `androidTest`; lifecycle-viewmodel-compose: tidak ada import langsung — `hiltViewModel` datang dari hilt-navigation-compose yang menyediakannya transitif). Catatan: updater in-app (PRD) belum diimplementasikan — bila dibangun nanti, retrofit/okhttp/work perlu ditambah kembali sesuai referensi `in_app_updater.md`.

### Dependensi yang dipertahankan (Fase 4)
- kotlinx-serialization-json + plugin: dipakai `BackupManager` (`SlauncherBackup`, `BackupSettingsData`, `BackupFolderData`) dan `WidgetPlacement`.
- Room (runtime/ktx/compiler): dipakai Fase 3 (`LauncherDatabase`, `LauncherDao`).
- Backdrop 2.0.0-alpha03: dipakai `Glass.kt` + `MainActivity` (token kaca, `rememberLayerBackdrop`).
- Hilt + hilt-navigation-compose: dipakai semua ViewModel (`hiltViewModel`).
- kotlinx-coroutines-android: tidak ada import langsung, TAPI dipertahankan karena `Dispatchers.Main`/`viewModelScope` membutuhkannya (disediakan transitif oleh lifecycle; deklarasi langsung dipertahankan agar eksplisit).
- core-ktx, activity-compose, compose BOM/ui/graphics, material3, material-icons-extended, lifecycle-runtime-compose, navigation-compose, datastore: semua punya import/pemakaian langsung (cek: `toBitmap` di Glass.kt, `Icons.Filled.*`, `collectAsStateWithLifecycle`, `NavHost`, DataStore di SettingsRepository + WidgetPlacementStore).

### Keputusan R8 (Fase 4) — TETAP MATI di v1.0.0
`isMinifyEnabled = false`, `isShrinkResources = false` (eksplisit) di `app/build.gradle.kts`. Alasan: (1) ini rilis produksi pertama dan tidak ada perangkat untuk smoke test runtime di fase ini — kegagalan R8 (keep rule hilang untuk Hilt generated code, Room, kotlinx-serialization, shader AGSL Backdrop, `SlauncherDeviceAdminReceiver` + `FileProvider` yang dirujuk dari manifest) hanya terlihat saat aplikasi dibuka di HP, CI hanya membuktikan APK ter-build; (2) belum ada baseline profile / macrobenchmark (PRD Fase 4) sehingga keuntungan ukuran/kinerja belum terukur; (3) perilaku release saat ini identik dengan debug, tidak ada variabel baru menjelang rilis. `app/proguard-rules.pro` berisi DRAF keep rules (Hilt, Room, serialization, Backdrop, DeviceAdminReceiver, FileProvider) yang TIDAK AKTIF selama minify mati — siap dipakai bila minify dinyalakan setelah smoke test hijau di kedua HP. Syarat menyalakan nanti: ubah `isMinifyEnabled = true` (+ `isShrinkResources = true`), push, lalu jalankan SELURUH smoke test di bawah; bila ada crash saat buka aplikasi / buka folder / restore backup, matikan lagi dan lengkapi keep rules.

## In-App Updater (2026-12-01)

Satu vertical slice tuntas, mengikuti persis referensi `in_app_updater.md`.

### File kunci
- `feature/updater/UpdateModels.kt` — model GitHub Release API (`GithubRelease`/`GithubAsset`, kotlinx-serialization), `UpdateState` (NotChecked/Checking/UpToDate/Available/Downloading/Downloaded/Failed), `compareSemVer` numerik.
- `feature/updater/UpdateChecker.kt` — `GithubApi` (GET releases/latest via Retrofit), pemilihan aset per ABI dari `Build.SUPPORTED_ABIS` dengan pencocokan `"-<abi>-"` (pembatas "-" mencegah "x86" mengambil aset "x86_64"; fallback universal lalu APK pertama).
- `feature/updater/UpdateDownloader.kt` — streaming OkHttp ke file `.part` di `cacheDir/updates/` (buffer 64 KB, timeout connect 30 dtk / read+write 60 dtk, followRedirects + followSslRedirects); bersihkan `.apk`/`.part` lama sebelum unduh; hapus `.part` seketika bila gagal; rename ke `.apk` hanya bila selesai penuh.
- `feature/updater/UpdateInstaller.kt` — `isApkValid` 4 lapis persis referensi (ukuran > 10 MB + selisih <= 2 KB bila ukuran API diketahui; `getPackageArchiveInfo` GET_SIGNING_CERTIFICATES|GET_ACTIVITIES tidak null; packageName persis; `longVersionCode` > `BuildConfig.VERSION_CODE`); `canRequestPackageInstalls()` + arahkan ke `ACTION_MANAGE_UNKNOWN_APP_SOURCES`; instal via FileProvider authority `${packageName}.provider` + ACTION_VIEW `application/vnd.android.package-archive`.
- `feature/updater/UpdateManager.kt` — singleton, `StateFlow<UpdateState>`, cek/unduh/instal, `schedulePeriodicCheck()` (UniquePeriodicWork 24 jam, KEEP).
- `feature/updater/UpdateCheckWorker.kt` — `CoroutineWorker` mandiri tanpa Hilt (tanpa HiltWorkerFactory); bila update tersedia, notifikasi channel `slauncher_updates` ("Pembaruan", ID 1001); bila POST_NOTIFICATIONS belum diizinkan, notifikasi diam-diam dilewati.
- `feature/updater/UpdateViewModel.kt` — ekspos state + `currentVersion` ("v1.0.0 (10000)"); `startupCheck()` dipanggil sekali dari MainActivity (LaunchedEffect) — jadwalkan cek berkala + cek diam-diam, tidak blokir startup, tidak paksa update.
- `di/UpdateModule.kt` — Hilt: OkHttpClient, GithubApi, UpdateChecker, UpdateDownloader, UpdateInstaller, UpdateManager. `Json` TIDAK disediakan sebagai binding (BackupManager/WidgetPlacementStore membuat Json sendiri) — Json dibangun di dalam `provideGithubApi`.
- `ui/settings/SettingsScreen.kt` — section "Pembaruan": versi saat ini, status, tombol "Periksa update" / "Unduh & instal" / "Instal". Semua teks Indonesia, tanpa emoji.
- `gradle/libs.versions.toml` + `app/build.gradle.kts` — retrofit 3.0.0, okhttp 5.1.0, work-runtime-ktx 2.10.0, retrofit-kotlinx-serialization-converter 1.0.0 dikembalikan.

### Keputusan desain
- Retrofit 3.0.0 TETAP memakai package `retrofit2.*` (terverifikasi dari isi jar di Maven Central); OkHttp 5.1.0 adalah artefak multiplatform — jar polosnya hampir kosong, Gradle menyelesaikan varian JVM lewat Gradle Module Metadata, jadi dependensi biasa tetap benar. WorkManager 2.10.0 TIDAK ada di Maven Central (404) tapi ADA di Google Maven (repo `google()` sudah dikonfigurasi) — CI mengambilnya dari sana.
- `okhttp-logging-interceptor` dikembalikan entrinya di version catalog tapi TIDAK ditambahkan sebagai dependensi: tidak dibutuhkan dan tidak boleh aktif di release.
- Cabang legacy referensi (`GET_SIGNATURES` / `versionCode` untuk API < 28) tidak dipakai: minSdk 30 membuat cabang itu tidak terjangkau; hanya jalur `GET_SIGNING_CERTIFICATES` / `longVersionCode`.
- Worker tidak memakai Hilt (butuh `hilt-work` yang tidak ada di katalog) — ia membangun `UpdateChecker` sendiri lewat `UpdateChecker.createDefault()` dengan factory yang sama (`createGithubApi` / `createUpdateHttpClient`).
- R8 tetap mati (tidak diubah). versionCode/versionName tidak diubah. Workflow tidak diubah.

## Smoke Test Checklist (Fase 4 — jalankan di HP setelah instal APK)
Jalankan di Pixel 9 Pro XL (refraksi) dan Redmi 9C (mode solid) kecuali disebutkan satu HP saja.

- [ ] Jadikan Slauncher launcher default (Home): tekan tombol Home, pilih Slauncher, "Selalu".
- [ ] Grid Home tampil: semua aplikasi muncul dengan ikon squircle seragam + label, tanpa ikon mentah.
- [ ] Dock: 4 aplikasi default (telepon, pesan, browser, kamera) atau dock tersimpan; tap meluncurkan aplikasi.
- [ ] Drawer: buka dari tombol grid di dock / geser ke atas di ujung bawah grid Home; daftar alfabetis; scroll panjang mulus tanpa patah.
- [ ] Search: buka dari geser ke bawah di ujung atas grid Home / tombol cari di drawer; ketik nama aplikasi, hasil muncul; shortcut aplikasi pertama tampil sebagai chip; tap shortcut meluncurkan.
- [ ] Long-press aplikasi (Home, drawer, hasil search): menu muncul (Luncurkan, Info aplikasi, Hapus instalasi, Tambah ke dock/folder, Sembunyikan); tiap aksi bekerja.
- [ ] Widget: tambah widget dari tombol "Tambah widget" di Home; widget tampil; ubah ukuran (Kecil/Sedang/Besar) dari menu titik tiga; hapus widget.
- [ ] Folder: buat folder dari long-press > Tambah ke folder (baru + yang sudah ada); buka folder, mini-grid 2x2 tampil; tambah aplikasi dari sheet; keluarkan aplikasi; ganti nama folder; hapus folder (aplikasi kembali ke grid Home).
- [ ] Gesture: geser ke atas di ujung bawah grid membuka drawer; geser ke bawah di ujung atas grid membuka search; scroll grid normal tidak memicu keduanya.
- [ ] Double-tap kunci layar: aktifkan admin perangkat di Settings > Kunci layar; ketuk dua kali area kosong Home mengunci layar; bila admin belum aktif, double-tap membuka search.
- [ ] Hide/unhide: sembunyikan aplikasi dari long-press (hilang dari Home, drawer, search); tampilkan kembali dari Settings > Aplikasi tersembunyi.
- [ ] Ganti icon pack: pilih pack di Settings; semua ikon di layar berubah tanpa restart aplikasi; kembali ke bawaan sistem; restart aplikasi — pack tersimpan tetap aktif.
- [ ] Backup lalu restore: buat backup JSON (Settings); hapus satu folder + sembunyikan satu aplikasi; restore file backup; folder dan hidden kembali.
- [ ] Glass on/off + power saver: matikan kaca di Settings — dock/sheet menjadi solid; nyalakan lagi — kaca kembali; aktifkan mode hemat daya — kaca mati walau pengaturan kaca nyala.
- [ ] Redmi 9C (mode solid): dock/sheet/folder solid, tanpa refraksi; launcher tetap responsif.
- [ ] Pixel 9 Pro XL (refraksi): dock/sheet/folder membiaskan wallpaper di belakangnya; teks di atas kaca tetap terbaca.
- [ ] Cold start: tutup paksa aplikasi, buka lewat Home — grid + dock muncul cepat, tanpa layar kosong lama.
- [ ] Rotasi layar: putar HP ke landscape lalu kembali — grid, dock, dan widget tidak rusak/terpotong.
- [ ] KETERBATASAN (cek visual, dicatat sejak Fase 2): nilai lens/alpha kaca (refractionHeight/Amount, alpha fallback 0.45/0.92) belum dicek visual — nilai di Pixel 9 Pro XL (refraksi) dan Redmi 9C (solid) sudah enak dilihat atau perlu disesuaikan.
- [ ] KETERBATASAN (dicatat sejak Fase 3): gesture swipe atas/bawah dan double-tap kunci layar belum diuji di HP — pastikan tidak terpicu saat scroll grid biasa dan tidak mengganggu long-press.

## Catatan Bug Terselesaikan & Workaround
- **Icon pack picker putus di dua titik (Fase 3, diperbaiki 2026-12-01)** — Rantai Settings -> selectIconPack -> setIconPack (DataStore) + IconEngine.setIconPack -> invalidateAll sudah benar, TAPI: (1) AppIcon memakai produceState dengan kunci packageName/componentName/versionCode/sizePx saja, jadi setelah ganti pack ikon di layar TIDAK berubah sampai restart aplikasi — perbaikan: IconEngine kini mengekspos `iconGeneration: StateFlow<Long>` (naik di invalidateAll) dan AppIcon memakainya sebagai kunci produceState (collectAsStateWithLifecycle). (2) Pack tersimpan tidak pernah diterapkan ke IconEngine saat proses restart (activeIconPack hanya di memori, reset ke null) — perbaikan: HomeViewModel mengumpulkan settings.iconPackPackage (distinctUntilChanged) dan memanggil iconEngine.setIconPack. Kunci cache sudah menyertakan pack (IconCache.cacheKey), jadi tidak ada bentrok cache antar pack.
- **Menu long-press tidak bisa refraksi penuh (Fase 2)** — DropdownMenu tampil di jendela popup terpisah; koordinat lapisan backdrop tidak memetakan antar-jendela, jadi menunya memakai permukaan frosted translusen (alpha 0.88) dari token yang sama, bukan drawBackdrop. Bukan bug; bila suatu saat menu diganti overlay di dalam layout utama, baru bisa memakai GlassSurface penuh.
- **Nilai lens/alpha kaca belum dicek visual di HP (Fase 2, di-tune ulang Wave 3)** — refractionHeight/Amount dan alpha fallback 0.45/0.92 dipilih dari semantik shader (satuan px) dan perlu dicek di Pixel 9 Pro XL (refraksi) serta Redmi 9C (mode solid). Wave 3 men-tune ulang dari pembacaan shader AGSL Backdrop (lihat "Wave 3"): dock 20/10 blur 16, search 16/8 blur 12, sheet 28/14 blur 16, folder 20/10 blur 16, tint gelap 0.45→0.35, border gelap 0.45→0.50; nilai baru ini JUGA belum dicek visual — smoke test Wave 3.
- **Gesture Home memakai sisa scroll, bukan drag mentah (Fase 3)** — NestedScrollConnection.onPostScroll/onPostFling hanya bereaksi pada sisa scroll/fling yang tidak termakan grid (ambang 72dp / 1000 px/dtk), jadi scroll grid dan long-press tidak terganggu. Double-tap dipasang di Box terluar Home lewat detectTapGestures: tap pada item aplikasi dikonsumsi combinedClickable sehingga tidak memicu kunci layar; hanya area kosong yang sampai ke handler.

## Pola Kegagalan CI (CI Failure Patterns)
Pola-pola berikut SUDAH menjadi rule deterministik di `verify_kotlin_syntax.py` (di-upgrade 2026-12-01) — validator menangkapnya sebelum push, jadi tidak ditulis panjang lagi di sini: hex Int overflow pada `: Int =`, import `ShortcutQuery` yang salah, siklus Dagger `@Provides` (provider mengambil tipe yang sama), Compose `Path` di `android.graphics.Canvas` (pakai `createAndroidSquirclePath()`), Hilt vs Kotlin metadata (Hilt 2.52 maks metadata 2.1.0 vs Kotlin 2.2.20 -> Hilt 2.53.1), Backdrop vs compileSdk (2.0.0+ butuh compileSdk 37, pin 2.0.0-alpha03), dan false positive KDoc di cross-reference check.
- **Import fungsi member sebagai top-level (validator tidak menangkap)** — Run 46597938406 (commit 7f5cf1f8, Wave 1 v1.1.0) gagal di `:app:compileReleaseKotlin`: `HomeScreen.kt:41:42 Unresolved reference 'awaitPointerEvent'` + `42:42 'awaitPointerEventScope'`. Penyebab: keduanya BUKAN fungsi top-level — `awaitPointerEvent` adalah member dari interface `AwaitPointerEventScope` dan `awaitPointerEventScope` adalah member dari interface `PointerInputScope` (terverifikasi dari `compose/ui/ui/api/current.txt` di AOSP); keduanya dipanggil langsung dari receiver scope di dalam `pointerInput { }`, tanpa import. Perbaikan: hapus kedua baris import. Pola ini sudah jadi rule deterministik di `verify_kotlin_syntax.py` (`KNOWN_BAD_IMPORTS`) — validator sekarang menangkapnya sebelum push.
- **Nullable chain `?.` tidak menular ke rantai berikutnya** — Run 46605274835 (commit 0aa26bf4, Wave 4 v1.1.0) gagal di `:app:compileReleaseKotlin`: `HomeScreen.kt:179:66 Only safe (?.) or non-null asserted (!!.) calls are allowed on a nullable receiver of type 'Offset?'` (6x). Penyebab: `firstChange?.position.x` — `firstChange` nullable membuat `?.position` bertipe `Offset?`, dan `.x` di atasnya butuh `?.` lagi. Perbaikan: `firstChange?.position?.x` / `?.y` (tiap tingkat nullable butuh `?.` sendiri). Validator tidak menangkap nullability seperti ini — periksa rantai `?.` secara manual bila mengakses properti dari nilai nullable.
- **Modifier.weight di luar ColumnScope/RowScope** — Run 46578948814 (commit 42b6d196) gagal di `:app:compileReleaseKotlin`: `HomeScreen.kt:185 Unresolved reference 'weight'`. Penyebab: `HomeSkeletonGrid` dipisah jadi fungsi `@Composable` sendiri sehingga `Modifier.weight(1f)` di dalam `LazyVerticalGrid` tidak lagi berada dalam `ColumnScope` (weight hanya tersedia sebagai extension RowScope/ColumnScope). Perbaikan: beri parameter `modifier: Modifier = Modifier` pada fungsi skeleton, terapkan `.weight(1f)` di call site yang masih di dalam `Column`.
- **Import dari package yang salah (validator tidak menangkap)** — Run 46583337183 (commit ec6c92ac, Fase 3) gagal di `:app:compileReleaseKotlin`: `HomeScreen.kt:34 Unresolved reference 'Velocity'` + `'onPostFling' overrides nothing`. Penyebab: `import androidx.compose.ui.geometry.Velocity` — class `Velocity` untuk `NestedScrollConnection.onPostFling` ada di `androidx.compose.ui.unit.Velocity`, bukan `geometry` (di `geometry` hanya ada `Offset`). Perbaikan: ganti import ke `androidx.compose.ui.unit.Velocity`. CELAH VALIDATOR: `verify_kotlin_syntax.py` lolos 0 hard error dengan import salah ini (ia hanya memeriksa class yang direferensikan punya baris import, bukan package-nya benar) — bila menulis API Compose baru, periksa package import secara manual, terutama class yang namanya mirip di beberapa package (`Velocity`, `Offset`, `Rect`, `Size`).
- **Import `dagger.hilt.EntryPointAccessors` salah package + `toBitmap` sebagai fungsi biasa** — Run 46600718028 (commit 2a31639a, Wave 2 v1.1.0) gagal di `:app:compileReleaseKotlin`: `Glass.kt:34 Unresolved reference 'EntryPointAccessors'` (import `dagger.hilt.EntryPointAccessors` — kelas itu tidak ada di package `dagger.hilt`; yang benar `dagger.hilt.android.EntryPointAccessors`) dan `WallpaperRepository.kt:214-215 Cannot infer type / Unresolved reference 'toBitmap'` (`toBitmap` adalah fungsi EKSTENSI `Drawable.toBitmap(w, h)` dari `androidx.core.graphics.drawable`, bukan fungsi top-level — pemanggilan `toBitmap(drawable, w, h)` tidak ada). Perbaikan: betulkan package import; panggil `drawable.toBitmap(width, height)` dengan import ekstensinya; ganti runCatching dengan try/catch. Pola import salah package ini sudah jadi rule validator (`KNOWN_BAD_IMPORTS`: `dagger.hilt.EntryPointAccessors`).
- **Resolusi plugin Hilt 2.53.1 gagal di attempt 1, lolos di attempt 2 (transient)** — Run 46579721961 (commit 7f70809f) attempt 1 gagal di 11 detik: `Plugin [id: 'com.google.dagger.hilt.android', version: '2.53.1'] was not found`. Artefak marker + plugin jar 2.53.1 terverifikasi ADA di Maven Central (HTTP 200) — bukan artefak hilang. Rerun via API `POST /actions/runs/<id>/rerun-failed-jobs` (201) lolos resolusi plugin dan lanjut sampai `hiltJavaCompileRelease`. Kesimpulan: gangguan jaringan/cache Gradle sesaat di runner, BUKAN versi salah. Bila terulang: rerun dulu sebelum mengubah versi.

## Pola Kegagalan Push (GitHub git-data API, 2026-12-01)
- **Flat POST /git/trees + base_tree menghilangkan subtree** — Push Wave 2 (58 file) membuat commit 6275cb27/8403999d tapi PATCH ref selalu gagal: 422 `Object does not exist`, lalu 500. Diagnosis: GET rekursif tree 943be612 menunjukkan 6 subtree 404 saat diambil satu per satu (`app/src/main`, `app/src/main/java`, `app/src/main/java/com/arbdevai`, `.../slauncher/data`, `.../ui/home`, `.../ui/theme`) — flat POST mengembalikan root tree yang mereferensikan subtree yang tidak pernah tersimpan GitHub. Commit dengan tree lama (probe 45a1de6b) bisa di-PATCH (200), commit dengan tree baru selalu gagal — isolasi A/B membuktikan tree-nya yang rusak, bukan pesan commit. Perbaikan: bangun tree bottom-up — POST tiap direktori dari yang terdalam ke root (SHA hasil identik, git content-addressed), lalu buat commit + PATCH; PATCH ke 42b6d196 berhasil 200. Helper `github_pat_slauncher.py` sudah diperbaiki: `create_tree_bottom_up()` + `patch_ref_with_retry()` (3x, jeda 30 dtk untuk 422/500). Jangan kembali ke flat POST + base_tree.
- **Catatan**: GET /git/trees untuk 6 subtree itu tetap 404 bahkan SETELAH bottom-up rebuild + PATCH sukses — GET tersebut bukan sumber kebenaran; yang menentukan adalah PATCH ref berhasil dan `verify` menunjukkan head baru.

## Rilis v1.0.0 (2026-12-01)

- Commit `Release v1.0.0` (pesan diawali persis itu — memicu step "Check for Release" di workflow, tag v1.0.0 diekstrak dari pesan commit) push via PAT helper. Hash: 964499312e7816667175df6f023390372ff6d26a. URL: https://github.com/arbdevai/slauncher/commit/964499312e7816667175df6f023390372ff6d26a
- CI rilis: run 46587270869 SUCCESS (https://github.com/arbdevai/slauncher/actions/runs/46587270869) — semua step hijau termasuk "Check for Release", "Generate professional zero-emoji release notes", "Publish tagged release".
- GitHub Release TERBIT: https://github.com/arbdevai/slauncher/releases/tag/v1.0.0 (tag v1.0.0, bukan draft, bukan prerelease, dibuat 2026-12-01T06:01:25Z). Aset APK (5 file, format `Slauncher-{abi}-v1.0.0.apk`): Slauncher-arm64-v8a-v1.0.0.apk (48.704.497 byte), Slauncher-armeabi-v7a-v1.0.0.apk (48.703.586), Slauncher-universal-v1.0.0.apk (48.726.086), Slauncher-x86-v1.0.0.apk (48.704.559), Slauncher-x86_64-v1.0.0.apk (48.704.393).
- Workflow `.github/workflows/build-apk.yml`: rename APK ke `Slauncher-{abi}-v<version>.apk`, step "Generate professional zero-emoji release notes" (`.github/scripts/generate_release_notes.py` -> `RELEASE_NOTES.md`), step "Publish tagged release" (softprops/action-gh-release@v2, tag v1.0.0, files `app/build/outputs/apk/release/*.apk`).
- R8 TETAP MATI di v1.0.0 (lihat "Keputusan R8 (Fase 4)"). versionCode 10000, versionName 1.0.0 — tidak diubah di commit rilis.

## Gesture Recent / Quickstep (Wave 1 v1.1.0, 2026-12-01)

### Jalur yang dipilih (hasil riset)
- Aplikasi launcher biasa TIDAK bisa memakai jalur Quickstep Launcher3
  (OverviewCommandHelper / SystemUiProxy / IOverviewProxy / animasi
  Recents): SystemUI hanya mengikat service Quickstep milik komponen
  recents di config sistem (`config_recentsComponentName`, bawaan
  `com.android.launcher3`); memanggil IStatusBarService butuh izin
  signature|privileged `STATUS_BAR_SERVICE`; refleksi
  `toggleRecentApps()` hilang sejak Nougat; `getRecentTasks()` hanya
  mengembalikan task sendiri sejak API 21.
- Satu-satunya API publik: `AccessibilityService.performGlobalAction
  (GLOBAL_ACTION_RECENTS)`, opt-in. Gesture navigasi sistem (swipe up
  + tahan) sudah ditangani SystemUI sendiri saat Slauncher jadi
  launcher default, jadi gesture in-app hanya relevan untuk navigasi
  3 tombol. Quickstep penuh (animasi transisi, preload) butuh
  install privileged / overlay QuickSwitch (root) — di luar scope.
- Aksi ini toggle: bila overview sedang terbuka, aksi yang sama
  menutupnya.

### Implementasi
- `core/recents/SlauncherRecentsService.kt` — AccessibilityService,
  hanya `performGlobalAction(GLOBAL_ACTION_RECENTS)`; `onAccessibilityEvent`
  kosong; daftar ke RecentsManager via Hilt EntryPoint.
- `core/recents/RecentsManager.kt` — @Singleton: register/unregister
  service, `openRecents()`, `isServiceEnabled()` (AccessibilityManager,
  bandingkan `info.id` dengan `flattenToShortString()`), intent ke
  Pengaturan Aksesibilitas.
- `ui/home/RecentsGestureTracker.kt` — arm saat overscroll kumulatif
  >= 48dp, timer tahan 375ms di-restart tiap gerakan (yang dihitung
  diamnya jari), fire sekali bila jari masih menempel.
- `ui/home/HomeScreen.kt` — tracker hanya diberi makan dari sisa scroll
  `onPostScroll` (bukan drag mentah); pengamat pointer kedua yang tidak
  mengonsumsi event; drawer (72dp) membatalkan timer; `consumeFired()`
  mereset sisa scroll supaya tidak pemicu ganda.
- Settings: `recentsGestureEnabled` (DataStore, default mati) +
  section "Aplikasi terkini" di SettingsScreen (status aktif/tidak +
  deep-link aksesibilitas); ikut backup/restore JSON.
- Konfigurasi service seminimal mungkin (res/xml/
  recents_accessibility_service_config.xml): eventTypes tidak
  dicantumkan (default framework 0 — nilai `typeNone` TIDAK valid di
  AOSP attrs.xml dan akan menggagalkan aapt), `canRetrieveWindowContent
  =false`, `canPerformGestures=false`.
- Verifikasi sintaks: verify_kotlin_syntax.py 0 hard error (55 file
  Kotlin, 10 XML).

### Smoke test (jalankan di HP)
- [ ] Aktifkan gesture di Settings > Aplikasi terkini, aktifkan
  "Slauncher Recent" di Pengaturan > Aksesibilitas; status jadi aktif.
- [ ] Navigasi 3 tombol: geser ke atas lalu tahan ~0,4 detik di Home
  membuka overview sistem; geser cepat tetap membuka drawer (bukan
  recent); lepas cepat setelah overscroll pendek tidak membuka recent.
- [ ] Navigasi gestur sistem: swipe up + tahan bawaan sistem tetap
  membuka overview (bukan dari Slauncher).
- [ ] Scroll grid biasa, double-tap kunci layar, long-press menu, dan
  swipe bawah ke search tidak terganggu dan tidak memicu recent.
- [ ] Matikan service aksesibilitas: gesture Recent tidak melakukan
  apa-apa (tidak crash). Nyalakan lagi: gesture kembali berfungsi.
- [ ] Nilai 48dp / 375ms: cek di tangan apakah arm terlalu sensitif
  atau tahan terasa lama; sesuaikan bila perlu.

## Wave 2 — Wallpaper + Home Favorit + Drawer 5x5 + Animasi Vertikal (v1.1.0, 2026-12-01)

### Wallpaper hitam (diagnosis + perbaikan)
- Penyebab: `WallpaperBackground` lama memanggil `WallpaperManager.drawable?.toBitmap()` tanpa ukuran — bila drawable sistem punya intrinsic size -1 / bukan BitmapDrawable, `toBitmap()` melempar dan `runCatching` mengembalikan null → fallback hitam OLED. Sesuai screenshot user.
- `data/wallpaper/WallpaperRepository.kt` (@Singleton): load sistem dengan ukuran piksel layar eksplisit (`currentWindowMetrics`, fallback displayMetrics) lewat Canvas; cadangan `getWallpaperFile(FLAG_SYSTEM)` + decode inSampleSize; Log.d tag `SlauncherWallpaper` (kelas drawable, intrinsic size, hasil load) untuk konfirmasi di HP; StateFlow bitmap + luminance + source; reload dari DataStore dengan generation counter.
- Picker di Settings (3 sumber, tanpa izin baru — SET_WALLPAPER TIDAK ditambahkan karena picker hanya mengubah latar di dalam Slauncher): sistem, bawaan (4 gradien netral generate di kode: Grafit, Kabut, Arang, Abu), gambar sendiri (SAF GetContent → JPEG kualitas 85 di `filesDir/wallpaper/custom.jpg`; bila file hilang, fallback ke sistem, bukan hitam).
- Luminance: sampel 32x32, L = 0.2126R + 0.7152G + 0.0722B (Rec.709, gamma-space), ambang 0.5. `LocalWallpaperLuminance` di Glass.kt: fallback alpha kaca 0.45 → 0.68 bila wallpaper terang (SOLID tetap 0.92), border alpha 0.45 → 0.62, scrim hitam 0.22 di atas wallpaper terang. Nilai lens/blur tidak disentuh.
- Microcopy hapus folder diperbaiki: aplikasi non-favorit kembali ke drawer (bukan grid Home).

### Home baru + drawer 5x5 + animasi
- Home: hanya favorit + folder + widget + dock. `favoriteApps` di SettingsRepository (DataStore); default favorit = 4 aplikasi default dock (telepon/pesan/browser/kamera); kelola dari long-press (Tambah/Hapus favorit); aplikasi di folder tidak bisa jadi favorit; hidden tetap disembunyikan; empty state bila belum ada favorit.
- Drawer: LazyVerticalGrid 5 kolom + GlassSearchBar filter live via FuzzySearch yang sudah ada (query kosong = alfabetis penuh); skeleton grid; menu long-press hoisted + aksi favorit; WallpaperBackground ditambahkan di belakang grid (untuk refraksi search bar).
- SlauncherNav: transisi per-route — drawer slide vertikal (naik dari bawah, pop turun), search/settings fade; tidak ada lagi slide horizontal.
- Backup: `favoriteApps`, `wallpaperSource`, `wallpaperBuiltinId` (nullable); file gambar custom TIDAK ikut di JSON — restore custom tanpa file jatuh ke wallpaper sistem.
- Wiring Wave 1 (NestedScrollConnection + RecentsGestureTracker) tidak disentuh; validator 0 hard error (56 file Kotlin, 10 XML).

## Smoke Test Wave 2 (v1.1.0 — wallpaper + Home baru + drawer 5x5 + animasi vertikal)
Jalankan di Pixel 9 Pro XL (refraksi) dan Redmi 9C (mode solid).
- [ ] Wallpaper sistem: Home menampilkan wallpaper sistem (bukan hitam polos); cek logcat tag SlauncherWallpaper (kelas drawable, intrinsic size, hasil load).
- [ ] Wallpaper bawaan: Settings > Wallpaper > pilih Grafit / Kabut / Arang / Abu — Home + Search langsung berubah, tanpa restart.
- [ ] Wallpaper sendiri: Settings > Wallpaper > Pilih gambar — pilih foto dari galeri; Home memakai foto itu; tutup paksa aplikasi lalu buka lagi — foto tetap dipakai.
- [ ] Wallpaper terang: pilih Kabut — teks label dan isi dock/search bar tetap terbaca (kaca lebih opak, scrim gelap); kembali ke Grafit — kaca kembali seperti semula.
- [ ] Wallpaper gelap: pilih Arang — tidak ada scrim, kaca seperti semula.
- [ ] Favorit tambah: drawer > long-press aplikasi > Tambah ke favorit — aplikasi muncul di grid Home.
- [ ] Favorit hapus: Home > long-press favorit > Hapus dari favorit — aplikasi hilang dari Home, tetap ada di drawer.
- [ ] Favorit default: hapus data aplikasi (atau instal baru) — Home terisi 4 favorit default (telepon, pesan, browser, kamera bila ada).
- [ ] Favorit vs folder: tambah favorit ke folder — aplikasi hilang dari grid favorit; keluarkan dari folder — aplikasi TIDAK kembali ke grid (bukan favorit lagi) kecuali ditambah manual.
- [ ] Favorit vs hide: sembunyikan aplikasi favorit — hilang dari Home dan drawer; tampilkan lagi dari Settings — kembali jadi favorit.
- [ ] Drawer 5x5: buka drawer — grid 5 kolom ikon + label, scroll vertikal mulus; semua aplikasi ada (tidak ada yang hilang vs sebelum Wave 2).
- [ ] Filter drawer: ketik di bilah pencarian drawer — grid terfilter live; ketik typo kecil/singkatan — hasil relevan tetap muncul paling atas; hapus ketikan — daftar alfabetis penuh kembali.
- [ ] Drawer long-press: menu muncul (Luncurkan, Info, Hapus instalasi, Tambah ke favorit, Tambah ke folder, Sembunyikan); tiap aksi bekerja.
- [ ] Animasi drawer: buka drawer dari Home (tombol grid / geser ke atas) — drawer naik dari bawah; tekan kembali — drawer turun ke Home; tidak ada lagi slide horizontal di rute mana pun.
- [ ] Gesture Home utuh: geser ke atas di ujung bawah grid membuka drawer; geser ke bawah membuka search; double-tap kunci layar; geser ke atas + tahan membuka Recent (bila aktif) — semua seperti sebelum Wave 2.
- [ ] Widget + folder utuh: tambah/hapus/resize widget; buat/buka/ganti nama/hapus folder; tambah/keluarkan aplikasi dari folder.
- [ ] Backup/restore: buat backup, ubah favorit + wallpaper, restore — favorit dan pilihan wallpaper kembali. Catatan: wallpaper "Gambar sendiri" TIDAK ikut ter-backup (file tidak ada di JSON) — setelah restore di perangkat lain, sumber custom jatuh ke wallpaper sistem.

## Wave 3 — Ikon Kaca + Tuning Liquid Glass (v1.1.0, 2026-12-01)

### Ikon kaca beneran (IconEngineImpl.kt, AppIcon.kt, IconCache.kt)
- Plate solid `0xFF1E1E1E` penuh diganti plate KACA translusen: isi squircle semi-transparan + sheen putih di separuh atas (LinearGradient putih → transparan, di-clip ke plate) + border putih tipis (lebar 1,2% sisi plate, min 1 px). Bitmap ARGB_8888 + PNG mempertahankan alpha, jadi wallpaper di belakang ikon terlihat menembus plate saat bitmap digambar di atasnya.
- Opasitas plate mengikuti PERANGKAT, bukan mode kaca (bitmap di-render sekali dan di-cache; mode kaca bisa berubah saat runtime tanpa render ulang): kaca alpha isi 0.55 / border 0.30 / sheen 0.20; frosted low-RAM alpha isi 0.88 / border 0.38 / sheen 0.14. Aturan low-RAM sama dengan `GlassCapabilities` (<= 4 GB / `isLowRamDevice`).
- BATASAN (bukan refraksi live): ikon di-render sekali jadi bitmap lalu di-cache, jadi plate TIDAK membiaskan wallpaper secara geometris real-time seperti `GlassSurface` (shader AGSL atas lapisan backdrop yang direkam). Yang dicapai adalah translusensi + sheen + border. Refraksi geometris per ikon butuh shader per item di Compose (biaya render per baris grid/drawer) dan sengaja tidak dilakukan.
- Placeholder `AppIcon.kt` diselaraskan: bukan lagi kotak solid `0xFF1E1E1E`, melainkan plate kaca yang sama (isi + border + sheen separuh atas) dengan konstanta yang SAMA dari `IconEngineImpl` (satu sumber kebenaran) dan aturan frosted yang sama — placeholder dan ikon hasil render identik, tanpa kedipan solid saat ikon selesai dimuat. Ukuran/layout tidak berubah.
- Invalidasi cache lama: `IconCache.cacheKey` sekarang menyertakan `CACHE_KEY_VERSION` (v1 = plate solid, v2 = plate kaca). Bitmap lama tidak pernah kena-hit lagi karena kuncinya berbeda; file lama terhapus sendiri oleh `trimToSize` sebagai file tertua saat total cache melewati 64 MB. Tidak ada migrasi dan tidak ada clear penuh — ikon di-render ulang secara malas saat tampil setelah update. Cache memori (LRU) mati bersama proses, jadi tidak perlu versi. Kunci cache tetap mencakup package/versionCode/pack/ukuran seperti sebelumnya.
- Shimmer skeleton (`SkeletonComponents.kt`) dinetralkan: warna lama 0xFF2B2020/0xFF3F3030 (gelap) dan 0xFFF1E6E5 (terang) punya tint merah; sekarang true neutral 0xFF232323/0xFF3A3A3A dan 0xFFF0F0F0/0xFFFFFFFF. Hanya warna, layout tidak berubah.
- SISA DI LUAR SCOPE (tidak disentuh Wave 3): slot ikon kosong mini-grid folder di `FolderGridItem.kt:104` (`FolderMiniIcon`, app == null) masih memakai kotak solid `0xFF1E1E1E` — perlu penyelarasan yang sama di wave berikutnya karena file itu di luar scope Wave 3.

### Liquid Glass — refraksi di semua permukaan (Glass.kt)
- Audit token: SEMUA permukaan kaca memakai `drawBackdrop` di mode refraksi/blur — GlassDock (Home), GlassSearchBar (drawer + search), GlassSheet (FolderSheet), GlassFolder (FolderGridItem) — semuanya lewat `GlassSurface`; tidak ada permukaan kaca yang tertinggal solid diam-diam. Satu-satunya pengecualian yang memang tidak bisa: menu long-press (`GlassMenuContainerColor`/`GlassMenuBorder`) tampil di jendela popup terpisah sehingga koordinat backdrop tidak memetakan — tetap frosted (catatan sejak Fase 2), tapi bordernya kini memakai kuas edge light yang sama dengan mode solid, dan alpha wadahnya naik 0.88→0.92 di wallpaper terang.
- Highlight + shadow shader: Backdrop alpha03 MENYEDIAKAN keduanya (`Highlight`/`HighlightStyle.Default`, `Shadow`) dan `drawBackdrop` selama ini memakainya secara implisit lewat default. Wave 3 membuatnya EKSPLISIT dan di-tune: `GlassHighlight` (lebar 1 dp dari 0.5, blur 0.5 dp, alpha 0.9, putih 0.6, sudut cahaya 45°, falloff 1) untuk semua token; `Shadow.Default` untuk dock/search/folder; sheet memakai `GlassSheetShadow` (radius 32 dp, offset y 6 dp, hitam 0.14) karena paling luas. Di mode BLUR (API 31-32, tanpa RuntimeShader) shader sudut highlight tidak aktif dan jatuh ke garis polos dengan warna/blur yang sama — edge light tetap ada. `InnerShadow` sengaja TIDAK dipakai (menggelapkan rim dalam tempat konten duduk).
- Mode SOLID (Redmi 9C): tanpa shader, edge light diganti overlay Compose — border gradien vertikal (`glassEdgeLightBrush`: putih 0.28 atas → 0.08 tengah → 0.16 bawah) + sheen putih 0.10 di 28 dp atas (di BAWAH konten, hanya menint permukaan) + bayangan jatuh 12 dp. Permukaan tetap terbaca: alpha solid 0.92 tidak diubah. Ambang low-RAM di `GlassCapabilities.resolveGlassMode` TIDAK diubah.
- Nilai baru (dari semantik shader + referensi Backdrop, BELUM dicek visual — smoke test Wave 3): lens membiaskan pita sedalam `refractionHeight` dari tepi, geseran maks `refractionAmount` di tepi mengecil mengikuti `circleMap`; rasio amount/height 0.5 dipertahankan di semua token; zona datar tengah = tinggi permukaan − 2×height. Dock 28/14 blur 20 → 20/10 blur 16; search 24/12 blur 16 → 16/8 blur 12; sheet 32/16 blur 20 → 28/14 blur 16; folder 28/14 blur 20 → 20/10 blur 16. Blur diturunkan karena blur diterapkan SEBELUM lens dalam rantai efek (lens mengambil backdrop yang sudah di-blur sebagai input `content` shader) — blur berat + lens kuat melunakkan rim dua kali. Tint gelap 0.45→0.35 (tint digambar DI ATAS backdrop hasil refraksi, jadi refraksi lebih terlihat); tint wallpaper terang 0.68 + scrim 0.22 dan solid 0.92 TIDAK diubah. Border gelap 0.45→0.50, border terang 0.62 tetap. Adaptasi luminance Wave 2 (`LocalWallpaperLuminance`, ambang 0.5) dipertahankan utuh.
- File yang diubah Wave 3: `app/src/main/java/com/arbdevai/slauncher/ui/theme/Glass.kt`, `app/src/main/java/com/arbdevai/slauncher/core/icons/IconEngineImpl.kt`, `app/src/main/java/com/arbdevai/slauncher/core/icons/IconCache.kt`, `app/src/main/java/com/arbdevai/slauncher/ui/components/AppIcon.kt`, `app/src/main/java/com/arbdevai/slauncher/ui/components/SkeletonComponents.kt`, `docs/STATE.md` (bagian ini + smoke test). TIDAK disentuh: HomeScreen.kt, DrawerScreen.kt, SlauncherNav.kt, WallpaperRepository.kt, SettingsScreen.kt, core/recents/*, RecentsGestureTracker.kt, GlassCapabilities.kt, SquircleShape.kt, versionCode/versionName.

## Smoke Test Wave 3 (v1.1.0 — ikon kaca + tuning Liquid Glass)
Jalankan di Pixel 9 Pro XL (refraksi) dan Redmi 9C (mode solid), setelah update dari build Wave 2 (bukan instal baru) supaya invalidasi cache lama teruji.
- [ ] Ikon kaca (Pixel): wallpaper di belakang tiap ikon terlihat menembus plate (bukan kotak solid); tepi atas ikon lebih terang (sheen); border tipis terlihat; isi ikon tetap 70% dan terbaca.
- [ ] Ikon kaca (Redmi 9C): plate lebih opak (frosted) tapi tetap ada border + highlight, bukan solid datar; ikon tetap terbaca di atas wallpaper ramai.
- [ ] Cache lama terbuang: setelah update dari Wave 2, TIDAK ADA ikon yang masih ber-plate solid — semua ikon me-render ulang ke plate kaca (cek Home, drawer, folder, search). Bila ada ikon solid tersisa, itu bug invalidasi.
- [ ] Placeholder: saat scroll cepat di drawer (ikon belum termuat), placeholder tampil sebagai plate kaca (bukan kotak solid) dan tidak bergeser layout saat ikon selesai dimuat.
- [ ] Refraksi dock (Pixel): wallpaper di belakang dock membias di tepi (rim), tengah dock relatif datar; ikon dock tidak terdistorsi.
- [ ] Refraksi search bar (Pixel): ketik di bilah pencarian drawer/search — teks tetap terbaca, wallpaper membias di tepi bar.
- [ ] Refraksi sheet + folder (Pixel): buka sheet folder — wallpaper membias di rim sheet; tile folder di Home membias; isi sheet tetap terbaca.
- [ ] Highlight tepi (Pixel): tepi atas dock/sheet/search bar lebih terang dari tepi bawah (cahaya 45°); di wallpaper terang maupun gelap.
- [ ] Wallpaper terang (Pixel): pilih Kabut — teks di atas dock/search/sheet tetap terbaca (tint 0.68 + scrim); kembali ke Grafit — kaca kembali transparan.
- [ ] Fallback solid (Redmi 9C): dock/sheet/search/folder solid 0.92 + border gradien + sheen atas + bayangan jatuh; semua teks terbaca; tidak ada kaca mentah transparan.
- [ ] Menu long-press: buka di Home/drawer/search — wadah frosted dengan border edge light; di wallpaper terang lebih opak.
- [ ] Nilai lens/blur/alpha (KETERBATASAN, dicatat sejak Fase 2, di-tune ulang Wave 3): nilai baru (dock 20/10 blur 16, search 16/8 blur 12, sheet 28/14 blur 16, folder 20/10 blur 16, tint gelap 0.35) sudah enak dilihat atau perlu disesuaikan? Catat nilai final bila diubah.
- [ ] Regresi: favorit, drawer 5x5, search, settings, folder sheet, long-press menu, gesture, wallpaper picker — semua seperti sebelum Wave 3, hanya tampilan kaca/ikon yang berubah.

## Wave 4 — Diagnosis + Perbaikan Ghost Touch (v1.1.0, 2026-12-01)

Laporan user: layar bereaksi seolah disentuh padahal tidak (ghost touch) saat memakai Slauncher. Tidak ada perangkat di VM, jadi diagnosis definitif butuh log dari HP — Wave 4 melakukan audit kode jalur gesture, memperbaiki yang terbukti bermasalah, dan menambahkan logger sentuhan sementara untuk diagnosis on-device.

### Audit jalur gesture — hasil per jalur
- **(a) Sisa scroll/fling (NestedScrollConnection) — BERMASALAH, 3 bug terbukti.** (1) `onPostScroll` lama tidak memeriksa `source`: sisa scroll dari fling (`NestedScrollSource.Fling`, jari sudah terangkat) ikut diakumulasi ke `pendingUp`/`pendingDown` dan bisa melewati ambang 72dp — fling grid biasa yang mencapai ujung membuka drawer/search SETELAH jari terangkat (HomeScreen.kt lama:103-134, tanpa cek `source`). (2) `pendingUp`/`pendingDown` tidak pernah di-reset saat jari terangkat: overscroll parsial menumpuk lintas gesture (50dp + angkat jari + 30dp di gesture berikut = drawer terbuka dari sapuan kecil). (3) `onPostScroll` (drag melewati ambang) + `onPostFling` (velocity > 1000 px/dtk) bisa memanggil `onOpenDrawer`/`onOpenSearch` DUA KALI dalam satu gesture, dan `SlauncherNav.navigate("drawer"/"search")` tanpa `launchSingleTop` (SlauncherNav.kt:60,63 — file ini tidak boleh diubah) mendorong DUA salinan ke back stack: tekan kembali dari drawer kembali ke drawer — persis gejala "drawer terbuka sendiri". Perbaikan: lihat "Perbaikan" di bawah.
- **(b) Timer tahan RecentsGestureTracker — SEBAGIAN BESAR BENAR, 2 celah terbukti.** Gating timer sudah benar: `delay(375ms)` lalu fire hanya bila `armed && pointerDown && !fired`; disarm di `onPointerUp`, `onOverscrollDown`, ambang drawer, dan `onPostFling`. Celah: (1) `pointerDown` hanya di-reset oleh `onPointerUp` — bila korutin pengamat pointer dibatalkan/di-dispose saat jari menempel, `pointerDown` macet `true` dan overscroll non-sentuh (fling, lihat (a)) bisa menembakkan timer tanpa jari di layar. (2) `fired` tetap `true` bila `onOpenRecents()` gagal (gesture mati / service tidak aktif) sampai ada event scroll berikutnya yang memanggil `consumeFired()` — tracker macet mati antar gesture. Perbaikan: `resetPointerState()` + `try/finally` di pengamat pointer; `onPointerUp` kini juga membersihkan `fired`.
- **(c) Double-tap (detectTapGestures) — LOLOS, bukan penyebab.** Framework: `onDoubleTap` hanya fire setelah tap kedua (down+up) dalam timeout; tap tunggal + scroll tidak bisa memicunya karena down kedua dikonsumsi scroll (`awaitSecondDown` null). Satu-satunya pemicu adalah dua tap nyata di area kosong (tap item dikonsumsi `combinedClickable`). Tidak diubah.
- **(d) combinedClickable long-press vs tap — LOLOS, bukan penyebab.** Framework menjamin eksklusif: `onLongClick` mengonsumsi press, `onClick` tidak fire setelahnya. Keempat pemakaian (`AppGridItem`, `FolderGridItem`, `SearchRow`, `WidgetHostItem`) memakai `combinedClickable` polos tanpa penanganan press sendiri — tidak ada jalur double-fire di kode. Tidak diubah. Catatan: long-press folder sengaja membuka sheet (sama dengan tap) — desain, bukan bug.
- **(e) Navigasi/launch dari event bukan-pengguna — LOLOS, bukan penyebab.** Grep semua pemanggil `launch`/`onOpenDrawer()`/`onOpenSearch()`/`openRecents()`/`lockNow()`: semuanya dari callback klik/gesture atau launcher aktivitas pengguna. `LaunchedEffect` yang ada hanya cek update diam-diam (MainActivity), fokus + keyboard (SearchScreen), dan refresh status admin/service (SettingsScreen) — tidak ada yang bernavigasi. `HomeViewModel.init` hanya menulis default DataStore (favorit/dock) — tidak ada navigasi. Tidak ada `scrollToItem`/`animateScrollToItem` (scroll programatik) di repo. Tidak diubah.
- **Kemungkinan di luar kode (tidak bisa dipastikan tanpa perangkat):** panel sentuh hardware (sentuhan hantu dari digitizer/casing/charger), atau event pointer palsu dari sistem. Yang harus dilihat di log: event `press`/`move`/`release` dari `pointer-observer` yang muncul padahal jari tidak menyentuh layar, diikuti handler yang bereaksi (`tap-item`, `nested-scroll buka-drawer/search`, `double-tap`, `recents-tracker fire`). Bila log menunjukkan event pointer tanpa sentuhan fisik = hardware/sistem; bila log menunjukkan handler bereaksi TANPA event pointer sebelumnya = bug software tersisa.

### Perbaikan (hanya yang terbukti dari audit)
- `ui/home/HomeScreen.kt` — `NestedScrollConnection` anonim diganti kelas bernama `HomeGestureScrollConnection` dengan 3 penjaga: (1) hanya `NestedScrollSource.Drag` yang dihitung menuju ambang drawer/search dan meng-arm tracker; sisa scroll fling/non-drag diabaikan dan pending-nya dibuang (dicatat logger sebagai `fling-scroll-diabaikan` bila ada pending yang dibuang); (2) `pendingUp`/`pendingDown` di-reset saat jari terangkat (`onGestureEnd`, dari Release pengamat pointer) dan saat sentuhan baru dimulai (`onGestureStart`, dari Press); (3) satu navigasi per gesture (`navigationFired`): dibuka lagi hanya saat Press baru; membuka Recent dari gesture yang sama (via `consumeFired()`) juga mengunci navigasi drawer/search dari gesture itu. `onPostFling` juga mereset pending. Perilaku normal tidak berubah: sapuan drag melewati 72dp tetap membuka drawer/search, fling cepat (> 1000 px/dtk) tetap membuka drawer/search — hanya tidak dua kali dan tidak dari momentum setelah jari terangkat.
- `ui/home/HomeScreen.kt` (pengamat pointer) — Press kini juga memanggil `onGestureStart()`, Release memanggil `onGestureEnd()`; kunci pointerInput ditambah `nestedScrollConnection` (restart pengamat bila koneksi dibuat ulang); seluruh loop dibungkus `try/finally` yang memanggil `recentsTracker.resetPointerState()` + `onGestureEnd()` bila korutin dibatalkan.
- `ui/home/RecentsGestureTracker.kt` — `onPointerUp()` kini juga membersihkan `fired`; `resetPointerState()` baru (dipanggil dari `finally` pengamat pointer); log arm/fire/disarm (disarm hanya dicatat bila ada timer yang benar-benar dibatalkan).
- **TIDAK disentuh (audit lolos):** `detectTapGestures` double-tap, `combinedClickable` di semua item, `SlauncherNav.kt`, `IconEngineImpl.kt`, `Glass.kt`, `WallpaperRepository.kt`, `versionCode`/`versionName`.

### Logger sentuhan sementara (alat diagnosis, BUKAN fitur produk)
- `core/touch/TouchLogger.kt` (BARU) — object singleton: ring buffer 200 event terakhir + logcat tag `SlauncherTouch`. Per event: jam (`HH:mm:ss.SSS`), uptime, handler, aksi, x/y bila tersedia, detail singkat. TIDAK merekam isi layar, teks, atau nama aplikasi. MATI default: `log()` langsung kembali bila tidak aktif (satu baca volatile — nol overhead saat mati).
- `data/settings/SettingsRepository.kt` — `touchLoggingEnabled` (DataStore `touch_logging_enabled`, default false) + setter. Sengaja TIDAK ikut backup/restore JSON (sakelar diagnosis per perangkat).
- `ui/settings/SettingsViewModel.kt` — `setTouchLoggingEnabled()` (simpan + terapkan langsung ke TouchLogger), `touchLogText` (50 event terakhir), `refreshTouchLog()`, `clearTouchLog()`.
- `ui/settings/SettingsScreen.kt` — section "Diagnosis sentuhan (sementara)": sakelar + penjelasan + (bila menyala) tampilan 50 event terakhir (monospace, maks 320dp, muat ulang otomatis tiap 2 detik) + tombol Muat ulang / Salin / Bersihkan.
- `ui/home/HomeViewModel.kt` — sinkronisasi `TouchLogger.setEnabled` dari DataStore (distinctUntilChanged), pola sama dengan icon pack: logger hidup setelah proses restart dengan sakelar menyala, mati total saat sakelar dimatikan.
- Titik pencatatan: pointer-observer (press/move throttled 150ms/release + jumlah pointer), nested-scroll (buka-drawer/search, fling-scroll-diabaikan, fling-diabaikan), double-tap (double-tap/lock-screen/fallback-search), recents-tracker (arm/fire/disarm), tap-item / tap-folder / tap-search (tap, long-press — tanpa koordinat karena `onClick` tidak membawanya; korelasi lewat waktu + event press/release).
- Contoh baris log: `15:04:22.318 uptime=12345678 pointer-observer press x=540 y=1200 pointers=1` ; `15:04:22.700 uptime=12346060 nested-scroll buka-drawer drag melewati ambang`.
- Verifikasi sintaks: `verify_kotlin_syntax.py` 0 hard error (57 file Kotlin, 10 XML).

### Cara menghapus logger total setelah diagnosis selesai
Hapus file + wiring ini (tidak ada yang lain yang bergantung padanya):
1. Hapus file `app/src/main/java/com/arbdevai/slauncher/core/touch/TouchLogger.kt`.
2. `data/settings/SettingsRepository.kt`: hapus field `touchLoggingEnabled` di `LauncherSettings`, baris mapping-nya, fungsi `setTouchLoggingEnabled()`, dan key `TOUCH_LOGGING_ENABLED`.
3. `ui/settings/SettingsViewModel.kt`: hapus import TouchLogger, `_touchLogText`/`touchLogText`, `setTouchLoggingEnabled()`, `refreshTouchLog()`, `clearTouchLog()`.
4. `ui/settings/SettingsScreen.kt`: hapus section "Diagnosis sentuhan (sementara)", `LaunchedEffect(settings.touchLoggingEnabled)`, state `touchLogText`, `clipboardManager`, dan import `delay`, `LocalClipboardManager`, `AnnotatedString`, `FontFamily`, `heightIn` (bila tidak dipakai tempat lain).
5. `ui/home/HomeViewModel.kt`: hapus import TouchLogger + blok sinkronisasi `touchLoggingEnabled` di `init`.
6. `ui/home/HomeScreen.kt`: hapus semua pemanggilan `TouchLogger.log(...)` + import TouchLogger (penjaga ghost touch di `HomeGestureScrollConnection` dan `try/finally` TETAP dipertahankan — itu perbaikan, bukan logger).
7. `ui/home/RecentsGestureTracker.kt`: hapus pemanggilan `TouchLogger.log(...)` + import (perbaikan `onPointerUp`/`resetPointerState` TETAP dipertahankan).
8. `ui/components/AppGridItem.kt`, `ui/folder/FolderGridItem.kt`, `ui/search/SearchScreen.kt`: kembalikan `combinedClickable(onClick = onClick, onLongClick = onLongClick)` polos + hapus import TouchLogger.
9. Jalankan `verify_kotlin_syntax.py` sampai 0 hard error, lalu hapus bagian "Wave 4" ini dari STATE.md (sisakan satu baris bahwa logger sudah dihapus + tanggalnya).

## Smoke Test Wave 4 (v1.1.0 — ghost touch)
Jalankan di HP setelah instal build Wave 4 (logger MATI secara default — semua cek regresi di bawah dilakukan dengan logger mati, kecuali yang ditandai [LOGGER]).
- [ ] Regresi gesture: scroll grid Home/drawer normal tidak membuka drawer/search; sapuan ke atas di ujung bawah grid membuka drawer; sapuan ke bawah di ujung atas grid membuka search.
- [ ] Regresi fling: fling cepat ke atas membuka drawer SEKALI (tekan kembali langsung ke Home, bukan ke drawer lagi); fling cepat ke bawah membuka search sekali; fling grid biasa yang mencapai ujung TIDAK membuka drawer/search setelah jari terangkat.
- [ ] Regresi sapuan parsial: sapuan ke atas pendek (tidak sampai ambang) lalu angkat jari, ulangi sapuan pendek — drawer TIDAK terbuka dari akumulasi sapuan (sebelum Wave 4 bisa terbuka).
- [ ] Regresi tap/long-press: tap item meluncurkan aplikasi; long-press membuka menu (menu tidak langsung meluncurkan); tap folder membuka sheet; tap widget tidak terganggu.
- [ ] Regresi double-tap: double-tap area kosong mengunci layar (bila admin aktif) / membuka search (bila belum); tap tunggal + scroll TIDAK mengunci layar.
- [ ] Regresi Recent: geser ke atas + tahan ~0,4 detik membuka overview (bila aktif); geser cepat tetap drawer; lepas cepat tidak membuka recent; matikan service aksesibilitas — gesture tidak melakukan apa-apa; ulangi gesture setelah percobaan gagal — tracker tidak macet mati.
- [ ] Regresi umum: favorit, folder sheet, search, settings, wallpaper, widget, drawer 5x5 — semua seperti sebelum Wave 4.
- [ ] [LOGGER] Nyalakan logger: Settings > Diagnosis sentuhan (sementara) > nyalakan sakelar — 50 event terakhir tampil di bawahnya; tap / scroll / sapuan tercatat dengan koordinat dan handler yang benar; matikan sakelar — tampilan log hilang dan buffer dikosongkan.
- [ ] [LOGGER] Logcat: `adb logcat -s SlauncherTouch` menampilkan baris yang sama dengan tampilan Settings saat disentuh; tutup paksa aplikasi lalu buka lagi dengan sakelar menyala — logger langsung aktif tanpa membuka Settings.
- [ ] [LOGGER] Reproduksi ghost touch: nyalakan logger, letakkan HP di meja tanpa disentuh selama 5 menit saat gejala biasa muncul. Bila drawer/search/aplikasi terbuka sendiri, salin log (tombol Salin) dan kirim: cari event `press`/`move` tanpa sentuhan fisik (hardware/sistem) ATAU handler yang bereaksi tanpa event pointer sebelumnya (bug software tersisa).

## Rilis v1.1.0 (2026-12-01)
- Renovasi UI/UX: Wave 1 gesture recent via AccessibilityService (GLOBAL_ACTION_RECENTS), Wave 2 wallpaper + Home favorit + drawer 5x5 + animasi vertikal, Wave 3 ikon kaca translusen + tuning Liquid Glass, Wave 4 perbaikan ghost touch + logger sentuhan sementara (default mati — hapus setelah diagnosis, lihat Wave 4).
- Version bump 10100 / 1.1.0 (commit 7d4fdba5, CI hijau run 46607485659); commit Release v1.1.0 d7e5a273, CI hijau run 46608371529.
- Release: https://github.com/arbdevai/slauncher/releases/tag/v1.1.0 — 5 APK: Slauncher-arm64-v8a-v1.1.0.apk, Slauncher-armeabi-v7a-v1.1.0.apk, Slauncher-universal-v1.1.0.apk, Slauncher-x86-v1.1.0.apk, Slauncher-x86_64-v1.1.0.apk (masing-masing ~46.57 MB).
- Masih pending: smoke test visual di kedua HP (nilai lens/alpha Wave 3 belum dicek di Pixel 9 Pro XL + Redmi 9C; lihat "Smoke Test v1.1.0" gabungan di atas) + penghapusan TouchLogger setelah diagnosis ghost touch selesai.

## Smoke Test v1.1.0 (gabungan — jalankan di kedua HP setelah instal APK rilis)
Checklist per-wave yang detail ada di "Smoke Test Wave 2", "Smoke Test Wave 3", dan "Smoke Test Wave 4" di atas; ringkasnya, di **Pixel 9 Pro XL** (Android 14, refraksi) dan **Redmi 9C** (LineageOS 21, solid/frosted):
1. Home: hanya favorit + folder + widget + dock; wallpaper tampil (bukan hitam); kaca dock/search/sheet/folder membiaskan wallpaper — nilai lens/alpha Wave 3 masih belum terverifikasi visual, sesuaikan bila terlalu pudar/kuat.
2. Drawer: grid 5x5, scroll vertikal, search kaca filter live, animasi naik dari bawah, kembali turun ke Home.
3. Wallpaper: ganti sumber sistem/bawaan/gambar sendiri di Settings; kaca menyesuaikan terang-gelap; gambar sendiri yang dihapus file-nya kembali ke wallpaper sistem (bukan hitam).
4. Ikon: plate kaca translusen + sheen + border di Home/drawer/folder; ikon lama (cache v1) tidak muncul sebagai plate solid.
5. Gesture Recent (hanya navigasi 3 tombol): aktifkan di Settings > Aplikasi terkini + layanan aksesibilitas, swipe up + tahan di Home membuka overview sistem.
6. Ghost touch: pakai HP normal 5-10 menit — drawer/search/recent tidak boleh terbuka sendiri; letakkan HP tanpa disentuh 5 menit dengan logger nyala (Settings > Diagnosis sentuhan) bila gejala muncul; setelah diagnosis selesai, HAPUS logger (lihat Wave 4 langkah 1-9) — jangan biarkan log sentuhan aktif permanen.
7. Updater: Settings > Pembaruan menampilkan v1.1.0 (10100); cek update menemukan v1.1.0 saat terpasang v1.0.0.

## Hotfix v1.1.1 (2026-12-01, mode otonom)

Feedback user dari screenshot smoke test v1.1.0 (15:43 WIB): drawer "Semua aplikasi" KOSONG, Home jadi panel kaca gelap raksasa berisi 1 baris dock, judul putih tak terbaca di wallpaper terang, tidak ada menu log yang bisa di-copy. Tambahan scope user 15:52 WIB: terapkan gaya referensi "Liquid Glass Foundations" di v1.1.1 (jangan tunda ke v1.2.0).

### Drawer kosong + panel Home raksasa — akar masalah (satu penyebab)
- Rantai data SEHAT (DI AppRepository → LauncherAppsRepository `getActivityList`, QUERY_ALL_PACKAGES terdeklarasi; DrawerViewModel `first()` pada StateFlow langsung kembali — loading tidak bisa macet; FuzzySearch query kosong = alfabetis penuh). Tidak ada perubahan di LauncherAppsRepository.kt.
- Yang rusak layout: overlay sheen mode SOLID di `GlassSurface` (ui/theme/Glass.kt) memakai `Modifier.fillMaxSize()` di dalam `Box` ukuran-konten. Di dalam `Column`, anak non-weighted diukur dengan sisa tinggi layar; `fillMaxSize` memaksa `Box` sebesar itu — panel membengkak setinggi sisa layar, sibling `weight(1f)` (grid) mendapat sisa 0. Hanya aktif bila `useFallbackSurface` (mode SOLID atau backdrop null) — hanya di HP low-RAM (Redmi 9C), lolos di Pixel. Piksel screenshot: interior panel luminance rata-rata 37 (≈ surface 0xFF1E1E1E alpha 0.92 = SOLID) vs wallpaper di luar 88.
- Perbaikan kanonis: overlay sheen `fillMaxSize()` → `matchParentSize()` (Glass.kt:385) + overlay tint baru juga `matchParentSize` (Glass.kt:365). Workaround call-site dipertahankan sebagai no-op aman: `.height(IntrinsicSize.Min)` di `GlassSearchBar` (DrawerScreen.kt:109) dan `DockBar` (HomeScreen.kt:332).
- Catatan proses: Glass.kt sempat berubah isinya di tengah sesi paralel (blok sheen kembali ke `fillMaxSize` + komentar pendek) — diperbaiki kembali ke `matchParentSize` dan diverifikasi via grep sebelum push. Pelajaran: satu file, satu pemilik dalam satu waktu; bila dua worker butuh file yang sama, serialkan.

### Kontras judul "Semua aplikasi"
- Judul memakai `onSurface` 0xFFE6E6E6 langsung di atas wallpaper. Strip atas wallpaper adalah langit terang (luminance rata-rata 195, piksel judul ~230) sementara luminance rata-rata wallpaper gelap — scrim Wave 2 (`isLight`, ambang 0.5) tidak aktif. Adaptasi luminance rata-rata saja tidak cukup untuk wallpaper ini.
- Perbaikan lokal (tanpa Glass.kt): judul + empty state drawer diberi `Shadow` hitam alpha 0.55, offset (0,2), blur 12 (`DrawerTitleShadow`, DrawerScreen.kt:286); label ikon 12sp diberi `AppLabelShadow` (alpha 0.5, offset (0,1), blur 6, AppGridItem.kt:91); empty state Home `HomeTextShadow` (HomeScreen.kt).
- Bonus: ikon gear Pengaturan di drawer terukur hitam murni — `Scaffold(containerColor = Transparent)` → `contentColorFor(Transparent) = Unspecified` → ikon tanpa tint jatuh ke hitam bawaan vektor. Perbaikan: tint eksplisit `MaterialTheme.colorScheme.onSurface` (DrawerScreen.kt:~125).

### Pill "Tambah widget" + search bar drawer — wiring utuh
- Search bar: `TextField value = uiState.query, onValueChange = viewModel.setQuery` → combine → FuzzySearch. Terhubung; hanya tidak terlihat karena grid bertinggi 0. Tidak diubah.
- Pill "Tambah widget": `WidgetArea` Button → `WidgetAddLauncher.addWidget(activity)` → `ACTION_APPWIDGET_PICK` → bind → `savePlacement`. Tidak putus; tidak diubah. Catatan: bila HP tidak punya activity picker widget, `ActivityNotFoundException` ditangkap dan pill diam-diam tidak melakukan apa-apa.

### Layar Diagnostik/Log (baru)
- Akar keluhan: section lama "Diagnosis sentuhan (sementara)" memang selalu tampil, TAPI tampilan log + tombol Salin dibungkus `if (settings.touchLoggingEnabled)` sementara sakelar default mati — user hanya melihat sakelar + penjelasan. Tombol Salin lama juga tanpa konfirmasi (setText bekerja, tanpa Snackbar) sehingga terasa seperti pajangan. Log hilang saat sakelar dimatikan (buffer dikosongkan) dan cakupannya hanya event sentuhan.
- Baru: `feature/diagnostics/AppLogger.kt` (singleton, ring buffer 500, tag logcat `SlauncherApp`, format `HH:mm:ss.SSS [sumber] pesan`, selalu aktif), `DiagnosticsViewModel.kt` (Hilt; logText + header versi/model HP/waktu; `exportLog(uri)` via SAF; `logFileName()` `Slauncher-log-yyyy-MM-dd-HHmmss.txt`), `DiagnosticsScreen.kt` (route `diagnostics`, Scaffold + TopAppBar "Diagnostik"; tombol Salin/Bagikan/Simpan/Bersihkan/Muat ulang; muat ulang otomatis tiap 2 detik; Salin + Snackbar "Log disalin ke clipboard."; Bagikan `ACTION_SEND` + chooser; Simpan `CreateDocument("text/plain")`). Route didaftarkan di SlauncherNav.kt + `onOpenDiagnostics` ke Settings.
- `TouchLogger.kt`: setiap event dicerminkan ke `AppLogger` (sumber `"sentuhan"`); perilaku lain tidak berubah (mati default, ring buffer 200, tag `SlauncherTouch`). SettingsViewModel: API log lama dihapus (pindah ke DiagnosticsViewModel) + hook `AppLogger.log("pengaturan", …)` di titik yang sudah ada. Section lama diganti section "Diagnostik" (selalu terlihat) + tombol "Buka log".
- Bukan logcat sistem (aplikasi biasa tidak bisa membaca logcat tanpa READ_LOGS) — batas ini ditulis eksplisit di layar dan di teks log.

### Rekonsiliasi TouchLogger (v1.1.1, 2026-12-01)
- Rencana penghapusan TouchLogger di Wave 4 (9 langkah) **DIBATALKAN** atas permintaan eksplisit pengguna (minta menu log yang bisa di-copy). Kemampuan log dipertahankan dan dilebur menjadi fitur produk, bukan dihapus diam-diam. Langkah 1–9 penghapusan Wave 4 tidak lagi berlaku. Bila suatu saat pencatatan sentuhan ingin dimatikan permanen, yang dihapus hanya sakelar + pemanggilan `TouchLogger.log(...)`; `AppLogger` + layar Diagnostik tetap dipertahankan.

### Gaya referensi Liquid Glass (evaluasi Haze Glass)
- Haze Glass 2.0.0-alpha04 **GUGUR**: artefak `haze-glass-android` ADA di Maven Central (AAR 416.960 byte) dan minSdk 23+ lolos, TAPI `aar-metadata.properties` di kedua AAR menyatakan `minCompileSdk=37` (proyek terkunci compileSdk 36); ditambah tuntutan Kotlin 2.4.10 + Compose Multiplatform 1.11.1 + Jetpack Compose 1.11.4 (proyek: Kotlin 2.2.20 + BOM 2025.09.00 + Hilt 2.53.1). Berdampingan dengan Backdrop secara teknis mungkin, tapi tidak relevan karena syarat compileSdk sudah menggugurkan. Perkiraan dampak APK ~1–2 MB+. Tidak ada dependensi Haze ditambahkan. Evaluasi ulang pasca-rilis bila proyek naik ke compileSdk 37 + Kotlin 2.4 (versi stabil 2.1.0, bukan alpha04).
- Jalur tune Backdrop (satu file diubah: ui/theme/Glass.kt): blur dock 16→24, sheet 16→24, folder 16→20, search 12→16; lens dock 20/10→24/12, sheet 28/14→32/16, folder 20/10→24/12 (rasio 0.5 dipertahankan); radius dock 24 tetap, search 24→20, sheet atas 28→24, folder 24→20; tint baru (`tint: Color` di GlassSurface, overlay `matchParentSize` di atas backdrop hasil refraksi, di bawah konten, di semua mode termasuk SOLID): dock langit #9FC4FF α 0.08, search putih α 0.06, sheet langit α 0.06, folder teal #8FE3D4 α 0.08; highlight shader putih 0.6→0.45, blur 0.5→1 dp; sheen solid 0.10→0.12 (= harfiah "Highlight 12%"); bayangan lembut baru `GlassSoftShadow` (radius 24 dp, y 4 dp, hitam 0.12) + solid 12→16 dp. Menu long-press tetap netral frosted (popup tanpa backdrop).
- Ikon (koordinator): plate kaca α 0.55→0.48, sheen 0.20→0.12, border 0.30→0.32; frosted sheen 0.14→0.12 (α/border frosted tetap); `CACHE_KEY_VERSION` 2→3 di IconCache.kt supaya bitmap lama tidak kena-hit (AppIcon.kt membaca konstanta yang sama — otomatis konsisten).
- Batasan jujur: referensi adalah mockup di atas latar faset biru muda terang; yang dibiaskan kaca di launcher adalah wallpaper user — hasil warna-warni tergantung wallpaper, bukan pixel-identical. Semua nilai baru belum dicek visual di HP — smoke test di bawah.
- Fallback low-end dipertahankan: SOLID alpha 0.92 + border gradien + sheen 0.12 + bayangan 16 dp + tint overlay; ambang low-RAM GlassCapabilities tidak diubah; compileSdk 36.

### Smoke Test v1.1.1
Jalankan di Pixel 9 Pro XL (refraksi) dan Redmi 9C (mode solid) setelah instal APK rilis.
- [ ] Redmi 9C (SOLID): Home normal — dock strip kompak di bawah, area widget sebesar konten, grid favorit punya tinggi; drawer menampilkan SEMUA aplikasi (grid 5x5); panel raksasa hilang.
- [ ] Pixel 9 Pro XL: perilaku sama seperti v1.1.0 (refraksi), tidak ada regresi layout.
- [ ] Judul drawer + label ikon terbaca di wallpaper terang (Kabut) maupun gelap (Grafit/Arang); ikon gear drawer terlihat (putih, bukan hitam).
- [ ] Search drawer: ketik — grid terfilter live; hapus — alfabetis penuh kembali. Pill "Tambah widget": tap — picker widget sistem terbuka.
- [ ] Diagnostik: Settings → Diagnostik → "Buka log" — log tampil; Salin → tempel di tempat lain (Snackbar muncul); Bagikan → chooser muncul; Simpan → file .txt tersimpan; Bersihkan → log kosong lalu terisi lagi; nyalakan sakelar sentuhan → sentuh layar → event muncul; matikan → log sentuhan berhenti tapi log aplikasi tetap tampil.
- [ ] Gaya kaca: dock/search/sheet/folder/ikon terlihat seperti referensi (blur 24, highlight 12%, tint langit/teal) di wallpaper terang maupun gelap; teks di atas kaca tetap terbaca; Redmi 9C tetap solid/frosted (bukan transparan mentah).
- [ ] Ikon cache v3: setelah update dari v1.1.0, semua ikon me-render ulang ke plate baru (α 0.48, sheen 0.12) — tidak ada campuran plate lama/baru.
- [ ] Regresi: favorit, folder, gesture recent, ghost touch, wallpaper picker, updater (Settings > Pembaruan menampilkan v1.1.1 (10101)) — semua seperti v1.1.0.

## Rilis v1.1.1 (2026-12-01)
- Hotfix: commit 481df838, CI hijau run 46611930943.
- Commit `Release v1.1.1` e73be449d00764a6f7e66ab4554268cb8acbad84, CI hijau run 46612767618 — semua step hijau termasuk "Check for Release", "Generate professional zero-emoji release notes", "Publish tagged release".
- Release: https://github.com/arbdevai/slauncher/releases/tag/v1.1.1 — 5 APK: Slauncher-arm64-v8a-v1.1.1.apk, Slauncher-armeabi-v7a-v1.1.1.apk, Slauncher-universal-v1.1.1.apk, Slauncher-x86-v1.1.1.apk, Slauncher-x86_64-v1.1.1.apk (masing-masing ~46.61 MB; universal ~46.63 MB).

## Rilis v1.1.2 (2026-12-01)
- Bagian 1/4 performa: commit ed268c3f, CI hijau run 46615688786.
- Bagian 2/4 ikon + label: commit 4907ac9f, CI hijau run 46617207358.
- Bagian 3/4 Settings UI/UX: commit b5b50548, CI hijau run 46618110956; commit docs susulan 106df22b, CI hijau run 46618776447.
- Bagian 4/4 widget: commit 85dbc6d9, CI hijau run 46619921723; commit docs susulan ad98acd9, CI hijau run 46620867676.
- Poin Log (redo): commit eec83dc5, CI hijau run 46621716664; commit docs susulan 80b8a4d4, CI hijau run 46622703871.
- Commit `Release v1.1.2` d56b4cb8670856509fd2a07d67a087acf80f1541 (version bump 10102/1.1.2 + PRD bagian 10 + STATE.md), CI hijau run 46623315461 — semua step hijau termasuk "Check for Release", "Generate professional zero-emoji release notes", "Publish tagged release".
- Release: https://github.com/arbdevai/slauncher/releases/tag/v1.1.2 — 5 APK: Slauncher-arm64-v8a-v1.1.2.apk (46.67 MB), Slauncher-armeabi-v7a-v1.1.2.apk (46.66 MB), Slauncher-universal-v1.1.2.apk (46.69 MB), Slauncher-x86-v1.1.2.apk (46.67 MB), Slauncher-x86_64-v1.1.2.apk (46.67 MB).

## Rilis v1.1.3 (2026-12-01)
- Bagian 1/5 palet: commit 33aaf7e8, CI hijau run 46628904362; docs susulan 59e7f151, CI hijau run 46629951646.
- Bagian 2/5 ikon bertema: commit e82c1565, CI hijau run 46630992270; docs susulan a32a4208, CI hijau run 46631981916.
- Bagian 3/5 kaca real: commit d8da45ab, CI hijau run 46633188067; docs susulan 2c99c37d, CI hijau run 46634255777.
- Bagian 4/5 delay drawer: commit a2e80ebb, CI hijau run 46635703196; docs susulan ab5f427d, CI hijau run 46636743555.
- Bagian 5/5 UI/UX fresh: commit 1a161f74, CI hijau run 46638047361.
- Commit `Release v1.1.3` 0dd0dc14dcf7a076fb8c7a0547c49c5635740e56 (version bump 10103/1.1.3 + PRD bagian 11 + STATE.md), CI hijau run 46639138514 — semua step hijau termasuk "Check for Release", "Generate professional zero-emoji release notes", "Publish tagged release".
- Release (terverifikasi langsung via halaman Release): https://github.com/arbdevai/slauncher/releases/tag/v1.1.3 — 5 APK: Slauncher-arm64-v8a-v1.1.3.apk (46.69 MB), Slauncher-armeabi-v7a-v1.1.3.apk (46.69 MB), Slauncher-universal-v1.1.3.apk (46.71 MB), Slauncher-x86-v1.1.3.apk (46.69 MB), Slauncher-x86_64-v1.1.3.apk (46.69 MB).

## v1.1.4 — Bagian 1/3 Hapus blur + liquid glass, solid OLED + lime (SELESAI)

Keputusan user 2026-12-01 19:48 WIB: hapus SEMUA efek blur + liquid glass, ganti permukaan solid (OLED hitam + volt lime, seperti gambar DrxTool); animasi drawer: buka bawah→atas, tutup atas→bawah (animasi drawer = Bagian 3/3, bukan bagian ini). Dikerjakan per bagian; Bagian 1/3 ini hanya pencabutan blur/kaca. Catatan urutan: Bagian 3/3 (animasi drawer vertikal) sudah mendarat lebih dulu di remote head e3de2a11 (hanya `SlauncherNav.kt`); Bagian 1/3 ini berbasis di atasnya, tanpa konflik file. R8 TETAP MATI di v1.1.4.

### Yang dihapus
- `ui/theme/Glass.kt` (687 → 259 baris, ditulis ulang): SEMUA import `com.kyant.backdrop` (`LayerBackdrop`, `layerBackdrop`, `drawBackdrop`, `blur`, `lens`, `vibrancy`, `Highlight`/`HighlightStyle`, `Shadow`), `LocalGlassBackdrop`, `LocalGlassMode`, `LocalWallpaperLuminance`, `GlassHighlight`, `GlassSoftShadow`/`GlassSheetShadow`, sheen solid, dan seluruh KDoc tuning lens/blur (Wave 3 / hotfix v1.1.1 / Bagian 3/5 v1.1.3 — riwayat itu diringkas jadi satu paragraf di header file). `GlassSurface` ditulis ulang jadi permukaan solid: `Modifier.shadow(24.dp, shape)` + `background(surfaceContainerHigh)` opak + `border(1.dp, glassEdgeLightBrush())` + tint tipis (matchParentSize, DI BAWAH konten — peringatan fillMaxSize dari bug lama dipertahankan di KDoc). Tanda tangan `GlassSurface` disederhanakan (parameter `refractionHeight`/`refractionAmount`/`blurRadius`/`refractionBlurRadius`/`shadow` dihapus — tidak ada pemanggil langsung di luar file, hanya 4 token di file yang sama).
- `MainActivity.kt`: `rememberLayerBackdrop()` + `LocalGlassBackdrop provides backdrop` + `rememberGlassMode(...)` + `LocalGlassMode provides glassMode` + seluruh `CompositionLocalProvider` — tidak ada lagi yang disediakan di activity.
- `core/glass/GlassCapabilities.kt`: enum `GlassMode` (REFRACTION/BLUR/SOLID), `resolveGlassMode`, `rememberGlassMode` dihapus. Tersisa hanya `isLowRamDevice` (masih dipakai plate ikon frosted di `IconEngineImpl` + `AppIcon`).
- Dependensi Backdrop: `implementation(libs.backdrop)` di `app/build.gradle.kts` + entri versi (`backdrop = "2.0.0-alpha03"`) dan library di `gradle/libs.versions.toml` dihapus. Bukti: grep `com.kyant` di kode NOL (hanya KDoc riwayat di `Glass.kt` + riwayat di docs); `README.md` ikut diperbarui (tidak lagi mengklaim Liquid Glass via Backdrop). Keep rule Backdrop di `app/proguard-rules.pro` (draf, tidak aktif karena R8 mati) ikut dihapus; sebutan Backdrop di komentar R8 `app/build.gradle.kts` dibersihkan.
- Settings: sakelar "Liquid Glass" dan "Mode hemat" di `SettingsScreen.kt` dicabut (keduanya hanya mengendalikan kaca; sakelar yang tidak berfungsi adalah fitur mati — dilarang skill). Ikut dihapus: `setGlassEnabled`/`setPowerSaver` di `SettingsViewModel.kt`; field `glassEnabled`/`powerSaver`, key `GLASS_ENABLED`/`POWER_SAVER`, setter, dan pembacaan DataStore di `SettingsRepository.kt`; field + tulis + restore `glassEnabled`/`powerSaver` di `BackupManager.kt`. Backup lama yang masih berisi kedua field tetap bisa di-restore (`Json { ignoreUnknownKeys = true }` di BackupManager).
- Komentar `IconEngineImpl.kt` yang merujuk AGSL/backdrop/mode kaca ditulis ulang (plate ikon sendiri TIDAK diubah — lihat "Dipertahankan").

### Dipertahankan (sengaja tidak diubah)
- Nama token sama (`GlassDock`, `GlassSearchBar`, `GlassSheet`, `GlassFolder`, `GlassSurface`, `GlassMenuContainerColor`, `GlassMenuBorder`, `glassEdgeLightBrush`) — call site di `HomeScreen`, `DrawerScreen`, `SearchScreen`, `FolderGridItem`, `FolderSheet`, `AppLongPressMenu` TIDAK disentuh. Tidak ada pemakaian Backdrop langsung di `DrawerScreen`/`HomeScreen` (hanya token + komentar workaround lama).
- Ikon bertema v1.1.3 (glyph tanpa background kotak, plate translusen + sheen + border lime, cache v5): plate ikon adalah bitmap pre-render, bukan efek Backdrop — dipertahankan apa adanya.
- `WallpaperBackground` (gambar wallpaper user — bukan blur, tetap tampil) + scrim gelap 0.22 di atas wallpaper terang (teks tetap terbaca).
- Palet lime: tint lime tipis tiap permukaan (dock/folder 0.08, sheet 0.06, search putih 0.06), edge light lime 0.55/0.14/0.30, DarkLime #5C7000 tema terang.
- `versionCode`/`versionName` tetap 10103/1.1.3 (bump dilakukan di commit Release oleh koordinator, seperti pola v1.1.3).

### Tidak disentuh (sengaja, di luar Bagian 1/3)
- Workaround `height(IntrinsicSize.Min)` di `DrawerScreen.kt:118` dan `HomeScreen.kt:374` (dulu melawan bug sheen `fillMaxSize` di GlassSurface): sheen sudah tidak ada lagi, jadi modifier itu kini no-op yang aman — dibiarkan apa adanya supaya diff bagian ini tidak menyentuh file layar; pembersihan komentar + modifier diserahkan ke bagian berikutnya bila menyentuh file itu.
- `docs/STATE.md` bagian sejarah Fase 2 / Wave 3 / Bagian 3/5 v1.1.3 yang mendokumentasikan tuning kaca: tetap sebagai riwayat, tidak dihapus.
- Animasi drawer vertikal (Bagian 3/3, sudah di e3de2a11) dan Bagian 2/3 (worker lain).

### Verifikasi
- Grep `backdrop|drawBackdrop|layerBackdrop|lens\(|vibrancy|chromaticAberration|RenderEffect|BlurMask` (case-insensitive) di `app/src`: NOL di kode — hanya komentar KDoc riwayat di `Glass.kt`. Grep `com.kyant` di kode: NOL (hanya KDoc riwayat `Glass.kt` + riwayat di `docs/STATE.md` + `docs/PRD.md`).
- Validator `verify_kotlin_syntax.py`: 0 hard error (60 file Kotlin, 10 XML).
- Commit: `93252bada72627705673159c28adf351d52968f3` — CI hijau run 46650862974 (https://github.com/arbdevai/slauncher/actions/runs/46650862974), semua step success. Docs susulan (commit + run ini) menyusul sebagai commit terpisah.

### Smoke test Bagian 1/3 (jalankan di kedua HP setelah instal build ini)
- [ ] Dock, bilah pencarian drawer/search, sheet folder, folder: permukaan SOLID opak (bukan kaca/blur) — wallpaper TIDAK terlihat menembus permukaan; border lime tipis terlihat; bayangan jatuh ada.
- [ ] Wallpaper sistem tetap tampil di belakang grid Home/drawer; wallpaper terang: scrim gelap + teks tetap terbaca.
- [ ] Settings: sakelar "Liquid Glass" dan "Mode hemat" SUDAH TIDAK ADA (grup Tampilan hanya pilihan tema); menu long-press wadah solid opak + border lime.
- [ ] Ikon tetap bertema v1.1.3 (glyph tanpa kotak, plate translusen); tidak ada ikon yang berubah jadi solid/mentah.
- [ ] Tema terang: permukaan terang netral + aksen DarkLime #5C7000 tetap seperti v1.1.3.
- [ ] Regresi: favorit, folder, gesture, wallpaper, updater, widget, backup/restore (termasuk restore backup lama v1.1.3 yang berisi field glass) — semua seperti v1.1.3, hanya permukaan yang berubah.

## v1.1.4 — Bagian 2/3 Samakan semua permukaan ke solid (audit) (SELESAI)

Audit seluruh UI pasca-Bagian 1/3 (2026-12-01): grep `copy(alpha` + `backdrop|lens\(|vibrancy|chromaticAberration|RenderEffect|BlurMask` + `containerColor|surfaceVariant|surfaceContainer` di `app/src`. R8 TETAP MATI di v1.1.4.

### Temuan audit — sudah solid, tidak diubah
- `GlassDock` / `GlassSearchBar` / `GlassSheet` / `GlassFolder` (via `GlassSurface`, `ui/theme/Glass.kt`): `surfaceContainerHigh` opak + tint lime/putih tipis 0.06–0.08 DI ATAS dasar opak (bukan tembus pandang — wallpaper tidak menembus) + border edge light lime 1 dp + shadow Compose 24 dp. Tidak ada blur/refraksi/shader tersisa.
- Menu long-press (`AppLongPressMenu` + `GlassMenuContainerColor`/`GlassMenuBorder`): wadah `surfaceContainerHigh` opak + border lime; sudah solid sejak Bagian 1/3.
- Settings: kartu `surfaceContainerHigh` opak; pemisah `outline` alpha 0.5 hanya garis 1 dp, bukan permukaan.
- Diagnostik: kotak log `surfaceVariant` opak.
- `AlertDialog` (FolderSheet, AddToFolderDialog, Settings, WidgetPicker): tanpa `containerColor` eksplisit — default M3 `surfaceContainerHigh` opak.
- `ModalBottomSheet` FolderSheet `containerColor = Color.Transparent`: disengaja — permukaan yang terlihat adalah `GlassSheet` solid di dalamnya.
- `Scaffold(containerColor = Color.Transparent)` di Home/Drawer/Search: disengaja — latar yang terlihat adalah `WallpaperBackground`, bukan permukaan.
- `WallpaperBackground` + scrim hitam 0.22 di wallpaper terang + bayangan teks (`AppLabelShadow`/`DrawerTitleShadow`/`HomeTextShadow`, hitam 0.5–0.55): dipertahankan — keterbacaan di wallpaper terang, diverifikasi masih ada, bukan dihapus.
- Shimmer skeleton: warna netral solid; tema terang `DarkLime` #5C7000 tidak diubah.
- Nama token `Glass*` dipertahankan (call site tidak berubah), seperti Bagian 1/3.

### Temuan audit — masih bermasalah, diperbaiki di bagian ini
- **Plate ikon translusen — satu-satunya sisa kaca.** `IconEngineImpl.drawPlate` + `GlassIconPlaceholder` (AppIcon.kt): isi plate alpha 0.48 (perangkat biasa) / 0.88 (low-RAM) — wallpaper terlihat menembus SETIAP plate ikon di Home/drawer/folder, tidak konsisten dengan permukaan solid baru. Keputusan: samakan ke SOLID, bukan sekadar border tegas — isi plate kini alpha 1.0 di semua perangkat (cabang `frostedPlate` dipertahankan supaya bitmap + placeholder tetap membaca konstanta yang sama, tapi kini tanpa efek visual), border lime ditegaskan 0.32/0.38 → **0.90** di semua perangkat. Sheen lime 0.12 dipertahankan: gradien di ATAS isi opak, bukan tembus pandang — analog dengan edge light `GlassSurface`, bukan kaca. Ikon bertema v1.1.3 (glyph tanpa background kotak, backing glyph gelap) tidak diubah. **Cache ikon v5 → v6** (`IconCache.CACHE_KEY_VERSION`) supaya bitmap translusen lama tidak pernah kena-hit; file lama terhapus sendiri oleh `trimToSize`.
- **Workaround no-op `height(IntrinsicSize.Min)` dibersihkan:** `DrawerScreen.kt` (bilah pencarian) + `HomeScreen.kt` (dock) — sheen `fillMaxSize` yang dulu dilawan sudah diganti `matchParentSize` di Bagian 1/3, jadi modifier ini no-op; komentar workaround + modifier + import `IntrinsicSize` dihapus di kedua file. Layout tidak berubah: `GlassSurface` mengukur Box dari konten, tint memakai `matchParentSize`.
- **KDoc menyesatkan (menyebut "kaca"/"frosted" untuk perilaku saat ini):** dibetulkan di `IconEngineImpl` (KDoc class + `drawPlate` + `frostedPlate`), `AppIcon` (header + placeholder), `FolderGridItem`, `FolderSheet`, `AppLongPressMenu`, `DrawerScreen` (header + bayangan judul + shadow), `HomeScreen` (header + shadow), `SkeletonComponents`, `WallpaperRepository` ("kaca dibuat lebih opak" → scrim saja), `WidgetArea`, `AppGridItem` (catatan "Glass.kt milik worker lain" yang sudah kedaluwarsa). Riwayat di `Glass.kt` / `IconCache` / `docs/STATE.md` tetap sebagai riwayat; nama token `Glass*` dan `GlassIconPlaceholder` tetap.

### File kunci Bagian 2/3
- `core/icons/IconEngineImpl.kt` (plate alpha 1.0, border 0.90, KDoc)
- `core/icons/IconCache.kt` (`CACHE_KEY_VERSION` 5 → 6)
- `ui/components/AppIcon.kt` (KDoc placeholder solid)
- `ui/drawer/DrawerScreen.kt`, `ui/home/HomeScreen.kt` (hapus `IntrinsicSize.Min` + import)
- `ui/folder/FolderGridItem.kt`, `ui/folder/FolderSheet.kt`, `ui/components/AppLongPressMenu.kt`, `ui/components/AppGridItem.kt`, `ui/components/SkeletonComponents.kt`, `data/wallpaper/WallpaperRepository.kt`, `feature/widgets/WidgetArea.kt` (KDoc)
- TIDAK disentuh: `ui/navigation/SlauncherNav.kt` (Bagian 3/3), versionCode/versionName (tetap 10103/1.1.3), dependensi, Manifest, `ui/theme/Glass.kt`, `ui/theme/Theme.kt`.

### Verifikasi
- Validator `verify_kotlin_syntax.py`: 0 hard error (60 file Kotlin, 10 XML).
- Commit: `246f3185820a24a9080e93c6a386dae84fd55874` — CI hijau run 46652956029 (https://github.com/arbdevai/slauncher/actions/runs/46652956029), semua step success.

### Smoke test Bagian 2/3 (jalankan di kedua HP setelah instal build ini)
- [ ] Semua ikon (Home, drawer, folder, hasil search): plate solid opak #1E1E1E + border lime tegas — wallpaper TIDAK terlihat menembus plate; placeholder saat loading identik dengan ikon hasil render.
- [ ] Setelah update dari build Bagian 1/3 (bukan instal baru): tidak ada ikon yang masih tampil translusen (cache v5 tidak kena-hit; render ulang malas per ikon).
- [ ] Dock, bilah pencarian, sheet folder, folder, menu long-press: tetap solid seperti Bagian 1/3; border lime terlihat.
- [ ] Drawer: bilah pencarian tidak membengkak setinggi layar; grid mendapat ruang penuh (regresi hapus `IntrinsicSize.Min`). Home: dock tetap strip kompak di bawah.
- [ ] Wallpaper terang: label + judul tetap terbaca (scrim 0.22 + bayangan teks utuh).
- [ ] Regresi: favorit, folder, gesture, wallpaper, updater, widget, backup/restore — semua seperti Bagian 1/3, hanya plate ikon yang berubah.

## v1.1.4 — Bagian 3/3 Animasi drawer vertikal naik/turun (SELESAI)

Verifikasi kode menemukan animasi drawer sudah vertikal sejak Wave 2 v1.1.0 (masuk dari bawah, pop keluar ke bawah, popEnter masuk dari bawah — semua benar), kecuali satu jalur: `exitTransition` drawer di `SlauncherNav.kt` memakai `slideOutVertically { height -> -height }`, sehingga drawer keluar ke ATAS saat navigasi maju ke search/settings — bertentangan dengan instruksi user (tutup = dari atas ke bawah). Perbaikan: `exitTransition` diubah ke `slideOutVertically { height -> height }` (sama dengan `popExitTransition`), jadi drawer selalu buka dari bawah ke atas dan tutup dari atas ke bawah di semua jalur keluar. Tidak ada animasi lain yang bertabrakan (tidak ada `AnimatedVisibility`/slide di DrawerScreen/HomeScreen; gesture swipe-up hanya `navigate("drawer")`). Animasi search/settings tetap fade; back stack dan route tidak diubah. File kunci: `ui/navigation/SlauncherNav.kt`. Commit e3de2a11, CI hijau run 46650332233. R8 TETAP MATI.

### Smoke test Bagian 3/3 (jalankan di HP)
- [ ] Buka drawer dari Home (tombol grid / geser ke atas) — drawer naik dari bawah.
- [ ] Tekan kembali dari drawer — drawer turun ke Home.
- [ ] Dari drawer buka search, lalu kembali — drawer turun ke bawah saat pergi ke search, dan naik lagi dari bawah saat kembali.
- [ ] Dari drawer buka Settings, lalu kembali — arah yang sama.
- [ ] Tidak ada lagi slide horizontal di rute mana pun.

## Rilis v1.1.4 (2026-12-01)
- Bagian 1/3 hapus blur + liquid glass: commit 93252bada726, CI hijau run 46650862974; docs susulan e9aac97a, CI hijau run 46651752698.
- Bagian 2/3 samakan semua permukaan ke solid: commit 246f3185, CI hijau run 46652956029; docs susulan da38659e, CI hijau run 46654021078.
- Bagian 3/3 animasi drawer vertikal: commit e3de2a11, CI hijau run 46650332233 (mendarat lebih dulu, sebelum Bagian 1/3).
- Commit `Release v1.1.4` ede6b1078fd11e6ffd27a67419e761c88b605a74 (version bump 10104/1.1.4 + PRD bagian 12 + STATE.md), CI hijau run 46654642783 — semua step hijau termasuk "Check for Release", "Generate professional zero-emoji release notes", "Publish tagged release".
- Release (terverifikasi langsung via halaman Release): https://github.com/arbdevai/slauncher/releases/tag/v1.1.4 — 5 APK: Slauncher-arm64-v8a-v1.1.4.apk (45.63 MB), Slauncher-armeabi-v7a-v1.1.4.apk (45.63 MB), Slauncher-universal-v1.1.4.apk (45.65 MB), Slauncher-x86-v1.1.4.apk (45.63 MB), Slauncher-x86_64-v1.1.4.apk (45.63 MB).

## Rilis v1.1.5 (2026-12-02)
- Bagian 1/2 drawer force close: commit 30cc3f44, CI hijau run 46730932737; docs susulan 40d9dd54 (CI 46731881768) + 5dbb8b50 (CI 46732648826).
- Bagian 2/2 hapus sisa gradien ke solid: commit 0ff82a80, CI hijau run 46734296449; docs susulan c51eeb05, CI hijau run 46735282317.
- Bagian 3/3 menu long-press area kosong Home: commit 924ae24f, CI hijau run 46737318373; docs susulan 5dc17ddb, CI hijau run 46738158703.
- Commit `Release v1.1.5` a570c3868872fe638404b341d2c20b6780f89b85 (version bump 10105/1.1.5 + PRD bagian 13 + STATE.md), CI hijau run 46738949053 — semua step hijau termasuk "Check for Release", "Generate professional zero-emoji release notes", "Publish tagged release".
- Release (terverifikasi via GitHub API): https://github.com/arbdevai/slauncher/releases/tag/v1.1.5 — tag v1.1.5, published 2026-12-01T20:35:04Z, bukan draft/prerelease, 5 APK: Slauncher-arm64-v8a-v1.1.5.apk (45.67 MB, SHA-256 b22f7ec94d89382de04539600a984fd596216becf8161be5d2b2bc158e25a42d), Slauncher-armeabi-v7a-v1.1.5.apk (45.67 MB, SHA-256 967309925b2a798771f1aa83b11d4a64a1b1d457c017f0d5942b7c41451520cc), Slauncher-universal-v1.1.5.apk (45.69 MB, SHA-256 836eb6a9c8662fd525f7e4df7fd316a95cd5a1399a0be2b555c0732a90c6033d), Slauncher-x86-v1.1.5.apk (45.67 MB, SHA-256 b70e065aa3abcbfb3dcd91d389e923acf5c7a9bda718413f5851ecbae5707215), Slauncher-x86_64-v1.1.5.apk (45.67 MB, SHA-256 4e5ac44674b717c1e29bda3211a93dd398cbe67efd8e8789448ba3fdea6b2bb9).

## Rilis v1.2.0 (2026-12-02)
- Bagian 1/6 token solid + hapus Glass.kt: commit 7ec80612, CI hijau run 46744219805; docs susulan e03d20bc, CI hijau run 46745275925.
- Bagian 2/6 icon engine polos + cache v8: commit 7c2b0c01, CI hijau run 46746096653; docs susulan acb7e4b0, CI hijau run 46747243324.
- Bagian 3/6 Home baru tanpa tombol widget raksasa: commit 7aab6c2f, CI hijau run 46748348339; docs susulan 8d6ced5e, CI hijau run 46749609547.
- Bagian 4/6 Drawer + Search baru + single loadApps: commit 33cd0f26, CI hijau run 46751400084; docs susulan d8480ab3, CI hijau run 46752496043.
- Bagian 5/6 sheet/folder/Settings solid + wallpaper sistem: commit 0b87055b, CI hijau run 46754826164.
- Commit `Release v1.2.0` e52bd51b41e78178f10202f8649c0cb36c720e94 (version bump 10200/1.2.0 + PRD bagian 14 + STATE.md), CI hijau run 46757218530 — semua step hijau termasuk "Check for Release", "Generate professional zero-emoji release notes", "Publish tagged release".
- Release (terverifikasi via GitHub API): https://github.com/arbdevai/slauncher/releases/tag/v1.2.0 — tag v1.2.0, published 2026-12-01T22:14:39Z, bukan draft/prerelease, 5 APK: Slauncher-arm64-v8a-v1.2.0.apk (45.66 MB, SHA-256 e9c63a6f3e95915ee90910a9463aef3b1783ec5231d013ec1728348b36807f21), Slauncher-armeabi-v7a-v1.2.0.apk (45.66 MB, SHA-256 b2b40204b6bd496bf9d6ac61b1f302529948241bb7257a832d8c54dd660fd892), Slauncher-universal-v1.2.0.apk (45.68 MB, SHA-256 abab78336414f93e0000cd5bb629dfa69fe320645b0b3edccb802502fcbdf96d), Slauncher-x86-v1.2.0.apk (45.66 MB, SHA-256 3dd48f6d5e7bba06c8a6b7b460427f1ae2ccd96bcf2b22283d6184279ad1aaa8), Slauncher-x86_64-v1.2.0.apk (45.66 MB, SHA-256 03a47642d511ad103bce4acc06564d78e292b3b13e781ab6940ac2d718c2f393).
- R8 TETAP MATI di v1.2.0.

## Smoke Test v1.2.0 (jalankan di HP setelah instal APK v1.2.0 — verifikasi rewrite, bukan klaim CI)
Jalankan di Redmi 9C (utama, perangkat user) dan Pixel 9 Pro XL bila tersedia.
- [ ] Semua permukaan solid tanpa border/tint: dock, bilah pencarian drawer/search, sheet folder, sheet "Opsi Home", folder, menu long-press, kartu Settings — hitam solid #1E1E1E/#2A2A2A, TANPA garis tepi lime, TANPA tint hijau lumut, TANPA bayangan. Lime hanya sebagai isi solid (tombol/aksi aktif) dan teks aksen.
- [ ] Ikon tampil normal tanpa kotak: ikon aplikasi di Home, drawer, folder, hasil search tampil apa adanya (gambar asli aplikasi) — tanpa plate, tanpa kotak putih/hitam, tanpa glyph terpotong; label 12sp terbaca penuh 2 baris ("APKMirror Installer" tidak terpotong).
- [ ] Tombol widget raksasa hilang: Home tanpa widget tidak menampilkan pill "+ Tambah widget" dan tidak menyisakan ruang kosong ~24dp di atas grid; tambah widget hanya lewat long-press area kosong Home > Opsi Home > Widget.
- [ ] Drawer scroll mulus: buka drawer, scroll panjang naik-turun — tidak ada lag/patah; buka pertama setelah update (cache dingin) wajar lebih berat (pemanasan), buka berikutnya mulus. Log Diagnostik: `loadApps` hanya SATU KALI per proses (bukan 3–4x seperti v1.1.5).
- [ ] Wallpaper sistem tampil: Home/drawer/search menampilkan wallpaper sistem user (bukan hitam polos); wallpaper live (bila dipakai) juga tampil; ganti wallpaper sistem di luar Slauncher lalu kembali — gambar + scrim mengikuti; pilih wallpaper bawaan/gambar sendiri — tetap opak menutupi wallpaper sistem. Log Diagnostik: baris performa wallpaper "source=system digambar-OS" dan TIDAK ada lagi ERROR "Wallpaper gagal dimuat" untuk sumber sistem.
- [ ] Long-press menu + gesture + widget + updater: long-press area kosong Home membuka Opsi Home (Wallpaper/Widget/Pengaturan Home); long-press aplikasi (Home/drawer/search) membuka menu aksi; gesture drawer/search/Recent/double-tap kunci layar seperti v1.1.5; widget tampil + resize + hapus; Settings > Pembaruan mendeteksi v1.2.0 sebagai versi terbaru setelah update dari v1.1.5 (updater v1.1.5 → v1.2.0).
- [ ] Regresi v1.1.5: drawer TIDAK force close; folder (buat/buka/ganti nama/hapus/tambah-keluarkan), hide/unhide, backup/restore, icon pack — semua seperti v1.1.5.

## v1.3.0 — Bagian 1/4 Data Device Status (SELESAI)

- **File baru:** `data/devicestatus/DeviceStatusRepository.kt` — model + repository + format dalam satu file (pola yang sama dengan `WallpaperRepository.kt`: model state + repository di file yang sama). File diubah: `ui/home/HomeViewModel.kt` (wiring saja). Tidak disentuh: file UI apa pun (HomeScreen, kartu, dock, Settings), tombol drawer (Bagian 2), versionCode/versionName (tetap 10201/1.2.1), R8 tetap mati.
- **Model (`DeviceStatus`):** `batteryPercent: Int`, `batteryStatus: BatteryStatus` (CHARGING / DISCHARGING / PAUSED / FULL / UNKNOWN), `storageUsedBytes` + `storageTotalBytes: Long`, `memoryUsedBytes` + `memoryTotalBytes: Long`, `level: DeviceStatusLevel` (OK / WARNING), `isBatteryLow` / `isStorageNearlyFull: Boolean`, `warningMessage: String?` (null bila OK). Turunan: `hasWarning`, `storageUsedPercent`, `memoryUsedPercent` (0..100, 0 bila total tidak diketahui — tidak pernah membagi nol).
- **Baterai:** `callbackFlow` di atas broadcast sticky `ACTION_BATTERY_CHANGED` — persen = level * 100 / scale; status dari `EXTRA_STATUS`; `NOT_CHARGING` + masih tercolok (`EXTRA_PLUGGED` != 0) = PAUSED, `NOT_CHARGING` + tidak tercolok = DISCHARGING (perangkat yang tidak tercolok dan tidak mengisi daya memang sedang dipakai). Bila level/scale tidak terbaca, persen 0 + status UNKNOWN (tidak pernah crash pembagi nol, dan UNKNOWN tidak pernah memicu "Baterai lemah").
- **Penyimpanan + memori:** `StatFs` pada `Environment.getDataDirectory()` (total = blockCount * blockSize, terpakai = total - available); `ActivityManager.getMemoryInfo` (totalMem/availMem, terpakai = total - avail). Tanpa izin baru.
- **Status keseluruhan:** OK kecuali baterai ≤15% ("Baterai lemah", konstanta `BATTERY_LOW_PERCENT`) atau penyimpanan terpakai ≥90% ("Penyimpanan hampir penuh", konstanta `STORAGE_NEARLY_FULL_PERCENT`). Bila keduanya menyala, `warningMessage` digabung ("Baterai lemah • Penyimpanan hampir penuh") supaya UI cukup menampilkan satu baris; flag per baris tetap terpisah supaya UI bisa mewarnai tiap baris sendiri. Warna diputuskan di UI (Bagian 2); data hanya membawa flag + pesan.
- **Format (`DeviceStatusFormat`):** GB 1 desimal locale Indonesia (koma): `formatGigabytes` ("62,0 GB"), `formatUsedTotal` ("62,0 GB / 128,0 GB terpakai"), `formatBatteryPercent` ("36%"), `formatBatteryStatus` (Mengisi daya / Tidak mengisi daya / Pengisian dijeda / Penuh / Tidak diketahui), `formatBattery` ("36% · Pengisian dijeda" — sama dengan layout mockup, berbahasa Indonesia). Angka mockup (36% / 62GB / 128GB / 3,2GB) hanya contoh, tidak ada yang di-hardcode.
- **Lifecycle (tidak ada polling global):** `deviceStatus` adalah `StateFlow` dari `combine(batteryFlow, storageMemoryFlow).stateIn(scope, WhileSubscribed(5_000), snapshotAwal)`. Receiver baterai hanya terdaftar selagi ada kolektor (`awaitClose` melepasnya); penyimpanan/memori dibaca saat mulai dikumpulkan lalu tiap 30 detik (`STORAGE_MEMORY_REFRESH_MS`) selama Home aktif — loop delay di dalam flow, bukan polling global. Saat Home masuk background / layar mati, receiver dilepas dan ticker berhenti sendiri 5 detik setelah kolektor terakhir pergi. Nilai awal dibaca sinkron sekali saat konstruksi (intent sticky via `registerReceiver(null, ...)` + StatFs + getMemoryInfo — semuanya panggilan cepat), jadi kolektor pertama langsung mendapat snapshot nyata.
- **Wiring (`HomeViewModel`):** `val deviceStatus: StateFlow<DeviceStatus> = deviceStatusRepository.deviceStatus` — flow repository diteruskan apa adanya. Sengaja TIDAK digabung ke `HomeUiState`: flow ini berdenyut (baterai berubah + refresh 30 detik) dan menggabungkannya ke `combine` uiState akan memicu rekomposisi seluruh grid Home di tiap denyut; flow terpisah berarti hanya kartu Device Status yang rekomposisi. Tidak ada perubahan modul DI: repository `@Singleton` + konstruktor `@Inject` (pola WallpaperRepository), Hilt membangunnya langsung.
- **Log:** snapshot pertama dicatat sekali ke log Diagnostik (sumber "perangkat"): "Device Status: baterai X% (STATUS), penyimpanan A / B terpakai, memori C / D terpakai" — dipakai smoke test Bagian 2.
- **Verifikasi:** `verify_kotlin_syntax.py` 0 hard error (62 file Kotlin, 10 XML).
- **Commit / CI:** commit kode ca76d352, CI hijau run 46808667054 (https://github.com/arbdevai/slauncher/actions/runs/46808667054). Commit docs ini mencatat API untuk Bagian 2 + commit kode + run CI.
- **Catatan untuk Bagian 2 (baca ini dulu):** kumpulkan `viewModel.deviceStatus` dengan `collectAsStateWithLifecycle()` di dalam kartu Device Status (bukan di root HomeScreen) — itulah yang menghidupkan receiver + ticker; selama belum ada yang mengumpulkan, upstream mati total (by design, bukan bug). Label + format sudah jadi di `DeviceStatusFormat` (jangan bikin format sendiri). Warna indikator dari `level` (OK = lime "All systems OK", WARNING = tampilkan `warningMessage`); warna per baris dari `isBatteryLow` / `isStorageNearlyFull`. Batas yang diketahui (butuh smoke test HP): nilai belum pernah dilihat di HP nyata — cek log Diagnostik sumber "perangkat" (snapshot pertama), lalu amati kartu saat baterai berubah (colok/cabut charger) dan setelah 30 detik (refresh penyimpanan/memori); di Redmi 9C total memori ~4 GB, jadi "3,2 GB / 6 GB" mockup tidak akan muncul — angka nyata yang tampil akan berbeda.

## v1.2.1 — Bagian 1/4 (dikoreksi) Swipe-down di paling atas menutup drawer (SELESAI)

- **Riwayat scope:** Bagian 1 pertama DIBATALKAN user 2026-12-02 05:56 WIB — fling ke bawah dari posisi mana pun rawan menutup drawer secara tidak sengaja saat scroll cepat. Koreksi user 2026-12-02 06:15 WIB: drawer saat ini TIDAK BISA ditutup pakai gesture sama sekali, hanya lewat back Android — jadi "geser ke bawah menutup kalau daftar sudah di paling atas" ternyata TIDAK BERFUNGSI. Bagian ini dikerjakan ulang dengan scope terkoreksi: drag ke bawah saat daftar di paling atas BENAR-BENAR menutup drawer; fling ke bawah dari posisi mana pun TETAP TIDAK menutup (keputusan 05:56 tetap berlaku); back sistem tetap menutup sebagai cadangan.
- **Akar masalah (diagnosis dari kode + isi remote, bukan tebakan) — dua lapis:** (1) v1.2.0 (APK yang di-smoke-test user): `DrawerScreen.kt` TIDAK punya `NestedScrollConnection` sama sekali — grid tidak memakai `.nestedScroll(...)` dan tidak ada callback tutup drawer. Terverifikasi langsung dari isi file di commit Release v1.2.0 e52bd51b via GitHub contents API (tidak mengandung `nestedScroll` maupun `DrawerCloseScrollConnection`). Semua drag ke bawah dikonsumsi grid sebagai scroll; saat grid sudah di paling atas pun tidak ada yang mencegat overscroll, karena tidak ada jalur kode yang memanggil `popBackStack()` dari gesture. Satu-satunya jalan keluar drawer adalah back sistem (pop back stack di `SlauncherNav`). Jadi perilaku "geser ke bawah menutup kalau di paling atas" TIDAK PERNAH ADA di kode — itu asumsi, bukan perilaku; laporan user 06:15 WIB benar. (2) Percobaan pertama Bagian 1/4 mendarat TANPA DICATAT di commit 00b92f4f (commit kode Bagian 2/4 — `DrawerScreen.kt` di commit itu sudah mengandung `DrawerCloseScrollConnection`, sementara commit Release v1.2.0 belum): hanya meng-override `onPreFling` (ambang 1000 px/dtk) sehingga fling ke bawah menutup drawer dari posisi scroll mana pun, sementara drag pelan ke bawah di paling atas TETAP tidak menutup (`onPreScroll`/`onPostScroll` tidak di-override). Jadi kebutuhan user tetap tidak terpenuhi dan perilakunya justru melanggar keputusan 05:56 WIB.
- **Perbaikan:** `DrawerCloseScrollConnection` ditulis ulang total — `onPreFling` + ambang 1000 px/dtk DIHAPUS. Hanya `onPostScroll` yang di-override, dan hanya drag jari (`NestedScrollSource.Drag`) yang dihitung. `available.y > 0` adalah overscroll yang tidak termakan grid — grid mengonsumsi semua scroll ke bawah selagi masih bisa menggulir, jadi sisa ini hanya muncul bila daftar sudah di paling atas; karena itu ambang 72dp (sama dengan `SWIPE_THRESHOLD_DP` Home, dikonversi via `LocalDensity`) HANYA bisa tercapai di posisi paling atas — drag ke bawah dari tengah daftar habis dikonsumsi grid sebagai scroll balik ke atas dan tidak pernah menyentuh ambang. Arah berbalik (overscroll ke atas = daftar di paling bawah) membuang akumulasi. Fling TIDAK PERNAH menutup: `onPreFling`/`onPostFling` sengaja tidak di-override dan sisa scroll dari fling membuang akumulasi drag — persis penjaga ghost-touch Home Wave 4 (fling grid biasa yang mencapai ujung tidak boleh menavigasi sendiri setelah jari terangkat). Penjaga `closeFired` (satu tutup per gesture, supaya `popBackStack` tidak dipanggil ganda) + `onGestureStart`/`onGestureEnd` yang dipanggil pengamat pointer pasif di Box root drawer (pola yang sama dengan Home: `pointerInput` + `awaitPointerEvent`, TIDAK mengonsumsi event — perlu diingat `awaitPointerEvent`/`awaitPointerEventScope` adalah fungsi member, tanpa import) supaya sapuan parsial di bawah ambang tidak menumpuk lintas gesture. Log tutup: `TouchLogger` "nested-scroll / tutup-drawer / drag melewati ambang". Back sistem tidak diubah (pop back stack di `SlauncherNav`).
- **File diubah:** `ui/drawer/DrawerScreen.kt` (koneksi ditulis ulang + pengamat pointer pasif + KDoc akar masalah), `ui/navigation/SlauncherNav.kt` (hanya komentar — wiring `onCloseDrawer = { navController.popBackStack() }` tidak berubah). Tidak disentuh: favorit/dock (Bagian 2, sudah hijau), popup long-press (Bagian 3, sudah hijau), scroll/perf drawer (Bagian 4, worker lain), versionCode/versionName (tetap 10200/1.2.0), R8 tetap mati.
- **Batas yang diketahui (butuh smoke test HP):** drag yang dimulai di atas judul / bilah pencarian (di luar grid) tidak menghasilkan nested scroll, jadi tidak menutup drawer — hanya drag di atas grid yang dihitung. Fling cepat ke bawah di paling atas dengan fase drag di bawah 72dp juga tidak menutup (sengaja — fling tidak pernah menavigasi, mengikuti penjaga Home Wave 4); sapuan tutup yang disengaja adalah drag ≥72dp.
- **Verifikasi:** `verify_kotlin_syntax.py` 0 hard error (61 file Kotlin, 10 XML).
- **Commit / CI:** commit kode 6bd1a91b, CI hijau run 46769189629 (https://github.com/arbdevai/slauncher/actions/runs/46769189629). Commit docs ini mencatat akar masalah + commit kode + run CI + koreksi scope ini.

## v1.2.1 — Bagian 2/4 Favorit & dock bisa dihapus sampai nol (SELESAI)

- **Akar masalah (diagnosis dari kode, bukan tebakan):** `HomeViewModel.resolveFavorites` dan `resolveDock` menganggap daftar tersimpan yang KOSONG sebagai "belum diinisialisasi" lalu me-seed ulang ke default dan MENYIMPANNYA (`settingsRepository.setFavoriteApps/setDockApps(computeDefaultDock(...))`). Alur pemicu: pengguna menghapus favorit satu per satu lewat `removeFromFavorite` → `setFavoriteApps` menulis string "" ke DataStore → pemetaan `SettingsRepository.settings` mengubah "" menjadi `emptyList()` (tidak bisa dibedakan dari kunci yang belum pernah ada) → `combine` berikutnya memanggil `resolveFavorites` dengan daftar kosong → karena `storedFavoritePackages.isEmpty()` dan `apps` tidak kosong, `computeDefaultDock` dihitung dan disimpan → 4 favorit default (Telepon, Message, Chrome, kamera) muncul lagi. Dock persis sama via `resolveDock`. Karena kedua resolver memakai `computeDefaultDock` yang sama, mengosongkan favorit juga "mengembalikan" isi yang identik dengan dock default, dan sebaliknya — keduanya tidak independen.
- **Perbaikan:** kunci DataStore yang sudah pernah ditulis kini dibedakan dari yang belum pernah ditulis. `LauncherSettings` mendapat `dockAppsSet` / `favoriteAppsSet` (`preferences.contains(Keys.DOCK_APPS / FAVORITE_APPS)` di `SettingsRepository`). `resolveDock(apps, stored, dockSet)` dan `resolveFavorites(apps, stored, favoritesSet, folderPackages)` hanya me-seed default bila kunci BELUM PERNAH ditulis; bila kunci sudah ada dan daftarnya kosong, dikembalikan `emptyList()` — daftar kosong adalah nilai valid, bukan pemicu seed. `setFavoriteApps`/`setDockApps` menulis daftar kosong sebagai string "" sehingga kuncinya tetap ada (persistensi konsisten: setelah restart aplikasi, daftar yang dikosongkan tetap kosong). Perilaku instal baru tidak berubah: kunci belum ada → seed 4 default sekali, lalu tersimpan. Restore backup kosong (`BackupManager` memanggil setter dengan list kosong non-null) juga dihormati sebagai kosong yang disengaja. Tidak ada perubahan UI: grid favorit kosong tetap menampilkan seksi "Favorit" tanpa item, dock kosong tetap menampilkan tombol buka drawer.
- **File diubah:** `data/settings/SettingsRepository.kt` (2 field baru + KDoc setter), `ui/home/HomeViewModel.kt` (parameter `*Set` + guard `if (dockSet/favoritesSet) return emptyList()` di kedua resolver).
- **Verifikasi:** `verify_kotlin_syntax.py` 0 hard error (61 file Kotlin, 10 XML).
- **Commit / CI:** commit kode 00b92f4f, CI hijau run 46765286122 (https://github.com/arbdevai/slauncher/actions/runs/46765286122). Commit docs ini mencatat akar masalah + commit kode + run CI + pembatalan Bagian 1 (lihat "Status Saat Ini").

## v1.2.1 — Bagian 3/4 Popup long-press menempel di ikon + bentuk rapi (SELESAI)

- **Akar masalah (diagnosis dari kode, bukan tebakan):** dua lapis. (1) Posisi: `AppLongPressMenu` memakai `DropdownMenu` TANPA parameter `offset`, dan menu di-hoist ke root layar (satu menu per layar, di luar grid — `DrawerScreen.kt`, `HomeScreen.kt`, `FolderSheet.kt`). Tanpa offset, `DropdownMenuPositionProvider` menjangkarkan menu ke sudut kiri-atas induknya, yaitu tepi kiri layar — apa pun ikon yang ditekan. Pemanggil lama bahkan tidak menerima posisi tekan sama sekali: `AppGridItem` memakai `combinedClickable(onLongClick = { ... })` yang tidak membawa posisi, dan semua pemanggil hanya meneruskan aplikasinya (`onLongClick = { menuApp = app }`), jadi posisi yang benar tidak pernah ada untuk diteruskan. Screenshot user 2026-12-02 05:45 WIB membuktikan: menu menempel di tepi kiri drawer dan Home, menutupi kolom pertama. (2) Bentuk: warna wadah ditulis lewat tema (`MaterialTheme.colorScheme.surfaceContainerHigh` — memang sudah #1E1E1E di tema gelap, tapi bergantung pada tema dan tanpa penegasan spek), tanpa padding item eksplisit dan tanpa lebar minimum, sehingga menu terlihat seperti kotak polos. Radius 16dp sudah ada dan sudah dalam rentang spek 16–20dp, jadi dipertahankan.
- **Perbaikan:** `AppGridItem.onLongClick` kini menerima posisi tekan dalam koordinat window (px). `combinedClickable` tetap dipakai (ripple + semantik aksesibilitas tidak berubah); posisi dicatat pengamat pointer pasif — `pointerInput` + `awaitPointerEvent(PointerEventPass.Initial)` yang TIDAK mengonsumsi apa pun, jadi scroll grid dan `combinedClickable` tetap menerima event yang sama — lalu diubah ke koordinat window lewat `LayoutCoordinates.localToRoot` saat long-press terpicu. Helper baru `longPressMenuOffset(pressWindow, parentCoordinates)` (`AppLongPressMenu.kt`) mengubah posisi itu menjadi `DpOffset` relatif terhadap induk menu (`windowToLocal`), dengan clamp x ke `[8dp, lebarLayar - 280dp - 8dp]` supaya menu (lebar maks Material3 280dp) tidak terpotong tepi kanan; sumbu y tidak di-clamp ke bawah karena `DropdownMenuPositionProvider` menaruh menu di atas jangkar bila tidak muat di bawah (mis. long-press ikon dock). `AppLongPressMenu` mendapat parameter `offset` yang diteruskan ke `DropdownMenu`; ketiga pemanggil (drawer, Home grid + dock, sheet folder) menyimpan `menuAnchor` + koordinat induknya dan membersihkan jangkar saat menu ditutup. Bonus yang wajib karena perubahan signature bersama: menu di sheet folder ikut terjangkar (induknya sheet, bukan root layar — konversi `windowToLocal` di sana wajib, bukan opsional). Bentuk: `containerColor` eksplisit solid `Color(0xFF1E1E1E)`, radius 16dp, `tonalElevation`/`shadowElevation` 0dp, tanpa border/tint, padding item eksplisit 16dp horizontal / 4dp vertikal, lebar menu min 200dp / maks 280dp. Tidak disentuh: gesture tutup drawer (Bagian 1, dibatalkan user), `SettingsRepository.kt` / `HomeViewModel.kt` (Bagian 2, sudah hijau), scroll/perf drawer (Bagian 4, worker lain), versionCode/versionName.
- **File diubah:** `ui/components/AppGridItem.kt` (posisi tekan + signature `onLongClick: (Offset) -> Unit`), `ui/components/AppLongPressMenu.kt` (param `offset`, helper `longPressMenuOffset`, warna solid eksplisit + padding + lebar), `ui/drawer/DrawerScreen.kt`, `ui/home/HomeScreen.kt` (grid + `DockBar.onAppLongClick: (AppInfo, Offset) -> Unit`), `ui/folder/FolderSheet.kt` (jangkar + koordinat konten sheet).
- **Verifikasi:** `verify_kotlin_syntax.py` 0 hard error (61 file Kotlin, 10 XML). Validator sempat menolak 3 hal saat penulisan pertama (import `awaitPointerEvent`/`awaitPointerEventScope` — keduanya member, bukan top-level — dan `Modifier` belum di-import di `AppLongPressMenu.kt`); diperbaiki, lalu 0 error.
- **Commit / CI:** commit kode f45b35f0, CI hijau run 46767176907 (https://github.com/arbdevai/slauncher/actions/runs/46767176907). Commit docs ini mencatat akar masalah + commit kode + run CI.

## v1.2.1 — Bagian 4/4 Scroll drawer mulus tanpa ikon blank (SELESAI)

- **Akar masalah (diagnosis dari kode, bukan tebakan) — bukan cache kosong, bukan cache kekecilan:** (1) Pemanasan SUDAH mengisi cache memori + disk — `LauncherAppsRepository.warmUpIcons` memanggil `IconEngine.loadIcon` untuk semua aplikasi (ukuran drawer 56dp) dan `loadIcon` menaruh hasilnya ke `memoryCache` maupun `IconCache` disk; log user v1.2.0 membuktikan: 64 ikon dalam 214 ms, 0 di antaranya >25 ms (semua hit, tidak ada render ulang). (2) LRU memori (1/8 heap, `IconEngineImpl.MEMORY_CACHE_MAX_KB`) jauh lebih besar dari kebutuhan: 64 ikon x 56dp x densitas ~2.0 = 112px, ~49 KB per ikon ARGB_8888, total ~3 MB — sekitar sepersepuluh dari ~32 MB (heap 256 MB di Redmi 9C). (3) Yang blank adalah jalur MUAT-nya: `AppIcon` HANYA memuat lewat `produceState` dengan nilai awal null — tiap item yang masuk komposisi menampilkan `IconPlaceholder` di frame pertamanya, WALAU ikonnya sudah hangat di memori, karena korutin producer harus diluncurkan, `loadIcon` melompat ke `Dispatchers.Default` walau hit memori, lalu hasilnya memicu rekomposisi. Saat fling cepat puluhan item masuk per frame dan semuanya blank 1 frame atau lebih (pop terlihat); item yang keluar layar lalu masuk lagi mengulang `produceState` dari nol karena komposisinya dibuang, jadi blank muncul lagi saat scroll bolak-balik. (4) Thread sudah benar, bukan penyebab: render di `Dispatchers.Default`, decode disk di `Dispatchers.IO` (`IconCache.get`, di bawah satu `Mutex`), konversi `asImageBitmap()` hanya pembungkus tipis tanpa salin piksel; `trimToSize` di-throttle 30 detik sehingga scroll tidak memicu pemindaian direktori. (5) Catatan "home: grid tampil 295805 ms" di log BUKAN bug performa — hanya elapsed time sejak proses mulai, tidak dikejar.
- **Perbaikan:** (a) `IconEngine.getCachedIcon(...)` baru (interface `IconEngine.kt` + `IconEngineImpl.kt`): intip SINKRON cache memori dengan kunci yang sama persis dengan `loadIcon` (packageName + versionCode + pack aktif + ukuran) + penjaga generasi yang sama (bila cache dibatalkan di antara baca generasi dan baca memori, kembalikan null). Baca `LruCache` tersinkronisasi, aman dari main thread, tanpa sentuh disk. (b) `AppIcon.kt`: nilai awal `produceState` kini hasil intip sinkron itu (via `remember` berkunci sama) — ikon hangat langsung tampil di frame pertama komposisi item, tanpa satu frame placeholder pun; ikon dingin (intip null) tetap memakai jalur async lama + placeholder seperti sebelumnya. Ganti pack: intip null (memori dikosongkan `invalidateAll`) dan bitmap lama tetap tampil selama producer memuat yang baru — perilaku lama dipertahankan. (c) Prefetch grid DICABUT sebelum mendarat: `beyondViewportItemCount` di `LazyVerticalGrid` sempat ditambahkan (2 baris = 10 item) tapi `LazyVerticalGrid` di Compose BOM 2025.09.00 TIDAK punya parameter itu (hanya `LazyColumn`/`LazyRow`) — push pertama gagal CI persis di parameter ini (lihat "Commit / CI"); prefetch lewat grid tidak bisa tanpa bump BOM, di luar scope bagian ini — yang menghilangkan blank adalah intip sinkron + pemanasan yang sudah ada. `DrawerScreen.kt` hanya berisi komentar yang mencatat pencabutan ini; perilaku gesture tutup drawer (Bagian 1/4, drag ≥72dp di paling atas menutup, fling tidak pernah menutup) dan jangkar menu long-press (Bagian 3/4) TIDAK diubah.
- **File diubah:** `core/icons/IconEngine.kt` (metode `getCachedIcon`), `core/icons/IconEngineImpl.kt` (implementasi + KDoc akar masalah), `ui/components/AppIcon.kt` (nilai awal `produceState` = intip sinkron), `ui/drawer/DrawerScreen.kt` (hanya komentar pencabutan prefetch). Tidak disentuh: `SettingsRepository.kt` / `HomeViewModel.kt` (Bagian 2, sudah hijau), `AppGridItem.kt` / `AppLongPressMenu.kt` (Bagian 3, sudah hijau), `LauncherAppsRepository.kt` (pemanasan + loadApps sudah benar), versionCode/versionName (tetap 10200/1.2.0), R8 tetap mati.
- **Verifikasi:** `verify_kotlin_syntax.py` 0 hard error (61 file Kotlin, 10 XML).
- **Commit / CI:** commit kode 450402f6 ("Slauncher v1.2.1 Bagian 4/4: scroll drawer mulus tanpa ikon blank"), CI GAGAL run 46770839549 (https://github.com/arbdevai/slauncher/actions/runs/46770839549) — `:app:compileReleaseKotlin` error `DrawerScreen.kt:326 No parameter with name 'beyondViewportItemCount' found`; perbaikan commit c6cf46a0 (hapus parameter + konstanta prefetch, komentar pencabutan), CI hijau run 46773552085 (https://github.com/arbdevai/slauncher/actions/runs/46773552085). Commit docs ini mencatat akar masalah + commit kode + run CI.
- **Batas yang diketahui (butuh smoke test HP):** frame time scroll TIDAK terinstrumentasi — kelancaran di Redmi 9C tetap harus dikonfirmasi di HP (scroll cepat atas-bawah berkali-kali, ikon langsung tampil tanpa blank/pop; scroll bolak-balik tetap mulus; pemanasan tetap cepat di log Diagnostik). Ikon dingin (drawer dibuka <1 detik setelah launch sebelum pemanasan selesai, atau aplikasi baru diinstal) masih memakai jalur async + placeholder satu frame — wajar, bukan blank berkepanjangan.

## Rilis v1.2.1 (2026-12-02)

- Bagian 1/4 (dikoreksi) swipe-down di paling atas menutup drawer: commit 6bd1a91b, CI hijau run 46769189629; docs 31db8b96, CI hijau run 46770100579.
- Bagian 2/4 favorit & dock bisa dihapus sampai nol: commit 00b92f4f, CI hijau run 46765286122; docs e1c9f2a9, CI hijau run 46766215764.
- Bagian 3/4 popup long-press menempel di ikon + bentuk rapi: commit f45b35f0, CI hijau run 46767176907; docs 6c8f08c9, CI hijau run 46768272108.
- Bagian 4/4 scroll drawer mulus tanpa ikon blank: commit kode 450402f6, CI GAGAL run 46770839549 (`beyondViewportItemCount` tidak ada di `LazyVerticalGrid`); perbaikan c6cf46a0, CI hijau run 46773552085; docs c7130249, CI hijau run 46774180170.
- Commit `Release v1.2.1` d365b7f1ac81af5f49b2fdcbc75fae77acdf58f7 (version bump 10201/1.2.1 + PRD bagian 15 + STATE.md), CI hijau run 46774856571 — semua step hijau termasuk "Check for Release", "Generate professional zero-emoji release notes", "Publish tagged release".
- Release (terverifikasi via halaman Release): https://github.com/arbdevai/slauncher/releases/tag/v1.2.1 — tag v1.2.1, bukan draft/prerelease, 5 APK: Slauncher-arm64-v8a-v1.2.1.apk (45.68 MB, SHA-256 eccdd5e5f54500fa49489da0948d9e24192e9f69b3714643f3f61d5ac511f493), Slauncher-armeabi-v7a-v1.2.1.apk (45.68 MB, SHA-256 75c5c85e060a42c94cf01c978b63260646379af5482273bf82526be34740fc0c), Slauncher-universal-v1.2.1.apk (45.70 MB, SHA-256 d6de45ac3f2d4821fc776dee808a7f2ae2be760fd4cc26ab98db1ee7ead7dc4d), Slauncher-x86-v1.2.1.apk (45.68 MB, SHA-256 3377a8479931d20a38e0b98e6c2c3c9bf823779d53c20ed54711b6346a169a8b), Slauncher-x86_64-v1.2.1.apk (45.68 MB, SHA-256 449916bd429527054b10b4774098e529a2eaba93a83fe76a27726d28091a2c86).
- R8 TETAP MATI di v1.2.1.

## Smoke Test v1.2.1 (jalankan di HP setelah instal APK v1.2.1 — verifikasi hotfix, bukan klaim CI)
Jalankan di Redmi 9C (utama, perangkat user) dan Pixel 9 Pro XL bila tersedia.
- [ ] Gesture tutup drawer: buka drawer, scroll ke tengah daftar, swipe-down (drag) — daftar menggulir balik ke atas, drawer TIDAK menutup; setelah daftar di paling atas, drag ke bawah ≥72dp — drawer TERTUTUP ke Home; fling cepat ke bawah dari tengah daftar — drawer TIDAK boleh tertutup tidak sengaja; back sistem tetap menutup drawer.
- [ ] Favorit & dock bisa dihapus sampai nol: hapus favorit satu per satu sampai nol — grid Favorit tetap kosong, tidak muncul lagi; tutup paksa + buka lagi — favorit tetap kosong; hapus dock satu per satu sampai nol — dock hanya menampilkan tombol buka drawer, setelah restart tetap kosong; hapus favorit tidak mengubah dock dan sebaliknya; hapus data aplikasi — Home terisi 4 favorit + 4 dock default seperti instal baru.
- [ ] Popup long-press menempel di ikon: long-press ikon di kolom tengah/kanan drawer — popup muncul di dekat ikon yang ditekan, tidak menempel tepi kiri, tidak terpotong tepi kanan; long-press ikon kolom kiri — popup mulai dari dekat ikon, tidak keluar layar; sama di Home favorit/dock (termasuk ikon dock paling bawah — popup muncul di atas ikon bila tidak muat di bawah); bentuk: solid #1E1E1E, sudut membulat, padding rapi, tanpa border/tint/bayangan; tap biasa tetap meluncurkan aplikasi; long-press area kosong Home tetap membuka Opsi Home.
- [ ] Scroll drawer mulus tanpa blank: buka drawer, scroll cepat atas-bawah berkali-kali — ikon langsung tampil tanpa blank/pop; scroll bolak-balik tetap mulus; log Diagnostik: pemanasan tetap cepat (64 ikon, 0 >25 ms).
- [ ] Updater: Settings > Pembaruan mendeteksi v1.2.1 sebagai versi terbaru setelah update dari v1.2.0 (updater v1.2.0 → v1.2.1).
- [ ] Regresi v1.2.0: wallpaper sistem tampil ("digambar-OS"); semua permukaan solid tanpa border/tint; ikon tampil normal tanpa kotak; tombol widget raksasa tetap hilang; drawer TIDAK force close; folder, hide/unhide, backup/restore, icon pack — semua seperti v1.2.0.

## v1.2.0 — Rewrite UI dari nol (mode otonom, 2026-12-02)

Keputusan user 2026-12-02 ~03:57 WIB: STOP patch berlapis, rewrite UI Slauncher dari nol (v1.2.0), bukan fork Lawnchair. Yang dipertahankan: updater, AppLogger + crash handler + Diagnostik, widget host, LauncherAppsRepository dedup, DrawerViewModel/FuzzySearch, folder, gesture, menu long-press Home, struktur Settings. Yang dihapus total: token Glass.kt (GlassSurface/Dock/SearchBar/Sheet/Folder, edge-light, tint, shadow 24 dp), pipeline ikon bertema IconEngine (plate, chroma-key, glyph backing, mask squircle), pill raksasa "+ Tambah widget". Dibangun ulang dari spesifikasi DrxTool: hitam pekat #000000, permukaan solid #1E1E1E/#2A2A2A TANPA border/tint/shadow, lime #C6F135 hanya sebagai isi solid, ikon di-render apa adanya (tanpa plate/border/pemrosesan); perbaiki lag scroll drawer (satu loadApps per proses, tanpa analisis per-piksel saat render) + perbaiki kegagalan muat wallpaper sistem. Dikerjakan per bagian, tiap bagian commit + push + CI sendiri. R8 TETAP MATI di v1.2.0. `versionCode`/`versionName` 10200/1.2.0 (bump di commit Release Bagian 6/6).

### Bagian 1/6 — Token desain baru + hapus Glass.kt (SELESAI)

- **Dihapus total:** `app/src/main/java/com/arbdevai/slauncher/ui/theme/Glass.kt` — `GlassSurface`, `GlassDock`, `GlassSearchBar`, `GlassSheet`, `GlassFolder`, tint lime 0.06–0.08 + tint putih 0.06, `glassEdgeLightColor` (border lime 1 dp alpha 0.55), shadow Compose 24 dp di permukaan, `GlassMenuContainerColor`/`GlassMenuBorder`. `LocalWallpaperLuminance` sudah tidak ada di file itu sejak v1.1.4 (grep bersih).
- **Dibuat:** `ui/theme/SlauncherSurfaces.kt` — token dari nol. Permukaan memakai warna solid yang SUDAH ada di `Theme.kt` (`surfaceContainerHigh` #1E1E1E, `surfaceContainerHighest` #2A2A2A) lewat `MaterialTheme.colorScheme`, tidak didefinisi ulang. `SlauncherSurface` = Box + background solid + shape, tanpa border/tint/shadow; token `SlauncherDock` (24 dp), `SlauncherSearchBar` (20 dp), `SlauncherSheet` (atas 24 dp), `SlauncherFolder` (20 dp) — radius sama seperti token lama supaya layout tidak berubah. `SlauncherAccentSurface` = isi solid lime (`secondaryContainer` = #C6F135 di kedua tema, isi hitam `onSecondaryContainer`) untuk aksi utama/aktif — satu-satunya tempat lime dipakai sebagai permukaan. `WallpaperBackground` PINDAH ke file ini utuh dari Glass.kt (bukan permukaan kaca — gambar latar user, tetap tampil; Bagian 2/6 yang memperbaiki kegagalan muatnya) supaya import `ui.theme.WallpaperBackground` di call site tidak berubah.
- **Dimigrasi (hanya ganti permukaan, logika TIDAK disentuh):** `AppLongPressMenu.kt` (containerColor = `surfaceContainerHigh`, param `border` dihapus, `shadowElevation` 8 dp → 0 dp — menu adalah permukaan, jadi ikut aturan tanpa shadow), `DrawerScreen.kt` + `SearchScreen.kt` (`GlassSearchBar` → `SlauncherSearchBar`), `HomeScreen.kt` (`GlassDock` → `SlauncherDock`), `HomeEmptySpaceMenu.kt` + `FolderSheet.kt` (`GlassSheet` → `SlauncherSheet`), `FolderGridItem.kt` (`GlassFolder` → `SlauncherFolder`), KDoc `IconEngineImpl.kt` (`[GlassSurface]` → teks polos `SlauncherSurface`, tanpa import baru).
- **Sengaja TIDAK disentuh di bagian ini (Bagian 2):** `core/glass/GlassCapabilities.kt` (dipakai `IconEngineImpl`/`AppIcon` untuk plate ikon frosted) dan `ui/components/AppIcon.kt` (`GlassIconPlaceholder`) — keduanya bagian dari pipeline ikon yang dihapus total di Bagian 2. Logika render plate ikon TIDAK diubah; tidak ada konstanta Glass yang dipindah ke `IconEngineImpl` karena `IconEngineImpl` tidak mereferensikan simbol Glass.kt (hanya `GlassCapabilities` + KDoc).
- **Verifikasi:** `verify_kotlin_syntax.py` 0 hard error; grep `GlassSurface|GlassDock|GlassSearchBar|GlassSheet|GlassFolder|GlassMenu|glassEdgeLight` di `app/src` hanya kena KDoc riwayat di `SlauncherSurfaces.kt` sendiri.
- **Commit / CI:** commit 7ec80612, CI hijau run 46744219805 (semua step hijau; step "Generate professional zero-emoji release notes" + "Publish tagged release" skipped — bukan commit Release).
- **Commit docs:** e03d20bc (STATE.md Bagian 1/6 + status), CI hijau run 46745275925.

### Bagian 2/6 — Icon engine polos tanpa plate (SELESAI)

- **Dihapus total (pipeline ikon bertema):** `IconEngineImpl.drawPlate` (plate squircle solid #1E1E1E + border lime 0.90) + seluruh konstanta plate (`PLATE_FILL_COLOR`, `PLATE_ACCENT_COLOR`, `PLATE_ALPHA_GLASS/FROSTED`, `PLATE_BORDER_ALPHA_GLASS/FROSTED`, `PLATE_BORDER_WIDTH_FRACTION`, `CONTENT_FRACTION` 0.70); `drawIconContent` (mask squircle saveLayer + DST_IN); `drawAdaptiveIconContent` (foreground-saja AdaptiveIcon); `drawLegacyIconContent` + `tryKeyOutBackground` + `cornerMeanColor` (chroma-key sudut); `analyzeGlyph` + `GlyphInfo` + `drawGlyphBacking` (analisis per-piksel: luminance Rec.709, `DARK_GLYPH_LUMINANCE` 0.40, `GLYPH_BACKING_COLOR/ALPHA`, `GLYPH_BACKING_PADDING_FRACTION`, `GLYPH_ALPHA_THRESHOLD`, `MIN_GLYPH_FRACTION`, `KEY_CORNER_MAX_DISTANCE`, `KEY_DISTANCE_FULL/FEATHER`, `MIN_KEYED_FRACTION`); `renderDrawableToBitmap` (bitmap sementara untuk analisis). Tidak ada lagi analisis per-piksel saat render — salah satu penyumbang lag scroll drawer ikut hilang.
- **Dibangun ulang:** `IconEngineImpl.renderIcon` kini satu langkah — drawable digambar penuh ke bitmap `sizePx` x `sizePx` apa adanya (`setBounds(0, 0, sizePx, sizePx)` + `draw`); `AdaptiveIconDrawable` menggambar foreground + background-nya sendiri, drawable legacy maupun dari icon pack digambar utuh dengan cara yang sama. `renderFallback` sama polosnya (ikon sistem `sym_def_app_icon` digambar penuh, tanpa plate). Render tetap di `Dispatchers.Default`; cache memori LRU + cache disk + `iconGeneration`/`setIconPack`/`invalidateAll` tidak berubah.
- **Dihapus:** `core/glass/GlassCapabilities.kt` beserta direktori `core/glass/` — satu-satunya pemakai adalah pipeline ikon (`IconEngineImpl.frostedPlate` + `AppIcon` placeholder); grep membuktikan tidak ada pemakai lain (bukan MainActivity, bukan Settings). Tidak ada yang perlu dimigrasi; tidak ada referensi gantung.
- **Placeholder:** `GlassIconPlaceholder` dihapus dari `AppIcon.kt`, diganti `IconPlaceholder` — kotak polos netral, satu warna solid permukaan (`MaterialTheme.colorScheme.surfaceContainerHigh`, #1E1E1E di tema gelap), tanpa border, tanpa sheen, tanpa bentuk khusus, identik untuk semua ukuran. Satu-satunya call site lain, `FolderGridItem.kt` (slot kosong mini-grid folder), dimigrasi ke `IconPlaceholder`. `produceState` + `loadIcon` + `catch (Throwable)` + kunci `iconGeneration` di `AppIcon` dipertahankan utuh (perbaikan v1.1.5).
- **Cache disk v8:** `IconCache.CACHE_KEY_VERSION` 7 → 8 — bitmap mentah hasil render polos tidak akan pernah kena-hit bitmap ber-plate lama; file lama terhapus sendiri oleh `trimToSize` sebagai file tertua.
- **Keputusan — `SquircleShape.kt` DIPERTAHANKAN utuh:** bukan hanya dipakai plate/mask/placeholder ikon — `DrawerScreen.kt:320` + `HomeScreen.kt:675` memakainya sebagai shape `SkeletonBox` grid (loading skeleton drawer/Home). Menghapusnya akan memaksa menyentuh kedua layar itu di luar scope bagian ini. `createAndroidSquirclePath` kini tanpa pemanggil (satu-satunya pemakai adalah `IconEngineImpl` lama) tapi dibiarkan sebagai bagian class shape tersebut, bukan dihapus terpisah.
- **Keputusan — icon pack dipertahankan apa adanya:** `IconPackRepository` + `setIconPack` + `iconGeneration` tidak disentuh; drawable dari pack dirender penuh seperti drawable sistem, tanpa pemrosesan. `LauncherAppsRepository` + dedup + kunci `componentName.flattenToString()` tidak disentuh. Home/Drawer/Search/Settings/folder/widget/updater/log tidak disentuh.
- **Verifikasi:** `verify_kotlin_syntax.py` 0 hard error (61 file Kotlin — turun dari 62 karena `GlassCapabilities.kt` dihapus — 10 XML); grep `GlassCapabilities|GlassIconPlaceholder|PLATE_|drawPlate|tryKeyOutBackground|analyzeGlyph|drawGlyphBacking|GLYPH_|DARK_GLYPH|KEY_CORNER|KEY_DISTANCE|MIN_GLYPH|MIN_KEYED|CONTENT_FRACTION` di `app/src` hanya kena KDoc riwayat di `IconEngineImpl.kt`/`AppIcon.kt`/`IconEngine.kt`/`IconCache.kt` sendiri.
- **Commit / CI:** commit 7c2b0c01, CI hijau run 46746096653 (semua step hijau; step "Generate professional zero-emoji release notes" + "Publish tagged release" skipped — bukan commit Release).
- **Commit docs:** acb7e4b0 (STATE.md Bagian 2/6 + status), CI hijau run 46747243324.

### Bagian 3/6 — Home baru tanpa tombol widget raksasa (SELESAI)

- **Dihapus total:** tombol "+ Tambah widget" di `feature/widgets/WidgetArea.kt` — `Button` full-width 52dp lime (`ButtonDefaults.buttonColors` VoltLime #C6F135 + teks hitam, `RoundedCornerShape(20.dp)`, komentar "supaya terasa sebagai CTA utama Home") beserta seluruh logika pemilih yang HANYA dipakai tombol itu: state `pickerProviders`, `rememberWidgetAddLauncher` + `WidgetAddLauncher` lokal (`addLauncher`), blok dialog `WidgetProviderPickerDialog`, variabel `activity`, lambda `showMessage` + `scope` lokal, dan import yang ikut mati (`Activity`, `AppWidgetProviderInfo`, `Button`, `ButtonDefaults`, `Icons.Filled.Add`, `RoundedCornerShape`, `Column`, `padding`, `Color`). Verifikasi pemakaian: `rememberWidgetAddLauncher` + `WidgetProviderPickerDialog` di file ini tidak dipakai tempat lain — HomeScreen punya instance sendiri untuk menu long-press (lihat di bawah), jadi tidak ada yang patah.
- **Satu-satunya jalur tambah widget sekarang:** menu long-press area kosong Home > Opsi Home > Widget (`HomeScreen.kt` + `WidgetAddLauncher` + `WidgetProviderPickerDialog` di sana, tidak diubah). Tidak ada jalur tambah widget baru yang dibuat.
- **Dipertahankan utuh di `WidgetArea.kt`:** placements (`store.placements` + `sortedBy position`), `AppWidgetHost` (`WidgetHostManager`, `startListening`/`stopListening` di `DisposableEffect`), resize + hapus widget (`WidgetHostItem` tidak disentuh), `WidgetPlacementStore`, `SnackbarHost` + `snackbarHostState` (tetap di-render di `Box` area widget). `Column` pembungkus yang kini hanya berisi loop dihapus — loop placements langsung di dalam `Box`.
- **Home dibangun ulang (verifikasi + bersih-bersih, tanpa ubah logika):** `HomeScreen.kt` sudah memakai token Bagian 1/6 (`SlauncherDock`, `WallpaperBackground` fallback `background` #000000 tema gelap) — audit membuktikan TIDAK ada sisa border/tint/shadow/Glass/sheen di Home; judul "Favorit" + dot lime dipertahankan; grid favorit memakai ikon polos Bagian 2/6 — `AppGridItem.kt` memanggil `AppIcon` langsung tanpa wrapper plate/border (hanya KDoc usang "ikon squircle" yang dibetulkan jadi "ikon polos"); folder memakai `SlauncherFolder` solid (KDoc "plate squircle solid" dibetulkan). `HomeViewModel` TIDAK disentuh. Gesture Home (`HomeGestureScrollConnection`, `RecentsGestureTracker`, ghost-touch fix, double-tap kunci layar), menu long-press item, menu long-press area kosong (`HomeEmptySpaceMenu.kt`), folder, animasi navigasi — semua TIDAK disentuh.
- **Komentar usang dibetulkan:** `HomeScreen.kt` (3 sebutan pill "Tambah widget" → jalur menu long-press satu-satunya), `WidgetPicker.kt` (KDoc alur + `addWidget` → titik masuk menu long-press), `Theme.kt` (komentar primary terang: pill yang dimaksud sudah dihapus), `AppGridItem.kt` + `FolderGridItem.kt` (KDoc). `docs/PRD.md` TIDAK diubah — sebutan pill di sana adalah riwayat v1.1.3/v1.1.5, bukan perilaku saat ini.
- **Keputusan — `WidgetArea` kosong tetap merender `Box` + padding:** bila belum ada widget terpasang, area widget kini kosong (hanya padding 12dp vertikal dari modifier HomeScreen, ~24dp ruang kosong) — tidak ada placeholder/pesan pengganti. Alasan: Home memang sengaja tidak menampilkan semua aplikasi dan tidak butuh CTA; ruang kosong itu hilang sendiri begitu widget pertama ditambah. Bila koordinator/user merasa 24dp itu mengganggu, opsi: kembalikan `WidgetArea` hanya bila placements tidak kosong — bukan tambah tombol lagi.
- **Verifikasi:** `verify_kotlin_syntax.py` 0 hard error (61 file Kotlin, 10 XML); grep `Glass|sheen|tint(` di `ui/home/` + `WidgetArea.kt` bersih; grep "Tambah widget" di `app/src` hanya kena komentar riwayat di `Theme.kt`/`HomeScreen.kt`/`WidgetArea.kt`.
- **Commit / CI:** commit 7aab6c2f, CI hijau run 46748348339 (semua step hijau; step "Generate professional zero-emoji release notes" + "Publish tagged release" skipped — bukan commit Release).
- **Commit docs:** 8d6ced5e (STATE.md Bagian 2 commit docs + Bagian 3/6), CI hijau run 46749609547.

### Bagian 4/6 — Drawer + Search baru + single loadApps (SELESAI)

- **Drawer dibangun ulang (`ui/drawer/DrawerScreen.kt`):** audit membuktikan grid SUDAH solid tanpa wrapper plate/border/shadow di item — `AppGridItem` memanggil `AppIcon` polos Bagian 2/6 langsung, search bar memakai token solid `SlauncherSearchBar` Bagian 1/6; grep `border(|Brush|Gradient|shadow(` di file ini + `SearchScreen.kt` + `AppGridItem.kt` + `LauncherAppsRepository.kt` bersih (hanya KDoc). Yang diubah: jarak antar sel grid 12dp → 8dp (skeleton disamakan supaya sejajar) — sel melebar ~54dp → ~58dp dengan 5 kolom tetap, padding tepi 20dp tidak berubah; KDoc ditulis ulang sebagai rebuild v1.2.0.
- **Label panjang (`ui/components/AppGridItem.kt`):** 13sp/16sp → **12sp/15sp**. Sel grid 5 kolom hanya ~58dp: di 13sp nama 19 huruf ("APKMirror Installer") tidak muat 2 baris; di 12sp tiap baris memuat ~9 huruf sehingga nama itu tampil penuh ("APKMirror" / "Installer"). Keputusan ini mengembalikan ukuran v1.1.2 (13sp adalah bump v1.1.3 Bagian 5/5). Item ini dipakai Home dan drawer bersama, jadi label Home ikut 12sp — tetap konsisten, masih terbaca. **Batas jujur:** nama yang butuh 3 baris ("Bus Simulator Indonesia", 23 huruf) tetap terpotong ellipsis di baris kedua — itu batas grid 5 kolom, bukan bug; kolom tidak dikecilkan demi nama panjang.
- **Search dibangun ulang (`ui/search/SearchScreen.kt`):** satu-satunya border yang tersisa adalah chip shortcut — `AssistChip` bawaan adalah chip outline (border outlineVariant). Kini solid tanpa border: `AssistChipDefaults.assistChipColors(containerColor = surfaceContainerHigh)` + `border = null`, sesuai aturan token Bagian 1/6. Bilah pencarian sudah token solid Bagian 1/6, ikon hasil polos Bagian 2/6 (`AppIcon` langsung, 48dp). **Dipertahankan utuh:** `DrawerViewModel` + `FuzzySearch` + logika filter + dedup `distinctBy packageName` + kunci lazy list `componentName.flattenToString()` — perilaku pencarian tidak berubah; `SearchViewModel` tidak disentuh.
- **Kelancaran scroll — yang diverifikasi dari kode (bukan klaim tanpa bukti):** (1) tidak ada analisis per-piksel per item — pipeline itu dihapus total di Bagian 2/6, `IconEngineImpl.renderIcon` hanya `drawable.draw` penuh ke bitmap; (2) decode hanya dari cache — `IconEngineImpl.loadIcon` cek memori LRU dulu (1/8 heap), lalu disk (`IconCache.get`, `BitmapFactory.decodeFile` di `Dispatchers.IO` di bawah satu `Mutex`), baru render bila miss; render di `Dispatchers.Default`, `trimToSize` di-throttle 30 detik sehingga scroll tidak memicu pemindaian direktori; (3) tidak ada render ulang saat scroll masuk-keluar layar — `AppIcon.produceState` kuncinya stabil (packageName/componentName/versionCode/sizePx/iconGeneration) dan hit memori LRU mengembalikan bitmap yang sama; (4) `LazyVerticalGrid` drawer + `LazyColumn` search punya `key = componentName.flattenToString()` + `contentType = "app"`; (5) menu long-press di-hoist (satu menu per layar, di luar lazy list — DrawerScreen + SearchRow tidak membuat menu per baris); (6) `TouchLogger.log` di `AppGridItem`/`SearchRow` langsung kembali bila sakelar diagnosis mati (nol overhead saat mati); (7) skeleton `SkeletonComponents.kt` pulse solid (tanpa gradien, tanpa `Brush`), `SquircleShape` di skeleton drawer hanya bentuk, bukan border; (8) `WallpaperBackground` di belakang grid hanya menggambar satu bitmap statis (`remember` pada perubahan bitmap) + scrim solid bila wallpaper terang — tidak ada kerja per frame per item. **Batas verifikasi:** tidak ada emulator/HP di VM — kelancaran di Redmi 9C tetap harus dikonfirmasi smoke test di HP (frame time scroll tidak terinstrumentasi).
- **loadApps SATU KALI per proses — akar pemicu ganda (bukti kode):** hanya ada TIGA pemanggil `loadApps` di seluruh `app/src`: (a) `init` repository (`scope.launch { loadApps() }`, `Dispatchers.Default`); (b) `HomeViewModel.init` → `appRepository.refresh()` (satu-satunya pemanggil `refresh()`); (c) receiver perubahan paket. Pemicu ganda deterministiknya adalah (a)+(b): `refresh()` datang selagi pemuatan init masih berjalan → CAS `loadInProgress` gagal → kode lama MENYETEL `reloadRequested = true` untuk SEMUA pemanggil yang dilewati → `finally` pemuatan init meluncurkan SATU pemindaian penuh kedua yang tidak perlu. Tiap broadcast paket yang tiba selagi pemuatan berjalan menambah satu pemindaian lagi — persis pola log user v1.1.5 (loadApps 3–4x per launch, pertama 1229 ms lalu 252 ms, dst. + "loadApps dilewati: pemuatan sedang berjalan"). **Perbaikan (`data/repository/LauncherAppsRepository.kt`, hanya file ini):** `loadApps(force: Boolean = false)` — hanya pemanggil PAKSA (receiver paket, `force = true`) yang boleh menyetel `reloadRequested`; pemanggil non-paksa yang dilewati kini hanya mencatat "loadApps dilewati: pemuatan awal sedang berjalan" dan memakai hasil pemuatan yang sedang berjalan. Pemeriksaan `initialLoadCompleted` diulang SETELAH CAS berhasil (balapan: init selesai di antara pemeriksaan luar dan CAS tidak lagi memicu pemindaian kedua). Muat ulang di `finally` kini `loadApps(force = true)` — wajib paksa, karena `initialLoadCompleted` sudah true dan `loadApps()` biasa akan langsung kembali tanpa memindai sehingga perubahan paket yang dijadwalkan ulang hilang. Receiver tetap memuat ulang penuh saat aplikasi diinstal/dihapus/diubah (pemuatan ulang yang sah, digabung max satu kali per burst bila beberapa broadcast tiba selagi memuat). **Dipertahankan:** format log performa `AppLogger` ("loadApps: N aplikasi dalam X ms (versionCode batch: N paket)") tidak berubah; `refresh()`/`AppRepository` tidak berubah; `HomeViewModel` tidak disentuh.
- **Dipertahankan:** menu long-press drawer (hoisted, satu menu per layar) + folder dari drawer (`AddToFolderDialog`) + hide/unhide, animasi drawer vertikal di `SlauncherNav` (buka `slideInVertically { height -> height }`, tutup `slideOutVertically { height -> height }` — diverifikasi, tidak disentuh), skeleton loading, `DrawerViewModel`/`SearchViewModel`/`FuzzySearch`. **Tidak disentuh:** Home, Settings, widget, updater, log, `versionCode`/`versionName` (tetap 10105/1.1.5), R8 tetap mati.
- **Verifikasi:** `verify_kotlin_syntax.py` 0 hard error (61 file Kotlin, 10 XML).
- **Commit / CI:** commit 33cd0f26, CI hijau run 46751400084 (semua step hijau; step "Generate professional zero-emoji release notes" + "Publish tagged release" skipped — bukan commit Release).
- **Commit docs:** d8480ab3 (STATE.md Bagian 4/6 + status), CI hijau run 46752496043.

### Bagian 5/6 — Sheet/folder/Settings solid + wallpaper sistem (SELESAI)

- **Audit permukaan (grep `border|shadow|Brush|Gradient|copy(alpha|tint` + baca kode):**
  - `ui/folder/FolderSheet.kt` — BERSIH: `SlauncherSheet` solid; `ModalBottomSheet containerColor = Transparent` + drag handle default; `OutlinedTextField` di dialog ganti nama dipertahankan (outline input adalah affordance field teks, bukan border permukaan); `AlertDialog` (ganti nama/hapus/tambah) memakai default M3 — dialog adalah overlay modal, bukan permukaan token, jadi elevasinya tidak dinolkan (keputusan yang sama dengan Bagian 1/6).
  - `ui/folder/FolderGridItem.kt` — BERSIH: `SlauncherFolder` solid, `IconPlaceholder` solid, ikon mini polos Bagian 2/6; satu-satunya `tint` adalah warna ikon folder (`onSurface`), bukan tint permukaan. Hanya komentar usang yang dibetulkan: label folder 13sp diklaim "selaras label aplikasi" padahal label aplikasi 12sp sejak Bagian 4/6 (grid Home 4 kolom vs drawer 5 kolom — 13sp dipertahankan, ukuran tidak diubah).
  - `ui/home/HomeEmptySpaceMenu.kt` — sheet "Opsi Home" BERSIH, hitam solid: jalurnya `SlauncherSheet` → `SlauncherSurface` → `background(surfaceContainerHigh)` solid, tanpa border/tint/shadow — tint lime 0.06–0.08 memang sudah mati bersama Glass.kt (Bagian 1/6), tidak ada sisa di jalur ini. Ikon baris memakai `tint = primary` (lime) — itu aksen ikon, bukan tint permukaan; dipertahankan.
  - `ui/components/AppLongPressMenu.kt` — DIVERIFIKASI saja (sudah dimigrasi Bagian 1/6): `containerColor = surfaceContainerHigh` solid, `shadowElevation = 0.dp`, tanpa border. Tidak diubah.
  - `ui/settings/SettingsScreen.kt` + `ui/settings/WallpaperPickerContent.kt` — SATU temuan: `SettingsCard` memakai M3 `Card` dengan elevation default 1dp (bayangan + tonal lift) — kini `elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)`. Sisanya bersih: divider garis solid `outline` alpha 0.5, `Switch`/`RadioButton` default M3 (lime hanya di kontrol aktif, sesuai spek), `TextButton` teks lime (aksen), `TopAppBar` tanpa scrollBehavior (tanpa shadow), judul grup lime (teks aksen). Swatch wallpaper solid, struktur 4 grup dipertahankan.
- **Akar gagal wallpaper sistem — BUKAN live wallpaper, BUKAN ukuran layar (bukti dok. resmi + log):** HP user Redmi 9C = LineageOS 21 = Android 14. Dok. resmi `WallpaperManager` (developer.android.com): mulai Android 13 "directly accessing the wallpaper is not possible anymore, instead the default system wallpaper is returned"; mulai Android 14 `getDrawable()`/`getWallpaperFile()` "will always throw a `SecurityException`" — hanya pemegang `MANAGE_EXTERNAL_STORAGE` (akses semua file, tidak pantas diminta launcher) yang masih bisa. Inilah yang menjelaskan log user v1.1.5 persis: kedua jalur gagal di SETIAP launch dalam ~7 ms (tanpa kerja decode sama sekali — `drawable` melempar SecurityException yang ditangkap try/catch, `getWallpaperFile` melempar di runCatching). Diagnosis Wave 2 (toBitmap tanpa ukuran) hanya benar untuk Android 12 ke bawah. Hipotesis lain yang DIPERIKSA dan GUGUR: ukuran layar 0x0 (screenSizePx punya fallback displayMetrics — tidak mungkin 0 di HP nyata); DataStore source default bukan system (default = system, terverifikasi di SettingsRepository); live wallpaper sebagai penyebab utama (di Android 14 wallpaper STATIS pun gagal dengan cara yang sama; live wallpaper hanya salah satu kasus dari pola yang sama).
- **Perbaikan wallpaper sistem (cara yang dipakai semua launcher — dok. `getDrawable` sendiri menunjuk ke flag ini):**
  - `MainActivity.kt`: `window.addFlags(FLAG_SHOW_WALLPAPER)` + `window.setBackgroundDrawableResource(android.R.color.transparent)` di onCreate sebelum setContent — sistem menggambar wallpaper (statis maupun live) di belakang jendela; flag dinyalakan permanen karena aman: sumber bawaan/gambar sendiri menutupinya dengan bitmap opak mereka.
  - `WallpaperRepository.kt`: `WallpaperState` tambah `showSystemWallpaper: Boolean` — true bila sumbernya sistem (atau fallback ke sistem) dan tidak ada bitmap. `loadSystemWallpaper()` langsung return null di API >= 33 tanpa mencoba (di Android 13 mencoba pun berisiko menampilkan wallpaper bawaan yang SALAH); jalur bitmap dipertahankan untuk Android 12 ke bawah. `reload()`: luminance dari bitmap bila ada, bila tidak dari `systemWallpaperLuminance()` (warna primer `getWallpaperColors(FLAG_SYSTEM)` + rumus Rec.709 yang sama — API ini TIDAK diblokir, dok. resmi tanpa catatan batasan; bisa null bila warna masih diproses / live wallpaper tanpa onComputeColors → tanpa scrim). Log performa kini "digambar-OS" bukan "nullxnull"; bitmap null + showSystemWallpaper TIDAK LAGI dicatat ERROR (itu jalur normal di Android 13+). Receiver `ACTION_WALLPAPER_CHANGED` baru (pola LauncherAppsRepository) memuat ulang bila wallpaper sistem diganti di luar Slauncher — gambarnya diperbarui otomatis oleh sistem, tapi luminance/scrim butuh reload.
  - `ui/theme/SlauncherSurfaces.kt` (`WallpaperBackground`): tiga keadaan — bitmap ada → gambar + scrim bila terang (seperti dulu); showSystemWallpaper → TIDAK menggambar latar opak apa pun (latar tema hitam akan menutup wallpaper sistem), hanya scrim bila terang; selain itu → latar tema solid. Dipakai Home + drawer + search (ketiganya `Scaffold(containerColor = Transparent)` — terverifikasi), jadi satu perubahan ini memperbaiki ketiganya. `SlauncherTheme` tidak membungkus konten dengan Surface opak, jadi tidak ada yang menghalangi.
  - Wallpaper bawaan solid (Grafit/Kabut/Arang/Abu) TIDAK diubah.
- **Rapian WidgetArea (`feature/widgets/WidgetArea.kt`):** `if (placements.isEmpty()) return` setelah collect placements (sebelum DisposableEffect/Box) — bila belum ada widget, tidak ada node layout sama sekali sehingga padding 12dp vertikal dari call site HomeScreen tidak lagi menyisakan ~24dp ruang kosong. `startListening` hanya berjalan bila ada widget; begitu widget pertama ditambah, placements tidak kosong dan area dirender normal. `snackbarHostState` lokal, tidak dipakai tempat lain (grep) — aman.
- **Dipertahankan:** logika folder (buat/buka/ganti nama/hapus/tambah-keluarkan), hide/unhide, backup/restore, struktur Settings 4 grup, menu long-press, gesture, updater, log; Drawer/Search/Home TIDAK disentuh kecuali rapian WidgetArea; widget host, icon engine, versionCode/versionName (tetap 10105/1.1.5), R8 tetap mati.
- **Verifikasi:** `verify_kotlin_syntax.py` 0 hard error (61 file Kotlin, 10 XML).
- **Commit / CI:** commit 0b87055b, CI hijau run 46754826164 (semua step hijau; step "Generate professional zero-emoji release notes" + "Publish tagged release" skipped — bukan commit Release).
- **Batas jujur (butuh smoke test HP):** tidak ada emulator/HP di VM — CI hanya membuktikan kompilasi. Yang harus dikonfirmasi di HP: (1) Home/drawer/search menampilkan wallpaper sistem user (bukan hitam); (2) wallpaper live (bila user memakainya) juga tampil; (3) ganti wallpaper sistem di luar Slauncher lalu kembali — gambar + scrim mengikuti; (4) pilih wallpaper bawaan/gambar sendiri — tetap opak menutupi wallpaper sistem; (5) log Diagnostik: baris performa wallpaper "source=system digambar-OS" dan TIDAK ada lagi ERROR "Wallpaper gagal dimuat" untuk sumber sistem; (6) Home tanpa widget tidak lagi menyisakan ruang kosong ~24dp di atas grid; (7) kartu Settings tanpa bayangan.

## v1.1.5 — Bagian 1/2 Drawer force close (hotfix, SELESAI)

Laporan user 2026-12-02 02:43 WIB: membuka drawer ("Semua aplikasi") di v1.1.4 langsung FORCE CLOSE; di v1.1.3 drawer normal. R8 TETAP MATI di v1.1.5. `versionCode`/`versionName` tetap 10104/1.1.4 (bump dilakukan di commit Release oleh koordinator).

### Diagnosis (bukti kode + diff v1.1.3..v1.1.4, bukan tebakan)
- Diff lengkap `compare/v1.1.3...v1.1.4` (7 commit): satu-satunya perubahan fungsional di jalur drawer adalah penulisan ulang `Glass.kt` (solid), plate ikon alpha 1.0 + border 0.90 + cache v6 (`IconCache`), hapus `height(IntrinsicSize.Min)` di `DrawerScreen`/`HomeScreen`, arah `exitTransition` drawer di `SlauncherNav`, hapus `CompositionLocal` kaca di `MainActivity`, hapus field `glassEnabled`/`powerSaver`, cabut dependensi Backdrop. Tidak satu pun dari perubahan itu yang bisa melempar saat komposisi drawer: tidak ada `!!`, tidak ada indexing, tidak ada pemakaian `Local` yang sudah dihapus (grep `LocalGlassMode|LocalGlassBackdrop|LocalWallpaperLuminance|GlassMode` di `app/src` hanya kena KDoc riwayat), `DrawerViewModel` TIDAK berubah (`withTimeoutOrNull` 10 detik + `first { isNotEmpty() }` aman — timeout menghasilkan empty state, bukan crash), `GlassSurface` baru (`shadow` + `background` opak + `border` + tint `matchParentSize`) tidak punya jalur lempar.
- AKAR MASALAH (bug laten, ada sejak Fase 4 — bukan baris baru v1.1.4): `LauncherAppsRepository.loadApps()` TIDAK pernah mendedup daftar aplikasi per paket. `LauncherApps.getActivityList()` mengembalikan satu entri per LAUNCHER ACTIVITY, bukan per aplikasi — paket dengan dua activity launcher menghasilkan dua `AppInfo` dengan `packageName` yang sama. Sementara itu semua lazy list memakai `packageName` sebagai key (`DrawerScreen.kt:231`, `SearchScreen.kt:177`, `FolderSheet.kt` 2 tempat, `HomeScreen.kt` `"app:${packageName}"`). Kunci duplikat di lazy list = `IllegalArgumentException` dari Compose saat komposisi pertama grid → force close seketika saat drawer dibuka. Home lolos karena hanya menampilkan favorit (sedikit, dipilih user); drawer menampilkan SEMUA aplikasi sehingga paket ganda mana pun langsung memicu crash. Kenapa baru dilaporkan di v1.1.4 padahal kodenya sama di v1.1.3: daftar aplikasi di HP berubah (aplikasi terinstal/diupdate dengan activity launcher kedua) — tanpa jejak stack trace dari HP, paket pemicu persisnya tidak bisa dipastikan dari kode (lihat "Sisa risiko"). Perbaikan di bawah menghilangkan seluruh kelas crash ini apa pun paket pemicunya.
- Kandidat lain yang DIPERIKSA dan GUGUR: cache ikon v6 (kunci lama tidak kena-hit, file lama terhapus `trimToSize` — tidak ada jalur crash; render ulang massal pasca-update hanya beban CPU, bukan crash deterministik); `GlassSurface`/`matchParentSize` (pemakaian sesuai dokumen Box); animasi nav (hanya arah slide); `AppIcon.produceState` (sudah try/catch `Exception`, tapi TIDAK menangkap `Error` — lihat perbaikan); tidak ada pencatat uncaught exception sama sekali (grep `setDefaultUncaughtExceptionHandler` NOL) sehingga crash v1.1.4 tidak meninggalkan jejak di Diagnostik.

### Perbaikan
- `data/repository/LauncherAppsRepository.kt` (`loadApps`): `.distinctBy { applicationInfo.packageName }` sesudah filter — satu entri per paket (aktivitas pertama dipertahankan). Ini perbaikan akar: model launcher adalah satu entri per aplikasi.
- Kunci lazy list diperkeras dari `packageName` ke `componentName.flattenToString()` (unik per activity) di `ui/drawer/DrawerScreen.kt`, `ui/search/SearchScreen.kt`, `ui/folder/FolderSheet.kt` (isi folder + daftar eligible), `ui/home/HomeScreen.kt` (`"app:${componentName}"`) — pertahanan lapis kedua bila duplikat lolos lagi dari repository.
- `ui/components/AppIcon.kt`: `catch (e: Exception)` → `catch (e: Throwable)` di `produceState` — `OutOfMemoryError` saat render bitmap ikon di perangkat low-RAM kini jatuh ke placeholder solid, bukan membunuh launcher.
- Pencatat crash tak tertangkap BARU (`feature/diagnostics/AppLogger.kt` + `SlauncherApp.kt`): `AppLogger.installCrashHandler()` dipasang di `SlauncherApp.onCreate` sesudah `init`. Saat crash: jejak lengkap ditulis SINKRON ke `filesDir/logs/crash-<wallTime>.txt` (maks 5 file terbaru) + satu entri ERROR ringkas (`[crash]`) masuk buffer + logcat + file log-0.txt secara sinkron, lalu crash DITERUSKAN ke default handler sebelumnya (aplikasi tetap crash normal, tidak ditelan). Bila crash terjadi lagi, penyebab pastinya bisa dibaca di layar Diagnostik (cari sumber "crash") tanpa logcat.

### File kunci Bagian 1/2
- `data/repository/LauncherAppsRepository.kt` (distinctBy per paket)
- `ui/drawer/DrawerScreen.kt`, `ui/search/SearchScreen.kt`, `ui/folder/FolderSheet.kt`, `ui/home/HomeScreen.kt` (kunci componentName)
- `ui/components/AppIcon.kt` (catch Throwable)
- `feature/diagnostics/AppLogger.kt` (installCrashHandler + logCrash sinkron + prune 5 file)
- `SlauncherApp.kt` (pasang handler di onCreate)
- TIDAK disentuh: `ui/theme/Glass.kt`, `ui/navigation/SlauncherNav.kt`, `core/icons/*`, versionCode/versionName (tetap 10104/1.1.4), dependensi, Manifest.

### Verifikasi
- Validator `verify_kotlin_syntax.py`: 0 hard error (60 file Kotlin, 10 XML).
- Commit: `30cc3f446ef65532e1e6a01e28bfe376c64a557c` — CI hijau run 46730932737 (https://github.com/arbdevai/slauncher/actions/runs/46730932737), semua step success (step rilis skipped — commit bukan `Release v`).

### Smoke test Bagian 1/2 (jalankan di kedua HP setelah instal build ini)
- [ ] Drawer: buka dari Home (tombol grid / geser ke atas) — TIDAK force close; grid alfabetis penuh tampil; scroll panjang mulus.
- [ ] Drawer tetap menampilkan semua aplikasi (tidak ada aplikasi yang hilang karena dedup — dedup hanya membuang activity launcher kedua dari paket yang sama).
- [ ] Search, folder (isi + tambah aplikasi), Home favorit: buka semua — tidak ada force close.
- [ ] Diagnostik (hanya bila drawer sudah bisa dibuka — satu-satunya jalan ke Settings adalah lewat drawer, jadi bila drawer masih crash, layar Diagnostik tidak bisa dicapai dan tidak ada log yang bisa dikirim user): buka layar Diagnostik — entri `[crash]` dari v1.1.4 TIDAK ada (crash lama tidak tercatat karena handler baru dipasang di v1.1.5); bila crash lain terjadi nanti, entri `[crash]` + nama file `logs/crash-*.txt` muncul di sini.
- [ ] Regresi: favorit, folder, gesture, wallpaper, updater, widget, backup/restore — semua seperti v1.1.4.

### Sisa risiko
- Paket pemicu duplikat persisnya belum bisa dipastikan tanpa HP/log (bug laten sejak Fase 4; daftar aplikasi HP berubah antara v1.1.3 dan v1.1.4). Catatan user 2026-12-02 02:58 WIB: user TIDAK BISA kirim log crash — satu-satunya jalan ke Settings (dan Diagnostik) adalah lewat drawer, dan drawer-nya yang force close. Jadi verifikasi bagian ini murni "drawer terbuka tanpa force close"; bila drawer masih crash, tidak ada jejak yang bisa diambil user — laporkan saja drawer masih crash dan di HP mana. Handler crash baru tetap berguna untuk crash lain yang tidak memblokir jalan ke Diagnostik (jejak tersimpan di `filesDir/logs/crash-*.txt` + entri `[crash]`).
- `warmUpIcons` + render massal cache-dingin pasca-update tetap membebani CPU di HP low-RAM (bukan crash deterministik); bila drawer terasa berat di buka pertama setelah update, itu pemanasan, bukan regresi.

## v1.1.5 — Bagian 2/2 Hapus sisa gradien ke solid (hotfix, SELESAI)

Laporan user 2026-12-02 02:43 WIB: di v1.1.4 masih ada warna GRADIEN di dock dan background aplikasi, padahal v1.1.4 mengklaim semua permukaan solid. Audit menyeluruh bagian ini menemukan 5 gradien visual yang lolos dari v1.1.4 — semuanya dihapus, tanpa pengecualian. R8 TETAP MATI di v1.1.5. `versionCode`/`versionName` tetap 10104/1.1.4 (bump dilakukan di commit Release oleh koordinator). Logika drawer force close Bagian 1/2 TIDAK disentuh (satu-satunya file yang sama, `AppIcon.kt`, hanya diubah bagian placeholder sheen-nya; `catch (e: Throwable)` di `produceState` tidak diubah).

### Audit (seluruh `app/src` + `app/src/main/res`)
Grep: `Gradient|Brush\.`, `Shader|TileMode|LinearGradient|RadialGradient|SweepGradient`, `<gradient` (XML), `copy(alpha`, `.shadow(|elevation`, `background(|border(` dengan brush, plus baca `ui/theme/Theme.kt` penuh. Hasil: 5 gradien visual di Kotlin, 0 di XML drawable (ikon launcher `ic_launcher_*` solid: background #000000, glyph lime #C6F135).

### Temuan + perbaikan (5 gradien visual — semua dihapus)
1. **`ui/theme/Glass.kt:81` — `glassEdgeLightBrush()` (Brush.verticalGradient lime 0.55/0.14/0.30).** Dipakai sebagai border 1 dp SEMUA `GlassSurface` (dock, bilah pencarian, sheet folder, folder) + `GlassMenuBorder()` menu long-press — ini kemungkinan besar gradien yang terlihat di dock. Pengganti: `glassEdgeLightColor()` solid `Color(0xFFC6F135).copy(alpha = 0.55f)` (nilai stop teratas lama, supaya tepi tetap terbaca di wallpaper ramai). Import `Brush` dihapus; tidak ada lagi `Brush` di file ini.
2. **`core/icons/IconEngineImpl.kt:604` — `LinearGradient` sheen plate ikon.** Sheen lime 0.12 -> transparan di separuh atas plate bitmap (di-clip ke squircle). Pengganti: DIHAPUS total, bukan diganti pita solid — pita lime datar setengah plate justru terlihat seperti garis keras; plate kini polos #1E1E1E + border lime 0.90. Konstanta `PLATE_SHEEN_ALPHA_GLASS/FROSTED` + `PLATE_SHEEN_HEIGHT_FRACTION` dihapus; import `LinearGradient`/`Shader` dihapus; KDoc class + `drawPlate` + `GLYPH_BACKING_COLOR` dibetulkan (tidak lagi menyebut sheen sebagai perilaku saat ini).
3. **`ui/components/AppIcon.kt:148` — `Brush.verticalGradient` sheen placeholder.** Cermin #2 di `GlassIconPlaceholder` (dipakai juga slot kosong mini-grid folder di `FolderGridItem.kt:117`). Pengganti: DIHAPUS total — placeholder kini polos satu warna + border, identik dengan bitmap hasil render. Variabel `sheenAlpha` + import `Brush`/`fillMaxWidth`/`fillMaxHeight`/`Alignment` dihapus.
4. **`ui/components/SkeletonComponents.kt:44` — `Brush.linearGradient` shimmer bergerak.** Sapuan gradien base -> highlight -> base yang digeser -500..1300 px. Pengganti: PULSE SOLID — satu warna solid yang berdenyut halus antara `baseColor` dan `highlightColor` via `lerp` (`rememberInfiniteTransition`, `RepeatMode.Reverse`, durasi sama 1100 ms). Tetap animasi loading (bukan spinner, sesuai aturan skill), tanpa kuas gradien apa pun. Import `Brush`/`Offset` dihapus, tambah `lerp`.
5. **`data/wallpaper/WallpaperRepository.kt:291` — `LinearGradient` wallpaper bawaan.** Keempat pilihan (Grafit, Kabut, Arang, Abu) digenerate sebagai gradien vertikal topColor -> bottomColor — ini gradien "background aplikasi" yang dilaporkan user. Pengganti: SOLID satu warna per pilihan (titik tengah gradien lama, supaya klasifikasi terang/gelap tiap pilihan tetap sama): Grafit #292929 (58/24 -> 41), Kabut #D6D6D6 (232/196 -> 214), Arang #131313 (30/8 -> 19), Abu #828282 (150/110 -> 130). Model `BuiltinWallpaper` berubah `topColor`/`bottomColor` -> `color: Int`; `loadBuiltinWallpaper` kini bitmap 1x1 + `drawColor` (lebih hemat dari 1xH lama); preview swatch di `SettingsScreen.kt:220` ikut `wallpaper.color`; import `LinearGradient`/`Shader`/`Paint` dihapus.

### Cache ikon
- `core/icons/IconCache.kt`: `CACHE_KEY_VERSION` 6 -> **7** (plate bitmap berubah — sheen hilang — bitmap lama tidak boleh kena-hit; file lama terhapus sendiri oleh `trimToSize`, seperti pola v6).

### Diperiksa, BUKAN gradien — dipertahankan
- Tint lime/putih 0.06–0.08 di `GlassSurface` (`Glass.kt:67-70`): warna solid translusen di ATAS dasar opak — tidak ada peralihan warna, bukan gradien.
- Scrim hitam 0.22 di wallpaper terang + bayangan teks hitam 0.5–0.55 (`AppGridItem.kt:102`, `DrawerScreen.kt:337`, `HomeScreen.kt:697`): overlay/bayangan warna solid — keterbacaan di wallpaper terang.
- `Modifier.shadow(24.dp, shape)` (`Glass.kt`): bayangan jatuh standar Compose, bukan kuas gradien.
- Pemisah Settings `outline` alpha 0.5: garis solid 1 dp.
- `ui/theme/Theme.kt`: semua role warna solid (tidak ada brush/gradien); DarkLime #5C7000 tema terang tidak berubah.
- Drawable XML: tidak ada `<gradient` di `res/` mana pun.

### Pengecualian: NOL
Tidak ada gradien visual yang disisakan. Grep pasca-perbaikan: 0 pemakaian `Brush`/`Gradient` di kode — yang tersisa hanya sebutan "gradien/sheen" di KDoc sebagai riwayat penghapusan.

### File kunci Bagian 2/2
- `ui/theme/Glass.kt` (edge light gradien -> solid lime 0.55)
- `core/icons/IconEngineImpl.kt` (hapus sheen bitmap) + `core/icons/IconCache.kt` (cache v6 -> v7)
- `ui/components/AppIcon.kt` (hapus sheen placeholder) + `ui/components/SkeletonComponents.kt` (shimmer gradien -> pulse solid)
- `data/wallpaper/WallpaperRepository.kt` (wallpaper bawaan gradien -> solid) + `ui/settings/SettingsScreen.kt` (preview swatch)
- TIDAK disentuh: logika drawer force close Bagian 1/2 (`LauncherAppsRepository`, `DrawerScreen`, `SearchScreen`, `FolderSheet`, `HomeScreen`, `AppLogger`, `SlauncherApp`), `ui/navigation/SlauncherNav.kt`, versionCode/versionName (tetap 10104/1.1.4), dependensi, Manifest.

### Verifikasi
- Validator `verify_kotlin_syntax.py`: 0 hard error (60 file Kotlin, 10 XML).
- Commit: `0ff82a801c84941c39dbfbbacbb1f87daac8b0a8` — CI hijau run 46734296449 (https://github.com/arbdevai/slauncher/actions/runs/46734296449), semua step success (step rilis skipped — commit bukan `Release v`).

### Smoke test Bagian 2/2 (jalankan di kedua HP setelah instal build ini)
- [ ] Dock, bilah pencarian drawer/search, sheet folder, folder, menu long-press: border lime SOLID merata di seluruh tepi (tidak ada lagi terang-di-atas/redup-di-tengah); permukaan tetap opak, wallpaper tidak menembus.
- [ ] Semua ikon (Home, drawer, folder, hasil search): plate polos #1E1E1E + border lime tegas, TANPA kilau lime di separuh atas; placeholder saat loading identik dengan ikon hasil render.
- [ ] Setelah update dari build Bagian 1/2 (bukan instal baru): tidak ada ikon yang masih tampil dengan sheen lama (cache v6 tidak kena-hit; render ulang malas per ikon).
- [ ] Wallpaper bawaan: Grafit / Kabut / Arang / Abu kini warna solid datar (tidak ada lagi peralihan gelap-terang vertikal); Kabut tetap terang (scrim 0.22 muncul), ketiganya tetap gelap (tanpa scrim).
- [ ] Skeleton loading (drawer/search saat memuat): denyut solid halus, bukan sapuan gradien bergerak.
- [ ] Wallpaper terang (sistem/custom): label + judul tetap terbaca (scrim 0.22 + bayangan teks utuh).
- [ ] Tema terang: border lime solid di permukaan terang; DarkLime #5C7000 tidak berubah.
- [ ] Regresi: drawer force close (Bagian 1/2) tetap sembuh; favorit, folder, gesture, wallpaper, updater, widget, backup/restore — semua seperti Bagian 1/2.

### Sisa risiko
- Border solid lime 0.55 merata di semua tepi terasa lebih mencolok daripada gradien lama yang redup di tengah — itu trade-off yang diminta (solid, bukan gradien). Bila user merasa terlalu mencolok, opsi: turunkan alpha border seragam (mis. 0.30–0.40), BUKAN kembali ke gradien.
- Wallpaper "Abu" solid #828282 punya luminance ~0,51, tepat di atas ambang terang 0,5 — sama seperti rata-rata gradien lamanya; bila scrim terasa muncul di batas, itu perilaku lama juga, bukan regresi bagian ini.
- Verifikasi visual murni di HP (tidak ada emulator di VM): hilangnya gradien hanya bisa dipastikan lewat screenshot di kedua HP.

## v1.1.5 — Bagian 3/3 Menu long-press area kosong Home (hotfix, SELESAI)

Permintaan user 2026-12-02 02:58 WIB: long-press di AREA KOSONG Home harus membuka menu seperti launcher standar — Wallpaper, Widget, Pengaturan Home — sebagai jalur alternatif ke Settings (dan layar Diagnostik/log) yang TIDAK lewat drawer, karena drawer sempat force close di v1.1.4 dan satu-satunya jalan ke Settings saat itu adalah lewat drawer. R8 TETAP MATI di v1.1.5. `versionCode`/`versionName` tetap 10104/1.1.4 (bump dilakukan di commit Release oleh koordinator). Logika drawer force close Bagian 1/2 dan penghapusan gradien Bagian 2/2 TIDAK disentuh — satu-satunya file yang sama dengan Bagian 1/2 (`HomeScreen.kt`) hanya ditambah long-press + state menu, tanpa mengubah NestedScrollConnection, RecentsGestureTracker, maupun logika drawer.

### Cara kerja long-press (anti-bentrok gesture)
- `onLongPress` ditambahkan ke `detectTapGestures` YANG SAMA dengan double-tap di Box terluar Home — BUKAN pointerInput kedua — supaya satu detector yang memutuskan tap ganda vs tekan lama dan tidak ada dua detector yang berebut event yang sama.
- Hanya area kosong yang sampai ke handler: ikon/folder di grid dan dock memakai `combinedClickable` yang mengonsumsi sentuhan di awal (mekanisme yang sama dengan double-tap yang tidak memicu kunci layar di atas item); widget menelan sentuhannya sendiri (`AppWidgetHostView`); tombol "Tambah widget" dan tombol drawer adalah clickable. Long-press di atas item membuka menu item, bukan menu area kosong.
- Dock dikecualikan eksplisit lewat batas koordinat: `onGloballyPositioned` merekam koordinat Home + dock; bila posisi long-press jatuh di dalam `boundsInRoot()` dock, menu tidak dibuka (celah di antara ikon dock bukan area kosong Home).
- Gesture lama tidak terganggu: long-press tanpa gerak tidak meng-arm `RecentsGestureTracker` (butuh overscroll 48dp) dan tidak menghasilkan sisa scroll untuk `NestedScrollConnection`; sapuan atas/bawah dan double-tap tetap lewat jalur lama.

### Menu + ketiga pilihan (semua memakai ulang alur yang ada)
- Sheet: `ui/home/HomeEmptySpaceMenu.kt` — `ModalBottomSheet` + `GlassSheet` solid (permukaan opak + border lime, tanpa gradien/blur), judul "Opsi Home", 3 baris berikon (ikon lime primary): Wallpaper, Widget, Pengaturan Home.
- **Wallpaper** → `WallpaperPickerDialog` (file yang sama): `AlertDialog` berisi `WallpaperPickerContent` — isi pemilih yang SAMA dengan kartu Wallpaper di Settings (sistem / 4 bawaan solid / gambar sendiri lewat SAF `GetContent` + `SettingsViewModel.saveCustomWallpaper`). Pemilih diekstrak dari `SettingsScreen.kt` ke `ui/settings/WallpaperPickerContent.kt` (dipakai Settings + dialog); `ThemeOptionRow` + `SettingsDescription` pindah ke file itu sebagai `internal` (dipakai kedua tempat, satu package). Pilihan di dialog langsung mengubah wallpaper Home lewat DataStore yang sama — tanpa pemilih kedua, tanpa navigasi ke Settings.
- **Widget** → pemilih provider DALAM APLIKASI yang sama dengan pill "Tambah widget" di `WidgetArea` (`WidgetAddLauncher` + `WidgetProviderPickerDialog`, `getInstalledProviders`). `HomeScreen` membuat launcher sendiri lewat `WidgetHostEntryPoint` yang sama (manager + placement store yang sama), jadi widget yang ditambah tampil di area yang sama. Kegagalan (tidak ada provider / bind ditolak) menampilkan Snackbar lewat `SnackbarHost` baru di Home (pill punya SnackbarHost sendiri).
- **Pengaturan Home** → route `settings` yang sudah ada: `HomeScreen` mendapat param baru `onOpenSettings`, dihubungkan di `SlauncherNav.kt` ke `navController.navigate("settings")`.

### File kunci Bagian 3/3
- BARU `ui/home/HomeEmptySpaceMenu.kt` (sheet menu + dialog wallpaper)
- BARU `ui/settings/WallpaperPickerContent.kt` (pemilih wallpaper bersama + `ThemeOptionRow`/`SettingsDescription` pindah ke sini)
- `ui/home/HomeScreen.kt` (onLongPress di detectTapGestures + state menu/launcher + SnackbarHost + batas dock)
- `ui/settings/SettingsScreen.kt` (kartu Wallpaper memakai `WallpaperPickerContent`; blok inline + helper yang pindah dihapus; import yang tak terpakai dibersihkan)
- `ui/navigation/SlauncherNav.kt` (HomeScreen mendapat `onOpenSettings`)
- TIDAK disentuh: logika drawer force close Bagian 1/2, penghapusan gradien Bagian 2/2, `WidgetArea.kt` (alur widget tidak diubah), `FolderSheet.kt`, versionCode/versionName, dependensi, Manifest.

### Verifikasi
- Validator `verify_kotlin_syntax.py`: 0 hard error (62 file Kotlin, 10 XML).
- Commit: `924ae24fb351822f4aee74cc77338c7d6ba4f8a0` — CI hijau run 46737318373 (https://github.com/arbdevai/slauncher/actions/runs/46737318373), semua step success (step rilis skipped — commit bukan `Release v`).

### Smoke test Bagian 3/3 (jalankan di kedua HP setelah instal build ini)
- [ ] Long-press di area kosong Home (celah grid, area di bawah grid, empty state "Belum ada favorit"): sheet "Opsi Home" muncul dengan 3 pilihan (Wallpaper, Widget, Pengaturan Home).
- [ ] Long-press di atas ikon aplikasi / folder / widget / tombol dock / tombol "Tambah widget": sheet TIDAK muncul; yang muncul menu item (ikon/folder) atau tidak ada (widget/tombol).
- [ ] Long-press di atas dock (termasuk celah antar ikon dock): sheet TIDAK muncul.
- [ ] Wallpaper: pilih Sistem / salah satu bawaan / Gambar sendiri — wallpaper Home langsung berubah, sama seperti memilih dari Settings; tutup dialog — pilihan tersimpan (buka lagi, radio yang sama terpilih).
- [ ] Widget: pilih satu provider dari dialog — widget tampil di area widget Home; bila tidak ada provider terpasang, Snackbar "Tidak ada widget yang bisa ditambahkan" muncul (bukan diam).
- [ ] Pengaturan Home: membuka Settings; dari sana Diagnostik/log bisa dibuka tanpa lewat drawer.
- [ ] Regresi gesture: double-tap area kosong tetap kunci layar (atau buka search bila admin belum aktif); geser atas di ujung bawah grid tetap buka drawer; geser bawah tetap buka search; geser atas + tahan tetap buka Recent (bila aktif); scroll grid biasa tidak memicu menu; long-press item tetap buka menu item.
- [ ] Regresi: drawer force close (Bagian 1/2) tetap sembuh; tidak ada gradien baru (sheet + dialog solid, border lime).

### Sisa risiko
- Pemisahan long-press item vs area kosong bergantung pada konsumsi sentuhan `combinedClickable` (mekanisme yang sama dengan double-tap yang sudah terbukti di HP sejak v1.1.0) — bila di HP ternyata long-press item ikut membuka sheet area kosong, perlu gate tambahan berbasis posisi item; belum ada cara memverifikasi ini tanpa HP (tidak ada emulator di VM).
- `SettingsViewModel` kini dipakai dua instance (Home + Settings, beda back-stack entry) — keduanya membaca DataStore yang sama, jadi tidak ada konflik state; instance Home hanya dipakai untuk wallpaper.
- Menu tidak muncul saat long-press di area widget yang kosong (celah di sekitar widget) — itu area kosong Home yang sah; bila user menganggap area widget bukan area kosong, perlu pengecualian koordinat seperti dock.

## v1.1.3 — Bagian 1/5 Palet OLED hitam + volt lime (SELESAI)

Arah desain DIKUNCI user 2026-12-01 17:35 WIB: palet DrxTool — OLED hitam + volt lime **#C6F135** sebagai house style arbdevai. Arah ini MENGGANTIKAN token kaca netral lama (tint langit #9FC4FF / teal #8FE3D4, primary abu netral) dan mengesampingkan aturan skill "true-neutral colors" untuk aksen. Dikerjakan per bagian (1/5 palet, 2/5 ikon, 3/5 kaca, 4/5 drawer, 5/5 layout), tiap bagian commit + push + CI sendiri. Version bump 10103/1.1.3 dilakukan di commit Release oleh koordinator (bukan di bagian ini).

- Commit: 33aaf7e8d06d6fd9bf23b16ac3b02f61f60b9d10 — CI hijau run 46628904362 (https://github.com/arbdevai/slauncher/actions/runs/46628904362), semua step success.

### Token baru (nilai lama → baru)
- `ui/theme/Theme.kt` (ditulis ulang):
  - Gelap: primary 0xFFE6E6E6 → **lime #C6F135**, onPrimary hitam (tetap); secondary 0xFFA6A6A6 → lime; secondaryContainer (baru didefinisikan) = lime solid, onSecondaryContainer hitam — chip/filter aktif (FilterChip Diagnostik) kini pill lime + teks hitam seperti pill nav aktif DrxTool; primaryContainer = #2E3D0B (lime gelap), onPrimaryContainer lime; tertiary = #9EC12A (lime redup) supaya tidak ada default ungu M3 yang bocor.
  - Terang: primary 0xFF1A1A1A → **lime #C6F135**, onPrimary putih → hitam; secondary 0xFF595959 → lime gelap #5C7000 (tetap terbaca di atas putih); secondaryContainer = lime solid, onSecondaryContainer hitam; primaryContainer = tint lime terang #EDF7BE, onPrimaryContainer #3F5100.
  - Skala surface gelap kini lengkap dan true neutral (sebelumnya role yang tak disebut memakai default baseline M3 yang bertint ungu: surfaceContainerLowest #000000, Low #0E0E0E, Highest #2A2A2A, surfaceDim #000000, surfaceBright #2E2E2E, inverseSurface #E6E6E6, inversePrimary lime gelap #5C7000, outlineVariant #262626). Surface/surfaceContainerHigh tetap #121212/#1E1E1E (kartu DrxTool ~#1E1E1E di atas hitam murni), background tetap #000000. Skala terang dilengkapi dengan nilai netral yang sama (surfaceContainerLowest putih, Low #F5F5F5, Highest #E6E6E6, surfaceDim #DDDDDD, inverseSurface #1A1A1A, inversePrimary lime).
  - Role error TIDAK diubah (default M3, sesuai batasan bagian ini).
  - Efek otomatis lewat default M3 (tanpa ubah call site): tombol "Tambah widget" jadi lime + teks hitam (persis tombol "Hubungkan" DrxTool); Switch/RadioButton terpilih lime; kursor + label fokus TextField lime; TextButton lime; judul grup Settings (primary) lime; Snackbar action (inversePrimary) lime gelap di tema gelap.
- `ui/theme/Glass.kt`:
  - Tint kaca: dock langit #9FC4FF α0.08 → **lime α0.08**; sheet langit α0.06 → **lime α0.06**; folder teal #8FE3D4 α0.08 → **lime α0.08**. Bilah pencarian SENGAJA tetap putih α0.06 (ubin "bening", bukan langit/teal).
  - Highlight shader (`GlassHighlight`): putih 0.45 → **lime 0.45** (lebar/blur/sudut tidak diubah).
  - Edge light SOLID (`glassEdgeLightBrush`, juga dipakai border menu long-press): putih 0.28/0.08/0.16 → **lime 0.28/0.08/0.16** — identitas lime ada bahkan di Redmi 9C mode SOLID tanpa shader.
  - Sheen solid (`solidSheenBrush`): putih 0.12 → **lime 0.12**.
  - Blur/lens/radius TIDAK diubah (itu Bagian 3).
- `ui/home/HomeScreen.kt`: ikon grid "Semua aplikasi" di dock — tint onSurface → **primary (lime)**. Satu-satunya ikon aksen di dock.
- `ui/drawer/DrawerScreen.kt`: TextField pencarian — `focusedLeadingIconColor` = **primary (lime)**; ikon kaca pembesar berubah lime saat kolom fokus. Kursor sudah lime lewat primary tema. Ikon gear Pengaturan tetap onSurface.
- Shadow teks dipertahankan utuh: `DrawerTitleShadow`, `AppLabelShadow`, `HomeTextShadow` (tidak diubah) — teks di atas wallpaper terang tetap terbaca.

### Yang SENGAJA tidak disentuh (keputusan, bukan kelupaan)
- `core/icons/*` + `ui/components/AppIcon.kt` (plate ikon + placeholder): sheen/border plate masih putih karena placeholder MEMBACA konstanta yang sama dari `IconEngineImpl` (satu sumber kebenaran, STATE.md Wave 3) — mengubah placeholder saja tanpa engine akan memecah konsistensi itu. Plate ikon adalah Bagian 2 (themed icons).
- `ui/components/SkeletonComponents.kt` (shimmer): tetap netral true neutral 0xFF232323/0xFF3A3A3A (gelap) — shimmer adalah placeholder, bukan aksen; tidak ada elemen aksen di dalamnya yang perlu jadi lime.
- Warna error/sistem: dibiarkan seperti semula (default M3).
- Ikon launcher aplikasi (`res/drawable/ic_launcher_foreground.xml`, glyph #ECEFF4 di atas hitam): tidak diubah — aset ikon, diusulkan untuk Bagian 2 (glyph → lime #C6F135 supaya selaras ikon DrxTool).
- `versionCode`/`versionName` tetap 10102/1.1.2; PRD tidak diubah di bagian ini (koordinator menulis bagian 11 di commit Release).

### Batasan yang diketahui — TEMA TERANG
- Primary tema terang sengaja tetap lime #C6F135 sesuai arahan eksplisit — kontras lime di atas putih hanya ~1,6:1, jadi **teks primary di tema terang kurang terbaca**: judul grup Settings (titleMedium primary) dan teks TextButton (mis. "Pilih", "Periksa update") di atas kartu putih. Tombol berisi (lime + teks hitam) dan aksen bentuk (RadioButton, Switch) tetap terbaca baik. Opsi yang sudah disiapkan bila user mengeluh: pakai lime gelap #5C7000 sebagai primary tema terang (kontras ~5,5:1, sudah didefinisikan sebagai `DarkLime` di Theme.kt) — keputusan ada di user/koordinator, bukan diubah diam-diam di sini. **DISELESAIKAN di Bagian 5/5 atas keputusan koordinator: primary terang kini `DarkLime` #5C7000, tombol berisi tetap VoltLime eksplisit — lihat "v1.1.3 — Bagian 5/5".**

### Smoke test Bagian 1/5 (jalankan di kedua HP setelah instal build ini)
- [ ] Pixel 9 Pro XL (refraksi): dock/search/sheet/folder punya rona lime tipis di tepi + highlight lime; teks di atas kaca tetap terbaca.
- [ ] Redmi 9C (SOLID): dock/search/sheet/folder solid dengan edge light + sheen LIME (bukan putih); menu long-press ber-border lime; semua teks terbaca.
- [ ] Tombol "Tambah widget" di Home: pill lime + teks hitam (seperti tombol "Hubungkan" DrxTool).
- [ ] Settings: judul 4 grup lime; RadioButton/Switch terpilih lime; kartu tetap #1E1E1E di atas hitam (tema gelap).
- [ ] Diagnostik: chip filter terpilih = pill lime + teks hitam; kolom "Cari di log" fokus ber-border lime.
- [ ] Drawer: ketuk kolom search — ikon kaca pembesar berubah lime + kursor lime; ikon grid di dock lime.
- [ ] Tema terang (Settings > Tema > Terang): permukaan terang netral tetap utuh; tombol berisi lime + teks hitam terbaca; CATAT apakah judul grup lime di atas putih terasa kurang terbaca (lihat "Batasan — tema terang" di atas).
- [ ] Regresi: favorit, folder, gesture, wallpaper, updater, widget — semua seperti v1.1.2, hanya warna yang berubah.

## v1.1.3 — Bagian 2/5 Ikon bertema (SELESAI)

Keputusan user DIKUNCI 2026-12-01: ikon bertema — BUANG background kotak ikon, sisakan glyph-nya saja. User sadar akan risiko glyph gelap (dicatat di v1.1.2) dan tetap memutuskan ini. Referensi visual: `1000003132_5_2zex.png` (Home) + `1000003133_6_3f2y.png` (drawer) v1.1.2 — plate squircle, tapi gambar ikon di dalamnya masih kotak (putih/hijau/teal).

- Commit: e82c1565fd4adf6df590c5738ad6fa6066b11f64 — CI hijau run 46630992270 (https://github.com/arbdevai/slauncher/actions/runs/46630992270), semua step success.

### Diagnosis — akar masalah (bukti kode)
- Jalur render tunggal tetap `IconEngineImpl.drawIconContent()` (v1.1.2): isi digambar lalu di-mask ke squircle yang sama dengan plate (saveLayer + DST_IN). Mask hanya menyeragamkan BENTUK — background AdaptiveIcon (persegi penuh: putih Chrome/Brave/Message, hijau Telepon, teal Alpha) sengaja dipertahankan saat itu karena glyph gelap butuh background-nya. Akibatnya di screenshot v1.1.2 isi ikon tetap tampil sebagai KOTAK di dalam plate squircle — yang diseragamkan bentuk luarnya saja, bukan latarnya.
- Ikon legacy / icon pack digambar utuh (`drawable.draw`) lalu di-mask yang sama — background menyatu dengan glyph, tidak ada pemisahan sama sekali.
- Plate + placeholder masih putih: `drawPlate` memakai `Color.WHITE` untuk border dan gradien sheen (255,255,255); `GlassIconPlaceholder` di `AppIcon.kt` memakai `Color.White` yang sama — Bagian 1 sengaja tidak menyentuhnya karena placeholder membaca konstanta yang sama dari `IconEngineImpl` (satu sumber kebenaran).
- Glyph launcher aplikasi (`ic_launcher_foreground.xml`): `#ECEFF4` di atas hitam — belum lime.

### Implementasi
- **AdaptiveIcon — foreground saja** (`drawAdaptiveIconContent`): hanya `drawable.foreground` yang digambar (di-render dulu ke bitmap sementara lewat `renderDrawableToBitmap` supaya bisa dianalisis pikselnya); background tidak pernah digambar. Bila foreground null atau kosong/transparan (fraksi opak < 2%), fallback ke background seperti v1.1.2 — ikon tidak pernah kosong.
- **Legacy / icon pack — chroma-key sudut** (`tryKeyOutBackground`, konservatif): bitmap di-render sementara, lalu keempat sudut (patch 2–6 px) diperiksa — harus opak DAN warna rata-ratanya saling cocok (jarak channel total ≤ 48); bila ya, warna itu dianggap background dan piksel sedekat itu dibuat transparan (jarak < 32), dengan zona feather 32–96 (alpha diskalakan) supaya tepi anti-alias glyph tidak menyisakan halo. Bila sudut tidak seragam, sudut transparan, atau sisa piksel terlihat < 5% luas bitmap (glyph sewarna background — keying akan melubangi glyph), kembalikan null dan pemanggil menggambar drawable utuh seperti v1.1.2 (fallback mask squircle, ikon tidak rusak).
- **Aturan glyph gelap** (`analyzeGlyph` + `drawGlyphBacking`): luminance rata-rata glyph dihitung Rec.709 (0,2126R + 0,7152G + 0,0722B) dibobot alpha; glyph dengan luminance < **0,40** mendapat backing squircle terang **#F5F5F5 alpha 0,92** sebesar bounding box glyph + padding 6% sisi isi, digambar SEBELUM glyph (di bawahnya, di dalam layer yang sama sehingga mask squircle isi tetap memotongnya). Glyph terang tidak pernah mendapat backing. Backing sengaja putih netral, bukan lime — latar netral supaya glyph warna apa pun terbaca; lime sudah dipakai border/sheen plate. Bila glyph full-bleed (bounding box = isi penuh), backing tertutup seluruhnya oleh glyph dan tidak berpengaruh. Ambang 0,40 dipilih karena plate gelap #1E1E1E berluminance ~0,12 — glyph di bawah 0,40 di atasnya nyaris tidak terbaca.
- **Bentuk + ukuran dipertahankan**: isi tetap 70% plate (`CONTENT_FRACTION`), mask squircle DST_IN yang sama, plate/fill/alpha tidak diubah.
- **Sheen/border plate jadi lime**: konstanta baru `PLATE_ACCENT_COLOR = 0xFFC6F135` di companion `IconEngineImpl` — satu sumber kebenaran, dipakai `drawPlate` (border + gradien sheen) DAN `GlassIconPlaceholder` di `AppIcon.kt` (border + sheen) — placeholder tidak lagi memakai `Color.White` hardcode. Isi plate tetap #1E1E1E.
- **Glyph launcher**: `ic_launcher_foreground.xml` `#ECEFF4` → `#C6F135` (fill + stroke) supaya selaras ikon DrxTool.
- **Cache v5**: `CACHE_KEY_VERSION` 4 → 5 di `IconCache.kt` — bitmap v4 tidak kena-hit; terhapus sendiri oleh `trimToSize` sebagai file tertua. Render ulang malas per ikon saat tampil setelah update.

### Ikon yang fallback ke mask v1.1.2 (bukan bug — desain konservatif)
- Ikon legacy / icon pack yang keempat sudutnya TIDAK seragam — mis. ikon foto/artwork full-bleed (contoh di drawer user: Mobile Legends, gambar art game) — background tidak bisa dipisah dengan aman, jadi digambar utuh lalu di-mask squircle seperti v1.1.2: tetap squircle, tapi latar kotaknya (yang kini terpotong squircle) masih terlihat di dalam plate.
- Ikon legacy yang glyph-nya sewarna background (keying menyisakan < 5% piksel) — fallback yang sama.
- AdaptiveIcon yang foreground-nya kosong/transparan — background digambar seperti v1.1.2.
- Ketiga kasus di atas TIDAK bisa dibedakan dari luar tanpa membuka ikon satu per satu di HP — smoke test visual (di bawah) yang memastikannya.

### File kunci Bagian 2/5
- `core/icons/IconEngineImpl.kt` (`drawAdaptiveIconContent`, `drawLegacyIconContent`, `renderDrawableToBitmap`, `analyzeGlyph`, `drawGlyphBacking`, `tryKeyOutBackground`, `cornerMeanColor`, `PLATE_ACCENT_COLOR`, konstanta ambang)
- `core/icons/IconCache.kt` (`CACHE_KEY_VERSION` 4 → 5)
- `ui/components/AppIcon.kt` (placeholder border + sheen memakai `PLATE_ACCENT_COLOR`)
- `res/drawable/ic_launcher_foreground.xml` (glyph `#ECEFF4` → `#C6F135`)
- `docs/STATE.md` (bagian ini)
- TIDAK disentuh: `ui/theme/*` (Bagian 1/3), logika drawer/loadApps (Bagian 4), struktur layout (Bagian 5), versionCode/versionName (10102/1.1.2), PRD.

### Batasan yang diketahui
- Chroma-key sudut hanya memisahkan background yang SERAGAM di keempat sudut; background gradien / bermotif / foto tidak terpisah dan fallback ke mask — itu batas metode, bukan bug.
- Feather keying (32–96) mengurangi halo tapi tidak menghilangkannya sepenuhnya pada glyph bertepi kasar; cek visual di HP.
- Ambang luminance 0,40 dan backing #F5F5F5 belum dicek visual — glyph merah/oranye menengah (mis. Kalkulator, Gmail) bisa jatuh di dekat ambang; smoke test yang memutuskan apakah ambang perlu digeser.
- Foreground AdaptiveIcon yang full-bleed opaque (background menyatu di dalam layer foreground) tidak bisa dipisah — tampil seperti v1.1.2 (squircle-masked, latar ikut).
- Belum terverifikasi di HP: semua poin smoke test di bawah.

### Smoke test Bagian 2/5 (jalankan di kedua HP setelah instal build ini)
- [ ] Ikon bertema (Pixel + Redmi 9C): Chrome, Telepon, Message, Brave, Alpha — TIDAK ADA lagi kotak putih/hijau/teal di dalam plate; hanya glyph (logo Chrome, gagang telepon putih, gelembung biru, dst.) di atas plate kaca gelap.
- [ ] Glyph gelap ber-backing: CapCut (X hitam), ChatGPT (simpul hitam), Kalkulator — glyph terbaca di atas backing squircle terang, bukan hilang di plate gelap.
- [ ] Glyph terang tanpa backing: Telepon, WhatsApp, Message — glyph putih langsung di atas plate, tanpa kotak terang di belakangnya.
- [ ] Border + sheen lime: tepi plate ikon dan kilau atasnya LIME (bukan putih) di Home, drawer, folder, search; placeholder saat scroll cepat juga lime.
- [ ] Fallback utuh: Mobile Legends (ikon artwork) tetap tampil utuh berbentuk squircle (bukan rusak/berlubang) — latarnya masih terlihat tapi terpotong squircle.
- [ ] Cache v5: setelah update dari v1.1.2, semua ikon me-render ulang — tidak ada campuran kotak lama/glyph baru; ikon lama ber-plate putih tidak tersisa.
- [ ] Ikon launcher Slauncher: glyph "S" di layar Home sistem / drawer aplikasi lain berwarna lime #C6F135.
- [ ] Icon pack: ganti icon pack di Settings — ikon pack ikut bertema (atau fallback mask bila pack-nya artwork); kembali ke bawaan sistem — normal kembali.
- [ ] Regresi: favorit, folder, gesture, wallpaper, updater, widget, Settings — semua seperti v1.1.2, hanya ikon yang berubah.

## v1.1.3 — Bagian 3/5 Kaca real, bukan glassmorphism (SELESAI)

Menjawab keluhan user 2026-12-01 17:26 WIB: "Liquid glass lu gak real cuma kek glassmorphism." Referensi visual: `1000003132_5_2zex.png` (Home) + `1000003133_6_3f2y.png` (drawer) v1.1.2 — dock/search tampak seperti panel gelap datar, rim nyaris tak ada.

- Commit: d8da45ab3a4541212ffa14cb7fbc713dd0a1dd34 — CI hijau run 46633188067 (https://github.com/arbdevai/slauncher/actions/runs/46633188067), semua step success.

### Diagnosis — akar masalah (bukti kode + sumber library, bukan tebakan)
- Jalur refraksi SUDAH benar: `MainActivity.kt` menyediakan satu `rememberLayerBackdrop()` + `rememberGlassMode(...)` lewat `LocalGlassBackdrop`/`LocalGlassMode`; `WallpaperBackground` mendaftarkan wallpaper via `Modifier.layerBackdrop(backdrop)`; `GlassSurface` memanggil `lens()` di semua token pada mode REFRACTION. Plumbing bukan penyebab — nilainya yang membunuh efek.
- (1) Blur terlalu berat SEBELUM lens: blur 24/16/24/20 dp, dan `Lens.kt` (sumber Backdrop alpha03, diverifikasi dari `backdrop-2.0.0-alpha03-sources.jar`) membuktikan shader `Refraction` membaca `content` hasil rantai efek — lens membiaskan backdrop yang SUDAH di-blur. Blur 24 dp (~60-70 px) melebur detail wallpaper jadi massa halus jauh sebelum lens sempat membengkokkannya; library sendiri mencatat blur 8 dp saja sudah "smears into one mass". Urutan blur→lens BUKAN bugnya — itu urutan kanonis katalog Kyant (vibrancy, blur, lens). Koreksi atas catatan Wave 3 yang menyalahkan urutan.
- (2) Lens terlalu jinak: rasio amount/height 0.5 di semua token (12/24, 8/16, 16/32, 12/24), sementara resep katalog Kyant memakai amount >= height — tab bar 64 dp: vibrancy, blur 8, lens(24, 24); kapsul 48 dp: vibrancy, blur 2, lens(12, 24). Geseran maksimum 8-16 dp di atas backdrop yang sudah lebur = tidak terlihat.
- (3) Tidak ada `vibrancy()` (resep katalog selalu menyertakan, saturasi 1.5 — `ColorFilter.kt` alpha03 memastikannya ada) dan tidak ada `chromaticAberration` (`lens(..., chromaticAberration)` memakai shader dispersi `RoundedRectRefractionWithDispersion`, juga ada di alpha03) — dua ciri kaca asli yang tampak tidak pernah dihidupkan.
- (4) Kerudung di atas refraksi: `.background(fallbackColor)` surfaceContainerHigh α0.35 (0.68 di wallpaper terang) digambar DI ATAS hasil `drawBackdrop`, lalu tint α0.06-0.08 di atasnya lagi — refraksi yang sudah lemah tertutup selapis gelap.
- (5) Highlight `Default` DIREKSIONAL (sudut 45°, falloff 1): `HighlightModifier.kt` alpha03 membuktikan rim adalah stroke `strokeWidth = ceil(width) * 2` dengan alpha efektif `Highlight.alpha × style.color.alpha` ≈ 0.9 × 0.45 ≈ 0.4 (additif) dan blur 1 dp melunakkan stroke 2 dp itu; tepi panjang horizontal dock/search yang tegak lurus cahaya justru paling redup. Ditambah border datar `outline` α0.50 di atas segalanya yang meratakan rim jadi garis abu.
- (6) Di Redmi 9C refraksi memang TIDAK PERNAH aktif: RAM 4 GB → `isLowRamDevice` true → mode SOLID (sengaja, ambang `LOW_RAM_TOTAL_BYTES` di `GlassCapabilities` TIDAK diubah) — jadi keluhan user kemungkinan besar dilihat di mode SOLID, dan di sana edge light lime 0.28 + sheen 0.12 + bayangan 16 dp memang terlalu redup untuk dibedakan dari blur polos.

### Nilai lama → baru (semua di `ui/theme/Glass.kt`, satu-satunya file kode yang diubah)
- Rantai efek mode REFRACTION: `blur(blurRadius) + lens(h, a)` → **`vibrancy() + blur(refractionBlurRadius) + lens(h, a, chromaticAberration = true)`**. Mode BLUR: `blur(blurRadius)` → **`vibrancy() + blur(blurRadius)`** (blur tetap penuh karena di sana blur ADALAH efeknya; `vibrancy` adalah RenderEffect API 31+, jadi aman di BLUR).
- Blur dipisah per mode — param baru `refractionBlurRadius` di `GlassSurface` (default = `blurRadius`): dock 24→**8**, search 16→**8**, sheet 24→**8**, folder 20→**8** (mode REFRACTION saja; blur mode BLUR tetap 24/16/24/20).
- Lens (height/amount, rasio): dock 24/12 (0.5)→**28/24 (0.86)**; search 16/8 (0.5)→**24/20 (0.83)**; sheet 32/16 (0.5)→**40/32 (0.8)**; folder 24/12 (0.5)→**24/20 (0.83)**. Height tetap DI BAWAH inradius (minDimension/2) supaya refraksi atas/bawah tidak bertemu di sumbu tengah dan menimbulkan garis gelap: dock ~64 dp → 28 < 32; search ~56 dp → 24 < 28; folder 56 dp → 24 < 28; sheet paling luas → 40.
- Fallback α: mode REFRACTION gelap 0.35→**0.22**, terang 0.68→**0.55**; BLUR/SOLID tidak berubah (BLUR 0.35/0.68, SOLID 0.92).
- Tint efektif per mode (nilai dasar token TIDAK diubah): REFRACTION ×0.6 (dock 0.08→~0.05, sheet 0.06→~0.04, folder 0.08→~0.05, search putih 0.06→~0.04); SOLID ×1.5 (dock 0.08→0.12, sheet 0.06→0.09, folder 0.08→0.12, search 0.06→0.09); BLUR apa adanya.
- Highlight shader (`GlassHighlight`, tetap gaya `Default` direksional — bukan `Plain` seragam — supaya cahaya terarah yang membuat kaca terlihat seperti kaca, bukan outline neon): lebar 1→**1.5 dp**, blur 1→**0.5 dp** (rim lebih tajam), alpha layer 0.9→**1.0**, warna lime 0.45→**0.60**, falloff 1→**0.5** (variasi sudut lebih landai, rim terbaca di lebih banyak sisi).
- Border datar: mode REFRACTION 0.50→**0.25** (terang 0.62→**0.35**) supaya rim shader yang bicara; BLUR/SOLID tidak berubah.
- Bayangan: `GlassSoftShadow` radius 24→**28 dp**, α 0.12→**0.16**; `GlassSheetShadow` 32→**36 dp**, α 0.14→**0.18**; bayangan jatuh SOLID (`Modifier.shadow`) 16→**24 dp**.
- SOLID (Redmi 9C, refraksi TETAP tidak ada): edge light lime `glassEdgeLightBrush` 0.28/0.08/0.16→**0.55/0.14/0.30** (juga dipakai border menu long-press di semua mode, jadi menu ikut lebih tegas); sheen lime 0.12→**0.22**, kedalaman 28→**40 dp**; tint ×1.5 (di atas); bayangan 16→24 dp (di atas).
- TIDAK disentuh: `core/icons/*` (Bagian 2), `ui/theme/Theme.kt` (Bagian 1 — tidak ada nilai tema yang memblokir kaca), logika drawer/loadApps (Bagian 4), struktur layout (Bagian 5), `GlassCapabilities` (ambang low-RAM tidak diubah), versionCode/versionName (10102/1.1.2), PRD, compileSdk/Kotlin/Backdrop (tetap 36 / 2.2.20 / alpha03, tanpa dependensi baru).

### Batasan yang diketahui (jujur)
- Refraksi TETAP tidak ada di mode SOLID (Redmi 9C, low-RAM): keterbatasan perangkat yang disengaja, bukan bug — yang ditegaskan di sana hanya identitas kaca gelap + lime (edge, sheen, bayangan, tint). Bila user mengetes di Redmi 9C, ia TIDAK akan melihat refraksi; cek refraksi HANYA bermakna di Pixel.
- Semua nilai baru BELUM dicek visual di HP: lens yang lebih kuat + blur refraksi 8 dp + fallback 0.22 bisa membuat kaca terlalu "hidup" (wallpaper ramai ikut terbaca kuat) atau sebaliknya masih kurang; chromaticAberration bisa terasa seperti pinggiran warna yang salah di wallpaper tertentu; highlight lime 0.60 bisa terasa seperti outline neon bila falloff 0.5 terlalu merata. Smoke test visual di bawah yang memutuskan — nilai di atas adalah titik awal terukur dari resep katalog Kyant, bukan hasil akhir.
- `vibrancy()` menaikkan saturasi backdrop ×1.5 di mode REFRACTION dan BLUR — di wallpaper yang sudah sangat jenuh, warna di balik kaca bisa terasa berlebihan; cek di smoke test.

### Smoke test Bagian 3/5 (jalankan di kedua HP setelah instal build ini)
- [ ] Pixel 9 Pro XL (REFRACTION): dock — pinggir wallpaper (garis gunung/pohon) TERLIHAT MEMBENGKOK di dekat rim dock, bukan sekadar blur; ada pinggiran warna tipis (dispersi) di rim; highlight lime terbaca di sekeliling tepi, bukan cuma di sudut.
- [ ] Pixel: bilah pencarian drawer — teks "Cari aplikasi" tetap tajam dan terbaca; rim kaca membengkokkan wallpaper di sekelilingnya.
- [ ] Pixel: sheet folder — rim bawah/samping membengkokkan wallpaper jelas; bayangan di bawah sheet terasa lebih dalam dari v1.1.2.
- [ ] Pixel: wallpaper terang — teks di atas dock/search/sheet tetap terbaca (fallback 0.55 + bayangan teks); wallpaper gelap — kaca tidak terlalu gelap/mati.
- [ ] Pixel: wallpaper sangat jenuh — warna di balik kaca tidak terasa berlebihan karena vibrancy.
- [ ] Redmi 9C (SOLID): dock/search/sheet/folder — TIDAK ada refraksi (seperti yang dijanjikan), TAPI tepi lime jelas tegas, kilau lime di atas permukaan jelas terlihat, bayangan jatuh memberi kedalaman — tidak lagi terlihat seperti blur polos; semua teks terbaca.
- [ ] Redmi 9C: menu long-press — border lime lebih tegas dari v1.1.2.
- [ ] Regresi: favorit, folder, gesture, wallpaper, updater, widget, Settings — semua seperti v1.1.2, hanya kaca yang berubah.

## v1.1.3 — Bagian 4/5 Delay buka drawer (SELESAI)

Menjawab keluhan user 2026-12-01 17:26 WIB: "Saat buka menu semua aplikasi delay parah loadnya." Dilaporkan SETELAH Bagian 1/4 performa v1.1.2 — jadi diagnosis dulu dari kode, bukan tebak.

- Commit: a2e80ebb2a819c3002799e4778968536b790f79d — CI hijau run 46635703196 (https://github.com/arbdevai/slauncher/actions/runs/46635703196), semua step success.

### Diagnosis — per kandidat (bukti kode)
- **(a) loadApps / StateFlow belum emit — SEBAGIAN TERBUKTI (cold start saja).** Jalur hangat LOLOS: repository @Singleton, `init` menjalankan `loadApps()` di `Dispatchers.Default` sejak aplikasi mulai; drawer dibuka belakangan memakai `appRepository.apps` yang sudah terisi — `first()` langsung kembali. Yang TERBUKTI bermasalah: `DrawerViewModel.init` lama memakai `appRepository.apps.first()` lalu `_loading = false` — `first()` pada StateFlow langsung kembali dengan nilai SAAT INI, yaitu `emptyList()` saat cold start. Akibatnya skeleton hanya tampil sepintas, lalu drawer menampilkan empty state "Tidak ada aplikasi" sampai `loadApps` selesai dan grid muncul mendadak. Bukan penyebab delay-nya, tapi cacat loading yang memperburuk kesan load. Perbaikan: tunggu daftar pertama yang tidak kosong (dengan timeout 10 detik, lihat di bawah).
- **(b) Decode ikon pertama kali — TERBUKTI, PENYEBAB UTAMA.** Rantai yang terbukti dari kode: `HomeViewModel.init` menerapkan icon pack tersimpan di SETIAP cold start (`settings.iconPackPackage` → `iconEngine.setIconPack(pack)`) → `IconEngineImpl.setIconPack` lama memanggil `invalidateAll()` TANPA SYARAT → `invalidateAll()` lama menjalankan `scope.launch { iconCache.clear() }` yang MENGHAPUS SEMUA file PNG cache disk. Jadi di setiap proses baru, cache disk ikon selalu kosong — buka drawer pertama selalu me-render ulang ~25 ikon yang terlihat sekaligus, masing-masing `getActivityIcon` (IPC) + render + analisis piksel glyph penuh (`analyzeGlyph`, dan `tryKeyOutBackground` untuk legacy) + kompresi PNG + tulis file, dengan `put` yang diserialisasi satu `Mutex` di `IconCache`. Tidak ada pemanasan/warm-up di mana pun (grep `warmUp|preload`: nol). Diperparah Bagian 2/5: `CACHE_KEY_VERSION` baru naik ke 5, jadi SEMUA kunci berubah — sekali pun tanpa wipe, buka drawer pertama setelah update v1.1.3 tetap render ulang penuh. Perbaikan: hentikan wipe + pemanasan (lihat di bawah).
- **(c) Capture Backdrop / `layerBackdrop` saat drawer masuk — TIDAK TERBUKTI.** `WallpaperBackground` di drawer memakai `WallpaperRepository.wallpaperState` yang SAMA dengan Home (StateFlow tunggal) — bitmap sudah dimuat saat Home tampil, drawer hanya mengoleksi flow yang sama, tanpa muat ulang. `layerBackdrop` merekam lapisan wallpaper statis; tidak ada bukti kode bahwa capture per-buka-drawer mahal (satu capture ulang lapisan statis saat navigasi, bukan decode bitmap). Tidak diubah.
- **(d) Komposisi awal LazyVerticalGrid 5 kolom + animasi transisi — TIDAK TERBUKTI sebagai delay load.** Grid hanya mengomposisi item yang terlihat (~25) dengan `key` + `contentType` yang sudah ada sejak Fase 4; transisi `slideInVertically + fadeIn` di `SlauncherNav` adalah animasi yang dirancang (bukan pengukuran load — log "drawer: ... tampil X ms" mengukur data siap, di luar animasi). Tidak diubah.
- **(e) FuzzySearch / sorting saat query kosong — LOLOS.** `DrawerViewModel`: query kosong memakai `base` (filter hidden saja) langsung — `appRepository.search(query)` hanya dipanggil bila query tidak kosong. Sorting alfabetis (Collator) hanya sekali di `loadApps`, bukan per buka drawer. Tidak diubah.
- **(f) Wallpaper bitmap load — LOLOS.** Sama seperti (c): satu StateFlow, sudah dimuat oleh Home; log performa wallpaper (`wallpaper: source=... dalam X ms`) sudah ada sejak Bagian 1/4. Tidak diubah.

### Pengukuran (log sumber "performa", layar Diagnostik)
- Yang SUDAH ada (Bagian 1/4 v1.1.2, dipertahankan): `loadApps: N aplikasi dalam X ms (versionCode batch: ...)` dan `drawer: N aplikasi tampil X ms setelah drawer dibuka` (data siap tampil — TIDAK mencakup ikon; ikon di-render sesudahnya di komposisi).
- Yang DITAMBAHKAN bagian ini:
  - `pemanasan ikon mulai: N aplikasi` + `pemanasan ikon selesai: N ikon dalam X ms (M di antaranya >25 ms, diduga render ulang)` — dari `LauncherAppsRepository.warmUpIcons`. Angka `M` adalah proksi cache dingin: di proses pertama setelah instal/update (atau bila wipe lama masih terjadi) `M` mendekati `N`; di proses berikutnya (cache hangat) `M` mendekati 0.
  - Cara membaca sebelum/sesudah di HP (tanpa alat ukur lain): buka Diagnostik, filter sumber `performa`. SEBELUM perbaikan tidak ada baris `pemanasan ikon` sama sekali dan `drawer: ... tampil X ms` hanya mengukur data. SESUDAH perbaikan, yang dibandingkan: (1) `pemanasan ikon selesai` — bila `M` kecil, drawer berikutnya tidak lagi menunggu render; (2) kesan visual: grid drawer tampil dengan ikon langsung penuh, bukan plate kaca kosong yang terisi satu per satu.

### Perbaikan (hanya yang terbukti)
- **`core/icons/IconEngineImpl.kt` — hentikan wipe cache disk (perubahan kecil yang wajib, lihat diagnosis (b)).** (1) `setIconPack`: no-op bila pack sama dengan yang aktif — penerapan ulang pack tersimpan di setiap cold start tidak lagi membatalkan apa-apa. (2) `invalidateAll()`: tidak lagi menghapus cache disk — hanya menaikkan `iconGeneration` + mengosongkan cache memori. Alasan kebenaran: kunci disk sudah memuat pack + versionCode + versi render (`IconCache.cacheKey`), jadi entri pack/versi lama tidak pernah kena-hit di bawah kunci baru; file basi terhapus sendiri oleh `trimToSize` sebagai file tertua saat cache melewati 64 MB. Field `scope` (hanya dipakai wipe disk) + import yang ikut mati dihapus. `IconCache.clear()` sendiri dipertahankan sebagai utilitas (tidak ada pemanggil saat ini).
- **`core/icons/IconEngine.kt` — KDoc `setIconPack` / `invalidateAll` diselaraskan** dengan semantik baru (no-op bila pack sama; disk sengaja tidak dihapus).
- **`data/repository/LauncherAppsRepository.kt` — pemanasan cache ikon sekali per proses.** Setelah `loadApps` awal selesai, `maybeStartIconWarmUp` menjalankan `warmUpIcons` di background (`scope`, `Dispatchers.Default`): jeda 1 detik (beri waktu `HomeViewModel` menerapkan icon pack tersimpan supaya pemanasan memakai pack yang benar), lalu `loadIcon` BERURUTAN untuk semua aplikasi dalam urutan alfabetis (= urutan drawer, ikon yang terlihat pertama dipanaskan dulu) pada ukuran drawer/Home 56dp — rumus px sama dengan `AppIcon` (`56 * density`). Berurutan sengaja: satu thread Default saja, supaya tidak berebut CPU dengan UI dan dengan pemuatan ikon drawer bila pengguna membuka drawer di tengah pemanasan; tiap `loadIcon` adalah titik suspensi sehingga loop kooperatif. Hanya sekali per proses (`iconWarmUpStarted`); pemuatan ulang karena instal/hapus aplikasi tidak memanaskan ulang — ikon aplikasi baru di-render saat tampil (satu ikon, murah). Ikon baris search (48dp) TIDAK ikut dipanaskan (bukan keluhan bagian ini; baris hasil sedikit). Log mulai/selesai ke sumber `performa` (lihat "Pengukuran").
- **`ui/drawer/DrawerViewModel.kt` — perbaiki flag loading.** `apps.first()` → `withTimeoutOrNull(10 detik) { apps.first { it.isNotEmpty() } }` — skeleton tampil sampai daftar pertama yang tidak kosong tiba; bila perangkat benar-benar tanpa aplikasi, timeout lalu empty state tampil (bukan skeleton selamanya). Perilaku lain tidak berubah (filter, urutan alfabetis, long-press, favorit/folder/hide tetap sama).
- **TIDAK disentuh:** `ui/theme/*` (Bagian 1/5), logika render ikon `drawIconContent`/chroma-key/backing (Bagian 2/5 — hanya semantik invalidasi yang berubah), `Glass.kt` / `SlauncherNav.kt` / `MainActivity.kt`, struktur layout (Bagian 5), versionCode/versionName (10102/1.1.2).

### Batasan yang diketahui (jujur)
- Tidak ada HP di VM: angka `drawer: ... tampil X ms` dan `pemanasan ikon selesai: ...` hanya bisa dibaca dari layar Diagnostik di HP (lihat smoke test) — tidak ada angka sebelum/sesudah dari perangkat di laporan ini.
- Pemanasan hanya menutupi ukuran 56dp (drawer + Home). Buka layar Search pertama kali tetap me-render ikon 48dp-nya sendiri saat tampil.
- Bila pengguna membuka drawer DALAM 1 detik pertama setelah cold start (sebelum pemanasan mulai), sebagian ikon masih di-render saat tampil — pemanasan mempercepat buka drawer yang biasa (beberapa detik setelah aplikasi dibuka), bukan buka drawer instan di detik pertama.
- Setelah ganti icon pack di Settings, pemanasan TIDAK dijalankan ulang — ikon pack baru di-render malas saat tampil (satu kali per ikon, seperti sebelum bagian ini); disk pack lama tetap tersimpan sampai `trimToSize`.
- `IconCache` tetap memakai satu `Mutex` untuk semua get/put disk: saat cache dingin, penulisan PNG ~25 ikon pertama drawer masih antre berurutan di mutex itu — biaya per ikon kecil (PNG ~150px), tapi bukan nol; belum diukur di HP.

### Smoke test Bagian 4/5 (jalankan di kedua HP setelah instal build ini)
- [ ] Cold start: tutup paksa aplikasi, buka Slauncher, tunggu 3 detik di Home, buka drawer — semua ikon terlihat PENUH bersama grid (bukan plate kaca kosong yang terisi satu per satu). Bandingkan dengan build v1.1.2 (ikon muncul bertahap).
- [ ] Buka drawer CEPAT (< 1 detik setelah aplikasi dibuka) — skeleton tampil dulu (bukan "Tidak ada aplikasi"), lalu grid penuh; tidak ada kilas empty state.
- [ ] Buka drawer kedua kali (tutup drawer, buka lagi) — ikon langsung penuh, tanpa jeda render.
- [ ] Diagnostik (filter sumber `performa`): ada `pemanasan ikon mulai: N aplikasi` lalu `pemanasan ikon selesai: N ikon dalam X ms (M di antaranya >25 ms, diduga render ulang)`. Di proses pertama setelah instal/update, M besar (cache dingin — wajar); TUTUP PAKSA lalu buka lagi, tunggu 3 detik, cek log baru: `pemanasan ikon selesai` yang kedua mestinya ber-M KECIL (cache hangat — bukti wipe per-start sudah hilang). Bila M tetap besar di proses kedua, itu bug regresi — laporkan.
- [ ] Diagnostik: `drawer: N aplikasi tampil X ms setelah drawer dibuka` tetap tercatat tiap buka drawer (angka ini hanya data siap, bukan ikon).
- [ ] Ganti icon pack di Settings — ikon berubah ke pack baru; kembali ke bawaan sistem — normal kembali (invalidasi saat ganti pack tetap bekerja).
- [ ] Instal satu aplikasi baru — muncul di drawer (pemuatan ulang receiver tetap jalan); hapus satu aplikasi — hilang dari drawer.
- [ ] Regresi: favorit, folder, gesture, wallpaper, updater, widget, Settings, search — semua seperti v1.1.2, hanya drawer yang lebih cepat.

## v1.1.3 — Bagian 5/5 UI/UX fresh (SELESAI)

Menjawab keluhan user 2026-12-01 17:26 WIB: "UI/UX kuno banget gak fresh." Referensi visual: `1000003132_5_2zex.png` (Home) + `1000003133_6_3f2y.png` (drawer) v1.1.2.

### Diagnosis — apa yang membuat Home/drawer terasa kuno (bukti screenshot + kode)
- **Tipografi tanpa bobot.** Semua judul memakai baseline M3 apa adanya (`Typography()` default): judul drawer "Semua aplikasi" titleLarge 22sp/400 — sama tebalnya dengan isi, jadi tidak ada yang terasa seperti judul. Label ikon 12sp/400 tanpa bobot terasa seperti catatan kaki. Tidak ada satu pun teks tebal di Home/drawer.
- **Spacing rapat dan tidak konsisten.** Margin samping 16dp di mana-mana, antar-ikon 8dp, padding vertikal 8dp — grid terlihat seperti daftar padat, bukan launcher modern yang memberi napas antar elemen. Jarak judul drawer ke bilah pencarian (8dp) sama rapatnya dengan jarak antar baris grid.
- **Radius tidak selaras.** Tombol "Tambah widget" pill penuh (radius 50% bawaan M3), sementara token kaca memakai 20/24dp — dua bahasa bentuk dalam satu layar.
- **Hierarki Home datar.** Widget, grid favorit, dan dock menempel berurutan tanpa penanda seksi: tidak ada yang membedakan "ini widget", "ini favorit", "ini dock". Empty state Home satu paragraf panjang yang terlihat seperti teks tempelan.
- **Empty state seadanya.** Drawer kosong / search tanpa hasil hanya satu baris teks polos di tengah layar; Search tanpa hasil bahkan menampilkan layar kosong TANPA teks sama sekali (LazyColumn kosong).
- **Lime tidak punya momen.** Setelah Bagian 1/5, lime hanya ada di ikon dock + ikon search saat fokus — tidak ada aksen yang menandai judul aktif atau seksi, jadi identitas OLED + lime tidak terbaca di struktur layar.
- **Kontras tema terang (ditunda Bagian 1, diputuskan koordinator di sini).** Primary terang lime #C6F135 di atas putih ~1,6:1 — judul grup Settings + teks TextButton kurang terbaca (lihat perbaikan di bawah).

### Perbaikan — hanya presentasi, nol perubahan fungsi/perilaku
- **Tipografi berani + konsisten (`ui/theme/Theme.kt`, `SlauncherTypography` baru).** headlineSmall + titleLarge = Bold; titleMedium + titleSmall + labelLarge = SemiBold; body tidak diubah. Mengalir otomatis ke semua layar: judul drawer, judul grup Settings, judul sheet/dialog, label tombol. Judul drawer naik titleLarge → headlineSmall (24sp Bold).
- **Spacing + padding lebih lega dan konsisten (20/12, bukan 16/8).** Margin samping Home/drawer/search/sheet 16→20dp; antar-ikon grid 8→12dp; padding vertikal konten 8→12dp; jarak ikon-label 4→6dp. Satu skala di semua layar (grid Home, drawer, skeleton, FolderSheet, SearchRow).
- **Radius selaras token kaca (20/24).** Tombol "Tambah widget": pill penuh → RoundedCornerShape 20dp (sama dengan bilah pencarian); tinggi 40→52dp supaya terasa sebagai CTA utama Home.
- **Hierarki Home jelas.** Seksi "Favorit": label labelLarge SemiBold onSurfaceVariant + titik lime 8dp di depannya, di atas grid. Widget di atas, Favorit di tengah, dock di bawah — tiga zona kini punya penanda.
- **Aksen lime tegas tapi hemat — tepat dua momen per layar.** Drawer: bar lime 40x4dp di bawah judul. Home: titik lime 8dp di samping label "Favorit". Tidak ada lime tambahan di grid, label, atau sheet (sheet hanya mewarisi judul tebal + hitungan bodySmall).
- **Label grid 12sp → 13sp Medium, lineHeight 16sp** (`AppGridItem`, `FolderGridItem`) — terbaca tanpa terlihat seperti catatan kaki; konsisten di Home, drawer, dan sheet folder.
- **Empty state berjenjang (ikon 40dp + judul titleMedium + hint bodySmall).** Home: ikon StarBorder + "Belum ada favorit" + petunjuk long-press. Drawer: ikon Search + "Tidak ada aplikasi" / "Tidak ditemukan" + kata kunci yang dicari. Search: petunjuk awal "Cari aplikasi" berikon (sebelumnya satu baris menempel di bawah bilah) + empty state BARU untuk query tanpa hasil (sebelumnya layar kosong tanpa penjelasan).
- **Search: label hasil SemiBold, package name turun ke bodySmall** — hierarki label vs package terbaca; baris hasil padding 16/10 → 20/12dp.
- **FolderSheet: padding 16→20dp, hitungan "N aplikasi" bodyLarge → bodySmall** (info sekunder, bukan sejajar judul), grid isi 8→12dp.
- **Primary tema terang (menutup batasan Bagian 1/5): VoltLime #C6F135 → DarkLime #5C7000** (`LightColorScheme.primary`), onPrimary hitam → putih (putih di atas DarkLime ~5,5:1 vs hitam ~3,8:1). Dampak: judul grup Settings + semua teks TextButton di tema terang kini terbaca. Tombol berisi TIDAK ikut berubah: satu-satunya filled Button ("Tambah widget") memakai warna eksplisit VoltLime + teks hitam di `WidgetArea` (di tema gelap tampilannya identik dengan sebelumnya karena primary gelap memang VoltLime). RadioButton/Switch terpilih di tema terang kini DarkLime (tetap terbaca di atas putih).
- **TIDAK disentuh:** `core/icons/*`, `ui/theme/Glass.kt` (tidak ada nilai kaca yang bertabrakan), logika drawer/loadApps, `ui/settings/SettingsScreen.kt` (membaik otomatis lewat tipografi + primary baru), navigasi/gesture/favorit/folder/widget/search/updater/log, versionCode/versionName (10102/1.1.2), PRD.

### File kunci Bagian 5/5
- `ui/theme/Theme.kt` (SlauncherTypography + primary terang DarkLime + onPrimary putih)
- `ui/home/HomeScreen.kt` (header "Favorit" + titik lime, empty state berikon, spacing 20/12, padding dock)
- `ui/drawer/DrawerScreen.kt` (judul headlineSmall + bar lime, empty state berikon, spacing 20/12)
- `ui/search/SearchScreen.kt` (empty state awal + tanpa-hasil, label SemiBold, padding 20/12)
- `ui/components/AppGridItem.kt` + `ui/folder/FolderGridItem.kt` (label 13sp Medium)
- `ui/folder/FolderSheet.kt` (padding 20, hitungan bodySmall, grid 12dp)
- `feature/widgets/WidgetArea.kt` (tombol lime eksplisit, radius 20, tinggi 52dp)
- `docs/STATE.md` (bagian ini)

### Batasan yang diketahui (jujur)
- Semua perubahan di atas BELUM dicek visual di HP: judul tebal + spacing 20/12dp di layar kecil Redmi 9C bisa terasa lebih lega dari yang dimaksud (grid 5 kolom tetap 5 kolom, tapi baris lebih tinggi karena label 13sp/2 baris); bar lime drawer + titik lime Home adalah selera visual yang baru bisa diputuskan dari screenshot.
- Tipografi global (SlauncherTypography) juga menebalkan judul di layar yang bukan scope bagian ini (Settings, Diagnostik, dialog) — disengaja (konsistensi), tapi bila satu layar terasa terlalu tebal, itu perlu penyesuaian terpisah, bukan revert global.
- OnPrimary terang kini putih: komponen yang duduk di atas primary terang (thumb Switch terpilih, checkmark) kini putih — lebih terbaca, tapi tampilannya berubah dari sebelumnya (hitam).

### Smoke test Bagian 5/5 (jalankan di kedua HP setelah instal build ini)
- [ ] Home (Pixel + Redmi 9C): seksi "Favorit" tampil dengan titik lime + label; widget, grid favorit, dan dock terasa sebagai tiga zona berbeda; tidak ada fungsi yang berubah (tap/long-press/gesture sama).
- [ ] Home kosong: hapus semua favorit — empty state tampil dengan ikon bintang + judul "Belum ada favorit" + petunjuk, bukan satu paragraf panjang.
- [ ] Drawer: judul "Semua aplikasi" tebal + bar lime 40x4dp di bawahnya; grid lebih lega (jarak antar ikon terasa); label 13sp terbaca, nama panjang tetap maksimal 2 baris + ellipsis.
- [ ] Drawer kosong: cari aplikasi yang tidak ada — empty state berikon "Tidak ditemukan" + kata kunci; hapus query — "Tidak ada aplikasi" bila memang kosong.
- [ ] Search: petunjuk awal berikon di tengah layar; ketik query tanpa hasil — empty state "Tidak ditemukan" (bukan layar kosong); hasil tampil dengan label tebal + package name kecil.
- [ ] Tombol "Tambah widget": pill lime 52dp radius 20 (bukan pill penuh), teks hitam; tap tetap membuka dialog pilih widget.
- [ ] Tema terang (Settings > Tema > Terang): judul 4 grup Settings kini lime GELAP dan terbaca di atas putih; teks TextButton ("Pilih", "Periksa update", "Buka log") terbaca; tombol "Tambah widget" TETAP lime terang + teks hitam; RadioButton/Switch terpilih lime gelap.
- [ ] Tema gelap: tidak ada yang berubah warna — hanya tipografi/spacing; judul grup Settings tetap lime terang.
- [ ] Folder: buka sheet folder — judul tebal, hitungan kecil, grid isi lebih lega; tambah/hapus/ganti nama folder tetap bekerja.
- [ ] Regresi: favorit, folder, gesture, wallpaper, updater, widget, search, drawer (kecepatan Bagian 4/5 tetap) — semua seperti sebelum bagian ini, hanya presentasi yang berubah.

## Hotfix v1.1.2 (2026-12-01, mode otonom)

Feedback user dari screenshot smoke test v1.1.1 (16:13 WIB): panel raksasa hilang dan drawer sudah menampilkan semua aplikasi, TAPI 6 masalah baru: (1) load agak berat, (2) ikon bermasalah — tampil sebagai kotak putih di atas plate kaca gelap, label drawer terpotong, (3) UI/UX Settings jelek, (4) menu log datanya tidak lengkap, cuma scroll doang, tidak guna, (5) frustrasi pace/kualitas, (6) widget tidak support. Hotfix dikerjakan per bagian (1/4 performa, 2/4 ikon + label, 3/4 Settings UI/UX, 4/4 widget, + redo log), tiap bagian commit + push + CI sendiri. Version bump 10102/1.1.2 dilakukan di commit Release (lihat "Rilis v1.1.2" di bawah).

### Bagian 1/4 — Performa (SELESAI)
- Commit ed268c3f84d489e767918c2efe7ccf27f84e9ac8, CI hijau run 46615688786. Isi: race loadApps 2x, IPC versionCode batch, wallpaper gradient 1xH, luminance stride, log performa. (Detail lengkap di laporan worker Bagian 1/4.)

### Bagian 2/4 — Ikon + label (SELESAI)

#### Akar masalah ikon kotak putih — diagnosis dari kode (bukan tebakan)
- Jalur render tunggal: `AppIcon.kt` hanya menampilkan bitmap dari `IconEngine.loadIcon`; tidak ada jalur UI yang menggambar ikon mentah PackageManager. Semua ikon melewati `IconEngineImpl.renderIcon`.
- `IconEngineImpl.kt` (lama, `renderIcon`): plate squircle kaca digambar memenuhi bitmap, lalu isi digambar mentah dengan bounds PERSEGI — AdaptiveIcon: `background.setBounds(0, 0, contentSize, contentSize)` + `background.draw(canvas)` lalu foreground yang sama; legacy: `setBounds(left, left, left + contentSize, ...)` + draw. Tidak ada clip/mask ke squircle di mana pun.
- Background AdaptiveIcon ADALAH persegi penuh: putih untuk Chrome / Brave / Message, hijau untuk Telepon, teal untuk Alpha — persis kotak-kotak di screenshot user (`1000003103_3_6f42.png` Home, `1000003104_4_nf7c.png` drawer). Plate kaca hanya tersisa sebagai rim gelap tipis di sekeliling kotak. Desain PRD ("AdaptiveIcon di-render ulang ke satu bentuk squircle") tidak pernah diterapkan pada isi — hanya plate-nya yang squircle.
- Perangkat di screenshot adalah Redmi 9C (mode SOLID/frosted, plate alpha 0.88) — kontras kotak putih vs plate gelap makin keras di sana, tapi bug-nya ada di semua perangkat karena mask memang tidak ada.

#### Perbaikan ikon
- Baru: `drawIconContent()` di `IconEngineImpl.kt` — isi digambar lalu di-mask ke squircle yang sama dengan plate (`SquircleShape.createAndroidSquirclePath(contentSize)` + offset tengah) lewat `saveLayer` + `PorterDuff.Mode.DST_IN`. Dipakai untuk AdaptiveIcon (background + foreground), drawable legacy / icon pack, dan fallback (`sym_def_app_icon` di `renderFallback`, sebelumnya digambar mentah juga).
- Mask memakai DST_IN, bukan `clipPath`: tepi hasil mask dihaluskan anti-alias oleh `drawPath`, sedangkan `clipPath` bergerigi pada kontras putih-gelap.
- Background TIDAK dibuang (sengaja): sebagian foreground adalah glyph yang hanya terbaca di atas background-nya sendiri (mis. glyph gelap di atas putih); membuang background akan membuat glyph itu hilang di atas plate gelap. Yang diseragamkan adalah BENTUK (squircle), bukan warna latar — sama seperti mask launcher bawaan. Safe zone AdaptiveIcon (lingkaran 66dp di tengah viewport 108dp) sepenuhnya berada di dalam squircle isi, jadi glyph tidak terpotong; yang terpotong hanya sudut persegi di luar squircle.
- Ukuran isi tetap 70% plate (`CONTENT_FRACTION`, PRD 68-70%); plate, alpha, sheen, border tidak diubah. Berlaku seragam di Home favorit/dock, drawer, folder (mini-grid 22dp), dan search — semuanya lewat pipeline yang sama.
- Invalidasi cache: `CACHE_KEY_VERSION` 3 → 4 di `IconCache.kt` (pola yang sama seperti v2→v3 di v1.1.1). Bitmap lama tidak kena-hit; terhapus sendiri oleh `trimToSize` sebagai file tertua.

#### Akar masalah label terpotong + perbaikan
- `AppGridItem.kt` (dipakai drawer, grid Home, sheet folder): label `maxLines = 1` + `Ellipsis` 12sp — nama panjang dipotong di tengah kata ("APKMirror I...", "Mobile Lege...", "Indosat Oor...", "DevBox (Ro...") padahal sel grid masih punya ruang vertikal.
- Perbaikan: label boleh 2 baris (`maxLines = 2`, tetap `Ellipsis` bila 2 baris pun tidak muat) + `textAlign = Center`. Dock tidak berubah (`showLabel = false`). Nama folder di `FolderGridItem.kt` diselaraskan sama (2 baris, rata tengah). Baris hasil search (`SearchScreen.kt`, layout horizontal) tetap 1 baris tapi kini memakai `Ellipsis` eksplisit pada label + package name (sebelumnya tanpa overflow, terpotong tanpa penanda).
- Font tetap 12sp; tinggi baris grid menyesuaikan (baris berisi label 2 baris jadi lebih tinggi — perilaku grid standar).

#### File kunci Bagian 2/4
- `core/icons/IconEngineImpl.kt` (mask squircle `drawIconContent`, import PorterDuff/PorterDuffXfermode)
- `core/icons/IconCache.kt` (`CACHE_KEY_VERSION` 3 → 4)
- `ui/components/AppGridItem.kt` (label 2 baris, rata tengah)
- `ui/folder/FolderGridItem.kt` (nama folder 2 baris, rata tengah)
- `ui/search/SearchScreen.kt` (ellipsis label + package di baris hasil)
- TIDAK disentuh: `feature/widgets/*`, `SettingsScreen.kt`, `feature/diagnostics/*`, versionCode/versionName (10101/1.1.1).

#### Smoke test Bagian 2/4 (jalankan di kedua HP setelah instal build ini)
- [ ] Ikon bukan lagi kotak: semua ikon berbentuk squircle seragam dengan rim kaca di sekelilingnya (Home, drawer, folder, search); tidak ada sudut persegi putih/hijau/teal yang menonjol.
- [ ] Ikon cache v4: setelah update dari v1.1.1, semua ikon me-render ulang ke bentuk squircle — tidak ada campuran kotak lama/squircle baru.
- [ ] Glyph tetap terbaca: ikon dengan glyph gelap di atas latar terang (mis. ikon jam/kalkulator) tetap terlihat — bukan glyph hilang.
- [ ] Label drawer: "APKMirror Installer", "Mobile Legends", "Indosat Ooredoo", "DevBox (Root)" tampil utuh (maksimal 2 baris); nama yang sangat panjang tetap berakhir ellipsis, bukan terpotong diam-diam.
- [ ] Label Home/dock/folder/search: konsisten 2 baris (grid/folder) / ellipsis (search); dock tanpa label tidak berubah.
- [ ] Regresi: favorit, folder, gesture, wallpaper, updater — semua seperti v1.1.1.

### Bagian 3/4 — Settings UI/UX (SELESAI)
- Commit b5b50548da42a7581de3e7c2d5f367413cbfc5d5, CI hijau run 46618110956.

#### Pengelompokan akhir (4 grup, 12 sub-bagian lama dipertahankan utuh)
- **Tampilan** — Kolom grid (stepper), Tema (Sistem/Terang/Gelap), Liquid Glass + Mode hemat, Wallpaper (sistem / bawaan 4 gradien / gambar sendiri + status). Dua kartu: kartu 1 grid+tema+glass, kartu 2 wallpaper.
- **Aplikasi** — Favorit (info jumlah + petunjuk long-press), Urutan drawer (Nama), Icon pack (pack aktif + dialog pilih), Aplikasi tersembunyi (daftar + tombol Tampilkan / teks kosong).
- **Sistem** — Kunci layar (switch admin + penjelasan), Aplikasi terkini (switch gesture + penjelasan + status layanan + tombol buka pengaturan aksesibilitas bila aktif tapi layanan belum aktif), Cadangan (Cadangkan / Pulihkan + status).
- **Diagnostik & Pembaruan** — Diagnostik (Log aplikasi → layar log), Pembaruan (versi saat ini + status + Periksa update / Unduh & instal / Instal).

#### Perubahan presentasi (hanya presentasi — tanpa perubahan fungsi/perilaku)
- Setiap grup: judul grup `titleMedium` warna primary + satu/dua kartu `surfaceContainerHigh` (netral, mengikuti tema gelap/terang) sudut 16dp, padding horizontal 16dp, jarak antar kartu 12dp, jarak antar grup 24dp (grup pertama 16dp dari TopAppBar), padding bawah list 24dp.
- Hierarki tipografi: judul grup titleMedium → sub-judul kartu titleSmall → judul item bodyLarge → deskripsi bodySmall (onSurfaceVariant). Sebelumnya judul section tanpa style (bodyLarge default, warna primary) dan deskripsi tanpa style — hierarki tidak terbaca.
- Pemisah rapi: `HorizontalDivider` (outline 50%) antar sub-bagian di dalam kartu; sebelumnya tidak ada pemisah sama sekali dan jarak antar section timpang (sebagian diakhiri Spacer 16dp, sebagian menempel langsung ke section berikut).
- Spacing item konsisten: baris radio 8dp vertikal, baris switch 10dp vertikal, deskripsi 4dp vertikal — sebelumnya semua baris memakai vertical 4dp yang sama rapatnya dengan teks deskripsi, sehingga item dan deskripsi sulit dibedakan.
- Angka stepper kolom grid diberi lebar tetap 24dp rata tengah supaya tidak bergeser saat angka berubah.
- Daftar aplikasi tersembunyi dipindah dari `items()` LazyColumn ke `forEach` di dalam Column kartu (daftar kecil, biasanya < 10 item) — satu-satunya perubahan struktural, tanpa perubahan perilaku: tombol Tampilkan tetap memanggil `unhideApp` yang sama.
- Semua teks Indonesia, label, sakelar, picker, tombol, dan navigasi dipertahankan persis; zero emoji; warna netral mengikuti tema yang ada.

#### File kunci Bagian 3/4
- `ui/settings/SettingsScreen.kt` (satu-satunya file yang diubah; komponen baru: `SettingsGroupTitle`, `SettingsCard`, `SettingsCardSubtitle`, `SettingsDivider`, `SettingsDescription`)
- TIDAK disentuh: `SettingsViewModel.kt`, `core/icons/*`, `ui/components/*`, `feature/widgets/*`, `feature/diagnostics/*`, versionCode/versionName (10101/1.1.1).

#### Smoke test Bagian 3/4 (jalankan di kedua HP setelah instal build ini)
- [ ] 4 grup tampil berurutan dengan judul jelas; kartu rapi, tidak ada section menempel atau jarak timpang.
- [ ] Semua kontrol bekerja seperti v1.1.1: stepper kolom, tema, glass/hemat, wallpaper (sistem/bawaan/custom), icon pack, unhide, kunci layar, gesture recent, backup/restore, periksa update, buka log.
- [ ] Teks terbaca di tema gelap maupun terang; deskripsi bodySmall tidak tertukar dengan judul item.

### Bagian 4/4 — Widget (SELESAI)
- Commit 85dbc6d9e4f91f2be5e0312b97602509e3214fdc, CI hijau run 46619921723.

#### Akar masalah — diagnosis dari kode (bukan tebakan)
- `WidgetPicker.kt` BUKAN dead code: `WidgetArea.kt:82` memanggil `rememberWidgetAddLauncher(manager, store)` dan `:99` memanggil `addLauncher.addWidget(activity)` dari pill — wiring utuh.
- Satu-satunya jalur tambah widget adalah picker sistem: `WidgetPicker.kt` lama `:48-68` — `addWidget` mengalokasi id lalu `pickLauncher.launch(Intent(ACTION_APPWIDGET_PICK))`; bila HP tidak punya activity yang menangani intent itu, `ActivityNotFoundException` ditangkap di `:57`, id dihapus, dan fungsi kembali TANPA callback, log, atau umpan balik UI apa pun. Di HP user (Redmi 9C, LineageOS 21) pill persis berperilaku seperti ini: tap, tidak ada apa-apa.
- Tidak ada jalur cadangan: `WidgetHostManager.kt:53` sudah menyediakan `getProviders()` (`AppWidgetManager.installedProviders`), tapi grep seluruh `app/src` membuktikan fungsi itu TIDAK PERNAH dipanggil di mana pun. Pemilih dalam aplikasi belum pernah ada.
- Umpan balik nol di semua sisi: `WidgetArea.kt:99` lama — bila `activity == null`, pill juga diam saja. Pembatalan picker oleh pengguna pun tidak dibedakan dari kegagalan sistem.
- Tinggi wadah tidak cocok dengan ukuran yang diteruskan ke provider: `WidgetArea.kt:134` lama — wadah `height(160.dp * placement.spanY / 2)` = 80/160/320 dp untuk Kecil/Sedang/Besar, sementara menu ukuran meneruskan `minHeight`/`maxHeight` 120/200/320 dp ke `updateAppWidgetOptions` — isi widget Kecil (120) dan Sedang (200) lebih tinggi dari wadahnya (80/160) sehingga terpotong. `AndroidView` di `:142` lama juga hanya `fillMaxWidth()` (tanpa tinggi), jadi tinggi host view tidak terikat wadah.
- Jalur bind langsung lama tidak memeriksa `info.configure`: di jalur picker sistem konfigurasi ditangani picker itu sendiri, tapi jalur dalam-aplikasi yang baru WAJIB menanganinya sendiri (lihat perbaikan).
- `WidgetHostManager.launchBindFlow` lama (startActivity tanpa hasil) tidak pernah dipakai di mana pun — dihapus.

#### Perbaikan
- Pemilih provider DALAM aplikasi sebagai jalur UTAMA (bukan cadangan): `WidgetProviderPickerDialog` (WidgetPicker.kt) — daftar semua provider dari `getInstalledProviders()`, diurutkan alfabetis, tiap baris ikon provider (`loadIcon`) + nama widget (`loadLabel`) + nama aplikasi pemiliknya. `ACTION_APPWIDGET_PICK` tidak lagi dipakai sama sekali: pemilih tidak bergantung pada activity milik launcher sistem, jadi selalu bisa dibuka selama ada provider terpasang.
- Flow bind yang benar: alokasi id via AppWidgetHost → `bindAppWidgetIdIfAllowed` → bila belum diizinkan, intent sistem `ACTION_APPWIDGET_BIND` lewat ActivityResultLauncher (dialog persetujuan sistem) → bila provider punya `configure != null`, activity konfigurasinya dibuka lewat `ACTION_APPWIDGET_CONFIGURE` (`WidgetHostManager.createConfigureIntent`) → placement baru disimpan HANYA setelah bind + konfigurasi RESULT_OK. Izin `BIND_APPWIDGET` TIDAK dideklarasikan di Manifest (signature|privileged, tidak bisa dimiliki aplikasi biasa) — verifikasi grep: tidak ada `BIND_APPWIDGET` di repo.
- Umpan balik selalu ada: bila tidak ada provider terpasang, Snackbar "Tidak ada widget yang bisa ditambahkan"; bila bind ditolak / konfigurasi dibatalkan, Snackbar "Widget tidak ditambahkan"; bila activity bind/konfigurasi tidak ditemukan, Snackbar "Widget tidak dapat ditambahkan di perangkat ini"; bila activity null, Snackbar "Tidak dapat membuka penambah widget". SnackbarHost menempel di `WidgetArea` (overlay bawah, tidak mengubah layout HomeScreen).
- Tinggi wadah diperbaiki: `WidgetSize` pindah dari `WidgetArea.kt` ke `WidgetModels.kt` (satu sumber kebenaran, dipakai picker + area): wadah `height(size.heightDp.dp)` dengan nilai yang SAMA dengan opsi `updateAppWidgetOptions` (120/200/320) — tidak ada lagi pemotongan. `AndroidView` kini `fillMaxSize()` sehingga host view mengisi wadah. Ukuran awal widget baru diturunkan dari `info.minHeight` provider (`WidgetSize.forMinHeight`: <=150 Kecil, <=260 Sedang, sisanya Besar) supaya tidak terpotong sejak pertama tampil. Wadah kosong (belum ada widget) tetap hanya pill tambah — kecil, tidak makan layar.
- Placement yatim dibersihkan: bila `createHostView` melempar (provider sudah dihapus dari HP), `WidgetHostItem` menghapus placement + id lewat `LaunchedEffect` (sebelumnya baris kosong menumpuk selamanya).
- Log widget ke `AppLogger` (sumber `"widget"`, tanpa nama paket/aplikasi): ditambahkan / dihapus / ukuran diubah / tidak ada provider / bind ditolak / konfigurasi dibatalkan — terlihat di layar Diagnostik (Bagian 3/4).
- TIDAK disentuh: `core/icons/*`, `ui/components/AppIcon.kt`, `ui/components/AppGridItem.kt`, `ui/settings/SettingsScreen.kt`, `feature/diagnostics/*`, `HomeScreen.kt`, `MainActivity.kt`, Manifest, versionCode/versionName (10101/1.1.1).

#### File kunci Bagian 4/4
- `feature/widgets/WidgetPicker.kt` (ditulis ulang: `WidgetAddLauncher` tanpa jalur picker sistem, launcher bind + konfigurasi, `WidgetProviderPickerDialog`)
- `feature/widgets/WidgetArea.kt` (SnackbarHost + state dialog pemilih, tinggi wadah = `WidgetSize.heightDp`, `AndroidView fillMaxSize`, bersih-bersih placement yatim)
- `feature/widgets/WidgetModels.kt` (`WidgetSize` + `fromSpanY` + `forMinHeight`)
- `feature/widgets/WidgetHostManager.kt` (baru: `createConfigureIntent`; hapus: `launchBindFlow` yang tak terpakai + import yang ikut mati)
- TIDAK diubah: `WidgetPlacementStore.kt` (penyimpanan placement sudah benar).

#### Batasan yang diketahui
- Pemilih dalam aplikasi menampilkan ikon + nama, BUKAN gambar pratinjau besar widget seperti picker sistem (preview image tidak ditampilkan — daftar tetap ringkas; pratinjau penuh hanya terlihat setelah widget terpasang).
- `getInstalledProviders()` mengembalikan provider yang terlihat oleh launcher; provider dari profil kerja / profil lain tidak dijamin muncul (keterbatasan API, bukan bug).
- Belum ada drag-and-drop untuk memindah urutan widget (posisi = urutan tambah; hapus + tambah ulang untuk menyusun ulang). Di luar scope hotfix.
- Belum terverifikasi di HP: dialog pemilih di Redmi 9C (apakah semua provider muncul), dialog persetujuan bind sistem, activity konfigurasi widget yang butuhnya (mis. widget jam/kalender), dan tinggi wadah vs isi widget nyata.

#### Smoke test Bagian 4/4 (jalankan di kedua HP setelah instal build ini)
- [ ] Tap pill "Tambah widget" — dialog "Pilih widget" terbuka, menampilkan daftar widget terpasang (ikon + nama + nama aplikasi).
- [ ] Pilih satu widget — bila sistem meminta persetujuan bind, dialog sistem muncul; setujui — widget tampil di Home dengan tinggi yang pas (tidak terpotong, tidak ada ruang kosong besar).
- [ ] Pilih widget yang butuh konfigurasi (bila ada di HP, mis. widget jam) — activity konfigurasinya terbuka; selesaikan — widget tampil; batalkan — widget tidak tampil + Snackbar "Widget tidak ditambahkan".
- [ ] Tolak dialog bind sistem — widget tidak tampil + Snackbar "Widget tidak ditambahkan", tidak ada crash.
- [ ] Ubah ukuran dari menu titik tiga (Kecil/Sedang/Besar) — wadah + isi widget berubah bersama, tidak terpotong.
- [ ] Hapus widget dari menu titik tiga — widget hilang dari Home; tutup paksa aplikasi lalu buka lagi — widget yang tersisa tetap ada (placement tersimpan).
- [ ] HP tanpa widget terpasang (atau sembunyikan semua provider): tap pill — Snackbar "Tidak ada widget yang bisa ditambahkan".
- [ ] Hapus aplikasi pemilik widget yang terpasang, buka Slauncher — baris widget usang hilang sendiri (tidak ada baris kosong).
- [ ] Diagnostik: Settings → Diagnostik → "Buka log" — event widget (ditambahkan/dihapus/ukuran diubah) tercatat.
- [ ] Regresi: favorit, folder, drawer, gesture, wallpaper, updater — semua seperti v1.1.1.

### Poin Log (redo) — Diagnostik diperkaya
- Alasan redo: worker diagnostik sebelumnya tidak mengubah file apa pun; bagian ini dikerjakan ulang dari nol. Keluhan user: "menu log datanya gak lengkap cuma scroll doang yang gak guna" — log lama hanya event sentuhan + performa + widget, hilang saat restart, dan layar Diagnostik tidak punya filter/pencarian.
- Commit: eec83dc5adabee4888e48f685c095dc8fc93c5b6, CI hijau run 46621716664 (https://github.com/arbdevai/slauncher/actions/runs/46621716664).

#### Apa yang kini dicatat AppLogger (sumber + level)
- API `AppLogger.log(source, message)` DIPERTAHANKAN persis (semua call site lama — performa, widget, sentuhan, pengaturan, diagnostik — tetap kompilasi); tambahan opsional `log(source, message, level)` dengan level default INFO. Level: INFO / PERINGATAN / ERROR (`AppLogEntry.level`, default INFO). Format baris: `HH:mm:ss.SSS [sumber] pesan` (INFO) atau `HH:mm:ss.SSS [sumber] [PERINGATAN|ERROR] pesan`. Logcat: INFO -> Log.d, PERINGATAN -> Log.w, ERROR -> Log.e (tag `SlauncherApp` tetap).
- Sumber baru / diperkaya (tanpa data sensitif — tanpa nama paket/aplikasi, teks pencarian, isi clipboard, nama file pribadi):
  - `aplikasi` — start aplikasi dari `SlauncherApp.onCreate`: `Slauncher dibuka (v1.1.1, 10101).` (versi + versionCode).
  - `pengaturan` — perubahan settings di `SettingsViewModel` (titik yang sudah ada, tanpa ubah perilaku): tema (Sistem/Terang/Gelap), kolom grid, Liquid Glass nyala/mati, mode hemat daya, urutan drawer, gesture Recent, icon pack (sudah ada), wallpaper (sumber sistem/bawaan/sendiri + bawaan dipilih), unhide ("Aplikasi ditampilkan kembali."), admin perangkat dinonaktifkan, cadangan/pulihkan (sudah ada, termasuk ringkasan jumlah folder/aplikasi).
  - `pembaruan` — `UpdateManager`: mulai cek, tidak ada pembaruan, tersedia (`Pembaruan tersedia: vX.Y.Z.`), cek gagal (ERROR, pesan dipotong 1 baris maks 120 karakter), mulai unduh, verifikasi gagal (ERROR, file dihapus), unduh + terverifikasi, unduh gagal (ERROR), instal menunggu izin sumber tak dikenal (PERINGATAN), berkas unduhan hilang (ERROR), mulai pasang.
  - `wallpaper` — `WallpaperRepository`: file wallpaper sendiri hilang lalu fallback ke sistem (PERINGATAN), semua jalur muat gagal dan jatuh ke latar tema (ERROR). Log performa wallpaper yang sudah ada dipertahankan.
  - `navigasi` — `MainActivity` (LaunchedEffect per perubahan route, bukan tiap rekomposisi): drawer / pencarian / pengaturan dibuka. Diagnostik dicatat sendiri oleh `DiagnosticsViewModel` (`Layar Diagnostik dibuka.`), tidak diduplikasi.
  - Sumber lama dipertahankan: `performa` (loadApps, home/drawer tampil, wallpaper), `widget` (Bagian 4/4), `sentuhan` (cermin TouchLogger), `diagnostik` (buka layar, sakelar sentuhan, simpan, bersihkan).

#### Skema file berputar (persistensi)
- Lokasi: `filesDir/logs/` — `log-0.txt` (aktif), `log-1.txt`, `log-2.txt`. Rotasi ukuran: bila `log-0.txt` >= 256 KB sebelum tulis, `log-1` -> `log-2` (tertua dibuang), `log-0` -> `log-1`, tulis lanjut ke `log-0` baru. Total maksimal ~768 KB.
- Format per baris: `wallTimeMs<TAB>LEVEL<TAB>sumber<TAB>pesan` (pesan dibersihkan dari newline/tab supaya satu entri = satu baris); baris rusak dilewati saat baca, bukan menggagalkan muat.
- Threading: semua kerja file di executor single-thread (`AppLogger.fileExecutor`) — muat, tulis, rotasi, hapus berurutan; muat awal selalu selesai sebelum tulisan pertama; `log()` tidak pernah memblokir main thread dan tidak pernah melempar.
- Muat ulang: `AppLogger.init(context)` dipanggil sekali dari `SlauncherApp.onCreate`; isi file (tertua dulu) dimuat di thread latar dan disisipkan di depan buffer memori, lalu dipangkas ke 500 entri terbaru (ring buffer memori tetap 500).
- Bersihkan konsisten: `AppLogger.clear()` mengosongkan buffer + menghapus ketiga file log (di thread latar); entri sesudahnya ("Log dibersihkan.") masuk file baru yang kosong. `DiagnosticsViewModel.clearLog()` tetap juga mengosongkan `TouchLogger`.

#### Filter layar Diagnostik
- Kolom "Cari di log" (cocok di pesan atau sumber, case-insensitive) + chip sumber (Semua + satu chip per sumber yang ada di buffer, diurutkan) + chip level (Semua, Info, Peringatan, Error). Filter diterapkan di `DiagnosticsViewModel.refreshLog()` pada daftar entri — entri yang tidak cocok TIDAK dirender (bukan disembunyikan visual). Header menampilkan `Menampilkan X dari Y entri.`; bila filter tidak cocok: `Tidak ada log yang cocok dengan filter.`
- Dipertahankan: tombol Salin/Bagikan/Simpan/Bersihkan/Muat ulang, auto-refresh 2 detik, sakelar pencatatan sentuhan + penjelasannya, header versi/model HP/waktu, dan teks eksplisit bahwa ini log in-app Slauncher, BUKAN logcat sistem.

#### File kunci Poin Log (redo)
- `feature/diagnostics/AppLogger.kt` (ditulis ulang: LogLevel, persistensi file berputar, `init`, `formatEntries`)
- `feature/diagnostics/DiagnosticsViewModel.kt` (state filter sumber/level/query + `availableSources`, `refreshLog` memfilter, `clearLog` tetap)
- `feature/diagnostics/DiagnosticsScreen.kt` (kolom cari + chip FilterChip sumber/level)
- `SlauncherApp.kt` (`onCreate`: `AppLogger.init` + log start aplikasi)
- `MainActivity.kt` (log navigasi drawer/search/settings)
- `ui/settings/SettingsViewModel.kt` (log perubahan settings, hanya penambahan `AppLogger.log`)
- `feature/updater/UpdateManager.kt` (log cek/unduh/instal + `shortError`, hanya penambahan log)
- `data/wallpaper/WallpaperRepository.kt` (log gagal muat wallpaper, hanya penambahan log)
- TIDAK disentuh: `core/icons/*`, `ui/components/AppIcon.kt`, `ui/components/AppGridItem.kt`, `ui/settings/SettingsScreen.kt`, `feature/widgets/*`, `core/touch/TouchLogger.kt`, versionCode/versionName (10101/1.1.1).

#### Batasan yang diketahui
- Entri log dari sesi lama yang dimuat dari file kehilangan `uptimeMs` (disimpan 0 — uptime proses lama tidak bermakna di proses baru); waktu dinding (`wallTimeMs`) tetap benar dan itulah yang ditampilkan.
- Filter sumber hanya menampilkan sumber yang ada di buffer saat ini (maks 500 entri terbaru); sumber yang hanya ada di file lama yang terpotong rotasi tidak muncul sebagai chip sampai ada entri barunya.
- Belum terverifikasi di HP: log bertahan setelah tutup paksa + buka lagi, rotasi 256 KB (butuh volume log besar — tidak bisa dipicu cepat tanpa spam), chip filter + pencarian di layar Diagnostik di kedua HP.

#### Smoke test Poin Log (redo) (jalankan di kedua HP setelah instal build ini)
- [ ] Buka aplikasi — Diagnostik menampilkan `Slauncher dibuka (v1.1.1, 10101).` di sumber `aplikasi`.
- [ ] Tutup paksa aplikasi, buka lagi — log sesi sebelumnya tetap tampil (tidak hilang).
- [ ] Ubah tema / kolom grid / glass / wallpaper di Settings — tiap perubahan muncul sebagai entri `pengaturan`.
- [ ] Settings > Pembaruan > Periksa update — entri `pembaruan` (mulai cek + hasil) muncul.
- [ ] Filter: pilih chip sumber `pengaturan` — hanya entri pengaturan tampil, hitungan header berubah; pilih level Error — hanya entri error; ketik teks di kolom cari — hanya entri yang mengandung teks tampil; reset ke Semua — semua entri kembali.
- [ ] Bersihkan — log kosong (buffer + file); tutup paksa + buka lagi — log lama TIDAK kembali (file ikut terhapus).
- [ ] Salin/Bagikan/Simpan tetap bekerja dengan log yang terfilter (yang disalin adalah teks yang tampil).
- [ ] Regresi: sentuhan (sakelar nyala -> event sentuhan muncul), widget, performa — semua seperti sebelumnya.

## Tugas Aktif Selanjutnya (Next Actions)
1. Jalankan smoke test v1.1.3 di kedua HP setelah instal APK dari GitHub Release — checklist per bagian ada di "v1.1.3" di atas (Bagian 1/5 palet, Bagian 2/5 ikon bertema, Bagian 3/5 kaca real, Bagian 4/5 delay drawer, Bagian 5/5 UI/UX fresh): rona lime di kaca + tombol, glyph tanpa kotak, refraksi terlihat di Pixel, drawer terbuka dengan ikon penuh, tipografi/spacing baru, tema terang terbaca.
2. Smoke test updater di HP: buka Settings > Pembaruan > Periksa update (harus menemukan v1.1.3 saat terpasang v1.1.2), unduh (progres tampil), instal (izin sumber tak dikenal bila belum aktif), verifikasi versi terpasang berubah. Cek berkala 24 jam + notifikasi tidak bisa diuji cepat tanpa menunggu — verifikasi lewat log WorkManager bila perlu.
3. Jalankan `python3 ~/workspace/custom-skills/android-compose-builder/scripts/verify_kotlin_syntax.py .` sebelum push apa pun.
4. Smoke test v1.1.4 di kedua HP setelah instal APK dari GitHub Release — checklist per bagian ada di "v1.1.4" di atas (Bagian 1/3 solid + sakelar kaca/hemat hilang, Bagian 2/3 plate ikon opak + border lime, Bagian 3/3 animasi drawer naik/turun): semua permukaan solid, tidak ada blur; animasi drawer naik saat buka, turun saat tutup; updater v1.1.3 → v1.1.4.
