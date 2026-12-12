# SLauncher

Launcher independen berbasis AOSP Launcher3, fondasi ekosistem UI sendiri.
Package: `com.arbdevai.slauncher`.

## Provenance

- Donor: AOSP `platform/packages/apps/Launcher3`, tag `android-14.0.0_r75`,
  commit `fb0952266e40939d6ef73604c1906c5317bee66c` (android.googlesource.com).
  Snapshot bersih ada di branch `upstream/aosp-android-14`.
  Implementasi Compose lama ada di branch `archive/compose-v1`.
- Library vendoring dari AOSP tag yang sama:
  - `vendor/iconloaderlib`, `vendor/animationlib` dari
    `platform/frameworks/libs/systemui` r75,
    commit `206da9e7aaef30a5474c8e672a555853406ec474`.
  - `vendor/plugin_core` dari `platform/frameworks/base`
    (`packages/SystemUI/plugin_core`) r75,
    commit `e0bc3c7701a52f8c9bdf67adb7353312c48e5aff`.
- Lisensi: Apache License 2.0. Notice copyright per file dipertahankan.
  Lawnchair hanya referensi teknis, bukan donor/dependency; tidak ada kodenya di sini.

## Scope fase 1 (baseline 0.1.0)

Standalone launcher **tanpa Quickstep**: home, app drawer, folder, widget host,
drag-and-drop, long-press, shortcut, preferensi bawaan Launcher3.
Recents/gesture tetap milik ROM. Quickstep SDK 34 adalah fase 2.

Yang ditulis sendiri (plumbing):
- `build.gradle`/`settings.gradle` modern (compileSdk 34, minSdk 30, targetSdk 34).
- `src_flags/` — kelas `Flags` di-generate dari definisi aconfig donor
  (semua default nonaktif, sama seperti upstream) + stub flag wm/window/appwidget
  dan konstanta `SysUiStatsLog`.
- `AndroidManifest.xml` — gabungan manifest donor; permission privileged
  (`BIND_APPWIDGET`, `READ_DEVICE_CONFIG`, `ROTATE/WAKEUP_SURFACE_FLINGER`,
  `SET_WALLPAPER_HINTS`) dibuang. Binding widget memakai alur persetujuan
  pengguna standar untuk aplikasi biasa.

## Build

GitHub Actions: `./gradlew assembleDebug` (JDK 17), artifact
`SLauncher-v0.1.0-baseline-debug.apk`.

## Format cadangan layout (v0.3.0)

File JSON, dibuat/dibaca dari Pengaturan SLauncher → Cadangan layout
(Storage Access Framework, user memilih lokasi file).

```json
{
  "format": "slauncher-layout",
  "version": 1,
  "exportedAt": 1734000000000,
  "grid":  { "name": "5_by_5", "rows": 5, "cols": 5 },
  "prefs": { "iconPack": "", "themedIcons": false, "twoLineLabels": false,
             "addIconToHome": true, "allowRotation": false },
  "screens": [1, 2],
  "items": [ { "_id": 1, "title": "...", "intent": "...", "itemType": 0,
               "container": -100, "screen": 1, "cellX": 0, "cellY": 0,
               "spanX": 1, "spanY": 1, "profileId": 0, "rank": 0 } ]
}
```

- `items` adalah baris tabel `favorites` donor (home/dock/folder/widget)
  tanpa blob ikon dan tanpa `appWidgetId` (tidak portabel antar-install).
- Widget hanya menyimpan `appWidgetProvider`; saat import dipasang ulang
  lewat jalur restore donor (alokasi id baru + bind; bila perlu persetujuan
  user, widget menampilkan UI ketuk-untuk-menyiapkan).
- Import memvalidasi `format` + `version`, mencadangkan layout sekarang ke
  `filesDir/last-layout-backup.json`, lalu mengganti isi tabel dalam satu
  transaksi dan me-reload model.
