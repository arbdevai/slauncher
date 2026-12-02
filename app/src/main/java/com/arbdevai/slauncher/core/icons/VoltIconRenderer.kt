package com.arbdevai.slauncher.core.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

/**
 * Render ikon pack Volt bawaan (v1.4.0 Bagian 2/4).
 *
 * Satu ikon Volt = tile squircle solid [TILE_COLOR] (#1E1E1E, tanpa
 * border/tint/shadow) memenuhi bitmap, dengan glyph Material Symbols
 * outlined di tengah yang di-tint lime [GLYPH_TINT_COLOR] (#C6F135)
 * saat render. File drawable sumber tetap putih; tint diberikan di
 * sini lewat `Drawable.setTint` setelah `mutate()` supaya drawable
 * bersama tidak ikut berubah.
 *
 * Tile memakai [SquircleShape.createAndroidSquirclePath] — varian
 * `android.graphics.Path` dari squircle yang sama dengan placeholder
 * Compose (bukan `drawRoundRect`: sudut squircle lebih datar di
 * tengah sisi dan lebih membulat di sudut daripada busur lingkaran).
 *
 * Glyph digambar 58% dari sisi tile (inset 21% di tiap sisi) —
 * dipilih di tengah rentang spek 56–60%: cukup besar untuk terbaca
 * di ukuran ikon launcher, cukup longgar supaya garis outlined
 * tidak menyentuh tepi tile.
 *
 * Fungsi ini murni: tidak menyentuh cache maupun PackageManager.
 * Mengembalikan null bila drawable glyph tidak bisa dimuat, supaya
 * pemanggil ([IconEngineImpl]) jatuh ke ikon asli aplikasi.
 */
object VoltIconRenderer {

    /** Warna tile squircle Volt — sama dengan `surfaceContainerHigh` tema gelap. */
    private val TILE_COLOR: Int = Color.parseColor("#1E1E1E")

    /** Warna tint glyph Volt — volt lime house style arbdevai. */
    private val GLYPH_TINT_COLOR: Int = Color.parseColor("#C6F135")

    /** Fraksi sisi tile yang dipakai glyph (0,58 = inset 21% tiap sisi). */
    private const val GLYPH_FRACTION = 0.58f

    /**
     * Me-render glyph [drawableResId] menjadi bitmap persegi
     * [sizePx] x [sizePx]: tile squircle solid penuh + glyph lime
     * di tengah. Mengembalikan null bila drawable tidak bisa dimuat.
     */
    fun render(context: Context, drawableResId: Int, sizePx: Int): Bitmap? {
        val glyph = try {
            ContextCompat.getDrawable(context, drawableResId)
        } catch (e: Exception) {
            null
        } ?: return null
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val tilePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
            color = TILE_COLOR
        }
        canvas.drawPath(SquircleShape.createAndroidSquirclePath(sizePx.toFloat()), tilePaint)
        val safeGlyph = try {
            glyph.mutate()
        } catch (e: Exception) {
            glyph
        }
        safeGlyph.setTint(GLYPH_TINT_COLOR)
        val glyphSize = (sizePx * GLYPH_FRACTION).roundToInt().coerceAtLeast(1)
        val inset = (sizePx - glyphSize) / 2
        safeGlyph.setBounds(inset, inset, inset + glyphSize, inset + glyphSize)
        safeGlyph.draw(canvas)
        return bitmap
    }
}
