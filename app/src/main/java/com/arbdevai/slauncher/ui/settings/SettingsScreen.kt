package com.arbdevai.slauncher.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_BUILTIN
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_CUSTOM
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_SYSTEM
import com.arbdevai.slauncher.feature.updater.UpdateState
import com.arbdevai.slauncher.feature.updater.UpdateViewModel
import java.time.LocalDate
import java.util.Locale

/**
 * Pengaturan launcher. Semua perubahan langsung tersimpan, tanpa tombol Simpan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    updateViewModel: UpdateViewModel = hiltViewModel(),
    onOpenDiagnostics: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hiddenApps.collectAsStateWithLifecycle()
    val favoriteApps by viewModel.favoriteApps.collectAsStateWithLifecycle()
    val wallpaperStatus by viewModel.wallpaperStatus.collectAsStateWithLifecycle()
    val deviceAdminActive by viewModel.deviceAdminActive.collectAsStateWithLifecycle()
    val recentsServiceActive by viewModel.recentsServiceActive.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    var showIconPackDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackup(uri)
    }
    val adminLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshDeviceAdminState()
    }
    val recentsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshRecentsServiceState()
    }
    val wallpaperLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.saveCustomWallpaper(uri)
    }
    val backupFileName = "Slauncher-backup-${LocalDate.now()}.json"

    LaunchedEffect(Unit) {
        viewModel.refreshDeviceAdminState()
        viewModel.refreshRecentsServiceState()
    }

    val activePackLabel = iconPacks.firstOrNull {
        it.packageName == settings.iconPackPackage
    }?.label ?: "Sistem (bawaan)"

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Pengaturan") })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                SettingSectionTitle("Kolom grid")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Jumlah kolom di home",
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { viewModel.setGridColumns(settings.gridColumns - 1) },
                        enabled = settings.gridColumns > 3
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Kurangi kolom"
                        )
                    }
                    Text(text = settings.gridColumns.toString())
                    IconButton(
                        onClick = { viewModel.setGridColumns(settings.gridColumns + 1) },
                        enabled = settings.gridColumns < 6
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Tambah kolom"
                        )
                    }
                }
            }

            item {
                SettingSectionTitle("Tema")
                ThemeOptionRow(
                    label = "Sistem",
                    selected = settings.themeMode == "system",
                    onClick = { viewModel.setThemeMode("system") }
                )
                ThemeOptionRow(
                    label = "Terang",
                    selected = settings.themeMode == "light",
                    onClick = { viewModel.setThemeMode("light") }
                )
                ThemeOptionRow(
                    label = "Gelap",
                    selected = settings.themeMode == "dark",
                    onClick = { viewModel.setThemeMode("dark") }
                )
            }

            item {
                SettingSectionTitle("Tampilan")
                SwitchRow(
                    label = "Liquid Glass",
                    checked = settings.glassEnabled,
                    onCheckedChange = { viewModel.setGlassEnabled(it) }
                )
                SwitchRow(
                    label = "Mode hemat",
                    checked = settings.powerSaver,
                    onCheckedChange = { viewModel.setPowerSaver(it) }
                )
            }

            item {
                SettingSectionTitle("Wallpaper")
                ThemeOptionRow(
                    label = "Sistem",
                    selected = settings.wallpaperSource == WALLPAPER_SOURCE_SYSTEM,
                    onClick = { viewModel.setWallpaperSource(WALLPAPER_SOURCE_SYSTEM) }
                )
                Text(
                    text = "Wallpaper bawaan (digenerate di aplikasi, tanpa unduhan)",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                for (wallpaper in viewModel.builtinWallpapers) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.wallpaperSource ==
                                WALLPAPER_SOURCE_BUILTIN &&
                                settings.wallpaperBuiltinId == wallpaper.id,
                            onClick = { viewModel.setWallpaperBuiltin(wallpaper.id) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    Color(wallpaper.topColor),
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
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.wallpaperSource == WALLPAPER_SOURCE_CUSTOM,
                        onClick = { wallpaperLauncher.launch("image/*") }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gambar sendiri",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pilih gambar dari galeri atau file. Disimpan di aplikasi.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { wallpaperLauncher.launch("image/*") }) {
                        Text("Pilih gambar")
                    }
                }
                val wallpaperMessage = wallpaperStatus
                if (wallpaperMessage != null) {
                    Text(
                        text = wallpaperMessage,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                SettingSectionTitle("Favorit")
                Text(
                    text = if (favoriteApps.isEmpty()) {
                        "Belum ada aplikasi favorit di Home."
                    } else {
                        "${favoriteApps.size} aplikasi favorit di Home."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Text(
                    text = "Tekan lama aplikasi di Home atau drawer untuk " +
                        "menambah atau menghapus favorit.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                SettingSectionTitle("Urutan drawer")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.drawerSort == "name",
                        onClick = { viewModel.setDrawerSort("name") }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Nama",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            item {
                SettingSectionTitle("Icon pack")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pack aktif",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = activePackLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { showIconPackDialog = true }) {
                        Text("Pilih")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                SettingSectionTitle("Aplikasi tersembunyi")
                if (hiddenApps.isEmpty()) {
                    Text(
                        text = "Tidak ada aplikasi tersembunyi",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }
            items(
                hiddenApps,
                key = { item -> item.packageName },
                contentType = { "hidden-app" }
            ) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.label,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = item.packageName,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { viewModel.unhideApp(item.packageName) }) {
                        Text("Tampilkan")
                    }
                }
            }

            item {
                SettingSectionTitle("Kunci layar")
                SwitchRow(
                    label = "Ketuk dua kali kunci layar",
                    checked = deviceAdminActive,
                    onCheckedChange = { checked ->
                        if (checked) {
                            adminLauncher.launch(viewModel.deviceAdminActivationIntent())
                        } else {
                            viewModel.deactivateDeviceAdmin()
                        }
                    }
                )
                Text(
                    text = "Bila akses admin belum aktif, ketuk dua kali di Home membuka pencarian.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                SettingSectionTitle("Aplikasi terkini")
                SwitchRow(
                    label = "Geser ke atas + tahan buka Recent",
                    checked = settings.recentsGestureEnabled,
                    onCheckedChange = { viewModel.setRecentsGestureEnabled(it) }
                )
                Text(
                    text = "Di Home, geser ke atas lalu tahan jari sebentar untuk " +
                        "membuka layar aplikasi terkini. Pada navigasi gestur " +
                        "sistem, geser ke atas + tahan sudah ditangani sistem " +
                        "sendiri, jadi gesture ini hanya relevan saat " +
                        "navigasi 3 tombol aktif.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Text(
                    text = if (recentsServiceActive) {
                        "Layanan aksesibilitas aktif."
                    } else {
                        "Layanan aksesibilitas belum aktif. Aktifkan " +
                            "Slauncher Recent di Pengaturan > Aksesibilitas " +
                            "agar gesture ini berfungsi."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                if (settings.recentsGestureEnabled && !recentsServiceActive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Buka pengaturan aksesibilitas",
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = {
                            recentsLauncher.launch(
                                viewModel.recentsAccessibilitySettingsIntent()
                            )
                        }) {
                            Text("Buka pengaturan")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                SettingSectionTitle("Diagnostik")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Log aplikasi",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Lihat log in-app terbaru, salin ke " +
                                "clipboard, bagikan, atau simpan sebagai " +
                                "file teks. Log sentuhan ikut tercatat " +
                                "bila pencatatannya dinyalakan di layar log.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onOpenDiagnostics) {
                        Text("Buka log")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                SettingSectionTitle("Cadangan")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cadangkan pengaturan",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Simpan pengaturan, folder, favorit, wallpaper, " +
                                "dan aplikasi tersembunyi ke file JSON.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { exportLauncher.launch(backupFileName) }) {
                        Text("Cadangkan")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pulihkan pengaturan",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Gabung isi file cadangan dengan pengaturan saat ini.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        importLauncher.launch(arrayOf("application/json"))
                    }) {
                        Text("Pulihkan")
                    }
                }
                val status = backupStatus
                if (status != null) {
                    Text(
                        text = status,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            item {
                SettingSectionTitle("Pembaruan")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Versi saat ini",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = updateViewModel.currentVersion,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { updateViewModel.checkForUpdates() },
                        enabled = updateState !is UpdateState.Checking &&
                            updateState !is UpdateState.Downloading
                    ) {
                        Text("Periksa update")
                    }
                }
                val updateStatusText = when (val state = updateState) {
                    is UpdateState.NotChecked -> "Belum diperiksa."
                    is UpdateState.Checking -> "Memeriksa pembaruan..."
                    is UpdateState.UpToDate -> "Sudah versi terbaru."
                    is UpdateState.Available -> "Versi v${state.versionName} tersedia " +
                        "(${formatMegabytes(state.sizeBytes)})."
                    is UpdateState.Downloading -> "Mengunduh... " +
                        "${(state.progress * 100).toInt()}%"
                    is UpdateState.Downloaded -> "Unduhan terverifikasi. Siap dipasang."
                    is UpdateState.Failed -> "Gagal: ${state.reason}"
                }
                Text(
                    text = updateStatusText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                if (updateState is UpdateState.Available) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Unduh versi terbaru dari GitHub Release.",
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = { updateViewModel.downloadUpdate() }) {
                            Text("Unduh & instal")
                        }
                    }
                }
                if (updateState is UpdateState.Downloaded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Berkas sudah terverifikasi.",
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = { updateViewModel.installDownloaded() }) {
                            Text("Instal")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showIconPackDialog) {
        AlertDialog(
            onDismissRequest = { showIconPackDialog = false },
            title = { Text("Pilih icon pack") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    IconPackOptionRow(
                        label = "Sistem (bawaan)",
                        selected = settings.iconPackPackage == null,
                        onClick = {
                            viewModel.selectIconPack(null)
                            showIconPackDialog = false
                        }
                    )
                    for (pack in iconPacks) {
                        IconPackOptionRow(
                            label = pack.label,
                            selected = settings.iconPackPackage == pack.packageName,
                            onClick = {
                                viewModel.selectIconPack(pack.packageName)
                                showIconPackDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIconPackDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun SettingSectionTitle(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

/** Format ukuran byte menjadi "12,3 MB" (satu desimal, lokal Indonesia). */
private fun formatMegabytes(bytes: Long): String {
    if (bytes <= 0L) return "ukuran tidak diketahui"
    return String.format(Locale("id"), "%.1f MB", bytes / 1_048_576.0)
}

@Composable
private fun ThemeOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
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

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun IconPackOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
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
