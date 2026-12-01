package com.arbdevai.slauncher.data.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import android.view.WindowManager
import androidx.core.graphics.drawable.toBitmap
import com.arbdevai.slauncher.data.settings.SettingsRepository
import com.arbdevai.slauncher.data.settings.WALLPAPER_BUILTIN_GRAPHITE
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_BUILTIN
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_CUSTOM
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_SYSTEM
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Satu wallpaper bawaan: gradien netral dua warna yang digenerate di
 * kode (tanpa aset gambar). Semua warna true neutral (R = G = B).
 */
data class BuiltinWallpaper(
    val id: String,
    val label: String,
    val topColor: Int,
    val bottomColor: Int
)

/** Status wallpaper aktif yang dipakai WallpaperBackground. */
data class WallpaperState(
    val bitmap: Bitmap? = null,
    /** Luminance rata-rata wallpaper (ruang gamma sRGB, 0..1). Null bila tidak ada wallpaper. */
    val luminance: Float? = null,
    val source: String = WALLPAPER_SOURCE_SYSTEM,
    /** True bila luminance di atas ambang terang: kaca + scrim menyesuaikan. */
    val isLight: Boolean = false
)

/** Entry point Hilt untuk WallpaperBackground (pola yang sama dengan WidgetArea/AppIcon). */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WallpaperEntryPoint {
    fun wallpaperRepository(): WallpaperRepository
}

/**
 * Memuat dan menyediakan wallpaper aktif untuk Home/Search.
 *
 * Sumber (dipilih di Settings, tersimpan di DataStore):
 * - sistem: drawable WallpaperManager sistem.
 * - bawaan: gradien netral yang digenerate di kode.
 * - sendiri: gambar pengguna (SAF), disimpan di filesDir/wallpaper/custom.jpg.
 *
 * Picker ini HANYA mengubah latar di dalam Slauncher, tidak pernah
 * memanggil WallpaperManager.setBitmap — jadi izin SET_WALLPAPER
 * tidak dibutuhkan dan tidak ditambahkan ke manifest.
 *
 * Diagnosis wallpaper hitam (screenshot user 2026-12-01): kode lama
 * memanggil `drawable?.toBitmap()` tanpa ukuran. Bila drawable sistem
 * punya intrinsic size -1 (atau bukan BitmapDrawable),
 * `toBitmap()` melempar IllegalArgumentException dan runCatching
 * mengembalikan null, sehingga WallpaperBackground jatuh ke warna
 * latar tema (hitam OLED) — persis yang terlihat di screenshot.
 * Perbaikan di sini: ukuran piksel layar eksplisit, `toBitmap(w, h)`
 * yang me-render drawable apa pun lewat Canvas, plus jalur cadangan
 * lewat getWallpaperFile + decode dengan inSampleSize. Setiap
 * kegagalan dicatat Log.d agar bisa dikonfirmasi di HP.
 */
@Singleton
class WallpaperRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val loadGeneration = AtomicInteger(0)

    private val _wallpaperState = MutableStateFlow(WallpaperState())
    val wallpaperState: StateFlow<WallpaperState> = _wallpaperState.asStateFlow()

    init {
        scope.launch {
            settingsRepository.settings
                .map { settings -> settings.wallpaperSource to settings.wallpaperBuiltinId }
                .distinctUntilChanged()
                .collect { (source, builtinId) ->
                    reload(source, builtinId)
                }
        }
    }

    /** Daftar wallpaper bawaan untuk picker di Settings. */
    fun builtinWallpapers(): List<BuiltinWallpaper> = BUILTIN_WALLPAPERS

    /**
     * Menyalin gambar pengguna (URI SAF) ke filesDir sebagai
     * custom.jpg (JPEG kualitas 85, diskalakan ke ukuran layar agar
     * file tidak membengkak). Mengembalikan false bila gagal dibaca
     * atau didekode. Sumber wallpaper TIDAK diubah di sini — pemanggil
     * (SettingsViewModel) yang memanggil setWallpaperSource("custom")
     * setelah salinan berhasil.
     */
    fun saveCustomWallpaper(uri: Uri): Boolean {
        return runCatching {
            val (width, height) = screenSizePx()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                Log.d(TAG, "custom wallpaper: tidak bisa membaca ukuran gambar")
                return@runCatching false
            }
            val sampleSize = highestOneBit(
                maxOf(1, bounds.outWidth / width, bounds.outHeight / height)
            )
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            } ?: return@runCatching false
            val dir = File(context.filesDir, CUSTOM_WALLPAPER_DIR).apply { mkdirs() }
            val file = File(dir, CUSTOM_WALLPAPER_FILE)
            FileOutputStream(file).use { out ->
                decoded.compress(Bitmap.CompressFormat.JPEG, CUSTOM_JPEG_QUALITY, out)
            }
            Log.d(TAG, "custom wallpaper tersimpan: ${file.length()} byte, " +
                "asli ${bounds.outWidth}x${bounds.outHeight}, sample $sampleSize")
            true
        }.getOrElse { e ->
            Log.d(TAG, "custom wallpaper gagal disimpan: ${e.message}")
            false
        }
    }

    /** True bila file wallpaper sendiri masih ada di filesDir. */
    fun hasCustomWallpaper(): Boolean {
        return File(File(context.filesDir, CUSTOM_WALLPAPER_DIR), CUSTOM_WALLPAPER_FILE)
            .exists()
    }

    private suspend fun reload(source: String, builtinId: String) {
        val loadStartMs = SystemClock.uptimeMillis()
        val generation = loadGeneration.incrementAndGet()
        val bitmap = when (source) {
            WALLPAPER_SOURCE_BUILTIN -> loadBuiltinWallpaper(builtinId)
            WALLPAPER_SOURCE_CUSTOM -> loadCustomWallpaper() ?: run {
                // File sendiri hilang (misal data dibersihkan): jatuh
                // ke wallpaper sistem, bukan hitam.
                Log.d(TAG, "custom wallpaper tidak ditemukan, fallback ke sistem")
                AppLogger.log(
                    "wallpaper",
                    "Wallpaper sendiri tidak ditemukan, kembali ke sistem.",
                    AppLogger.LogLevel.PERINGATAN
                )
                loadSystemWallpaper()
            }
            else -> loadSystemWallpaper()
        }
        // Muat ulang lain sudah dimulai selagi yang ini berjalan:
        // hasil lama dibuang supaya tidak menimpa pilihan terbaru.
        if (generation != loadGeneration.get()) return
        val luminance = bitmap?.let { calculateLuminance(it) }
        _wallpaperState.value = WallpaperState(
            bitmap = bitmap,
            luminance = luminance,
            source = source,
            isLight = luminance != null && luminance > LIGHT_LUMINANCE_THRESHOLD
        )
        Log.d(TAG, "wallpaper aktif: source=$source luminance=$luminance " +
            "bitmap=${bitmap?.width}x${bitmap?.height}")
        AppLogger.log(
            "performa",
            "wallpaper: source=$source ${bitmap?.width}x${bitmap?.height} " +
                "dalam ${SystemClock.uptimeMillis() - loadStartMs} ms"
        )
        if (bitmap == null) {
            AppLogger.log(
                "wallpaper",
                "Wallpaper gagal dimuat (source=$source), memakai latar tema.",
                AppLogger.LogLevel.ERROR
            )
        }
    }

    /**
     * Wallpaper sistem dengan ukuran piksel layar eksplisit.
     * Jalur 1: drawable.toBitmap(lebar, tinggi) — me-render drawable
     * apa pun (termasuk non-bitmap / intrinsic -1) lewat Canvas.
     * Jalur 2 (cadangan): getWallpaperFile(FLAG_SYSTEM) + decode
     * dengan inSampleSize ke ukuran layar.
     */
    private fun loadSystemWallpaper(): Bitmap? {
        val (width, height) = screenSizePx()
        val wallpaperManager = WallpaperManager.getInstance(context)
        // try/catch biasa (bukan runCatching): validator pre-flight
        // salah membaca `runCatching { ... }.getOrNull()` sebagai
        // Result saat propertinya diakses di bawah.
        val drawable: Drawable? = try {
            wallpaperManager.drawable
        } catch (e: Exception) {
            Log.d(TAG, "wallpaper sistem: get drawable gagal: ${e.message}")
            null
        }
        Log.d(TAG, "wallpaper sistem: drawable=" +
            "${drawable?.javaClass?.simpleName} " +
            "intrinsic=${drawable?.intrinsicWidth}x${drawable?.intrinsicHeight} " +
            "target=${width}x${height}")
        if (drawable != null) {
            // toBitmap(w, h) adalah fungsi EKSTENSI pada Drawable —
            // dipanggil sebagai drawable.toBitmap(w, h), BUKAN sebagai
            // fungsi biasa toBitmap(drawable, w, h) (tidak ada fungsi
            // seperti itu; CI gagal "Unresolved reference 'toBitmap'").
            val bitmap: Bitmap? = try {
                drawable.toBitmap(width, height)
            } catch (e: Exception) {
                Log.d(TAG, "wallpaper sistem: toBitmap(w,h) gagal: ${e.message}")
                null
            }
            if (bitmap != null) return bitmap
        } else {
            Log.d(TAG, "wallpaper sistem: drawable null")
        }
        val fileBitmap = runCatching {
            wallpaperManager.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.use { pfd ->
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor, null, options)
                if (options.outWidth <= 0 || options.outHeight <= 0) return@use null
                val sampleSize = highestOneBit(
                    maxOf(1, options.outWidth / width, options.outHeight / height)
                )
                BitmapFactory.decodeFileDescriptor(
                    pfd.fileDescriptor,
                    null,
                    BitmapFactory.Options().apply { inSampleSize = sampleSize }
                )
            }
        }.getOrElse { e ->
            Log.d(TAG, "wallpaper sistem: getWallpaperFile gagal: ${e.message}")
            null
        }
        if (fileBitmap == null) {
            Log.d(TAG, "wallpaper sistem: kedua jalur gagal, fallback latar tema")
        }
        return fileBitmap
    }

    /**
     * Wallpaper bawaan: gradien vertikal netral seukuran layar.
     * Gradiennya murni vertikal (tiap kolom piksel identik), jadi
     * bitmap selebar 1 px yang direntangkan Image (ContentScale.Crop)
     * menghasilkan gambar yang SAMA PERSIS dengan bitmap selebar
     * layar — hemat ~16 MB heap di Pixel 9 Pro XL (1344x2992
     * ARGB_8888) dan ~4,6 MB di Redmi 9C (720x1600) per load.
     */
    private fun loadBuiltinWallpaper(id: String): Bitmap? {
        val (_, height) = screenSizePx()
        val wallpaper = BUILTIN_WALLPAPERS.firstOrNull { it.id == id }
            ?: BUILTIN_WALLPAPERS.first { it.id == WALLPAPER_BUILTIN_GRAPHITE }
        return runCatching {
            val bitmap = Bitmap.createBitmap(1, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    wallpaper.topColor,
                    wallpaper.bottomColor,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, 1f, height.toFloat(), paint)
            bitmap
        }.getOrElse { e ->
            Log.d(TAG, "wallpaper bawaan $id gagal digenerate: ${e.message}")
            null
        }
    }

    /** Wallpaper sendiri dari filesDir, diskalakan ke ukuran layar. */
    private fun loadCustomWallpaper(): Bitmap? {
        val file = File(File(context.filesDir, CUSTOM_WALLPAPER_DIR), CUSTOM_WALLPAPER_FILE)
        if (!file.exists()) return null
        val (width, height) = screenSizePx()
        return runCatching {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            if (options.outWidth <= 0 || options.outHeight <= 0) return@runCatching null
            val sampleSize = highestOneBit(
                maxOf(1, options.outWidth / width, options.outHeight / height)
            )
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            )
        }.getOrElse { e ->
            Log.d(TAG, "custom wallpaper gagal dimuat: ${e.message}")
            null
        }
    }

    /** Ukuran piksel layar (WindowMetrics API 30+, fallback displayMetrics). */
    private fun screenSizePx(): Pair<Int, Int> {
        val windowManager = context.getSystemService(WindowManager::class.java)
        // try/catch biasa (bukan runCatching): validator pre-flight
        // salah membaca `runCatching { ... }.getOrNull()` sebagai
        // Result saat propertinya diakses di bawah.
        val bounds: Rect? = try {
            windowManager?.currentWindowMetrics?.bounds
        } catch (e: Exception) {
            Log.d(TAG, "ukuran layar: currentWindowMetrics gagal: ${e.message}")
            null
        }
        if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
            return bounds.width() to bounds.height()
        }
        val metrics = context.resources.displayMetrics
        return metrics.widthPixels to metrics.heightPixels
    }

    companion object {
        private const val TAG = "SlauncherWallpaper"

        /**
         * Ambang terang/gelap pada luminance gamma-space (0..1).
         * 0.5 = abu-abu tengah: di atasnya wallpaper dianggap terang,
         * kaca dibuat lebih opak dan scrim gelap ditambahkan agar teks
         * terang tetap terbaca.
         */
        const val LIGHT_LUMINANCE_THRESHOLD = 0.5f

        private const val CUSTOM_WALLPAPER_DIR = "wallpaper"
        private const val CUSTOM_WALLPAPER_FILE = "custom.jpg"
        private const val CUSTOM_JPEG_QUALITY = 85

        /**
         * Luminance rata-rata bitmap (ruang gamma sRGB, 0..1):
         * tiap piksel L = 0.2126R + 0.7152G + 0.0722B (Rec.709),
         * dirata-rata dari sampel 32x32. Dipakai untuk memutuskan
         * terang/gelap wallpaper — sengaja gamma-space (bukan linear),
         * karena yang diukur adalah seberapa terang wallpaper
         * terlihat di layar, dan ambang 0.5 jadi sama dengan abu-abu
         * tengah yang terlihat.
         *
         * Sampel diambil langsung ber-stride dari bitmap asli (titik
         * tengah tiap sel grid 32x32), BUKAN lewat createScaledBitmap:
         * penskalaan bilinear membaca + memfilter seluruh piksel
         * sumber (~4 juta di Pixel 9 Pro XL) hanya untuk rata-rata
         * 1024 sampel, plus satu alokasi bitmap perantara per load.
         */
        fun calculateLuminance(bitmap: Bitmap): Float {
            val width = bitmap.width
            val height = bitmap.height
            if (width <= 0 || height <= 0) return 0f
            var sum = 0.0
            var count = 0
            for (sy in 0 until LUMINANCE_SAMPLE_SIZE) {
                val y = (((sy + 0.5f) * height / LUMINANCE_SAMPLE_SIZE).toInt())
                    .coerceIn(0, height - 1)
                for (sx in 0 until LUMINANCE_SAMPLE_SIZE) {
                    val x = (((sx + 0.5f) * width / LUMINANCE_SAMPLE_SIZE).toInt())
                        .coerceIn(0, width - 1)
                    val pixel = bitmap.getPixel(x, y)
                    val r = Color.red(pixel) / 255.0
                    val g = Color.green(pixel) / 255.0
                    val b = Color.blue(pixel) / 255.0
                    sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                    count++
                }
            }
            return if (count == 0) 0f else (sum / count).toFloat()
        }

        /** Jumlah sampel per sisi grid pada [calculateLuminance]. */
        private const val LUMINANCE_SAMPLE_SIZE = 32

        /** Integer tertinggi yang merupakan pangkat dua <= nilai (untuk inSampleSize). */
        private fun highestOneBit(value: Int): Int {
            if (value <= 1) return 1
            var v = value
            v = v or (v shr 1)
            v = v or (v shr 2)
            v = v or (v shr 4)
            v = v or (v shr 8)
            v = v or (v shr 16)
            return v - (v shr 1)
        }

        private val BUILTIN_WALLPAPERS = listOf(
            BuiltinWallpaper(
                id = WALLPAPER_BUILTIN_GRAPHITE,
                label = "Grafit",
                topColor = Color.rgb(58, 58, 58),
                bottomColor = Color.rgb(24, 24, 24)
            ),
            BuiltinWallpaper(
                id = "mist",
                label = "Kabut",
                topColor = Color.rgb(232, 232, 232),
                bottomColor = Color.rgb(196, 196, 196)
            ),
            BuiltinWallpaper(
                id = "charcoal",
                label = "Arang",
                topColor = Color.rgb(30, 30, 30),
                bottomColor = Color.rgb(8, 8, 8)
            ),
            BuiltinWallpaper(
                id = "ash",
                label = "Abu",
                topColor = Color.rgb(150, 150, 150),
                bottomColor = Color.rgb(110, 110, 110)
            )
        )
    }
}
