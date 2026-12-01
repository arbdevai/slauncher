package com.arbdevai.slauncher.feature.widgets

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Membungkus [AppWidgetManager] dan [AppWidgetHost] untuk Home screen.
 *
 * Satu host dengan hostId tetap 1024. [startListening] aman dipanggil
 * berulang karena dijaga flag internal; panggil [stopListening] saat
 * area widget tidak lagi tampil.
 */
@Singleton
class WidgetHostManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val appWidgetManager = AppWidgetManager.getInstance(context)
    private val appWidgetHost = AppWidgetHost(context, HOST_ID)

    @Volatile
    private var listening = false

    fun startListening() {
        if (listening) return
        appWidgetHost.startListening()
        listening = true
    }

    fun stopListening() {
        if (!listening) return
        appWidgetHost.stopListening()
        listening = false
    }

    fun allocateAppWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteAppWidgetId(id: Int) {
        appWidgetHost.deleteAppWidgetId(id)
    }

    fun getProviders(): List<AppWidgetProviderInfo> = appWidgetManager.installedProviders

    fun getAppWidgetInfo(id: Int): AppWidgetProviderInfo? = appWidgetManager.getAppWidgetInfo(id)

    /**
     * Membuat host view untuk widget yang sudah ter-bind. Harus dipanggil
     * di Main thread karena membuat [android.view.View].
     *
     * @throws IllegalStateException bila tidak ada provider info untuk [id],
     * misalnya widget sudah dihapus provider-nya atau id sudah dihapus.
     */
    fun createHostView(id: Int): AppWidgetHostView {
        val info = getAppWidgetInfo(id)
            ?: throw IllegalStateException(
                "Tidak ada AppWidgetProviderInfo untuk appWidgetId=$id. " +
                    "Widget mungkin sudah dihapus atau id tidak lagi valid."
            )
        return appWidgetHost.createView(context, id, info)
    }

    fun bindAppWidgetIdIfAllowed(id: Int, provider: ComponentName): Boolean {
        return try {
            appWidgetManager.bindAppWidgetIdIfAllowed(id, provider)
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    /**
     * Meneruskan ukuran baru ke provider widget. Nilai dalam dp, sesuai
     * kontrak [AppWidgetManager.updateAppWidgetOptions].
     */
    fun updateWidgetSize(
        id: Int,
        minWidthDp: Int,
        minHeightDp: Int,
        maxWidthDp: Int,
        maxHeightDp: Int
    ) {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, minWidthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, minHeightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, maxWidthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, maxHeightDp)
        }
        appWidgetManager.updateAppWidgetOptions(id, options)
    }

    /**
     * Membangun intent sistem ACTION_APPWIDGET_BIND untuk [appWidgetId].
     * Dipakai pemanggil yang butuh hasil bind lewat ActivityResultLauncher.
     */
    fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, Bundle())
        }
    }

    /**
     * Mengirim intent ACTION_APPWIDGET_BIND lewat [Activity.startActivity].
     * Jalur ini tidak mengembalikan hasil bind ke pemanggil; pemanggil yang
     * butuh hasil harus memakai [createBindIntent] dengan
     * ActivityResultLauncher.
     *
     * @return true bila intent terkirim, false bila provider tidak lagi
     * tersedia, binding ternyata sudah diizinkan, atau tidak ada activity
     * sistem yang menangani intent.
     */
    fun launchBindFlow(activity: Activity, appWidgetId: Int, provider: ComponentName): Boolean {
        if (getAppWidgetInfo(appWidgetId) == null) return false
        if (bindAppWidgetIdIfAllowed(appWidgetId, provider)) return false
        return try {
            activity.startActivity(createBindIntent(appWidgetId, provider))
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    companion object {
        private const val HOST_ID = 1024
    }
}
