package com.arbdevai.slauncher.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.model.ShortcutInfo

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
 * layar. Sumbu y tidak di-clamp ke bawah — DropdownMenuPositionProvider
 * menaruh menu di atas jangkar bila tidak muat di bawahnya (mis.
 * long-press ikon dock di dekat tepi bawah layar).
 */
private val LongPressMenuMaxWidth = 280.dp
private val LongPressMenuEdgeMargin = 8.dp

/**
 * Menghitung offset [DropdownMenu] dari posisi tekan (koordinat window,
 * px — lihat [AppGridItem]) menjadi [DpOffset] relatif terhadap induk
 * langsung menu.
 *
 * Akar masalah v1.2.1 Bagian 3/4: menu di-hoist ke root layar (satu
 * menu per layar, di luar grid) dan `DropdownMenu` dipanggil tanpa
 * `offset`, sehingga jangkarnya selalu sudut kiri-atas induknya —
 * tepi kiri layar — apa pun ikon yang ditekan. Pemanggil lama bahkan
 * tidak menerima posisi tekan sama sekali (`onLongClick = { menuApp =
 * app }`), jadi posisi yang benar tidak pernah ada untuk diteruskan.
 * Sekarang posisi tekan diteruskan dari item dan diubah ke koordinat
 * induk lewat [LayoutCoordinates.windowToLocal]; bila koordinat induk
 * tidak diberikan (induknya menempel di titik asal window, seperti
 * root drawer/Home), koordinat window dipakai apa adanya.
 */
@Composable
fun longPressMenuOffset(
    pressWindow: Offset?,
    parentCoordinates: LayoutCoordinates?
): DpOffset {
    if (pressWindow == null) return DpOffset.Zero
    val density = LocalDensity.current
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val inParent = parentCoordinates?.windowToLocal(pressWindow) ?: pressWindow
    return with(density) {
        val minX = LongPressMenuEdgeMargin.toPx()
        val maxX = (screenWidth - LongPressMenuMaxWidth - LongPressMenuEdgeMargin)
            .toPx()
            .coerceAtLeast(minX)
        val x = inParent.x.coerceIn(minX, maxX)
        val y = inParent.y.coerceAtLeast(0f)
        DpOffset(x.toDp(), y.toDp())
    }
}

/**
 * Menu konteks long-press untuk satu aplikasi: luncurkan, info aplikasi,
 * hapus instalasi, tambah/hapus dari dock, tambah/hapus favorit,
 * tambah ke folder, sembunyikan, lalu daftar shortcut aplikasi (bila
 * ada). Menu dijangkarkan ke ikon yang ditekan lewat [offset] (lihat
 * [longPressMenuOffset]); tanpa offset, DropdownMenu jatuh ke sudut
 * kiri-atas induknya.
 */
@Composable
fun AppLongPressMenu(
    app: AppInfo,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    offset: DpOffset = DpOffset.Zero,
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
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = 200.dp, max = 280.dp),
        offset = offset,
        shape = RoundedCornerShape(16.dp),
        containerColor = LongPressMenuContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        DropdownMenuItem(
            text = { Text("Luncurkan") },
            onClick = {
                onDismiss()
                onLaunch()
            },
            contentPadding = LongPressMenuItemPadding
        )
        DropdownMenuItem(
            text = { Text("Info aplikasi") },
            onClick = {
                onDismiss()
                onAppInfo()
            },
            contentPadding = LongPressMenuItemPadding
        )
        DropdownMenuItem(
            text = { Text("Hapus instalasi") },
            onClick = {
                onDismiss()
                onUninstall()
            },
            contentPadding = LongPressMenuItemPadding
        )
        if (onAddToDock != null) {
            DropdownMenuItem(
                text = { Text("Tambah ke dock") },
                onClick = {
                    onDismiss()
                    onAddToDock()
                },
                contentPadding = LongPressMenuItemPadding
            )
        }
        if (onRemoveFromDock != null) {
            DropdownMenuItem(
                text = { Text("Hapus dari dock") },
                onClick = {
                    onDismiss()
                    onRemoveFromDock()
                },
                contentPadding = LongPressMenuItemPadding
            )
        }
        if (onAddToFavorite != null) {
            DropdownMenuItem(
                text = { Text("Tambah ke favorit") },
                onClick = {
                    onDismiss()
                    onAddToFavorite()
                },
                contentPadding = LongPressMenuItemPadding
            )
        }
        if (onRemoveFromFavorite != null) {
            DropdownMenuItem(
                text = { Text("Hapus dari favorit") },
                onClick = {
                    onDismiss()
                    onRemoveFromFavorite()
                },
                contentPadding = LongPressMenuItemPadding
            )
        }
        if (onAddToFolder != null) {
            DropdownMenuItem(
                text = { Text("Tambah ke folder") },
                onClick = {
                    onDismiss()
                    onAddToFolder()
                },
                contentPadding = LongPressMenuItemPadding
            )
        }
        if (onRemoveFromFolder != null) {
            DropdownMenuItem(
                text = { Text("Keluarkan dari folder") },
                onClick = {
                    onDismiss()
                    onRemoveFromFolder()
                },
                contentPadding = LongPressMenuItemPadding
            )
        }
        if (onHideApp != null) {
            DropdownMenuItem(
                text = { Text("Sembunyikan aplikasi") },
                onClick = {
                    onDismiss()
                    onHideApp()
                },
                contentPadding = LongPressMenuItemPadding
            )
        }
        if (shortcuts.isNotEmpty()) {
            HorizontalDivider()
            for (shortcut in shortcuts) {
                DropdownMenuItem(
                    text = { Text(shortcut.shortLabel) },
                    onClick = {
                        onDismiss()
                        onShortcutClick(shortcut.id)
                    },
                    contentPadding = LongPressMenuItemPadding
                )
            }
        }
    }
}
