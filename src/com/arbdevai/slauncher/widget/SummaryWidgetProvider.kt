package com.arbdevai.slauncher.widget

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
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
        private const val KEY_WEATHER_TEXT = "weather_text"
        private const val KEY_WEATHER_TS = "weather_ts"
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
                prefs.getLong(KEY_WEATHER_TS, 0L) > WEATHER_CACHE_MS
            if (!stale || !hasLocationPermission(ctx)) {
                done?.invoke()
                return
            }
            thread(name = "slauncher-weather") {
                try {
                    fetchWeather(ctx)?.let { text ->
                        prefs.edit()
                            .putString(KEY_WEATHER_TEXT, text)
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
            val views = buildViews(ctx)
            for (id in ids) mgr.updateAppWidget(id, views)
        }

        private fun buildViews(ctx: Context): RemoteViews {
            val views = RemoteViews(ctx.packageName, R.layout.widget_summary)
            val date = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID"))
                .format(Date())
            views.setTextViewText(R.id.widget_date, date)
            views.setTextViewText(R.id.widget_battery, batteryText(ctx))

            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val cached = prefs.getString(KEY_WEATHER_TEXT, null)
            val weather = when {
                cached != null -> cached
                !hasLocationPermission(ctx) ->
                    "Ketuk untuk izinkan lokasi cuaca"
                else -> "Memuat cuaca…"
            }
            views.setTextViewText(R.id.widget_weather, weather)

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

        private fun batteryText(ctx: Context): String {
            val intent = ctx.registerReceiver(
                null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            ) ?: return "Baterai —"
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level < 0 || scale <= 0) return "Baterai —"
            val pct = level * 100 / scale
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            return if (charging) "Baterai $pct% · Mengisi" else "Baterai $pct%"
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

        private fun fetchWeather(ctx: Context): String? {
            val loc = lastLocation(ctx) ?: return null
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${loc.latitude}&longitude=${loc.longitude}" +
                "&current=temperature_2m,weather_code&timezone=auto"
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            try {
                if (conn.responseCode != 200) return null
                val body = conn.inputStream.bufferedReader().readText()
                val current = JSONObject(body).getJSONObject("current")
                val temp = Math.round(current.getDouble("temperature_2m"))
                val code = current.getInt("weather_code")
                val city = cityName(ctx, loc)
                val condition = conditionText(code)
                return if (city != null) "$temp° $condition · $city"
                else "$temp° $condition"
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
                a.locality ?: a.subAdminArea ?: a.adminArea
            } catch (e: Exception) {
                null
            }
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
