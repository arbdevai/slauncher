package com.arbdevai.slauncher.ui.home

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.StarBorder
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.core.icons.SquircleShape
import com.arbdevai.slauncher.core.touch.TouchLogger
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
 * dari sisa scroll DRAG yang tidak termakan grid (Wave 4: sisa scroll
 * fling diabaikan, sisa scroll di-reset saat jari terangkat, dan satu
 * gesture hanya boleh membuka satu navigasi — lihat
 * HomeGestureScrollConnection), jadi scroll dan long-press yang sudah
 * ada tidak terganggu dan drawer/search tidak terbuka sendiri. Geser ke
 * atas lalu TAHAN jari (jarak overscroll minimal 48dp, lalu diam 375ms) membuka layar aplikasi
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
        HomeGestureScrollConnection(
            swipeThresholdPx = swipeThresholdPx,
            recentsTracker = recentsTracker,
            onOpenDrawer = onOpenDrawer,
            onOpenSearch = onOpenSearch
        )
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
                        TouchLogger.log("double-tap", "double-tap")
                        if (!viewModel.tryLockScreen()) {
                            TouchLogger.log("double-tap", "fallback-search")
                            onOpenSearch()
                        } else {
                            TouchLogger.log("double-tap", "lock-screen")
                        }
                    }
                )
            }
            // Pengamat pointer untuk gesture Recent: HANYA mengamati,
            // tidak pernah mengonsumsi event, jadi scroll grid, tap,
            // dan long-press tidak terganggu. Melaporkan jari
            // menempel/terangkat ke RecentsGestureTracker dan memberi
            // tahu koneksi nested-scroll saat gesture mulai/berakhir
            // (reset sisa scroll + penjaga satu-navigasi-per-gesture).
            // try/finally: bila korutin pengamat dibatalkan saat jari
            // masih menempel, status pointer di tracker di-reset supaya
            // tidak macet true (lihat RecentsGestureTracker).
            .pointerInput(recentsTracker, nestedScrollConnection) {
                var lastMoveLogUptime = 0L
                try {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val firstChange = event.changes.firstOrNull()
                            when (event.type) {
                                PointerEventType.Press -> {
                                    recentsTracker.onPointerDown()
                                    nestedScrollConnection.onGestureStart()
                                    TouchLogger.log(
                                        "pointer-observer",
                                        "press",
                                        x = firstChange?.position?.x,
                                        y = firstChange?.position?.y,
                                        detail = "pointers=${event.changes.size}"
                                    )
                                }
                                PointerEventType.Move -> {
                                    // Gerakan dicatat maksimal 1x/150ms
                                    // supaya logcat tidak kebanjiran.
                                    val now = SystemClock.uptimeMillis()
                                    if (now - lastMoveLogUptime >= 150L) {
                                        lastMoveLogUptime = now
                                        TouchLogger.log(
                                            "pointer-observer",
                                            "move",
                                            x = firstChange?.position?.x,
                                            y = firstChange?.position?.y,
                                            detail = "pointers=${event.changes.size}"
                                        )
                                    }
                                }
                                PointerEventType.Release -> {
                                    if (event.changes.none { change -> change.pressed }) {
                                        recentsTracker.onPointerUp()
                                        nestedScrollConnection.onGestureEnd()
                                        TouchLogger.log(
                                            "pointer-observer",
                                            "release",
                                            x = firstChange?.position?.x,
                                            y = firstChange?.position?.y,
                                            detail = "pointers=${event.changes.size}"
                                        )
                                    }
                                }
                                else -> {}
                            }
                        }
                    }
                } finally {
                    recentsTracker.resetPointerState()
                    nestedScrollConnection.onGestureEnd()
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
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            )

            if (uiState.loading) {
                HomeSkeletonGrid(columns = uiState.gridColumns, modifier = Modifier.weight(1f))
            } else if (uiState.gridItems.isEmpty()) {
                // Belum ada favorit dan belum ada folder: Home sengaja
                // tidak menampilkan semua aplikasi (itu tugas drawer).
                // v1.1.3 Bagian 5/5: empty state berjenjang — ikon +
                // judul tebal + petunjuk, bukan satu paragraf panjang
                // yang terlihat seperti teks tempelan.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.StarBorder,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Belum ada favorit",
                            style = MaterialTheme.typography.titleMedium.copy(
                                shadow = HomeTextShadow
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tekan lama aplikasi di drawer " +
                                "untuk menambah favorit.",
                            style = TextStyle(shadow = HomeTextShadow),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            } else {
                // v1.1.3 Bagian 5/5: hierarki Home ditegaskan —
                // area widget di atas, lalu seksi "Favorit" (judul
                // kecil + titik lime), lalu dock. Sebelumnya grid
                // favorit menempel langsung di bawah widget tanpa
                // penanda seksi apa pun.
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = 12.dp,
                            bottom = 4.dp
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Favorit",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(uiState.gridColumns),
                        state = gridState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(nestedScrollConnection),
                        contentPadding = PaddingValues(
                            horizontal = 20.dp,
                            vertical = 12.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
            }

            // height(IntrinsicSize.Min): memaksa dock setinggi
            // kontennya (strip kompak di bawah). Workaround call-site
            // untuk bug GlassSurface di Glass.kt (milik worker lain):
            // anak sheen mode SOLID memakai fillMaxSize di dalam Box
            // yang ukurannya ditentukan konten, sehingga dock
            // membengkak menjadi panel raksasa setinggi layar.
            // Perbaikan kanonis di Glass.kt adalah matchParentSize
            // pada sheen itu; bila sudah diterapkan, modifier ini
            // jadi no-op yang aman.
            DockBar(
                dockApps = uiState.dockApps,
                onAppClick = { app -> viewModel.launch(context, app) },
                onAppLongClick = { app -> menuApp = app },
                onOpenDrawer = onOpenDrawer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(IntrinsicSize.Min)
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
                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                    // v1.1.3 Bagian 1/5: tombol buka drawer di dock
                    // memakai aksen lime (primary), bukan onSurface —
                    // satu-satunya ikon aksen di dock, senada dengan
                    // nav aktif lime di DrxTool.
                    tint = MaterialTheme.colorScheme.primary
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
            horizontal = 20.dp,
            vertical = 12.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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

/**
 * Koneksi nested-scroll Home (Wave 4 — perbaikan ghost touch).
 *
 * Tiga penjaga yang tidak ada sebelum Wave 4:
 * 1. Hanya drag jari ([NestedScrollSource.Drag]) yang dihitung menuju
 *    ambang drawer/search dan meng-arm RecentsGestureTracker. Sisa
 *    scroll dari fling (jari sudah terangkat) dan dari sumber lain
 *    diabaikan dan sisa pending-nya dibuang — sebelumnya fling grid
 *    biasa yang mencapai ujung bisa membuka drawer/search sendiri
 *    setelah jari terangkat.
 * 2. Sisa scroll (pendingUp/pendingDown) di-reset saat jari terangkat
 *    ([onGestureEnd]) dan saat sentuhan baru dimulai ([onGestureStart]):
 *    sebelumnya overscroll parsial menumpuk lintas gesture, jadi
 *    sapuan kecil setelah sapuan parsial sebelumnya bisa membuka
 *    drawer/search.
 * 3. Satu navigasi per gesture ([navigationFired]): onPostScroll saat
 *    drag dan onPostFling setelah jari terangkat bisa sama-sama lolos
 *    ambang dalam satu gesture; tanpa penjaga ini drawer/search
 *    terdorong DUA kali ke back stack (navigate tanpa launchSingleTop
 *    di SlauncherNav — file itu tidak boleh diubah) dan tombol kembali
 *    dari drawer kembali ke drawer — terlihat seperti drawer terbuka
 *    sendiri. Penjaga dibuka lagi saat sentuhan baru dimulai, dan
 *    membuka Recent dari gesture yang sama juga menguncinya.
 */
private class HomeGestureScrollConnection(
    private val swipeThresholdPx: Float,
    private val recentsTracker: RecentsGestureTracker,
    private val onOpenDrawer: () -> Unit,
    private val onOpenSearch: () -> Unit
) : NestedScrollConnection {
    private var pendingUp = 0f
    private var pendingDown = 0f
    private var navigationFired = false

    /** Sentuhan baru dimulai: satu navigasi per gesture, sisa scroll nol. */
    fun onGestureStart() {
        navigationFired = false
        pendingUp = 0f
        pendingDown = 0f
    }

    /** Jari terangkat / gesture berakhir: buang sisa scroll. */
    fun onGestureEnd() {
        pendingUp = 0f
        pendingDown = 0f
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        // Recent baru saja terbuka dari gesture yang sama: buang sisa
        // scroll dan kunci navigasi supaya drawer/search tidak ikut
        // terbuka dari gesture yang sama.
        if (recentsTracker.consumeFired()) {
            pendingUp = 0f
            pendingDown = 0f
            navigationFired = true
        }
        // Bukan drag jari (mis. momentum fling setelah jari terangkat):
        // jangan pernah dihitung menuju ambang, dan buang sisa pending
        // dari fase drag supaya tidak terbawa ke gesture berikutnya.
        if (source != NestedScrollSource.Drag) {
            if (pendingUp != 0f || pendingDown != 0f) {
                TouchLogger.log(
                    "nested-scroll",
                    "fling-scroll-diabaikan",
                    detail = "sisa pendingUp=${pendingUp.toInt()} " +
                        "pendingDown=${pendingDown.toInt()}"
                )
                pendingUp = 0f
                pendingDown = 0f
            }
            return Offset.Zero
        }
        if (available.y < 0f) {
            pendingUp += available.y
            pendingDown = 0f
            if (!navigationFired) {
                recentsTracker.onOverscrollUp(-pendingUp)
                if (pendingUp <= -swipeThresholdPx) {
                    pendingUp = 0f
                    navigationFired = true
                    recentsTracker.disarm()
                    TouchLogger.log(
                        "nested-scroll",
                        "buka-drawer",
                        detail = "drag melewati ambang"
                    )
                    onOpenDrawer()
                }
            }
        } else if (available.y > 0f) {
            pendingDown += available.y
            pendingUp = 0f
            if (!navigationFired) {
                recentsTracker.onOverscrollDown()
                if (pendingDown >= swipeThresholdPx) {
                    pendingDown = 0f
                    navigationFired = true
                    TouchLogger.log(
                        "nested-scroll",
                        "buka-search",
                        detail = "drag melewati ambang"
                    )
                    onOpenSearch()
                }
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
            navigationFired = true
        }
        // Jari terangkat (fling): gesture tahan batal.
        recentsTracker.disarm()
        if (!navigationFired) {
            if (available.y < -FLING_VELOCITY_THRESHOLD) {
                navigationFired = true
                TouchLogger.log(
                    "nested-scroll",
                    "buka-drawer",
                    detail = "fling ${available.y.toInt()} px/dtk"
                )
                onOpenDrawer()
            } else if (available.y > FLING_VELOCITY_THRESHOLD) {
                navigationFired = true
                TouchLogger.log(
                    "nested-scroll",
                    "buka-search",
                    detail = "fling ${available.y.toInt()} px/dtk"
                )
                onOpenSearch()
            }
        } else if (available.y < -FLING_VELOCITY_THRESHOLD ||
            available.y > FLING_VELOCITY_THRESHOLD
        ) {
            TouchLogger.log(
                "nested-scroll",
                "fling-diabaikan",
                detail = "navigasi sudah terjadi di gesture ini"
            )
        }
        pendingUp = 0f
        pendingDown = 0f
        return Velocity.Zero
    }
}

private val SWIPE_THRESHOLD_DP = 72.dp
private val RECENTS_ARM_DISTANCE_DP = 48.dp
private const val FLING_VELOCITY_THRESHOLD = 1000f

/**
 * Bayangan teks lokal untuk empty state Home (teks duduk langsung di
 * atas wallpaper). Didefinisikan di file ini karena Glass.kt sedang
 * dimiliki worker lain.
 */
private val HomeTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.55f),
    offset = Offset(0f, 2f),
    blurRadius = 12f
)
