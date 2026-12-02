package com.arbdevai.slauncher.feature.widgets

import android.app.Application
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Entry point Hilt untuk mengambil [WidgetHostManager] dan
 * [WidgetPlacementStore] dari composable, mengikuti pola
 * entry point ikon yang dipakai AppIcon.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetHostEntryPoint {

    fun widgetHostManager(): WidgetHostManager

    fun placementStore(): WidgetPlacementStore
}

/** Lime house style arbdevai — bingkai mode edit + indikator drop. */
private val VoltLime = Color(0xFFC6F135)

/**
 * Ambang gerak long-press -> mode drag pindah posisi (v1.4.1
 * Bagian 3/4): 72dp, sama dengan ambang sapuan drawer
 * (DRAWER_CLOSE_SWIPE_DP), Home (SWIPE_THRESHOLD_DP), dan drag
 * long-press ikon aplikasi (AppGridItem) — ambang "gesture
 * disengaja" di codebase ini.
 */
private val WIDGET_DRAG_START_THRESHOLD_DP = 72.dp

/**
 * Area widget di Home screen: daftar widget yang dipasang.
 *
 * v1.2.0 Bagian 3/6: tombol "+ Tambah widget" raksasa DIHAPUS total —
 * tambah widget HANYA lewat menu long-press area kosong Home
 * (Home > Opsi Home > Widget), yang memakai `WidgetAddLauncher` +
 * `WidgetProviderPickerSheet` yang sama dari HomeScreen. Logika
 * tambah widget TIDAK lagi ada di file ini; yang tersisa di sini
 * hanya menampilkan widget yang sudah dipasang (placements,
 * AppWidgetHost, resize, hapus widget).
 *
 * v1.4.1 Bagian 3/4 — resize bebas + pindah pakai drag:
 * - Menu tiap widget (long-press pada widget, atau tombol titik tiga
 *   di pojok kanan atas widget) berisi "Ubah ukuran" (masuk mode
 *   edit), pintasan preset Kecil/Sedang/Besar, dan Hapus widget.
 *   Menu dijangkarkan ke kotak kecil tombol titik tiga (bukan ke
 *   seluruh wadah widget), jadi membuka di dekat pojok kanan atas
 *   widget — sebelumnya `DropdownMenu` tanpa induk kecil menjangkar
 *   ke sudut kiri-atas wadah widget dan menutupi Favorit di bawah.
 * - Mode edit: bingkai lime + tombol "Selesai" (kiri atas) + chip
 *   ukuran "CxR" + handle seret di pojok kanan bawah. Seret handle
 *   mengubah spanX/spanY dalam satuan sel grid (4 kolom) dengan
 *   live preview wadah; saat dilepas, placement disimpan dan ukuran
 *   diteruskan ke provider lewat `updateAppWidgetOptions`. Ukuran
 *   di-clamp ke minimum provider (rumus sel standar Android dari
 *   minWidth/minHeight) dan spanY maks 6 (480dp). Isi widget baru
 *   menyesuaikan saat dilepas, bukan selama diseret.
 * - Pindah posisi: tekan lama widget lalu seret >= 72dp — widget
 *   mengikuti jari (translasi vertikal), garis lime menandai slot
 *   tujuan; lepas untuk menyimpan urutan baru (`position` ditulis
 *   ulang). Tekan lama lalu lepas tanpa melewati ambang tetap
 *   membuka menu seperti sebelumnya (menu tampil saat jari
 *   diangkat, pola yang sama dengan AppGridItem v1.3.1 Bagian 7/8).
 *   Sapuan biasa tanpa long-press TETAP membuka drawer/search
 *   (diteruskan forwarder HomeScreen); selama widget di-seret,
 *   forwarder itu ditahan lewat [onWidgetGestureActive] supaya
 *   seret tidak membuka drawer/search di tengah jalan.
 * - Widget yang sudah tersimpan (spanY 1/2/4 dari preset lama)
 *   tetap tampil dengan ukuran lamanya — `heightDpForSpanY`
 *   cocok dengan preset lama, tidak ada migrasi paksa.
 * - Daftar dirender sebagai Column vertikal (bukan Box yang
 *   menumpuk semua item di posisi yang sama — dengan 2+ widget
 *   terpasang, Box lama menumpuknya saling menutupi; pindah
 *   posisi tidak ada artinya di layout yang menumpuk).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WidgetArea(
    modifier: Modifier = Modifier,
    onWidgetGestureActive: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val (manager, store) = remember(context.applicationContext) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext as Application,
            WidgetHostEntryPoint::class.java
        )
        entryPoint.widgetHostManager() to entryPoint.placementStore()
    }
    val placements by store.placements.collectAsStateWithLifecycle(initialValue = emptyList())
    val snackbarHostState = remember { SnackbarHostState() }
    val density = LocalDensity.current

    // v1.2.0 Bagian 5/6 (rapian catatan Bagian 3/6): belum ada widget
    // terpasang -> jangan render apa-apa. Sebelumnya Box kosong +
    // padding 12dp vertikal dari HomeScreen menyisakan ~24dp ruang
    // kosong di Home. Begitu widget pertama ditambah, placements
    // tidak kosong dan area dirender normal; startListening hanya
    // berjalan bila ada widget yang perlu didengarkan.
    if (placements.isEmpty()) return

    val sortedPlacements = placements.sortedBy { it.position }
    // Widget yang sedang di mode edit (satu dalam satu waktu; null
    // = tidak ada). Disimpan di sini (bukan di tiap item) supaya
    // masuk mode edit di satu widget menutup mode edit widget lain.
    var editingWidgetId by remember { mutableStateOf<Int?>(null) }
    // Drag pindah posisi yang sedang berjalan (v1.4.1 Bagian 3/4).
    var draggingWidgetId by remember { mutableStateOf<Int?>(null) }
    var dragOffsetYDp by remember { mutableStateOf(0f) }
    var dropIndex by remember { mutableStateOf(0) }
    var resizingWidgetId by remember { mutableStateOf<Int?>(null) }
    // Commit pindah posisi ditunda ke LaunchedEffect: callback
    // pengamat pointer (di dalam awaitPointerEventScope) hanya
    // boleh menulis snapshot state, bukan meluncurkan korutin.
    var pendingReorderCommit by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    // Mode edit menunjuk widget yang sudah dihapus (mis. lewat menu
    // Hapus di widget lain): bersihkan supaya tidak menunjuk id
    // yang tidak ada lagi.
    LaunchedEffect(placements) {
        val editing = editingWidgetId
        if (editing != null && placements.none { it.appWidgetId == editing }) {
            editingWidgetId = null
        }
    }
    LaunchedEffect(pendingReorderCommit) {
        val commit = pendingReorderCommit ?: return@LaunchedEffect
        pendingReorderCommit = null
        store.movePlacement(commit.first, commit.second)
        AppLogger.log("widget", "widget dipindah")
    }

    DisposableEffect(manager) {
        manager.startListening()
        onDispose { manager.stopListening() }
    }

    // Selama ada widget yang di-seret (resize atau pindah), forwarder
    // sapuan widget di HomeScreen ditahan (lihat HomeScreen):
    // seret vertikal tidak boleh membuka drawer/search.
    val isAnyDragActive = draggingWidgetId != null || resizingWidgetId != null
    LaunchedEffect(isAnyDragActive) {
        onWidgetGestureActive(isAnyDragActive)
    }
    DisposableEffect(Unit) {
        onDispose { onWidgetGestureActive(false) }
    }

    // Posisi garis indikator drop (dp dari atas area): jumlah tinggi
    // widget yang tersusun sebelum slot tujuan (tanpa widget yang
    // di-seret). Null bila tidak ada drag pindah posisi.
    val indicatorYDp: Float? = if (draggingWidgetId != null) {
        var y = 0f
        var counted = 0
        for (placement in sortedPlacements) {
            if (counted >= dropIndex) break
            if (placement.appWidgetId == draggingWidgetId) continue
            y += heightDpForSpanY(placement.spanY)
            counted++
        }
        y
    } else {
        null
    }
    val indicatorYPx = indicatorYDp?.let { with(density) { it.dp.toPx() } }
    val dragOffsetYPx = with(density) { dragOffsetYDp.dp.toPx() }
    val totalHeightDp =
        sortedPlacements.sumOf { heightDpForSpanY(it.spanY) }.toFloat()

    Box(modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth()) {
            for (placement in sortedPlacements) {
                WidgetHostItem(
                    placement = placement,
                    manager = manager,
                    store = store,
                    isEditing = editingWidgetId == placement.appWidgetId,
                    isDragging = draggingWidgetId == placement.appWidgetId,
                    dragOffsetYPx = dragOffsetYPx,
                    onEnterEdit = { editingWidgetId = placement.appWidgetId },
                    onExitEdit = {
                        if (editingWidgetId == placement.appWidgetId) {
                            editingWidgetId = null
                        }
                    },
                    onReorderStart = {
                        editingWidgetId = null
                        draggingWidgetId = placement.appWidgetId
                        dragOffsetYDp = 0f
                        dropIndex = sortedPlacements.indexOfFirst { item ->
                            item.appWidgetId == placement.appWidgetId
                        }.coerceAtLeast(0)
                    },
                    onReorderMove = { deltaYPx ->
                        val deltaDp = with(density) { deltaYPx.toDp() }.value
                        val draggedId = draggingWidgetId ?: return@WidgetHostItem
                        val fromIndex = sortedPlacements.indexOfFirst { item ->
                            item.appWidgetId == draggedId
                        }
                        if (fromIndex == -1) return@WidgetHostItem
                        var draggedTop = 0f
                        for (i in 0 until fromIndex) {
                            draggedTop += heightDpForSpanY(sortedPlacements[i].spanY)
                        }
                        val draggedHeight =
                            heightDpForSpanY(sortedPlacements[fromIndex].spanY).toFloat()
                        // Jaga pusat widget yang di-seret tetap di
                        // dalam area supaya slot tujuan selalu valid.
                        val newOffset = (dragOffsetYDp + deltaDp).coerceIn(
                            -(draggedTop + draggedHeight / 2f),
                            totalHeightDp - (draggedTop + draggedHeight / 2f)
                        )
                        dragOffsetYDp = newOffset
                        dropIndex = computeDropIndex(
                            placements = sortedPlacements,
                            draggingWidgetId = draggedId,
                            dragOffsetDp = newOffset
                        )
                    },
                    onReorderEnd = { commit ->
                        val draggedId = draggingWidgetId
                        val target = dropIndex
                        val from = sortedPlacements.indexOfFirst { item ->
                            item.appWidgetId == draggedId
                        }
                        draggingWidgetId = null
                        dragOffsetYDp = 0f
                        if (commit && draggedId != null && from != -1 && target != from) {
                            pendingReorderCommit = draggedId to target
                        }
                    },
                    onResizeDragActiveChange = { active ->
                        resizingWidgetId =
                            if (active) placement.appWidgetId else null
                    }
                )
            }
        }
        // Garis indikator drop: overlay di luar Column supaya tidak
        // menggeser layout item di bawahnya saat tampil.
        if (indicatorYPx != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(4.dp)
                    .graphicsLayer { translationY = indicatorYPx }
                    .background(VoltLime)
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * Slot tujuan pindah posisi (indeks dalam daftar TANPA widget yang
 * di-seret): jumlah widget tersusun yang pusatnya berada di atas
 * pusat widget yang di-seret. Pusat dihitung dari posisi awal
 * (tanpa indikator) + offset seret, semua dalam dp.
 */
private fun computeDropIndex(
    placements: List<WidgetPlacement>,
    draggingWidgetId: Int,
    dragOffsetDp: Float
): Int {
    val fromIndex = placements.indexOfFirst { it.appWidgetId == draggingWidgetId }
    if (fromIndex == -1) return 0
    var draggedTop = 0f
    for (i in 0 until fromIndex) {
        draggedTop += heightDpForSpanY(placements[i].spanY)
    }
    val draggedHeight = heightDpForSpanY(placements[fromIndex].spanY).toFloat()
    val draggedCenter = draggedTop + dragOffsetDp + draggedHeight / 2f
    var top = 0f
    var target = 0
    for (i in placements.indices) {
        if (i == fromIndex) continue
        val height = heightDpForSpanY(placements[i].spanY).toFloat()
        if (draggedCenter > top + height / 2f) target++
        top += height
    }
    return target
}

/**
 * Status arm/drag satu widget (v1.4.1 Bagian 3/4, pola yang sama
 * dengan `DragArmState` AppGridItem v1.3.1 Bagian 7/8): [armed]
 * diisi saat long-press terpicu dan dibersihkan saat gesture
 * berakhir; [dragging] true setelah jari melewati ambang drag;
 * [resizeDragging] true selama handle resize di-seret (pengamat
 * pointer tidak boleh memulai drag pindah dari gerakan itu).
 * Holder biasa (bukan snapshot state) — dibaca/ditulis langsung
 * oleh korutin pengamat dan callback, keduanya di main thread;
 * tidak ada komposisi yang mengobservasinya.
 */
private class WidgetItemGestureState {
    var armed: Boolean = false
    var dragging: Boolean = false
    var resizeDragging: Boolean = false
}

/**
 * Status seret resize satu widget: span awal saat seret dimulai +
 * akumulasi gerak jari (px). Holder biasa, main thread saja —
 * yang menggerakkan komposisi adalah [previewSpans] di item.
 */
private class ResizeDragState {
    var startSpanX: Int = WIDGET_GRID_COLUMNS
    var startSpanY: Int = 2
    var accDxPx: Float = 0f
    var accDyPx: Float = 0f
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WidgetHostItem(
    placement: WidgetPlacement,
    manager: WidgetHostManager,
    store: WidgetPlacementStore,
    isEditing: Boolean,
    isDragging: Boolean,
    dragOffsetYPx: Float,
    onEnterEdit: () -> Unit,
    onExitEdit: () -> Unit,
    onReorderStart: () -> Unit,
    onReorderMove: (Float) -> Unit,
    onReorderEnd: (Boolean) -> Unit,
    onResizeDragActiveChange: (Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val hostView = remember(placement.appWidgetId) {
        try {
            manager.createHostView(placement.appWidgetId)
        } catch (e: IllegalStateException) {
            null
        }
    }
    if (hostView == null) {
        // Placement yatim (provider sudah dihapus dari HP): bersihkan
        // supaya tidak menumpuk selamanya sebagai baris kosong di Home.
        LaunchedEffect(placement.appWidgetId) {
            manager.deleteAppWidgetId(placement.appWidgetId)
            store.removePlacement(placement.appWidgetId)
            AppLogger.log("widget", "widget usang dihapus dari Home")
        }
        return
    }
    var menuExpanded by remember { mutableStateOf(false) }
    var itemCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val gestureState = remember { WidgetItemGestureState() }
    val resizeState = remember { ResizeDragState() }
    val dragThresholdPx = with(density) { WIDGET_DRAG_START_THRESHOLD_DP.toPx() }
    // Ambang waktu long-press (ms, Long — dibandingkan dengan
    // PointerInputChange.uptimeMillis yang Long; Long >= Int TIDAK
    // bisa dikompilasi, jadi dikonversi di sini) dan touch slop
    // (px, Float — dibandingkan dengan jarak gerak yang Float).
    // PointerEvent TIDAK punya uptimeMillis (CI run 46873880504) —
    // yang ada hanya PointerInputChange.uptimeMillis.
    val longPressTimeoutMs =
        remember { android.view.ViewConfiguration.getLongPressTimeout().toLong() }
    val touchSlopPx =
        remember { android.view.ViewConfiguration.getTouchSlop().toFloat() }

    // Span minimum dari provider (dp -> sel, rumus standar Android
    // yang sama dengan WidgetPickerSheet.cellsLabel): widget tidak
    // boleh mengecil di bawah minimum provider-nya.
    val (minSpanX, minSpanY) = remember(placement.appWidgetId) {
        val info = manager.getAppWidgetInfo(placement.appWidgetId)
        val minX = if (info != null) {
            ((info.minWidth + 30) / 70).coerceAtLeast(1)
        } else {
            1
        }
        val minY = if (info != null) {
            ((info.minHeight + 30) / 70).coerceAtLeast(1)
        } else {
            1
        }
        minX.coerceAtMost(WIDGET_GRID_COLUMNS) to
            minY.coerceAtMost(WIDGET_MAX_SPAN_Y)
    }

    // Ukuran kerja: preview selama seret resize, kalau tidak ukuran
    // tersimpan. Preview dipertahankan sampai placement tersimpan
    // menyusul (efek di bawah), supaya wadah tidak melompat kembali
    // ke ukuran lama selama DataStore belum meng-emit.
    var previewSpans by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val effectiveSpanX = previewSpans?.first ?: placement.spanX
    val effectiveSpanY = previewSpans?.second ?: placement.spanY
    LaunchedEffect(placement) {
        val preview = previewSpans
        if (preview != null && preview.first == placement.spanX &&
            preview.second == placement.spanY
        ) {
            previewSpans = null
        }
    }
    // Commit resize ditunda ke LaunchedEffect: callback seret handle
    // (di dalam pointerInput) hanya boleh menulis snapshot state,
    // bukan memanggil fungsi suspend / meluncurkan korutin. Efeknya
    // didefinisikan di dalam konten BoxWithConstraints di bawah,
    // tempat lebar sel grid (cellWidthDp) tersedia.
    var pendingResizeCommit by remember { mutableStateOf<WidgetPlacement?>(null) }

    // Callback terbaru untuk korutin pengamat (pointerInput keyed
    // pada ambang — tidak restart saat callback berubah).
    val latestOnReorderStart by rememberUpdatedState(onReorderStart)
    val latestOnReorderMove by rememberUpdatedState(onReorderMove)
    val latestOnReorderEnd by rememberUpdatedState(onReorderEnd)
    val latestOnResizeDragActiveChange by
        rememberUpdatedState(onResizeDragActiveChange)

    BoxWithConstraints(
        modifier = Modifier
            // Lebar wadah = spanX / 4 kolom grid; tinggi dari spanY
            // lewat heightDpForSpanY (cocok dengan preset lama).
            .fillMaxWidth(effectiveSpanX / WIDGET_GRID_COLUMNS.toFloat())
            .height(heightDpForSpanY(effectiveSpanY).dp)
            .onGloballyPositioned { itemCoordinates = it }
            // Pengamat pointer pasif (pass Initial, pola AppGridItem):
            // melihat semua sentuhan SEBELUM AppWidgetHostView
            // menelannya, jadi long-press + seret tetap terdeteksi
            // walau sentuhan itu tidak pernah sampai ke
            // combinedClickable. Tidak mengonsumsi apa pun kecuali
            // selama drag pindah posisi berjalan.
            .pointerInput(dragThresholdPx) {
                awaitPointerEventScope {
                    var downId: PointerId? = null
                    var downRoot = Offset.Zero
                    var downTimeMs = 0L
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        when (event.type) {
                            PointerEventType.Press -> {
                                // Sentuhan baru: reset status arm/drag
                                // gesture sebelumnya; catat pointer
                                // yang ditekan (abaikan jari kedua).
                                // changedToDown() TIDAK ADA di
                                // PointerInputChange (Compose BOM
                                // 2025.09.00 — CI run 46834732290):
                                // tekan baru = pressed true +
                                // previousPressed false.
                                gestureState.armed = false
                                gestureState.dragging = false
                                val down = event.changes.firstOrNull {
                                    it.pressed && !it.previousPressed
                                }
                                if (down != null) {
                                    downId = down.id
                                    downRoot = itemCoordinates
                                        ?.localToRoot(down.position)
                                        ?: Offset.Zero
                                    downTimeMs = down.uptimeMillis
                                }
                            }
                            PointerEventType.Move -> {
                                val change = event.changes.firstOrNull {
                                    it.id == downId && it.pressed
                                }
                                if (change != null) {
                                    val rootPos = itemCoordinates
                                        ?.localToRoot(change.position)
                                        ?: Offset.Zero
                                    if (!gestureState.armed &&
                                        !gestureState.dragging &&
                                        !gestureState.resizeDragging
                                    ) {
                                        // Mempersenjatai dari pengamat
                                        // sendiri (bukan hanya dari
                                        // combinedClickable — sentuhan
                                        // di atas AppWidgetHostView
                                        // tidak selalu sampai ke
                                        // sana): jari diam dalam
                                        // touch slop selama ambang
                                        // long-press = long-press.
                                        val heldMs = change.uptimeMillis - downTimeMs
                                        val moved =
                                            (rootPos - downRoot).getDistance()
                                        if (heldMs >= longPressTimeoutMs &&
                                            moved < touchSlopPx
                                        ) {
                                            gestureState.armed = true
                                        }
                                    } else if (gestureState.armed &&
                                        !gestureState.dragging
                                    ) {
                                        // Long-press sudah terpicu
                                        // (arm), jari mulai bergerak:
                                        // lewati ambang -> mode drag
                                        // pindah posisi.
                                        if ((rootPos - downRoot)
                                                .getDistance() >= dragThresholdPx
                                        ) {
                                            gestureState.dragging = true
                                            latestOnReorderStart()
                                        }
                                    } else if (gestureState.dragging) {
                                        // Selama drag pindah, gerakan
                                        // dikonsumsi di sini (pass
                                        // Initial, sebelum forwarder
                                        // sapuan widget di pass Main)
                                        // supaya widget lain / grid
                                        // tidak ikut bereaksi; angka
                                        // mentahnya diteruskan ke
                                        // WidgetArea sebagai delta Y.
                                        change.consume()
                                        val deltaY = change.position.y -
                                            change.previousPosition.y
                                        latestOnReorderMove(deltaY)
                                    }
                                }
                            }
                            PointerEventType.Release -> {
                                if (event.changes.none { it.pressed }) {
                                    // Semua jari terangkat: akhiri
                                    // gesture ini. PointerEventType.
                                    // Cancel TIDAK ADA di Compose BOM
                                    // 2025.09.00 (CI run 46834732290)
                                    // — batal sistem tiba sebagai
                                    // Release dengan change yang
                                    // dikonsumsi detector lain, jadi
                                    // itu yang dipakai membedakan
                                    // lepas vs batal (tidak ada popup,
                                    // tidak ada commit pindah).
                                    val upChange = event.changes
                                        .firstOrNull { it.id == downId }
                                    val wasCancelled =
                                        upChange?.isConsumed == true
                                    val wasDragging = gestureState.dragging
                                    val wasArmed = gestureState.armed
                                    gestureState.armed = false
                                    gestureState.dragging = false
                                    downId = null
                                    if (wasDragging) {
                                        latestOnReorderEnd(!wasCancelled)
                                    } else if (wasArmed && !wasCancelled) {
                                        // Long-press lalu lepas tanpa
                                        // bergerak: menu tampil saat
                                        // jari diangkat (bukan saat
                                        // ditekan — keputusan
                                        // popup-vs-drag baru bisa
                                        // dibuat saat lepas).
                                        menuExpanded = true
                                    }
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = {},
                // Long-press lewat combinedClickable hanya
                // mempersenjatai; keputusan menu-vs-drag dibuat
                // pengamat pointer di atas saat jari terangkat
                // atau bergerak (pola AppGridItem v1.3.1 Bagian
                // 7/8). Pengamat juga mempersenjatai sendiri,
                // jadi menu tetap terbuka walau long-press ini
                // tidak sampai (AppWidgetHostView menelan
                // sentuhan).
                onLongClick = { gestureState.armed = true }
            )
            .graphicsLayer {
                translationY = if (isDragging) dragOffsetYPx else 0f
            }
            .zIndex(if (isDragging) 1f else 0f)
            .then(
                if (isEditing || isDragging) {
                    Modifier.border(2.dp, VoltLime)
                } else {
                    Modifier
                }
            )
    ) {
        // Lebar satu sel grid (dp): lebar area penuh / 4 kolom.
        val cellWidthDp = maxWidth.value / WIDGET_GRID_COLUMNS
        // Commit resize (lihat catatan di deklarasi state di atas):
        // lebar wadah untuk provider = cellWidthDp * spanX, supaya
        // provider menerima lebar yang sama dengan wadah tampil.
        LaunchedEffect(pendingResizeCommit) {
            val commit = pendingResizeCommit ?: return@LaunchedEffect
            pendingResizeCommit = null
            val widthDp = (cellWidthDp * commit.spanX).roundToInt()
            val heightDp = heightDpForSpanY(commit.spanY)
            manager.updateWidgetSize(
                commit.appWidgetId,
                widthDp,
                heightDp,
                widthDp,
                heightDp
            )
            store.updatePlacement(commit)
            AppLogger.log("widget", "ukuran widget diubah")
        }
        AndroidView(
            factory = { hostView },
            modifier = Modifier.fillMaxSize()
        )
        // Tombol titik tiga + menu dijangkarkan ke kotak kecil ini
        // (pojok kanan atas widget), BUKAN ke seluruh wadah:
        // DropdownMenu menjangkar ke sudut kiri-atas induknya,
        // jadi menu kini membuka di dekat pojok kanan atas widget
        // dan tidak lagi menutupi Favorit di bawah widget.
        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            IconButton(
                onClick = { menuExpanded = true }
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Opsi widget"
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                if (!isEditing) {
                    DropdownMenuItem(
                        text = { Text("Ubah ukuran") },
                        onClick = {
                            menuExpanded = false
                            onEnterEdit()
                        }
                    )
                }
                for (sizeOption in WidgetSize.entries) {
                    DropdownMenuItem(
                        text = { Text(sizeOption.label) },
                        onClick = {
                            menuExpanded = false
                            manager.updateWidgetSize(
                                placement.appWidgetId,
                                180,
                                sizeOption.heightDp,
                                320,
                                sizeOption.heightDp
                            )
                            scope.launch {
                                store.updatePlacement(
                                    placement.copy(spanY = sizeOption.spanY)
                                )
                                AppLogger.log("widget", "ukuran widget diubah")
                            }
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Hapus widget") },
                    onClick = {
                        menuExpanded = false
                        manager.deleteAppWidgetId(placement.appWidgetId)
                        scope.launch {
                            store.removePlacement(placement.appWidgetId)
                            AppLogger.log("widget", "widget dihapus")
                        }
                    }
                )
            }
        }
        if (isEditing) {
            // Tombol keluar mode edit (kiri atas).
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .background(VoltLime, RoundedCornerShape(8.dp))
                    .clickable { onExitEdit() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Selesai",
                    color = Color.Black,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            // Chip ukuran saat ini (tengah atas): umpan balik sel
            // grid saat handle di-seret.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .background(Color(0xFF1E1E1E), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "$effectiveSpanX x $effectiveSpanY",
                    color = VoltLime,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            // Handle resize bebas (pojok kanan bawah): seret untuk
            // mengubah spanX/spanY dengan live preview wadah.
            // Hanya ada di mode edit, jadi seret biasa (tanpa
            // long-press) cukup — tidak berebut dengan detector
            // long-press wadah.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(48.dp)
                    .background(VoltLime, RoundedCornerShape(topStart = 12.dp))
                    .pointerInput(placement.appWidgetId, cellWidthDp) {
                        detectDragGestures(
                            onDragStart = {
                                gestureState.resizeDragging = true
                                resizeState.startSpanX = effectiveSpanX
                                resizeState.startSpanY = effectiveSpanY
                                resizeState.accDxPx = 0f
                                resizeState.accDyPx = 0f
                                latestOnResizeDragActiveChange(true)
                            },
                            onDrag = { _, dragAmount ->
                                resizeState.accDxPx += dragAmount.x
                                resizeState.accDyPx += dragAmount.y
                                previewSpans = computeResizePreview(
                                    cellWidthDp = cellWidthDp,
                                    startSpanX = resizeState.startSpanX,
                                    startSpanY = resizeState.startSpanY,
                                    accDxPx = resizeState.accDxPx,
                                    accDyPx = resizeState.accDyPx,
                                    minSpanX = minSpanX,
                                    minSpanY = minSpanY,
                                    density = density
                                )
                            },
                            onDragEnd = {
                                gestureState.resizeDragging = false
                                latestOnResizeDragActiveChange(false)
                                val preview = previewSpans
                                if (preview != null &&
                                    (preview.first != placement.spanX ||
                                        preview.second != placement.spanY)
                                ) {
                                    pendingResizeCommit = placement.copy(
                                        spanX = preview.first,
                                        spanY = preview.second
                                    )
                                }
                            },
                            onDragCancel = {
                                gestureState.resizeDragging = false
                                latestOnResizeDragActiveChange(false)
                                previewSpans = null
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                // Grip: tiga garis diagonal di sudut (digambar
                // langsung, tanpa dependensi ikon).
                Canvas(modifier = Modifier.size(24.dp)) {
                    val w = size.width
                    val h = size.height
                    drawLine(
                        color = Color.Black,
                        start = Offset(w * 0.30f, h * 0.95f),
                        end = Offset(w * 0.95f, h * 0.30f),
                        strokeWidth = 4f
                    )
                    drawLine(
                        color = Color.Black,
                        start = Offset(w * 0.55f, h * 0.95f),
                        end = Offset(w * 0.95f, h * 0.55f),
                        strokeWidth = 4f
                    )
                    drawLine(
                        color = Color.Black,
                        start = Offset(w * 0.80f, h * 0.95f),
                        end = Offset(w * 0.95f, h * 0.80f),
                        strokeWidth = 4f
                    )
                }
            }
        }
    }
}

/**
 * Span hasil seret handle resize dari akumulasi gerak jari (px):
 * spanX = pembulatan lebar target ke sel terdekat (lebar awal +
 * dx, dibagi lebar sel); spanY = span yang tingginya paling dekat
 * dengan tinggi target (tinggi awal + dy, lewat
 * [heightDpForSpanY]). Keduanya di-clamp ke minimum provider dan
 * ke batas grid (spanX <= 4, spanY <= [WIDGET_MAX_SPAN_Y]).
 */
private fun computeResizePreview(
    cellWidthDp: Float,
    startSpanX: Int,
    startSpanY: Int,
    accDxPx: Float,
    accDyPx: Float,
    minSpanX: Int,
    minSpanY: Int,
    density: androidx.compose.ui.unit.Density
): Pair<Int, Int> {
    val startWidthDp = cellWidthDp * startSpanX
    val startHeightDp = heightDpForSpanY(startSpanY).toFloat()
    val dxDp = with(density) { accDxPx.toDp() }.value
    val dyDp = with(density) { accDyPx.toDp() }.value
    val newSpanX = ((startWidthDp + dxDp) / cellWidthDp)
        .roundToInt()
        .coerceIn(minSpanX, WIDGET_GRID_COLUMNS)
    val targetHeightDp = startHeightDp + dyDp
    var bestSpanY = minSpanY
    var bestDiff = Float.MAX_VALUE
    for (spanY in minSpanY..WIDGET_MAX_SPAN_Y) {
        val diff = abs(heightDpForSpanY(spanY) - targetHeightDp)
        if (diff < bestDiff) {
            bestDiff = diff
            bestSpanY = spanY
        }
    }
    return newSpanX to bestSpanY
}
