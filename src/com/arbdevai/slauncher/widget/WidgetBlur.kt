package com.arbdevai.slauncher.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.android.launcher3.InvariantDeviceProfile
import com.android.launcher3.LauncherAppState
import com.android.launcher3.LauncherSettings.Favorites
import com.arbdevai.slauncher.theme.WallpaperBlur
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * SLauncher v0.5.18: blurred-wallpaper backgrounds for the
 * Ringkasan + Arus widgets, composed as small RemoteViews bitmaps
 * from the same pre-blurred bitmap the home glass uses
 * (WallpaperBlur, v0.5.17). No second wallpaper/permission/engine
 * logic: WallpaperBlur.blurBitmap() is null whenever blur must not
 * be shown (no all-files grant, live/engine wallpaper, unreadable
 * static wallpaper, still computing) and callers then keep the
 * exact v0.5.17 clear-glass drawable/bitmap.
 *
 * Crop position: AppWidget options carry size but never position.
 * When the widget sits on OUR home screen its cell is in the
 * launcher favorites table, so the crop origin is
 * workspacePadding + cell * cellSize from DeviceProfile — close to
 * the real on-screen spot (host insets and multi-page parallax are
 * not accounted for, so alignment is approximate, not pixel-exact).
 * When the cell is unknown (widget hosted by another launcher, DB
 * read failure) the fallback is a representative center crop.
 * Sub-rects (bento/duo tiles, strip pill) are fractions of the
 * widget rect, so each tile crops its own slice of the blur.
 *
 * Bitmap size is capped at 200x200 px (<= 160 KB raw, typically
 * far less: a 340x170dp widget becomes 200x100 = 80 KB). The blur
 * source itself is only ~90x200, so more pixels would add binder
 * weight without detail. Composed bitmaps are cached by blur
 * version + widget + size + cell + tint; the Arus 500 ms loop
 * reuses the cached bitmap and only repaints when signature()
 * changes.
 */
object WidgetBlur {

    /** Clear-glass tint to lay over the blur. [colors] are the
     *  existing clear-glass ARGB gradient stops; their alpha is
     *  scaled by WallpaperBlur.BLUR_TINT_FACTOR (x0.62, same as
     *  the v0.5.17 home surfaces) so the blur shows through.
     *  [strokeColor] and the top highlight keep the clear-glass
     *  look (highlight alpha also x0.62). */
    class Tint(
        val colors: IntArray,
        val strokeColor: Int,
        val radiusDp: Float
    )

    private const val MAX_BITMAP_PX = 200
    private const val MAX_PX_PER_DP = 0.6f
    private const val CELL_TTL_MS = 5_000L
    private const val ENSURE_THROTTLE_MS = 2_000L
    private const val CACHE_MAX = 12

    private val cache = LinkedHashMap<String, Bitmap>()
    private var lastEnsureAt = 0L

    // appWidgetId -> (cellX, cellY, spanX, spanY, readAtMs);
    // cell -1 = unknown (center-crop fallback).
    private val cellCache = HashMap<Int, LongArray>()

    /**
     * Change detector for paint loops (Arus 500 ms): blur version,
     * active flag, screen size (rotation) and widget cells.
     * ensure() is throttled so the loop does not hit the wallpaper
     * service twice a second; a newly granted permission is picked
     * up within the throttle window, and WallpaperBlur also pushes
     * an explicit widget update on every status transition.
     */
    fun signature(ctx: Context, ids: IntArray): String {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastEnsureAt > ENSURE_THROTTLE_MS) {
            lastEnsureAt = now
            WallpaperBlur.ensure(ctx)
        }
        val screen = WallpaperBlur.screenBoundsPx(ctx)
        val sb = StringBuilder()
        sb.append(WallpaperBlur.bitmapVersion())
            .append('|').append(WallpaperBlur.isActive(ctx))
            .append('|').append(screen.width()).append('x').append(screen.height())
        for (id in ids) {
            val cell = cellOf(ctx, id)
            sb.append('|').append(id).append(':')
                .append(cell[0]).append(',').append(cell[1])
        }
        return sb.toString()
    }

    /**
     * Composed background for one widget (sub-)rect, or null when
     * blur is not active. [fracX]/[fracY]/[fracW]/[fracH] locate
     * the rect inside the widget (full widget = 0,0,1,1).
     */
    fun background(
        ctx: Context,
        appWidgetId: Int,
        widgetWidthDp: Int,
        widgetHeightDp: Int,
        fracX: Float,
        fracY: Float,
        fracW: Float,
        fracH: Float,
        tint: Tint
    ): Bitmap? {
        WallpaperBlur.ensure(ctx)
        val blur = WallpaperBlur.blurBitmap(ctx) ?: return null
        if (widgetWidthDp <= 0 || widgetHeightDp <= 0) return null
        val screen = WallpaperBlur.screenBoundsPx(ctx)
        if (screen.width() <= 0 || screen.height() <= 0) return null

        val cell = cellOf(ctx, appWidgetId)
        val key = buildString {
            append(WallpaperBlur.bitmapVersion()).append('|')
            append(appWidgetId).append('|')
            append(widgetWidthDp).append('x').append(widgetHeightDp).append('|')
            append(fracX).append(',').append(fracY).append(',')
            append(fracW).append(',').append(fracH).append('|')
            append(cell[0]).append(',').append(cell[1]).append(',')
            append(cell[2]).append(',').append(cell[3]).append('|')
            append(screen.width()).append('x').append(screen.height()).append('|')
            append(tint.colors.contentHashCode()).append('|')
            append(tint.strokeColor).append('|').append(tint.radiusDp)
        }
        synchronized(cache) { cache[key]?.let { return it } }

        val density = ctx.resources.displayMetrics.density
        val widgetWPx = widgetWidthDp * density
        val widgetHPx = widgetHeightDp * density

        // Widget rect on screen (px). Known cell: workspace
        // padding + cell offset, extent from span. Unknown:
        // representative center crop at the options size.
        var originX = (screen.width() - widgetWPx) / 2f
        var originY = (screen.height() - widgetHPx) / 2f
        var extentW = widgetWPx
        var extentH = widgetHPx
        if (cell[0] >= 0) {
            try {
                // NoCreate: a widget tick must not initialize the
                // launcher model/profile just to find a cell; if
                // the home UI has not run in this process yet the
                // center-crop fallback serves until it has.
                val dp = InvariantDeviceProfile.INSTANCE.getNoCreate()
                    ?.getDeviceProfile(ctx)
                if (dp != null && dp.cellWidthPx > 0 && dp.cellHeightPx > 0) {
                    originX = dp.workspacePadding.left +
                        cell[0] * dp.cellWidthPx.toFloat()
                    originY = dp.workspacePadding.top +
                        cell[1] * dp.cellHeightPx.toFloat()
                    extentW = max(1L, cell[2]) * dp.cellWidthPx.toFloat()
                    extentH = max(1L, cell[3]) * dp.cellHeightPx.toFloat()
                }
            } catch (e: Exception) {
                // Keep the center-crop fallback.
            }
        }
        val subX = originX + fracX * extentW
        val subY = originY + fracY * extentH
        val subW = max(1f, fracW * extentW)
        val subH = max(1f, fracH * extentH)

        // Source rect inside the small blur bitmap.
        val scaleX = blur.width.toFloat() / screen.width()
        val scaleY = blur.height.toFloat() / screen.height()
        val src = RectF(
            (subX * scaleX).coerceIn(0f, blur.width - 1f),
            (subY * scaleY).coerceIn(0f, blur.height - 1f),
            ((subX + subW) * scaleX).coerceIn(1f, blur.width.toFloat()),
            ((subY + subH) * scaleY).coerceIn(1f, blur.height.toFloat())
        )
        if (src.width() <= 0 || src.height() <= 0) return null

        // Output bitmap: sub-rect size in dp, capped.
        val subWDp = max(1f, fracW * widgetWidthDp)
        val subHDp = max(1f, fracH * widgetHeightDp)
        val pxPerDp = min(
            MAX_PX_PER_DP,
            min(MAX_BITMAP_PX / subWDp, MAX_BITMAP_PX / subHDp)
        )
        val bmpW = max(8, (subWDp * pxPerDp).roundToInt())
        val bmpH = max(8, (subHDp * pxPerDp).roundToInt())
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val radius = min(tint.radiusDp * pxPerDp, min(bmpW, bmpH) / 2f)
        val bounds = RectF(0f, 0f, bmpW.toFloat(), bmpH.toFloat())
        val clip = Path().apply {
            addRoundRect(bounds, radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawBitmap(
            blur, Rect(
                src.left.toInt(), src.top.toInt(),
                max(src.left.toInt() + 1, src.right.toInt()),
                max(src.top.toInt() + 1, src.bottom.toInt())
            ), bounds,
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        )
        // Existing glass tint, alpha x0.62 over the blur.
        val tintColors = IntArray(tint.colors.size) { i ->
            val c = tint.colors[i]
            Color.argb(
                (Color.alpha(c) * WallpaperBlur.BLUR_TINT_FACTOR).roundToInt(),
                Color.red(c), Color.green(c), Color.blue(c)
            )
        }
        val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, bmpW.toFloat(), bmpH.toFloat(),
                tintColors, null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(bounds, tintPaint)
        // Soft top highlight, same x0.62 (clear glass: alpha 46).
        val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, bmpH * 0.45f,
                Color.argb(29, 255, 255, 255),
                Color.argb(0, 255, 255, 255),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(bounds, highlight)
        canvas.restore()
        // Bright stroke, unchanged from clear glass.
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, pxPerDp)
            color = tint.strokeColor
        }
        val inset = strokePaint.strokeWidth / 2f
        canvas.drawRoundRect(
            RectF(inset, inset, bmpW - inset, bmpH - inset),
            radius, radius, strokePaint
        )

        synchronized(cache) {
            cache[key] = bmp
            while (cache.size > CACHE_MAX) {
                cache.remove(cache.keys.first())
            }
        }
        return bmp
    }

    /**
     * Home-screen cell of [appWidgetId] from our own favorites
     * table (desktop container only), TTL-cached so paint loops do
     * not query SQLite every tick. [-1,-1,0,0] when unknown:
     * another launcher hosts the widget, or the read failed.
     */
    private fun cellOf(ctx: Context, appWidgetId: Int): LongArray {
        val now = android.os.SystemClock.uptimeMillis()
        synchronized(cellCache) {
            cellCache[appWidgetId]?.let {
                if (now - it[4] < CELL_TTL_MS) return it
            }
        }
        var cell = longArrayOf(-1, -1, 0, 0, now)
        try {
            val appState = LauncherAppState.getInstanceNoCreate()
                ?: return cell.also {
                    synchronized(cellCache) { cellCache[appWidgetId] = it }
                }
            val db = appState.model.modelDbController.db
            db.query(
                Favorites.TABLE_NAME,
                arrayOf(
                    Favorites.CELLX, Favorites.CELLY,
                    Favorites.SPANX, Favorites.SPANY
                ),
                Favorites.APPWIDGET_ID + "=? AND " + Favorites.CONTAINER + "=?",
                arrayOf(
                    appWidgetId.toString(),
                    Favorites.CONTAINER_DESKTOP.toString()
                ),
                null, null, null
            ).use { c ->
                if (c.moveToFirst()) {
                    cell = longArrayOf(
                        c.getInt(0).toLong(), c.getInt(1).toLong(),
                        c.getInt(2).toLong(), c.getInt(3).toLong(), now
                    )
                }
            }
        } catch (e: Exception) {
            // Unknown position: center-crop fallback.
        }
        synchronized(cellCache) { cellCache[appWidgetId] = cell }
        return cell
    }
}
