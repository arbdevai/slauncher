package com.arbdevai.slauncher.ui.home

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.core.icons.SquircleShape
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.feature.widgets.WidgetArea
import com.arbdevai.slauncher.ui.components.AppGridItem
import com.arbdevai.slauncher.ui.components.AppLongPressMenu
import com.arbdevai.slauncher.ui.components.SkeletonBox
import com.arbdevai.slauncher.ui.folder.AddToFolderDialog
import com.arbdevai.slauncher.ui.folder.FolderGridItem
import com.arbdevai.slauncher.ui.folder.FolderSheet
import com.arbdevai.slauncher.ui.theme.GlassDock
import com.arbdevai.slauncher.ui.theme.WallpaperBackground

/**
 * Layar utama launcher (Wave 2): area widget, grid favorit + folder,
 * dan dock kaca di atas wallpaper. Semua aplikasi pindah ke drawer —
 * grid Home hanya menampilkan favorit (plus folder).
 *
 * Gesture: geser ke atas di ujung bawah grid membuka drawer, geser ke
 * bawah di ujung atas grid membuka pencarian; keduanya hanya terpicu
 * dari sisa scroll yang tidak termakan grid, jadi scroll dan long-press
 * yang sudah ada tidak terganggu. Geser ke atas lalu TAHAN jari (jarak
 * overscroll minimal 48dp, lalu diam 375ms) membuka layar aplikasi
 * terkini bila gesture Recent diaktifkan di Settings dan service
 * aksesibilitasnya aktif — lihat RecentsGestureTracker. Ketuk dua kali
 * di area kosong Home mengunci layar bila admin perangkat aktif, bila
 * belum aktif membuka pencarian sebagai fallback.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val density = LocalDensity.current
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    var addToFolderApp by remember { mutableStateOf<AppInfo?>(null) }
    var openFolderId by remember { mutableStateOf<Long?>(null) }

    val swipeThresholdPx = with(density) { SWIPE_THRESHOLD_DP.toPx() }
    val recentsArmPx = with(density) { RECENTS_ARM_DISTANCE_DP.toPx() }
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()
    val recentsTracker = remember(coroutineScope, recentsArmPx) {
        RecentsGestureTracker(
            scope = coroutineScope,
            armDistancePx = recentsArmPx
        )
    }
    recentsTracker.onOpenRecents = { viewModel.tryOpenRecents() }
    val nestedScrollConnection = remember(swipeThresholdPx, recentsTracker) {
        object : NestedScrollConnection {
            private var pendingUp = 0f
            private var pendingDown = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // Recent baru saja terbuka dari gesture yang sama: buang
                // sisa scroll supaya drawer tidak ikut terbuka.
                if (recentsTracker.consumeFired()) {
                    pendingUp = 0f
                    pendingDown = 0f
                }
                if (available.y < 0f) {
                    pendingUp += available.y
                    pendingDown = 0f
                    recentsTracker.onOverscrollUp(-pendingUp)
                    if (pendingUp <= -swipeThresholdPx) {
                        pendingUp = 0f
                        recentsTracker.disarm()
                        onOpenDrawer()
                    }
                } else if (available.y > 0f) {
                    pendingDown += available.y
                    pendingUp = 0f
                    recentsTracker.onOverscrollDown()
                    if (pendingDown >= swipeThresholdPx) {
                        pendingDown = 0f
                        onOpenSearch()
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity {
                if (recentsTracker.consumeFired()) {
                    pendingUp = 0f
                    pendingDown = 0f
                }
                // Jari terangkat (fling): gesture tahan batal.
                recentsTracker.disarm()
                if (available.y < -FLING_VELOCITY_THRESHOLD) {
                    onOpenDrawer()
                } else if (available.y > FLING_VELOCITY_THRESHOLD) {
                    onOpenSearch()
                }
                return Velocity.Zero
            }
        }
    }

    val openFolder = uiState.folders.firstOrNull { folder ->
        folder.id == openFolderId
    }

    /**
     * Anggota tiap folder dihitung sekali per perubahan daftar aplikasi
     * atau folder (bukan per item grid per rekomposisi): sebelumnya
     * filter `allApps.filter { packageName in folder.packages }`
     * berjalan di dalam lambda item LazyVerticalGrid dan dihitung ulang
     * untuk setiap folder setiap kali grid di-rekomposisi. Pemetaan
     * lewat associateBy membuat totalnya linear, bukan kuadratik.
     */
    val folderMembers = remember(uiState.allApps, uiState.folders) {
        val byPackage = uiState.allApps.associateBy { app -> app.packageName }
        uiState.folders.associate { folder ->
            folder.id to folder.packages.mapNotNull { packageName ->
                byPackage[packageName]
            }
        }
    }
    val eligibleApps = remember(uiState.allApps, uiState.folders) {
        val folderPackages = uiState.folders
            .flatMap { folder -> folder.packages }
            .toSet()
        uiState.allApps.filter { app -> app.packageName !in folderPackages }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(viewModel) {
                detectTapGestures(
                    onDoubleTap = {
                        if (!viewModel.tryLockScreen()) {
                            onOpenSearch()
                        }
                    }
                )
            }
            // Pengamat pointer untuk gesture Recent: HANYA mengamati,
            // tidak pernah mengonsumsi event, jadi scroll grid, tap,
            // dan long-press tidak terganggu. Melaporkan jari
            // menempel/terangkat ke RecentsGestureTracker.
            .pointerInput(recentsTracker) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Press -> {
                                recentsTracker.onPointerDown()
                            }
                            PointerEventType.Release -> {
                                if (event.changes.none { change -> change.pressed }) {
                                    recentsTracker.onPointerUp()
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }
    ) {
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
            } else if (uiState.gridItems.isEmpty()) {
                // Belum ada favorit dan belum ada folder: Home sengaja
                // tidak menampilkan semua aplikasi (itu tugas drawer).
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada favorit. Tekan lama aplikasi di " +
                            "drawer untuk menambah favorit.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(uiState.gridColumns),
                    state = gridState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(nestedScrollConnection),
                    contentPadding = PaddingValues(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        uiState.gridItems,
                        key = { item ->
                            when (item) {
                                is HomeGridItem.AppItem -> "app:${item.app.packageName}"
                                is HomeGridItem.FolderItem -> "folder:${item.folder.id}"
                            }
                        },
                        contentType = { item ->
                            when (item) {
                                is HomeGridItem.AppItem -> "app"
                                is HomeGridItem.FolderItem -> "folder"
                            }
                        }
                    ) { item ->
                        when (item) {
                            is HomeGridItem.AppItem -> {
                                val app = item.app
                                AppGridItem(
                                    app = app,
                                    onClick = { viewModel.launch(context, app) },
                                    onLongClick = { menuApp = app }
                                )
                            }
                            is HomeGridItem.FolderItem -> {
                                val folder = item.folder
                                FolderGridItem(
                                    folder = folder,
                                    memberApps = folderMembers[folder.id].orEmpty(),
                                    onClick = { openFolderId = folder.id },
                                    onLongClick = { openFolderId = folder.id }
                                )
                            }
                        }
                    }
                }
            }

            DockBar(
                dockApps = uiState.dockApps,
                onAppClick = { app -> viewModel.launch(context, app) },
                onAppLongClick = { app -> menuApp = app },
                onOpenDrawer = onOpenDrawer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            }
        }
    }

    // Satu menu konteks untuk seluruh Home (grid + dock), di-render
    // sekali di luar grid: sebelumnya satu DropdownMenu dibuat per item
    // grid dan per item dock. Menu dock menawarkan "Hapus dari dock",
    // menu grid menawarkan "Tambah ke dock"; bila aplikasi sudah di
    // dock, menu yang sama menampilkan aksi hapus.
    val currentMenuApp = menuApp
    if (currentMenuApp != null) {
        val isDockApp = currentMenuApp in uiState.dockApps
        val isFavoriteApp = currentMenuApp in uiState.favoriteApps
        AppLongPressMenu(
            app = currentMenuApp,
            expanded = true,
            onDismiss = { menuApp = null },
            onLaunch = { viewModel.launch(context, currentMenuApp) },
            onAppInfo = { viewModel.openAppInfo(context, currentMenuApp) },
            onUninstall = { viewModel.uninstall(context, currentMenuApp) },
            onAddToDock = if (!isDockApp) {
                { viewModel.addToDock(currentMenuApp) }
            } else {
                null
            },
            onRemoveFromDock = if (isDockApp) {
                { viewModel.removeFromDock(currentMenuApp) }
            } else {
                null
            },
            onAddToFavorite = if (!isFavoriteApp) {
                { viewModel.addToFavorite(currentMenuApp) }
            } else {
                null
            },
            onRemoveFromFavorite = if (isFavoriteApp) {
                { viewModel.removeFromFavorite(currentMenuApp) }
            } else {
                null
            },
            onAddToFolder = { addToFolderApp = currentMenuApp },
            onHideApp = { viewModel.hideApp(currentMenuApp) }
        )
    }

    val folderToShow = openFolder
    if (folderToShow != null) {
        FolderSheet(
            folder = folderToShow,
            memberApps = folderMembers[folderToShow.id].orEmpty(),
            eligibleApps = eligibleApps,
            onDismiss = { openFolderId = null },
            onRename = { name -> viewModel.renameFolder(folderToShow.id, name) },
            onDelete = {
                viewModel.deleteFolder(folderToShow.id)
                openFolderId = null
            },
            onLaunchApp = { app -> viewModel.launch(context, app) },
            onAppInfo = { app -> viewModel.openAppInfo(context, app) },
            onUninstall = { app -> viewModel.uninstall(context, app) },
            onRemoveApp = { app -> viewModel.removeFromFolder(folderToShow.id, app) },
            onAddApp = { app -> viewModel.addToFolder(folderToShow.id, app) }
        )
    }

    val pendingApp = addToFolderApp
    if (pendingApp != null) {
        AddToFolderDialog(
            app = pendingApp,
            folders = uiState.folders,
            onDismiss = { addToFolderApp = null },
            onPickFolder = { folderId -> viewModel.addToFolder(folderId, pendingApp) },
            onCreateFolder = { name -> viewModel.createFolder(name, pendingApp) }
        )
    }
}

@Composable
private fun DockBar(
    dockApps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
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
        contentPadding = PaddingValues(
            horizontal = 16.dp,
            vertical = 8.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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

private val SWIPE_THRESHOLD_DP = 72.dp
private val RECENTS_ARM_DISTANCE_DP = 48.dp
private const val FLING_VELOCITY_THRESHOLD = 1000f
