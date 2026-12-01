package com.arbdevai.slauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.arbdevai.slauncher.data.settings.LauncherSettings
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_BUILTIN
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_CUSTOM
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_SYSTEM
import com.arbdevai.slauncher.data.wallpaper.BuiltinWallpaper

/**
 * Isi pemilih wallpaper yang dipakai di DUA tempat: kartu "Wallpaper" di
 * Settings dan dialog pemilih wallpaper dari menu long-press area kosong
 * Home (v1.1.5 Bagian 3/3). Alurnya SAMA di keduanya — sumber sistem /
 * bawaan / gambar sendiri lewat SettingsViewModel + WallpaperRepository;
 * hanya wadahnya yang berbeda (kartu Settings vs dialog). Jangan bangun
 * pemilih kedua: perubahan pilihan di sini langsung mengubah wallpaper
 * Home lewat DataStore yang sama.
 */
@Composable
fun WallpaperPickerContent(
    settings: LauncherSettings,
    builtinWallpapers: List<BuiltinWallpaper>,
    wallpaperMessage: String?,
    onSetWallpaperSource: (String) -> Unit,
    onSetWallpaperBuiltin: (String) -> Unit,
    onPickCustomWallpaper: () -> Unit
) {
    ThemeOptionRow(
        label = "Sistem",
        selected = settings.wallpaperSource == WALLPAPER_SOURCE_SYSTEM,
        onClick = { onSetWallpaperSource(WALLPAPER_SOURCE_SYSTEM) }
    )
    SettingsDescription(
        "Wallpaper bawaan (digenerate di aplikasi, tanpa unduhan)"
    )
    for (wallpaper in builtinWallpapers) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = settings.wallpaperSource ==
                    WALLPAPER_SOURCE_BUILTIN &&
                    settings.wallpaperBuiltinId == wallpaper.id,
                onClick = { onSetWallpaperBuiltin(wallpaper.id) }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        Color(wallpaper.color),
                        RoundedCornerShape(8.dp)
                    )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = wallpaper.label,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = settings.wallpaperSource == WALLPAPER_SOURCE_CUSTOM,
            onClick = onPickCustomWallpaper
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Gambar sendiri",
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Pilih gambar dari galeri atau file. Disimpan di aplikasi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onPickCustomWallpaper) {
            Text("Pilih gambar")
        }
    }
    if (wallpaperMessage != null) {
        SettingsDescription(wallpaperMessage)
    }
}

/** Teks deskripsi: bodySmall, warna onSurfaceVariant. */
@Composable
internal fun SettingsDescription(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
}

@Composable
internal fun ThemeOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
