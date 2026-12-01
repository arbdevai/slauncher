package com.arbdevai.slauncher.ui.theme

import android.app.Application
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
 * Permukaan launcher v1.2.0 (rewrite UI dari nol).
 *
 * Keputusan user 2026-12-02 ~03:57 WIB: rewrite UI dari nol karena
 * patch berlapis tidak pernah memperbaiki fondasi. Bukti analisis
 * v1.1.5: border lime 1 dp alpha 0.55 di semua permukaan GlassSurface
 * + border plate 0.90 dibaca user sebagai "garis tepi"; tint lime
 * 0.06-0.08 di atas #1E1E1E memberi warna zaitun kotor. Referensi
 * desain (DrxTool v1.4.6): background hitam pekat #000000; kartu
 * solid abu gelap TANPA border, TANPA tint, TANPA gradien, TANPA
 * shadow permukaan; lime #C6F135 HANYA sebagai isi solid (tombol
 * utama, chip, pill aktif) — tidak pernah sebagai garis tepi/tint.
 *
 * Aturan token ini:
 * - Permukaan = warna solid dari [Theme.kt] (`surfaceContainerHigh`
 *   #1E1E1E, `surfaceContainerHighest` #2A2A2A) — TIDAK didefinisi
 *   ulang di sini, pakai `MaterialTheme.colorScheme` langsung.
 * - TANPA border, TANPA tint, TANPA shadow permukaan, TANPA gradien.
 * - Lime hanya sebagai isi solid lewat [SlauncherAccentSurface]
 *   (`secondaryContainer` = #C6F135 di kedua tema, isi hitam).
 *
 * File ini menggantikan `ui/theme/Glass.kt` (dihapus total di
 * v1.2.0 Bagian 1/6): `GlassSurface`, `GlassDock`, `GlassSearchBar`,
 * `GlassSheet`, `GlassFolder`, tint lime/putih, shadow 24 dp,
 * `glassEdgeLightColor`, `GlassMenuContainerColor`/`GlassMenuBorder`.
 * `WallpaperBackground` PINDAH ke sini utuh dari Glass.kt (bukan
 * permukaan kaca — itu gambar latar user, tetap tampil) supaya
 * import `ui.theme.WallpaperBackground` di call site tidak berubah.
 */

/** Opasitas scrim gelap di atas wallpaper terang, agar teks terang tetap terbaca. */
private const val LIGHT_WALLPAPER_SCRIM_ALPHA = 0.22f

/**
 * Latar belakang layar launcher: wallpaper aktif dari
 * [WallpaperRepository] (sistem / bawaan / gambar sendiri), di belakang
 * konten.
 *
 * Tiga keadaan, sesuai [WallpaperState]:
 * - bitmap tersedia (bawaan, gambar sendiri, atau sistem di Android 12
 *   ke bawah): gambar digambar penuh, ContentScale.Crop.
 * - showSystemWallpaper (sistem di Android 13+, live wallpaper, atau
 *   bitmap sistem gagal dimuat): TIDAK menggambar apa-apa yang opak —
 *   wallpaper digambar OS di belakang jendela (FLAG_SHOW_WALLPAPER di
 *   MainActivity) dan latar tema hitam di sini justru akan
 *   menutupinya. Ini perbaikan v1.2.0 Bagian 5/6 atas kegagalan muat
 *   wallpaper sistem di setiap launch (Android 14 memblokir akses
 *   wallpaper langsung — lihat WallpaperRepository).
 * - selain itu (mis. bitmap bawaan gagal digenerate — praktis tidak
 *   pernah): jatuh ke warna latar tema yang solid.
 *
 * Keterbacaan di wallpaper terang: bila wallpaper tergolong terang,
 * scrim gelap tipis digambar di atas gambar (teks dan ikon di Home
 * memakai warna terang dari tema gelap). Di wallpaper gelap tidak ada
 * yang berubah. Latar ini murni gambar latar — tidak ada lapisan
 * backdrop yang direkam, tidak ada blur/refraksi.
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
        } else if (wallpaperState.showSystemWallpaper) {
            // Wallpaper sistem digambar OS di belakang jendela:
            // sengaja tidak menggambar latar apa pun di sini.
            // Hanya scrim bila wallpaper tergolong terang.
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
 * Permukaan solid generik: satu lapis warna opak, tanpa border,
 * tanpa tint, tanpa shadow. Warna default `surfaceContainerHigh`
 * (#1E1E1E di tema gelap, netral terang di tema terang).
 */
@Composable
fun SlauncherSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.background(color, shape)
    ) {
        content()
    }
}

/**
 * Permukaan solid untuk aksi utama / aktif: isi lime #C6F135 penuh
 * (`secondaryContainer` di kedua tema) dengan isi hitam
 * (`onSecondaryContainer`). Satu-satunya tempat lime dipakai sebagai
 * permukaan — tidak pernah sebagai garis tepi atau tint.
 */
@Composable
fun SlauncherAccentSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.background(
            MaterialTheme.colorScheme.secondaryContainer,
            shape
        )
    ) {
        content()
    }
}

/** Token permukaan solid untuk dock di layar utama (radius 24). */
@Composable
fun SlauncherDock(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    SlauncherSurface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        content = content
    )
}

/** Token permukaan solid untuk bilah pencarian (radius 20). */
@Composable
fun SlauncherSearchBar(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    SlauncherSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        content = content
    )
}

/** Token permukaan solid untuk sheet bawah (radius atas 24). */
@Composable
fun SlauncherSheet(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    SlauncherSurface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        content = content
    )
}

/** Token permukaan solid untuk folder aplikasi (radius 20). */
@Composable
fun SlauncherFolder(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    SlauncherSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        content = content
    )
}
