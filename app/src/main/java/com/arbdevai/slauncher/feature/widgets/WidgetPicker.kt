package com.arbdevai.slauncher.feature.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Launcher penambah widget lewat pemilih provider DALAM aplikasi
 * (lihat [WidgetProviderPickerDialog]).
 *
 * Alur: menu long-press area kosong Home > Widget -> daftar
 * provider dari `AppWidgetManager.getInstalledProviders()` -> pilih
 * satu -> alokasi id -> bind -> bila provider butuh konfigurasi
 * (`configure != null`), buka activity konfigurasinya -> placement
 * baru disimpan HANYA setelah bind + konfigurasi selesai (RESULT_OK).
 * Setiap kegagalan di tengah jalan menghapus id yang sudah dialokasi,
 * sehingga tidak ada id yatim dan tidak ada crash.
 *
 * Sengaja TIDAK memakai picker sistem (`ACTION_APPWIDGET_PICK`):
 * intent itu hanya ditangani activity picker milik launcher sistem,
 * dan di HP user (Redmi 9C, LineageOS 21) tap pill diam-diam tidak
 * menghasilkan apa-apa — `ActivityNotFoundException` ditangkap tanpa
 * umpan balik apa pun (lihat `WidgetAddLauncher.addWidget` lama).
 * Pemilih dalam aplikasi tidak bergantung pada activity aplikasi lain,
 * jadi selalu bisa dibuka selama ada provider terpasang.
 *
 * Bind memakai intent sistem `ACTION_APPWIDGET_BIND` lewat
 * ActivityResultLauncher (dialog persetujuan sistem). Izin
 * `BIND_APPWIDGET` adalah signature|privileged dan TIDAK dimiliki
 * aplikasi ini — jangan pernah mendeklarasikannya di Manifest.
 */
class WidgetAddLauncher internal constructor(
    private val widgetHostManager: WidgetHostManager,
    private val placementStore: WidgetPlacementStore,
    private val scope: CoroutineScope,
    private val onShowPicker: (List<AppWidgetProviderInfo>) -> Unit,
    private val onError: (String) -> Unit,
    private val onAdded: (Int) -> Unit,
    private val bindLauncher: ActivityResultLauncher<Intent>,
    private val configureLauncher: ActivityResultLauncher<Intent>
) {

    private var pendingBindId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingBindInfo: AppWidgetProviderInfo? = null
    private var pendingConfigureId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingConfigureInfo: AppWidgetProviderInfo? = null

    /**
     * Titik masuk dari menu long-press area kosong Home (Opsi Home >
     * Widget): tampilkan pemilih provider dalam aplikasi, atau beri
     * tahu pengguna bila tidak ada provider widget terpasang di HP
     * ini — jangan pernah diam saja.
     */
    fun addWidget(activity: Activity) {
        val providers = widgetHostManager.getProviders()
        if (providers.isEmpty()) {
            AppLogger.log("widget", "tambah widget: tidak ada penyedia widget terpasang")
            onError("Tidak ada widget yang bisa ditambahkan")
            return
        }
        onShowPicker(providers)
    }

    /** Dipanggil saat pengguna memilih satu provider di dialog pemilih. */
    fun addProvider(activity: Activity, info: AppWidgetProviderInfo) {
        val id = widgetHostManager.allocateAppWidgetId()
        if (widgetHostManager.bindAppWidgetIdIfAllowed(id, info.provider)) {
            configureOrSave(id, info)
            return
        }
        pendingBindId = id
        pendingBindInfo = info
        val bindIntent = widgetHostManager.createBindIntent(id, info.provider)
        try {
            bindLauncher.launch(bindIntent)
        } catch (e: ActivityNotFoundException) {
            widgetHostManager.deleteAppWidgetId(id)
            pendingBindId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingBindInfo = null
            AppLogger.log("widget", "tambah widget: activity bind sistem tidak ditemukan")
            onError("Widget tidak dapat ditambahkan di perangkat ini")
        }
    }

    internal fun onBindResult(result: ActivityResult) {
        val id = pendingBindId
        val info = pendingBindInfo
        pendingBindId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingBindInfo = null
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || info == null) return
        if (result.resultCode == Activity.RESULT_OK) {
            configureOrSave(id, info)
        } else {
            widgetHostManager.deleteAppWidgetId(id)
            AppLogger.log("widget", "tambah widget: izin bind ditolak pengguna")
            onError("Widget tidak ditambahkan")
        }
    }

    internal fun onConfigureResult(result: ActivityResult) {
        val id = pendingConfigureId
        val info = pendingConfigureInfo
        pendingConfigureId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingConfigureInfo = null
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || info == null) return
        if (result.resultCode == Activity.RESULT_OK) {
            savePlacement(id, info)
        } else {
            widgetHostManager.deleteAppWidgetId(id)
            AppLogger.log("widget", "tambah widget: konfigurasi widget dibatalkan")
            onError("Widget tidak ditambahkan")
        }
    }

    /**
     * Bila provider punya activity konfigurasi, buka dulu; widget baru
     * tampil setelah konfigurasi selesai. Tanpa langkah ini widget yang
     * butuh konfigurasi hanya menampilkan placeholder "ketuk untuk
     * menyiapkan" (atau tidak tampil sama sekali).
     */
    private fun configureOrSave(id: Int, info: AppWidgetProviderInfo) {
        val configure = info.configure
        if (configure == null) {
            savePlacement(id, info)
            return
        }
        pendingConfigureId = id
        pendingConfigureInfo = info
        val configureIntent = widgetHostManager.createConfigureIntent(id, configure)
        try {
            configureLauncher.launch(configureIntent)
        } catch (e: ActivityNotFoundException) {
            widgetHostManager.deleteAppWidgetId(id)
            pendingConfigureId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingConfigureInfo = null
            AppLogger.log("widget", "tambah widget: activity konfigurasi tidak ditemukan")
            onError("Widget tidak dapat ditambahkan di perangkat ini")
        }
    }

    private fun savePlacement(id: Int, info: AppWidgetProviderInfo) {
        val size = WidgetSize.forMinHeight(info.minHeight)
        scope.launch {
            placementStore.addPlacement(
                WidgetPlacement(
                    appWidgetId = id,
                    providerPackage = info.provider.packageName,
                    providerClass = info.provider.className,
                    spanX = 4,
                    spanY = size.spanY
                )
            )
            AppLogger.log("widget", "widget ditambahkan")
            onAdded(id)
        }
    }
}

@Composable
fun rememberWidgetAddLauncher(
    widgetHostManager: WidgetHostManager,
    placementStore: WidgetPlacementStore,
    onShowPicker: (List<AppWidgetProviderInfo>) -> Unit = {},
    onError: (String) -> Unit = {},
    onAdded: (Int) -> Unit = {}
): WidgetAddLauncher {
    val scope = rememberCoroutineScope()
    val launcherHolder = remember { mutableStateOf<WidgetAddLauncher?>(null) }
    val bindLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        launcherHolder.value?.onBindResult(result)
    }
    val configureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        launcherHolder.value?.onConfigureResult(result)
    }
    return remember(widgetHostManager, placementStore, scope, bindLauncher, configureLauncher) {
        WidgetAddLauncher(
            widgetHostManager = widgetHostManager,
            placementStore = placementStore,
            scope = scope,
            onShowPicker = onShowPicker,
            onError = onError,
            onAdded = onAdded,
            bindLauncher = bindLauncher,
            configureLauncher = configureLauncher
        ).also { launcherHolder.value = it }
    }
}

/**
 * Dialog pemilih provider widget dalam aplikasi: satu baris per
 * provider terpasang (ikon + nama widget + nama aplikasi pemiliknya),
 * diurutkan alfabetis. Tidak bergantung pada activity picker sistem.
 */
@Composable
fun WidgetProviderPickerDialog(
    providers: List<AppWidgetProviderInfo>,
    onDismiss: () -> Unit,
    onSelect: (AppWidgetProviderInfo) -> Unit
) {
    val context = LocalContext.current
    val rows = remember(providers) {
        providers
            .sortedBy { it.loadLabel(context.packageManager).toString() }
            .map { info ->
                WidgetProviderRow(
                    info = info,
                    label = info.loadLabel(context.packageManager).toString(),
                    appName = providerAppName(context, info)
                )
            }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih widget") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
            ) {
                items(rows, key = { it.info.provider.flattenToString() }) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(row.info) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AndroidView(
                            factory = { viewContext ->
                                ImageView(viewContext).apply {
                                    setImageDrawable(
                                        row.info.loadIcon(
                                            viewContext,
                                            viewContext.resources.displayMetrics.densityDpi
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.size(40.dp)
                        )
                        Column(modifier = Modifier.padding(start = 12.dp)) {
                            Text(
                                text = row.label,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = row.appName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

private data class WidgetProviderRow(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appName: String
)

private fun providerAppName(context: Context, info: AppWidgetProviderInfo): String {
    return try {
        val appInfo = context.packageManager.getApplicationInfo(
            info.provider.packageName,
            0
        )
        context.packageManager.getApplicationLabel(appInfo).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        info.provider.packageName
    }
}
