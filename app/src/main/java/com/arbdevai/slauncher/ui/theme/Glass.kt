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
import com.kyant.backdrop.effects.vibrancy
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
 * garis terang 1 dp di sekeliling bentuk, LIME 0.45 dengan arah cahaya
 * 45 derajat dan falloff 1 (sisi yang menghadap cahaya paling terang,
 * sisi tegak lurus meredup — seperti pantulan tepi kaca iOS). Sebelum
 * Wave 3 nilai ini dipakai secara implisit lewat default `drawBackdrop`
 * (lebar 0.5 dp, putih 0.5); Wave 3 membuatnya eksplisit dan diperkuat
 * (putih 0.6, blur 0.5 dp). Hotfix v1.1.1 melembutkannya lagi mengikuti
 * referensi "Liquid Glass Foundations" ("Highlight 12%"): putih
 * 0.6→0.45 dan blur 0.5→1 dp, jadi edge light lebih lembut dan lebar,
 * bukan garis keras — di wallpaper ramai tepi tetap terbaca, di
 * wallpaper tenang tampil seperti kaca referensi yang terang/lapang.
 * v1.1.3 Bagian 1/5: warna highlight putih→LIME #C6F135 (alpha tetap
 * 0.45) supaya identitas lime ada di tepi kaca, bukan cuma di tint.
 * Di mode BLUR (API 31-32, tanpa RuntimeShader) shader sudutnya tidak
 * aktif dan highlight jatuh ke garis polos dengan warna dan blur yang
 * sama — tetap ada edge light, hanya tanpa variasi sudut. Di mode SOLID
 * tidak ada drawBackdrop, jadi edge light diganti overlay Compose
 * (lihat [glassEdgeLightBrush] + sheen di [GlassSurface]); sheen solid
 * 0.10→0.12 mengikuti harfiah "Highlight 12%" dari referensi, dan
 * sejak v1.1.3 juga berwarna lime.
 *
 * v1.1.3 Bagian 3/5 (kaca real): highlight DIPERKUAT karena diagnosis
 * membuktikan rim lama hampir tak terlihat — baca sumber library
 * (`HighlightModifier.kt` alpha03): rim digambar sebagai stroke
 * `strokeWidth = ceil(width) * 2` dengan `Highlight.alpha` sebagai
 * alpha layer dan `style.color` sebagai warna cat, jadi rim lama
 * efektif hanya ~0.9 × 0.45 ≈ 0.4 (additif) dan blur 1 dp melunakkan
 * stroke 2 dp itu; gaya `Default` pula DIREKSIONAL (sudut 45°, falloff
 * 1) — tepi panjang horizontal dock/search yang tegak lurus cahaya
 * justru paling redup, tepat di tempat mata mencari rim. Maka: lebar
 * 1→1.5 dp, blur 1→0.5 dp (rim lebih tajam), alpha layer 0.9→1.0,
 * warna lime 0.45→0.60, falloff 1→0.5 (variasi sudut lebih landai,
 * rim terbaca di lebih banyak sisi). Gaya tetap `Default` (bukan
 * `Plain` seragam): cahaya terarah yang membuat kaca terlihat seperti
 * kaca, bukan outline neon — sesuai tuas kedua dari audit library
 * (lebarkan rim, pertahankan gaya direksional).
 *
 * InnerShadow Backdrop sengaja TIDAK dipakai: ia menggelapkan rim dalam
 * permukaan, tepat di tempat ikon/teks duduk, dan highlight + border
 * sudah cukup mendefinisikan tepi.
 */
private val GlassHighlight = Highlight(
    width = 1.5.dp,
    blurRadius = 0.5.dp,
    alpha = 1f,
    style = HighlightStyle.Default(
        color = Color(0xFFC6F135).copy(alpha = 0.60f),
        angle = 45f,
        falloff = 0.5f
    )
)

/**
 * Bayangan jatuh lembut ("Shadow soft" di referensi) untuk permukaan
 * kecil/menengah (dock, bilah pencarian, folder): radius 28 dp, offset
 * y 4 dp, hitam 0.16 — lebih besar dan lebih redup dari [Shadow.Default]
 * Backdrop, jadi bayangan menyebar halus, bukan garis keras di bawah
 * permukaan. Sheet memakai [GlassSheetShadow] yang lebih besar karena
 * paling luas. v1.1.3 Bagian 3/5: radius 24→28, alpha 0.12→0.16 —
 * bayangan lebih tegas supaya permukaan terangkat dari wallpaper dan
 * tidak menyatu dengan blur.
 */
private val GlassSoftShadow = Shadow(
    radius = 28.dp,
    offset = DpOffset(0.dp, 4.dp),
    color = Color.Black.copy(alpha = 0.16f)
)

/** Bayangan jatuh sheet bawah: lebih besar dari permukaan lain karena sheet paling luas. */
private val GlassSheetShadow = Shadow(
    radius = 36.dp,
    offset = DpOffset(0.dp, 6.dp),
    color = Color.Black.copy(alpha = 0.18f)
)

/**
 * Tint warna kaca per permukaan (v1.1.3 Bagian 1/5, palet DrxTool:
 * OLED hitam + volt lime #C6F135 — MENGGANTIKAN rona langit/teal
 * hotfix v1.1.1). Alpha sengaja kecil (0.05–0.08): warna dasar tetap
 * netral dari tema ([Theme.kt], skala true neutral), tint hanya aksen
 * tipis di atas kaca supaya permukaan tidak terasa gelap polos dan
 * memantulkan rona lime seperti aksen DrxTool. Satu keluarga rona
 * lime untuk semua permukaan agar konsisten; sheet memakai alpha
 * lebih kecil karena permukaannya paling luas. Bilah pencarian tetap
 * memakai tint putih ("bening", bukan langit/teal — sengaja tidak
 * diubah di Bagian 1/5). Tint digambar sebagai overlay DI ATAS warna
 * fallback netral dan DI BAWAH konten (lihat [GlassSurface]), di
 * semua mode termasuk SOLID — jadi Redmi 9C ikut mendapat rona,
 * bukan permukaan gelap polos. Dampak kontras dapat diabaikan:
 * alpha <= 0.08 di atas surfaceContainerHigh tidak mengubah
 * keterbacaan teks; adaptasi luminance Wave 2 tetap berlaku penuh.
 * v1.1.3 Bagian 3/5: nilai dasar ini DIPAKAI APA ADANYA di mode BLUR,
 * tapi [GlassSurface] menyesuaikannya per mode — mode REFRACTION
 * dikali 0.6 (tint di atas refraksi menutupi efek lens, jadi
 * dikecilkan), mode SOLID dikali 1.5 (tanpa refraksi, tint adalah
 * satu-satunya rona lime permukaan, jadi ditegaskan).
 */
private val GlassTintDock = Color(0xFFC6F135).copy(alpha = 0.08f)
private val GlassTintSearchBar = Color.White.copy(alpha = 0.06f)
private val GlassTintSheet = Color(0xFFC6F135).copy(alpha = 0.06f)
private val GlassTintFolder = Color(0xFFC6F135).copy(alpha = 0.08f)

/**
 * Kuas edge light untuk permukaan yang tidak bisa memakai shader
 * (mode SOLID + menu long-press di jendela popup): gradien vertikal
 * LIME — terang di tepi atas, redup di tengah, sedikit naik lagi di
 * bawah — sebagai border. Meniru arah cahaya 45 derajat dari
 * [GlassHighlight] sejauh yang bisa dilakukan border Compose.
 * v1.1.3 Bagian 1/5: putih→lime supaya identitas lime ada bahkan di
 * Redmi 9C mode SOLID (tanpa shader sama sekali).
 * v1.1.3 Bagian 3/5: ditegaskan (0.28/0.08/0.16 → 0.55/0.14/0.30) —
 * di mode SOLID tidak ada refraksi maupun highlight shader, jadi edge
 * light Compose inilah yang harus memberi identitas kaca gelap + lime;
 * nilai lama terlalu redup sampai tepi nyaris tak terlihat di
 * screenshot v1.1.2. Kuas ini juga dipakai border menu long-press di
 * semua mode, jadi menu ikut mendapat tepi yang lebih tegas.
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
 *
 * Retune hotfix v1.1.1 (referensi "Liquid Glass Foundations", board
 * panel kaca besar di atas latar faset biru muda terang): blur naik
 * mendekati "Glass blur 24" (dock 16→24, sheet 16→24, folder 16→20,
 * search 12→16 — search tetap paling ringan supaya teks pencarian
 * tetap tajam); lens sedikit diperkuat di permukaan besar dengan rasio
 * 0.5 dipertahankan (dock 20/10→24/12, sheet 28/14→32/16, folder
 * 20/10→24/12, search tetap 16/8); radius diselaraskan ke set
 * referensi 16/10/20/24 (dock 24, search 24→20, sheet atas 28→24,
 * folder 24→20); highlight dilembutkan (putih 0.6→0.45, blur 0.5→1 dp)
 * dan sheen solid 0.10→0.12 mengikuti "Highlight 12%"; tiap token
 * mendapat tint warna tipis ([GlassTintDock] dkk., alpha 0.05–0.08)
 * supaya kaca berwarna, bukan gelap polos; bayangan dibuat eksplisit
 * lembut ([GlassSoftShadow] 24 dp / hitam 0.12, solid 12→16 dp).
 * Evaluasi Haze Glass 2.0.0-alpha04 GUGUR untuk hotfix ini (bukti di
 * laporan hotfix): artefak `haze-glass-android` ADA di Maven Central
 * tapi `aar-metadata.properties`-nya menyatakan minCompileSdk=37,
 * sementara proyek terkunci di compileSdk 36; Haze juga menuntut
 * Kotlin 2.4.10 + Compose Multiplatform 1.11.1 (proyek: Kotlin 2.2.20
 * + BOM 2025.09.00) — naik toolchain di tengah hotfix berisiko
 * menunda rilis v1.1.1. Jadi restyle ini tetap di atas Backdrop
 * alpha03 yang sudah dipakai; Haze ditunda ke evaluasi pasca-rilis.
 * Nilai baru ini JUGA belum dicek visual — smoke test hotfix di kedua HP.
 *
 * Retune v1.1.3 Bagian 3/5 (kaca real, bukan glassmorphism — menjawab
 * keluhan user 2026-12-01 17:26 WIB). DIAGNOSIS dari kode + sumber
 * library alpha03 (bukan tebakan):
 * (1) `lens()` MEMANG dipanggil di semua token pada mode REFRACTION
 * (jalur `rememberLayerBackdrop` di MainActivity → `layerBackdrop` di
 * `WallpaperBackground` → `drawBackdrop` di sini sudah benar), TAPI
 * blur 24/16/24/20 dp diterapkan SEBELUM lens dan lens mengambil
 * backdrop yang sudah di-blur sebagai input (`Lens.kt`: shader
 * `Refraction` membaca `content` hasil rantai efek). Blur 24 dp
 * (~60-70 px) sudah melebur detail wallpaper jadi massa halus jauh
 * sebelum lens sempat membengkokkannya — artikel/library mencatat
 * blur 8 dp saja sudah "smears into one mass". Urutan blur→lens
 * BUKAN bugnya (itu urutan kanonis katalog Kyant: vibrancy, blur,
 * lens) — BESARNYA blur yang membunuh refraksi. Koreksi atas catatan
 * Wave 3 yang menyalahkan urutan.
 * (2) Rasio lens terlalu jinak: amount = height/2 (0.5), sementara
 * resep katalog Kyant memakai amount >= height — tab bar 64 dp:
 * vibrancy, blur 8, lens(24, 24); kapsul 48 dp: vibrancy, blur 2,
 * lens(12, 24). Geseran maksimum 8-16 dp di atas backdrop yang sudah
 * lebur = tidak terlihat.
 * (3) Tidak ada `vibrancy()` — resep katalog selalu menyertakannya
 * (saturasi 1.5), jadi warna hasil refraksi tampak mati; dan tidak
 * ada `chromaticAberration` — tidak ada pinggiran dispersi warna
 * yang menjadi ciri kaca asli.
 * (4) Kerudung di atas refraksi: warna fallback gelap
 * surfaceContainerHigh α0.35 (0.68 di wallpaper terang) digambar DI
 * ATAS hasil drawBackdrop lewat `.background(fallbackColor)`, lalu
 * tint α0.06-0.08 di atasnya lagi — refraksi yang sudah lemah
 * tertutup selapis gelap.
 * (5) Highlight `Default` DIREKSIONAL: tepi panjang horizontal
 * dock/search yang tegak lurus sudut cahaya 45° justru paling redup
 * (lihat [GlassHighlight]); ditambah border datar `outline` α0.50
 * yang digambar di atas segalanya, meratakan rim specular jadi garis
 * abu. Screenshot v1.1.2 membuktikan semuanya: dock/search tampak
 * seperti panel gelap datar, rim nyaris tak ada.
 * (6) Di Redmi 9C refraksi memang TIDAK PERNAH aktif: RAM 4 GB →
 * `isLowRamDevice` true → mode SOLID (sengaja, ambang tidak diubah)
 * — jadi keluhan user kemungkinan besar dilihat di mode SOLID, dan
 * di sana edge light lime 0.28 + sheen 0.12 + bayangan 16 dp memang
 * terlalu redup untuk dibedakan dari blur polos.
 * PERBAIKAN (nilai lama → baru per token, lihat [GlassDock] dkk.):
 * blur mode REFRACTION dipisah dari blur mode BLUR — refraksi 8 dp
 * untuk semua token (BLUR tetap 24/16/24/20 karena di sana blur
 * ADALAH efeknya); lens diperkuat ke rasio ~0.8-0.86 dengan height
 * tetap DI BAWAH inradius (minDimension/2) supaya refraksi atas dan
 * bawah tidak bertemu di sumbu tengah dan menimbulkan garis gelap;
 * `vibrancy()` ditambah di mode REFRACTION dan BLUR;
 * `chromaticAberration = true` di semua token mode REFRACTION;
 * fallback α mode REFRACTION 0.35→0.22 (terang 0.68→0.55), tint
 * ×0.6 di REFRACTION dan ×1.5 di SOLID; border datar diredupkan di
 * mode REFRACTION (0.50→0.25, terang 0.62→0.35) supaya rim shader
 * yang bicara; highlight diperkuat (lihat [GlassHighlight]); bayangan
 * dipertegas (lihat [GlassSoftShadow]/[GlassSheetShadow]); SOLID:
 * edge light, sheen (0.12→0.22, 28→40 dp), dan bayangan jatuh
 * (16→24 dp) ditegaskan. Keterbacaan dijaga: konten (ikon/teks)
 * digambar DI ATAS kaca dan tidak ikut dibiaskan; fallback terang
 * 0.55 + bayangan teks yang sudah ada tetap menahan teks di atas
 * wallpaper terang. SEMUA nilai baru ini BELUM dicek visual di HP —
 * smoke test Bagian 3/5 di STATE.md yang memutuskan.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape,
    refractionHeight: Dp,
    refractionAmount: Dp,
    blurRadius: Dp,
    refractionBlurRadius: Dp = blurRadius,
    shadow: Shadow = Shadow.Default,
    tint: Color = Color.Transparent,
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
    // v1.1.3 Bagian 3/5: kerudung fallback dibedakan per mode — mode
    // REFRACTION dibuat lebih bening (gelap 0.35→0.22, terang
    // 0.68→0.55) supaya backdrop hasil refraksi terlihat, bukan
    // tertutup selapis gelap; mode BLUR dan SOLID tidak berubah
    // (BLUR butuh kerudung untuk keterbacaan tanpa lens, SOLID sudah
    // hampir opak).
    val fallbackAlpha = when {
        mode == GlassMode.SOLID -> 0.92f
        mode == GlassMode.REFRACTION && isLightWallpaper -> 0.55f
        mode == GlassMode.REFRACTION -> 0.22f
        isLightWallpaper -> 0.68f
        else -> 0.35f
    }
    val fallbackColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = fallbackAlpha)
    // v1.1.3 Bagian 3/5: border datar diredupkan di mode REFRACTION
    // (0.50→0.25, terang 0.62→0.35) — rim specular dari shader
    // [GlassHighlight] yang harus mendefinisikan tepi, bukan garis abu
    // seragam di atasnya. Mode BLUR/SOLID tidak berubah.
    val borderAlpha = when {
        mode == GlassMode.REFRACTION && isLightWallpaper -> 0.35f
        mode == GlassMode.REFRACTION -> 0.25f
        isLightWallpaper -> 0.62f
        else -> 0.50f
    }
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = borderAlpha)
    // v1.1.3 Bagian 3/5: tint efektif per mode — REFRACTION dikali
    // 0.6 (tint di atas refraksi menutupi lens), SOLID dikali 1.5
    // (tanpa refraksi, tint adalah rona lime utama permukaan), BLUR
    // apa adanya. Tint transparan (alpha 0) tetap transparan.
    val effectiveTint = when (mode) {
        GlassMode.REFRACTION -> tint.copy(alpha = (tint.alpha * 0.6f).coerceIn(0f, 1f))
        GlassMode.SOLID -> tint.copy(alpha = (tint.alpha * 1.5f).coerceIn(0f, 1f))
        else -> tint
    }

    // Mode solid, atau backdrop belum tersedia: tanpa shader, pakai
    // overlay Compose (border gradien + sheen + bayangan jatuh).
    val useFallbackSurface = mode == GlassMode.SOLID || backdrop == null
    val density = LocalDensity.current
    // v1.1.3 Bagian 3/5: sheen SOLID ditegaskan (lime 0.12→0.22,
    // kedalaman 28→40 dp) — tanpa shader, kilau atas inilah yang
    // memberi kesan kaca di Redmi 9C; nilai lama terlalu redup.
    val solidSheenBrush = remember(density) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFC6F135).copy(alpha = 0.22f), Color.Transparent),
            startY = 0f,
            endY = with(density) { 40.dp.toPx() }
        )
    }

    val glassModifier = when {
        mode == GlassMode.REFRACTION && backdrop != null -> modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                // Urutan kanonis katalog Kyant: vibrancy, blur, lens.
                // Blur di sini memakai refractionBlurRadius (8 dp),
                // BUKAN blurRadius mode BLUR (16-24 dp) — blur berat
                // sebelum lens melebur detail yang hendak dibiaskan.
                // chromaticAberration memberi pinggiran dispersi
                // warna di rim, salah satu ciri kaca asli yang tampak.
                vibrancy()
                blur(refractionBlurRadius.toPx())
                lens(
                    refractionHeight.toPx(),
                    refractionAmount.toPx(),
                    chromaticAberration = true
                )
            },
            highlight = { GlassHighlight },
            shadow = { shadow }
        )

        mode == GlassMode.BLUR && backdrop != null -> modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                // v1.1.3 Bagian 3/5: vibrancy juga di sini (saturasi
                // 1.5) supaya blur tidak tampak mati; blur tetap
                // blurRadius penuh karena di mode ini blur ADALAH
                // efeknya (tidak ada lens).
                vibrancy()
                blur(blurRadius.toPx())
            },
            highlight = { GlassHighlight },
            shadow = { shadow }
        )

        // v1.1.3 Bagian 3/5: bayangan jatuh SOLID 16→24 dp — tanpa
        // shader, bayangan yang lebih dalam memberi kedalaman dan
        // memisahkan permukaan dari wallpaper.
        else -> modifier.shadow(24.dp, shape)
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
        if (effectiveTint != Color.Transparent) {
            // Tint warna tipis DI ATAS warna fallback netral (dan di
            // atas backdrop hasil refraksi) tapi DI BAWAH konten:
            // memberi rona kaca tanpa menimpa ikon/teks. matchParentSize
            // mengikuti ukuran Box hasil ukur konten tanpa
            // memengaruhinya (alasan yang sama seperti sheen solid di
            // bawah — jangan ganti ke fillMaxSize).
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(effectiveTint, shape)
            )
        }
        if (useFallbackSurface) {
            // Sheen atas di BAWAH konten: hanya menint permukaan,
            // tidak menimpa ikon/teks. HARUS matchParentSize, BUKAN
            // fillMaxSize: anak fillMaxSize di dalam Box yang
            // ukurannya ditentukan konten memaksa Box membesar
            // mengikuti constraint masuk (di dalam Column: sisa
            // tinggi layar) — akibatnya dock/bilah pencarian
            // membengkak menjadi panel raksasa setinggi layar dan
            // grid (weight) di bawahnya mendapat sisa 0 sehingga
            // tidak menampilkan satu pun aplikasi. matchParentSize
            // mengikuti ukuran Box hasil ukur konten tanpa
            // memengaruhinya. Bug ini hanya muncul di mode SOLID
            // (HP low-RAM) karena di mode refraksi/blur sheen tidak
            // di-compos — itu sebabnya lolos di Pixel.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(solidSheenBrush, shape)
            )
        }
        content()
    }
}

/**
 * Token kaca untuk dock di layar utama.
 *
 * Hotfix v1.1.1 (referensi): blur 24, lens 24/12, radius 24,
 * tint langit 0.08, bayangan lembut.
 * v1.1.3 Bagian 1/5: tint langit→lime #C6F135 α 0.08.
 * v1.1.3 Bagian 3/5 (kaca real): lens 24/12→28/24 (rasio 0.5→0.86,
 * height 28 < inradius ~32 untuk dock ~64 dp — refraksi atas/bawah
 * tidak bertemu di sumbu tengah), blur refraksi 24→8 (blur BLUR
 * tetap 24), vibrancy + chromaticAberration via [GlassSurface].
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
        refractionAmount = 24.dp,
        blurRadius = 24.dp,
        refractionBlurRadius = 8.dp,
        shadow = GlassSoftShadow,
        tint = GlassTintDock,
        content = content
    )
}

/**
 * Token kaca untuk bilah pencarian.
 *
 * Hotfix v1.1.1 (referensi): blur 16 (paling ringan supaya teks
 * pencarian tetap tajam), lens 16/8, radius 20, tint bening 0.06,
 * bayangan lembut.
 * v1.1.3 Bagian 3/5 (kaca real): lens 16/8→24/20 (rasio 0.5→0.83,
 * height 24 < inradius ~28 untuk bilah ~56 dp), blur refraksi 16→8
 * (blur BLUR tetap 16 — teks pencarian tetap paling tajam),
 * vibrancy + chromaticAberration via [GlassSurface].
 */
@Composable
fun GlassSearchBar(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        refractionHeight = 24.dp,
        refractionAmount = 20.dp,
        blurRadius = 16.dp,
        refractionBlurRadius = 8.dp,
        shadow = GlassSoftShadow,
        tint = GlassTintSearchBar,
        content = content
    )
}

/**
 * Token kaca untuk sheet bawah (lembar bawah).
 *
 * Hotfix v1.1.1 (referensi): blur 24, lens 32/16, radius atas 24,
 * tint langit 0.06, bayangan sheet tetap 32 dp.
 * v1.1.3 Bagian 1/5: tint langit→lime #C6F135 α 0.06.
 * v1.1.3 Bagian 3/5 (kaca real): lens 32/16→40/32 (rasio 0.5→0.8;
 * sheet paling luas jadi rim paling dalam), blur refraksi 24→8
 * (blur BLUR tetap 24), vibrancy + chromaticAberration via
 * [GlassSurface].
 */
@Composable
fun GlassSheet(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        refractionHeight = 40.dp,
        refractionAmount = 32.dp,
        blurRadius = 24.dp,
        refractionBlurRadius = 8.dp,
        shadow = GlassSheetShadow,
        tint = GlassTintSheet,
        content = content
    )
}

/**
 * Token kaca untuk folder aplikasi. UI folder penuh dikerjakan di Fase 3;
 * token ini sudah siap dipakai.
 *
 * Hotfix v1.1.1 (referensi): blur 20, lens 24/12, radius 20,
 * tint teal 0.08, bayangan lembut.
 * v1.1.3 Bagian 1/5: tint teal→lime #C6F135 α 0.08.
 * v1.1.3 Bagian 3/5 (kaca real): lens 24/12→24/20 (rasio 0.5→0.83;
 * height tetap 24 < inradius 28 untuk folder 56 dp), blur refraksi
 * 20→8 (blur BLUR tetap 20), vibrancy + chromaticAberration via
 * [GlassSurface].
 */
@Composable
fun GlassFolder(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        refractionHeight = 24.dp,
        refractionAmount = 20.dp,
        blurRadius = 20.dp,
        refractionBlurRadius = 8.dp,
        shadow = GlassSoftShadow,
        tint = GlassTintFolder,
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
