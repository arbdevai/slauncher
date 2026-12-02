package com.arbdevai.slauncher.ui.home

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arbdevai.slauncher.core.icons.SquircleShape
import com.arbdevai.slauncher.core.touch.TouchLogger
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.feature.widgets.WidgetArea
import com.arbdevai.slauncher.feature.widgets.WidgetHostEntryPoint
import com.arbdevai.slauncher.feature.widgets.WidgetProviderPickerSheet
import com.arbdevai.slauncher.feature.widgets.rememberWidgetAddLauncher
import com.arbdevai.slauncher.ui.components.AppDragDropOverlay
import com.arbdevai.slauncher.ui.components.AppDragDropState
import com.arbdevai.slauncher.ui.components.AppDragEvent
import com.arbdevai.slauncher.ui.components.AppDropTarget
import com.arbdevai.slauncher.ui.components.AppGridItem
import com.arbdevai.slauncher.ui.components.AppLongPressMenu
import com.arbdevai.slauncher.ui.components.SkeletonBox
import com.arbdevai.slauncher.ui.components.rememberAppDragDropState
import com.arbdevai.slauncher.ui.folder.AddToFolderDialog
import com.arbdevai.slauncher.ui.folder.FolderGridItem
import com.arbdevai.slauncher.ui.folder.FolderSheet
import com.arbdevai.slauncher.ui.settings.SettingsViewModel
import com.arbdevai.slauncher.ui.theme.SlauncherDock
import com.arbdevai.slauncher.ui.theme.WallpaperBackground
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch

/**
 * Layar utama launcher (Wave 2): area widget, grid favorit + folder,
 * dan dock solid di atas wallpaper. Semua aplikasi pindah ke drawer —
 * grid Home hanya menampilkan favorit (plus folder).
 *
 * Gesture: geser ke atas di ujung bawah grid membuka drawer, geser ke
 * bawah di ujung atas grid membuka pencarian; keduanya hanya terpicu
 * dari sisa scroll DRAG yang tidak termakan grid (Wave 4: sisa scroll
 * fling diabaikan, sisa scroll di-reset saat jari terangkat, dan satu
 * gesture hanya boleh membuka satu navigasi — lihat
 * HomeGestureScrollConnection), jadi scroll dan long-press yang sudah
 * ada tidak terganggu dan drawer/search tidak terbuka sendiri. Sapuan
 * yang dimulai di atas kartu Device Status diteruskan ke koneksi yang
 * sama (v1.3.0 Bagian 3/4, forwardVerticalDragToNestedScroll), jadi
 * drawer/search juga bisa dibuka dari area kartu. Sapuan yang dimulai
 * di atas area favorit KOSONG (tanpa teks sejak v1.3.1 Bagian 1/8)
 * diteruskan ke koneksi yang sama, jadi drawer/search juga bisa dibuka
 * dari area kosong itu. Sapuan yang dimulai di atas widget (v1.3.1
 * Bagian 2/8) diteruskan ke koneksi yang sama, jadi drawer/search juga
 * bisa dibuka dari area widget. Selama widget di-seret (resize /
 * pindah posisi, v1.4.1 Bagian 3/4) sapuan itu ditahan supaya tidak
 * membuka drawer/search; sapuan biasa tanpa long-press tetap membuka
 * drawer/search. Geser ke
 * atas lalu TAHAN jari (jarak overscroll minimal 48dp, lalu diam 375ms) membuka layar aplikasi
 * terkini bila gesture Recent diaktifkan di Settings dan service
 * aksesibilitasnya aktif — lihat RecentsGestureTracker. Ketuk dua kali
 * di area kosong Home mengunci layar bila admin perangkat aktif, bila
 * belum aktif membuka pencarian sebagai fallback. Tekan lama di area
 * kosong Home membuka menu Opsi Home (Wallpaper / Widget / Pengaturan
 * Home, v1.1.5 Bagian 3/3) — jalur alternatif ke Settings yang tidak
 * lewat drawer.
 *
 * Long-press + seret (v1.3.1 Bagian 7/8): tekan lama ikon favorit atau
 * dock lalu seret >= 72dp menampilkan dua target drop di atas layar
 * ("Hapus instalasi" + "Info aplikasi") dengan ghost ikon mengikuti
 * jari; lepas di atas target menjalankan aksinya, lepas di tempat
 * lain membatalkan. Tekan lama lalu lepas tanpa bergerak tetap membuka
 * popup long-press (tampil saat jari diangkat). Drag ke atas dari
 * ikon TIDAK membuka drawer: long-press membatalkan detector scroll
 * grid (jadi tidak ada overscroll untuk HomeGestureScrollConnection)
 * dan gerakan drag dikonsumsi pengamat AppGridItem.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // v1.3.0 Bagian 3/4: sakelar kartu Device Status — dikumpulkan di
    // HomeScreen (bukan di dalam kartu) supaya kartu yang mati tidak
    // dikomposisi sama sekali; upstream repository lalu mati sendiri
    // (WhileSubscribed) karena tidak ada lagi yang mengumpulkan
    // deviceStatus. SettingsViewModel.settings adalah StateFlow yang
    // sama dengan yang dipakai layar Settings (satu DataStore).
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val density = LocalDensity.current
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    // v1.3.1 Bagian 7/8: status drag long-press (target Hapus/Info +
    // ghost). Satu status untuk favorit + dock — hanya satu ikon yang
    // bisa diseret dalam satu waktu.
    val dragState = rememberAppDragDropState()
    // v1.2.1 Bagian 3/4: posisi tekan (koordinat window) untuk jangkar
    // menu long-press — lihat AppLongPressMenu. v1.3.1 Bagian 3/8: menu
    // memakai Popup + position provider eksplisit dari titik tekan
    // ini, jadi tidak ada lagi konversi ke koordinat induk
    // (longPressMenuOffset dihapus).
    var menuAnchor by remember { mutableStateOf<Offset?>(null) }
    var addToFolderApp by remember { mutableStateOf<AppInfo?>(null) }
    var openFolderId by remember { mutableStateOf<Long?>(null) }
    // Menu long-press area kosong (v1.1.5 Bagian 3/3) + dialog yang
    // dibukanya: pemilih wallpaper dan pemilih provider widget.
    var showEmptySpaceMenu by remember { mutableStateOf(false) }
    var showWallpaperPicker by remember { mutableStateOf(false) }
    var widgetPickerProviders by remember { mutableStateOf<List<AppWidgetProviderInfo>?>(null) }
    // Koordinat Home + dock untuk membedakan long-press di atas dock
    // (bukan area kosong) dari long-press di area kosong Home.
    var homeCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var dockCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val widgetSnackbarHostState = remember { SnackbarHostState() }
    // Entry point widget yang sama dengan WidgetArea: launcher tambah
    // widget dari menu memakai WidgetHostManager + placement store
    // yang sama, jadi widget yang ditambah tampil di area yang sama.
    val (widgetHostManager, widgetPlacementStore) = remember(context.applicationContext) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext as Application,
            WidgetHostEntryPoint::class.java
        )
        entryPoint.widgetHostManager() to entryPoint.placementStore()
    }

    val swipeThresholdPx = with(density) { SWIPE_THRESHOLD_DP.toPx() }
    val recentsArmPx = with(density) { RECENTS_ARM_DISTANCE_DP.toPx() }
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()
    val showWidgetMessage: (String) -> Unit = { message ->
        coroutineScope.launch { widgetSnackbarHostState.showSnackbar(message) }
    }
    // Launcher tambah widget dari menu long-press area kosong Home:
    // pemilih provider dalam aplikasi (WidgetAddLauncher +
    // WidgetProviderPickerSheet). Sejak v1.2.0 Bagian 3/6 ini
    // satu-satunya jalur tambah widget — pill "Tambah widget" di
    // WidgetArea sudah dihapus.
    val widgetAddLauncher = rememberWidgetAddLauncher(
        widgetHostManager,
        widgetPlacementStore,
        onShowPicker = { providers -> widgetPickerProviders = providers },
        onError = showWidgetMessage
    )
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
            .onGloballyPositioned { homeCoordinates = it }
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
                    },
                    // v1.1.5 Bagian 3/3: long-press area kosong -> menu
                    // Opsi Home. Dipasang di detectTapGestures YANG
                    // SAMA dengan double-tap (bukan pointerInput
                    // kedua), supaya satu detector yang memutuskan
                    // tap ganda vs tekan lama dan tidak ada dua
                    // detector yang berebut event yang sama.
                    //
                    // Hanya area kosong yang sampai ke sini:
                    // - Ikon/folder di grid dan dock memakai
                    //   combinedClickable, yang mengonsumsi sentuhan
                    //   di awal — long-press di atas item dibatalkan
                    //   detector ini dan membuka menu item, bukan
                    //   menu area kosong (mekanisme yang sama dengan
                    //   double-tap yang tidak memicu kunci layar di
                    //   atas item).
                    // - Widget menelan sentuhannya sendiri
                    //   (AppWidgetHostView); ikon dock memakai
                    //   combinedClickable dan kartu Device Status
                    //   menelan sentuhannya sendiri
                    //   (detectTapGestures di DeviceStatusCard) —
                    //   tombol drawer di dock sudah dihapus di
                    //   v1.3.0 Bagian 2/4 (drawer dibuka lewat
                    //   gesture geser ke atas).
                    // - Dock dikecualikan eksplisit lewat batas
                    //   koordinatnya di bawah: celah di antara ikon
                    //   dock bukan area kosong Home.
                    // Sapuan dan tahan-untuk-Recent tidak terganggu:
                    // long-press tanpa gerak tidak meng-arm
                    // RecentsGestureTracker (butuh overscroll) dan
                    // tidak menghasilkan sisa scroll.
                    onLongPress = { offset ->
                        val rootPosition = homeCoordinates?.localToRoot(offset)
                        val inDock = rootPosition != null &&
                            dockCoordinates?.boundsInRoot()
                                ?.contains(rootPosition) == true
                        if (inDock) {
                            TouchLogger.log(
                                "long-press-kosong",
                                "di atas dock, diabaikan"
                            )
                        } else {
                            TouchLogger.log(
                                "long-press-kosong",
                                "menu area kosong"
                            )
                            showEmptySpaceMenu = true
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
            // v1.3.0 Bagian 2/4: kartu Device Status bawaan di PALING
            // ATAS Home, di atas WidgetArea dan seksi Favorit (bukan
            // AppWidget). Kartu mengumpulkan deviceStatus sendiri
            // (lihat DeviceStatusCard) — bukan di root HomeScreen.
            // v1.3.0 Bagian 3/4: kartu hanya dikomposisi bila sakelar
            // "Kartu Device Status" di Settings > Tampilan menyala
            // (default nyala); mati = kartu tidak ada di komposisi
            // dan receiver baterai + ticker 30 detik berhenti
            // sendiri. Sapuan vertikal yang dimulai di atas kartu
            // diteruskan ke koneksi nested-scroll Home (lihat
            // forwardVerticalDragToNestedScroll) supaya drawer/search
            // tetap bisa dibuka dari area kartu.
            if (settings.deviceStatusCardEnabled) {
                DeviceStatusCard(
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                        .forwardVerticalDragToNestedScroll(nestedScrollConnection)
                )
            }
            // v1.3.1 Bagian 2/8: sapuan vertikal yang dimulai di atas
            // widget diteruskan ke koneksi nested-scroll Home (lihat
            // forwardVerticalDragToNestedScroll) supaya drawer/search
            // tetap bisa dibuka dari area widget. Forwarder ini pasif
            // (tidak mengonsumsi event apa pun), jadi tap, long-press
            // (menu widget), dan tombol MoreVert di dalam widget tidak
            // terganggu. Isi WidgetArea tidak disentuh.
            // v1.4.1 Bagian 3/4: selama widget di-seret (resize
            // handle / pindah posisi), WidgetArea melaporkan lewat
            // onWidgetGestureActive dan forwarder menahan drag itu
            // (widgetGesturesSuspended) supaya seret widget tidak
            // membuka drawer/search di tengah jalan; sapuan biasa
            // tanpa long-press tetap membuka drawer/search.
            WidgetArea(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .forwardVerticalDragToNestedScroll(nestedScrollConnection),
                onWidgetGestureActive = { active ->
                    nestedScrollConnection.widgetGesturesSuspended = active
                }
            )

            if (uiState.loading) {
                HomeSkeletonGrid(columns = uiState.gridColumns, modifier = Modifier.weight(1f))
            } else if (uiState.gridItems.isEmpty()) {
                // v1.3.1 Bagian 1/8: favorit kosong = area KOSONG
                // tanpa teks, tanpa ikon, tanpa instruksi (keputusan
                // user 2026-12-02 12:56 WIB — teks "Belum ada favorit"
                // dihapus). Box ini tetap weight(1f) supaya mengisi
                // ruang grid, dan sapuan vertikal yang dimulai di
                // atasnya diteruskan ke koneksi nested-scroll Home
                // (forwardVerticalDragToNestedScroll, seperti kartu
                // Device Status di v1.3.0 Bagian 3/4) supaya geser ke
                // atas membuka drawer dan geser ke bawah membuka
                // pencarian, sama seperti dari grid dan kartu. Forwarder
                // ini pasif (tidak mengonsumsi event apa pun), jadi
                // long-press area kosong tetap membuka Opsi Home lewat
                // detector root.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .forwardVerticalDragToNestedScroll(nestedScrollConnection)
                )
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
                            top = 16.dp,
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
                                is HomeGridItem.AppItem -> "app:${item.app.componentName.flattenToString()}"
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
                                    onLongClick = { anchor ->
                                        menuApp = app
                                        menuAnchor = anchor
                                    },
                                    // v1.3.1 Bagian 7/8: long-press +
                                    // seret -> target drop Hapus/Info
                                    // (aksi memakai jalur yang sama
                                    // dengan item popup).
                                    onDragEvent = { event ->
                                        handleDragEvent(
                                            dragState,
                                            viewModel,
                                            context,
                                            app,
                                            event
                                        )
                                    }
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

            // v1.3.0 Bagian 3/4: dock kosong (semua aplikasi dock
            // dihapus) TIDAK menampilkan bar dock sama sekali — sejak
            // tombol drawer dihapus (Bagian 2/4), bar kosong hanya
            // menyisakan strip #1E1E1E tanpa isi. Favorit yang
            // dihapus sampai nol TIDAK terpengaruh: area favorit kosong
            // (tanpa teks sejak v1.3.1 Bagian 1/8) tetap tampil di
            // cabang atas (hanya bar dock yang disembunyikan).
            if (uiState.dockApps.isNotEmpty()) {
                DockBar(
                    dockApps = uiState.dockApps,
                    onAppClick = { app -> viewModel.launch(context, app) },
                    onAppLongClick = { app, anchor ->
                        menuApp = app
                        menuAnchor = anchor
                    },
                    // v1.3.1 Bagian 7/8: drag long-press dari dock
                    // memakai status + aksi yang sama dengan favorit.
                    onAppDragEvent = { app, event ->
                        handleDragEvent(
                            dragState,
                            viewModel,
                            context,
                            app,
                            event
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = 16.dp
                        )
                        .onGloballyPositioned { dockCoordinates = it }
                )
            }
            }
        }

        // Umpan balik kegagalan tambah widget dari menu long-press
        // (mis. tidak ada provider terpasang): WidgetArea punya
        // SnackbarHost sendiri, menu ini memakai yang ini.
        SnackbarHost(
            hostState = widgetSnackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // v1.3.1 Bagian 7/8: overlay mode drag (target Hapus/Info +
        // ghost) — dirender TERAKHIR di root Box supaya di atas grid,
        // kartu, widget, dan dock; hanya selama ada aplikasi yang
        // diseret.
        val dragApp = dragState.draggedApp
        if (dragApp != null) {
            AppDragDropOverlay(
                app = dragApp,
                dragPosition = dragState.dragPosition,
                hoveredTarget = dragState.hoveredTarget,
                onTargetBounds = dragState::onTargetBounds
            )
        }
    }

    // Satu menu konteks untuk seluruh Home (grid + dock), di-render
    // sekali di luar grid: sebelumnya satu DropdownMenu dibuat per item
    // grid dan per item dock. Menu dock menawarkan "Hapus dari dock",
    // menu grid menawarkan "Tambah ke dock"; bila aplikasi sudah di
    // dock, menu yang sama menampilkan aksi hapus.
    // v1.2.1 Bagian 3/4: menu dijangkarkan ke ikon yang ditekan
    // (favorit maupun dock) lewat titik tekan; jangkar dibersihkan
    // saat menu ditutup. v1.3.1 Bagian 3/8: titik tekan diteruskan
    // langsung sebagai pressPoint (Popup + position provider
    // eksplisit — tidak ada lagi offset DpOffset).
    val currentMenuApp = menuApp
    if (currentMenuApp != null) {
        val isDockApp = currentMenuApp in uiState.dockApps
        val isFavoriteApp = currentMenuApp in uiState.favoriteApps
        AppLongPressMenu(
            app = currentMenuApp,
            expanded = true,
            onDismiss = {
                menuApp = null
                menuAnchor = null
            },
            pressPoint = menuAnchor,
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

    // Menu long-press area kosong (v1.1.5 Bagian 3/3) + dialog yang
    // dibukanya. "Widget" memakai pemilih provider dalam aplikasi —
    // sejak v1.2.0 Bagian 3/6 ini satu-satunya jalur tambah widget.
    if (showEmptySpaceMenu) {
        HomeEmptySpaceMenu(
            onDismiss = { showEmptySpaceMenu = false },
            onPickWallpaper = {
                showEmptySpaceMenu = false
                showWallpaperPicker = true
            },
            onPickWidget = {
                showEmptySpaceMenu = false
                if (activity != null) {
                    widgetAddLauncher.addWidget(activity)
                } else {
                    showWidgetMessage("Tidak dapat membuka penambah widget")
                }
            },
            onOpenSettings = {
                showEmptySpaceMenu = false
                onOpenSettings()
            }
        )
    }

    if (showWallpaperPicker) {
        WallpaperPickerDialog(
            settingsViewModel = settingsViewModel,
            onDismiss = { showWallpaperPicker = false }
        )
    }

    val providersToShow = widgetPickerProviders
    if (providersToShow != null) {
        WidgetProviderPickerSheet(
            providers = providersToShow,
            onDismiss = { widgetPickerProviders = null },
            onSelect = { info ->
                widgetPickerProviders = null
                if (activity != null) {
                    widgetAddLauncher.addProvider(activity, info)
                } else {
                    showWidgetMessage("Tidak dapat membuka penambah widget")
                }
            }
        )
    }
}

@Composable
private fun DockBar(
    dockApps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo, Offset) -> Unit,
    onAppDragEvent: (AppInfo, AppDragEvent) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    SlauncherDock(modifier = modifier) {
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
                        onLongClick = { anchor -> onAppLongClick(app, anchor) },
                        // v1.3.1 Bagian 7/8: drag long-press dari dock.
                        onDragEvent = { event -> onAppDragEvent(app, event) },
                        showLabel = false
                    )
                }
            }
            // v1.3.0 Bagian 2/4: tombol buka drawer (Icons.Filled
            // .GridView, "Semua aplikasi") DIHAPUS dari dock atas
            // perintah user 2026-12-02 11:11 WIB — mengalahkan
            // mockup Volt yang menampilkan glyph grid di dock.
            // Dock kini hanya berisi aplikasi (masing-masing
            // weight 1f, tetap tersebar penuh); drawer dibuka
            // lewat gesture geser ke atas (HomeGestureScrollConnection
            // di atas, yang tetap memakai onOpenDrawer HomeScreen).
        }
    }
}

/**
 * Satu jalur penyelesaian drop (v1.3.1 Bagian 7/8) untuk favorit +
 * dock Home: [AppDragDropState.handleEvent] mengembalikan target
 * hanya bila drag dilepas di atasnya; aksi memakai jalur yang sama
 * dengan item popup (uninstall = ACTION_DELETE sistem dengan
 * konfirmasi sistem, info = halaman Settings aplikasi).
 */
private fun handleDragEvent(
    dragState: AppDragDropState,
    viewModel: HomeViewModel,
    context: Context,
    app: AppInfo,
    event: AppDragEvent
) {
    val dropped = dragState.handleEvent(app, event)
    when (dropped) {
        AppDropTarget.Uninstall -> viewModel.uninstall(context, app)
        AppDropTarget.AppInfo -> viewModel.openAppInfo(context, app)
        null -> {}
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
 * Meneruskan sapuan vertikal yang dimulai di atas kartu Device Status,
 * di atas area favorit kosong (v1.3.1 Bagian 1/8), atau di atas widget
 * (v1.3.1 Bagian 2/8) ke [HomeGestureScrollConnection] (v1.3.0 Bagian 3/4).
 *
 * Kartu BUKAN bagian dari grid, jadi drag yang dimulai di atasnya
 * tidak pernah sampai ke `.nestedScroll(...)` grid — sebelum bagian
 * ini sapuan buka drawer/search tidak bisa dimulai dari area kartu
 * (kartu hanya menelan tap/long-press/double-tap lewat
 * detectTapGestures-nya sendiri, drag vertikalnya tidak dipakai
 * siapa-siapa). Pengamat ini hanya MENGAMATI dan meneruskan tiap
 * delta vertikal sebagai sisa scroll Drag ke koneksi yang SAMA dengan
 * grid: ambang 72dp, penjaga satu-navigasi-per-gesture, dan arming
 * RecentsGestureTracker semuanya berlaku sama seperti sapuan dari
 * grid. Tap / long-press / double-tap di atas kartu tidak tersentuh:
 * detector itu hidup di pointerInput kartu sendiri dan batal begitu
 * jari bergerak; pengamat ini tidak mengonsumsi event apa pun (persis
 * pengamat pointer root), jadi tidak ada perebutan konsumsi.
 *
 * Fling saat jari terangkat diteruskan lewat [VelocityTracker] ke
 * `onPostFling` koneksi, supaya sapuan cepat dari atas kartu juga
 * membuka drawer/search seperti dari grid. `onGestureStart` /
 * `onGestureEnd` TIDAK dipanggil di sini — keduanya sudah dipanggil
 * pengamat pointer root untuk sentuhan yang sama (Press/Release
 * terlihat di seluruh Home), jadi pending + penjaga navigasi
 * di-reset di sana seperti biasa.
 */
private fun Modifier.forwardVerticalDragToNestedScroll(
    connection: HomeGestureScrollConnection
): Modifier = pointerInput(connection) {
    val velocityTracker = VelocityTracker()
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull() ?: continue
            when (event.type) {
                PointerEventType.Press -> {
                    velocityTracker.resetTracking()
                    velocityTracker.addPosition(
                        change.uptimeMillis,
                        change.position
                    )
                }
                PointerEventType.Move -> {
                    if (change.pressed && !connection.widgetGesturesSuspended) {
                        velocityTracker.addPosition(
                            change.uptimeMillis,
                            change.position
                        )
                        val deltaY = change.position.y - change.previousPosition.y
                        if (deltaY != 0f) {
                            connection.onPostScroll(
                                Offset.Zero,
                                Offset(0f, deltaY),
                                NestedScrollSource.Drag
                            )
                        }
                    }
                }
                PointerEventType.Release -> {
                    if (event.changes.none { it.pressed }) {
                        // v1.4.1 Bagian 3/4: fling di akhir seret
                        // widget juga ditahan (lihat
                        // widgetGesturesSuspended di bawah) — tanpa
                        // penjaga ini, lepas setelah seret widget
                        // bisa membuka drawer/search dari kecepatan
                        // jarinya. Reset tracker tetap jalan supaya
                        // kecepatan seret tidak bocor ke gesture
                        // berikutnya.
                        if (!connection.widgetGesturesSuspended) {
                            val velocityY = velocityTracker.calculateVelocity().y
                            if (velocityY != 0f) {
                                // handleFling (bukan onPostFling): isi
                                // yang sama, tapi BUKAN suspend — di dalam
                                // awaitPointerEventScope hanya boleh
                                // memanggil suspend milik receiver-nya
                                // (RestrictsSuspension), jadi onPostFling
                                // yang suspend tidak bisa dipanggil
                                // langsung dari sini (dan PointerInputScope
                                // bukan CoroutineScope, jadi tidak ada
                                // launch). Lihat HomeGestureScrollConnection.
                                connection.handleFling(Velocity(0f, velocityY))
                            }
                        }
                        velocityTracker.resetTracking()
                    }
                }
                else -> {}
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

    /**
     * v1.4.1 Bagian 3/4: ditahan (true) selama widget di-seret
     * (resize handle / pindah posisi) — forwarder sapuan widget di
     * atas tidak meneruskan drag itu ke koneksi, supaya seret widget
     * tidak membuka drawer/search di tengah jalan. Ditulis dari
     * WidgetArea lewat onWidgetGestureActive; @Volatile karena
     * ditulis dari callback gesture dan dibaca pengamat pointer.
     * Hanya seret yang ditahan: mode edit yang sedang terbuka
     * tanpa seret tidak menahan apa pun, jadi sapuan dari widget
     * tetap membuka drawer/search seperti biasa.
     */
    @Volatile
    var widgetGesturesSuspended: Boolean = false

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
        handleFling(available)
        return Velocity.Zero
    }

    /**
     * Inti penanganan fling (satu sumber kebenaran untuk [onPostFling]
     * grid dan sapuan dari atas kartu Device Status — lihat
     * forwardVerticalDragToNestedScroll). Sengaja BUKAN suspend:
     * [onPostFling] memanggilnya, dan pengamat kartu memanggilnya
     * langsung dari dalam `awaitPointerEventScope` — blok itu
     * membatasi pemanggilan suspend (RestrictsSuspension) hanya ke
     * anggota receiver-nya, jadi `onPostFling` yang suspend tidak
     * bisa dipanggil dari sana (dan `PointerInputScope` bukan
     * `CoroutineScope`, jadi tidak ada `launch` — temuan Bagian 3/4,
     * CI run 46813222898 + 46814599890). Isinya tidak menunda apa
     * pun, jadi versi non-suspend ini aman.
     */
    fun handleFling(available: Velocity) {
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
    }
}

private val SWIPE_THRESHOLD_DP = 72.dp
private val RECENTS_ARM_DISTANCE_DP = 48.dp
private const val FLING_VELOCITY_THRESHOLD = 1000f
