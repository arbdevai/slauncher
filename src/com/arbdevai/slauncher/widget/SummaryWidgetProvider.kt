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
import android.widget.RemoteViews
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
            Intent.ACTION_TIMEZONE_CHANGED -> {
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
                mgr.updateAppWidget(id, buildViews(ctx, w, h))
            }
        }

        private data class Weather(
            val temp: Int, val code: Int, val city: String?,
            val max: Int, val min: Int, val humidity: Int, val wind: Int
        )

        private fun buildViews(ctx: Context, widthDp: Int, heightDp: Int): RemoteViews {
            // Layout by actual widget size (options), so content fills
            // the card at every span instead of stacking at the top.
            val layout = when {
                widthDp < 250 || heightDp < 120 -> R.layout.widget_summary_small
                heightDp >= 240 -> R.layout.widget_summary_large
                else -> R.layout.widget_summary
            }
            val views = RemoteViews(ctx.packageName, layout)
            val small = layout == R.layout.widget_summary_small
            val dateFmt = if (small) "EEE, d MMM" else "EEEE, d MMMM yyyy"
            views.setTextViewText(
                R.id.widget_date,
                SimpleDateFormat(dateFmt, Locale("id", "ID")).format(Date())
            )
            if (!small) {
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
            if (small) {
                val line = if (hasWeather) {
                    if (city != null) "$temp\u00B0 $cond \u00B7 $city"
                    else "$temp\u00B0 $cond"
                } else cond
                views.setTextViewText(R.id.widget_weather_line, line)
            } else {
                views.setTextViewText(
                    R.id.widget_weather_temp,
                    if (hasWeather) "$temp\u00B0" else "\u2014\u00B0"
                )
                views.setTextViewText(R.id.widget_weather_cond, cond)
                views.setTextViewText(R.id.widget_weather_city, city ?: "")
                val (pct, charging) = battery(ctx)
                views.setTextViewText(
                    R.id.widget_battery,
                    if (pct < 0) "\u2014"
                    else if (charging) "$pct% \u00B7 Mengisi" else "$pct%"
                )
                views.setProgressBar(
                    R.id.widget_battery_bar, 100, pct.coerceAtLeast(0), false
                )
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
                        "Lembap ${prefs.getInt(KEY_HUMIDITY, 0)}% \u00B7 " +
                            "Angin ${prefs.getInt(KEY_WIND, 0)} km/j"
                    } else ""
                )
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
