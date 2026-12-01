package com.arbdevai.slauncher.feature.widgets

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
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

/**
 * Area widget di Home screen: daftar widget yang dipasang plus tombol
 * tambah widget. Bila belum ada widget, hanya tombol tambah yang tampil
 * (wadah kosong tetap kecil, tidak makan layar).
 *
 * Menu tiap widget (long-press pada widget, atau tombol titik tiga di
 * pojok kanan atas widget) berisi ubah ukuran dan hapus widget. Tombol
 * titik tiga disediakan karena AppWidgetHostView menelan sentuhan widget,
 * sehingga long-press tidak selalu sampai ke container.
 *
 * Umpan balik: setiap kegagalan penambahan widget menampilkan Snackbar
 * (mis. tidak ada provider terpasang) — pill tidak pernah diam saja.
 * Dialog pemilih provider tampil dari state lokal di sini.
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }
    var pickerProviders by remember { mutableStateOf<List<AppWidgetProviderInfo>?>(null) }
    val addLauncher = rememberWidgetAddLauncher(
        manager,
        store,
        onShowPicker = { providers -> pickerProviders = providers },
        onError = showMessage
    )

    DisposableEffect(manager) {
        manager.startListening()
        onDispose { manager.stopListening() }
    }

    Box(modifier = modifier) {
        Column {
            for (placement in placements.sortedBy { it.position }) {
                WidgetHostItem(
                    placement = placement,
                    manager = manager,
                    store = store
                )
            }
            Button(
                onClick = {
                    if (activity != null) {
                        addLauncher.addWidget(activity)
                    } else {
                        showMessage("Tidak dapat membuka penambah widget")
                    }
                },
                // v1.1.3 Bagian 5/5: satu-satunya filled Button di
                // aplikasi — warna eksplisit VoltLime + teks hitam
                // supaya tetap lime walau primary tema terang kini
                // DarkLime (lihat Theme.kt); radius 20dp selaras
                // token bilah pencarian solid; tinggi 52dp supaya
                // terasa sebagai CTA utama Home, bukan pill kecil.
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC6F135),
                    contentColor = Color(0xFF000000)
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(top = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null
                )
                Text("Tambah widget")
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    val providersToShow = pickerProviders
    if (providersToShow != null) {
        WidgetProviderPickerDialog(
            providers = providersToShow,
            onDismiss = { pickerProviders = null },
            onSelect = { info ->
                pickerProviders = null
                if (activity != null) {
                    addLauncher.addProvider(activity, info)
                } else {
                    showMessage("Tidak dapat membuka penambah widget")
                }
            }
        )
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
    // Tinggi wadah = tinggi ukuran widget yang dipilih — nilai yang
    // SAMA dengan yang diteruskan ke provider lewat
    // updateAppWidgetOptions (lihat menu ukuran di bawah). Rumus lama
    // (160dp * spanY / 2 = 80/160/320) tidak cocok dengan opsi
    // 120/200/320 sehingga isi widget Kecil/Sedang terpotong wadah.
    val size = WidgetSize.fromSpanY(placement.spanY)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(size.heightDp.dp)
            .combinedClickable(
                onClick = {},
                onLongClick = { menuExpanded = true }
            )
    ) {
        AndroidView(
            factory = { hostView },
            modifier = Modifier.fillMaxSize()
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
}
