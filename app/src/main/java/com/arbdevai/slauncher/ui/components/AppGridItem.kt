package com.arbdevai.slauncher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arbdevai.slauncher.core.touch.TouchLogger
import com.arbdevai.slauncher.data.model.AppInfo

/**
 * Satu item aplikasi di grid home: ikon polos 56dp + label.
 * Klik meluncurkan aplikasi, long-press membuka menu konteks.
 *
 * v1.2.1 Bagian 3/4: [onLongClick] menerima posisi tekan dalam
 * koordinat window (px) supaya menu long-press bisa dijangkarkan ke
 * ikon yang ditekan. `combinedClickable.onLongClick` tidak membawa
 * posisi, jadi pengamat pointer pasif (pass Initial, tanpa mengonsumsi
 * apa pun — scroll grid dan `combinedClickable` tetap menerima event
 * yang sama) mencatat posisi down terakhir dalam koordinat lokal
 * item; saat long-press terpicu, posisi itu diubah ke koordinat window
 * lewat [LayoutCoordinates] item. Bila koordinat belum tercatat
 * v1.3.1 Bagian 4/8: umpan balik tekan — ikon + label mengecil
 * ke 0.92 selagi ditekan (tween ~100ms, kembali ke 1.0 saat
 * dilepas) lewat `graphicsLayer`. Ripple default `combinedClickable`
 * dipertahankan. Sebelumnya satu-satunya umpan balik adalah ripple
 * yang nyaris tak terlihat di latar gelap, jadi tap terasa tanpa
 * respons. Item ini dipakai Home (favorit/dock) dan drawer bersama
 * — satu perubahan, dua tempat terasa.
 *
 * v1.3.1 Bagian 7/8: long-press + seret ke atas memunculkan target
 * drop Hapus + Info (lihat [AppDragDropState]). `combinedClickable`
 * SENGAJA dipertahankan apa adanya (tap, long-press, umpan balik
 * tekan, interaksi scroll grid tidak berubah) — yang berubah hanya
 * NASIB long-press bila [onDragEvent] diisi (drawer + Home):
 * long-press tidak lagi langsung memanggil [onLongClick], melainkan
 * "mempersenjatai" item; pengamat pointer lalu memutuskan saat jari
 * terangkat atau bergerak (lihat [DragArmState]):
 * - gerak jari >= [DRAG_START_THRESHOLD_DP] (72dp) setelah long-press
 *   -> mode drag: [AppDragEvent.DragStarted]/[AppDragEvent.DragMoved]/
 *   [AppDragEvent.DragEnded]/[AppDragEvent.DragCancelled]; popup
 *   tidak pernah tampil; saat drag, gerakan dikonsumsi pengamat
 *   (pass Initial) supaya grid tidak ikut bergeser.
 * - lepas TANPA melewati ambang -> [onLongClick] dipanggil saat jari
 *   diangkat (popup tampil saat lepas, bukan saat ditekan — lihat
 *   STATE.md Bagian 7/8; keputusan popup-vs-drag baru bisa dibuat
 *   saat lepas, jadi popup tidak bisa tampil lebih dulu tanpa
 *   berkedip saat drag dimulai).
 * Bila [onDragEvent] null (FolderSheet — drag tidak berlaku di dalam
 * sheet), long-press langsung memanggil [onLongClick] seperti
 * sebelumnya, tanpa perubahan perilaku apa pun.
 *
 * Ambang 72dp = ambang sapuan yang sudah dipakai drawer
 * (DRAWER_CLOSE_SWIPE_DP) dan Home (SWIPE_THRESHOLD_DP): ambang
 * "gesture disengaja" di codebase ini. Ambang 120dp WidgetPickerSheet
 * adalah ambang keluar-sheet (semantik berbeda), tidak dipakai di
 * sini. Jarak diukur dari posisi tekan (jari praktis diam antara
 * tekan dan long-press, jadi posisi tekan ~= posisi saat long-press).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppGridItem(
    app: AppInfo,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onLongClick: (Offset) -> Unit = {},
    onDragEvent: ((AppDragEvent) -> Unit)? = null,
    showLabel: Boolean = true
) {
    // v1.4.3: koordinat item + posisi tekan disimpan di holder POLOS
    // (bukan snapshot state). Dulu `itemCoordinates` adalah
    // mutableStateOf yang ditulis onGloballyPositioned tiap frame per
    // item -> rekomposisi item tiap frame saat scroll; `pressLocal`
    // juga snapshot state yang ditulis tiap event Move. Keduanya
    // HANYA dibaca di luar komposisi (handler pointer + callback
    // long-press: localToRoot saat tekan/gerak/lepas/long-press),
    // jadi field biasa cukup — tulisnya tidak lagi memicu
    // rekomposisi apa pun. Holder di-remember supaya korutin
    // pointerInput (keyed pada ambang, tidak restart tiap
    // rekomposisi) dan onGloballyPositioned membaca/menulis objek
    // yang sama sepanjang hidup item.
    val layoutState = remember { ItemLayoutState() }
    // Status arm/drag dibagi antara combinedClickable.onLongClick
    // (yang tahu long-press terpicu) dan pengamat pointer (yang tahu
    // jari bergerak/terangkat): satu holder yang di-remember, di luar
    // korutin pengamat (callback onLongClick tidak bisa menulis
    // variabel lokal di dalam pointerInput). Keduanya jalan di main
    // thread, jadi tidak ada isu konkurensi; tidak perlu snapshot
    // state karena tidak ada yang mengobservasi nilai ini lewat
    // komposisi (layar diberi tahu lewat callback onDragEvent /
    // onLongClick).
    val dragArmState = remember { DragArmState() }
    // Callback terbaru untuk korutin pengamat (pointerInput keyed
    // pada ambang — tidak restart saat callback berubah).
    val latestOnLongClick by rememberUpdatedState(onLongClick)
    val latestOnDragEvent by rememberUpdatedState(onDragEvent)
    val latestApp by rememberUpdatedState(app)
    val density = LocalDensity.current
    val dragThresholdPx = with(density) { DRAG_START_THRESHOLD_DP.toPx() }
    // Umpan balik tekan (v1.3.1 Bagian 4/8): InteractionSource yang
    // sama dipakai combinedClickable, jadi collectIsPressedAsState
    // melihat tekan yang sama persis dengan klik/long-press.
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) PRESS_SCALE else 1f,
        animationSpec = tween(PRESS_TWEEN_MS),
        label = "pressScale"
    )
    Column(
        modifier = modifier
            .onGloballyPositioned { layoutState.coordinates = it }
            .pointerInput(dragThresholdPx) {
                awaitPointerEventScope {
                    var downId: PointerId? = null
                    var downRoot = Offset.Zero
                    var lastRoot = Offset.Zero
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
                                dragArmState.anchor = null
                                dragArmState.dragging = false
                                val down = event.changes.firstOrNull {
                                    it.pressed && !it.previousPressed
                                }
                                if (down != null) {
                                    downId = down.id
                                    layoutState.pressLocal = down.position
                                    downRoot = layoutState.coordinates
                                        ?.localToRoot(down.position)
                                        ?: Offset.Zero
                                    lastRoot = downRoot
                                }
                            }
                            PointerEventType.Move -> {
                                val change = event.changes.firstOrNull {
                                    it.id == downId && it.pressed
                                }
                                if (change != null) {
                                    layoutState.pressLocal = change.position
                                    val rootPos = layoutState.coordinates
                                        ?.localToRoot(change.position)
                                        ?: Offset.Zero
                                    lastRoot = rootPos
                                    if (dragArmState.anchor != null &&
                                        !dragArmState.dragging
                                    ) {
                                        // Long-press sudah terpicu
                                        // (arm), jari mulai bergerak:
                                        // lewati ambang -> mode drag.
                                        if ((rootPos - downRoot)
                                                .getDistance() >= dragThresholdPx
                                        ) {
                                            dragArmState.dragging = true
                                            latestOnDragEvent?.invoke(
                                                AppDragEvent.DragStarted(
                                                    latestApp,
                                                    rootPos
                                                )
                                            )
                                        }
                                    } else if (dragArmState.dragging) {
                                        // Selama drag, gerakan
                                        // dikonsumsi di sini (pass
                                        // Initial, sebelum grid di
                                        // pass Main) supaya grid
                                        // tidak ikut bergeser di
                                        // bawah jari; long-press
                                        // sudah membatalkan detector
                                        // scroll grid, ini sabuk
                                        // pengaman keduanya.
                                        change.consume()
                                        latestOnDragEvent?.invoke(
                                            AppDragEvent.DragMoved(rootPos)
                                        )
                                    }
                                }
                            }
                            PointerEventType.Release -> {
                                if (event.changes.none { it.pressed }) {
                                    // Semua jari terangkat: akhiri
                                    // gesture ini. Posisi lepas =
                                    // posisi change yang terangkat
                                    // (fallback posisi gerak terakhir).
                                    // PointerEventType.Cancel TIDAK
                                    // ADA di Compose BOM 2025.09.00
                                    // (CI run 46834732290) — batal
                                    // sistem tiba sebagai Release
                                    // dengan change yang dikonsumsi
                                    // detector lain, jadi itu yang
                                    // dipakai membedakan lepas vs
                                    // batal (tidak ada popup, tidak
                                    // ada aksi drop).
                                    val upChange = event.changes
                                        .firstOrNull { it.id == downId }
                                    val wasCancelled =
                                        upChange?.isConsumed == true
                                    val endPos = upChange?.let {
                                        layoutState.coordinates
                                            ?.localToRoot(it.position)
                                    } ?: lastRoot
                                    val anchor = dragArmState.anchor
                                    val wasDragging = dragArmState.dragging
                                    dragArmState.anchor = null
                                    dragArmState.dragging = false
                                    downId = null
                                    if (wasDragging) {
                                        latestOnDragEvent?.invoke(
                                            if (wasCancelled) {
                                                AppDragEvent.DragCancelled
                                            } else {
                                                AppDragEvent.DragEnded(
                                                    endPos
                                                )
                                            }
                                        )
                                    } else if (anchor != null &&
                                        !wasCancelled
                                    ) {
                                        // Long-press lalu lepas tanpa
                                        // bergerak: popup (lihat KDoc).
                                        latestOnLongClick(anchor)
                                    }
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                // Wave 4: dicatat logger sentuhan sementara (mati bila
                // sakelar diagnosis mati — TouchLogger.log langsung
                // kembali tanpa kerja). Tanpa koordinat: onClick tidak
                // membawa posisi; korelasi lewat waktu + event
                // press/release dari pointer-observer.
                onClick = {
                    TouchLogger.log("tap-item", "tap")
                    onClick()
                },
                onLongClick = {
                    TouchLogger.log("tap-item", "long-press")
                    val anchor = layoutState.coordinates?.localToRoot(layoutState.pressLocal)
                        ?: Offset.Zero
                    if (onDragEvent != null) {
                        // Drag diaktifkan (drawer/Home): hanya
                        // persenjatai; keputusan popup-vs-drag
                        // dibuat pengamat pointer saat jari terangkat
                        // atau bergerak (lihat KDoc di atas).
                        dragArmState.anchor = anchor
                        dragArmState.dragging = false
                    } else {
                        // FolderSheet: tanpa drag, popup langsung
                        // seperti sebelumnya.
                        onLongClick(anchor)
                    }
                }
            )
            // Skala tekan diterapkan di Column (ikon + label ikut
            // mengecil bersama), setelah combinedClickable supaya
            // area sentuh tidak ikut menyusut selama animasi.
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(
            packageName = app.packageName,
            componentName = app.componentName,
            versionCode = app.versionCode,
            size = 56.dp,
            contentDescription = app.label
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                // Label boleh 2 baris (v1.1.2 Bagian 2/4): sebelumnya
                // maxLines = 1 memotong nama panjang di tengah kata
                // ("APKMirror I...", "Mobile Lege...") padahal sel
                // grid masih punya ruang vertikal. Ellipsis tetap
                // aktif untuk nama yang bahkan 2 baris tidak muat.
                // v1.2.0 Bagian 4/6: 13sp/16sp -> 12sp/15sp. Sel grid
                // 5 kolom hanya ~58dp lebarnya, jadi di 13sp nama
                // 19 huruf ("APKMirror Installer") tidak muat 2
                // baris; di 12sp tiap baris memuat ~9 huruf sehingga
                // nama itu tampil penuh ("APKMirror" / "Installer").
                // Nama yang butuh 3 baris ("Bus Simulator
                // Indonesia", 23 huruf) tetap terpotong ellipsis di
                // baris kedua — batas grid 5 kolom, bukan bug: kolom
                // tidak dikecilkan demi nama panjang.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                // Label duduk langsung di atas wallpaper di grid
                // Home/drawer: bayangan tipis lokal menjamin kontras
                // di wallpaper terang tanpa mengubah layout/warna.
                // v1.1.3 Bagian 5/5: 12sp -> 13sp Medium, lineHeight
                // 16sp — label terbaca tanpa terlihat seperti
                // catatan kaki; konsisten dengan nama folder.
                // v1.2.0 Bagian 4/6: kembali ke 12sp (alasan di
                // atas) — item ini dipakai Home dan drawer bersama,
                // jadi label Home ikut 12sp, tetap konsisten.
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 15.sp,
                    shadow = AppLabelShadow
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Koordinat layout item + posisi tekan terakhir (v1.4.3): holder
 * biasa (bukan snapshot state) — dibaca/ditulis langsung oleh
 * onGloballyPositioned, korutin pengamat pointer, dan callback
 * onLongClick, semuanya di main thread; tidak ada komposisi yang
 * mengobservasinya, jadi tulis tiap frame/event tidak memicu
 * rekomposisi (lihat komentar di AppGridItem).
 */
private class ItemLayoutState {
    var coordinates: LayoutCoordinates? = null
    var pressLocal: Offset = Offset.Zero
}

/**
 * Status arm/drag satu item (v1.3.1 Bagian 7/8): [anchor] diisi saat
 * long-press terpicu (posisi tekan, koordinat root) dan dibersihkan
 * saat gesture berakhir; [dragging] true setelah jari melewati ambang
 * drag. Holder biasa (bukan snapshot state) — dibaca/ditulis langsung
 * oleh korutin pengamat dan callback onLongClick, keduanya di main
 * thread; tidak ada komposisi yang mengobservasinya.
 */
private class DragArmState {
    var anchor: Offset? = null
    var dragging: Boolean = false
}

/**
 * Bayangan teks lokal untuk label ikon (12sp): label duduk langsung
 * di atas wallpaper, bayangan tipis menjamin kontras di wallpaper
 * terang. v1.4.3: blur dilunakkan 6f -> 3f (offset + alpha tetap) —
 * blur besar digambar ulang tiap frame selama scroll; 3f masih
 * memberi halo baca yang cukup tanpa biaya blur penuh.
 */
private val AppLabelShadow = Shadow(
    color = Color.Black.copy(alpha = 0.5f),
    offset = Offset(0f, 1f),
    blurRadius = 3f
)

/** Umpan balik tekan (v1.3.1 Bagian 4/8): skala saat ditekan + durasi tween. */
private const val PRESS_SCALE = 0.92f
private const val PRESS_TWEEN_MS = 100

/**
 * Ambang gerak long-press -> mode drag (v1.3.1 Bagian 7/8): 72dp,
 * sama dengan ambang sapuan drawer (DRAWER_CLOSE_SWIPE_DP) dan Home
 * (SWIPE_THRESHOLD_DP) — ambang "gesture disengaja" di codebase ini.
 */
private val DRAG_START_THRESHOLD_DP = 72.dp
