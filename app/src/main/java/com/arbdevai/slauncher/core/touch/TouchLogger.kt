package com.arbdevai.slauncher.core.touch

import android.os.SystemClock
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.collections.ArrayDeque

/**
 * Pencatat event sentuhan SEMENTARA untuk diagnosis sentuhan hantu
 * (Wave 4, v1.1.0). Bukan fitur produk — alat diagnosis yang harus
 * DIHAPUS total setelah penyebab ghost touch ketemu (lihat
 * docs/STATE.md bagian "Wave 4", "Cara menghapus logger").
 *
 * Yang dicatat per event: waktu (jam + uptime), handler yang
 * memprosesnya (pointer-observer, nested-scroll, double-tap,
 * recents-tracker, tap-item, tap-folder, tap-search), aksi
 * (press/move/release, buka-drawer, buka-search, arm/fire/disarm,
 * tap, long-press), koordinat x/y bila tersedia, dan detail singkat
 * (mis. kecepatan fling, jumlah pointer). TIDAK merekam isi layar,
 * teks, nama aplikasi, atau data pribadi apa pun.
 *
 * Dua keluaran: logcat dengan tag [TAG] ("SlauncherTouch") dan ring
 * buffer di memori (maksimal [MAX_EVENTS] event terakhir) yang bisa
 * dilihat/diekspor dari Settings.
 *
 * MATI secara default: [log] langsung kembali tanpa kerja apa pun
 * bila [isEnabled] false (nol overhead saat mati — hanya satu baca
 * volatile). Sakelar hidup/mati ada di Settings
 * ("Diagnosis sentuhan (sementara)") dan tersimpan di DataStore
 * (SettingsRepository.touchLoggingEnabled, default false).
 */
object TouchLogger {

    /** Tag logcat untuk semua event sentuhan. */
    const val TAG = "SlauncherTouch"

    /** Jumlah event terakhir yang disimpan di ring buffer memori. */
    const val MAX_EVENTS = 200

    /** Satu event sentuhan yang tercatat. */
    data class TouchLogEntry(
        val wallTimeMs: Long,
        val uptimeMs: Long,
        val handler: String,
        val action: String,
        val x: Float?,
        val y: Float?,
        val detail: String?
    )

    private val lock = Any()
    private val buffer = ArrayDeque<TouchLogEntry>()

    @Volatile
    private var enabled = false

    fun isEnabled(): Boolean = enabled

    /**
     * Menghidupkan/mematikan pencatatan. Mematikan juga mengosongkan
     * ring buffer supaya event lama tidak terbaca sebagai event baru.
     */
    fun setEnabled(value: Boolean) {
        if (enabled == value) return
        enabled = value
        if (!value) {
            clear()
        }
    }

    /**
     * Mencatat satu event. Bila logger mati, langsung kembali tanpa
     * alokasi apa pun. Bila hidup, event masuk ring buffer dan ditulis
     * ke logcat dengan tag [TAG].
     */
    fun log(
        handler: String,
        action: String,
        x: Float? = null,
        y: Float? = null,
        detail: String? = null
    ) {
        if (!enabled) return
        val entry = TouchLogEntry(
            wallTimeMs = System.currentTimeMillis(),
            uptimeMs = SystemClock.uptimeMillis(),
            handler = handler,
            action = action,
            x = x,
            y = y,
            detail = detail
        )
        synchronized(lock) {
            buffer.addLast(entry)
            while (buffer.size > MAX_EVENTS) {
                buffer.removeFirst()
            }
        }
        Log.d(TAG, formatEntry(entry, SimpleDateFormat("HH:mm:ss.SSS", Locale("id"))))
    }

    /** Salinan event di ring buffer (terlama dulu). */
    fun snapshot(): List<TouchLogEntry> {
        synchronized(lock) {
            return buffer.toList()
        }
    }

    /** [last] event terakhir sebagai teks siap tampil/salin. */
    fun snapshotText(last: Int = 50): String {
        val entries = snapshot().takeLast(last)
        if (entries.isEmpty()) {
            return "Belum ada event sentuhan tercatat."
        }
        val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale("id"))
        return entries.joinToString("\n") { entry ->
            formatEntry(entry, timeFormat)
        }
    }

    /** Mengosongkan ring buffer. */
    fun clear() {
        synchronized(lock) {
            buffer.clear()
        }
    }

    private fun formatEntry(entry: TouchLogEntry, timeFormat: SimpleDateFormat): String {
        val time = timeFormat.format(Date(entry.wallTimeMs))
        val position = if (entry.x != null && entry.y != null) {
            " x=${entry.x.toInt()} y=${entry.y.toInt()}"
        } else {
            ""
        }
        val extra = if (entry.detail != null) " ${entry.detail}" else ""
        return "$time uptime=${entry.uptimeMs} ${entry.handler} ${entry.action}$position$extra"
    }
}
