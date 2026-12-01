package com.arbdevai.slauncher.ui.home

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.core.icons.SquircleShape
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.feature.widgets.WidgetArea
import com.arbdevai.slauncher.ui.components.AppGridItem
import com.arbdevai.slauncher.ui.components.AppLongPressMenu
import com.arbdevai.slauncher.ui.components.SkeletonBox
import com.arbdevai.slauncher.ui.theme.GlassDock
import com.arbdevai.slauncher.ui.theme.WallpaperBackground

/**
 * Layar utama launcher: area widget, grid semua aplikasi, dan dock kaca
 * di atas wallpaper sistem.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    onOpenDrawer: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        WallpaperBackground(modifier = Modifier.fillMaxSize())

        Scaffold(containerColor = Color.Transparent) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            WidgetArea(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (uiState.loading) {
                HomeSkeletonGrid(columns = uiState.gridColumns, modifier = Modifier.weight(1f))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(uiState.gridColumns),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    ),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.apps, key = { it.packageName }) { app ->
                        Box {
                            AppGridItem(
                                app = app,
                                onClick = { viewModel.launch(context, app) },
                                onLongClick = { menuApp = app }
                            )
                            AppLongPressMenu(
                                app = app,
                                expanded = menuApp == app,
                                onDismiss = { menuApp = null },
                                onLaunch = { viewModel.launch(context, app) },
                                onAppInfo = { viewModel.openAppInfo(context, app) },
                                onUninstall = { viewModel.uninstall(context, app) },
                                onAddToDock = { viewModel.addToDock(app) }
                            )
                        }
                    }
                }
            }

            DockBar(
                dockApps = uiState.dockApps,
                menuApp = menuApp,
                onMenuDismiss = { menuApp = null },
                onAppClick = { app -> viewModel.launch(context, app) },
                onAppLongClick = { app -> menuApp = app },
                onAppInfo = { app -> viewModel.openAppInfo(context, app) },
                onUninstall = { app -> viewModel.uninstall(context, app) },
                onRemoveFromDock = { app -> viewModel.removeFromDock(app) },
                onOpenDrawer = onOpenDrawer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            }
        }
    }
}

@Composable
private fun DockBar(
    dockApps: List<AppInfo>,
    menuApp: AppInfo?,
    onMenuDismiss: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onAppInfo: (AppInfo) -> Unit,
    onUninstall: (AppInfo) -> Unit,
    onRemoveFromDock: (AppInfo) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassDock(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (app in dockApps) {
                Box(modifier = Modifier.weight(1f)) {
                    AppGridItem(
                        app = app,
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app) },
                        showLabel = false
                    )
                    AppLongPressMenu(
                        app = app,
                        expanded = menuApp == app,
                        onDismiss = onMenuDismiss,
                        onLaunch = { onAppClick(app) },
                        onAppInfo = { onAppInfo(app) },
                        onUninstall = { onUninstall(app) },
                        onRemoveFromDock = { onRemoveFromDock(app) }
                    )
                }
            }
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.GridView,
                    contentDescription = "Semua aplikasi",
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/** Grid skeleton saat daftar aplikasi masih dimuat: 12 item squircle + label. */
@Composable
private fun HomeSkeletonGrid(columns: Int, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier
            .fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = 16.dp,
            vertical = 8.dp
        ),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
    ) {
        items(12) {
            Column(
                modifier = Modifier.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SkeletonBox(
                    modifier = Modifier.size(56.dp),
                    shape = SquircleShape()
                )
                Spacer(modifier = Modifier.height(4.dp))
                SkeletonBox(modifier = Modifier.width(48.dp).height(12.dp))
            }
        }
    }
}
