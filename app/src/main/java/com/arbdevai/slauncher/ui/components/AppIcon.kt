package com.arbdevai.slauncher.ui.components

import android.app.Application
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.arbdevai.slauncher.core.icons.IconEngineEntryPoint
import dagger.hilt.android.EntryPointAccessors
import android.content.ComponentName

/**
 * Menampilkan ikon aplikasi yang di-render apa adanya oleh IconEngine.
 *
 * Bitmap dimuat sekali per kombinasi aplikasi, versionCode, ukuran
 * render, dan generasi cache ikon (naik saat icon pack diganti),
 * sehingga pergantian pack langsung me-render ulang semua ikon.
 *
 * v1.2.1 Bagian 4/4 — kenapa ada intip sinkron sebelum produceState:
 * produceState saja (nilai awal null) membuat TIAP item yang masuk
 * komposisi menampilkan placeholder di frame pertamanya, walau
 * ikonnya sudah hangat di cache memori — korutin producer harus
 * diluncurkan, loadIcon melompat ke Dispatchers.Default walau hit
 * memori, lalu hasilnya memicu rekomposisi. Saat fling cepat puluhan
 * item masuk per frame dan semuanya blank 1 frame atau lebih; item
 * yang keluar layar lalu masuk lagi mengulang produceState dari nol,
 * jadi blank muncul lagi saat scroll bolak-balik. Karena itu nilai
 * awal produceState adalah hasil intip sinkron cache memori
 * (IconEngine.getCachedIcon): ikon hangat langsung tampil di frame
 * pertama tanpa placeholder; yang dingin (null) tetap memakai jalur
 * async lama + placeholder seperti sebelumnya. Ganti pack: intip
 * mengembalikan null (memori dikosongkan invalidateAll) dan bitmap
 * lama tetap tampil selama produceState memuat yang baru — perilaku
 * lama dipertahankan, bukan placeholder.
 *
 * v1.4.3: intip hangat tidak lagi menjadi "nilai awal produceState"
 * melainkan jalan pintas penuh — bila intip mengembalikan bitmap,
 * produceState/loadIcon DILEWATI sama sekali (hemat 1 korutin +
 * 2 lompatan dispatcher per item masuk viewport). Hanya ikon dingin
 * yang memakai produceState, dengan nilai awal null + placeholder
 * seperti sebelumnya.
 *
 * Selama loading atau bila pemuatan gagal, yang tampil adalah kotak
 * polos netral ([IconPlaceholder]) dengan ukuran yang sama, sehingga
 * layout tidak bergeser dan tidak ada kedipan saat ikon selesai
 * dimuat.
 *
 * Bitmap sudah berasal dari cache disk IconEngine sendiri, jadi composable
 * ini sengaja tidak memakai Coil.
 */
@Composable
fun AppIcon(
    packageName: String,
    componentName: ComponentName,
    versionCode: Long,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val iconEngine = remember(context.applicationContext) {
        EntryPointAccessors.fromApplication(
            context.applicationContext as Application,
            IconEngineEntryPoint::class.java
        ).iconEngine()
    }
    val sizePx = (size.value * density).toInt().coerceAtLeast(1)
    val iconGeneration by iconEngine.iconGeneration.collectAsStateWithLifecycle()
    // v1.2.1 Bagian 4/4 (v1.4.3: jalan pintas penuh, bukan nilai
    // awal produceState): intip sinkron cache memori — ikon hangat
    // (pemanasan sekali per proses) langsung tampil di frame pertama
    // komposisi item, tanpa satu frame placeholder pun dan tanpa
    // korutin produceState. remember berkunci sama dengan
    // produceState supaya intip hanya dihitung ulang saat kunci
    // berubah; bila kunci berubah (mis. ganti pack), intip
    // mengembalikan null dan produceState di bawah memuat ulang
    // seperti sebelumnya.
    val warmBitmap = remember(
        iconEngine,
        packageName,
        componentName,
        versionCode,
        sizePx,
        iconGeneration
    ) {
        iconEngine.getCachedIcon(packageName, componentName, versionCode, sizePx)
            ?.asImageBitmap()
    }
    // v1.4.3: bila ikon hangat, tampilkan langsung TANPA produceState
    // sama sekali — hemat 1 korutin + 2 lompatan dispatcher per item
    // yang masuk viewport (dulu produceState tetap diluncurkan walau
    // nilai awalnya sudah hangat, dan producer-nya tetap melompat ke
    // Dispatchers.Default walau hit memori). Perilaku "bitmap lama
    // tetap tampil" dipertahankan: kunci remember/produceState sama
    // (package/component/version/size/generasi pack), jadi bila kunci
    // berubah (mis. ganti pack) intip mengembalikan null dan jalur
    // dingin di bawah memuat ulang seperti sebelumnya.
    val bitmap: ImageBitmap? = if (warmBitmap != null) {
        warmBitmap
    } else {
        val coldBitmap by produceState<ImageBitmap?>(
            null,
            packageName,
            componentName,
            versionCode,
            sizePx,
            iconGeneration
        ) {
            value = try {
                iconEngine.loadIcon(packageName, componentName, versionCode, sizePx)
                    .asImageBitmap()
            } catch (e: Throwable) {
                // Tangkap Throwable, bukan hanya Exception: kehabisan
                // memori (OutOfMemoryError) saat render bitmap ikon di
                // perangkat low-RAM tidak boleh membunuh launcher —
                // placeholder polos tampil sebagai gantinya. Render
                // ulang dicoba lagi saat item masuk layar berikutnya
                // (produceState berjalan ulang bila kunci berubah).
                null
            }
        }
        coldBitmap
    }
    val loadedBitmap = bitmap
    if (loadedBitmap != null) {
        Image(
            bitmap = loadedBitmap,
            contentDescription = contentDescription,
            modifier = modifier.size(size)
        )
    } else {
        IconPlaceholder(size = size, modifier = modifier)
    }
}

/**
 * Placeholder kotak polos netral — dipakai saat bitmap ikon belum
 * termuat dan untuk slot kosong (mis. mini-grid folder). Satu warna
 * solid permukaan (`surfaceContainerHigh`, #1E1E1E di tema gelap),
 * tanpa border, tanpa sheen, tanpa bentuk khusus; identik untuk
 * semua ukuran.
 *
 * Riwayat (v1.2.0 Bagian 2/6): `GlassIconPlaceholder` DIHAPUS —
 * plate squircle + border lime + varian frosted low-RAM
 * (`GlassCapabilities`, `IconEngineImpl.PLATE_*`) adalah bagian
 * pipeline ikon bertema yang dihapus total bersama `IconEngineImpl`
 * polos; placeholder kini kotak polos netral, bukan cermin plate.
 */
@Composable
fun IconPlaceholder(
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    )
}
