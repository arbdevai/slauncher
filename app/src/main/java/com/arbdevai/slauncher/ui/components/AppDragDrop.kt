package com.arbdevai.slauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.arbdevai.slauncher.core.touch.TouchLogger
import com.arbdevai.slauncher.data.model.AppInfo
import kotlin.math.roundToInt

/**
 * Long-press + seret ke atas: target drop Hapus + Info (v1.3.1
 * Bagian 7/8).
 *
 * Alur (keputusan interaksi — lihat juga [AppGridItem] dan STATE.md
 * Bagian 7/8): tekan lama ikon mengangkatnya (arm); gerak jari
 * >= 72dp setelah long-press masuk mode drag — dua target muncul di
 * atas layar dan ghost ikon mengikuti jari; lepas di atas target
 * menjalankan aksinya; lepas di tempat lain membatalkan drag (tidak
 * ada aksi, ikon kembali). Tekan lama lalu LEPAS tanpa bergerak TIDAK
 * masuk mode drag — popup long-press muncul seperti sebelumnya
 * (bedanya: popup tampil saat jari diangkat, bukan saat ditekan —
 * keputusan popup-vs-drag harus dibuat saat lepas, jadi popup tidak
 * bisa tampil lebih dulu tanpa berkedip saat drag dimulai).
 *
 * Aksi memakai jalur yang SUDAH ADA (bukan intent baru):
 * - Hapus instalasi -> viewModel.uninstall -> Intent.ACTION_DELETE
 *   (uninstall sistem; dialog konfirmasi ditampilkan sistem sendiri,
 *   jadi launcher tidak menambah dialog konfirmasi).
 * - Info aplikasi -> viewModel.openAppInfo ->
 *   Settings.ACTION_APPLICATION_DETAILS_SETTINGS.
 *
 * Berlaku di drawer dan Home (favorit/dock) — keduanya memakai
 * [AppGridItem] yang sama dan state bersama di sini. FolderSheet
 * TIDAK memakai drag (AppGridItem tanpa onDragEvent -> long-press
 * langsung membuka popup seperti sebelumnya).
 *
 * Koordinat: semua posisi dalam koordinat root (px) — posisi jari
 * dari AppGridItem (`localToRoot`) dan batas target dari
 * `boundsInRoot()` hidup di ruang yang sama (root Box layar), jadi
 * hit-test hover/drop adalah perbandingan langsung tanpa konversi.
 */

/** Dua target drop di atas layar. */
enum class AppDropTarget {
    Uninstall,
    AppInfo
}

/**
 * Peristiwa drag yang dihasilkan [AppGridItem] untuk satu ikon.
 * Layar hanya perlu meneruskannya ke [AppDragDropState.handleEvent];
 * aksi drop (uninstall/info) dikembalikan sebagai nilai, bukan
 * dipanggil dari sini — state ini tidak tahu ViewModel.
 */
sealed interface AppDragEvent {
    /** Jari bergerak melewati ambang drag setelah long-press. */
    data class DragStarted(val app: AppInfo, val position: Offset) : AppDragEvent

    /** Jari bergerak selama mode drag (posisi root, px). */
    data class DragMoved(val position: Offset) : AppDragEvent

    /** Jari terangkat selama mode drag (posisi lepas, root, px). */
    data class DragEnded(val position: Offset) : AppDragEvent

    /** Gesture dibatalkan sistem selama mode drag (tidak ada aksi). */
    data object DragCancelled : AppDragEvent
}

/**
 * Status drag yang di-hoist di layar (drawer/Home): aplikasi yang
 * diseret, posisi jari, target yang sedang di-hover, dan batas kedua
 * target (dilaporkan overlay lewat [onTargetBounds]).
 *
 * Satu instance dipakai bersama favorit + dock di Home (dan grid di
 * drawer): hanya satu ikon yang bisa diseret dalam satu waktu, jadi
 * satu status cukup untuk seluruh layar.
 */
class AppDragDropState {
    var draggedApp by mutableStateOf<AppInfo?>(null)
        private set
    var dragPosition by mutableStateOf(Offset.Zero)
        private set
    var hoveredTarget by mutableStateOf<AppDropTarget?>(null)
        private set
    var uninstallBounds by mutableStateOf<Rect?>(null)
        private set
    var infoBounds by mutableStateOf<Rect?>(null)
        private set

    /** Batas target (koordinat root) — dilaporkan overlay saat layout. */
    fun onTargetBounds(target: AppDropTarget, bounds: Rect) {
        when (target) {
            AppDropTarget.Uninstall -> uninstallBounds = bounds
            AppDropTarget.AppInfo -> infoBounds = bounds
        }
    }

    /** Target di bawah posisi jari (null bila tidak di atas target). */
    fun targetAt(position: Offset): AppDropTarget? = when {
        uninstallBounds?.contains(position) == true -> AppDropTarget.Uninstall
        infoBounds?.contains(position) == true -> AppDropTarget.AppInfo
        else -> null
    }

    /**
     * Terapkan satu peristiwa drag. Mengembalikan target drop HANYA
     * bila [AppDragEvent.DragEnded] mendarat di atas target — pemanggil
     * (layar) yang menjalankan aksinya (uninstall/info); peristiwa
     * lain mengembalikan null. Status dibersihkan saat drag berakhir
     * atau dibatalkan, supaya overlay hilang dan drag berikutnya
     * mulai dari nol.
     */
    fun handleEvent(app: AppInfo, event: AppDragEvent): AppDropTarget? {
        when (event) {
            is AppDragEvent.DragStarted -> {
                draggedApp = app
                dragPosition = event.position
                hoveredTarget = targetAt(event.position)
                TouchLogger.log(
                    "drag-app",
                    "drag-mulai",
                    x = event.position.x,
                    y = event.position.y,
                    detail = app.packageName
                )
                return null
            }
            is AppDragEvent.DragMoved -> {
                dragPosition = event.position
                hoveredTarget = targetAt(event.position)
                return null
            }
            is AppDragEvent.DragEnded -> {
                // Hit-test ulang dari posisi lepas (bukan hover
                // terakhir yang tersimpan): batas target bisa baru
                // dilaporkan setelah Moved terakhir, dan posisi lepas
                // adalah posisi yang menentukan.
                val dropped = targetAt(event.position)
                TouchLogger.log(
                    "drag-app",
                    if (dropped == null) "drag-batal" else "drag-jatuh",
                    x = event.position.x,
                    y = event.position.y,
                    detail = dropped?.name ?: app.packageName
                )
                clear()
                return dropped
            }
            AppDragEvent.DragCancelled -> {
                TouchLogger.log(
                    "drag-app",
                    "drag-batal",
                    detail = app.packageName
                )
                clear()
                return null
            }
        }
    }

    /** Bersihkan seluruh status drag (dipanggil saat drag berakhir). */
    fun clear() {
        draggedApp = null
        dragPosition = Offset.Zero
        hoveredTarget = null
    }
}

/** Satu [AppDragDropState] per layar, di-remember di Drawer/Home. */
@Composable
fun rememberAppDragDropState(): AppDragDropState {
    return remember { AppDragDropState() }
}

/**
 * Overlay mode drag: dua target drop di atas layar + ghost ikon yang
 * mengikuti jari. Dirender TERAKHIR di root Box layar (di atas grid,
 * kartu, dan dock) hanya selama ada aplikasi yang diseret.
 *
 * Target: baris dua target (weight sama), solid #1E1E1E, radius 16dp,
 * tanpa border/tint/shadow/gradien — sama dengan wadah menu long-press.
 * Target yang sedang di-hover jari: fill lime solid
 * (`colorScheme.primary`, #C6F135 di tema gelap) + ikon/teks hitam —
 * lime hanya sebagai solid fill, konsisten dengan spek DrxTool.
 * Ikon: Icons.Filled.Delete + Icons.Filled.Info (material-icons-core,
 * sudah terverifikasi di Bagian 3/8 — dipakai juga di menu long-press).
 *
 * Ghost: ikon aplikasi 56dp (sama dengan ukuran grid) berpusat di
 * jari, via `Modifier.offset` + `Dp.toPx()` pada receiver Density
 * (bukan `Float.toPx()` — celah validator Bagian 5/8). Ikon asli di
 * grid tetap tampil (skala tekan 0.92 selama jari menempel).
 *
 * Overlay TIDAK mencegat sentuhan: tidak ada clickable/pointerInput
 * di sini, jadi tap/scroll di bawahnya tetap jalan; gesture drag
 * yang sedang berjalan sudah dipegang AppGridItem.
 */
@Composable
fun AppDragDropOverlay(
    app: AppInfo,
    dragPosition: Offset,
    hoveredTarget: AppDropTarget?,
    onTargetBounds: (AppDropTarget, Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Edge-to-edge aktif (MainActivity.enableEdgeToEdge):
                // konten root berada di belakang status bar, jadi
                // target harus membersihkannya; tanpa ini target atas
                // tertutup status bar.
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DropTarget(
                label = "Hapus instalasi",
                icon = Icons.Filled.Delete,
                hovered = hoveredTarget == AppDropTarget.Uninstall,
                onBounds = { bounds -> onTargetBounds(AppDropTarget.Uninstall, bounds) },
                modifier = Modifier.weight(1f)
            )
            DropTarget(
                label = "Info aplikasi",
                icon = Icons.Filled.Info,
                hovered = hoveredTarget == AppDropTarget.AppInfo,
                onBounds = { bounds -> onTargetBounds(AppDropTarget.AppInfo, bounds) },
                modifier = Modifier.weight(1f)
            )
        }
        // Ghost mengikuti jari (berpusat di posisi jari).
        Box(
            modifier = Modifier.offset {
                IntOffset(
                    (dragPosition.x - DRAG_GHOST_HALF_DP.toPx()).roundToInt(),
                    (dragPosition.y - DRAG_GHOST_HALF_DP.toPx()).roundToInt()
                )
            }
        ) {
            AppIcon(
                packageName = app.packageName,
                componentName = app.componentName,
                versionCode = app.versionCode,
                size = DRAG_GHOST_SIZE_DP,
                contentDescription = app.label
            )
        }
    }
}

/** Satu target drop: ikon + label di atas permukaan solid. */
@Composable
private fun DropTarget(
    label: String,
    icon: ImageVector,
    hovered: Boolean,
    onBounds: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .height(DROP_TARGET_HEIGHT_DP)
            .onGloballyPositioned { coordinates ->
                onBounds(coordinates.boundsInRoot())
            }
            .background(
                color = if (hovered) {
                    colorScheme.primary
                } else {
                    DropTargetContainer
                },
                shape = RoundedCornerShape(16.dp)
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (hovered) Color.Black else colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (hovered) Color.Black else colorScheme.onSurface
        )
    }
}

/** Permukaan target drop (sama dengan wadah menu long-press). */
private val DropTargetContainer = Color(0xFF1E1E1E)

/** Tinggi satu target drop. */
private val DROP_TARGET_HEIGHT_DP = 72.dp

/** Ukuran ghost ikon (sama dengan ikon grid). */
private val DRAG_GHOST_SIZE_DP = 56.dp

/** Setengah ukuran ghost — untuk memusatkan ghost di jari. */
private val DRAG_GHOST_HALF_DP = 28.dp
