package com.arbdevai.slauncher.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.ui.settings.SettingsViewModel
import com.arbdevai.slauncher.ui.settings.WallpaperPickerContent
import com.arbdevai.slauncher.ui.theme.SlauncherSheet

/**
 * Menu long-press area kosong Home (v1.1.5 Bagian 3/3) — seperti
 * launcher standar: Wallpaper, Widget, Pengaturan Home. Jalur
 * alternatif ke Settings (dan layar Diagnostik/log) yang TIDAK lewat
 * drawer: drawer sempat force close di v1.1.4, dan satu-satunya jalan
 * ke Settings saat itu adalah lewat drawer.
 *
 * Sheet solid (SlauncherSheet: permukaan opak tanpa border/tint,
 * tanpa gradien/blur) mengikuti palet v1.2.0. Ketiga pilihan memakai ulang
 * alur yang sudah ada — tidak ada pemilih baru: Wallpaper memakai
 * WallpaperPickerContent yang sama dengan kartu Wallpaper di
 * Settings; Widget memakai pemilih provider dalam aplikasi
 * (WidgetProviderPickerDialog, lihat HomeScreen); Pengaturan Home
 * membuka route settings yang sudah ada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeEmptySpaceMenu(
    onDismiss: () -> Unit,
    onPickWallpaper: () -> Unit,
    onPickWidget: () -> Unit,
    onOpenSettings: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        SlauncherSheet(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Opsi Home",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                HomeEmptySpaceMenuRow(
                    icon = Icons.Filled.Wallpaper,
                    label = "Wallpaper",
                    onClick = onPickWallpaper
                )
                HomeEmptySpaceMenuRow(
                    icon = Icons.Filled.Widgets,
                    label = "Widget",
                    onClick = onPickWidget
                )
                HomeEmptySpaceMenuRow(
                    icon = Icons.Filled.Settings,
                    label = "Pengaturan Home",
                    onClick = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun HomeEmptySpaceMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            // Satu-satunya aksen lime di sheet, senada dengan tombol
            // buka drawer di dock.
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Dialog pemilih wallpaper dari menu long-press Home: isi yang SAMA
 * dengan kartu Wallpaper di Settings (WallpaperPickerContent) — sistem,
 * bawaan, gambar sendiri lewat SAF — jadi pilihan di sini langsung
 * mengubah wallpaper Home lewat DataStore yang sama, tanpa pemilih
 * kedua dan tanpa navigasi ke Settings.
 */
@Composable
fun WallpaperPickerDialog(
    settingsViewModel: SettingsViewModel,
    onDismiss: () -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val wallpaperStatus by settingsViewModel.wallpaperStatus.collectAsStateWithLifecycle()
    val wallpaperLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) settingsViewModel.saveCustomWallpaper(uri)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Wallpaper") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                WallpaperPickerContent(
                    settings = settings,
                    builtinWallpapers = settingsViewModel.builtinWallpapers,
                    wallpaperMessage = wallpaperStatus,
                    onSetWallpaperSource = { settingsViewModel.setWallpaperSource(it) },
                    onSetWallpaperBuiltin = { settingsViewModel.setWallpaperBuiltin(it) },
                    onPickCustomWallpaper = { wallpaperLauncher.launch("image/*") }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
