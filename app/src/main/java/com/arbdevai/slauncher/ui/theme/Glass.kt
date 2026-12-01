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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.core.glass.GlassMode
import com.arbdevai.slauncher.data.wallpaper.WallpaperEntryPoint
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.Shadow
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
 * Specular highlight + edge light untuk semua permukaan kaca, dari
 * efek shader Backdrop alpha03 ([Highlight] + [HighlightStyle.Default]):
 * garis terang 1 dp di sekeliling bentuk, putih 0.6 dengan arah cahaya
 * 45 derajat dan falloff 1 (sisi yang menghadap cahaya paling terang,
 * sisi tegak lurus meredup — seperti pantulan tepi kaca iOS). Sebelum
 * Wave 3 nilai ini dipakai secara implisit lewat default `drawBackdrop`
 * (lebar 0.5 dp, putih 0.5); sekarang eksplisit dan sedikit diperkuat
 * agar tepi kaca terbaca di atas wallpaper ramai. Di mode BLUR (API
 * 31-32, tanpa RuntimeShader) shader sudutnya tidak aktif dan highlight
 * jatuh ke garis polos dengan warna dan blur yang sama — tetap ada
 * edge light, hanya tanpa variasi sudut. Di mode SOLID tidak ada
 * drawBackdrop, jadi edge light diganti overlay Compose (lihat
 * [glassEdgeLightBrush] + sheen di [GlassSurface]).
 *
 * InnerShadow Backdrop sengaja TIDAK dipakai: ia menggelapkan rim dalam
 * permukaan, tepat di tempat ikon/teks duduk, dan highlight + border
 * sudah cukup mendefinisikan tepi.
 */
private val GlassHighlight = Highlight(
    width = 1.dp,
    blurRadius = 0.5.dp,
    alpha = 0.9f,
    style = HighlightStyle.Default(
        color = Color.White.copy(alpha = 0.6f),
        angle = 45f,
        falloff = 1f
    )
)

/** Bayangan jatuh sheet bawah: lebih besar dari permukaan lain karena sheet paling luas. */
private val GlassSheetShadow = Shadow(
    radius = 32.dp,
    offset = DpOffset(0.dp, 6.dp),
    color = Color.Black.copy(alpha = 0.14f)
)

/**
 * Kuas edge light untuk permukaan yang tidak bisa memakai shader
 * (mode SOLID + menu long-press di jendela popup): gradien vertikal
 * putih — terang di tepi atas, redup di tengah, sedikit naik lagi di
 * bawah — sebagai border. Meniru arah cahaya 45 derajat dari
 * [GlassHighlight] sejauh yang bisa dilakukan border Compose.
 */
private fun glassEdgeLightBrush(): Brush = Brush.verticalGradient(
    listOf(
        Color.White.copy(alpha = 0.28f),
        Color.White.copy(alpha = 0.08f),
        Color.White.copy(alpha = 0.16f)
    )
)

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
 *
 * Highlight + bayangan: di mode refraksi/blur dipakai efek shader
 * Backdrop ([GlassHighlight] + [shadow], eksplisit — bukan default
 * implisit `drawBackdrop`); di mode solid diganti overlay Compose
 * (border gradien [glassEdgeLightBrush] + sheen atas + bayangan jatuh
 * 12 dp) agar tepi kaca tetap terbaca tanpa shader.
 *
 * Tuning lens/blur (Wave 3, dari semantik shader — BELUM dicek visual
 * di HP, lihat catatan di bawah): shader lens membiaskan pita sedalam
 * `refractionHeight` dari tepi, dengan geseran sampel maksimum
 * `refractionAmount` tepat di tepi yang mengecil mengikuti
 * `circleMap` ke arah dalam; rasio amount/height dipertahankan 0.5 di
 * semua token supaya sampel tidak pernah keluar jauh dari permukaan.
 * Zona datar di tengah = tinggi permukaan − 2 × height: dock ~64 dp
 * dengan height 20 dp menyisakan ~24 dp datar, bilah pencarian ~56 dp
 * dengan height 16 dp menyisakan ~24 dp datar, sheet yang tinggi
 * memakai rim 28 dp. Blur diturunkan (20→16, 16→12) karena blur
 * diterapkan SEBELUM lens dalam rantai efek — lens mengambil backdrop
 * yang sudah di-blur sebagai input `content`-nya — sehingga blur
 * berat + lens kuat melunakkan rim dua kali dan mengaburkan refraksi;
 * blur yang lebih ringan membiarkan lens terbaca sementara tint tetap
 * menjaga keterbacaan. Alpha tint gelap 0.45→0.35 supaya refraksi
 * lebih terlihat (tint digambar DI ATAS backdrop hasil refraksi);
 * alpha wallpaper terang 0.68 dan solid 0.92 tidak diubah karena
 * keterbacaan teks terang di atas wallpaper terang tidak boleh
 * dikorbankan. SEMUA nilai ini tetap butuh cek visual di Pixel 9 Pro
 * XL (refraksi) dan Redmi 9C (solid) — smoke test Wave 3.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    refractionHeight: Dp,
    refractionAmount: Dp,
    blurRadius: Dp,
    shadow: Shadow = Shadow.Default,
    content: @Composable BoxScope.() -> Unit
) {
    val mode = LocalGlassMode.current
    val backdrop = LocalGlassBackdrop.current
    // Penyesuaian terang-gelap wallpaper (Wave 2, dipertahankan Wave 3):
    // di wallpaper terang, permukaan kaca dibuat lebih opak dan border
    // lebih tegas supaya teks di atasnya tetap terbaca; di wallpaper
    // gelap nilai dasar dipertahankan. Mode solid sudah hampir opak,
    // jadi tidak berubah.
    val wallpaperLuminance = LocalWallpaperLuminance.current
    val isLightWallpaper = wallpaperLuminance != null &&
        wallpaperLuminance > LIGHT_WALLPAPER_LUMINANCE
    val fallbackAlpha = when {
        mode == GlassMode.SOLID -> 0.92f
        isLightWallpaper -> 0.68f
        else -> 0.35f
    }
    val fallbackColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = fallbackAlpha)
    val borderAlpha = if (isLightWallpaper) 0.62f else 0.50f
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = borderAlpha)

    // Mode solid, atau backdrop belum tersedia: tanpa shader, pakai
    // overlay Compose (border gradien + sheen + bayangan jatuh).
    val useFallbackSurface = mode == GlassMode.SOLID || backdrop == null
    val density = LocalDensity.current
    val solidSheenBrush = remember(density) {
        Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
            startY = 0f,
            endY = with(density) { 28.dp.toPx() }
        )
    }

    val glassModifier = when {
        mode == GlassMode.REFRACTION && backdrop != null -> modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                blur(blurRadius.toPx())
                lens(refractionHeight.toPx(), refractionAmount.toPx())
            },
            highlight = { GlassHighlight },
            shadow = { shadow }
        )

        mode == GlassMode.BLUR && backdrop != null -> modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(blurRadius.toPx()) },
            highlight = { GlassHighlight },
            shadow = { shadow }
        )

        else -> modifier.shadow(12.dp, shape)
    }

    Box(
        modifier = glassModifier
            .background(fallbackColor, shape)
            .then(
                if (useFallbackSurface) {
                    Modifier.border(1.dp, glassEdgeLightBrush(), shape)
                } else {
                    Modifier.border(1.dp, borderColor, shape)
                }
            ),
    ) {
        if (useFallbackSurface) {
            // Sheen atas di BAWAH konten: hanya menint permukaan,
            // tidak menimpa ikon/teks.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(solidSheenBrush, shape)
            )
        }
        content()
    }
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
        refractionHeight = 20.dp,
        refractionAmount = 10.dp,
        blurRadius = 16.dp,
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
        refractionHeight = 16.dp,
        refractionAmount = 8.dp,
        blurRadius = 12.dp,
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
        refractionHeight = 28.dp,
        refractionAmount = 14.dp,
        blurRadius = 16.dp,
        shadow = GlassSheetShadow,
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
        refractionHeight = 20.dp,
        refractionAmount = 10.dp,
        blurRadius = 16.dp,
        content = content
    )
}

/**
 * Warna wadah menu long-press. Menu tampil di jendela popup terpisah,
 * sehingga refraksi lapisan backdrop tidak bisa dipakai di sana:
 * menunya memakai permukaan translusen netral (frosted) yang tetap
 * memperlihatkan wallpaper di belakangnya, atau solid pada mode solid.
 * Di wallpaper terang alpha naik supaya teks terang tetap terbaca
 * (bila CompositionLocal tidak sampai ke dalam popup, nilainya null
 * dan menu jatuh ke 0.88 — tetap aman, tidak crash).
 */
@Composable
fun GlassMenuContainerColor(): Color {
    val mode = LocalGlassMode.current
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val isLightWallpaper = LocalWallpaperLuminance.current?.let {
        it > LIGHT_WALLPAPER_LUMINANCE
    } ?: false
    return when {
        mode == GlassMode.SOLID -> base
        isLightWallpaper -> base.copy(alpha = 0.92f)
        else -> base.copy(alpha = 0.88f)
    }
}

/**
 * Garis tepi menu long-press, senada dengan permukaan kaca lainnya:
 * memakai kuas edge light yang sama dengan mode solid, karena menu
 * juga tidak punya highlight shader.
 */
@Composable
fun GlassMenuBorder(): BorderStroke {
    return BorderStroke(1.dp, glassEdgeLightBrush())
}
