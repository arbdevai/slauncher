package com.arbdevai.slauncher.feature.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Launcher penambah widget lewat pemilih provider DALAM aplikasi
 * (lihat [WidgetProviderPickerSheet]).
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

    /** Dipanggil saat pengguna memilih satu provider di pemilih widget. */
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
