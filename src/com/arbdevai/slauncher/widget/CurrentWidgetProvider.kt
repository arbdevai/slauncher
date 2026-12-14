package com.arbdevai.slauncher.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.widget.RemoteViews
import com.android.launcher3.R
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
 */
class CurrentWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        paint(ctx)
    }

    override fun onAppWidgetOptionsChanged(
        ctx: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        paint(ctx)
    }

    companion object {
        private val ID_LOCALE = Locale("id", "ID")

        /** Skala cincin: arus sebesar ini = cincin penuh. */
        const val RING_FULL_MA = 3000

        data class Reading(
            val available: Boolean,
            val milliAmp: Int,      // bertanda: + mengisi, - pemakaian
            val watt: Double,
            val volt: Double,
            val tempC: Double,
            val percent: Int,       // -1 tidak diketahui
            val statusText: String
        )

        fun read(ctx: Context): Reading {
            val sticky = ctx.registerReceiver(
                null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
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

        fun paint(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(
                ComponentName(ctx, CurrentWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            val r = read(ctx)
            for (id in ids) {
                val opts = mgr.getAppWidgetOptions(id)
                val w = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
                val h = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180)
                mgr.updateAppWidget(id, buildViews(ctx, r, w, h))
            }
        }

        private fun buildViews(
            ctx: Context, r: Reading, widthDp: Int, heightDp: Int
        ): RemoteViews {
            val views = RemoteViews(ctx.packageName, R.layout.widget_current)
            views.setTextViewText(R.id.current_status, r.statusText)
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
            return views
        }
    }
}
