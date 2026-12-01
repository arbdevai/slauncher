package com.arbdevai.slauncher.core.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.geometry.Size
import com.arbdevai.slauncher.core.glass.GlassCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementasi [IconEngine]: satu pipeline untuk semua ikon.
 *
 * Alur [loadIcon]:
 * 1. Cek cache disk.
 * 2. Ambil drawable mentah: icon pack aktif dulu, bila tidak ada ikon
 *    untuk komponen ini, jatuh ke `PackageManager.getActivityIcon`.
 * 3. Render ke bitmap: plate squircle KACA translusen netral (isi
 *    semi-transparan + sheen atas + border terang), isi drawable di
 *    tengah dengan ukuran 70% dari sisi plate, lalu isi di-mask ke
 *    squircle yang sama dengan plate (saveLayer + DST_IN — lihat
 *    [drawIconContent]). AdaptiveIcon di-render lapis background
 *    lalu foreground; mask inilah yang mencegah background
 *    AdaptiveIcon yang persegi tampil sebagai kotak di atas plate.
 * 4. Simpan hasil ke cache, kembalikan bitmap.
 *
 * Batasan bitmap vs refraksi live: ikon di-render sekali menjadi bitmap
 * PNG lalu di-cache, jadi plate TIDAK bisa membiaskan wallpaper secara
 * live seperti permukaan kaca [GlassSurface] (yang memakai shader AGSL
 * atas lapisan backdrop yang direkam real-time). Yang bisa dilakukan di
 * bitmap adalah translusensi: piksel plate semi-transparan membiarkan
 * wallpaper di belakang ikon terlihat menembus saat bitmap digambar di
 * atasnya, ditambah sheen dan border yang memberi kesan kaca. Refraksi
 * geometris per ikon butuh shader per item di Compose (biaya render
 * per baris grid/drawer) dan sengaja tidak dilakukan.
 *
 * Opasitas plate mengikuti perangkat, bukan mode kaca: bitmap di-render
 * sekali dan di-cache, sementara mode kaca bisa berubah saat runtime
 * (pengaturan kaca, hemat daya) tanpa me-render ulang semua ikon.
 * Perangkat low-RAM (Redmi 9C) memakai plate frosted yang lebih opak
 * agar ikon tetap terbaca tanpa refraksi; perangkat lain memakai plate
 * kaca yang lebih transparan.
 *
 * Semua render berjalan di [Dispatchers.Default]; IO cache di
 * [Dispatchers.IO]. Bila seluruh sumber ikon gagal, hasil akhirnya
 * adalah plate yang sama berisi ikon aplikasi sistem bawaan
 * (`android.R.drawable.sym_def_app_icon`) — bukan huruf atau inisial.
 */
@Singleton
class IconEngineImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val iconCache: IconCache,
    private val iconPackRepository: IconPackRepository
) : IconEngine {

    private val packageManager: PackageManager
        get() = context.packageManager

    /**
     * True bila perangkat low-RAM: plate memakai varian frosted yang
     * lebih opak. Dihitung sekali saat singleton dibuat (murah:
     * satu `getMemoryInfo`); ambang low-RAM sama dengan yang dipakai
     * [GlassCapabilities] untuk mode kaca SOLID.
     */
    private val frostedPlate: Boolean = GlassCapabilities.isLowRamDevice(context)

    @Volatile
    private var activeIconPack: String? = null

    /** Naik setiap kali cache dibatalkan; dipakai untuk menolak cache hit basi. */
    private val generation = AtomicLong(0L)

    private val _iconGeneration = MutableStateFlow(0L)
    override val iconGeneration: StateFlow<Long> = _iconGeneration.asStateFlow()

    /**
     * Cache memori (LRU, 1/8 heap, ukuran dihitung dari byteCount
     * bitmap): ikon yang baru tampil tidak perlu di-decode ulang dari
     * disk setiap kali item grid/drawer masuk kembali ke layar saat
     * scroll. Kunci sama dengan kunci cache disk. Dibersihkan penuh
     * saat [invalidateAll] karena kunci tidak bisa diurai balik
     * per package.
     */
    private val memoryCache = object : LruCache<String, Bitmap>(MEMORY_CACHE_MAX_KB) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return (bitmap.byteCount / 1024).coerceAtLeast(1)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override suspend fun loadIcon(
        packageName: String,
        componentName: ComponentName,
        versionCode: Long,
        sizePx: Int
    ): Bitmap = withContext(Dispatchers.Default) {
        val safeSize = sizePx.coerceAtLeast(MIN_SIZE_PX)
        val pack = activeIconPack
        val key = iconCache.cacheKey(packageName, versionCode, pack, safeSize)
        val readGeneration = generation.get()
        val memoryHit = memoryCache.get(key)
        if (memoryHit != null && generation.get() == readGeneration) {
            return@withContext memoryHit
        }
        val cached = iconCache.get(key)
        if (cached != null && generation.get() == readGeneration) {
            memoryCache.put(key, cached)
            return@withContext cached
        }
        val drawable = resolveRawDrawable(pack, componentName)
        val bitmap = if (drawable != null) {
            renderIcon(drawable, safeSize)
        } else {
            renderFallback(safeSize)
        }
        memoryCache.put(key, bitmap)
        iconCache.put(key, bitmap)
        iconCache.trimToSize()
        bitmap
    }

    override fun setIconPack(packageName: String?) {
        activeIconPack = packageName
        invalidateAll()
    }

    override fun invalidate(packageName: String) {
        // Kunci cache adalah hash satu arah yang tidak bisa diurai balik
        // per package, jadi pembatalan satu aplikasi membatalkan seluruh
        // cache. Operasi ini jarang (update/uninstall aplikasi) sehingga
        // biaya render ulang penuh dapat diterima.
        invalidateAll()
    }

    override fun invalidateAll() {
        _iconGeneration.value = generation.incrementAndGet()
        memoryCache.evictAll()
        scope.launch { iconCache.clear() }
    }

    /**
     * Mengambil drawable mentah untuk satu komponen: icon pack aktif dulu,
     * lalu ikon sistem dari PackageManager. Mengembalikan null bila
     * keduanya gagal.
     */
    private fun resolveRawDrawable(
        pack: String?,
        component: ComponentName
    ): Drawable? {
        if (pack != null) {
            val packDrawable = iconPackRepository.getPackDrawable(pack, component)
            if (packDrawable != null) return packDrawable
        }
        return try {
            packageManager.getActivityIcon(component)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Me-render [drawable] ke bitmap persegi [sizePx] x [sizePx]:
     * plate squircle kaca translusen memenuhi penuh, isi drawable
     * di tengah dengan ukuran 70% dari sisi plate, di-mask ke
     * squircle yang sama dengan plate (lihat [drawIconContent]).
     */
    private fun renderIcon(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawPlate(canvas, sizePx)
        val contentSize = (sizePx * CONTENT_FRACTION).toInt().coerceAtLeast(1)
        val offset = (sizePx - contentSize) / 2f
        val safeDrawable = try {
            drawable.mutate()
        } catch (e: Exception) {
            drawable
        }
        drawIconContent(canvas, safeDrawable, sizePx, offset, contentSize)
        return bitmap
    }

    /**
     * Menggambar isi ikon di tengah bitmap lalu me-mask-nya ke
     * squircle yang sama dengan plate, pada [offset] dengan ukuran
     * [contentSize]. AdaptiveIcon digambar lapis background lalu
     * foreground; drawable legacy / icon pack digambar utuh.
     *
     * AKAR BUG v1.1.1 (kotak putih di screenshot user): isi dulu
     * digambar mentah dengan bounds persegi — background
     * AdaptiveIcon adalah persegi penuh (putih untuk Chrome / Brave /
     * Message, hijau untuk Telepon, teal untuk Alpha), jadi ia
     * menutupi plate kaca sebagai KOTAK dan hanya menyisakan rim
     * gelap tipis di sekelilingnya. Mask squircle di sini yang
     * membuat isi mengikuti bentuk plate.
     *
     * Mask memakai saveLayer + DST_IN (bukan clipPath): tepi hasil
     * mask dihaluskan anti-alias oleh drawPath, sedangkan clipPath
     * bergerigi pada kontras putih-gelap. Background TIDAK dibuang:
     * sebagian foreground adalah glyph yang hanya terbaca di atas
     * background-nya sendiri (mis. glyph gelap di atas putih);
     * membuang background akan membuat glyph itu hilang di atas
     * plate gelap. Yang diseragamkan adalah BENTUK (squircle),
     * bukan warna latar — sama seperti mask launcher bawaan.
     * Safe zone AdaptiveIcon (lingkaran 66dp di tengah viewport
     * 108dp) sepenuhnya berada di dalam squircle isi, jadi glyph
     * tidak terpotong; yang terpotong hanya sudut persegi di luar
     * squircle.
     */
    private fun drawIconContent(
        canvas: Canvas,
        drawable: Drawable,
        sizePx: Int,
        offset: Float,
        contentSize: Int
    ) {
        canvas.saveLayer(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            drawable is AdaptiveIconDrawable
        ) {
            canvas.save()
            canvas.translate(offset, offset)
            drawable.background?.let { background ->
                background.setBounds(0, 0, contentSize, contentSize)
                background.draw(canvas)
            }
            drawable.foreground?.let { foreground ->
                foreground.setBounds(0, 0, contentSize, contentSize)
                foreground.draw(canvas)
            }
            canvas.restore()
        } else {
            val left = offset.toInt()
            drawable.setBounds(left, left, left + contentSize, left + contentSize)
            drawable.draw(canvas)
        }
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            color = Color.BLACK
        }
        val contentPath = SquircleShape.createAndroidSquirclePath(contentSize.toFloat())
        contentPath.offset(offset, offset)
        canvas.drawPath(contentPath, maskPaint)
        canvas.restore()
    }

    /**
     * Bitmap darurat: plate yang sama berisi ikon aplikasi sistem bawaan.
     * Dipakai bila drawable mentah tidak bisa didapat atau render gagal.
     */
    private fun renderFallback(sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawPlate(canvas, sizePx)
        val fallback = try {
            context.getDrawable(android.R.drawable.sym_def_app_icon)
        } catch (e: Exception) {
            null
        }
        if (fallback != null) {
            val contentSize = (sizePx * CONTENT_FRACTION).toInt().coerceAtLeast(1)
            val offset = (sizePx - contentSize) / 2f
            drawIconContent(canvas, fallback, sizePx, offset, contentSize)
        }
        return bitmap
    }

    /**
     * Menggambar plate kaca ke [canvas]: isi squircle semi-transparan,
     * sheen putih di separuh atas (gradien -> transparan, di-clip ke
     * plate), lalu border terang tipis di sekeliling plate. Bitmap
     * ARGB_8888 + PNG mempertahankan alpha, jadi saat bitmap digambar
     * di atas wallpaper, wallpaper terlihat menembus plate.
     */
    private fun drawPlate(canvas: Canvas, sizePx: Int) {
        val path = SquircleShape.createAndroidSquirclePath(sizePx.toFloat())
        val plateAlpha = if (frostedPlate) PLATE_ALPHA_FROSTED else PLATE_ALPHA_GLASS
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PLATE_FILL_COLOR
            alpha = (plateAlpha * 255f).toInt().coerceIn(0, 255)
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, fillPaint)

        val sheenAlpha = if (frostedPlate) PLATE_SHEEN_ALPHA_FROSTED else PLATE_SHEEN_ALPHA_GLASS
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, sizePx * PLATE_SHEEN_HEIGHT_FRACTION,
                intArrayOf(
                    Color.argb((sheenAlpha * 255f).toInt().coerceIn(0, 255), 255, 255, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.save()
        canvas.clipPath(path)
        canvas.drawRect(
            0f, 0f,
            sizePx.toFloat(), sizePx * PLATE_SHEEN_HEIGHT_FRACTION,
            sheenPaint
        )
        canvas.restore()

        val borderAlpha = if (frostedPlate) PLATE_BORDER_ALPHA_FROSTED else PLATE_BORDER_ALPHA_GLASS
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = (borderAlpha * 255f).toInt().coerceIn(0, 255)
            style = Paint.Style.STROKE
            strokeWidth = (sizePx * PLATE_BORDER_WIDTH_FRACTION).coerceAtLeast(1f)
        }
        canvas.drawPath(path, borderPaint)
    }

    companion object {
        /** Warna dasar plate netral true neutral, sama dengan placeholder di UI. */
        val PLATE_FILL_COLOR: Int = 0xFF1E1E1E.toInt()

        /**
         * Opasitas isi plate. Kaca (perangkat biasa): wallpaper di
         * belakang ikon jelas terlihat menembus; frosted (low-RAM):
         * lebih opak agar ikon tetap terbaca tanpa refraksi.
         */
        const val PLATE_ALPHA_GLASS: Float = 0.48f
        const val PLATE_ALPHA_FROSTED: Float = 0.88f

        /** Opasitas border putih tipis di sekeliling plate. */
        const val PLATE_BORDER_ALPHA_GLASS: Float = 0.32f
        const val PLATE_BORDER_ALPHA_FROSTED: Float = 0.38f

        /** Opasitas puncak sheen putih di tepi atas plate. */
        const val PLATE_SHEEN_ALPHA_GLASS: Float = 0.12f
        const val PLATE_SHEEN_ALPHA_FROSTED: Float = 0.12f

        /** Tinggi sheen sebagai fraksi sisi plate (separuh atas). */
        private const val PLATE_SHEEN_HEIGHT_FRACTION: Float = 0.5f

        /** Lebar border sebagai fraksi sisi plate (min 1 px). */
        private const val PLATE_BORDER_WIDTH_FRACTION: Float = 0.012f

        /** Isi ikon sebagai fraksi sisi plate (PRD: 68-70%). */
        const val CONTENT_FRACTION: Float = 0.70f

        /** Batas cache memori: 1/8 heap maksimum, dalam KB. */
        private val MEMORY_CACHE_MAX_KB: Int =
            (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt().coerceAtLeast(1024)

        private const val MIN_SIZE_PX = 1
    }
}
