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

## Gaya ikon bawaan (v0.4.0)

Icon pack bawaan di dalam SLauncher (Pengaturan → Grid & paket ikon),
bukan APK terpisah, jadi mencakup **semua** aplikasi. Satu sumber aktif:
memilih gaya bawaan mengosongkan paket ikon eksternal dan sebaliknya;
"Bawaan" kembali ke ikon asli. Bentuk ikon tetap dari mask sistem
(Wallpaper & gaya), tidak ada picker bentuk kedua.

- **S Fresh** (gaya utama): ikon asli tetap berwarna dan dikenali,
  dipoles terukur — saturasi ×1.18, kontras ×1.06, brightness +5/255 —
  di atas tile bersih konsisten (warna tile diambil dari tepi ikon itu
  sendiri lalu ditenangkan, ikon transparan/legacy dapat tile terang
  `#F7F8FA`), dengan padding seragam di dalam mask sistem. Faktor
  sengaja ringan supaya warna brand tidak neon.
- **S Volt**: tile gelap `#101214`, glyph lime `#C6F135`.
- **S Mono**: tile terang `#F2F2F2`, glyph hitam `#141619`.
- **S Warna**: tile warna dominan aplikasi, glyph putih (hitam bila tile
  terang).

Glyph Volt/Mono/Warna diambil dari layer monochrome aplikasi
(`AdaptiveIconDrawable.getMonochrome`, jalur themed-icon donor). Aplikasi
tanpa layer monochrome memakai glyph alpha yang digenerate dari ikon
aslinya (luminansi, contrast-stretch, flip bila latar ikon terang) —
prinsip yang sama dengan `MonochromeIconFactory` donor. Hasilnya
`AdaptiveIconDrawable` tanpa layer monochrome, jadi warna ikon bertema
sistem tidak menimpa gaya terpilih. Bitmap hasil render di-cache
IconCache donor; id gaya masuk `getSystemIconState()` sehingga ganti
gaya menginvalidasi cache dan me-reload model.

Menambah gaya: tambah id + warna di
`src/com/arbdevai/slauncher/theme/BuiltinIconStyles.java` (`build()`)
dan satu baris `StyleRow` di `SLauncherSettingsActivity.kt`; pratinjau
di setting dirender dari aplikasi nyata lewat mesin yang sama.

### Masking icon pack eksternal (v0.5.11)

Paket ikon eksternal (appfilter `res/xml/appfilter`, fallback
`assets/appfilter.xml`) sekarang mendukung masking standar
ADW/Nova: `<iconback img>`, `<iconmask img>`, `<iconupon img>` dan
`<scale factor>`. Aplikasi yang tidak terpetakan pack dirender
sebagai ikon aslinya diskala `factor` di atas tile `iconback`,
dipotong `iconmask`, dengan `iconupon` di lapisan teratas — jadi
aplikasi langka tetap seragam bentuknya dengan gaya pack, bukan
loncat ke bentuk sistem. Pack dengan beberapa `iconback`
(tag berulang atau atribut `img1..imgN`) didukung; tile dipilih
deterministik dari hash nama package, aplikasi yang sama selalu
dapat tile yang sama.

Tile pack (terpetakan maupun hasil masking) adalah ikon final:
tidak dibungkus tile adaptive putih, tidak dikecilkan faktor ikon
legacy, dan tidak dipotong mask bentuk sistem — hanya normalisasi
area terlihat yang sama seperti ikon adaptive. Masking hanya untuk
aplikasi tak terpetakan, dan polesan gaya dinamis S Fresh tidak
pernah bertumpuk di atas ikon pack/masking. Drawable pack berupa
VectorDrawable XML didukung (dirender ulang tajam di ukuran target;
bayangan panjang harus berupa bentuk, VectorDrawable tidak punya
filter blur). Pack tanpa
`iconback`/`iconmask` berperilaku seperti sebelumnya (aplikasi tak
terpetakan jatuh ke ikon bawaan bentuk/tema sistem), dan masking
yang gagal render (drawable hilang/rusak) juga jatuh aman ke ikon
bawaan. Hasil masking berupa bitmap biasa tanpa layer monochrome,
jadi warna ikon bertema sistem tidak menimpanya. Bitmap di-cache
dengan kunci pack + komponen (plus dpi dan waktu update aplikasi),
dan nama pack masuk `getSystemIconState()`, jadi ganti pack tidak
menampilkan sisa masking pack lama.

### Update pack terpilih (v0.5.12)

Memperbarui APK pack yang sedang terpilih (nama package sama, versi
baru) sekarang langsung berlaku tanpa ganti-ganti pack: stamp pack
(`longVersionCode` + waktu update terakhir) ikut kunci muat ulang
`IconPackManager` dan `getSystemIconState()`, dan perubahan package
pack terpilih memicu clear cache ikon + reload model yang sama
seperti ganti pack. Sebelumnya ikon aplikasi lain tetap memakai
bitmap pack versi lama sampai pack diganti manual atau launcher
dimulai ulang. Query stamp di-throttle 1 detik agar muat ikon massal
tidak membanjiri PackageManager; callback perubahan package
membatalkan throttle itu. Pack yang terhapus/gagal di-query jatuh
aman ke ikon bawaan seperti sebelumnya.

Fase berikut: APK icon pack terpisah (S Fresh Pack) yang
drawable-nya memakai arah squircle gradasi jenuh + glyph putih
tebal untuk aplikasi populer, dipetakan lewat `appfilter.xml`
beserta `iconback`/`iconmask`/`scale` sejak v1 — pengguna launcher
lain bisa ikut memakainya.

## Widget Ringkasan (v0.5.2)

Widget bawaan **SLauncher Ringkasan**: jam besar, tanggal bahasa
Indonesia, baterai + status mengisi, dan cuaca saat ini (suhu,
kondisi, kota). Tambah lewat tekan lama home → Widget → SLauncher
Ringkasan; ukuran target 4×2, bisa di-resize horizontal+vertikal
mulai 2×1. Ikon cuaca mengikuti kondisi, nama tempat dipendekkan
(Kecamatan/Kabupaten dibuang). Ketuk widget membuka aplikasi Jam;
bila izin lokasi belum diberikan, ketukan membuka Pengaturan
SLauncher untuk mengizinkannya.

Empat gaya, dipilih di Pengaturan SLauncher → Tampilan → Widget
Ringkasan dan langsung berlaku ke widget yang sudah terpasang
(pilihan ikut cadangan layout):

- **Bento** (default): empat ubin — jam/tanggal, cuaca, baterai
  cincin persen, suhu hari ini.
- **Klasik**: satu kartu seperti v0.5.1, jam kiri cuaca kanan,
  chip baterai + suhu.
- **Dua Ubin**: ubin jam besar dan ubin cuaca.
- **Strip**: satu baris ramping berisi jam, tanggal, cuaca, baterai.

Semua gaya adaptif terhadap ukuran widget (span kecil memakai
layout ringkas jam + tanggal + cuaca). Warna aksen **mengikuti
wallpaper** lewat dynamic color sistem (Wallpaper & gaya): ubin
cuaca, tanggal, dan cincin/bar baterai diturunkan dari aksen
sistem, digelapkan seperlunya agar teks putih tetap kontras —
tidak ada warna yang dikunci. Aksen dibaca ulang pada refresh
per menit dan saat wallpaper berubah.

Cuaca dari [Open-Meteo](https://open-meteo.com) (gratis, tanpa API
key) berdasarkan lokasi kasar terakhir; izin lokasi diminta di
Pengaturan SLauncher → Tampilan → Widget Ringkasan. Tanpa izin,
widget tetap menampilkan jam/tanggal/baterai. Cuaca di-cache 30
menit; jam memakai TextClock (sistem yang menggambar ulang tiap
menit tanpa membangunkan proses), tanggal/baterai diperbarui alarm
inexact per menit yang boleh di-batch Doze. Tidak ada service
permanen.

## Widget Arus (v0.5.10)

Widget bawaan **SLauncher Arus**, terpisah dari Ringkasan: arus
baterai **mA** dan daya **Watt** realtime. Tambah lewat tekan lama
home → Widget → SLauncher Arus; ukuran target 2×2 dan bisa
di-resize fleksibel horizontal+vertikal: mini 1×1, tegak 1×2,
strip 2×1, penuh 2×2, lebar 3×2/4×2 — tiap ukuran memakai layout
responsif sendiri (cincin + mA selalu terbaca, tidak terpotong). Desain cincin Watt: cincin kiri menunjukkan proporsi
arus terhadap skala penuh **3000 mA** dengan Watt besar dan persen
baterai di tengahnya; kanan status (MENGISI/PENUH/TERHUBUNG/
PEMAKAIAN), arus bertanda (+ mengisi, − pemakaian, ribuan titik),
dan voltase · suhu (desimal koma). Warna aksen mengikuti wallpaper
(sumber yang sama dengan Ringkasan, `ThemePrefs.accentColor`),
tidak ada warna yang dikunci. Ketuk widget membuka pengaturan
baterai sistem. Ikut cadangan layout seperti widget lain (provider
+ span tersimpan; setelah import mungkin perlu persetujuan bind).

Arus dibaca dari sensor `BATTERY_PROPERTY_CURRENT_NOW`; tanda
ditentukan status cas (konvensi tanda sensor beda antar vendor),
Watt = arus × voltase. Bila sensor tidak tersedia atau selalu 0
saat tidak penuh, widget menampilkan "Arus tidak tersedia", bukan
angka palsu.

**Realtime terbaca:** sensor di-polling tiap **500 ms**
(2x/detik) selama layar nyala dan widget terpasang, tanpa
smoothing/perataan — interval 100 ms sebelumnya terbukti terlalu
cepat untuk dibaca mata. Tampilan hanya digambar ulang bila nilai
berubah, dan polling berhenti total saat layar mati lalu langsung
jalan lagi saat layar nyala. Seberapa cepat angka berubah
mengikuti fuel gauge HP; polling 500 ms memastikan perubahan
tampil paling telat 500 ms setelah sensor berubah.

## Folder (v0.5.3)

Folder memakai bahasa permukaan yang sama dengan ubin bento widget
Ringkasan: sudut membulat radius 26, latar gelap semi-transparan
gradasi diagonal, stroke tipis berwarna aksen dinamis mengikuti
wallpaper (sumber yang sama dengan widget, `ThemePrefs.accentColor`).
Ikon di dalam folder sedikit lebih besar dari ikon home dengan
padding sel lebih lega; judul folder tetap bisa diedit, animasi
buka/tutup donor dipertahankan (warna latar di-morph sebagai
gradasi, bukan warna datar). Pratinjau folder tertutup sebesar ikon
aplikasi dengan mini ikon lebih besar dan stroke aksen yang sama.

## Folder selalu terbuka + transparansi folder (v0.5.5, panel besar v0.5.8)

Folder **bawaan** di home selalu tampil terbuka sebagai panel
**besar** seperti folder popup, **tanpa nama folder dan tanpa label
nama aplikasi** — folder yang sama, isi yang sama, posisi yang sama;
seret aplikasi masuk/keluar seperti folder biasa, ketuk ikon
langsung membuka aplikasi, ketuk latar panel membuka popup folder
(rename/edit isi tetap di sana). Ikon anak seukuran ikon di dalam
folder popup (ikon home + 8%, sekitar 60,5dp bila ikon home 56dp)
dengan jarak lega (sel target ikon + 36dp lebar, ikon + 28dp
tinggi; panel 4 aplikasi sekitar 193x177dp).

Ukuran panel **selalu otomatis mengikuti isi** — tidak ada resize
manual (fitur resize panel v0.5.7 dihapus total di v0.5.8; ukuran
pilihan lama di database diabaikan dan panel kembali ke ukuran
otomatis). Reservasi grid mengikuti isi: 2 aplikasi 2x1, 3-4
aplikasi 2x2, 5-6 aplikasi 3x2, 7-9 aplikasi 3x3, 10-12 aplikasi
4x3; penempatan digeser kiri/atas bila perlu agar muat, dan bila
tidak ada ruang bebas folder tetap popup biasa 1x1. Isi bertambah
panel membesar saat itu juga, isi berkurang panel menyusut; tinggal
1 aplikasi folder bubar menjadi ikon aplikasi itu. Drop aplikasi
ke seluruh area panel diterima masuk folder dengan sorotan aksen,
kapasitas panel 12 aplikasi, menambah aplikasi berurutan selalu
diterima sampai batas itu. Tekan lama panel hanya untuk
menyeret/memindah panel (tidak ada handle resize). Folder di dock
tetap popup (dock satu baris). Toggle di Pengaturan → Tampilan →
Folder → "Folder selalu terbuka" (default aktif). Flow widget
folder v0.5.4 sudah dihapus total — satu sistem folder saja.

Transparansi folder diatur di Pengaturan → Tampilan → Folder:
kepekatan latar 40–100% langkah 5% (default 85%), berlaku untuk
panel selalu terbuka, folder popup terbuka, dan pratinjau tertutup;
ikut cadangan layout.

## Pembaruan dalam aplikasi (v0.4.2)

CI menerbitkan satu GitHub Release per versi (tag `vX.Y.Z`, asset
`SLauncher-vX.Y.Z.apk`, idempotent: rilis yang sudah ada hanya
asset-nya yang diganti). Di aplikasi: Pengaturan SLauncher → Lainnya →
Pembaruan membaca `releases/latest` repo publik ini (tanpa token),
membandingkan versi semantik numerik, mengunduh APK streaming dengan
progres ke `cacheDir/updates`, lalu memverifikasi ukuran, nama paket,
versionCode lebih tinggi, dan tanda tangan yang sama dengan aplikasi
terpasang sebelum menawarkan pemasangan lewat FileProvider +
installer sistem.

## Saklar ruang Pribadi/Kerja melayang (v0.5.21, diperbaiki v0.5.22)

Bila profil kerja/ruang ganda aktif, tab Pribadi/Kerja di drawer
bukan lagi dua pil raksasa kosong di bawah pencarian (label donor
bisa kosong di profil clone karena string enterprise tanpa
fallback — diperbaiki di akarnya). Sekarang saklar segmented glass
tepat di bawah pill pencarian: separuh aktif aksen kaca
dinamis mengikuti wallpaper, label "Pribadi"/"Kerja" selalu
tampil (ikon koper kecil di Kerja), grid diberi padding bawah
agar baris terakhir tidak tertutup. Tanpa profil kerja drawer
persis seperti sebelumnya; pencarian tetap dalam ruang aktif dan
saklar sembunyi saat mencari.

Perbaikan v0.5.22 dari screenshot pengguna: ikon koper dan teks Kerja
sejajar tengah separuhnya, pil aktif aksen kaca pucat bergradasi
mengikuti wallpaper dan tidak meluber keluar kapsul, tombol jeda
profil kerja donor tidak lagi menimpa saklar (duduk di atasnya
sebagai pil kaca gelap), padding bawah grid diperbesar agar baris
terakhir bisa scroll penuh di atas saklar, dan baris pertama tab
Kerja tidak lagi terpotong clip header.

Koreksi v0.5.23: posisi saklar di atas di bawah pencarian, bukan
melayang di bawah (ditolak pengguna). Semua perbaikan v0.5.22
(label, ikon koper sejajar, pil tidak meluber, aksen kaca, baris
pertama tidak terpotong) dipertahankan dalam bentuk segmented glass
44dp; grid mulai di bawahnya.
