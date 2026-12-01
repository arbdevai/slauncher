package com.arbdevai.slauncher.ui.folder

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.repository.FolderWithApps
import com.arbdevai.slauncher.ui.components.AppGridItem
import com.arbdevai.slauncher.ui.components.AppIcon
import com.arbdevai.slauncher.ui.components.AppLongPressMenu
import com.arbdevai.slauncher.ui.components.longPressMenuOffset
import com.arbdevai.slauncher.ui.theme.SlauncherSheet

/**
 * Sheet solid isi satu folder: nama + aksi ganti nama / hapus folder,
 * grid aplikasi di dalamnya, dan tombol tambah aplikasi.
 * Menghapus folder hanya menghapus foldernya; aplikasi di dalamnya
 * kembali tampil di grid Home.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderSheet(
    folder: FolderWithApps,
    memberApps: List<AppInfo>,
    eligibleApps: List<AppInfo>,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onAppInfo: (AppInfo) -> Unit,
    onUninstall: (AppInfo) -> Unit,
    onRemoveApp: (AppInfo) -> Unit,
    onAddApp: (AppInfo) -> Unit
) {
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    // v1.2.1 Bagian 3/4: posisi tekan (koordinat window) + koordinat
    // konten sheet untuk jangkar menu long-press — lihat
    // AppLongPressMenu. Induk menu di sini BUKAN root layar (sheet
    // adalah popup sendiri), jadi konversi window -> lokal induk
    // wajib, tidak bisa memakai koordinat window apa adanya.
    var menuAnchor by remember { mutableStateOf<Offset?>(null) }
    var sheetContentCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var renameText by remember(folder.id, folder.name) {
        mutableStateOf(folder.name)
    }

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
                    .onGloballyPositioned { sheetContentCoordinates = it }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        renameText = folder.name
                        showRename = true
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Ganti nama folder"
                        )
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Hapus folder"
                        )
                    }
                }
                Text(
                    text = "${memberApps.size} aplikasi",
                    // v1.1.3 Bagian 5/5: hitungan jadi bodySmall —
                    // info sekunder, bukan sejajar judul folder.
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                if (memberApps.isEmpty()) {
                    Text(
                        text = "Folder kosong. Tambah aplikasi dari tombol di bawah.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            memberApps,
                            // Kunci = componentName (unik per activity),
                            // bukan packageName — lihat DrawerScreen.
                            key = { app -> app.componentName.flattenToString() },
                            contentType = { "app" }
                        ) { app ->
                            AppGridItem(
                                app = app,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { anchor ->
                                    menuApp = app
                                    menuAnchor = anchor
                                }
                            )
                        }
                    }
                    // Satu menu konteks untuk seluruh grid isi folder,
                    // di-render sekali di luar grid (sebelumnya satu
                    // DropdownMenu per item). v1.2.1 Bagian 3/4:
                    // dijangkarkan ke ikon yang ditekan.
                    val sheetMenuApp = menuApp
                    if (sheetMenuApp != null) {
                        AppLongPressMenu(
                            app = sheetMenuApp,
                            expanded = true,
                            onDismiss = {
                                menuApp = null
                                menuAnchor = null
                            },
                            offset = longPressMenuOffset(
                                menuAnchor,
                                sheetContentCoordinates
                            ),
                            onLaunch = { onLaunchApp(sheetMenuApp) },
                            onAppInfo = { onAppInfo(sheetMenuApp) },
                            onUninstall = { onUninstall(sheetMenuApp) },
                            onRemoveFromFolder = { onRemoveApp(sheetMenuApp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = { showAdd = true }) {
                    Text("Tambah aplikasi")
                }
            }
        }
    }

    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Ganti nama folder") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { value -> renameText = value },
                    label = { Text("Nama folder") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = renameText.trim()
                        if (name.isNotEmpty()) {
                            onRename(name)
                        }
                        showRename = false
                    },
                    enabled = renameText.isNotBlank()
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Hapus folder") },
            text = {
                Text(
                    text = "Folder \"${folder.name}\" dihapus. Aplikasi di dalamnya kembali ke drawer (yang favorit tetap di Home).",
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    showDelete = false
                }) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Tambah aplikasi") },
            text = {
                if (eligibleApps.isEmpty()) {
                    Text(
                        text = "Tidak ada aplikasi yang bisa ditambah.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                    ) {
                        items(
                            eligibleApps,
                            // Kunci = componentName (unik per activity),
                            // bukan packageName — lihat DrawerScreen.
                            key = { app -> app.componentName.flattenToString() },
                            contentType = { "app" }
                        ) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIcon(
                                    packageName = app.packageName,
                                    componentName = app.componentName,
                                    versionCode = app.versionCode,
                                    size = 40.dp,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.size(12.dp))
                                Text(
                                    text = app.label,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    onAddApp(app)
                                    showAdd = false
                                }) {
                                    Text("Tambah")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAdd = false }) {
                    Text("Tutup")
                }
            }
        )
    }
}
