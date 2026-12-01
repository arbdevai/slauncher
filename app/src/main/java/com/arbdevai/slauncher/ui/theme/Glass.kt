package com.arbdevai.slauncher.ui.theme

import android.app.Application
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.core.glass.GlassMode
import com.arbdevai.slauncher.data.wallpaper.WallpaperEntryPoint
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import dagger.hilt.android.EntryPointAccessors

/**
 * Mode kaca aktif untuk seluruh layar. Disediakan sekali di activity
 * utama dari pengaturan tersimpan; token kaca membaca nilai ini.
 */
val LocalGlassMode = compositionLocalOf { GlassMode.SOLID }

/**
 * Lapisan latar yang direkam untuk direfraksi. Disediakan sekali di
 * activity utama; latar wallpaper mendaftarkan dirinya ke lapisan ini.
 */
val LocalGlassBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/**
 * Luminance wallpaper aktif (ruang gamma sRGB, 0..1), disediakan oleh
 * [WallpaperBackground] untuk subtree-nya. Null bila tidak ada
 * wallpaper (fallback latar tema). Dipakai [GlassSurface] untuk
 * menyesuaikan opasitas kaca dengan terang-gelap wallpaper.
 */
val LocalWallpaperLuminance = compositionLocalOf<Float?> { null }

/** Ambang luminance: di atas nilai ini wallpaper dianggap terang. */
private const val LIGHT_WALLPAPER_LUMINANCE = 0.5f

/** Opasitas scrim gelap di atas wallpaper terang, agar teks terang tetap terbaca. */
private const val LIGHT_WALLPAPER_SCRIM_ALPHA = 0.22f

/**
 * Latar belakang layar launcher: wallpaper aktif dari
 * [WallpaperRepository] (sistem / bawaan / gambar sendiri), di belakang
 * konten, agar refraksi kaca punya sesuatu untuk dibiaskan. Bila
 * wallpaper tidak tersedia, jatuh ke warna latar tema yang solid.
 * Latar ini juga direkam sebagai lapisan backdrop untuk permukaan kaca,
 * dan menyediakan luminance wallpaper aktif ke subtree.
 *
 * Keterbacaan di wallpaper terang: bila luminance di atas ambang,
 * scrim gelap tipis digambar di atas gambar (teks dan ikon di Home
 * memakai warna terang dari tema gelap), dan [GlassSurface] menaikkan
 * alpha fallback + border-nya. Di wallpaper gelap tidak ada yang
 * berubah.
 */
@Composable
fun WallpaperBackground(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context.applicationContext) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext as Application,
            WallpaperEntryPoint::class.java
        )
        entryPoint.wallpaperRepository()
    }
    val wallpaperState by repository.wallpaperState.collectAsStateWithLifecycle()
    val backdrop = LocalGlassBackdrop.current
    val image = remember(wallpaperState.bitmap) {
        wallpaperState.bitmap?.asImageBitmap()
    }

    val layerModifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
    CompositionLocalProvider(LocalWallpaperLuminance provides wallpaperState.luminance) {
        Box(modifier = modifier.then(layerModifier)) {
            val bitmap = image
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (wallpaperState.isLight) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = LIGHT_WALLPAPER_SCRIM_ALPHA))
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                )
            }
        }
    }
}

/**
 * Permukaan kaca generik. Bukan blur + alpha: pada mode refraksi, isi
 * lapisan latar di belakang permukaan dibiaskan geometris real-time
 * lewat shader AGSL, lalu ditutup warna permukaan translusen netral
 * agar konten di atasnya tetap terbaca. Pada mode blur hanya efek blur
 * yang dipakai; pada mode solid permukaannya hampir opak tanpa efek.
 * Warna latar selalu digambar di bawah lapisan refraksi, sehingga
 * permukaan tetap terlihat walau lapisan backdrop belum terekam.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    refractionHeight: Dp,
    refractionAmount: Dp,
    blurRadius: Dp,
    content: @Composable BoxScope.() -> Unit
) {
    val mode = LocalGlassMode.current
    val backdrop = LocalGlassBackdrop.current
    // Penyesuaian terang-gelap wallpaper (Wave 2; nilai lens/blur tidak
    // diubah — itu ranah Wave 3): di wallpaper terang, permukaan kaca
    // dibuat lebih opak dan border lebih tegas supaya teks di atasnya
    // tetap terbaca; di wallpaper gelap nilai lama dipertahankan.
    // Mode solid sudah hampir opak, jadi tidak berubah.
    val wallpaperLuminance = LocalWallpaperLuminance.current
    val isLightWallpaper = wallpaperLuminance != null &&
        wallpaperLuminance > LIGHT_WALLPAPER_LUMINANCE
    val fallbackAlpha = when {
        mode == GlassMode.SOLID -> 0.92f
        isLightWallpaper -> 0.68f
        else -> 0.45f
    }
    val fallbackColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = fallbackAlpha)
    val borderAlpha = if (isLightWallpaper) 0.62f else 0.45f
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = borderAlpha)

    val glassModifier = when {
        mode == GlassMode.REFRACTION && backdrop != null -> modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                blur(blurRadius.toPx())
                lens(refractionHeight.toPx(), refractionAmount.toPx())
            }
        )

        mode == GlassMode.BLUR && backdrop != null -> modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(blurRadius.toPx()) }
        )

        else -> modifier
    }

    Box(
        modifier = glassModifier
            .background(fallbackColor, shape)
            .border(1.dp, borderColor, shape),
        content = content
    )
}

/**
 * Token kaca untuk dock di layar utama.
 */
@Composable
fun GlassDock(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        refractionHeight = 28.dp,
        refractionAmount = 14.dp,
        blurRadius = 20.dp,
        content = content
    )
}

/**
 * Token kaca untuk bilah pencarian.
 */
@Composable
fun GlassSearchBar(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        refractionHeight = 24.dp,
        refractionAmount = 12.dp,
        blurRadius = 16.dp,
        content = content
    )
}

/**
 * Token kaca untuk sheet bawah (lembar bawah).
 */
@Composable
fun GlassSheet(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        refractionHeight = 32.dp,
        refractionAmount = 16.dp,
        blurRadius = 20.dp,
        content = content
    )
}

/**
 * Token kaca untuk folder aplikasi. UI folder penuh dikerjakan di Fase 3;
 * token ini sudah siap dipakai.
 */
@Composable
fun GlassFolder(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        refractionHeight = 28.dp,
        refractionAmount = 14.dp,
        blurRadius = 20.dp,
        content = content
    )
}

/**
 * Warna wadah menu long-press. Menu tampil di jendela popup terpisah,
 * sehingga refraksi lapisan backdrop tidak bisa dipakai di sana:
 * menunya memakai permukaan translusen netral (frosted) yang tetap
 * memperlihatkan wallpaper di belakangnya, atau solid pada mode solid.
 */
@Composable
fun GlassMenuContainerColor(): Color {
    val mode = LocalGlassMode.current
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    return if (mode == GlassMode.SOLID) base else base.copy(alpha = 0.88f)
}

/**
 * Garis tepi menu long-press, senada dengan permukaan kaca lainnya.
 */
@Composable
fun GlassMenuBorder(): BorderStroke {
    return BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
}
