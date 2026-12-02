package com.arbdevai.slauncher.core.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Cache ikon hasil render di penyimpanan internal aplikasi.
 *
 * Satu entri per kombinasi aplikasi, versionCode, icon pack aktif, dan
 * ukuran render. File disimpan sebagai PNG di direktori `icon_cache`
 * dalam filesDir. Nama file hanyalah hash hex; tidak ada path absolut
 * yang disimpan di mana pun. Seluruh akses diserialisasi dengan [Mutex]
 * dan berjalan di dispatcher IO.
 */
@Singleton
class IconCache @Inject constructor(
    @ApplicationContext context: Context
) {

    private val cacheDir = File(context.filesDir, CACHE_DIR_NAME).apply {
        if (!exists()) mkdirs()
    }

    private val mutex = Mutex()

    /**
     * Terakhir kali [trimToSize] benar-benar memindai direktori.
     * Pemindaian penuh (listFiles + jumlah ukuran) dibatasi paling
     * cepat 30 detik sekali: tanpa throttle, setiap cache miss ikon
     * memicu satu pemindaian direktori, padahal isi cache hanya
     * berubah satu file per miss.
     */
    private val lastTrimMs = AtomicLong(0L)

    /**
     * Kunci cache untuk satu ikon hasil render: SHA-256 hex dari
     * `"v<versi>|$packageName|$versionCode|$iconPack|$sizePx"`.
     * Icon pack null diwakili string kosong sehingga pergantian pack
     * menghasilkan kunci yang berbeda.
     *
     * Versi kunci ([CACHE_KEY_VERSION]) naik setiap kali tampilan render
     * ikon berubah (v2 = plate kaca translusen Wave 3, menggantikan plate
     * solid v1; v4 = isi ikon di-mask ke squircle, menggantikan isi
     * persegi mentah v3; v5 = ikon bertema — background AdaptiveIcon
     * dibuang, hanya glyph; background legacy seragam di-key out;
     * border + sheen plate jadi lime, menggantikan putih v4):
     * bitmap lama di disk tidak pernah kena-hit lagi karena
     * kuncinya berbeda, dan terhapus sendiri oleh [trimToSize] sebagai
     * file tertua saat total cache melewati batas. Tidak ada migrasi dan
     * tidak ada clear penuh — ikon di-render ulang secara malas, satu per
     * satu, saat tampil di layar setelah update.
     */
    fun cacheKey(
        packageName: String,
        versionCode: Long,
        iconPack: String?,
        sizePx: Int
    ): String {
        val raw = "$CACHE_KEY_VERSION|$packageName|$versionCode|${iconPack.orEmpty()}|$sizePx"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
    }

    /**
     * Membaca bitmap dari cache. Mengembalikan null bila tidak ada entri
     * untuk [key] atau file tidak bisa di-decode.
     */
    suspend fun get(key: String): Bitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val file = File(cacheDir, "$key.$FILE_EXTENSION")
            if (!file.exists()) return@withLock null
            try {
                BitmapFactory.decodeFile(file.absolutePath)
            } catch (e: Exception) {
                null
            }
        }
    }

    /**
     * Menyimpan [bitmap] ke cache di bawah [key] sebagai PNG.
     * Menimpa entri yang sudah ada dengan kunci yang sama.
     */
    suspend fun put(key: String, bitmap: Bitmap) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val file = File(cacheDir, "$key.$FILE_EXTENSION")
            try {
                FileOutputStream(file).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
            } catch (e: Exception) {
                file.delete()
            }
        }
    }

    /**
     * Menghapus file cache tertua (berdasarkan lastModified) sampai total
     * ukuran direktori berada di bawah [maxBytes]. Default 64 MB.
     * Pemindaian dilewati bila pemindaian sebelumnya belum berumur
     * [TRIM_THROTTLE_MS]; cache boleh melewati batas sementara sampai
     * pemindaian berikutnya, selisihnya paling banyak beberapa ikon.
     */
    suspend fun trimToSize(maxBytes: Long = DEFAULT_MAX_BYTES) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (now - lastTrimMs.get() < TRIM_THROTTLE_MS) return@withContext
        lastTrimMs.set(now)
        mutex.withLock {
            val files = cacheDir.listFiles() ?: return@withLock
            var total = files.sumOf { it.length() }
            if (total <= maxBytes) return@withLock
            files.sortedBy { it.lastModified() }.forEach { file ->
                if (total <= maxBytes) return@forEach
                val size = file.length()
                if (file.delete()) total -= size
            }
        }
    }

    /** Menghapus seluruh isi cache. */
    suspend fun clear() = withContext(Dispatchers.IO) {
        mutex.withLock {
            cacheDir.listFiles()?.forEach { it.delete() }
        }
    }

    companion object {
        private const val CACHE_DIR_NAME = "icon_cache"
        private const val FILE_EXTENSION = "png"
        const val DEFAULT_MAX_BYTES: Long = 64L * 1024L * 1024L

        /**
         * Versi skema render ikon, bagian dari kunci cache. Naikkan
         * setiap kali tampilan plate berubah agar bitmap lama tidak
         * pernah dipakai lagi. Riwayat: v1 = plate solid penuh
         * (Fase 1–Wave 2); v2 = plate kaca translusen + border +
         * highlight tepi (Wave 3); v3 = plate kaca alpha 0.48 /
         * sheen 0.12 (v1.1.1); v4 = isi ikon di-mask ke squircle
         * (v1.1.2 Bagian 2/4) — background AdaptiveIcon persegi
         * tidak lagi tampil sebagai kotak di atas plate.
         * v5 = ikon bertema (v1.1.3 Bagian 2/5): background AdaptiveIcon
         * dibuang, hanya glyph; background legacy seragam di-key out;
         * glyph gelap ber-backing terang; border + sheen plate lime.
         * v6 = plate solid opak + border lime tegas (v1.1.4 Bagian 2/3):
         * isi plate alpha 0.48/0.88 -> 1.0, border 0.32/0.38 -> 0.90.
         * v7 = sheen gradien lime dihapus (v1.1.5 Bagian 2/2): plate
         * polos satu warna + border, tanpa gradien apa pun.
         * v8 = icon engine polos (v1.2.0 Bagian 2/6): bitmap mentah hasil
         * render apa adanya — tanpa plate, border, mask squircle,
         * chroma-key, maupun backing glyph; bitmap ber-plate lama tidak
         * boleh kena-hit lagi.
         * v9 = render Volt (v1.4.0 Bagian 2/4): tile squircle solid
         * #1E1E1E + glyph Material Symbols tint lime #C6F135 saat pack
         * Volt aktif; render Sistem/pack eksternal tidak berubah.
         * v10 = logo brand Simple Icons (v1.4.1 Bagian 1/4): 15
         * aplikasi merek ganti glyph generik ke logo brand asli +
         * MLBB keluar dari pemetaan; bitmap Volt v9 tidak boleh
         * kena-hit lagi.
         */
        private const val CACHE_KEY_VERSION = 10

        /** Jeda minimum antar pemindaian penuh direktori cache. */
        private const val TRIM_THROTTLE_MS = 30_000L
    }
}
