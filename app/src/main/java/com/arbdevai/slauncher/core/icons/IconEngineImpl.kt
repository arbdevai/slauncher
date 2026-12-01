package com.arbdevai.slauncher.core.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.geometry.Size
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
 * 3. Render ke bitmap: plate squircle solid netral memenuhi penuh,
 *    isi drawable di tengah dengan ukuran 70% dari sisi plate.
 *    AdaptiveIcon di-render lapis background lalu foreground.
 * 4. Simpan hasil ke cache, kembalikan bitmap.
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
     * plate squircle solid [PLATE_COLOR] memenuhi penuh, isi drawable
     * di tengah dengan ukuran 70% dari sisi plate.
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            safeDrawable is AdaptiveIconDrawable
        ) {
            canvas.save()
            canvas.translate(offset, offset)
            safeDrawable.background?.let { background ->
                background.setBounds(0, 0, contentSize, contentSize)
                background.draw(canvas)
            }
            safeDrawable.foreground?.let { foreground ->
                foreground.setBounds(0, 0, contentSize, contentSize)
                foreground.draw(canvas)
            }
            canvas.restore()
        } else {
            val left = offset.toInt()
            safeDrawable.setBounds(left, left, left + contentSize, left + contentSize)
            safeDrawable.draw(canvas)
        }
        return bitmap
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
            val offset = (sizePx - contentSize) / 2
            fallback.setBounds(offset, offset, offset + contentSize, offset + contentSize)
            fallback.draw(canvas)
        }
        return bitmap
    }

    private fun drawPlate(canvas: Canvas, sizePx: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PLATE_COLOR
            style = Paint.Style.FILL
        }
        val path = SquircleShape.createAndroidSquirclePath(sizePx.toFloat())
        canvas.drawPath(path, paint)
    }

    companion object {
        /** Warna plate netral true neutral, sama dengan placeholder di UI. */
        val PLATE_COLOR: Int = 0xFF1E1E1E.toInt()

        /** Isi ikon sebagai fraksi sisi plate (PRD: 68-70%). */
        const val CONTENT_FRACTION: Float = 0.70f

        /** Batas cache memori: 1/8 heap maksimum, dalam KB. */
        private val MEMORY_CACHE_MAX_KB: Int =
            (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt().coerceAtLeast(1024)

        private const val MIN_SIZE_PX = 1
    }
}
