package com.arbdevai.slauncher.widget

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.os.Bundle
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.BatteryManager
import android.provider.AlarmClock
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import com.arbdevai.slauncher.theme.ThemePrefs
import androidx.core.content.ContextCompat
import com.android.launcher3.R
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * SLauncher Ringkasan: jam, tanggal Indonesia, baterai, cuaca.
 *
 * Battery-friendly by design (Helio G35):
 * - The clock is a TextClock in RemoteViews; the system redraws it
 *   every minute without waking this process.
 * - Date/battery refresh via one inexact alarm per minute
 *   (setAndAllowWhileIdle, no exact-alarm permission); Doze may batch
 *   it while the screen is off, which is fine because nobody is
 *   looking at the widget then. No permanent service.
 * - Weather (Open-Meteo, no API key) is cached 30 minutes and only
 *   fetched when the cache is stale and coarse location is granted.
 *
 * v0.5.18: every style (Bento/Klasik/Dua Ubin/Strip, incl. small
 * and large) lays its glass over the pre-blurred wallpaper bitmap
 * (WidgetBlur) when blur is active, tint alpha x0.62; otherwise
 * the exact v0.5.17 clear glass. Refresh rides the existing
 * triggers only: per-minute tick, resize
 * (onAppWidgetOptionsChanged), wallpaper change, and the explicit
 * update WallpaperBlur pushes on blur status transitions
 * (permission granted/revoked, engine wallpaper, recompute done).
 * No new polling; clock/date/weather/battery behavior unchanged.
 */
class SummaryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        scheduleNext(ctx)
        refreshAsync(ctx)
    }

    override fun onAppWidgetOptionsChanged(
        ctx: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        paint(ctx)
    }

    override fun onEnabled(ctx: Context) {
        scheduleNext(ctx)
    }

    override fun onDisabled(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        am?.cancel(tickIntent(ctx))
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TICK, Intent.ACTION_TIME_CHANGED, Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_WALLPAPER_CHANGED -> {
                scheduleNext(ctx)
                val pending = goAsync()
                refreshAsync(ctx) { pending.finish() }
            }
            else -> super.onReceive(ctx, intent)
        }
    }

    companion object {
        private const val ACTION_TICK = "com.arbdevai.slauncher.widget.TICK"
        private const val PREFS = "slauncher_widget"
        private const val KEY_WEATHER_TS = "weather_ts"
        private const val KEY_TEMP = "w_temp"
        private const val KEY_CODE = "w_code"
        private const val KEY_CITY = "w_city"
        private const val KEY_MAX = "w_max"
        private const val KEY_MIN = "w_min"
        private const val KEY_HUMIDITY = "w_humidity"
        private const val KEY_WIND = "w_wind"
        private const val WEATHER_CACHE_MS = 30 * 60 * 1000L

        fun hasLocationPermission(ctx: Context): Boolean =
            ContextCompat.checkSelfPermission(
                ctx, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        /** Force a refresh (e.g. right after location permission granted). */
        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(
                ComponentName(ctx, SummaryWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                scheduleNext(ctx)
                refreshAsync(ctx)
            }
        }

        private fun tickIntent(ctx: Context): PendingIntent {
            val intent = Intent(ctx, SummaryWidgetProvider::class.java)
                .setAction(ACTION_TICK)
            return PendingIntent.getBroadcast(
                ctx, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun scheduleNext(ctx: Context) {
            val am = ctx.getSystemService(AlarmManager::class.java) ?: return
            val cal = Calendar.getInstance().apply {
                set(Calendar.SECOND, 2)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, 1)
            }
            // Inexact on purpose: no SCHEDULE_EXACT_ALARM permission,
            // Doze may batch while idle.
            am.setAndAllowWhileIdle(
                AlarmManager.RTC, cal.timeInMillis, tickIntent(ctx)
            )
        }

        private fun refreshAsync(ctx: Context, done: (() -> Unit)? = null) {
            // Paint immediately from cache, then fetch weather if stale.
            paint(ctx)
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val stale = System.currentTimeMillis() -
                prefs.getLong(KEY_WEATHER_TS, 0L) > WEATHER_CACHE_MS ||
                !prefs.contains(KEY_TEMP)
            if (!stale || !hasLocationPermission(ctx)) {
                done?.invoke()
                return
            }
            thread(name = "slauncher-weather") {
                try {
                    fetchWeather(ctx)?.let { w ->
                        prefs.edit()
                            .putInt(KEY_TEMP, w.temp)
                            .putInt(KEY_CODE, w.code)
                            .putString(KEY_CITY, w.city)
                            .putInt(KEY_MAX, w.max)
                            .putInt(KEY_MIN, w.min)
                            .putInt(KEY_HUMIDITY, w.humidity)
                            .putInt(KEY_WIND, w.wind)
                            .putLong(KEY_WEATHER_TS, System.currentTimeMillis())
                            .apply()
                        paint(ctx)
                    }
                } catch (e: Exception) {
                    // Keep showing the cached line; retry next tick
                    // after the cache window because ts is untouched.
                } finally {
                    done?.invoke()
                }
            }
        }

        private fun paint(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(
                ComponentName(ctx, SummaryWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            for (id in ids) {
                val opts = mgr.getAppWidgetOptions(id)
                val w = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320)
                val h = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 160)
                mgr.updateAppWidget(id, buildViews(ctx, id, w, h))
            }
        }

        private data class Weather(
            val temp: Int, val code: Int, val city: String?,
            val max: Int, val min: Int, val humidity: Int, val wind: Int
        )

        private fun buildViews(
            ctx: Context, appWidgetId: Int, widthDp: Int, heightDp: Int
        ): RemoteViews {
            // Style chosen in Settings (default bento); layout adapts
            // to actual widget size within each style. Strip is a
            // centered pill at any height; a too-narrow span falls
            // back to the compact small layout for every style.
            val style = ThemePrefs.widgetStyle(ctx)
            val smallSize = widthDp < 250 || heightDp < 120
            val layout = when {
                style == ThemePrefs.WIDGET_STYLE_STRIP && widthDp >= 250 ->
                    R.layout.widget_summary_strip
                smallSize -> R.layout.widget_summary_small
                style == ThemePrefs.WIDGET_STYLE_CLASSIC ->
                    if (heightDp >= 240) R.layout.widget_summary_large
                    else R.layout.widget_summary
                style == ThemePrefs.WIDGET_STYLE_DUO ->
                    R.layout.widget_summary_duo
                heightDp >= 240 -> R.layout.widget_summary_bento_large
                else -> R.layout.widget_summary_bento
            }
            val views = RemoteViews(ctx.packageName, layout)
            val small = layout == R.layout.widget_summary_small
            val strip = layout == R.layout.widget_summary_strip
            val classic = layout == R.layout.widget_summary ||
                layout == R.layout.widget_summary_large
            val accent = accentColors(ctx)
            applyGlassBackgrounds(
                ctx, views, layout, appWidgetId, widthDp, heightDp, accent
            )
            val dateFmt = if (small || strip) "EEE, d MMM" else "EEEE, d MMMM yyyy"
            views.setTextViewText(
                R.id.widget_date,
                SimpleDateFormat(dateFmt, Locale("id", "ID")).format(Date())
            )
            views.setTextColor(R.id.widget_date, accent.date)
            if (!small && !strip) {
                views.setTextViewText(R.id.widget_greeting, greeting())
            }

            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val hasWeather = prefs.contains(KEY_TEMP)
            val temp = prefs.getInt(KEY_TEMP, 0)
            val code = prefs.getInt(KEY_CODE, 3)
            val city = prefs.getString(KEY_CITY, null)
            views.setImageViewResource(R.id.widget_weather_icon, iconFor(code))
            val cond = when {
                hasWeather -> conditionText(code)
                !hasLocationPermission(ctx) -> "Ketuk untuk izinkan lokasi"
                else -> "Memuat cuaca\u2026"
            }
            val (pct, charging) = battery(ctx)
            when {
                small -> {
                    val line = if (hasWeather) {
                        if (city != null) "$temp\u00B0 $cond \u00B7 $city"
                        else "$temp\u00B0 $cond"
                    } else cond
                    views.setTextViewText(R.id.widget_weather_line, line)
                }
                strip -> {
                    views.setTextViewText(
                        R.id.widget_weather_temp,
                        if (hasWeather) "$temp\u00B0" else "\u2014\u00B0"
                    )
                    views.setTextViewText(
                        R.id.widget_battery,
                        if (pct < 0) "\u2014" else "$pct%"
                    )
                    views.setTextColor(R.id.widget_battery, accent.light)
                }
                else -> {
                    views.setTextViewText(
                        R.id.widget_weather_temp,
                        if (hasWeather) "$temp\u00B0" else "\u2014\u00B0"
                    )
                    views.setTextViewText(R.id.widget_weather_cond, cond)
                    views.setTextViewText(R.id.widget_weather_city, city ?: "")
                    views.setTextViewText(
                        R.id.widget_range,
                        if (hasWeather) {
                            "${prefs.getInt(KEY_MAX, temp)}\u00B0 / " +
                                "${prefs.getInt(KEY_MIN, temp)}\u00B0"
                        } else "\u2014"
                    )
                    views.setTextViewText(
                        R.id.widget_detail,
                        if (hasWeather) {
                            "Lembap ${prefs.getInt(KEY_HUMIDITY, 0)}%"
                        } else ""
                    )
                    when {
                        classic -> {
                            views.setTextViewText(
                                R.id.widget_battery,
                                if (pct < 0) "\u2014"
                                else if (charging) "$pct% \u00B7 Mengisi"
                                else "$pct%"
                            )
                            views.setProgressBar(
                                R.id.widget_battery_bar, 100,
                                pct.coerceAtLeast(0), false
                            )
                            if (android.os.Build.VERSION.SDK_INT >= 31) {
                                views.setColorStateList(
                                    R.id.widget_battery_bar, "setProgressTintList",
                                    android.content.res.ColorStateList.valueOf(
                                        accent.light
                                    )
                                )
                            }
                            if (layout == R.layout.widget_summary_large) {
                                views.setInt(
                                    R.id.widget_accent_line, "setBackgroundColor",
                                    accent.light
                                )
                            }
                        }
                        layout == R.layout.widget_summary_duo -> {
                            views.setTextViewText(
                                R.id.widget_battery,
                                when {
                                    pct < 0 -> "Baterai \u2014"
                                    charging -> "Baterai $pct% \u00B7 Mengisi"
                                    else -> "Baterai $pct%"
                                }
                            )
                        }
                        else -> { // bento
                            views.setTextViewText(
                                R.id.widget_battery,
                                when {
                                    pct < 0 -> "Tidak diketahui"
                                    charging -> "Mengisi"
                                    else -> "Tidak mengisi"
                                }
                            )
                            views.setImageViewBitmap(
                                R.id.widget_battery_ring,
                                batteryRing(pct.coerceAtLeast(0), accent.light)
                            )
                        }
                    }
                }
            }

            // Tap: without location permission the useful destination
            // is SLauncher settings (grant it there); otherwise the
            // clock app, since the clock is the widget's main face.
            val tap = if (!hasLocationPermission(ctx)) {
                Intent().setComponent(
                    ComponentName(
                        ctx,
                        "com.arbdevai.slauncher.settings.SLauncherSettingsActivity"
                    )
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else {
                Intent(AlarmClock.ACTION_SHOW_ALARMS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val pending = PendingIntent.getActivity(
                ctx, 1, tap,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            return views
        }

        // ---- Glass backgrounds (v0.5.18 blur over clear glass) ----

        /** Clear-glass stops of widget_summary_bg / widget_tile_bg /
         *  widget_pill_bg (alpha 102/89/77 = 40/35/30%); WidgetBlur
         *  scales alpha x0.62 over the blur (63/55/48). Stroke
         *  alpha 140 (55% white) unchanged. */
        private fun glassTint(radiusDp: Float) = WidgetBlur.Tint(
            intArrayOf(
                Color.argb(102, 0x4A, 0x55, 0x68),
                Color.argb(89, 0x3A, 0x45, 0x56),
                Color.argb(77, 0x2A, 0x34, 0x44)
            ),
            Color.argb(140, 255, 255, 255),
            radiusDp
        )

        private fun setGlassBg(
            ctx: Context, views: RemoteViews, viewId: Int, fallbackRes: Int,
            appWidgetId: Int, widthDp: Int, heightDp: Int,
            fracX: Float, fracY: Float, fracW: Float, fracH: Float,
            tint: WidgetBlur.Tint
        ) {
            val bmp = WidgetBlur.background(
                ctx, appWidgetId, widthDp, heightDp,
                fracX, fracY, fracW, fracH, tint
            )
            if (bmp != null) views.setImageViewBitmap(viewId, bmp)
            else views.setImageViewResource(viewId, fallbackRes)
        }

        /** Weather tile: accent tint (alpha 110/90 clear, 68/56
         *  over blur) on the tile's own blur slice; accent still
         *  follows the wallpaper. Fallback is the v0.5.17 tile. */
        private fun setWeatherBg(
            ctx: Context, views: RemoteViews, accent: Accent,
            appWidgetId: Int, widthDp: Int, heightDp: Int,
            fracX: Float, fracY: Float, fracW: Float, fracH: Float
        ) {
            val tint = WidgetBlur.Tint(
                intArrayOf(
                    Color.argb(
                        110, Color.red(accent.tileStart),
                        Color.green(accent.tileStart),
                        Color.blue(accent.tileStart)
                    ),
                    Color.argb(
                        90, Color.red(accent.tileEnd),
                        Color.green(accent.tileEnd),
                        Color.blue(accent.tileEnd)
                    )
                ),
                Color.argb(140, 255, 255, 255),
                26f
            )
            val bmp = WidgetBlur.background(
                ctx, appWidgetId, widthDp, heightDp,
                fracX, fracY, fracW, fracH, tint
            )
            views.setImageViewBitmap(
                R.id.widget_weather_bg, bmp ?: weatherTile(accent)
            )
        }

        /**
         * One blurred slice per glass surface. Tile fractions
         * mirror the layout weights (bento 1.55:1 both axes, duo
         * 1.25:1) plus the 8dp gaps; strip pill is ~64dp tall,
         * vertically centered. Crop position itself comes from
         * WidgetBlur (home cell when known, center otherwise).
         */
        private fun applyGlassBackgrounds(
            ctx: Context, views: RemoteViews, layout: Int,
            appWidgetId: Int, widthDp: Int, heightDp: Int, accent: Accent
        ) {
            when (layout) {
                R.layout.widget_summary_strip -> {
                    val fracH = minOf(1f, 64f / heightDp)
                    setGlassBg(
                        ctx, views, R.id.widget_bg, R.drawable.widget_pill_bg,
                        appWidgetId, widthDp, heightDp,
                        0f, (1f - fracH) / 2f, 1f, fracH, glassTint(99f)
                    )
                }
                R.layout.widget_summary_duo -> {
                    val clockW = 1.25f / 2.25f
                    val weatherX = minOf(0.95f, clockW + 8f / widthDp)
                    setGlassBg(
                        ctx, views, R.id.widget_tile_clock_bg,
                        R.drawable.widget_tile_bg,
                        appWidgetId, widthDp, heightDp,
                        0f, 0f, clockW, 1f, glassTint(26f)
                    )
                    setWeatherBg(
                        ctx, views, accent, appWidgetId, widthDp, heightDp,
                        weatherX, 0f, 1f - weatherX, 1f
                    )
                }
                R.layout.widget_summary_bento,
                R.layout.widget_summary_bento_large -> {
                    val clockW = 1.55f / 2.55f
                    val rightX = minOf(0.95f, clockW + 8f / widthDp)
                    val topH = 1.55f / 2.55f
                    val bottomY = minOf(0.95f, topH + 8f / heightDp)
                    setGlassBg(
                        ctx, views, R.id.widget_tile_clock_bg,
                        R.drawable.widget_tile_bg,
                        appWidgetId, widthDp, heightDp,
                        0f, 0f, clockW, topH, glassTint(26f)
                    )
                    setWeatherBg(
                        ctx, views, accent, appWidgetId, widthDp, heightDp,
                        rightX, 0f, 1f - rightX, topH
                    )
                    setGlassBg(
                        ctx, views, R.id.widget_tile_battery_bg,
                        R.drawable.widget_tile_bg,
                        appWidgetId, widthDp, heightDp,
                        0f, bottomY, clockW, 1f - bottomY, glassTint(26f)
                    )
                    setGlassBg(
                        ctx, views, R.id.widget_tile_range_bg,
                        R.drawable.widget_tile_bg,
                        appWidgetId, widthDp, heightDp,
                        rightX, bottomY, 1f - rightX, 1f - bottomY,
                        glassTint(26f)
                    )
                }
                else -> setGlassBg(
                    ctx, views, R.id.widget_bg, R.drawable.widget_summary_bg,
                    appWidgetId, widthDp, heightDp,
                    0f, 0f, 1f, 1f, glassTint(24f)
                )
            }
        }

        // ---- Dynamic accent (follows wallpaper, never locked) ----

        private data class Accent(
            val light: Int, val date: Int, val tileStart: Int, val tileEnd: Int
        )

        /**
         * Single accent source: ThemePrefs.accentColor() reads the
         * system dynamic color (system_accent1_600, Wallpaper & style)
         * with WallpaperColors fallback — the same source settings
         * uses, no second source of truth. Derived tones:
         * - light: HSV value raised to >= 0.85, saturation capped 0.55,
         *   readable as date/ring on the dark tile.
         * - tileStart: accent darkened (x0.9 steps) until relative
         *   luminance <= 0.16, i.e. white text contrast >= ~5:1
         *   (WCAG: (1.05)/(L+0.05)); tileEnd is tileStart x0.55.
         * A near-gray accent stays gray (neutral), which is the safe
         * fallback for gray wallpapers.
         */
        private fun accentColors(ctx: Context): Accent {
            val base = ThemePrefs.accentColor(ctx)
            val hsv = FloatArray(3)
            Color.colorToHSV(base, hsv)
            val light = Color.HSVToColor(
                floatArrayOf(hsv[0], minOf(hsv[1], 0.55f), maxOf(hsv[2], 0.85f))
            )
            // v0.5.16: date text sits on thin glass over bright
            // wallpaper; the accent at V=0.85/S=0.55 (blue on blue
            // sky) was hard to read. Date variant: full value,
            // saturation capped low so it stays near-white while
            // still following the wallpaper hue.
            val date = Color.HSVToColor(
                floatArrayOf(hsv[0], minOf(hsv[1], 0.30f), 1.0f)
            )
            var start = base
            var guard = 0
            while (luminance(start) > 0.16 && guard++ < 40) {
                start = scaleRgb(start, 0.9f)
            }
            return Accent(light, date, start, scaleRgb(start, 0.55f))
        }

        private fun scaleRgb(color: Int, f: Float): Int = Color.rgb(
            (Color.red(color) * f).toInt().coerceIn(0, 255),
            (Color.green(color) * f).toInt().coerceIn(0, 255),
            (Color.blue(color) * f).toInt().coerceIn(0, 255)
        )

        /** WCAG relative luminance. */
        private fun luminance(color: Int): Double {
            fun lin(c: Int): Double {
                val v = c / 255.0
                return if (v <= 0.03928) v / 12.92
                else Math.pow((v + 0.055) / 1.055, 2.4)
            }
            return 0.2126 * lin(Color.red(color)) +
                0.7152 * lin(Color.green(color)) +
                0.0722 * lin(Color.blue(color))
        }

        // Bitmaps are cached by their inputs; the per-minute tick
        // re-renders only when percent or accent actually changed.
        private var ringCacheKey: Long = -1
        private var ringCache: Bitmap? = null
        private var tileCacheKey: Long = -1
        private var tileCache: Bitmap? = null

        /** Battery ring with centered percent (RemoteViews has no conic gradient). */
        private fun batteryRing(pct: Int, color: Int): Bitmap {
            val key = (pct.toLong() shl 32) or (color.toLong() and 0xFFFFFFFFL)
            ringCache?.let { if (key == ringCacheKey) return it }
            val size = 192
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val stroke = size * 0.11f
            val rect = RectF(stroke / 2, stroke / 2, size - stroke / 2, size - stroke / 2)
            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                this.color = Color.argb(46, 255, 255, 255)
            }
            canvas.drawArc(rect, 0f, 360f, false, track)
            val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
                this.color = color
            }
            canvas.drawArc(rect, -90f, 360f * pct / 100f, false, arc)
            val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.WHITE
                textSize = size * 0.30f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val y = size / 2f - (text.descent() + text.ascent()) / 2f
            canvas.drawText("$pct%", size / 2f, y, text)
            ringCacheKey = key
            ringCache = bmp
            return bmp
        }

        /**
         * Weather tile: rounded accent gradient (fitXY in layout).
         * v0.5.15 glass: accent at 43% alpha so the wallpaper
         * shows through like the other tiles, brighter stroke,
         * soft top highlight. Accent still follows wallpaper.
         */
        private fun weatherTile(accent: Accent): Bitmap {
            val key = (accent.tileStart.toLong() shl 32) or
                (accent.tileEnd.toLong() and 0xFFFFFFFFL)
            tileCache?.let { if (key == tileCacheKey) return it }
            val w = 480
            val h = 420
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    Color.argb(110, Color.red(accent.tileStart),
                        Color.green(accent.tileStart),
                        Color.blue(accent.tileStart)),
                    Color.argb(90, Color.red(accent.tileEnd),
                        Color.green(accent.tileEnd),
                        Color.blue(accent.tileEnd)),
                    Shader.TileMode.CLAMP
                )
            }
            // Radius proportional so fitXY stretch stays ~26dp.
            canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 72f, 72f, paint)
            val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h * 0.45f,
                    Color.argb(46, 255, 255, 255),
                    Color.argb(0, 255, 255, 255),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 72f, 72f, highlight)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.argb(140, 255, 255, 255)
            }
            canvas.drawRoundRect(
                RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f), 72f, 72f, strokePaint
            )
            tileCacheKey = key
            tileCache = bmp
            return bmp
        }

        private fun greeting(): String =
            when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
                in 4..10 -> "Selamat pagi"
                in 11..14 -> "Selamat siang"
                in 15..18 -> "Selamat sore"
                else -> "Selamat malam"
            }

        private fun iconFor(code: Int): Int = when (code) {
            0 -> R.drawable.ic_weather_sun
            1 -> R.drawable.ic_weather_cloud_sun
            2, 3 -> R.drawable.ic_weather_cloud
            45, 48 -> R.drawable.ic_weather_fog
            51, 53, 55, 56, 57 -> R.drawable.ic_weather_drizzle
            61, 63, 65, 66, 67, 80, 81, 82 -> R.drawable.ic_weather_rain
            71, 73, 75, 77, 85, 86 -> R.drawable.ic_weather_snow
            95, 96, 99 -> R.drawable.ic_weather_thunder
            else -> R.drawable.ic_weather_cloud
        }

        /** percent (-1 unknown) to charging. */
        private fun battery(ctx: Context): Pair<Int, Boolean> {
            val intent = ctx.registerReceiver(
                null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            ) ?: return -1 to false
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level < 0 || scale <= 0) return -1 to false
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            return (level * 100 / scale) to charging
        }

        private fun lastLocation(ctx: Context): Location? {
            val lm = ctx.getSystemService(LocationManager::class.java)
                ?: return null
            var best: Location? = null
            for (provider in lm.getProviders(true)) {
                try {
                    val loc = lm.getLastKnownLocation(provider) ?: continue
                    if (best == null || loc.time > best.time) best = loc
                } catch (e: SecurityException) {
                    return null
                }
            }
            val fresh = best != null &&
                System.currentTimeMillis() - best.time < 60 * 60 * 1000L
            if (fresh) return best
            // Ask for one coarse fix; bounded wait on this thread.
            val provider = when {
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                    LocationManager.NETWORK_PROVIDER
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                    LocationManager.GPS_PROVIDER
                else -> return best
            }
            val latch = CountDownLatch(1)
            var result: Location? = null
            try {
                lm.getCurrentLocation(provider, null, ctx.mainExecutor) { loc ->
                    result = loc
                    latch.countDown()
                }
            } catch (e: SecurityException) {
                return best
            }
            latch.await(10, TimeUnit.SECONDS)
            return result ?: best
        }

        private fun fetchWeather(ctx: Context): Weather? {
            val loc = lastLocation(ctx) ?: return null
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${loc.latitude}&longitude=${loc.longitude}" +
                "&current=temperature_2m,relative_humidity_2m,weather_code," +
                "wind_speed_10m&daily=temperature_2m_max,temperature_2m_min" +
                "&forecast_days=1&timezone=auto"
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            try {
                if (conn.responseCode != 200) return null
                val body = conn.inputStream.bufferedReader().readText()
                val root = JSONObject(body)
                val current = root.getJSONObject("current")
                val daily = root.optJSONObject("daily")
                val temp = Math.round(current.getDouble("temperature_2m")).toInt()
                fun dailyInt(key: String, fallback: Int): Int = try {
                    Math.round(daily!!.getJSONArray(key).getDouble(0)).toInt()
                } catch (e: Exception) {
                    fallback
                }
                return Weather(
                    temp = temp,
                    code = current.getInt("weather_code"),
                    city = cityName(ctx, loc),
                    max = dailyInt("temperature_2m_max", temp),
                    min = dailyInt("temperature_2m_min", temp),
                    humidity = current.optInt("relative_humidity_2m", 0),
                    wind = Math.round(current.optDouble("wind_speed_10m", 0.0)).toInt()
                )
            } finally {
                conn.disconnect()
            }
        }

        @Suppress("DEPRECATION")
        private fun cityName(ctx: Context, loc: Location): String? {
            return try {
                val addresses = Geocoder(ctx, Locale("id", "ID"))
                    .getFromLocation(loc.latitude, loc.longitude, 1)
                val a = addresses?.firstOrNull() ?: return null
                shortenPlace(
                    a.locality ?: a.subLocality ?: a.subAdminArea ?: a.adminArea
                )
            } catch (e: Exception) {
                null
            }
        }

        /**
         * "Kecamatan Pulokulon" -> "Pulokulon": the administrative
         * prefix is what got ellipsized in the widget, the core name
         * is the part worth showing.
         */
        private fun shortenPlace(name: String?): String? {
            if (name.isNullOrBlank()) return null
            val prefixes = listOf(
                "Kecamatan ", "Kec. ", "Kabupaten ", "Kab. ",
                "Kota Administrasi ", "Kota ", "Kelurahan ", "Desa "
            )
            var out = name.trim()
            for (prefix in prefixes) {
                if (out.startsWith(prefix, ignoreCase = true)) {
                    out = out.substring(prefix.length).trim()
                    break
                }
            }
            return out.ifBlank { null }
        }

        /** WMO weather codes (Open-Meteo) in Indonesian. */
        private fun conditionText(code: Int): String = when (code) {
            0 -> "Cerah"
            1 -> "Cerah berawan"
            2 -> "Berawan"
            3 -> "Mendung"
            45, 48 -> "Berkabut"
            51, 53, 55 -> "Gerimis"
            56, 57 -> "Gerimis beku"
            61 -> "Hujan ringan"
            63 -> "Hujan"
            65 -> "Hujan lebat"
            66, 67 -> "Hujan beku"
            71, 73, 75, 77 -> "Salju"
            80 -> "Hujan lokal ringan"
            81 -> "Hujan lokal"
            82 -> "Hujan lokal lebat"
            85, 86 -> "Hujan salju"
            95 -> "Badai petir"
            96, 99 -> "Badai petir beres"
            else -> "Cuaca"
        }
    }
}
