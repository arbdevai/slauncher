package com.arbdevai.slauncher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.model.ShortcutInfo
import kotlin.math.roundToInt

/**
 * Wadah menu konteks long-press: solid #1E1E1E (spek DrxTool v1.2.0),
 * tanpa border/tint/shadow. Bentuk dirapikan v1.2.1 Bagian 3/4: warna
 * sebelumnya `surfaceContainerHigh` memang sudah #1E1E1E di tema gelap,
 * tapi ditulis lewat tema — di tema terang nilainya berubah dan bentuk
 * menu bergantung pada tema; sekarang warnanya eksplisit solid.
 * Radius 16dp (dalam rentang spek 16–20dp) + padding item eksplisit
 * + lebar minimum 200dp supaya menu tidak terlihat seperti kotak
 * polos yang terjepit.
 */
private val LongPressMenuContainer = Color(0xFF1E1E1E)
private val LongPressMenuItemPadding =
    PaddingValues(horizontal = 16.dp, vertical = 4.dp)

/**
 * Lebar maksimum menu konteks Material3 (280dp) + margin tepi 8dp:
 * jangkar x di-clamp supaya menu tidak pernah terpotong tepi kanan
 * layar. Sumbu y dihitung eksplisit oleh
 * [LongPressMenuPositionProvider] (lihat di bawah), bukan oleh
 * provider built-in.
 */
private val LongPressMenuMaxWidth = 280.dp
private val LongPressMenuEdgeMargin = 8.dp

/** Tinggi minimum satu baris [DropdownMenuItem] (48dp). */
private val LongPressMenuItemMinHeight = 48.dp

/** Padding vertikal wadah menu (8dp atas + 8dp bawah). */
private val LongPressMenuVerticalPadding = 8.dp

/** Tebal [HorizontalDivider] pemisah antarkelompok item (1dp). */
private val LongPressMenuDividerThickness = 1.dp

/** Durasi animasi masuk menu (scale + fade, ~150–200ms). */
private const val LongPressMenuEnterDurationMs = 175

/** Durasi animasi keluar menu (scale + fade). */
private const val LongPressMenuExitDurationMs = 150

/**
 * Positioning eksplisit menu long-press (v1.3.1 Bagian 3/8).
 *
 * Akar masalah: asumsi v1.2.1 Bagian 3/4 ("DropdownMenuPositionProvider
 * menaruh menu di bawah jangkar bila muat, di atas bila tidak") TIDAK
 * TERBUKTI di perangkat — tangkapan layar user 2026-12-02 12:50 WIB
 * menunjukkan menu muncul JAUH di atas ikon favorit yang ditekan dan
 * MENUTUPI kartu Device Status, sementara di tangkapan layar lain
 * menu dock muncul di atas ikonnya (benar). Perilaku provider
 * built-in tidak bisa diandalkan untuk pemakaian ini, jadi menu
 * sekarang diposisikan sendiri oleh aplikasi: [Popup] dengan provider
 * ini, dihitung dari titik tekan (koordinat window, px — lihat
 * [AppGridItem]).
 *
 * Aturan (x dan y dalam px, layar W x H):
 * - x = clamp(titikTekan.x, 8dp, W - lebarMenu - 8dp),
 *   lebarMenu = lebar konten terukur (maksimum 280dp).
 * - y: bila titikTekan.y + tinggiMenu <= H - 8dp → y = titikTekan.y
 *   (menu di BAWAH ikon); bila tidak → y = titikTekan.y - tinggiMenu
 *   (menu di ATAS ikon); lalu clamp y ke [8dp, H - tinggiMenu - 8dp].
 * - tinggiMenu di sini adalah ukuran konten TERUKUR yang diterima
 *   provider (jumlah baris * 48dp + divider * 1dp + padding wadah
 *   16dp — lihat [longPressMenuEstimatedHeight]).
 *
 * Dengan aturan ini menu TIDAK PERNAH menutupi kartu Device Status
 * pada layar setinggi 800dp (Redmi 9C): penempatan "di bawah" dimulai
 * di titik tekan, dan titik tekan selalu berada di ikon yang terletak
 * di bawah kartu (bawah kartu ~220dp); penempatan "di atas" hanya
 * terjadi bila titikTekan.y + tinggiMenu > 792dp, yaitu untuk ikon
 * dock (titik tekan ~750dp → atas menu ~445dp) dan baris favorit
 * bawah — semuanya jauh di bawah bawah kartu ~220dp.
 */
private class LongPressMenuPositionProvider(
    private val press: Offset,
    private val density: Density
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val marginPx = with(density) { LongPressMenuEdgeMargin.toPx() }
        val maxXPx = (windowSize.width - popupContentSize.width - marginPx)
            .coerceAtLeast(marginPx)
        val x = press.x.coerceIn(marginPx, maxXPx).roundToInt()
        val fitsBelow =
            press.y + popupContentSize.height <= windowSize.height - marginPx
        val y = if (fitsBelow) {
            press.y
        } else {
            press.y - popupContentSize.height
        }
        val maxYPx = (windowSize.height - popupContentSize.height - marginPx)
            .coerceAtLeast(marginPx)
        val clampedY = y.roundToInt()
            .coerceIn(marginPx.roundToInt(), maxYPx.roundToInt())
        return IntOffset(x, clampedY)
    }
}

/**
 * Perkiraan tinggi menu dari daftar item yang AKAN tampil (bukan angka
 * mati): jumlah baris * 48dp (min-height DropdownMenuItem) + jumlah
 * divider * 1dp + padding wadah 16dp. Dipakai untuk menentukan arah
 * animasi masuk (transformOrigin atas/bawah) supaya konsisten dengan
 * penempatan [LongPressMenuPositionProvider] yang memakai tinggi
 * terukur — keduanya dihitung dari daftar item aktual yang sama.
 */
@Composable
private fun longPressMenuEstimatedHeight(
    hasAddToFolder: Boolean,
    hasRemoveFromFolder: Boolean,
    hasHideApp: Boolean,
    shortcutCount: Int
) = with(LocalDensity.current) {
    // 4 baris selalu ada: Info aplikasi, toggle dock, toggle favorit,
    // Hapus instalasi — ditambah baris kondisional + shortcut.
    val rowCount = 4 +
        (if (hasAddToFolder) 1 else 0) +
        (if (hasRemoveFromFolder) 1 else 0) +
        (if (hasHideApp) 1 else 0) +
        shortcutCount
    // 1 divider sebelum Hapus instalasi + 1 sebelum shortcut bila ada.
    val dividerCount = 1 + if (shortcutCount > 0) 1 else 0
    val heightDp = rowCount * LongPressMenuItemMinHeight.toPx() +
        dividerCount * LongPressMenuDividerThickness.toPx() +
        2 * LongPressMenuVerticalPadding.toPx()
    heightDp
}

/**
 * Satu baris menu long-press dengan ikon di depan label. Ikon biasa
 * warna `primary` (lime #C6F135 di tema gelap); item destruktif
 * ("Hapus instalasi") warna `error` supaya terlihat beda.
 */
@Composable
private fun LongPressMenuItem(
    label: String,
    icon: ImageVector,
    onDismiss: () -> Unit,
    onAction: () -> Unit,
    destructive: Boolean = false
) {
    val colorScheme = MaterialTheme.colorScheme
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (destructive) colorScheme.error else colorScheme.primary
            )
        },
        onClick = {
            onDismiss()
            onAction()
        },
        contentPadding = LongPressMenuItemPadding
    )
}

/**
 * Menu konteks long-press untuk satu aplikasi (v1.3.1 Bagian 3/8):
 * Info aplikasi, tambah/hapus dock, tambah/hapus favorit, tambah ke
 * folder, sembunyikan, Hapus instalasi, lalu daftar shortcut aplikasi
 * (bila ada). Item "Luncurkan" DIHAPUS di bagian ini — tap pada ikon
 * sudah meluncurkan aplikasi, jadi item itu sepenuhnya redundan.
 * "Tambah ke folder" DIPERTAHANKAN walaupun jarang dipakai: itu
 * satu-satunya jalur membuat folder baru dari sebuah aplikasi
 * (AddToFolderDialog dengan onCreateFolder); menghapusnya berarti
 * pengguna tidak bisa membuat folder lagi. Maksimal 6 baris + shortcut.
 *
 * Ikon (semua dari material-icons-core / material-icons-extended yang
 * sudah menjadi dependensi proyek — TIDAK diunduh; nama diverifikasi
 * dari jar di cache Gradle lokal sebelum dipakai, lihat STATE.md):
 * Info → Icons.Filled.Info (core); dock → Icons.Filled.Dock
 * (extended); favorit → Icons.Filled.Star (core) / StarBorder
 * (extended, toggle terlihat beda); folder → Icons.Filled.Folder
 * (extended) / FolderOff (extended, keluarkan dari folder); sembunyi
 * → Icons.Filled.VisibilityOff (extended); hapus instalasi →
 * Icons.Filled.Delete (core); shortcut → Icons.AutoMirrored.Filled
 * .Launch (extended — di jar ini Launch HANYA ada sebagai automirrored,
 * tidak ada Icons.Filled.Launch).
 *
 * Positioning: [Popup] + [LongPressMenuPositionProvider] eksplisit
 * dari titik tekan [pressPoint] (koordinat window, px — lihat
 * [AppGridItem]); provider built-in DropdownMenu TIDAK dipakai lagi
 * (akar masalah di atas). Popup tetap dismiss saat tap di luar +
 * tombol back (PopupProperties focusable, default). Konten bisa
 * di-scroll bila sangat panjang (tinggi maks ~70% layar). Animasi
 * masuk scale + fade ~175ms dengan transformOrigin di dekat titik
 * tekan (atas bila menu di bawah ikon, bawah bila menu di atas ikon).
 *
 * Bentuk + warna menu TIDAK berubah dari v1.2.1 Bagian 3/4: solid
 * #1E1E1E, radius 16dp, 0 elevation, lebar min 200dp maks 280dp.
 */
@Composable
fun AppLongPressMenu(
    app: AppInfo,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    pressPoint: Offset? = null,
    onAddToDock: (() -> Unit)? = null,
    onRemoveFromDock: (() -> Unit)? = null,
    onAddToFolder: (() -> Unit)? = null,
    onAddToFavorite: (() -> Unit)? = null,
    onRemoveFromFavorite: (() -> Unit)? = null,
    onHideApp: (() -> Unit)? = null,
    onRemoveFromFolder: (() -> Unit)? = null,
    shortcuts: List<ShortcutInfo> = emptyList(),
    onShortcutClick: (String) -> Unit = {}
) {
    if (!expanded) return
    val press = pressPoint ?: Offset.Zero
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(density) {
        configuration.screenWidthDp.dp.toPx()
    }
    val screenHeightPx = with(density) {
        configuration.screenHeightDp.dp.toPx()
    }
    val marginPx = with(density) { LongPressMenuEdgeMargin.toPx() }
    val menuWidthPx = with(density) { LongPressMenuMaxWidth.toPx() }
    val estimatedHeightPx = longPressMenuEstimatedHeight(
        hasAddToFolder = onAddToFolder != null,
        hasRemoveFromFolder = onRemoveFromFolder != null,
        hasHideApp = onHideApp != null,
        shortcutCount = shortcuts.size
    )
    // Arah penempatan (di bawah / di atas ikon) dihitung dari
    // perkiraan tinggi supaya transformOrigin animasi konsisten dengan
    // penempatan provider (yang memakai tinggi terukur — keduanya
    // dari daftar item aktual yang sama).
    val fitsBelow = press.y + estimatedHeightPx <= screenHeightPx - marginPx
    val menuXPx = press.x.coerceIn(
        marginPx,
        (screenWidthPx - menuWidthPx - marginPx).coerceAtLeast(marginPx)
    )
    val transformOrigin = TransformOrigin(
        pivotFractionX = ((press.x - menuXPx) / menuWidthPx).coerceIn(0f, 1f),
        pivotFractionY = if (fitsBelow) 0f else 1f
    )
    val positionProvider = remember(press, density) {
        LongPressMenuPositionProvider(press, density)
    }
    // Animasi masuk: MutableTransitionState(false) + targetState = true
    // — AnimatedVisibility dengan visible = true sejak komposisi
    // pertama TIDAK memainkan animasi masuk (sudah di target), jadi
    // transisi harus dimulai dari false. Animasi keluar tidak pernah
    // terlihat (pemanggil menghapus Popup saat dismiss), tapi tetap
    // didefinisikan supaya perilaku lengkap.
    val visibleState = remember(app) { MutableTransitionState(false) }
    LaunchedEffect(app) { visibleState.targetState = true }
    val maxMenuHeight = configuration.screenHeightDp.dp * 0.7f

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = scaleIn(
                initialScale = 0.9f,
                animationSpec = tween(LongPressMenuEnterDurationMs),
                transformOrigin = transformOrigin
            ) + fadeIn(animationSpec = tween(LongPressMenuEnterDurationMs)),
            exit = scaleOut(
                targetScale = 0.9f,
                animationSpec = tween(LongPressMenuExitDurationMs),
                transformOrigin = transformOrigin
            ) + fadeOut(animationSpec = tween(LongPressMenuExitDurationMs))
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 200.dp, max = LongPressMenuMaxWidth)
                    .heightIn(max = maxMenuHeight)
                    .verticalScroll(rememberScrollState())
                    .background(
                        color = LongPressMenuContainer,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(vertical = LongPressMenuVerticalPadding)
            ) {
                LongPressMenuItem(
                    label = "Info aplikasi",
                    icon = Icons.Filled.Info,
                    onDismiss = onDismiss,
                    onAction = onAppInfo
                )
                if (onAddToDock != null) {
                    LongPressMenuItem(
                        label = "Tambah ke dock",
                        icon = Icons.Filled.Dock,
                        onDismiss = onDismiss,
                        onAction = onAddToDock
                    )
                }
                if (onRemoveFromDock != null) {
                    LongPressMenuItem(
                        label = "Hapus dari dock",
                        icon = Icons.Filled.Dock,
                        onDismiss = onDismiss,
                        onAction = onRemoveFromDock
                    )
                }
                if (onAddToFavorite != null) {
                    LongPressMenuItem(
                        label = "Tambah ke favorit",
                        icon = Icons.Filled.Star,
                        onDismiss = onDismiss,
                        onAction = onAddToFavorite
                    )
                }
                if (onRemoveFromFavorite != null) {
                    LongPressMenuItem(
                        label = "Hapus dari favorit",
                        icon = Icons.Filled.StarBorder,
                        onDismiss = onDismiss,
                        onAction = onRemoveFromFavorite
                    )
                }
                if (onAddToFolder != null) {
                    LongPressMenuItem(
                        label = "Tambah ke folder",
                        icon = Icons.Filled.Folder,
                        onDismiss = onDismiss,
                        onAction = onAddToFolder
                    )
                }
                if (onRemoveFromFolder != null) {
                    LongPressMenuItem(
                        label = "Keluarkan dari folder",
                        icon = Icons.Filled.FolderOff,
                        onDismiss = onDismiss,
                        onAction = onRemoveFromFolder
                    )
                }
                if (onHideApp != null) {
                    LongPressMenuItem(
                        label = "Sembunyikan aplikasi",
                        icon = Icons.Filled.VisibilityOff,
                        onDismiss = onDismiss,
                        onAction = onHideApp
                    )
                }
                HorizontalDivider(
                    thickness = LongPressMenuDividerThickness,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                LongPressMenuItem(
                    label = "Hapus instalasi",
                    icon = Icons.Filled.Delete,
                    onDismiss = onDismiss,
                    onAction = onUninstall,
                    destructive = true
                )
                if (shortcuts.isNotEmpty()) {
                    HorizontalDivider(
                        thickness = LongPressMenuDividerThickness,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    for (shortcut in shortcuts) {
                        LongPressMenuItem(
                            label = shortcut.shortLabel,
                            icon = Icons.AutoMirrored.Filled.Launch,
                            onDismiss = onDismiss,
                            onAction = { onShortcutClick(shortcut.id) }
                        )
                    }
                }
            }
        }
    }
}
