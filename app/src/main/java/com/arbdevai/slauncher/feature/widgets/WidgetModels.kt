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
