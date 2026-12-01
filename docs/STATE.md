# Project State & Session Memory — Slauncher

## Status Saat Ini
- **Fase Aktif:** Fase 1 + Fase 2 + Fase 3 + Fase 4 SELESAI dan sudah push (CI hijau, run 46584850341). In-app updater SELESAI, push commit a099fafd, CI hijau run 46586105090. Rilis v1.0.0 TERBIT 2026-12-01: commit `Release v1.0.0` 96449931, CI hijau run 46587270869, GitHub Release v1.0.0 live dengan 5 APK. Berikutnya: smoke test di kedua HP setelah instal APK dari GitHub Release.
- **v1.1.0 — renovasi UI/UX (mode otonom, 2026-12-01):** Wave 1 gesture recent selesai (lihat "Gesture Recent / Quickstep" di bawah); Wave 2 wallpaper + Home baru + drawer 5x5 + animasi vertikal, Wave 3 ikon kaca + tuning Liquid Glass, Wave 4 diagnosis ghost touch, lalu rilis v1.1.0 (versionCode 10100). R8 TETAP MATI di v1.1.0.
- **Status CI Wave 1:** push pertama commit 7f5cf1f8 (run 46597938406) FAILED di `:app:compileReleaseKotlin` — import `awaitPointerEvent`/`awaitPointerEventScope` tidak bisa di-resolve (lihat Pola Kegagalan CI). Perbaikan: hapus kedua import (keduanya fungsi member, dipanggil dari receiver scope); rule validator baru menangkap pola ini. Push perbaikan commit d9cab893, CI hijau run 46599004705.
- **Status Wave 2 (v1.1.0):** wallpaper + Home favorit + drawer 5x5 + animasi vertikal selesai (lihat "Wave 2" di bawah). Push pertama commit 2a31639a (run 46600718028) FAILED di `:app:compileReleaseKotlin` — import `dagger.hilt.EntryPointAccessors` salah package + `toBitmap` dipanggil sebagai fungsi biasa (lihat Pola Kegagalan CI). Perbaikan sudah diterapkan; push perbaikan menyusul.
- **Kesenjangan yang diketahui:** tidak ada kesenjangan terbuka untuk v1.0.0. Updater in-app yang sebelumnya tercatat di sini sudah diimplementasikan (lihat "In-App Updater").
- **Versi Terakhir:** v1.0.0 (versionCode: 10000)
- **Status CI Terakhir:** Run 46587270869 (commit 96449931, Release v1.0.0) SUCCESS — semua step hijau termasuk "Publish tagged release".
- **Repo GitHub:** https://github.com/arbdevai/slauncher (public, main, head 964499312e7816667175df6f023390372ff6d26a).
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
- **Nilai lens/alpha kaca belum dicek visual di HP (Fase 2)** — refractionHeight/Amount dan alpha fallback 0.45/0.92 dipilih dari semantik shader (satuan px) dan perlu dicek di Pixel 9 Pro XL (refraksi) serta Redmi 9C (mode solid).
- **Gesture Home memakai sisa scroll, bukan drag mentah (Fase 3)** — NestedScrollConnection.onPostScroll/onPostFling hanya bereaksi pada sisa scroll/fling yang tidak termakan grid (ambang 72dp / 1000 px/dtk), jadi scroll grid dan long-press tidak terganggu. Double-tap dipasang di Box terluar Home lewat detectTapGestures: tap pada item aplikasi dikonsumsi combinedClickable sehingga tidak memicu kunci layar; hanya area kosong yang sampai ke handler.

## Pola Kegagalan CI (CI Failure Patterns)
Pola-pola berikut SUDAH menjadi rule deterministik di `verify_kotlin_syntax.py` (di-upgrade 2026-12-01) — validator menangkapnya sebelum push, jadi tidak ditulis panjang lagi di sini: hex Int overflow pada `: Int =`, import `ShortcutQuery` yang salah, siklus Dagger `@Provides` (provider mengambil tipe yang sama), Compose `Path` di `android.graphics.Canvas` (pakai `createAndroidSquirclePath()`), Hilt vs Kotlin metadata (Hilt 2.52 maks metadata 2.1.0 vs Kotlin 2.2.20 -> Hilt 2.53.1), Backdrop vs compileSdk (2.0.0+ butuh compileSdk 37, pin 2.0.0-alpha03), dan false positive KDoc di cross-reference check.
- **Import fungsi member sebagai top-level (validator tidak menangkap)** — Run 46597938406 (commit 7f5cf1f8, Wave 1 v1.1.0) gagal di `:app:compileReleaseKotlin`: `HomeScreen.kt:41:42 Unresolved reference 'awaitPointerEvent'` + `42:42 'awaitPointerEventScope'`. Penyebab: keduanya BUKAN fungsi top-level — `awaitPointerEvent` adalah member dari interface `AwaitPointerEventScope` dan `awaitPointerEventScope` adalah member dari interface `PointerInputScope` (terverifikasi dari `compose/ui/ui/api/current.txt` di AOSP); keduanya dipanggil langsung dari receiver scope di dalam `pointerInput { }`, tanpa import. Perbaikan: hapus kedua baris import. Pola ini sudah jadi rule deterministik di `verify_kotlin_syntax.py` (`KNOWN_BAD_IMPORTS`) — validator sekarang menangkapnya sebelum push.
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

## Tugas Aktif Selanjutnya (Next Actions)
1. Jalankan smoke test checklist Fase 4 di atas di kedua HP setelah instal APK dari GitHub Release (termasuk cek visual kaca Pixel 9 Pro XL + Redmi 9C).
3. Smoke test updater di HP (setelah ada rilis v1.0.1 di GitHub): buka Settings > Pembaruan > Periksa update (harus menemukan v1.0.1), unduh (progres tampil), instal (izin sumber tak dikenal bila belum aktif), verifikasi versi terpasang berubah. Cek berkala 24 jam + notifikasi tidak bisa diuji cepat tanpa menunggu — verifikasi lewat log WorkManager bila perlu.
4. Jalankan `python3 ~/workspace/custom-skills/android-compose-builder/scripts/verify_kotlin_syntax.py .` sebelum push apa pun.
