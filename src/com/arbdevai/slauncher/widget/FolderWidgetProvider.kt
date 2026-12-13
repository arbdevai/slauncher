package com.arbdevai.slauncher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import android.widget.RemoteViews
import com.android.launcher3.R
import com.android.launcher3.icons.LauncherIconProvider
import com.arbdevai.slauncher.theme.ThemePrefs
import org.json.JSONArray

/**
 * SLauncher Folder: panel folder selalu terbuka di home.
 *
 * User request (2026-12-13): folder tertutup terasa kuno; isi folder
 * harus langsung tampil seperti panel modern, compact TANPA label nama
 * aplikasi dan TANPA judul -- hanya ikon rapat di panel membulat.
 *
 * Why a widget and not the donor folder: a FolderInfo occupies one
 * grid cell (span 1x1); multi-cell workspace items in Launcher3 are
 * widgets/shortcuts, and forcing a folder to span cells would fight
 * drag, layout persistence and backup. A standard AppWidgetProvider
 * (same path as Ringkasan) is the clean mechanism: resize follows
 * the grid, contents are chosen per widget id in
 * [FolderWidgetConfigActivity], tapping an icon launches the app,
 * tapping the panel background reopens the picker.
 *
 * Icons render through LauncherIconProvider, so the user's selected
 * icon pack / built-in style applies exactly as on home. Panel
 * background is a bitmap (RemoteViews cannot tint a gradient):
 * bento-tile diagonal gradient, radius 26dp, dynamic-accent stroke,
 * alpha from the folder opacity setting.
 */
class FolderWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { paint(ctx, mgr, it) }
    }

    override fun onAppWidgetOptionsChanged(
        ctx: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        paint(ctx, mgr, id)
    }

    override fun onDeleted(ctx: Context, ids: IntArray) {
        val e = prefs(ctx).edit()
        ids.forEach { e.remove(keyApps(it)) }
        e.apply()
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_WALLPAPER_CHANGED) {
            updateAll(ctx)
        } else {
            super.onReceive(ctx, intent)
        }
    }

    companion object {
        private const val PREFS = "slauncher_folder_widget"
        const val MAX_APPS = 12

        fun prefs(ctx: Context) =
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        private fun keyApps(id: Int) = "apps_$id"

        fun selectedApps(ctx: Context, id: Int): List<ComponentName> {
            val raw = prefs(ctx).getString(keyApps(id), null) ?: return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull {
                    ComponentName.unflattenFromString(arr.optString(it))
                }
            } catch (e: Exception) {
                emptyList()
            }
        }

        fun saveApps(ctx: Context, id: Int, apps: List<ComponentName>) {
            val arr = JSONArray()
            apps.take(MAX_APPS).forEach { arr.put(it.flattenToString()) }
            prefs(ctx).edit().putString(keyApps(id), arr.toString()).apply()
        }

        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, FolderWidgetProvider::class.java))
                .forEach { paint(ctx, mgr, it) }
        }

        fun paint(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val opts = mgr.getAppWidgetOptions(id)
            val widthDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320)
                .coerceAtLeast(120)
            val heightDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 160)
                .coerceAtLeast(60)
            mgr.updateAppWidget(id, buildViews(ctx, id, widthDp, heightDp))
        }

        private fun buildViews(
            ctx: Context, id: Int, widthDp: Int, heightDp: Int
        ): RemoteViews {
            val views = RemoteViews(ctx.packageName, R.layout.widget_folder)
            views.setImageViewBitmap(
                R.id.folder_bg, panelBitmap(ctx, widthDp, heightDp)
            )
            // Tapping panel background edits contents; icon cells below
            // consume their own taps.
            val configIntent = Intent(ctx, FolderWidgetConfigActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            views.setOnClickPendingIntent(
                R.id.folder_root,
                PendingIntent.getActivity(
                    ctx, id * 1000, configIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            // Skip uninstalled apps honestly: they stay in storage (so
            // reinstalling brings them back) but are not drawn.
            val pm = ctx.packageManager
            val apps = selectedApps(ctx, id).filter { comp ->
                try {
                    pm.getActivityInfo(comp, 0); true
                } catch (e: Exception) {
                    false
                }
            }
            if (apps.isEmpty()) {
                val empty = RemoteViews(ctx.packageName, R.layout.widget_folder_empty)
                views.addView(R.id.folder_container, empty)
                return views
            }

            // Compact: columns follow panel width (~72dp per icon cell),
            // never more columns than apps, so the panel stays tight.
            val cols = minOf(apps.size, maxOf(2, widthDp / 72)).coerceAtMost(6)
            val iconProvider = LauncherIconProvider(ctx)
            val dpi = ctx.resources.displayMetrics.densityDpi
            apps.withIndex().chunked(cols).forEach { rowApps ->
                val row = RemoteViews(ctx.packageName, R.layout.widget_folder_row)
                rowApps.forEach { (index, comp) ->
                    val cell = RemoteViews(ctx.packageName, R.layout.widget_folder_cell)
                    val bmp = try {
                        val info = pm.getActivityInfo(comp, 0)
                        drawableBitmap(iconProvider.getIcon(info, dpi), 144)
                    } catch (e: Exception) {
                        null
                    }
                    if (bmp != null) cell.setImageViewBitmap(R.id.folder_cell_icon, bmp)
                    val launch = Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER)
                        .setComponent(comp)
                        .addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                        )
                    cell.setOnClickPendingIntent(
                        R.id.folder_cell_root,
                        PendingIntent.getActivity(
                            ctx, id * 1000 + 1 + index, launch,
                            PendingIntent.FLAG_UPDATE_CURRENT or
                                PendingIntent.FLAG_IMMUTABLE
                        )
                    )
                    row.addView(R.id.folder_row_root, cell)
                }
                views.addView(R.id.folder_container, row)
            }
            return views
        }

        private fun drawableBitmap(
            d: android.graphics.drawable.Drawable?, size: Int
        ): Bitmap? {
            if (d == null) return null
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, size, size)
            d.draw(canvas)
            return bmp
        }

        /** Bento-tile surface: diagonal gradient, radius 26dp, accent
         *  stroke, alpha from the folder opacity setting. */
        private fun panelBitmap(ctx: Context, widthDp: Int, heightDp: Int): Bitmap {
            val density = ctx.resources.displayMetrics.density
            val w = (widthDp * density).toInt().coerceIn(120, 900)
            val h = (heightDp * density).toInt().coerceIn(80, 700)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val alpha = Math.round(255f * ThemePrefs.folderOpacityPercent(ctx) / 100f)
            fun c(rgb: Int) = (rgb and 0x00FFFFFF) or (alpha shl 24)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.shader = LinearGradient(
                0f, h.toFloat(), w.toFloat(), 0f,
                intArrayOf(c(0x2A2E33), c(0x1B1E22), c(0x121417)),
                null, Shader.TileMode.CLAMP
            )
            val radius = 26f * density
            val rect = RectF(1f, 1f, w - 1f, h - 1f)
            canvas.drawRoundRect(rect, radius, radius, paint)
            val accent = ThemePrefs.accentColor(ctx)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = maxOf(1f, density)
            paint.color = (accent and 0x00FFFFFF) or (0x59 shl 24)
            canvas.drawRoundRect(rect, radius, radius, paint)
            return bmp
        }
    }
}
