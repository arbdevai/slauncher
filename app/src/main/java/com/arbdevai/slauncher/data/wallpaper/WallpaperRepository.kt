package com.arbdevai.slauncher.data.wallpaper

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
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
 * Satu wallpaper bawaan: warna SOLID netral yang digenerate di kode
 * (tanpa aset gambar). v1.1.5 Bagian 2/2: dulu gradien vertikal dua
 * warna (topColor -> bottomColor) — itu gradien visual yang terlihat
 * sebagai background gradien di v1.1.4, jadi diganti satu warna solid
 * (titik tengah gradien lama, supaya terang/gelap tiap pilihan tetap
 * sama). Semua warna true neutral (R = G = B).
 */
data class BuiltinWallpaper(
    val id: String,
    val label: String,
    val color: Int
)

/** Status wallpaper aktif yang dipakai WallpaperBackground. */
data class WallpaperState(
    val bitmap: Bitmap? = null,
    /** Luminance rata-rata wallpaper (ruang gamma sRGB, 0..1). Null bila tidak ada wallpaper. */
    val luminance: Float? = null,
    val source: String = WALLPAPER_SOURCE_SYSTEM,
    /** True bila luminance di atas ambang terang: scrim gelap ditambahkan. */
    val isLight: Boolean = false,
    /**
     * True bila wallpaper sistem digambar OS di belakang jendela
     * (FLAG_SHOW_WALLPAPER di MainActivity) dan WallpaperBackground
     * TIDAK BOLEH menggambar latar opak apa pun di atasnya — latar
     * tema hitam akan menutup wallpaper. True bila sumbernya sistem
     * (atau fallback ke sistem) dan tidak ada bitmap yang berhasil
     * dimuat. Di Android 13+ ini jalur normal, bukan kegagalan:
     * akses wallpaper langsung diblokir OS (lihat
     * [WallpaperRepository]).
     */
    val showSystemWallpaper: Boolean = false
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
 * - sistem: wallpaper sistem, digambar OS di belakang jendela
 *   (FLAG_SHOW_WALLPAPER di MainActivity); bitmap hanya dimuat di
 *   Android 12 ke bawah untuk luminance, di Android 13+ bitmap
 *   TIDAK PERNAH dimuat (lihat diagnosis di bawah).
 * - bawaan: warna solid netral yang digenerate di kode.
 * - sendiri: gambar pengguna (SAF), disimpan di filesDir/wallpaper/custom.jpg.
 *
 * Picker ini HANYA mengubah latar di dalam Slauncher, tidak pernah
 * memanggil WallpaperManager.setBitmap — jadi izin SET_WALLPAPER
 * tidak dibutuhkan dan tidak ditambahkan ke manifest.
 *
 * Diagnosis wallpaper hitam (log user v1.1.5, Redmi 9C — Android 14):
 * WallpaperManager.drawable selalu melempar SecurityException dan
 * getWallpaperFile selalu gagal, di SETIAP launch, dalam ~7 ms
 * (tanpa kerja decode sama sekali). BUKAN live wallpaper, BUKAN
 * ukuran layar, BUKAN drawable null: dok. resmi WallpaperManager
 * menyatakan mulai Android 13 akses wallpaper langsung "tidak
 * mungkin lagi" (dikembalikan wallpaper bawaan yang salah) dan mulai
 * Android 14 getDrawable/getWallpaperFile "selalu melempar
 * SecurityException" — hanya pemegang MANAGE_EXTERNAL_STORAGE
 * (akses semua file, tidak pantas diminta launcher) yang masih bisa.
 * Diagnosis Wave 2 (toBitmap tanpa ukuran) hanya benar untuk
 * Android 12 ke bawah. Perbaikan v1.2.0 Bagian 5/6: jangan lagi
 * mencoba membaca bitmap sistem di Android 13+; MainActivity
 * menyalakan FLAG_SHOW_WALLPAPER + latar jendela transparan, dan
 * WallpaperBackground tidak menggambar apa-apa yang opak bila
 * showSystemWallpaper true — sistem yang menggambar wallpaper
 * (statis maupun live) di belakang jendela, selalu terkini.
 * Luminance untuk scrim diambil dari getWallpaperColors (API ini
 * TIDAK diblokir dok. resmi — tanpa catatan batasan akses).
 * Jalur bitmap lama dipertahankan untuk Android 12 ke bawah.
 * Setiap kegagalan dicatat Log.d agar bisa dikonfirmasi di HP.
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

    // Pilihan terakhir dari DataStore, supaya receiver perubahan
    // wallpaper sistem bisa memuat ulang tanpa membaca DataStore lagi.
    @Volatile
    private var lastSource: String = WALLPAPER_SOURCE_SYSTEM
    @Volatile
    private var lastBuiltinId: String = WALLPAPER_BUILTIN_GRAPHITE

    // Wallpaper sistem diganti di luar Slauncher (mis. dari aplikasi
    // Galeri / Pengaturan): gambarnya digambar ulang otomatis oleh
    // sistem di belakang jendela, tapi luminance (scrim) di state ini
    // akan basi bila tidak dimuat ulang. Pola receiver sama dengan
    // LauncherAppsRepository (application context, @Singleton —
    // hidup selama proses, tidak perlu unregister).
    private val wallpaperChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            scope.launch { reload(lastSource, lastBuiltinId) }
        }
    }

    init {
        runCatching {
            context.registerReceiver(
                wallpaperChangedReceiver,
                IntentFilter(Intent.ACTION_WALLPAPER_CHANGED)
            )
        }
        scope.launch {
            settingsRepository.settings
                .map { settings -> settings.wallpaperSource to settings.wallpaperBuiltinId }
                .distinctUntilChanged()
                .collect { (source, builtinId) ->
                    lastSource = source
                    lastBuiltinId = builtinId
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
        // Wallpaper sistem yang tidak berhasil dimuat sebagai bitmap
        // (Android 13+, live wallpaper, atau kegagalan lain) digambar
        // OS di belakang jendela (FLAG_SHOW_WALLPAPER di MainActivity)
        // — BUKAN latar tema hitam. Bawaan dikecualikan: bitmap bawaan
        // praktis tidak pernah gagal, dan bila gagal pun yang benar
        // adalah latar tema, bukan wallpaper sistem. Aturan yang sama
        // berlaku untuk sumber sendiri yang filenya hilang lalu jatuh
        // ke sistem: bila bitmap sistem juga tidak ada, wallpaper
        // sistem tetap tampil lewat jendela.
        val showSystemWallpaper = bitmap == null && source != WALLPAPER_SOURCE_BUILTIN
        val luminance = bitmap?.let { calculateLuminance(it) }
            ?: if (showSystemWallpaper) systemWallpaperLuminance() else null
        _wallpaperState.value = WallpaperState(
            bitmap = bitmap,
            luminance = luminance,
            source = source,
            isLight = luminance != null && luminance > LIGHT_LUMINANCE_THRESHOLD,
            showSystemWallpaper = showSystemWallpaper
        )
        Log.d(TAG, "wallpaper aktif: source=$source luminance=$luminance " +
            "bitmap=${bitmap?.width}x${bitmap?.height} " +
            "digambarOS=$showSystemWallpaper")
        AppLogger.log(
            "performa",
            "wallpaper: source=$source " +
                (if (showSystemWallpaper) "digambar-OS"
                else "${bitmap?.width}x${bitmap?.height}") +
                " dalam ${SystemClock.uptimeMillis() - loadStartMs} ms"
        )
        // bitmap null + showSystemWallpaper BUKAN kegagalan (jalur
        // normal di Android 13+): jangan catat ERROR seperti dulu.
        if (bitmap == null && !showSystemWallpaper) {
            AppLogger.log(
                "wallpaper",
                "Wallpaper gagal dimuat (source=$source), memakai latar tema.",
                AppLogger.LogLevel.ERROR
            )
        }
    }

    /**
     * Wallpaper sistem dengan ukuran piksel layar eksplisit.
     * HANYA untuk Android 12 ke bawah — di Android 13+ fungsi ini
     * langsung mengembalikan null tanpa mencoba apa-apa (lihat di
     * bawah), dan wallpaper digambar OS di belakang jendela.
     * Jalur 1: drawable.toBitmap(lebar, tinggi) — me-render drawable
     * apa pun (termasuk non-bitmap / intrinsic -1) lewat Canvas.
     * Jalur 2 (cadangan): getWallpaperFile(FLAG_SYSTEM) + decode
     * dengan inSampleSize ke ukuran layar.
     */
    private fun loadSystemWallpaper(): Bitmap? {
        // Android 13+: getDrawable() mengembalikan wallpaper bawaan
        // yang SALAH (bukan wallpaper user) dan getWallpaperFile()
        // sama; Android 14+: keduanya selalu melempar
        // SecurityException (dok. resmi WallpaperManager). Mencoba
        // pun hanya membuang waktu dan — di Android 13 — berisiko
        // menampilkan wallpaper yang salah. Kembalikan null: pemanggil
        // memakai wallpaper yang digambar OS (showSystemWallpaper).
        if (Build.VERSION.SDK_INT >= 33) {
            Log.d(TAG, "wallpaper sistem: akses langsung dilewati " +
                "(API ${Build.VERSION.SDK_INT} diblokir OS), digambar OS")
            return null
        }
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
            Log.d(TAG, "wallpaper sistem: kedua jalur gagal, " +
                "wallpaper digambar OS di belakang jendela")
        }
        return fileBitmap
    }

    /**
     * Perkiraan luminance wallpaper sistem TANPA membaca bitmapnya:
     * warna primer dari WallpaperManager.getWallpaperColors (API ini
     * TIDAK diblokir seperti getDrawable/getWallpaperFile — dok.
     * resmi tidak mencantumkan batasan akses; hanya bisa null bila
     * warna masih diproses sistem atau live wallpaper tidak
     * mengimplementasikan onComputeColors). Dipakai untuk scrim bila
     * wallpaper digambar OS. Berjalan di Dispatchers.Default
     * (reload) — API ini lewat IPC dan tidak boleh dipanggil di
     * UI thread. Rumus sama dengan [calculateLuminance] (Rec.709,
     * gamma-space) supaya ambang terang 0.5 tetap konsisten.
     */
    private fun systemWallpaperLuminance(): Float? {
        return runCatching {
            val colors = WallpaperManager.getInstance(context)
                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                ?: return@runCatching null
            val argb = colors.primaryColor.toArgb()
            val r = Color.red(argb) / 255f
            val g = Color.green(argb) / 255f
            val b = Color.blue(argb) / 255f
            0.2126f * r + 0.7152f * g + 0.0722f * b
        }.getOrElse { e ->
            Log.d(TAG, "wallpaper sistem: getWallpaperColors gagal: ${e.message}")
            null
        }
    }

    /**
     * Wallpaper bawaan: warna SOLID netral seukuran layar.
     * v1.1.5 Bagian 2/2: dulu gradien vertikal (LinearGradient
     * topColor -> bottomColor) — diganti solid satu warna. Bitmap
     * cukup 1x1 px yang direntangkan Image (ContentScale.Crop):
     * warna solid direntangkan ke layar mana pun hasilnya SAMA
     * PERSIS, dan heap yang dipakai nyaris nol.
     */
    private fun loadBuiltinWallpaper(id: String): Bitmap? {
        val wallpaper = BUILTIN_WALLPAPERS.firstOrNull { it.id == id }
            ?: BUILTIN_WALLPAPERS.first { it.id == WALLPAPER_BUILTIN_GRAPHITE }
        return runCatching {
            val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(wallpaper.color)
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
         * scrim gelap ditambahkan agar teks terang tetap terbaca.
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
                // Titik tengah gradien lama (58 -> 24).
                color = Color.rgb(41, 41, 41)
            ),
            BuiltinWallpaper(
                id = "mist",
                label = "Kabut",
                // Titik tengah gradien lama (232 -> 196).
                color = Color.rgb(214, 214, 214)
            ),
            BuiltinWallpaper(
                id = "charcoal",
                label = "Arang",
                // Titik tengah gradien lama (30 -> 8).
                color = Color.rgb(19, 19, 19)
            ),
            BuiltinWallpaper(
                id = "ash",
                label = "Abu",
                // Titik tengah gradien lama (150 -> 110).
                color = Color.rgb(130, 130, 130)
            )
        )
    }
}
