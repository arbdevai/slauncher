package com.arbdevai.slauncher.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.android.launcher3.icons.LauncherIconProvider
import com.arbdevai.slauncher.theme.ThemePrefs

/**
 * Picker for the always-open folder panel: choose up to
 * [FolderWidgetProvider.MAX_APPS] apps, order = tap order.
 * Opened by the widget host on placement (configure) and by tapping
 * the panel background afterwards.
 */
class FolderWidgetConfigActivity : ComponentActivity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = false
        window.statusBarColor = android.graphics.Color.rgb(0x14, 0x16, 0x19)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(ThemePrefs.accentColor(this)),
                    background = Color(0xFF141619),
                    surface = Color(0xFF141619),
                    onBackground = Color(0xFFE8EAED),
                    onSurface = Color(0xFFE8EAED),
                )
            ) {
                FolderPicker(
                    initial = if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
                        emptyList()
                    } else {
                        FolderWidgetProvider.selectedApps(this, widgetId)
                    },
                    onSave = { apps -> save(apps) },
                )
            }
        }
    }

    private fun save(apps: List<ComponentName>) {
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            Toast.makeText(this, "Widget tidak valid", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        FolderWidgetProvider.saveApps(this, widgetId, apps)
        val mgr = AppWidgetManager.getInstance(this)
        FolderWidgetProvider.paint(this, mgr, widgetId)
        setResult(
            Activity.RESULT_OK,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        )
        finish()
    }
}

private data class AppEntry(
    val component: ComponentName,
    val label: String,
    val icon: Bitmap?,
)

@Composable
private fun FolderPicker(
    initial: List<ComponentName>,
    onSave: (List<ComponentName>) -> Unit,
) {
    val ctx = LocalContext.current
    val apps = remember { launchableApps(ctx) }
    var selected by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    val shown = if (query.isBlank()) apps else apps.filter {
        it.label.contains(query, ignoreCase = true)
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF141619)).padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            "Isi panel folder",
            fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE8EAED),
        )
        Text(
            "Pilih maksimal ${FolderWidgetProvider.MAX_APPS} aplikasi. " +
                "Panel tampil compact tanpa nama, hanya ikon. " +
                "Terpilih: ${selected.size}",
            fontSize = 13.sp, color = Color(0xFF9AA0A6),
        )
        Spacer(Modifier.height(12.dp))
        androidx.compose.material3.OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cari aplikasi") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(shown, key = { it.component.flattenToString() }) { app ->
                val checked = app.component in selected
                Row(
                    Modifier.fillMaxWidth()
                        .clickable {
                            selected = when {
                                checked -> selected - app.component
                                selected.size >= FolderWidgetProvider.MAX_APPS -> selected
                                else -> selected + app.component
                            }
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (app.icon != null) {
                        Image(
                            app.icon.asImageBitmap(), app.label,
                            Modifier.size(40.dp),
                        )
                    } else {
                        Spacer(Modifier.size(40.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        app.label, fontSize = 15.sp, color = Color(0xFFE8EAED),
                        modifier = Modifier.weight(1f),
                    )
                    if (checked) {
                        Text(
                            "${selected.indexOf(app.component) + 1}",
                            fontSize = 13.sp, color = Color(0xFF9AA0A6),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Checkbox(checked = checked, onCheckedChange = null)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { onSave(selected) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("Simpan", fontSize = 15.sp)
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun launchableApps(ctx: Context): List<AppEntry> {
    val pm = ctx.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = try {
        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
    } catch (e: Exception) {
        emptyList()
    }
    val provider = LauncherIconProvider(ctx)
    val dpi = ctx.resources.displayMetrics.densityDpi
    val byComponent = LinkedHashMap<ComponentName, AppEntry>()
    for (ri in resolved) {
        val comp = ComponentName(ri.activityInfo.packageName, ri.activityInfo.name)
        if (byComponent.containsKey(comp)) continue
        val icon = try {
            val d = provider.getIcon(ri.activityInfo, dpi)
            val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, 96, 96)
            d.draw(canvas)
            bmp
        } catch (e: Exception) {
            null
        }
        byComponent[comp] = AppEntry(
            comp,
            ri.loadLabel(pm)?.toString() ?: comp.packageName,
            icon,
        )
    }
    return byComponent.values.sortedBy { it.label.lowercase() }
}
