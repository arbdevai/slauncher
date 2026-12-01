package com.arbdevai.slauncher.core.icons

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import java.util.LinkedHashMap

/**
 * Bentuk squircle (superellipse) untuk plate ikon dan placeholder ikon.
 *
 * Sudut diaproksimasi dengan satu cubic Bezier per sudut. Dengan corner
 * smoothing 30%, bentuk berada di antara persegi dan lingkaran: sisi tetap
 * nyaris lurus, sudut membulat halus. Path bersifat deterministik untuk
 * ukuran yang sama dan di-cache per ukuran agar pembuatan outline saat
 * draw tidak berulang.
 */
class SquircleShape : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        return Outline.Generic(createSquirclePath(size))
    }

    companion object {

        /** Jarak titik ujung Bezier dari sudut, sebagai fraksi setengah sisi. */
        private const val ENDPOINT_FRACTION = 0.70f

        /** Jarak titik kontrol Bezier dari sudut, sebagai fraksi jarak titik ujung. */
        private const val CONTROL_FRACTION = 0.45f

        private const val MAX_CACHED_PATHS = 16

        private val pathCache: LinkedHashMap<Size, Path> = object : LinkedHashMap<Size, Path>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Size, Path>?): Boolean {
                return size > MAX_CACHED_PATHS
            }
        }

        /**
         * Membangun Path squircle untuk [size]. Ukuran non-persegi dipusatkan
         * pada sisi terpendek sehingga bentuk tetap simetris.
         */
        fun createSquirclePath(size: Size): Path {
            synchronized(pathCache) {
                pathCache[size]?.let { return Path().apply { addPath(it) } }
            }
            val side = minOf(size.width, size.height)
            val offsetX = (size.width - side) / 2f
            val offsetY = (size.height - side) / 2f
            val half = side / 2f
            val end = half * ENDPOINT_FRACTION
            val control = end * CONTROL_FRACTION
            val path = Path().apply {
                moveTo(offsetX + side, offsetY + half)
                // Sudut kanan bawah.
                cubicTo(
                    offsetX + side, offsetY + side - control,
                    offsetX + side - control, offsetY + side,
                    offsetX + side - end, offsetY + side
                )
                lineTo(offsetX + end, offsetY + side)
                // Sudut kiri bawah.
                cubicTo(
                    offsetX + control, offsetY + side,
                    offsetX, offsetY + side - control,
                    offsetX, offsetY + side - end
                )
                lineTo(offsetX, offsetY + end)
                // Sudut kiri atas.
                cubicTo(
                    offsetX, offsetY + control,
                    offsetX + control, offsetY,
                    offsetX + end, offsetY
                )
                lineTo(offsetX + side - end, offsetY)
                // Sudut kanan atas.
                cubicTo(
                    offsetX + side - control, offsetY,
                    offsetX + side, offsetY + control,
                    offsetX + side, offsetY + end
                )
                close()
            }
            synchronized(pathCache) {
                pathCache[size] = Path().apply { addPath(path) }
            }
            return path
        }

        /**
         * Varian android.graphics.Path dari squircle yang sama (matematika
         * sudut identik dengan [createSquirclePath]). Dipakai saat render
         * bitmap di luar Compose (misal IconEngineImpl memakai
         * android.graphics.Canvas, yang tidak menerima
         * androidx.compose.ui.graphics.Path).
         */
        fun createAndroidSquirclePath(sidePx: Float): android.graphics.Path {
            val half = sidePx / 2f
            val end = half * ENDPOINT_FRACTION
            val control = end * CONTROL_FRACTION
            return android.graphics.Path().apply {
                moveTo(sidePx, half)
                // Sudut kanan bawah.
                cubicTo(
                    sidePx, sidePx - control,
                    sidePx - control, sidePx,
                    sidePx - end, sidePx
                )
                lineTo(end, sidePx)
                // Sudut kiri bawah.
                cubicTo(
                    control, sidePx,
                    0f, sidePx - control,
                    0f, sidePx - end
                )
                lineTo(0f, end)
                // Sudut kiri atas.
                cubicTo(
                    0f, control,
                    control, 0f,
                    end, 0f
                )
                lineTo(sidePx - end, 0f)
                // Sudut kanan atas.
                cubicTo(
                    sidePx - control, 0f,
                    sidePx, control,
                    sidePx, end
                )
                close()
            }
        }
    }
}
