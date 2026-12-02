package com.arbdevai.slauncher.core.icons

import com.arbdevai.slauncher.R

/**
 * Data layer icon pack Volt bawaan (v1.4.0 Bagian 1/4).
 *
 * Glyph: Material Symbols outlined dari repo `google/material-design-icons`
 * (lisensi Apache 2.0 — atribusi ada di header tiap file drawable
 * `res/drawable/ic_volt_*.xml`). File sumber tetap putih; tint lime
 * #C6F135 + tile squircle gelap #1E1E1E diberikan saat render di
 * [IconEngineImpl] (Bagian 2/4), bukan di file drawable.
 *
 * Pemetaan per packageName (bukan ComponentName — lebih tahan beda OEM),
 * persis tabel spek `icon-pack-volt/volt-icon-pack-spec.md`. Brand apps
 * memakai simbol generik fungsional dari tabel; TIDAK ada logo merek
 * yang digambar ulang.
 *
 * Yang SENGAJA tidak dipetakan: baris generik tanpa package di spek
 * ("Email lain" -> mail, "Radio/Pemutar" -> play_arrow). Tanpa package,
 * tanpa mapping — drawable `ic_volt_play_arrow` tetap diunduh dan
 * tersimpan di res, tapi tidak dirujuk pemetaan mana pun sampai ada
 * package konkret. Aplikasi yang tidak ada di pemetaan memakai ikon
 * asli apa adanya (fallback di Bagian 2/4); JANGAN pernah menebak glyph.
 *
 * File ini HANYA data layer: tidak menyentuh render path, cache, maupun
 * Settings. Nilai [VOLT_ICON_PACK_ID] adalah yang nanti disimpan di
 * Settings `iconPackPackage` saat pack Volt aktif (Bagian 3/4).
 */
object VoltIconPack {

    /**
     * ID sentinel pack Volt — nilai yang disimpan di Settings
     * `iconPackPackage` saat pack Volt aktif. BUKAN package aplikasi
     * terinstal (tidak ada paket `volt` di perangkat); Bagian 2/4
     * mengenali nilai ini dan mengambil glyph dari drawable bawaan,
     * bukan dari [IconPackRepository].
     */
    const val VOLT_ICON_PACK_ID = "volt"

    /**
     * Pemetaan packageName -> drawable glyph Volt. Satu glyph bisa
     * dipakai beberapa package (mis. `language` untuk Chrome dan
     * browser bawaan).
     */
    private val packageToDrawableRes: Map<String, Int> = mapOf(
        // Telepon
        "com.google.android.dialer" to R.drawable.ic_volt_call,
        "com.android.dialer" to R.drawable.ic_volt_call,
        "com.samsung.android.dialer" to R.drawable.ic_volt_call,
        // Pesan
        "com.google.android.apps.messaging" to R.drawable.ic_volt_chat_bubble,
        "com.android.messaging" to R.drawable.ic_volt_chat_bubble,
        // Kamera
        "com.google.android.GoogleCamera" to R.drawable.ic_volt_photo_camera,
        "com.android.camera" to R.drawable.ic_volt_photo_camera,
        "com.sec.android.app.camera" to R.drawable.ic_volt_photo_camera,
        // Musik
        "com.google.android.apps.youtube.music" to R.drawable.ic_volt_music_note,
        "com.spotify.music" to R.drawable.ic_volt_music_note,
        // Pengaturan
        "com.android.settings" to R.drawable.ic_volt_settings,
        // Foto / Galeri
        "com.google.android.apps.photos" to R.drawable.ic_volt_photo_library,
        "com.android.gallery3d" to R.drawable.ic_volt_image,
        // Browser
        "com.android.chrome" to R.drawable.ic_volt_language,
        "com.android.browser" to R.drawable.ic_volt_language,
        // File
        "com.google.android.apps.nbu.files" to R.drawable.ic_volt_folder,
        // Play Store
        "com.android.vending" to R.drawable.ic_volt_shopping_bag,
        // Gmail
        "com.google.android.gm" to R.drawable.ic_volt_mail,
        // Maps
        "com.google.android.apps.maps" to R.drawable.ic_volt_map,
        // YouTube
        "com.google.android.youtube" to R.drawable.ic_volt_smart_display,
        // WhatsApp
        "com.whatsapp" to R.drawable.ic_volt_chat,
        // Telegram
        "org.telegram.messenger" to R.drawable.ic_volt_send,
        // Facebook
        "com.facebook.katana" to R.drawable.ic_volt_group,
        // Instagram
        "com.instagram.android" to R.drawable.ic_volt_photo_camera_front,
        // TikTok
        "com.zhiliaoapp.musically" to R.drawable.ic_volt_music_video,
        // MLBB
        "com.mobile.legends" to R.drawable.ic_volt_sports_esports,
        // Jam
        "com.google.android.deskclock" to R.drawable.ic_volt_schedule,
        "com.android.deskclock" to R.drawable.ic_volt_schedule,
        // Kalender
        "com.google.android.calendar" to R.drawable.ic_volt_calendar_month,
        // Kalkulator
        "com.google.android.calculator" to R.drawable.ic_volt_calculate,
        // Kontak
        "com.google.android.contacts" to R.drawable.ic_volt_contacts,
        // Drive
        "com.google.android.apps.docs" to R.drawable.ic_volt_cloud,
        // Keep / Catatan
        "com.google.android.keep" to R.drawable.ic_volt_note,
        // Cuaca
        "com.google.android.apps.weather" to R.drawable.ic_volt_partly_cloudy_day,
        // DrxTool
        "com.arbdevai.drxtool" to R.drawable.ic_volt_terminal,
        // Sboard
        "com.sahalos.sboard" to R.drawable.ic_volt_keyboard,
        // Slauncher
        "com.arbdevai.slauncher" to R.drawable.ic_volt_home
    )

    /**
     * Drawable glyph Volt untuk [packageName], atau null bila package
     * tidak ada di pemetaan. Null berarti fallback ke ikon asli aplikasi
     * apa adanya (Bagian 2/4) — JANGAN pernah menebak glyph.
     */
    fun getVoltDrawableRes(packageName: String): Int? =
        packageToDrawableRes[packageName]
}
