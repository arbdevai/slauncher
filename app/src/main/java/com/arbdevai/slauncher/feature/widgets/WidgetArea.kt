package com.arbdevai.slauncher.feature.widgets

import android.app.Activity
import android.app.Application
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.launch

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

private enum class WidgetSize(val label: String, val spanY: Int, val heightDp: Int) {
    SMALL("Kecil", 1, 120),
    MEDIUM("Sedang", 2, 200),
    LARGE("Besar", 4, 320)
}

/**
 * Area widget di Home screen: daftar widget yang dipasang plus tombol
 * tambah widget. Bila belum ada widget, hanya tombol tambah yang tampil.
 *
 * Menu tiap widget (long-press pada widget, atau tombol titik tiga di
 * pojok kanan atas widget) berisi ubah ukuran dan hapus widget. Tombol
 * titik tiga disediakan karena AppWidgetHostView menelan sentuhan widget,
 * sehingga long-press tidak selalu sampai ke container.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WidgetArea(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = context as? Activity
    val (manager, store) = remember(context.applicationContext) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext as Application,
            WidgetHostEntryPoint::class.java
        )
        entryPoint.widgetHostManager() to entryPoint.placementStore()
    }
    val placements by store.placements.collectAsStateWithLifecycle(initialValue = emptyList())
    val addLauncher = rememberWidgetAddLauncher(manager, store)

    DisposableEffect(manager) {
        manager.startListening()
        onDispose { manager.stopListening() }
    }

    Column(modifier = modifier) {
        for (placement in placements.sortedBy { it.position }) {
            WidgetHostItem(
                placement = placement,
                manager = manager,
                store = store
            )
        }
        Button(
            onClick = {
                if (activity != null) addLauncher.addWidget(activity)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null
            )
            Text("Tambah widget")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WidgetHostItem(
    placement: WidgetPlacement,
    manager: WidgetHostManager,
    store: WidgetPlacementStore
) {
    val scope = rememberCoroutineScope()
    val hostView = remember(placement.appWidgetId) {
        try {
            manager.createHostView(placement.appWidgetId)
        } catch (e: IllegalStateException) {
            null
        }
    }
    if (hostView == null) return
    var menuExpanded by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp * placement.spanY / 2)
            .combinedClickable(
                onClick = {},
                onLongClick = { menuExpanded = true }
            )
    ) {
        AndroidView(
            factory = { hostView },
            modifier = Modifier.fillMaxWidth()
        )
        IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.align(Alignment.TopEnd)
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
            for (size in WidgetSize.entries) {
                DropdownMenuItem(
                    text = { Text(size.label) },
                    onClick = {
                        menuExpanded = false
                        manager.updateWidgetSize(
                            placement.appWidgetId,
                            180,
                            size.heightDp,
                            320,
                            size.heightDp
                        )
                        scope.launch {
                            store.updatePlacement(
                                placement.copy(spanY = size.spanY)
                            )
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
                    }
                }
            )
        }
    }
}
