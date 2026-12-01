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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.data.wallpaper.WallpaperEntryPoint
import dagger.hilt.android.EntryPointAccessors

/**
 * Permukaan launcher — SOLID (v1.1.4).
 *
 * Keputusan user 2026-12-01 19:48 WIB: SEMUA efek blur + Liquid Glass
 * dicabut total, diganti permukaan solid. Yang dihapus di Bagian 1/3:
 * dependensi Kyant0 Backdrop (`io.github.kyant0:backdrop`),
 * `drawBackdrop` / `layerBackdrop`, `lens()`, `blur()`, `vibrancy()`,
 * `chromaticAberration`, highlight/shadow shader AGSL, dan lapisan
 * backdrop yang direkam di MainActivity. Tidak ada lagi backdrop capture
 * saat runtime — permukaan hanya tersusun dari warna solid + border +
 * bayangan Compose biasa, jadi biayanya nyaris nol di semua perangkat
 * (termasuk Redmi 9C yang sebelumnya memang sudah solid).
 *
 * Yang dipertahankan dari v1.1.3: palet OLED hitam + volt lime #C6F135
 * (tint lime tipis di tiap permukaan, border edge light lime), nama token
 * yang sama ([GlassDock], [GlassSearchBar], [GlassSheet], [GlassFolder])
 * supaya call site tidak berubah, [WallpaperBackground] (gambar wallpaper
 * user — itu bukan blur, tetap tampil), dan scrim gelap di atas wallpaper
 * terang supaya teks tetap terbaca.
 *
 * Riwayat: sebelum v1.1.4 permukaan memakai Backdrop 2.0.0-alpha03
 * (refraksi AGSL di API 33+, blur di API 31-32, solid di API 30 /
 * low-RAM). Seluruh plumbing itu — `GlassMode`, `resolveGlassMode`,
 * `rememberGlassMode`, `LocalGlassMode`, `LocalGlassBackdrop` — ikut
 * dihapus; yang tersisa dari `GlassCapabilities` hanya `isLowRamDevice`
 * (dipakai plate ikon frosted).
 */

/** Opasitas scrim gelap di atas wallpaper terang, agar teks terang tetap terbaca. */
private const val LIGHT_WALLPAPER_SCRIM_ALPHA = 0.22f

/**
 * Tint warna permukaan (v1.1.3 Bagian 1/5, palet DrxTool: OLED hitam +
 * volt lime #C6F135). Alpha sengaja kecil (0.05–0.08): warna dasar tetap
 * netral dari tema ([Theme.kt], skala true neutral); tint hanya aksen
 * tipis di atas permukaan solid supaya tidak terasa gelap polos. Bilah
 * pencarian tetap memakai tint putih ("bening", bukan lime).
 */
private val GlassTintDock = Color(0xFFC6F135).copy(alpha = 0.08f)
private val GlassTintSearchBar = Color.White.copy(alpha = 0.06f)
private val GlassTintSheet = Color(0xFFC6F135).copy(alpha = 0.06f)
private val GlassTintFolder = Color(0xFFC6F135).copy(alpha = 0.08f)

/**
 * Kuas edge light untuk semua permukaan solid: gradien vertikal LIME —
 * terang di tepi atas, redup di tengah, sedikit naik lagi di bawah —
 * sebagai border 1 dp. Satu-satunya penanda tepi sejak v1.1.4 (dulu
 * hanya pengganti highlight shader di mode solid / menu popup; kini
 * dipakai semua permukaan karena tidak ada lagi highlight shader).
 * v1.1.3 Bagian 3/5: ditegaskan (0.28/0.08/0.16 → 0.55/0.14/0.30)
 * supaya tepi terbaca di wallpaper ramai.
 */
private fun glassEdgeLightBrush(): Brush = Brush.verticalGradient(
    listOf(
        Color(0xFFC6F135).copy(alpha = 0.55f),
        Color(0xFFC6F135).copy(alpha = 0.14f),
        Color(0xFFC6F135).copy(alpha = 0.30f)
    )
)

/**
 * Latar belakang layar launcher: wallpaper aktif dari
 * [WallpaperRepository] (sistem / bawaan / gambar sendiri), di belakang
 * konten. Bila wallpaper tidak tersedia, jatuh ke warna latar tema yang
 * solid.
 *
 * Keterbacaan di wallpaper terang: bila wallpaper tergolong terang,
 * scrim gelap tipis digambar di atas gambar (teks dan ikon di Home
 * memakai warna terang dari tema gelap). Di wallpaper gelap tidak ada
 * yang berubah. Sejak v1.1.4 latar ini TIDAK lagi didaftarkan sebagai
 * lapisan backdrop (tidak ada yang merekamnya) — ia murni gambar latar.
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
    val image = remember(wallpaperState.bitmap) {
        wallpaperState.bitmap?.asImageBitmap()
    }

    Box(modifier = modifier) {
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

/**
 * Permukaan solid generik. Satu lapis warna opak
 * (`surfaceContainerHigh`: #1E1E1E di tema gelap, netral terang di tema
 * terang) + tint tipis + border edge light lime 1 dp + bayangan jatuh
 * Compose 24 dp. Tanpa efek backdrop apa pun: tidak ada blur, refraksi,
 * atau shader — dan tidak ada lagi adaptasi opasitas per mode/wallpaper,
 * karena permukaan opak selalu terbaca apa pun wallpaper di belakangnya.
 *
 * Nama fungsi dipertahankan (`GlassSurface`) supaya token dan call site
 * tidak berubah; yang berubah hanya isinya. Parameter lens/blur/shadow
 * shader dari versi kaca dihapus — tidak ada lagi yang membacanya.
 * Tint digambar DI ATAS warna dasar tapi DI BAWAH konten (matchParentSize
 * mengikuti ukuran Box hasil ukur konten tanpa memengaruhinya — jangan
 * ganti ke fillMaxSize: anak fillMaxSize di dalam Box yang ukurannya
 * ditentukan konten memaksa Box membesar mengikuti constraint masuk,
 * bug yang dulu menimpa sheen solid di mode SOLID).
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    tint: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .shadow(24.dp, shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
            .border(1.dp, glassEdgeLightBrush(), shape),
    ) {
        if (tint != Color.Transparent) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(tint, shape)
            )
        }
        content()
    }
}

/** Token permukaan solid untuk dock di layar utama (radius 24, tint lime 0.08). */
@Composable
fun GlassDock(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        tint = GlassTintDock,
        content = content
    )
}

/** Token permukaan solid untuk bilah pencarian (radius 20, tint bening 0.06). */
@Composable
fun GlassSearchBar(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        tint = GlassTintSearchBar,
        content = content
    )
}

/** Token permukaan solid untuk sheet bawah (radius atas 24, tint lime 0.06). */
@Composable
fun GlassSheet(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        tint = GlassTintSheet,
        content = content
    )
}

/** Token permukaan solid untuk folder aplikasi (radius 20, tint lime 0.08). */
@Composable
fun GlassFolder(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        tint = GlassTintFolder,
        content = content
    )
}

/**
 * Warna wadah menu long-press: solid opak `surfaceContainerHigh`.
 * Menu tampil di jendela popup terpisah; dulu memakai permukaan
 * translusen (frosted, alpha 0.88/0.92) karena tidak bisa memakai
 * refraksi backdrop antar-jendela — sejak v1.1.4 semua permukaan solid,
 * jadi menu ikut solid penuh. Teks tetap terbaca di semua wallpaper
 * karena wadahnya opak.
 */
@Composable
fun GlassMenuContainerColor(): Color {
    return MaterialTheme.colorScheme.surfaceContainerHigh
}

/**
 * Garis tepi menu long-press, senada dengan permukaan lainnya: memakai
 * kuas edge light lime yang sama.
 */
@Composable
fun GlassMenuBorder(): BorderStroke {
    return BorderStroke(1.dp, glassEdgeLightBrush())
}
