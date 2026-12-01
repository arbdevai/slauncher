package com.arbdevai.slauncher.feature.diagnostics

import android.os.SystemClock
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.collections.ArrayDeque

/**
 * Log aplikasi in-app Slauncher.
 *
 * Aplikasi biasa TIDAK bisa membaca logcat sistem tanpa izin
 * READ_LOGS (izin signature|privileged, tidak diberikan ke aplikasi
 * biasa), jadi yang ditampilkan di layar Diagnostik BUKAN logcat
 * sistem, melainkan log yang dicatat sendiri oleh aplikasi ini:
 * event aplikasi (pengaturan, cadangan, wallpaper, updater lewat
 * hook yang sudah ada) dan — bila pencatatan sentuhan dinyalakan —
 * event sentuhan dari [TouchLogger] yang dicerminkan ke sini.
 *
 * Selalu aktif (bukan sakelar): volumenya rendah karena hanya
 * mencatat event penting aplikasi, bukan tiap frame atau tiap
 * sentuhan mentah. Ring buffer di memori (maksimal [MAX_ENTRIES]
 * entri terakhir) + logcat dengan tag [TAG]. Tidak merekam isi
 * layar, teks, nama aplikasi, atau data pribadi apa pun.
 *
 * Isi buffer bisa dilihat di layar Diagnostik, disalin ke clipboard,
 * dibagikan, atau disimpan sebagai file .txt lewat SAF.
 */
object AppLogger {

    /** Tag logcat untuk semua entri log aplikasi. */
    const val TAG = "SlauncherApp"

    /** Jumlah entri terakhir yang disimpan di ring buffer memori. */
    const val MAX_ENTRIES = 500

    /** Satu entri log aplikasi. */
    data class AppLogEntry(
        val wallTimeMs: Long,
        val uptimeMs: Long,
        val source: String,
        val message: String
    )

    private val lock = Any()
    private val buffer = ArrayDeque<AppLogEntry>()

    /**
     * Mencatat satu entri: masuk ring buffer dan ditulis ke logcat
     * dengan tag [TAG]. Tidak pernah melempar — pemanggil dari jalur
     * sentuhan/UI tidak boleh crash karena pencatatan log.
     */
    fun log(source: String, message: String) {
        try {
            val entry = AppLogEntry(
                wallTimeMs = System.currentTimeMillis(),
                uptimeMs = SystemClock.uptimeMillis(),
                source = source,
                message = message
            )
            synchronized(lock) {
                buffer.addLast(entry)
                while (buffer.size > MAX_ENTRIES) {
                    buffer.removeFirst()
                }
            }
            Log.d(TAG, formatEntry(entry, SimpleDateFormat("HH:mm:ss.SSS", Locale("id"))))
        } catch (_: Exception) {
            // Pencatatan log tidak boleh mengganggu alur utama.
        }
    }

    /** Salinan entri di ring buffer (terlama dulu). */
    fun snapshot(): List<AppLogEntry> {
        synchronized(lock) {
            return buffer.toList()
        }
    }

    /** Jumlah entri yang saat ini tersimpan di ring buffer. */
    fun count(): Int {
        synchronized(lock) {
            return buffer.size
        }
    }

    /** [last] entri terakhir sebagai teks siap tampil/salin/bagikan. */
    fun snapshotText(last: Int = MAX_ENTRIES): String {
        val entries = snapshot().takeLast(last)
        if (entries.isEmpty()) {
            return "Belum ada log aplikasi tercatat."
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

    private fun formatEntry(entry: AppLogEntry, timeFormat: SimpleDateFormat): String {
        val time = timeFormat.format(Date(entry.wallTimeMs))
        return "$time [${entry.source}] ${entry.message}"
    }
}
