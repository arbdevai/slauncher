package com.arbdevai.slauncher.core.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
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
 * Implementasi [IconEngine]: ikon aplikasi di-render APA ADANYA,
 * seperti launcher normal — tanpa plate, tanpa border, tanpa mask,
 * tanpa chroma-key, tanpa backing glyph, tanpa analisis per-piksel.
 *
 * Alur [loadIcon]:
 * 1. Cek cache memori, lalu cache disk.
 * 2. Ambil drawable mentah: icon pack aktif dulu, bila tidak ada ikon
 *    untuk komponen ini, jatuh ke `PackageManager.getActivityIcon`.
 * 3. Render ke bitmap: drawable digambar penuh ke bitmap
 *    [sizePx] x [sizePx] apa adanya — `AdaptiveIconDrawable`
 *    menggambar foreground + background-nya sendiri, drawable legacy
 *    digambar utuh. Tidak ada pemrosesan apa pun di antara.
 * 4. Simpan hasil ke cache, kembalikan bitmap.
 *
 * Riwayat (v1.2.0 Bagian 2/6): pipeline ikon bertema DIHAPUS TOTAL —
 * plate squircle solid #1E1E1E + border lime (`drawPlate`),
 * mask squircle isi (`drawIconContent`, saveLayer + DST_IN),
 * foreground-saja AdaptiveIcon + backing glyph gelap
 * (`drawAdaptiveIconContent`, `analyzeGlyph`, `drawGlyphBacking`,
 * `DARK_GLYPH_LUMINANCE`, `GLYPH_BACKING_*`, `GLYPH_ALPHA_THRESHOLD`,
 * `MIN_GLYPH_FRACTION`), chroma-key background legacy
 * (`tryKeyOutBackground`, `cornerMeanColor`, `KEY_*`,
 * `MIN_KEYED_FRACTION`), dan `GlassCapabilities.isLowRamDevice`
 * (varian frosted plate) beserta file `core/glass/GlassCapabilities.kt`
 * yang hanya dipakai pipeline ini. Alasan: pipeline itu yang
 * menghasilkan ikon kotak putih (CapCut), hitam tak terlihat (Jam),
 * dan terpotong (HMA-OSS); referensi desain (DrxTool) menampilkan
 * ikon aplikasi apa adanya. Menghapus analisis per-piksel saat render
 * juga menghilangkan salah satu penyumbang lag scroll drawer.
 *
 * Semua render berjalan di [Dispatchers.Default]; IO cache di
 * [Dispatchers.IO]. Bila seluruh sumber ikon gagal, hasil akhirnya
 * adalah ikon aplikasi sistem bawaan (`android.R.drawable.sym_def_app_icon`)
 * yang digambar apa adanya — bukan huruf atau inisial.
 *
 * Pack Volt bawaan (v1.4.0 Bagian 2/4): bila pack aktif adalah
 * [VoltIconPack.VOLT_ICON_PACK_ID] ("volt"), [loadIcon] memakai
 * jalur [loadVoltIcon] — glyph Material Symbols dari drawable bawaan
 * di-render [VoltIconRenderer] (tile squircle #1E1E1E + glyph tint
 * lime #C6F135). Aplikasi yang tidak ada di pemetaan
 * [VoltIconPack] memakai ikon asli apa adanya (tanpa tile, tanpa
 * tint, glyph tidak pernah ditebak); bila glyph gagal dimuat,
 * fallback yang sama + satu entri PERINGATAN di log Diagnostik
 * (sumber "ikon"). Pack eksternal dan mode Sistem tidak berubah
 * perilakunya sama sekali.
 *
 * Akar masalah scroll drawer blank-then-pop (v1.2.1 Bagian 4/4,
 * bukti log user v1.2.0: pemanasan 64 ikon dalam 214 ms, 0 di
 * antaranya >25 ms): pemanasan SUDAH mengisi cache memori + disk
 * (LauncherAppsRepository.warmUpIcons memanggil loadIcon yang
 * menaruh hasil ke keduanya), dan LRU memori (1/8 heap — di Redmi
 * 9C ~32 MB untuk heap 256 MB) jauh lebih besar dari 64 ikon drawer
 * (56dp x densitas ~2.0 = 112px, ~49 KB per ikon, total ~3 MB).
 * Yang blank bukan karena cache kosong atau terlalu kecil, melainkan
 * karena AppIcon HANYA memuat lewat `produceState` dengan nilai
 * awal null: tiap item yang masuk komposisi — termasuk yang ikonnya
 * sudah hangat di memori — menampilkan placeholder di frame
 * pertamanya, karena korutin producer harus diluncurkan, [loadIcon]
 * melompat ke [Dispatchers.Default] walau hit memori, lalu hasilnya
 * memicu rekomposisi. Saat fling cepat, puluhan item masuk per
 * frame dan semuanya blank 1 frame atau lebih; item yang keluar
 * layar lalu masuk lagi mengulang produceState dari nol, jadi
 * blank muncul lagi saat scroll bolak-balik. Perbaikannya di sini
 * + AppIcon: [getCachedIcon] mengintip LRU secara sinkron saat
 * komposisi, jadi ikon hangat tampil di frame pertama tanpa
 * placeholder; yang dingin tetap memakai jalur async lama.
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
        val bitmap = if (pack == VoltIconPack.VOLT_ICON_PACK_ID) {
            loadVoltIcon(packageName, componentName, safeSize)
        } else {
            val drawable = resolveRawDrawable(pack, componentName)
            if (drawable != null) {
                renderIcon(drawable, safeSize)
            } else {
                renderFallback(safeSize)
            }
        }
        memoryCache.put(key, bitmap)
        iconCache.put(key, bitmap)
        iconCache.trimToSize()
        bitmap
    }

    /**
     * Intip sinkron cache memori (v1.2.1 Bagian 4/4): kunci yang sama
     * persis dengan [loadIcon] (packageName + versionCode + pack aktif
     * + ukuran), penjaga generasi yang sama — bila cache dibatalkan
     * di antara baca generasi dan baca memori, hasil ini basi dan
     * dikembalikan null supaya pemanggil memuat ulang. Baca LruCache
     * tersinkronisasi, aman dari main thread, tanpa sentuh disk.
     * `componentName` tidak masuk kunci (sama seperti [loadIcon]:
     * kunci memakai packageName; component hanya dipakai saat render
     * dari PackageManager) — parameter ini ada supaya signature
     * sejajar [loadIcon].
     */
    override fun getCachedIcon(
        packageName: String,
        componentName: ComponentName,
        versionCode: Long,
        sizePx: Int
    ): Bitmap? {
        val safeSize = sizePx.coerceAtLeast(MIN_SIZE_PX)
        val key = iconCache.cacheKey(packageName, versionCode, activeIconPack, safeSize)
        val readGeneration = generation.get()
        val hit = memoryCache.get(key)
        return if (hit != null && generation.get() == readGeneration) hit else null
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
     * Jalur render pack Volt bawaan (v1.4.0 Bagian 2/4).
     *
     * - Package ada di pemetaan [VoltIconPack]: glyph di-render
     *   [VoltIconRenderer] (tile squircle + glyph lime).
     * - Package tidak ada di pemetaan: ikon asli dari PackageManager
     *   APA ADANYA — tanpa tile, tanpa tint, glyph tidak ditebak.
     * - Glyph gagal dimuat: fallback ke ikon asli yang sama, plus
     *   satu entri PERINGATAN di log Diagnostik (sumber "ikon").
     *   Bukan crash, bukan placeholder kosong.
     *
     * Dipanggil dari [loadIcon] yang sudah berjalan di
     * [Dispatchers.Default]; kunci cache sudah memuat string pack
     * "volt", jadi hasil Volt tidak pernah bentrok dengan entri
     * Sistem/pack eksternal.
     */
    private fun loadVoltIcon(
        packageName: String,
        component: ComponentName,
        sizePx: Int
    ): Bitmap {
        val voltRes = VoltIconPack.getVoltDrawableRes(packageName)
        if (voltRes != null) {
            val rendered = try {
                VoltIconRenderer.render(context, voltRes, sizePx)
            } catch (e: Exception) {
                null
            }
            if (rendered != null) return rendered
            AppLogger.log(
                "ikon",
                "Glyph Volt gagal dimuat (res $voltRes), memakai ikon asli aplikasi",
                AppLogger.LogLevel.PERINGATAN
            )
        }
        val drawable = resolveRawDrawable(null, component)
        return if (drawable != null) {
            renderIcon(drawable, sizePx)
        } else {
            renderFallback(sizePx)
        }
    }

    /**
     * Mengambil drawable mentah untuk satu komponen: icon pack aktif dulu,
     * lalu ikon sistem dari PackageManager. Mengembalikan null bila
     * keduanya gagal.
     *
     * Pack Volt ("volt") BUKAN pack eksternal: tidak ada paket
     * terinstal bernama itu, jadi [IconPackRepository] sengaja
     * dilewati untuk pack ini — jalurnya ditangani [loadVoltIcon].
     * Pack eksternal dan mode Sistem (pack null) berperilaku persis
     * seperti sebelum v1.4.0.
     */
    private fun resolveRawDrawable(
        pack: String?,
        component: ComponentName
    ): Drawable? {
        if (pack != null && pack != VoltIconPack.VOLT_ICON_PACK_ID) {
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
     * Me-render [drawable] ke bitmap persegi [sizePx] x [sizePx] APA
     * ADANYA: drawable digambar penuh ke seluruh bitmap, tanpa plate,
     * tanpa border, tanpa mask, tanpa analisis piksel. AdaptiveIcon
     * menggambar background + foreground-nya sendiri; drawable legacy
     * maupun dari icon pack digambar utuh dengan cara yang sama.
     */
    private fun renderIcon(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val safeDrawable = try {
            drawable.mutate()
        } catch (e: Exception) {
            drawable
        }
        safeDrawable.setBounds(0, 0, sizePx, sizePx)
        safeDrawable.draw(canvas)
        return bitmap
    }

    /**
     * Bitmap darurat: ikon aplikasi sistem bawaan, digambar apa adanya
     * seperti [renderIcon]. Dipakai bila drawable mentah tidak bisa
     * didapat atau render gagal.
     */
    private fun renderFallback(sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val fallback = try {
            context.getDrawable(android.R.drawable.sym_def_app_icon)
        } catch (e: Exception) {
            null
        }
        if (fallback != null) {
            val safeFallback = try {
                fallback.mutate()
            } catch (e: Exception) {
                fallback
            }
            safeFallback.setBounds(0, 0, sizePx, sizePx)
            safeFallback.draw(canvas)
        }
        return bitmap
    }

    companion object {
        /** Batas cache memori: 1/8 heap maksimum, dalam KB. */
        private val MEMORY_CACHE_MAX_KB: Int =
            (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt().coerceAtLeast(1024)

        private const val MIN_SIZE_PX = 1
    }
}
