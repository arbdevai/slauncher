package com.arbdevai.slauncher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Palet Slauncher v1.1.3 (Bagian 1/5): house style arbdevai — OLED
 * hitam + volt lime #C6F135 (sama seperti DrxTool). Keputusan eksplisit
 * user 2026-12-01: palet ini MENGGANTIKAN token kaca netral lama
 * (tint langit #9FC4FF / teal #8FE3D4, primary abu netral) dan
 * mengesampingkan aturan skill "true-neutral colors" untuk aksen.
 *
 * Permukaan tetap netral murni (R = G = B), tanpa tint biru; yang
 * berwarna lime hanya AKSEN (primary / secondary / container aksen).
 * Semua role Material 3 didefinisikan eksplisit di sini supaya tidak
 * ada yang jatuh ke default baseline M3 (ungu #6750A4 dkk.) — sebelum
 * v1.1.3, role yang tidak disebut (primaryContainer,
 * secondaryContainer, tertiary, surfaceContainerHighest, ...) memakai
 * default M3 yang bertint ungu.
 */
private val VoltLime = Color(0xFFC6F135)

/** Lime gelap untuk teks/ikon di atas permukaan terang (kontras ~5,5:1 di atas putih). */
private val DarkLime = Color(0xFF5C7000)

/** Lime sangat gelap untuk teks di atas tint lime terang (tema terang). */
private val DeepLime = Color(0xFF3F5100)

/** Tint lime terang untuk container aksen di tema terang. */
private val LightLimeTint = Color(0xFFEDF7BE)

/** Container aksen gelap di tema gelap (lime ~18% di atas hitam). */
private val DarkLimeContainer = Color(0xFF2E3D0B)

private val DarkColorScheme = darkColorScheme(
    primary = VoltLime,
    onPrimary = Color(0xFF000000),
    primaryContainer = DarkLimeContainer,
    onPrimaryContainer = VoltLime,
    secondary = VoltLime,
    onSecondary = Color(0xFF000000),
    secondaryContainer = VoltLime,
    onSecondaryContainer = Color(0xFF000000),
    tertiary = Color(0xFF9EC12A),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = DarkLimeContainer,
    onTertiaryContainer = VoltLime,
    background = Color(0xFF000000),
    onBackground = Color(0xFFE6E6E6),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFE6E6E6),
    surfaceVariant = Color(0xFF1E1E1E),
    onSurfaceVariant = Color(0xFFA6A6A6),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0E0E0E),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF1E1E1E),
    surfaceContainerHighest = Color(0xFF2A2A2A),
    surfaceDim = Color(0xFF000000),
    surfaceBright = Color(0xFF2E2E2E),
    inverseSurface = Color(0xFFE6E6E6),
    inverseOnSurface = Color(0xFF000000),
    inversePrimary = DarkLime,
    outline = Color(0xFF3D3D3D),
    outlineVariant = Color(0xFF262626)
)

private val LightColorScheme = lightColorScheme(
    primary = VoltLime,
    onPrimary = Color(0xFF000000),
    primaryContainer = LightLimeTint,
    onPrimaryContainer = DeepLime,
    secondary = DarkLime,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = VoltLime,
    onSecondaryContainer = Color(0xFF000000),
    tertiary = DarkLime,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = LightLimeTint,
    onTertiaryContainer = DeepLime,
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFEDEDED),
    onSurfaceVariant = Color(0xFF595959),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F5F5),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEDEDED),
    surfaceContainerHighest = Color(0xFFE6E6E6),
    surfaceDim = Color(0xFFDDDDDD),
    surfaceBright = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFF1A1A1A),
    inverseOnSurface = Color(0xFFFAFAFA),
    inversePrimary = VoltLime,
    outline = Color(0xFFC2C2C2),
    outlineVariant = Color(0xFFD6D6D6)
)

/**
 * Tema aplikasi. [themeMode] berasal dari pengaturan tersimpan:
 * "dark", "light", atau "system" (mengikuti sistem).
 *
 * CATATAN KETERBACAAN TEMA TERANG (v1.1.3 Bagian 1/5): primary tema
 * terang sengaja tetap lime #C6F135 sesuai arahan eksplisit — kontras
 * lime di atas putih hanya ~1,6:1, jadi teks primary (judul grup
 * Settings, teks TextButton) di tema terang kurang terbaca. Tombol
 * berisi (lime + teks hitam) dan aksen bentuk (RadioButton, Switch)
 * tetap terbaca baik. Bila user mengeluhkan tema terang, opsi yang
 * sudah disiapkan: pakai [DarkLime] sebagai primary tema terang
 * (kontras ~5,5:1) — lihat laporan Bagian 1/5.
 */
@Composable
fun SlauncherTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
