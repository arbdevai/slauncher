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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Launcher penambah widget lewat picker sistem (ACTION_APPWIDGET_PICK).
 *
 * Alur: alokasi id -> picker sistem -> bila binding langsung diizinkan,
 * placement langsung disimpan; bila tidak, intent ACTION_APPWIDGET_BIND
 * dikirim lewat launcher kedua dan placement baru disimpan bila hasilnya OK.
 * Setiap kegagalan di tengah jalan menghapus id yang sudah dialokasi,
 * sehingga tidak ada id yatim dan tidak ada crash.
 *
 * Catatan: hasil bind harus diamati lewat ActivityResultLauncher, jadi
 * langkah bind memakai [WidgetHostManager.createBindIntent] yang intent-nya
 * identik dengan yang dikirim [WidgetHostManager.launchBindFlow].
 * [WidgetHostManager.launchBindFlow] memakai startActivity biasa sehingga
 * tidak bisa mengembalikan hasil ke pemanggil.
 */
class WidgetAddLauncher internal constructor(
    private val widgetHostManager: WidgetHostManager,
    private val placementStore: WidgetPlacementStore,
    private val scope: CoroutineScope,
    private val onAdded: (Int) -> Unit,
    private val pickLauncher: ActivityResultLauncher<Intent>,
    private val bindLauncher: ActivityResultLauncher<Intent>
) {

    private var pendingActivity: Activity? = null
    private var pendingPickId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingBindId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingBindInfo: AppWidgetProviderInfo? = null

    fun addWidget(activity: Activity) {
        pendingActivity = activity
        val id = widgetHostManager.allocateAppWidgetId()
        pendingPickId = id
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        }
        try {
            pickLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            widgetHostManager.deleteAppWidgetId(id)
            pendingPickId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
    }

    internal fun onPickResult(result: ActivityResult) {
        val pickedId = result.data
            ?.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
            ?.takeIf { it != AppWidgetManager.INVALID_APPWIDGET_ID }
            ?: pendingPickId
        pendingPickId = AppWidgetManager.INVALID_APPWIDGET_ID
        if (result.resultCode != Activity.RESULT_OK ||
            pickedId == AppWidgetManager.INVALID_APPWIDGET_ID
        ) {
            if (pickedId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                widgetHostManager.deleteAppWidgetId(pickedId)
            }
            return
        }
        val info = widgetHostManager.getAppWidgetInfo(pickedId)
        if (info == null) {
            widgetHostManager.deleteAppWidgetId(pickedId)
            return
        }
        if (widgetHostManager.bindAppWidgetIdIfAllowed(pickedId, info.provider)) {
            savePlacement(pickedId, info)
            return
        }
        if (pendingActivity == null) {
            widgetHostManager.deleteAppWidgetId(pickedId)
            return
        }
        pendingBindId = pickedId
        pendingBindInfo = info
        val bindIntent = widgetHostManager.createBindIntent(pickedId, info.provider)
        try {
            bindLauncher.launch(bindIntent)
        } catch (e: ActivityNotFoundException) {
            widgetHostManager.deleteAppWidgetId(pickedId)
            pendingBindId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingBindInfo = null
        }
    }

    internal fun onBindResult(result: ActivityResult) {
        val id = pendingBindId
        val info = pendingBindInfo
        pendingBindId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingBindInfo = null
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || info == null) return
        if (result.resultCode == Activity.RESULT_OK) {
            savePlacement(id, info)
        } else {
            widgetHostManager.deleteAppWidgetId(id)
        }
    }

    private fun savePlacement(id: Int, info: AppWidgetProviderInfo) {
        scope.launch {
            placementStore.addPlacement(
                WidgetPlacement(
                    appWidgetId = id,
                    providerPackage = info.provider.packageName,
                    providerClass = info.provider.className,
                    spanX = 4,
                    spanY = 2
                )
            )
            onAdded(id)
        }
    }
}

@Composable
fun rememberWidgetAddLauncher(
    widgetHostManager: WidgetHostManager,
    placementStore: WidgetPlacementStore,
    onAdded: (Int) -> Unit = {}
): WidgetAddLauncher {
    val scope = rememberCoroutineScope()
    val launcherHolder = remember { mutableStateOf<WidgetAddLauncher?>(null) }
    val pickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        launcherHolder.value?.onPickResult(result)
    }
    val bindLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        launcherHolder.value?.onBindResult(result)
    }
    return remember(widgetHostManager, placementStore, scope, pickLauncher, bindLauncher) {
        WidgetAddLauncher(
            widgetHostManager = widgetHostManager,
            placementStore = placementStore,
            scope = scope,
            onAdded = onAdded,
            pickLauncher = pickLauncher,
            bindLauncher = bindLauncher
        ).also { launcherHolder.value = it }
    }
}
