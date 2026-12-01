# Product Requirement Document (PRD) — Slauncher

## 1. Identitas Aplikasi
- **Nama Aplikasi:** Slauncher
- **Package Name:** com.arbdevai.slauncher
- **Repo:** arbdevai/slauncher (lokal: ~/workspace/repos/arbdevai/slauncher)
- **Min SDK / Target SDK / Compile SDK:** 30 (Android 11) / 36 (Android 16) / 36
- **Arsitektur:** Single-Activity, Clean Architecture (Data -> Domain -> UI), Jetpack Compose Material 3 Expressive sebagai base.
- **Build:** GitHub Actions saja, dilarang build Gradle lokal (aturan android-compose-builder). Commit rilis diawali `Release vX.Y.Z`.

## 2. Keputusan Terkunci (2026-12-01)
- **Stack UI:** Native Kotlin + Jetpack Compose. Bukan Flutter / React Native / KMP untuk UI launcher.
- **Native layer:** Kotlin dulu. Rust (NDK/UniFFI) hanya opsional nanti kalau profiling menunjukkan bottleneck (misal fuzzy search, indexing). Go ditolak untuk launcher UI (gomobile ditinggalkan, tidak ada akses Compose/LauncherApps/AppWidgetHost).
- **Liquid Glass:** Bukan blur + alpha. Definisi benar: refraksi geometris real-time dari gambar di belakang kaca via shader AGSL. Engine v1: Kyant0 AndroidLiquidGlass / Backdrop `2.0.0-alpha03` (`io.github.kyant0:backdrop:2.0.0-alpha03`) sebagai engine, dibungkus design system sendiri (token GlassDock, GlassSheet, GlassSearchBar, GlassFolder). Material 3 Expressive hanya base frosted glass, bukan refraksi. CATATAN: Backdrop 2.0.0/2.0.1 butuh compileSdk 37 (minCompileSdk=37) dan tidak bisa dipakai dengan AGP 8.13 / compileSdk 36 — 2.0.0-alpha03 adalah 2.x terbaru dengan minCompileSdk=36 (terverifikasi dari aar-metadata.properties). **DICABUT v1.1.4 (keputusan user 2026-12-01 19:48 WIB): Liquid Glass dihapus total, permukaan solid — lihat bagian 12.**
- **Pengecualian aturan skill:** Aturan android-compose-builder yang melarang glassmorphism untuk kartu status/alert TIDAK berlaku untuk material kaca ini — kaca adalah produk inti Slauncher, bukan dekorasi.
- **Ikon — Glass squircle seragam (terkunci 2026-12-01):** Satu `IconEngine` untuk semua ikon, tidak ada jalur yang menampilkan ikon mentah dari PackageManager di UI. AdaptiveIcon di-render ulang ke satu bentuk squircle, padding dan ukuran sama, isi ikon 68-70% dari plate. Ikon legacy ditaruh di plate netral yang sama. Icon pack hanya 1 aktif global, fallback ke hasil normalisasi (bukan tema lain). Hasil di-cache ke disk.
- **Performa:** Kaca hanya di permukaan mengambang (dock, search bar, sheet, folder, context menu), bukan di tiap row drawer. Mode hemat otomatis di HP low-end: matikan refraksi, sisakan blur statis / solid. HP test: Pixel 9 Pro XL (Android 14) sebagai utama, Redmi 9C (LineageOS 21 / Android 14, Helio G35, RAM 4 GB) sebagai test low-end. **v1.1.4: tidak berlaku lagi — semua permukaan selalu solid di semua HP, pengaturan "Liquid Glass" dan "Mode hemat" dihapus (lihat bagian 12).**

## 3. Fallback Liquid Glass per SDK
- **API 30-31 (Android 11-12):** Frosted / solid, tanpa refraksi penuh. RenderEffect blur baru tersedia API 31.
- **API 32:** Blur, refraksi terbatas.
- **API 33+ (Android 13+):** Full AGSL refraction.
- **API 34 (HP user):** Full glass.
- **v1.1.4: seluruh bagian ini TIDAK BERLAKU lagi** — tidak ada lagi fallback per SDK, semua permukaan solid di semua API (lihat bagian 12).

## 4. MVP Inti (Fase 1 — disetujui 2026-12-01)
- [ ] Home: grid app, dock glass, wallpaper, cold start cepat
- [ ] App drawer: daftar app via LauncherApps, search, loading skeleton (bukan spinner fullscreen)
- [ ] Search: cari app + shortcut, fuzzy
- [ ] Widget host: AppWidgetHost, tambah / hapus / resize widget dasar
- [ ] IconEngine: normalisasi squircle + cache disk
- [ ] Settings dasar: grid, DataStore
- [x] In-app updater (pola skill: streaming .part, verifikasi APK) — selesai 2026-12-01, lihat docs/STATE.md bagian "In-App Updater".

## 5. Fase Berikutnya (bukan MVP)
- Fase 2: Sistem kaca penuh + fallback performa + token glass
- Fase 3: Folder, gesture, hide app, icon pack picker, backup setting
- Fase 4: Macrobenchmark, baseline profile, jank test Pixel vs Redmi 9C

## 6. Kebutuhan Teknis
- **System API:** LauncherApps, PackageManager, ShortcutManager, AppWidgetHost, Drag & Drop.
- **Permission:** QUERY_ALL_PACKAGES (wajib deklarasi Play Store saat rilis), POST_NOTIFICATIONS, REQUEST_INSTALL_PACKAGES (updater).
- **Storage:** DataStore (setting), Room (folder / hidden apps / statistik — ditambahkan saat Fase 3).
- **Image:** Coil + disk cache khusus ikon.
- **DI:** Hilt (diputuskan untuk project besar; ditambahkan saat Fase 1 membutuhkan).
- **Bahasa:** Kotlin 2.2, Compose BOM 2025.09.00, AGP 8.13.0.

## 7. Batasan & Desain Sistem
- Ikuti android-compose-builder: nol dummy data, skeleton shimmer saat loading, nol emoji dekoratif di UI/microcopy/commit, ikon vektor Material, warna netral true neutral/OLED (bukan navy #0F172A dkk), Scaffold + contentWindowInsets + imePadding.
- Launcher harus tetap responsif 60/120fps; jank di scroll drawer adalah bug P0.
- Jangan loncat fitur: tuntaskan satu vertical slice (data -> ViewModel/StateFlow -> Compose Screen) sebelum pindah.

## 8. v1.1.0 — Renovasi UI/UX (2026-12-01, mode otonom)
- **Versi:** 1.1.0 (versionCode 10100). R8 tetap mati.
- **Home baru:** hanya aplikasi favorit + folder + widget + dock; semua aplikasi pindah ke drawer. Favorit dikelola dari long-press; default 4 aplikasi dock (telepon/pesan/browser/kamera).
- **Drawer 5x5:** grid 5 kolom, scroll vertikal, search bar kaca dengan filter live (FuzzySearch), wallpaper di belakang grid.
- **Wallpaper:** WallpaperRepository (sistem/bawaan/gambar sendiri, tanpa izin SET_WALLPAPER); perbaikan loading wallpaper sistem (ukuran layar eksplisit + jalur cadangan getWallpaperFile); luminance wallpaper menyesuaikan alpha kaca + scrim.
- **Gesture Recent:** swipe up + tahan di Home membuka overview sistem via AccessibilityService (GLOBAL_ACTION_RECENTS, opt-in, default mati); Quickstep asli tidak bisa dipakai aplikasi biasa (butuh privileged). Hanya relevan untuk navigasi 3 tombol — di mode gesture sistem, SystemUI yang menangani.
- **Ikon kaca:** plate translusen + sheen + border (alpha 0.55/0.30/0.20; frosted low-RAM 0.88/0.38/0.14); cache ikon berversi v2 (bitmap plate solid lama tidak terpakai lagi). Refraksi geometris live per ikon tidak mungkin (bitmap pre-render) — translusensi + sheen yang dicapai.
- **Liquid Glass di-tune ulang:** dock 20/10 blur 16, search 16/8 blur 12, sheet 28/14 blur 16, folder 20/10 blur 16, tint gelap 0.35; Highlight + Shadow eksplisit dari Backdrop; overlay gradien + sheen di mode solid. Nilai tetap butuh cek visual di HP.
- **Animasi vertikal:** drawer naik dari bawah, kembali turun; tidak ada lagi slide horizontal.
- **Ghost touch:** penjaga di HomeGestureScrollConnection — hanya drag yang dihitung menuju ambang (fling diabaikan), pending di-reset tiap gesture, satu navigasi per gesture; logger sentuhan sementara (TouchLogger, default mati, Settings > Diagnosis sentuhan) untuk diagnosis on-device, WAJIB dihapus setelah diagnosis selesai (lihat STATE.md Wave 4).

## 9. v1.1.1 — Hotfix + gaya referensi Liquid Glass (2026-12-01, mode otonom)
- **Versi:** 1.1.1 (versionCode 10101). R8 tetap mati.
- **Perbaikan hotfix (feedback screenshot v1.1.0):** drawer kosong + panel Home raksasa — akar: overlay sheen mode SOLID di `GlassSurface` memakai `fillMaxSize()` di dalam `Box` ukuran-konten (panel membengkak setinggi sisa layar, grid `weight(1f)` dapat sisa 0; hanya di HP low-RAM mode SOLID); perbaikan kanonis `matchParentSize()` + workaround call-site `.height(IntrinsicSize.Min)` di `GlassSearchBar`/`DockBar`. Judul "Semua aplikasi" tak terbaca di wallpaper terang — adaptasi luminance rata-rata tidak cukup (langit terang di strip atas); perbaikan: bayangan teks lokal (judul, empty state, label ikon) + tint eksplisit ikon gear drawer.
- **Layar Diagnostik/Log (baru):** Settings → Diagnostik → "Buka log" (route `diagnostics`, selalu terlihat). `AppLogger` in-app (ring buffer 500, tag `SlauncherApp`, selalu aktif) + cermin event TouchLogger. Tombol Salin (clipboard + Snackbar), Bagikan (`ACTION_SEND`), Simpan (.txt via SAF), Bersihkan, Muat ulang tiap 2 detik. Bukan logcat sistem (aplikasi biasa tidak bisa membaca logcat tanpa READ_LOGS) — batas ini ditulis di layar. TouchLogger dipertahankan sebagai fitur produk (rencana hapus Wave 4 DIBATALKAN atas permintaan user).
- **Gaya referensi "Liquid Glass Foundations":** blur 24 (dock/sheet), highlight 12% (sheen solid 0.12), radius token 20/24, tint langit/teal α ≤0.08. Haze Glass 2.0.0-alpha04 GUGUR (minCompileSdk 37 vs compileSdk 36 proyek + tuntutan Kotlin 2.4.10/CMP 1.11.1) — jalur tune Backdrop; evaluasi ulang pasca-rilis bila proyek naik ke compileSdk 37 + Kotlin 2.4 (versi stabil 2.1.0). Batasan jujur: referensi adalah mockup — yang dibiaskan kaca adalah wallpaper user, hasil warna-warni tergantung wallpaper, bukan pixel-identical.
- **Ikon:** plate kaca di-tune (α 0.48, sheen 0.12, border 0.32; frosted sheen 0.12); cache ikon v4 (`CACHE_KEY_VERSION` 3→4) supaya bitmap lama tidak kena-hit.
- **Fallback low-end dipertahankan:** Redmi 9C solid/frosted (alpha 0.92 + border gradien + sheen 0.12 + bayangan 16 dp + tint overlay), compileSdk 36.

## 10. v1.1.2 — Hotfix per bagian (2026-12-01, mode otonom)
- **Versi:** 1.1.2 (versionCode 10102). R8 tetap mati. Dikerjakan per bagian atas permintaan user (tiap bagian commit + push + CI sendiri supaya hasil terlihat bertahap): 1/4 performa, 2/4 ikon + label, 3/4 Settings UI/UX, 4/4 widget, + redo log.
- **Performa:** race loadApps 2x dihilangkan (AtomicBoolean loadInProgress + reloadRequested), IPC versionCode jadi 1 batch getInstalledPackages, bitmap wallpaper bawaan 1xH, luminance sampling ber-stride, log performa (sumber "performa") di layar Diagnostik.
- **Ikon + label:** isi ikon kini di-mask ke squircle yang sama dengan plate (saveLayer + PorterDuff DST_IN) — background AdaptiveIcon persegi (putih/hijau/teal) tidak lagi tampil sebagai kotak; background dipertahankan (glyph gelap butuh background-nya), yang diseragamkan bentuknya. Cache ikon v4. Label drawer 2 baris + rata tengah (nama folder dan baris search diselaraskan).
- **Settings UI/UX:** 4 grup (Tampilan, Aplikasi, Sistem, Diagnostik & Pembaruan), kartu surfaceContainerHigh sudut 16dp, hierarki tipografi titleMedium → titleSmall → bodyLarge → bodySmall, divider antar sub-bagian, spacing konsisten. Hanya presentasi — semua fungsi dipertahankan.
- **Widget (dukungan sungguhan):** pemilih provider DALAM aplikasi (daftar dari getInstalledProviders, alfabetis) sebagai jalur utama — ACTION_APPWIDGET_PICK tidak dipakai lagi (gagal diam-diam di LineageOS karena tidak ada activity picker). Flow bind benar (alokasi id → bindAppWidgetIdIfAllowed → ACTION_APPWIDGET_BIND → konfigurasi bila ada → placement disimpan hanya setelah RESULT_OK); BIND_APPWIDGET tidak dideklarasikan. Umpan balik Snackbar selalu ada. Tinggi wadah = WidgetSize (120/200/320 dp, sama dengan opsi updateAppWidgetOptions); ukuran awal dari info.minHeight provider. Placement yatim dibersihkan otomatis.
- **Log (redo dari nol):** AppLogger mencatat lifecycle + versi, perubahan settings, cek/unduh/instal update (hasil + error), gagal muat wallpaper, navigasi penting — level INFO/PERINGATAN/ERROR. Persist ke file berputar filesDir/logs/ (log-0/1/2.txt, rotasi 256 KB, total maks ~768 KB) supaya log bertahan setelah restart. Layar Diagnostik: kolom cari teks + chip filter sumber/level yang benar-benar memfilter. Bukan logcat sistem — batas ini ditulis di layar.
- **Batasan jujur:** semua nilai baru belum dicek visual di HP (ikon squircle, Settings 4 grup, dialog widget, filter log) — smoke test per bagian di STATE.md. Pemilih widget menampilkan ikon + nama, bukan pratinjau besar seperti picker sistem; belum ada drag-and-drop urutan widget.

## 11. v1.1.3 — Arah desain baru: OLED hitam + volt lime (2026-12-01, mode otonom)
- **Versi:** 1.1.3 (versionCode 10103). R8 tetap mati. Dikerjakan per bagian atas permintaan user (tiap bagian commit + push + CI sendiri): 1/5 palet, 2/5 ikon bertema, 3/5 kaca real, 4/5 delay drawer, 5/5 UI/UX fresh.
- **Palet baru (keputusan user 2026-12-01 17:35 WIB, "ya gw mau ini"):** OLED hitam + volt lime #C6F135 — house style arbdevai (DrxTool + Slauncher). MENGGANTIKAN token kaca netral lama (tint langit #9FC4FF / teal #8FE3D4). Aturan skill "true-neutral colors" dikesampingkan atas keputusan eksplisit user. Primary gelap = lime, onPrimary hitam; secondaryContainer = lime solid + teks hitam; surface gelap true neutral (#000000/#0E0E0E/#1E1E1E). Tema terang: primary = DarkLime #5C7000 (kontras ~5,5:1; lime terang di atas putih hanya ~1,6:1); tombol berisi tetap lime + teks hitam.
- **Ikon bertema:** foreground AdaptiveIcon saja (background kotak dibuang); legacy/icon pack: chroma-key sudut konservatif (keempat sudut opak + warna cocok → piksel dekat background transparan + feather), fallback mask squircle v1.1.2 bila tidak memenuhi syarat. Glyph gelap (luminance < 0,40) mendapat backing squircle terang #F5F5F5 alpha 0,92. Sheen/border plate → lime (PLATE_ACCENT_COLOR). Glyph launcher → lime. Cache ikon v5.
- **Kaca real:** diagnosis — plumbing refraksi sudah benar, nilainya yang membunuh efek (blur 24 dp sebelum lens, lens rasio 0.5, vibrancy + chromaticAberration tidak pernah hidup, tint/fallback menutupi refraksi, highlight redup). Nilai baru: blur refraksi 8 dp, lens dock 28/24, search 24/20, sheet 40/32, folder 24/20 + vibrancy() + chromaticAberration, fallback gelap 0.22 / terang 0.55, highlight lime 0.60 lebar 1.5 dp, border refraksi 0.25. SOLID (Redmi 9C): refraksi tetap tidak ada; edge light lime 0.55/0.14/0.30, sheen 0.22, bayangan 24 dp. Semua nilai baru belum dicek visual di HP.
- **Delay drawer:** akar utama — `invalidateAll()` menghapus SEMUA file PNG cache disk di setiap cold start (lewat penerapan icon pack tersimpan), jadi buka drawer pertama selalu render ulang ~25 ikon sekaligus. Perbaikan: `setIconPack` no-op bila pack sama, `invalidateAll()` tidak lagi menghapus cache disk (hanya generation + memori), pemanasan cache ikon sekali per proses (jeda 1 detik, berurutan, ukuran 56dp), DrawerViewModel menunggu daftar pertama tak-kosong (timeout 10 detik) — tidak ada lagi kilas "Tidak ada aplikasi". Log performa baru: `pemanasan ikon selesai: N ikon dalam X ms (M >25 ms)`.
- **UI/UX fresh:** tipografi berani (headlineSmall + titleLarge Bold, titleMedium/titleSmall/labelLarge SemiBold — SlauncherTypography), spacing 20/12 (dari 16/8), radius selaras token kaca (tombol "Tambah widget" pill → 20dp, tinggi 52dp), seksi "Favorit" berpenanda titik lime, bar lime 40x4dp di bawah judul drawer, label grid 13sp Medium, empty state berjenjang (ikon + judul + hint). Hanya presentasi — nol perubahan fungsi.
- **Batasan jujur:** semua nilai baru belum dicek visual di HP — smoke test per bagian di STATE.md.

## 12. v1.1.4 — Cabut Liquid Glass, permukaan solid (2026-12-01, mode otonom)
- **Keputusan user 2026-12-01 19:48 WIB:** hapus SEMUA efek blur + liquid glass, ganti permukaan solid (OLED hitam + volt lime #C6F135, seperti gambar DrxTool); animasi drawer: buka bawah→atas, tutup atas→bawah. Dikerjakan per bagian (tiap bagian commit + push + CI sendiri).
- **Bagian 1/3 — hapus blur + liquid glass (bagian ini):** dependensi Kyant0 Backdrop dihapus (`io.github.kyant0:backdrop` dari `app/build.gradle.kts` + `gradle/libs.versions.toml`); `Glass.kt` ditulis ulang jadi permukaan solid (warna opak `surfaceContainerHigh` + tint lime tipis + border edge light lime + bayangan Compose 24 dp; tanpa `drawBackdrop`/`layerBackdrop`/`lens`/`blur`/`vibrancy`/`chromaticAberration`/shader AGSL, tanpa backdrop capture saat runtime); `GlassMode`/`resolveGlassMode`/`rememberGlassMode`/`LocalGlassMode`/`LocalGlassBackdrop` dihapus (tersisa `GlassCapabilities.isLowRamDevice` untuk plate ikon frosted); sakelar "Liquid Glass" dan "Mode hemat" di Settings dicabut beserta field DataStore + backup-nya (backup lama tetap bisa di-restore, `ignoreUnknownKeys = true`). R8 tetap mati. Nama token (`GlassDock`, `GlassSearchBar`, `GlassSheet`, `GlassFolder`) dipertahankan supaya call site tidak berubah.
- **Dipertahankan:** ikon bertema v1.1.3 (glyph tanpa background kotak, plate translusen — bitmap pre-render, bukan efek Backdrop), `WallpaperBackground` (gambar wallpaper user + scrim 0.22 di wallpaper terang), palet lime + DarkLime #5C7000 tema terang.
- **Bagian 3/3 — animasi drawer vertikal:** sudah mendarat di commit e3de2a11 (`SlauncherNav.kt` saja). Bagian 2/3 dikerjakan worker lain.
- **Batasan jujur:** permukaan solid belum dicek visual di HP — smoke test Bagian 1/3 di STATE.md.
- **Rilis v1.1.4:** versionCode 10104 / versionName "1.1.4". Bagian 2/3 audit solid (plate ikon alpha 1.0 + border lime 0.90, cache ikon v5 → v6, workaround `IntrinsicSize.Min` dibersihkan, KDoc menyesatkan dibetulkan); Bagian 3/3 animasi drawer (`exitTransition` ke bawah di semua jalur keluar). Hasil rilis (commit Release + CI run + ukuran/SHA APK) dicatat di STATE.md "Rilis v1.1.4".
