package com.arbdevai.slauncher.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate

/**
 * Pengaturan launcher. Semua perubahan langsung tersimpan, tanpa tombol Simpan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hiddenApps.collectAsStateWithLifecycle()
    val deviceAdminActive by viewModel.deviceAdminActive.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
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
    val backupFileName = "Slauncher-backup-${LocalDate.now()}.json"

    LaunchedEffect(Unit) {
        viewModel.refreshDeviceAdminState()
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
                            text = "Simpan pengaturan, folder, dan aplikasi tersembunyi ke file JSON.",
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
