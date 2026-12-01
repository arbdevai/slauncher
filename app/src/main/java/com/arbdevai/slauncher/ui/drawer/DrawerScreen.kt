package com.arbdevai.slauncher.ui.drawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.core.icons.SquircleShape
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.ui.components.AppIcon
import com.arbdevai.slauncher.ui.components.AppLongPressMenu
import com.arbdevai.slauncher.ui.components.SkeletonBox
import com.arbdevai.slauncher.ui.folder.AddToFolderDialog

/**
 * App drawer: daftar semua aplikasi terinstal, diurutkan alfabetis.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawerScreen(
    viewModel: DrawerViewModel = hiltViewModel(),
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    var addToFolderApp by remember { mutableStateOf<AppInfo?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Semua aplikasi") },
                actions = {
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Cari aplikasi"
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Pengaturan"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        when {
            uiState.loading -> DrawerSkeletonList(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
            uiState.apps.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tidak ada aplikasi",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                items(
                    uiState.apps,
                    key = { app -> app.packageName },
                    contentType = { "app" }
                ) { app ->
                    DrawerRow(
                        app = app,
                        onClick = {
                            // Repository sudah mengembalikan daftar terurut
                            // alfabetis (drawerSort "name").
                            viewModel.launch(context, app)
                        },
                        onLongClick = { menuApp = app }
                    )
                }
            }
        }
    }

    // Satu menu konteks untuk seluruh drawer, di-render sekali di luar
    // LazyColumn: sebelumnya satu DropdownMenu dibuat per baris
    // (ratusan komposisi menu saat scroll) walau hanya satu yang
    // pernah terbuka.
    val currentMenuApp = menuApp
    if (currentMenuApp != null) {
        AppLongPressMenu(
            app = currentMenuApp,
            expanded = true,
            onDismiss = { menuApp = null },
            onLaunch = { viewModel.launch(context, currentMenuApp) },
            onAppInfo = { viewModel.openAppInfo(context, currentMenuApp) },
            onUninstall = { viewModel.uninstall(context, currentMenuApp) },
            onAddToFolder = { addToFolderApp = currentMenuApp },
            onHideApp = { viewModel.hideApp(currentMenuApp) }
        )
    }

    val pendingApp = addToFolderApp
    if (pendingApp != null) {
        AddToFolderDialog(
            app = pendingApp,
            folders = folders,
            onDismiss = { addToFolderApp = null },
            onPickFolder = { folderId -> viewModel.addToFolder(folderId, pendingApp) },
            onCreateFolder = { name -> viewModel.createFolder(name, pendingApp) }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerRow(
    app: AppInfo,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(
            packageName = app.packageName,
            componentName = app.componentName,
            versionCode = app.versionCode,
            size = 48.dp,
            contentDescription = app.label
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = app.label,
            maxLines = 1,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** 10 baris skeleton saat daftar aplikasi masih dimuat. */
@Composable
private fun DrawerSkeletonList(modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier) {
        items(10) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(
                    modifier = Modifier.size(48.dp),
                    shape = SquircleShape()
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    SkeletonBox(modifier = Modifier.width(160.dp).height(14.dp))
                }
            }
        }
    }
}
