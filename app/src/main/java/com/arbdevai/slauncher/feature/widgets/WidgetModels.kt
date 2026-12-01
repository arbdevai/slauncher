package com.arbdevai.slauncher.feature.widgets

import kotlinx.serialization.Serializable

/**
 * Satu widget yang dipasang di Home screen.
 *
 * [spanX] dan [spanY] dalam satuan sel grid home (grid 4 kolom).
 * [position] adalah urutan tampil widget di dalam [WidgetArea].
 */
@Serializable
data class WidgetPlacement(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val spanX: Int = 4,
    val spanY: Int = 2,
    val position: Int = 0
)

/**
 * Ukuran widget yang bisa dipilih dari menu titik tiga tiap widget.
 * Satu sumber kebenaran untuk tinggi wadah ([heightDp]) dan ukuran
 * yang diteruskan ke provider lewat `updateAppWidgetOptions`
 * (lihat [WidgetHostManager.updateWidgetSize]) — keduanya HARUS sama,
 * kalau tidak isi widget terpotong wadah atau wadah menyisakan ruang
 * kosong.
 */
enum class WidgetSize(val label: String, val spanY: Int, val heightDp: Int) {
    SMALL("Kecil", 1, 120),
    MEDIUM("Sedang", 2, 200),
    LARGE("Besar", 4, 320);

    companion object {
        /** Ukuran dari [WidgetPlacement.spanY] tersimpan; default Sedang. */
        fun fromSpanY(spanY: Int): WidgetSize =
            entries.firstOrNull { it.spanY == spanY } ?: MEDIUM

        /**
         * Ukuran awal untuk widget baru dari `minHeight` provider
         * (dp, dari [android.appwidget.AppWidgetProviderInfo.minHeight]):
         * ukuran terkecil yang muat menampung tinggi minimum widget,
         * supaya widget tidak terpotong sejak pertama tampil.
         */
        fun forMinHeight(minHeightDp: Int): WidgetSize = when {
            minHeightDp <= 150 -> SMALL
            minHeightDp <= 260 -> MEDIUM
            else -> LARGE
        }
    }
}
