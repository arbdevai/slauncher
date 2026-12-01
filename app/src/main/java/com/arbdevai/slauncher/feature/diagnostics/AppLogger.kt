package com.arbdevai.slauncher.feature.diagnostics

import android.content.Context
import android.os.SystemClock
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.collections.ArrayDeque

/**
 * Log aplikasi in-app Slauncher.
 *
 * Aplikasi biasa TIDAK bisa membaca logcat sistem tanpa izin
 * READ_LOGS (izin signature|privileged, tidak diberikan ke aplikasi
 * biasa), jadi yang ditampilkan di layar Diagnostik BUKAN logcat
 * sistem, melainkan log yang dicatat sendiri oleh aplikasi ini:
 * lifecycle aplikasi, perubahan pengaturan penting, cek pembaruan,
 * kegagalan (wallpaper, cadangan, widget), navigasi layar utama,
 * performa, dan — bila pencatatan sentuhan dinyalakan — event
 * sentuhan dari [TouchLogger] yang dicerminkan ke sini.
 *
 * Selalu aktif (bukan sakelar): volumenya rendah karena hanya
 * mencatat event penting aplikasi, bukan tiap frame atau tiap
 * sentuhan mentah.
 *
 * Dua penyimpanan:
 * - Ring buffer di memori (maksimal [MAX_ENTRIES] entri terakhir).
 * - File berputar di `filesDir/logs/` (`log-0.txt` aktif,
 *   `log-1.txt`/`log-2.txt` lama; masing-masing maksimal
 *   [MAX_FILE_BYTES], total dibatasi ~768 KB) supaya log tidak
 *   hilang saat aplikasi ditutup paksa atau HP restart. Saat
 *   aplikasi dibuka, isi file dimuat kembali ke buffer memori.
 *   Penulisan file berjalan di satu thread latar (executor
 *   single-thread) supaya tidak pernah memblokir main thread;
 *   [log] sendiri tidak pernah melempar.
 *
 * Tidak merekam data sensitif: tidak ada nama file pribadi, isi
 * clipboard, teks pencarian, atau nama aplikasi/paket.
 *
 * Isi buffer bisa dilihat di layar Diagnostik (dengan filter sumber,
 * level, dan pencarian teks), disalin ke clipboard, dibagikan, atau
 * disimpan sebagai file .txt lewat SAF.
 */
object AppLogger {

    /** Tag logcat untuk semua entri log aplikasi. */
    const val TAG = "SlauncherApp"

    /** Jumlah entri terakhir yang disimpan di ring buffer memori. */
    const val MAX_ENTRIES = 500

    /** Ukuran maksimal satu file log sebelum rotasi. */
    const val MAX_FILE_BYTES = 256L * 1024L

    /** Jumlah file log yang disimpan (aktif + lama). */
    const val MAX_LOG_FILES = 3

    /** Nama direktori log di dalam filesDir. */
    const val LOG_DIR_NAME = "logs"

    /** Level keparahan satu entri log. */
    enum class LogLevel(val label: String) {
        INFO("Info"),
        PERINGATAN("Peringatan"),
        ERROR("Error")
    }

    /** Satu entri log aplikasi. */
    data class AppLogEntry(
        val wallTimeMs: Long,
        val uptimeMs: Long,
        val source: String,
        val message: String,
        val level: LogLevel = LogLevel.INFO
    )

    private val lock = Any()
    private val buffer = ArrayDeque<AppLogEntry>()

    /**
     * Executor single-thread untuk semua kerja file (muat, tulis,
     * rotasi, hapus): tugas dieksekusi berurutan sehingga muat awal
     * selalu selesai sebelum tulisan pertama, dan tidak ada dua
     * tulisan yang berebut file yang sama.
     */
    private val fileExecutor = Executors.newSingleThreadExecutor()

    @Volatile
    private var logDir: File? = null

    @Volatile
    private var initialized = false

    /**
     * Menyiapkan penyimpanan file dan memuat log sesi sebelumnya ke
     * buffer memori. Dipanggil sekali dari `SlauncherApp.onCreate`
     * sebelum log lain dicatat. Pemanggilan kedua diabaikan.
     * Pemuatan file berjalan di thread latar; entri lama muncul di
     * layar Diagnostik sesaat setelah aplikasi dibuka.
     */
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val dir = File(context.filesDir, LOG_DIR_NAME)
        logDir = dir
        fileExecutor.execute {
            try {
                dir.mkdirs()
                val loaded = loadFromFiles(dir)
                if (loaded.isNotEmpty()) {
                    synchronized(lock) {
                        // Entri lama disisipkan di depan (terlama dulu)
                        // lalu buffer dipangkas dari depan supaya yang
                        // tersisa adalah MAX_ENTRIES entri terbaru.
                        for (entry in loaded.reversed()) {
                            buffer.addFirst(entry)
                        }
                        while (buffer.size > MAX_ENTRIES) {
                            buffer.removeFirst()
                        }
                    }
                }
            } catch (_: Exception) {
                // Log lama tidak terbaca: aplikasi tetap jalan dengan
                // buffer kosong; kegagalan tidak boleh mengganggu start.
            }
        }
    }

    /**
     * Mencatat satu entri: masuk ring buffer, ditulis ke logcat
     * dengan tag [TAG], dan ditambahkan ke file log di thread latar.
     * Tidak pernah melempar — pemanggil dari jalur sentuhan/UI tidak
     * boleh crash karena pencatatan log. Level default INFO supaya
     * semua pemanggil lama (`log(sumber, pesan)`) tetap kompilasi.
     */
    fun log(source: String, message: String, level: LogLevel = LogLevel.INFO) {
        try {
            val entry = AppLogEntry(
                wallTimeMs = System.currentTimeMillis(),
                uptimeMs = SystemClock.uptimeMillis(),
                source = source,
                message = message,
                level = level
            )
            synchronized(lock) {
                buffer.addLast(entry)
                while (buffer.size > MAX_ENTRIES) {
                    buffer.removeFirst()
                }
            }
            val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale("id"))
            when (level) {
                LogLevel.INFO -> Log.d(TAG, formatEntry(entry, timeFormat))
                LogLevel.PERINGATAN -> Log.w(TAG, formatEntry(entry, timeFormat))
                LogLevel.ERROR -> Log.e(TAG, formatEntry(entry, timeFormat))
            }
            appendToFile(entry)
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
        return formatEntries(snapshot().takeLast(last))
    }

    /** Daftar entri sebagai teks (terlama dulu), siap tampil. */
    fun formatEntries(entries: List<AppLogEntry>): String {
        if (entries.isEmpty()) {
            return "Belum ada log aplikasi tercatat."
        }
        val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale("id"))
        return entries.joinToString("\n") { entry ->
            formatEntry(entry, timeFormat)
        }
    }

    /**
     * Mengosongkan ring buffer DAN menghapus semua file log, supaya
     * layar Diagnostik dan file konsisten setelah "Bersihkan".
     * Entri yang dicatat sesudahnya masuk ke file baru yang kosong.
     */
    fun clear() {
        synchronized(lock) {
            buffer.clear()
        }
        val dir = logDir
        if (dir != null) {
            fileExecutor.execute {
                try {
                    for (index in 0 until MAX_LOG_FILES) {
                        File(dir, logFileName(index)).delete()
                    }
                } catch (_: Exception) {
                    // Hapus file gagal: buffer sudah kosong, layar
                    // tetap konsisten; file lama terhapus oleh rotasi.
                }
            }
        }
    }

    private fun formatEntry(entry: AppLogEntry, timeFormat: SimpleDateFormat): String {
        val time = timeFormat.format(Date(entry.wallTimeMs))
        // Level hanya ditulis bila bukan INFO, supaya baris INFO
        // tetap ringkas seperti format lama.
        val levelPart = if (entry.level == LogLevel.INFO) {
            ""
        } else {
            " [${entry.level.name}]"
        }
        return "$time [${entry.source}]$levelPart ${entry.message}"
    }

    private fun logFileName(index: Int): String = "log-$index.txt"

    /** Menjadwalkan penulisan satu entri ke file log aktif. */
    private fun appendToFile(entry: AppLogEntry) {
        val dir = logDir ?: return
        fileExecutor.execute {
            try {
                dir.mkdirs()
                val current = File(dir, logFileName(0))
                if (current.exists() && current.length() >= MAX_FILE_BYTES) {
                    rotate(dir)
                }
                current.appendText(serializeEntry(entry) + "\n", Charsets.UTF_8)
            } catch (_: Exception) {
                // Gagal tulis file: entri tetap ada di buffer memori
                // dan logcat; pencatatan tidak boleh mengganggu aplikasi.
            }
        }
    }

    /**
     * Rotasi: log-1.txt -> log-2.txt (file tertua dibuang),
     * log-0.txt -> log-1.txt; tulisan berikutnya membuat log-0.txt
     * baru yang kosong.
     */
    private fun rotate(dir: File) {
        File(dir, logFileName(MAX_LOG_FILES - 1)).delete()
        for (index in MAX_LOG_FILES - 2 downTo 1) {
            val older = File(dir, logFileName(index))
            val newer = File(dir, logFileName(index - 1))
            if (newer.exists()) {
                newer.renameTo(older)
            }
        }
    }

    /**
     * Satu entri jadi satu baris file: `wallTimeMs<TAB>LEVEL<TAB>sumber
     * <TAB>pesan`. Pesan dibersihkan dari newline/tab supaya satu
     * entri selalu tepat satu baris dan bisa dibaca kembali.
     */
    private fun serializeEntry(entry: AppLogEntry): String {
        val cleanMessage = entry.message
            .replace('\n', ' ')
            .replace('\r', ' ')
            .replace('\t', ' ')
        val cleanSource = entry.source.replace('\t', ' ').replace('\n', ' ')
        return "${entry.wallTimeMs}\t${entry.level.name}\t$cleanSource\t$cleanMessage"
    }

    /** Membaca semua file log (tertua dulu) menjadi daftar entri. */
    private fun loadFromFiles(dir: File): List<AppLogEntry> {
        val loaded = ArrayList<AppLogEntry>()
        for (index in MAX_LOG_FILES - 1 downTo 0) {
            val file = File(dir, logFileName(index))
            if (!file.exists()) continue
            try {
                file.bufferedReader(Charsets.UTF_8).useLines { lines ->
                    for (line in lines) {
                        parseEntry(line)?.let { loaded.add(it) }
                    }
                }
            } catch (_: Exception) {
                // Satu file rusak dilewati; file lain tetap dibaca.
            }
        }
        return loaded
    }

    /** Mengurai satu baris file log; null bila baris tidak valid. */
    private fun parseEntry(line: String): AppLogEntry? {
        val parts = line.split("\t", limit = 4)
        if (parts.size < 4) return null
        val wallTimeMs = parts[0].toLongOrNull() ?: return null
        val level = try {
            LogLevel.valueOf(parts[1])
        } catch (_: IllegalArgumentException) {
            LogLevel.INFO
        }
        return AppLogEntry(
            wallTimeMs = wallTimeMs,
            uptimeMs = 0L,
            source = parts[2],
            message = parts[3],
            level = level
        )
    }
}
