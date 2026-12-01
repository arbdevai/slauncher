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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
 * 3. Render ke bitmap: plate squircle SOLID opak (isi #1E1E1E penuh
 *    + sheen lime + border lime tegas), isi drawable di
 *    tengah dengan ukuran 70% dari sisi plate, lalu isi di-mask ke
 *    squircle yang sama dengan plate (saveLayer + DST_IN — lihat
 *    [drawIconContent]). Ikon bertema (v1.1.3 Bagian 2/5): background
 *    AdaptiveIcon DIBUANG, hanya foreground (glyph) yang digambar;
 *    ikon legacy / icon pack yang background-nya terdeteksi seragam
 *    di keempat sudut ikut dibuang lewat chroma-key, sisanya fallback
 *    ke mask squircle v1.1.2. Glyph gelap mendapat backing squircle
 *    terang di belakangnya (lihat [drawGlyphBacking]) supaya tetap
 *    terbaca di atas plate gelap.
 * 4. Simpan hasil ke cache, kembalikan bitmap.
 *
 * Batasan bitmap vs permukaan: ikon di-render sekali menjadi bitmap
 * PNG lalu di-cache, jadi plate TIDAK bisa berubah mengikuti wallpaper
 * secara live. Sejak v1.1.4 Bagian 2/3 plate ikon solid opak seperti
 * permukaan launcher ([GlassSurface]) — wallpaper tidak terlihat
 * menembus plate; sheen dan border lime di atas isi opak hanya aksen.
 * (Bagian 1/3 v1.1.4 sempat mempertahankan plate translusen v1.1.3;
 * Bagian 2/3 menyamakannya ke solid.)
 *
 * Opasitas plate mengikuti perangkat: bitmap di-render sekali dan
 * di-cache, jadi tidak ada yang me-render ulang saat kondisi perangkat
 * berubah. Sejak v1.1.4 Bagian 2/3 perbedaan kaca/frosted tidak lagi
 * mengubah tampilan (isi 1.0, border 0.90 di semua perangkat);
 * `frostedPlate` dipertahankan sebagai cabang tanpa efek visual
 * supaya bitmap + placeholder tetap membaca konstanta yang sama.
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
     * True bila perangkat low-RAM. Sejak v1.1.4 Bagian 2/3 tidak lagi
     * mengubah tampilan plate (isi 1.0, border 0.90 di semua
     * perangkat); dihitung sekali saat singleton dibuat (murah:
     * satu `getMemoryInfo`).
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
        // Pack tidak berubah (termasuk pemanggilan ulang dengan pack
        // tersimpan yang sama saat proses restart): jangan batalkan
        // apa-apa. Tanpa penjaga ini, HomeViewModel yang menerapkan
        // pack tersimpan di setiap cold start memicu invalidateAll()
        // -> hapus seluruh cache disk -> semua ikon drawer harus
        // di-render ulang dari nol saat pertama dibuka.
        if (packageName == activeIconPack) return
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
        // SENGAJA tidak lagi menghapus cache disk: kunci disk sudah
        // memuat pack + versionCode + versi render (IconCache.cacheKey),
        // jadi entri pack/versi lama tidak pernah kena-hit di bawah
        // kunci baru; file basi terhapus sendiri oleh trimToSize sebagai
        // file tertua saat cache melewati 64 MB. Menghapus disk di sini
        // berarti setiap ganti pack / restart proses memaksa render ulang
        // semua ikon saat drawer pertama dibuka (lihat setIconPack).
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
     * plate squircle solid opak memenuhi penuh, isi drawable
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
     * [contentSize].
     *
     * IKON BERTEMA (v1.1.3 Bagian 2/5, keputusan user 2026-12-01):
     * background persegi DIBUANG, hanya glyph yang digambar.
     *
     * - AdaptiveIcon: hanya [AdaptiveIconDrawable.foreground] yang
     *   digambar (lihat [drawAdaptiveIconContent]). Background dulu
     *   dipertahankan di v1.1.2 karena sebagian glyph gelap hanya
     *   terbaca di atas background-nya sendiri; keputusan baru ini
     *   membuangnya dengan sadar, dan glyph gelap ditangani
     *   [drawGlyphBacking] (backing squircle terang di belakang
     *   glyph). Bila foreground kosong/transparan atau tidak ada,
     *   background digambar seperti dulu (fallback aman, bukan ikon
     *   kosong).
     * - Ikon legacy / icon pack: background dibuang HANYA bila
     *   terdeteksi aman — keempat sudut bitmap berwarna seragam
     *   (lihat [tryKeyOutBackground]). Bila sudut tidak seragam
     *   (mis. ikon foto/artwork full-bleed seperti Mobile Legends)
     *   atau keying menyisakan glyph < 5%, drawable digambar utuh
     *   seperti v1.1.2 (fallback mask squircle, ikon tidak rusak).
     *
     * Mask memakai saveLayer + DST_IN (bukan clipPath): tepi hasil
     * mask dihaluskan anti-alias oleh drawPath, sedangkan clipPath
     * bergerigi pada kontras putih-gelap. Safe zone AdaptiveIcon
     * (lingkaran 66dp di tengah viewport 108dp) sepenuhnya berada di
     * dalam squircle isi, jadi glyph tidak terpotong; yang terpotong
     * hanya sudut persegi di luar squircle.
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
            drawAdaptiveIconContent(canvas, drawable, offset, contentSize)
        } else {
            drawLegacyIconContent(canvas, drawable, offset, contentSize)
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
     * AdaptiveIcon bertema: gambar foreground (glyph) saja, tanpa
     * background persegi. Glyph gelap (luminance rata-rata di bawah
     * [DARK_GLYPH_LUMINANCE]) mendapat backing squircle terang di
     * belakangnya supaya tetap terbaca di atas plate gelap.
     * Foreground yang kosong/transparan atau tidak ada -> background
     * digambar seperti v1.1.2 (fallback aman).
     */
    private fun drawAdaptiveIconContent(
        canvas: Canvas,
        drawable: AdaptiveIconDrawable,
        offset: Float,
        contentSize: Int
    ) {
        val foreground = drawable.foreground
        if (foreground != null) {
            val fgBitmap = renderDrawableToBitmap(foreground, contentSize)
            val glyph = analyzeGlyph(fgBitmap)
            if (glyph.opaqueFraction >= MIN_GLYPH_FRACTION) {
                if (glyph.meanLuminance < DARK_GLYPH_LUMINANCE) {
                    drawGlyphBacking(canvas, offset, contentSize, glyph)
                }
                canvas.drawBitmap(fgBitmap, offset, offset, null)
                return
            }
            // Foreground kosong/transparan: jatuh ke background di bawah.
        }
        drawable.background?.let { background ->
            canvas.save()
            canvas.translate(offset, offset)
            background.setBounds(0, 0, contentSize, contentSize)
            background.draw(canvas)
            canvas.restore()
        }
    }

    /**
     * Ikon legacy / icon pack bertema: coba buang background lewat
     * chroma-key sudut ([tryKeyOutBackground]); bila tidak bisa
     * dipisah dengan aman, gambar drawable utuh seperti v1.1.2
     * (fallback mask squircle). Glyph hasil keying yang gelap
     * mendapat backing squircle terang yang sama seperti AdaptiveIcon.
     */
    private fun drawLegacyIconContent(
        canvas: Canvas,
        drawable: Drawable,
        offset: Float,
        contentSize: Int
    ) {
        val rawBitmap = renderDrawableToBitmap(drawable, contentSize)
        val keyed = tryKeyOutBackground(rawBitmap)
        if (keyed != null) {
            val glyph = analyzeGlyph(keyed)
            if (glyph.opaqueFraction >= MIN_GLYPH_FRACTION &&
                glyph.meanLuminance < DARK_GLYPH_LUMINANCE
            ) {
                drawGlyphBacking(canvas, offset, contentSize, glyph)
            }
            canvas.drawBitmap(keyed, offset, offset, null)
        } else {
            val left = offset.toInt()
            drawable.setBounds(left, left, left + contentSize, left + contentSize)
            drawable.draw(canvas)
        }
    }

    /**
     * Me-render [drawable] ke bitmap ARGB_8888 [size] x [size] yang
     * baru. Dipakai untuk menganalisis piksel glyph sebelum digambar
     * ke canvas utama (foreground AdaptiveIcon + keying legacy).
     */
    private fun renderDrawableToBitmap(drawable: Drawable, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val bitmapCanvas = Canvas(bitmap)
        val safeDrawable = try {
            drawable.mutate()
        } catch (e: Exception) {
            drawable
        }
        safeDrawable.setBounds(0, 0, size, size)
        safeDrawable.draw(bitmapCanvas)
        return bitmap
    }

    /** Hasil analisis piksel glyph: bounding box piksel terlihat + fraksi opak + luminance rata-rata. */
    private data class GlyphInfo(
        val minX: Int,
        val minY: Int,
        val maxX: Int,
        val maxY: Int,
        val opaqueFraction: Float,
        val meanLuminance: Float
    )

    /**
     * Menganalisis bitmap glyph: bounding box piksel dengan alpha >
     * [GLYPH_ALPHA_THRESHOLD], fraksi piksel terlihat terhadap luas
     * bitmap, dan luminance rata-rata (Rec.709, 0..1) yang dibobot
     * alpha — piksel semi-transparan (anti-alias tepi) menyumbang
     * lebih sedikit. Dipakai untuk memutuskan backing glyph gelap
     * dan untuk mendeteksi foreground kosong.
     */
    private fun analyzeGlyph(bitmap: Bitmap): GlyphInfo {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1
        var opaqueCount = 0
        var luminanceSum = 0.0
        var alphaSum = 0.0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = pixels[y * width + x]
                val alpha = Color.alpha(pixel)
                if (alpha <= GLYPH_ALPHA_THRESHOLD) continue
                opaqueCount++
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
                val a = alpha / 255.0
                alphaSum += a
                luminanceSum += a * (
                    0.2126 * Color.red(pixel) +
                        0.7152 * Color.green(pixel) +
                        0.0722 * Color.blue(pixel)
                    ) / 255.0
            }
        }
        val meanLuminance = if (alphaSum > 0.0) (luminanceSum / alphaSum).toFloat() else 1f
        return GlyphInfo(
            minX = minX,
            minY = minY,
            maxX = maxX,
            maxY = maxY,
            opaqueFraction = opaqueCount.toFloat() / (width * height).toFloat(),
            meanLuminance = meanLuminance
        )
    }

    /**
     * Backing squircle terang di belakang glyph gelap: squircle
     * sebesar bounding box glyph + padding, warna
     * [GLYPH_BACKING_COLOR] alpha [GLYPH_BACKING_ALPHA]. Digambar
     * SEBELUM glyph (di bawahnya) dan di dalam layer yang sama,
     * jadi mask squircle isi di [drawIconContent] tetap memotongnya
     * ke bentuk plate. Glyph terang tidak pernah mendapat backing —
     * hanya glyph dengan luminance rata-rata < [DARK_GLYPH_LUMINANCE].
     * Bila glyph full-bleed (bounding box = isi penuh), backing
     * tertutup seluruhnya oleh glyph dan tidak berpengaruh.
     */
    private fun drawGlyphBacking(
        canvas: Canvas,
        offset: Float,
        contentSize: Int,
        glyph: GlyphInfo
    ) {
        if (glyph.maxX < glyph.minX || glyph.maxY < glyph.minY) return
        val padding = contentSize * GLYPH_BACKING_PADDING_FRACTION
        val left = (glyph.minX - padding).coerceAtLeast(0f)
        val top = (glyph.minY - padding).coerceAtLeast(0f)
        val right = (glyph.maxX + padding).coerceAtMost(contentSize.toFloat() - 1f)
        val bottom = (glyph.maxY + padding).coerceAtMost(contentSize.toFloat() - 1f)
        val side = maxOf(right - left, bottom - top)
        val centerX = (left + right) / 2f
        val centerY = (top + bottom) / 2f
        val path = SquircleShape.createAndroidSquirclePath(side)
        path.offset(offset + centerX - side / 2f, offset + centerY - side / 2f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GLYPH_BACKING_COLOR
            alpha = (GLYPH_BACKING_ALPHA * 255f).toInt().coerceIn(0, 255)
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)
    }

    /**
     * Mencoba membuang background ikon legacy / icon pack dengan
     * chroma-key sudut. Aturan (konservatif — bila ragu, kembalikan
     * null dan pemanggil memakai fallback mask v1.1.2):
     * 1. Keempat sudut bitmap (patch kecil di tiap sudut) harus
     *    opak — sudut transparan berarti tidak ada background solid.
     * 2. Warna rata-rata keempat sudut harus saling cocok (jarak
     *    channel total <= [KEY_CORNER_MAX_DISTANCE]) — itu warna
     *    background yang diduga.
     * 3. Piksel yang warnanya dekat background dibuat transparan
     *    (jarak < [KEY_DISTANCE_FULL]); zona transisi di-feather
     *    (jarak [KEY_DISTANCE_FULL]..[KEY_DISTANCE_FEATHER], alpha
     *    diskalakan) supaya tepi anti-alias glyph tidak menyisakan
     *    halo warna background.
     * 4. Bila sisa piksel terlihat < [MIN_KEYED_FRACTION] dari luas
     *    bitmap (glyph ternyata sewarna background — keying akan
     *    melubangi glyph), batalkan: kembalikan null.
     */
    private fun tryKeyOutBackground(bitmap: Bitmap): Bitmap? {
        val width = bitmap.width
        val height = bitmap.height
        val patch = (minOf(width, height) / 24).coerceIn(2, 6)
        val corners = listOf(
            cornerMeanColor(bitmap, 1, 1, patch),
            cornerMeanColor(bitmap, width - patch - 1, 1, patch),
            cornerMeanColor(bitmap, 1, height - patch - 1, patch),
            cornerMeanColor(bitmap, width - patch - 1, height - patch - 1, patch)
        )
        if (corners.any { it == null }) return null
        val bgColors = corners.filterNotNull()
        val bgRed = bgColors.sumOf { Color.red(it) } / bgColors.size
        val bgGreen = bgColors.sumOf { Color.green(it) } / bgColors.size
        val bgBlue = bgColors.sumOf { Color.blue(it) } / bgColors.size
        for (corner in bgColors) {
            val distance = kotlin.math.abs(Color.red(corner) - bgRed) +
                kotlin.math.abs(Color.green(corner) - bgGreen) +
                kotlin.math.abs(Color.blue(corner) - bgBlue)
            if (distance > KEY_CORNER_MAX_DISTANCE) return null
        }
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        var remainingOpaque = 0
        for (i in pixels.indices) {
            val pixel = pixels[i]
            val alpha = Color.alpha(pixel)
            if (alpha <= GLYPH_ALPHA_THRESHOLD) {
                pixels[i] = Color.TRANSPARENT
                continue
            }
            val distance = kotlin.math.abs(Color.red(pixel) - bgRed) +
                kotlin.math.abs(Color.green(pixel) - bgGreen) +
                kotlin.math.abs(Color.blue(pixel) - bgBlue)
            when {
                distance < KEY_DISTANCE_FULL -> {
                    pixels[i] = Color.TRANSPARENT
                }
                distance < KEY_DISTANCE_FEATHER -> {
                    val keep = (distance - KEY_DISTANCE_FULL).toFloat() /
                        (KEY_DISTANCE_FEATHER - KEY_DISTANCE_FULL)
                    val newAlpha = (alpha * keep).toInt().coerceIn(0, 255)
                    pixels[i] = Color.argb(
                        newAlpha, Color.red(pixel), Color.green(pixel), Color.blue(pixel)
                    )
                    if (newAlpha > GLYPH_ALPHA_THRESHOLD) remainingOpaque++
                }
                else -> remainingOpaque++
            }
        }
        if (remainingOpaque.toFloat() / (width * height).toFloat() < MIN_KEYED_FRACTION) {
            return null
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap
    }

    /**
     * Warna rata-rata satu patch [patchSize] x [patchSize] di
     * ([startX], [startY]). Mengembalikan null bila patch sebagian
     * besar transparan (alpha rata-rata < 200) — sudut seperti itu
     * bukan background solid.
     */
    private fun cornerMeanColor(
        bitmap: Bitmap,
        startX: Int,
        startY: Int,
        patchSize: Int
    ): Int? {
        var alphaSum = 0
        var redSum = 0
        var greenSum = 0
        var blueSum = 0
        var count = 0
        for (y in startY until startY + patchSize) {
            for (x in startX until startX + patchSize) {
                val pixel = bitmap.getPixel(x, y)
                alphaSum += Color.alpha(pixel)
                redSum += Color.red(pixel)
                greenSum += Color.green(pixel)
                blueSum += Color.blue(pixel)
                count++
            }
        }
        if (count == 0 || alphaSum / count < 200) return null
        return Color.argb(
            255,
            redSum / count,
            greenSum / count,
            blueSum / count
        )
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
     * Menggambar plate solid ke [canvas]: isi squircle opak #1E1E1E,
     * sheen lime tipis di separuh atas (gradien -> transparan,
     * di-clip ke plate, di atas isi yang opak — bukan tembus
     * pandang), lalu border lime tegas di sekeliling plate.
     * Sejak v1.1.4 Bagian 2/3 wallpaper TIDAK terlihat menembus
     * plate; alpha bitmap hanya tersisa di sudut-sudut luar
     * squircle.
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
                    Color.argb(
                        (sheenAlpha * 255f).toInt().coerceIn(0, 255),
                        Color.red(PLATE_ACCENT_COLOR),
                        Color.green(PLATE_ACCENT_COLOR),
                        Color.blue(PLATE_ACCENT_COLOR)
                    ),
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
            color = PLATE_ACCENT_COLOR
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
         * Warna aksen plate: volt lime #C6F135 (house style arbdevai,
         * Bagian 1/5). Satu sumber kebenaran untuk border + sheen
         * plate di bitmap ([drawPlate]) dan di placeholder
         * [com.arbdevai.slauncher.ui.components.GlassIconPlaceholder]
         * — keduanya membaca konstanta ini, jadi tidak bisa pecah
         * konsistensi.
         */
        val PLATE_ACCENT_COLOR: Int = 0xFFC6F135.toInt()

        /**
         * Warna backing glyph gelap: putih netral nyaris penuh
         * (lihat [drawGlyphBacking]). Sengaja bukan lime — backing
         * adalah latar netral supaya glyph warna apa pun terbaca,
         * lime sudah dipakai border/sheen plate.
         */
        private const val GLYPH_BACKING_COLOR: Int = 0xFFF5F5F5.toInt()

        /** Opasitas backing glyph gelap. */
        private const val GLYPH_BACKING_ALPHA: Float = 0.92f

        /**
         * Ambang luminance glyph gelap (Rec.709, 0..1): glyph dengan
         * luminance rata-rata di bawah ini mendapat backing terang.
         * Plate gelap #1E1E1E berluminance ~0,12; glyph di bawah 0,40
         * di atasnya nyaris tidak terbaca.
         */
        private const val DARK_GLYPH_LUMINANCE: Float = 0.40f

        /** Padding backing glyph sebagai fraksi sisi isi ikon. */
        private const val GLYPH_BACKING_PADDING_FRACTION: Float = 0.06f

        /** Piksel dengan alpha <= ini dianggap transparan saat analisis glyph. */
        private const val GLYPH_ALPHA_THRESHOLD: Int = 24

        /** Fraksi piksel terlihat minimum supaya foreground dianggap berisi glyph. */
        private const val MIN_GLYPH_FRACTION: Float = 0.02f

        /**
         * Chroma-key background legacy (lihat [tryKeyOutBackground]):
         * sudut harus saling cocok dalam jarak channel total ini.
         */
        private const val KEY_CORNER_MAX_DISTANCE: Int = 48

        /** Jarak warna dari background yang langsung dibuat transparan. */
        private const val KEY_DISTANCE_FULL: Int = 32

        /** Batas atas zona feather (jarak ini ke atas dipertahankan penuh). */
        private const val KEY_DISTANCE_FEATHER: Int = 96

        /** Fraksi piksel terlihat minimum supaya hasil keying diterima. */
        private const val MIN_KEYED_FRACTION: Float = 0.05f

        /**
         * Opasitas isi plate. v1.1.4 Bagian 2/3: SOLID — 1.0 di semua
         * perangkat, wallpaper tidak lagi terlihat menembus plate.
         * Perbedaan kaca/frosted peninggalan Wave 3 dihapus: keduanya
         * kini 1.0, cabang `frostedPlate` dipertahankan supaya call
         * site (bitmap + placeholder) tidak berubah.
         */
        const val PLATE_ALPHA_GLASS: Float = 1.0f
        const val PLATE_ALPHA_FROSTED: Float = 1.0f

        /** Opasitas border lime di sekeliling plate — tegas (v1.1.4 Bagian 2/3). */
        const val PLATE_BORDER_ALPHA_GLASS: Float = 0.90f
        const val PLATE_BORDER_ALPHA_FROSTED: Float = 0.90f

        /** Opasitas puncak sheen lime di tepi atas plate. */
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
