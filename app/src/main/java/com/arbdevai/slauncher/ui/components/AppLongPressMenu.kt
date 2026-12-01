package com.arbdevai.slauncher.ui.components

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.model.ShortcutInfo

/**
 * Menu konteks long-press untuk satu aplikasi: luncurkan, info aplikasi,
 * hapus instalasi, tambah/hapus dari dock, lalu daftar shortcut aplikasi
 * (bila ada).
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
    shortcuts: List<ShortcutInfo> = emptyList(),
    onShortcutClick: (String) -> Unit = {}
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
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
