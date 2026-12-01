package com.arbdevai.slauncher.ui.components

import android.app.Application
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arbdevai.slauncher.core.glass.GlassCapabilities
import com.arbdevai.slauncher.core.icons.IconEngineEntryPoint
import com.arbdevai.slauncher.core.icons.IconEngineImpl
import com.arbdevai.slauncher.core.icons.SquircleShape
import dagger.hilt.android.EntryPointAccessors
import android.content.ComponentName

/**
 * Menampilkan ikon aplikasi yang sudah dinormalisasi oleh IconEngine.
 *
 * Bitmap dimuat sekali per kombinasi aplikasi, versionCode, ukuran
 * render, dan generasi cache ikon (naik saat icon pack diganti),
 * sehingga pergantian pack langsung me-render ulang semua ikon.
 * Selama loading atau bila pemuatan gagal, yang tampil adalah plate
 * solid yang sama dengan hasil render [IconEngineImpl] (isi opak
 * #1E1E1E + sheen lime atas + border lime tegas, bukan spinner dan
 * bukan lagi kotak solid) dengan ukuran yang sama, sehingga layout
 * tidak bergeser dan tidak ada kedipan saat ikon selesai dimuat.
 * Aturan opasitas placeholder sama dengan bitmap agar keduanya
 * identik di semua HP (sejak v1.1.4 Bagian 2/3 keduanya solid
 * penuh, tanpa perbedaan kaca/frosted).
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
    val bitmap by produceState<ImageBitmap?>(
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
            // placeholder solid tampil sebagai gantinya. Render
            // ulang dicoba lagi saat item masuk layar berikutnya
            // (produceState berjalan ulang bila kunci berubah).
            null
        }
    }
    val loadedBitmap = bitmap
    if (loadedBitmap != null) {
        Image(
            bitmap = loadedBitmap,
            contentDescription = contentDescription,
            modifier = modifier.size(size)
        )
    } else {
        GlassIconPlaceholder(size = size, modifier = modifier)
    }
}

/**
 * Placeholder plate solid — dipakai saat bitmap ikon belum termuat dan
 * untuk slot kosong (mis. mini-grid folder). Nilai sama dengan plate
 * bitmap di [IconEngineImpl] (satu sumber kebenaran lewat konstanta
 * di sana) agar placeholder dan ikon hasil render terlihat identik.
 */
@Composable
fun GlassIconPlaceholder(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val frostedPlate = remember(context.applicationContext) {
        GlassCapabilities.isLowRamDevice(context.applicationContext)
    }
    val plateAlpha = if (frostedPlate) {
        IconEngineImpl.PLATE_ALPHA_FROSTED
    } else {
        IconEngineImpl.PLATE_ALPHA_GLASS
    }
    val borderAlpha = if (frostedPlate) {
        IconEngineImpl.PLATE_BORDER_ALPHA_FROSTED
    } else {
        IconEngineImpl.PLATE_BORDER_ALPHA_GLASS
    }
    val sheenAlpha = if (frostedPlate) {
        IconEngineImpl.PLATE_SHEEN_ALPHA_FROSTED
    } else {
        IconEngineImpl.PLATE_SHEEN_ALPHA_GLASS
    }
    Box(
        modifier = modifier
            .size(size)
            .background(
                Color(IconEngineImpl.PLATE_FILL_COLOR).copy(alpha = plateAlpha),
                SquircleShape()
            )
            .border(1.dp, Color(IconEngineImpl.PLATE_ACCENT_COLOR).copy(alpha = borderAlpha), SquircleShape())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(IconEngineImpl.PLATE_ACCENT_COLOR).copy(alpha = sheenAlpha),
                            Color.Transparent
                        )
                    ),
                    SquircleShape()
                )
        )
    }
}
