# Pemberitahuan Pihak Ketiga (Third-Party Notices)

Dokumen ini mencatat aset pihak ketiga yang dibundel ke dalam Slauncher,
beserta lisensinya. Merek dagang tetap milik pemiliknya masing-masing;
pemakaian logo di sini mengikuti praktik umum icon pack (logo dipakai
apa adanya sebagai pengenal aplikasi, tanpa klaim kepemilikan).

## Simple Icons — logo brand di icon pack Volt

- Repo: https://github.com/simple-icons/simple-icons
- Situs: https://simpleicons.org
- Lisensi: **CC0 1.0 Universal (Public Domain Dedication)** —
  https://creativecommons.org/publicdomain/zero/1.0/
- Dipakai untuk: logo brand aplikasi di icon pack Volt bawaan
  (sejak v1.4.1 Bagian 1/4): WhatsApp, Telegram, Facebook, Instagram,
  TikTok, Spotify, YouTube Music, YouTube, Gmail, Google Chrome,
  Google Play, Google Maps, Google Drive, Google Keep, Google Photos.
- File: `app/src/main/res/drawable/ic_volt_<slug>.xml` — dikonversi dari
  `icons/<slug>.svg` (satu `<path>`, viewBox 24x24) ke VectorDrawable;
  `fillColor` tetap putih, tint lime diberikan saat render oleh Slauncher.
- CC0 berarti bebas dipakai, disalin, dan dimodifikasi tanpa atribusi
  wajib; header atribusi tetap ditulis di tiap file drawable.

## Material Symbols — glyph generik di icon pack Volt

- Repo: https://github.com/google/material-design-icons
- Lisensi: **Apache License, Version 2.0** —
  https://www.apache.org/licenses/LICENSE-2.0
- Dipakai untuk: glyph generik (bukan merek) di icon pack Volt bawaan
  (sejak v1.4.0 Bagian 1/4): Telepon, Pesan, Kamera, Pengaturan, Galeri,
  File, Jam, Kalender, Kalkulator, Kontak, Cuaca, DrxTool, Sboard,
  Slauncher, browser bawaan, dan cadangan generik lainnya.
- File: `app/src/main/res/drawable/ic_volt_*.xml` — dikonversi dari
  `symbols/android/<nama>/materialsymbolsoutlined/<nama>_24px.xml`;
  atribut `android:tint` dihapus dari file sumber, tint lime diberikan
  saat render oleh Slauncher.
