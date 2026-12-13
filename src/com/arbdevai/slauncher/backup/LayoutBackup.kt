package com.arbdevai.slauncher.backup

import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.BaseColumns
import android.util.Log
import com.android.launcher3.InvariantDeviceProfile
import com.android.launcher3.LauncherAppState
import com.android.launcher3.LauncherPrefs
import com.android.launcher3.LauncherSettings.Favorites
import com.android.launcher3.model.data.LauncherAppWidgetInfo
import com.arbdevai.slauncher.theme.ThemePrefs
import com.arbdevai.slauncher.widget.FolderWidgetProvider
import com.arbdevai.slauncher.widget.SummaryWidgetProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * SLauncher layout backup (own code). Format documented in README.
 *
 * Export reads the donor model directly: favorites table (home, dock,
 * folders, widgets) + workspaceScreens order + SLauncher/donor prefs.
 * appWidgetId is NOT portable across installs, so widgets export only
 * their provider; on import they are inserted with the donor restore
 * flags (FLAG_ID_NOT_VALID | FLAG_PROVIDER_NOT_READY | FLAG_UI_NOT_READY,
 * same as RestoreDbTask), so the loader allocates a new id and tries to
 * bind; if binding needs user consent the widget shows the donor
 * tap-to-setup UI instead of silently disappearing.
 *
 * Import validates format+version, auto-backs-up the current layout to
 * filesDir/last-layout-backup.json first, replaces favorites/screens in
 * one transaction, applies prefs/grid, then force-reloads the model.
 * The report names widgets whose provider app is not installed.
 */
object LayoutBackup {
    const val FORMAT = "slauncher-layout"
    const val VERSION = 1
    private const val AUTO_BACKUP = "last-layout-backup.json"

    class Parsed(val root: JSONObject) {
        val itemCount: Int get() = root.optJSONArray("items")?.length() ?: 0
        val gridLabel: String?
            get() = root.optJSONObject("grid")?.let {
                "${it.optInt("cols")} × ${it.optInt("rows")}"
            }
    }

    private fun db(ctx: Context): SQLiteDatabase =
        LauncherAppState.getInstance(ctx).model.modelDbController.db

    fun buildJson(ctx: Context): JSONObject {
        val idp = InvariantDeviceProfile.INSTANCE.get(ctx)
        val lp = LauncherPrefs.get(ctx)
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put(
            "grid", JSONObject()
                .put("name", LauncherPrefs.get(ctx).get(LauncherPrefs.GRID_NAME) ?: "")
                .put("rows", idp.numRows)
                .put("cols", idp.numColumns)
        )
        root.put(
            "prefs", JSONObject()
                .put("iconPack", ThemePrefs.iconPack(ctx))
                .put("iconStyle", ThemePrefs.iconStyle(ctx))
                .put("iconSizePercent", ThemePrefs.iconSizePercent(ctx))
                .put("drawerOpacityPercent", ThemePrefs.drawerOpacityPercent(ctx))
                .put("folderOpacityPercent", ThemePrefs.folderOpacityPercent(ctx))
                .put("widgetStyle", ThemePrefs.widgetStyle(ctx))
                .put("themedIcons", lp.get(LauncherPrefs.THEMED_ICONS))
                .put("twoLineLabels", lp.get(LauncherPrefs.ENABLE_TWOLINE_ALLAPPS_TOGGLE))
                .put(
                    "addIconToHome",
                    LauncherPrefs.getPrefs(ctx).getBoolean("pref_add_icon_to_home", true)
                )
                .put("allowRotation", lp.get(LauncherPrefs.ALLOW_ROTATION))
        )
        val db = db(ctx)
        // Donor DB v27 dropped the workspaceScreens table; screen order is
        // implicit in ascending desktop screen ids (see DatabaseHelper
        // upgrade case 27). Querying the old table was the export failure
        // proven in logcat: "no such table: workspaceScreens".
        val screens = JSONArray()
        db.query(
            true, Favorites.TABLE_NAME, arrayOf(Favorites.SCREEN),
            "${Favorites.CONTAINER} = ?", arrayOf(Favorites.CONTAINER_DESKTOP.toString()),
            null, null, Favorites.SCREEN, null,
        ).use { c -> while (c.moveToNext()) screens.put(c.getLong(0)) }
        root.put("screens", screens)

        val cols = arrayOf(
            BaseColumns._ID, Favorites.TITLE, Favorites.INTENT, Favorites.ITEM_TYPE,
            Favorites.CONTAINER, Favorites.SCREEN, Favorites.CELLX, Favorites.CELLY,
            Favorites.SPANX, Favorites.SPANY, Favorites.PROFILE_ID,
            Favorites.APPWIDGET_PROVIDER, Favorites.RANK, Favorites.OPTIONS,
            Favorites.APPWIDGET_SOURCE,
        )
        val items = JSONArray()
        db.query(Favorites.TABLE_NAME, cols, null, null, null, null, null).use { c ->
            while (c.moveToNext()) {
                val o = JSONObject()
                for (i in cols.indices) {
                    if (c.isNull(i)) continue
                    when (c.getType(i)) {
                        android.database.Cursor.FIELD_TYPE_INTEGER -> o.put(cols[i], c.getLong(i))
                        android.database.Cursor.FIELD_TYPE_FLOAT -> o.put(cols[i], c.getDouble(i))
                        else -> o.put(cols[i], c.getString(i))
                    }
                }
                items.put(o)
            }
        }
        root.put("items", items)
        return root
    }

    /** Returns null on success, or a user-facing error detail. */
    fun exportTo(ctx: Context, uri: Uri): String? = try {
        val text = buildJson(ctx).toString(2)
        val stream = ctx.contentResolver.openOutputStream(uri, "wt")
            ?: return "Penyimpanan menolak membuka file tujuan."
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        null
    } catch (e: Exception) {
        Log.e("SLauncherBackup", "export failed", e)
        e.message ?: e.javaClass.simpleName
    }

    fun parse(ctx: Context, uri: Uri): Parsed? {
        return try {
        val text = ctx.contentResolver.openInputStream(uri)?.use {
            it.readBytes().toString(Charsets.UTF_8)
        } ?: return null
        val root = JSONObject(text)
        if (root.optString("format") != FORMAT) return null
        if (root.optInt("version", -1) != VERSION) return null
        if (root.optJSONArray("items") == null) return null
        Parsed(root)
        } catch (e: Exception) {
            null
        }
    }

    /** Returns a user-facing report (Indonesian). */
    fun importParsed(ctx: Context, parsed: Parsed): String {
        // Auto-backup current layout first; abort import if that fails.
        try {
            File(ctx.filesDir, AUTO_BACKUP)
                .writeText(buildJson(ctx).toString(2), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e("SLauncherBackup", "auto-backup before import failed", e)
            return "Gagal mencadangkan layout sekarang (${e.message}), " +
                "pemulihan dibatalkan."
        }

        val root = parsed.root
        val items = root.optJSONArray("items") ?: JSONArray()
        val missingWidgets = mutableListOf<String>()
        var widgetCount = 0
        var restored = 0

        val db = db(ctx)
        db.beginTransaction()
        try {
            db.delete(Favorites.TABLE_NAME, null, null)
            // No workspaceScreens table since donor DB v27: desktop screen
            // ids on the favorites rows themselves carry the page order.
            for (i in 0 until items.length()) {
                val o = items.optJSONObject(i) ?: continue
                val v = ContentValues()
                fun putLong(key: String) {
                    if (o.has(key)) v.put(key, o.optLong(key))
                }
                fun putStr(key: String) {
                    if (o.has(key)) v.put(key, o.optString(key))
                }
                putLong(BaseColumns._ID)
                putStr(Favorites.TITLE)
                putStr(Favorites.INTENT)
                putLong(Favorites.ITEM_TYPE)
                putLong(Favorites.CONTAINER)
                putLong(Favorites.SCREEN)
                putLong(Favorites.CELLX)
                putLong(Favorites.CELLY)
                putLong(Favorites.SPANX)
                putLong(Favorites.SPANY)
                putLong(Favorites.PROFILE_ID)
                putStr(Favorites.APPWIDGET_PROVIDER)
                putLong(Favorites.RANK)
                putLong(Favorites.OPTIONS)
                putStr(Favorites.APPWIDGET_SOURCE)
                v.put(Favorites.MODIFIED, System.currentTimeMillis())
                if (o.optInt(Favorites.ITEM_TYPE) == Favorites.ITEM_TYPE_APPWIDGET) {
                    widgetCount++
                    // appWidgetId is not portable: donor restore path
                    // allocates + binds, or shows tap-to-setup.
                    v.put(Favorites.APPWIDGET_ID, -1)
                    v.put(
                        Favorites.RESTORED,
                        LauncherAppWidgetInfo.FLAG_ID_NOT_VALID or
                            LauncherAppWidgetInfo.FLAG_PROVIDER_NOT_READY or
                            LauncherAppWidgetInfo.FLAG_UI_NOT_READY
                    )
                    val provider = o.optString(Favorites.APPWIDGET_PROVIDER)
                    val cn = ComponentName.unflattenFromString(provider)
                    val installed = cn != null && try {
                        ctx.packageManager.getPackageInfo(cn.packageName, 0); true
                    } catch (e: Exception) {
                        false
                    }
                    if (!installed) {
                        missingWidgets.add(cn?.packageName ?: provider.ifEmpty { "widget" })
                    }
                } else {
                    v.put(Favorites.RESTORED, 0)
                }
                if (db.insert(Favorites.TABLE_NAME, null, v) >= 0) restored++
            }
            db.setTransactionSuccessful()
        } catch (e: Exception) {
            Log.e("SLauncherBackup", "import failed", e)
            return "Pemulihan gagal di tengah jalan (${e.message}); layout lama " +
                "tetap utuh karena transaksi dibatalkan."
        } finally {
            db.endTransaction()
        }

        // Prefs + grid (same sources of truth as settings screen).
        val lp = LauncherPrefs.get(ctx)
        root.optJSONObject("prefs")?.let { p ->
            ThemePrefs.prefs(ctx).edit()
                .putString(ThemePrefs.KEY_ICON_PACK, p.optString("iconPack", ""))
                .putString(ThemePrefs.KEY_ICON_STYLE, p.optString("iconStyle", ""))
                .putInt(
                    ThemePrefs.KEY_ICON_SIZE_PERCENT,
                    p.optInt(
                        "iconSizePercent", ThemePrefs.ICON_SIZE_DEFAULT_PERCENT
                    ).coerceIn(
                        ThemePrefs.ICON_SIZE_MIN_PERCENT,
                        ThemePrefs.ICON_SIZE_MAX_PERCENT
                    )
                )
                .putString(
                    ThemePrefs.KEY_WIDGET_STYLE,
                    p.optString("widgetStyle", ThemePrefs.WIDGET_STYLE_BENTO)
                )
                .putInt(
                    ThemePrefs.KEY_FOLDER_OPACITY_PERCENT,
                    p.optInt(
                        "folderOpacityPercent",
                        ThemePrefs.FOLDER_OPACITY_DEFAULT_PERCENT
                    ).coerceIn(
                        ThemePrefs.FOLDER_OPACITY_MIN_PERCENT,
                        ThemePrefs.FOLDER_OPACITY_MAX_PERCENT
                    )
                )
                .putInt(
                    ThemePrefs.KEY_DRAWER_OPACITY_PERCENT,
                    p.optInt(
                        "drawerOpacityPercent",
                        ThemePrefs.DRAWER_OPACITY_DEFAULT_PERCENT
                    ).coerceIn(
                        ThemePrefs.DRAWER_OPACITY_MIN_PERCENT,
                        ThemePrefs.DRAWER_OPACITY_MAX_PERCENT
                    )
                )
                .apply()
            if (p.has("themedIcons")) lp.put(LauncherPrefs.THEMED_ICONS, p.optBoolean("themedIcons"))
            if (p.has("twoLineLabels")) {
                lp.put(LauncherPrefs.ENABLE_TWOLINE_ALLAPPS_TOGGLE, p.optBoolean("twoLineLabels"))
            }
            if (p.has("addIconToHome")) {
                LauncherPrefs.getPrefs(ctx).edit()
                    .putBoolean("pref_add_icon_to_home", p.optBoolean("addIconToHome")).apply()
            }
            if (p.has("allowRotation")) {
                lp.put(LauncherPrefs.ALLOW_ROTATION, p.optBoolean("allowRotation"))
            }
        }
        val gridName = root.optJSONObject("grid")?.optString("name", "") ?: ""
        val idp = InvariantDeviceProfile.INSTANCE.get(ctx)
        if (gridName.isNotEmpty() &&
            idp.parseAllGridOptions(ctx).any { it.name == gridName }
        ) {
            idp.setCurrentGrid(ctx, gridName)
        } else {
            // Same grid: still re-init so restored iconSizePercent
            // applies immediately (setCurrentGrid does this itself).
            idp.onConfigChanged(ctx)
        }
        LauncherAppState.getInstance(ctx).model.forceReload()
        // Restored widget style applies to placed Ringkasan widgets.
        SummaryWidgetProvider.updateAll(ctx)
        FolderWidgetProvider.updateAll(ctx)

        val sb = StringBuilder()
        sb.append("$restored item dipulihkan.")
        if (widgetCount > 0) {
            sb.append("\n$widgetCount widget dipasang ulang; bila muncul " +
                "\"ketuk untuk menyiapkan\", ketuk widget itu untuk memberi izin.")
        }
        if (missingWidgets.isNotEmpty()) {
            sb.append("\nWidget dari aplikasi yang belum terpasang: " +
                missingWidgets.distinct().joinToString(", ") +
                ". Pasang aplikasinya lalu pulihkan lagi, atau hapus widgetnya.")
        }
        sb.append("\nLayout sebelum pemulihan tersimpan otomatis di " +
            "penyimpanan internal SLauncher ($AUTO_BACKUP).")
        return sb.toString()
    }
}
