package com.arbdevai.slauncher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.android.launcher3.R
import com.arbdevai.slauncher.theme.ThemePrefs
import java.util.Locale
import kotlin.math.abs

/**
 * SLauncher Arus: arus baterai (mA) + daya (Watt), widget terpisah
 * dari Ringkasan. Desain B "Cincin Watt" pilihan user 2026-12-15.
 *
 * Data:
 * - Arus dari BatteryManager.BATTERY_PROPERTY_CURRENT_NOW (µA).
 *   Konvensi tanda sensor beda-beda antar vendor, jadi tanda
 *   tampilan ditentukan status cas baterai: mengisi selalu +,
 *   pemakaian selalu -, besarnya dari nilai absolut sensor.
 * - Voltase/suhu/persen/status dari ACTION_BATTERY_CHANGED sticky.
 * - Watt = |arus A| x voltase V, satu desimal.
 * - Sensor tidak tersedia (Integer.MIN_VALUE) atau 0 terus-menerus
 *   saat tidak penuh ditampilkan jujur, bukan angka palsu.
 *
 * Realtime terbaca (koreksi user 2026-12-15): polling 100 ms
 * terbukti terlalu cepat untuk dibaca mata. Nilai sensor kini
 * ditampilkan apa adanya TANPA smoothing/perataan, diperbarui
 * tiap 500 ms (2x/detik) selama layar nyala dan
 * widget terpasang, dan RemoteViews hanya diperbarui bila nilai
 * tampil berubah (tidak membuang IPC untuk angka yang sama);
 * berhenti total saat layar mati (receiver SCREEN_OFF), langsung
 * jalan lagi saat layar nyala (SCREEN_ON). AlarmManager tidak
 * dipakai karena alarm inexact dibatch sistem dan alarm exact
 * butuh izin khusus — keduanya membuat angka telat.
 *
 * Batas jujurnya: seberapa cepat angka berubah mengikuti fuel
 * gauge HP. BATTERY_PROPERTY_CURRENT_NOW di banyak perangkat hanya
 * berganti nilai sekitar tiap 1 detik (sebagian lebih cepat,
 * sebagian beberapa detik); polling 500 ms memastikan perubahan
 * sensor tampil paling telat 500 ms setelah sensor berubah dan
 * cukup lambat untuk dibaca, tanpa mengklaim sensornya sendiri
 * berubah secepat itu. Beban polling 2x/detik ringan; gambar
 * ulang hanya terjadi saat nilai berubah dan bitmap cincin/latar
 * di-cache. Cincin penuh = 3000 mA (skala dinyatakan di README).
 *
 * v0.5.18: latar semua ukuran memakai bitmap wallpaper buram
 * (WidgetBlur) saat blur aktif, tint gelap alpha 217/204 diturunkan
 * x0.62 jadi 135/126; tanpa blur persis latar v0.5.17. Keadaan
 * blur masuk signature paint, jadi izin/wallpaper/rotasi/posisi
 * berubah langsung menggambar ulang pada tick 500 ms berikutnya
 * (tanpa polling baru); resize lewat onAppWidgetOptionsChanged,
 * wallpaper lewat broadcast yang sudah ada, transisi status blur
 * lewat update eksplisit dari WallpaperBlur. Perilaku data
 * (500 ms, berhenti layar mati, cincin/angka) tidak berubah.
 */
class CurrentWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ensureLoop(ctx)
    }

    override fun onEnabled(ctx: Context) {
        ensureLoop(ctx)
    }

    override fun onDisabled(ctx: Context) {
        stopLoop()
    }

    override fun onAppWidgetOptionsChanged(
        ctx: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        paint(ctx, force = true)
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            Intent.ACTION_WALLPAPER_CHANGED -> {
                paint(ctx, force = true)
                ensureLoop(ctx)
            }
            else -> super.onReceive(ctx, intent)
        }
    }

    companion object {
        private val ID_LOCALE = Locale("id", "ID")
        private const val ZERO_STREAK_LIMIT = 10 // 10 x 500 ms = 5 detik
        private var zeroStreak = 0

        /** Skala cincin: arus sebesar ini = cincin penuh. */
        const val RING_FULL_MA = 3000

        /** Interval polling saat layar nyala: 500 ms (terbaca mata). */
        private const val TICK_MS = 500L

        data class Reading(
            val available: Boolean,
            val milliAmp: Int,      // bertanda: + mengisi, - pemakaian
            val watt: Double,
            val volt: Double,
            val tempC: Double,
            val percent: Int,       // -1 tidak diketahui
            val statusText: String
        )

        // ---- Loop 500 ms, hanya layar nyala ----

        private val handler = Handler(Looper.getMainLooper())
        private var loopRunning = false
        private var screenReceiverRegistered = false
        private var appCtx: Context? = null

        private val tick = object : Runnable {
            override fun run() {
                val ctx = appCtx ?: run { loopRunning = false; return }
                if (!isInteractive(ctx) || widgetIds(ctx).isEmpty()) {
                    loopRunning = false
                    return
                }
                paint(ctx)
                handler.postDelayed(this, TICK_MS)
            }
        }

        private val screenReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_ON -> ensureLoop(context)
                    Intent.ACTION_SCREEN_OFF -> stopLoop()
                }
            }
        }

        private fun isInteractive(ctx: Context): Boolean =
            ctx.getSystemService(PowerManager::class.java)?.isInteractive == true

        private fun widgetIds(ctx: Context): IntArray =
            AppWidgetManager.getInstance(ctx).getAppWidgetIds(
                ComponentName(ctx, CurrentWidgetProvider::class.java)
            )

        private fun ensureLoop(ctx: Context) {
            val app = ctx.applicationContext
            appCtx = app
            if (!screenReceiverRegistered) {
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_SCREEN_OFF)
                }
                ContextCompat.registerReceiver(
                    app, screenReceiver, filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                screenReceiverRegistered = true
            }
            paint(app, force = true)
            if (!loopRunning && isInteractive(app) && widgetIds(app).isNotEmpty()) {
                loopRunning = true
                handler.removeCallbacks(tick)
                handler.postDelayed(tick, TICK_MS)
            }
        }

        private fun stopLoop() {
            handler.removeCallbacks(tick)
            loopRunning = false
        }

        // ---- Data ----

        private val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)

        fun read(ctx: Context): Reading {
            val sticky = ctx.registerReceiver(null, batteryFilter)
            val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
            val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val plugged = sticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            val volt = (sticky?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000.0
            val tempC = (sticky?.getIntExtra(
                BatteryManager.EXTRA_TEMPERATURE, 0
            ) ?: 0) / 10.0

            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING
            val full = status == BatteryManager.BATTERY_STATUS_FULL
            val statusText = when {
                charging -> "\u26A1 MENGISI"
                full -> "\u26A1 PENUH"
                plugged != 0 -> "\u26A1 TERHUBUNG"
                else -> "PEMAKAIAN"
            }

            val bm = ctx.getSystemService(BatteryManager::class.java)
            val microAmp = bm?.getIntProperty(
                BatteryManager.BATTERY_PROPERTY_CURRENT_NOW
            ) ?: Int.MIN_VALUE
            if (microAmp == Int.MIN_VALUE) {
                return Reading(false, 0, 0.0, volt, tempC, percent, statusText)
            }
            val magnitudeMa = abs(microAmp) / 1000
            // Sensor yang selalu 0 (saat tidak penuh) = tidak
            // tersedia di perangkat ini; jangan tampilkan 0 palsu.
            // Penuh memang arus mendekati 0, jadi dikecualikan.
            if (magnitudeMa == 0 && !full) {
                zeroStreak++
                if (zeroStreak >= ZERO_STREAK_LIMIT) {
                    return Reading(false, 0, 0.0, volt, tempC, percent, statusText)
                }
            } else {
                zeroStreak = 0
            }
            val signedMa = if (charging || full || plugged != 0) {
                magnitudeMa
            } else {
                -magnitudeMa
            }
            val watt = magnitudeMa / 1000.0 * volt
            return Reading(true, signedMa, watt, volt, tempC, percent, statusText)
        }

        /** +1.842 / -412 (ribuan titik, format Indonesia). */
        fun formatMa(ma: Int): String {
            val sign = if (ma < 0) "-" else "+"
            return sign + String.format(ID_LOCALE, "%,d", abs(ma))
        }

        /** 7,6 (desimal koma, satu angka). */
        fun formatOneDecimal(v: Double): String =
            String.format(ID_LOCALE, "%.1f", v)

        // ---- Tampilan ----

        private var lastSignature: String? = null

        fun paint(ctx: Context, force: Boolean = false) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = widgetIds(ctx)
            if (ids.isEmpty()) return
            val r = read(ctx)
            val accent = accentLight(ctx)
            // Polling 500 ms, RemoteViews hanya dikirim ulang
            // bila nilai yang tampil benar-benar berubah.
            val signature = listOf(
                ids.joinToString(","), r.available, r.milliAmp,
                Math.round(r.watt * 10), Math.round(r.volt * 10),
                Math.round(r.tempC * 10), r.percent, r.statusText, accent,
                WidgetBlur.signature(ctx, ids)
            ).joinToString("|")
            if (!force && signature == lastSignature) return
            lastSignature = signature
            for (id in ids) {
                val opts = mgr.getAppWidgetOptions(id)
                val w = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
                val h = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180)
                mgr.updateAppWidget(id, buildViews(ctx, id, r, accent, w, h))
            }
        }

        private fun buildViews(
            ctx: Context, appWidgetId: Int, r: Reading, accent: Int,
            widthDp: Int, heightDp: Int
        ): RemoteViews {
            // Layout responsif per rentang ukuran (dp dari options):
            // mini 1x1 (w<=110,h<=130), tegak 1x2 (w<=110,h>130),
            // strip 2x1 (w>110,h<=130), lebar 3x2/4x2 (w>=250),
            // penuh 2x2 selain itu. Semua memakai id yang sama.
            val layout = when {
                widthDp <= 110 && heightDp <= 130 ->
                    R.layout.widget_current_mini
                widthDp <= 110 -> R.layout.widget_current_tall
                heightDp <= 130 -> R.layout.widget_current_strip
                widthDp >= 250 -> R.layout.widget_current_wide
                widthDp < 170 -> R.layout.widget_current_small
                else -> R.layout.widget_current
            }
            val views = RemoteViews(ctx.packageName, layout)
            views.setImageViewBitmap(
                R.id.current_bg,
                backgroundBitmap(ctx, appWidgetId, widthDp, heightDp, accent)
            )
            views.setImageViewBitmap(R.id.current_ring, ringBitmap(r, accent))
            views.setTextViewText(R.id.current_status, r.statusText)
            views.setTextColor(R.id.current_status, accent)
            if (r.available) {
                views.setTextViewText(
                    R.id.current_ma, "${formatMa(r.milliAmp)} mA"
                )
                views.setTextViewText(
                    R.id.current_detail,
                    "${formatOneDecimal(r.volt)} V \u00B7 " +
                        "${formatOneDecimal(r.tempC)}\u00B0C"
                )
            } else {
                views.setTextViewText(R.id.current_ma, "Arus tidak tersedia")
                views.setTextViewText(
                    R.id.current_detail,
                    if (r.percent >= 0) "Baterai ${r.percent}%" else ""
                )
            }
            // Ketuk: pengaturan baterai sistem (intent publik aman).
            val tap = Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val pending = PendingIntent.getActivity(
                ctx, 7, tap,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.current_root, pending)
            return views
        }

        /**
         * Aksen dinamis mengikuti wallpaper (sumber yang sama dengan
         * Ringkasan: ThemePrefs.accentColor), diterangkan agar terbaca
         * di kartu gelap. Tidak ada warna yang dikunci.
         */
        private fun accentLight(ctx: Context): Int {
            val hsv = FloatArray(3)
            Color.colorToHSV(ThemePrefs.accentColor(ctx), hsv)
            return Color.HSVToColor(
                floatArrayOf(hsv[0], minOf(hsv[1], 0.55f), maxOf(hsv[2], 0.85f))
            )
        }

        private var bgCacheKey: Int = 0
        private var bgCache: Bitmap? = null

        /**
         * Kartu gradasi gelap bento radius 26 + stroke aksen.
         * v0.5.18: saat blur aktif, gradasi yang sama (alpha
         * 217/204 -> 135/126) di atas potongan wallpaper buram
         * seukuran widget; bitmap buram di-cache WidgetBlur,
         * jadi tick 500 ms tidak menggambar ulang latar.
         */
        private fun backgroundBitmap(
            ctx: Context, appWidgetId: Int,
            widthDp: Int, heightDp: Int, accent: Int
        ): Bitmap {
            WidgetBlur.background(
                ctx, appWidgetId, widthDp, heightDp, 0f, 0f, 1f, 1f,
                WidgetBlur.Tint(
                    intArrayOf(
                        Color.argb(217, 42, 46, 51),
                        Color.argb(204, 18, 20, 23)
                    ),
                    Color.argb(
                        140, Color.red(accent),
                        Color.green(accent), Color.blue(accent)
                    ),
                    26f
                )
            )?.let { return it }
            bgCache?.let { if (accent == bgCacheKey) return it }
            val w = 480
            val h = 360
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    Color.argb(217, 42, 46, 51),
                    Color.argb(204, 18, 20, 23),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 72f, 72f, paint)
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.argb(
                    140, Color.red(accent), Color.green(accent), Color.blue(accent)
                )
            }
            canvas.drawRoundRect(
                RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f), 72f, 72f, stroke
            )
            bgCacheKey = accent
            bgCache = bmp
            return bmp
        }

        private var ringCacheKey: Long = -1
        private var ringCache: Bitmap? = null

        /**
         * Cincin arus (penuh = RING_FULL_MA) dengan Watt besar dan
         * persen kecil di tengah. Di-cache per nilai tampil, jadi
         * polling 500 ms tidak menggambar ulang bila tidak berubah.
         */
        private fun ringBitmap(r: Reading, accent: Int): Bitmap {
            val wattTenth = if (r.available) Math.round(r.watt * 10) else -1
            val fractionBucket = if (r.available) {
                (abs(r.milliAmp).coerceAtMost(RING_FULL_MA) * 100 / RING_FULL_MA)
            } else 0
            val key = (wattTenth shl 40) or
                (fractionBucket.toLong() shl 32) or
                ((r.percent + 1).toLong() shl 24) or
                (accent.toLong() and 0xFFFFFFL)
            ringCache?.let { if (key == ringCacheKey) return it }
            val size = 256
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val stroke = size * 0.10f
            val rect = RectF(stroke / 2, stroke / 2, size - stroke / 2, size - stroke / 2)
            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                color = Color.argb(46, 255, 255, 255)
            }
            canvas.drawArc(rect, 0f, 360f, false, track)
            if (fractionBucket > 0) {
                val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = stroke
                    strokeCap = Paint.Cap.ROUND
                    color = accent
                }
                canvas.drawArc(rect, -90f, 360f * fractionBucket / 100f, false, arc)
            }
            val wattText = if (r.available) "${formatOneDecimal(r.watt)} W" else "\u2014 W"
            val wattPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = size * 0.21f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(wattText, size / 2f, size * 0.52f, wattPaint)
            if (r.percent >= 0) {
                val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(191, 255, 255, 255)
                    textSize = size * 0.13f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("${r.percent}%", size / 2f, size * 0.68f, pctPaint)
            }
            ringCacheKey = key
            ringCache = bmp
            return bmp
        }
    }
}
