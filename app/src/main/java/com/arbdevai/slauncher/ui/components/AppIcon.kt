package com.arbdevai.slauncher.ui.components

import android.app.Application
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.arbdevai.slauncher.core.icons.IconEngineEntryPoint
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
 * squircle solid netral (placeholder, bukan spinner) dengan ukuran
 * yang sama, sehingga layout tidak bergeser.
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
        } catch (e: Exception) {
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
        Box(
            modifier = modifier
                .size(size)
                .background(Color(0xFF1E1E1E), SquircleShape())
        )
    }
}
