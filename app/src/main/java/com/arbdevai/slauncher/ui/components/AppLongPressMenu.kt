package com.arbdevai.slauncher.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.model.ShortcutInfo
import com.arbdevai.slauncher.ui.theme.GlassMenuBorder
import com.arbdevai.slauncher.ui.theme.GlassMenuContainerColor

/**
 * Menu konteks long-press untuk satu aplikasi: luncurkan, info aplikasi,
 * hapus instalasi, tambah/hapus dari dock, tambah/hapus favorit,
 * tambah ke folder, sembunyikan, lalu daftar shortcut aplikasi (bila
 * ada). Wadah menu memakai permukaan solid opak + border lime.
 */
@Composable
fun AppLongPressMenu(
    app: AppInfo,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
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
        shape = RoundedCornerShape(16.dp),
        containerColor = GlassMenuContainerColor(),
        shadowElevation = 8.dp,
        border = GlassMenuBorder()
    ) {
        DropdownMenuItem(
            text = { Text("Luncurkan") },
            onClick = {
                onDismiss()
                onLaunch()
            }
        )
        DropdownMenuItem(
            text = { Text("Info aplikasi") },
            onClick = {
                onDismiss()
                onAppInfo()
            }
        )
        DropdownMenuItem(
            text = { Text("Hapus instalasi") },
            onClick = {
                onDismiss()
                onUninstall()
            }
        )
        if (onAddToDock != null) {
            DropdownMenuItem(
                text = { Text("Tambah ke dock") },
                onClick = {
                    onDismiss()
                    onAddToDock()
                }
            )
        }
        if (onRemoveFromDock != null) {
            DropdownMenuItem(
                text = { Text("Hapus dari dock") },
                onClick = {
                    onDismiss()
                    onRemoveFromDock()
                }
            )
        }
        if (onAddToFavorite != null) {
            DropdownMenuItem(
                text = { Text("Tambah ke favorit") },
                onClick = {
                    onDismiss()
                    onAddToFavorite()
                }
            )
        }
        if (onRemoveFromFavorite != null) {
            DropdownMenuItem(
                text = { Text("Hapus dari favorit") },
                onClick = {
                    onDismiss()
                    onRemoveFromFavorite()
                }
            )
        }
        if (onAddToFolder != null) {
            DropdownMenuItem(
                text = { Text("Tambah ke folder") },
                onClick = {
                    onDismiss()
                    onAddToFolder()
                }
            )
        }
        if (onRemoveFromFolder != null) {
            DropdownMenuItem(
                text = { Text("Keluarkan dari folder") },
                onClick = {
                    onDismiss()
                    onRemoveFromFolder()
                }
            )
        }
        if (onHideApp != null) {
            DropdownMenuItem(
                text = { Text("Sembunyikan aplikasi") },
                onClick = {
                    onDismiss()
                    onHideApp()
                }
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
                    }
                )
            }
        }
    }
}
