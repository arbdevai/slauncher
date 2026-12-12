package com.arbdevai.slauncher.settings

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.android.launcher3.LauncherPrefs
import com.arbdevai.slauncher.theme.ThemePrefs

// Design tokens (android_mobile_ui_precision): spacing 4/8/12/16/24,
// screen margin 16, gap 12, radius 16, text levels 20/15/13/12,
// row 56dp, icon tile 36dp. Light solid white, solid accent, no navy.
private object T {
    val margin = 16.dp
    val gap = 12.dp
    val radius = 16.dp
    val row = 56.dp
    val tile = 36.dp
    val ink = Color(0xFF1B1B1F)
    val muted = Color(0xFF5F6368)
    val divider = Color(0xFFE3E5E8)
    val tileBg = Color(0xFFF1F3F4)
}

class SLauncherSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = true
        window.statusBarColor = android.graphics.Color.WHITE
        setContent { SettingsScreen { finish() } }
    }
}

private data class PackInfo(val pkg: String, val label: String, val icon: Bitmap?)

@Composable
private fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ThemePrefs.prefs(ctx) }
    var shape by remember { mutableStateOf(ThemePrefs.shape(ctx)) }
    var dynamic by remember { mutableStateOf(ThemePrefs.accentDynamic(ctx)) }
    var accent by remember { mutableIntStateOf(ThemePrefs.accentColor(ctx)) }
    var themed by remember {
        mutableStateOf(LauncherPrefs.get(ctx).get(LauncherPrefs.THEMED_ICONS))
    }
    var pack by remember { mutableStateOf(ThemePrefs.iconPack(ctx)) }
    val packs = remember { discoverPacks(ctx.packageManager) }
    val accentColor = Color(accent)

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = accentColor, background = Color.White, surface = Color.White,
            onBackground = T.ink, onSurface = T.ink,
        )
    ) {
        Column(
            Modifier.fillMaxSize().background(Color.White)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = T.margin)
        ) {
            Spacer(Modifier.height(24.dp))
            Text("Pengaturan SLauncher", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = T.ink)
            Text("Tema dan tampilan layar utama", fontSize = 13.sp, color = T.muted)
            Spacer(Modifier.height(24.dp))

            Section("Bentuk ikon", Icons.Filled.Star)
            val shapes = listOf(
                ThemePrefs.SHAPE_CIRCLE to "Lingkaran",
                ThemePrefs.SHAPE_SQUIRCLE to "Squircle",
                ThemePrefs.SHAPE_ROUNDED to "Kotak membulat",
                ThemePrefs.SHAPE_TEARDROP to "Tetesan",
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(T.gap)) {
                shapes.forEach { (key, label) ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(T.radius))
                            .border(
                                if (shape == key) 2.dp else 1.dp,
                                if (shape == key) accentColor else T.divider,
                                RoundedCornerShape(T.radius),
                            )
                            .clickable {
                                shape = key
                                prefs.edit().putString(ThemePrefs.KEY_SHAPE, key).apply()
                            }
                            .padding(vertical = T.gap),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ShapePreview(key, accentColor)
                        Spacer(Modifier.height(8.dp))
                        Text(label, fontSize = 12.sp, color = T.ink)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))

            Section("Warna aksen", Icons.Filled.Star)
            SwitchRow("Ikuti wallpaper", "Warna sistem dari wallpaper", dynamic, accentColor) {
                dynamic = it
                prefs.edit().putBoolean(ThemePrefs.KEY_ACCENT_DYNAMIC, it).apply()
                accent = ThemePrefs.accentColor(ctx)
            }
            if (!dynamic) {
                val colors = listOf(
                    0xFF1A73E8, 0xFF0B8043, 0xFFE8710A, 0xFFD93025,
                    0xFF9334E6, 0xFF00838F, 0xFFF9AB00, 0xFF3C4043,
                ).map { it.toInt() }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    colors.forEach { c ->
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(Color(c))
                                .border(
                                    if (accent == c) 3.dp else 0.dp,
                                    if (accent == c) T.ink else Color.Transparent, CircleShape,
                                )
                                .clickable {
                                    accent = c
                                    prefs.edit().putInt(ThemePrefs.KEY_ACCENT_COLOR, c).apply()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (accent == c) Icon(
                                Icons.Filled.Check, null, tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))

            Section("Ikon", Icons.Filled.Settings)
            SwitchRow(
                "Ikon bertema", "Ikon monokrom mengikuti warna aksen", themed, accentColor,
            ) {
                themed = it
                LauncherPrefs.get(ctx).put(LauncherPrefs.THEMED_ICONS to it)
            }
            HorizontalDivider(color = T.divider)
            PackRow("Bawaan", "Ikon asli aplikasi", null, pack.isEmpty(), accentColor) {
                pack = ""
                prefs.edit().putString(ThemePrefs.KEY_ICON_PACK, "").apply()
            }
            packs.forEach { p ->
                HorizontalDivider(color = T.divider)
                PackRow(p.label, p.pkg, p.icon, pack == p.pkg, accentColor) {
                    pack = p.pkg
                    prefs.edit().putString(ThemePrefs.KEY_ICON_PACK, p.pkg).apply()
                }
            }
            if (packs.isEmpty()) {
                Text(
                    "Belum ada icon pack terpasang. Pasang icon pack dari Play Store, " +
                        "lalu kembali ke sini.",
                    fontSize = 13.sp, color = T.muted,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            Spacer(Modifier.height(24.dp))

            Section("Lainnya", Icons.Filled.Settings)
            Row(
                Modifier.fillMaxWidth().height(T.row).clickable {
                    ctx.startActivity(
                        Intent().setComponent(
                            ComponentName(ctx, "com.android.launcher3.settings.SettingsActivity")
                        )
                    )
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconTile(Icons.Filled.Settings, accentColor)
                Spacer(Modifier.width(T.gap))
                Column {
                    Text("Pengaturan lanjutan", fontSize = 15.sp, color = T.ink)
                    Text("Badge notifikasi dan opsi bawaan", fontSize = 13.sp, color = T.muted)
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Section(title: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = T.muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = T.muted)
    }
    Spacer(Modifier.height(T.gap))
}

@Composable
private fun IconTile(icon: ImageVector, accent: Color) {
    Box(
        Modifier.size(T.tile).clip(RoundedCornerShape(12.dp)).background(T.tileBg),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun SwitchRow(
    title: String, sub: String, checked: Boolean, accent: Color,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(T.row),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Icons.Filled.Star, accent)
        Spacer(Modifier.width(T.gap))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = T.ink)
            Text(sub, fontSize = 13.sp, color = T.muted)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = accent),
        )
    }
}

@Composable
private fun PackRow(
    title: String, sub: String, icon: Bitmap?, selected: Boolean, accent: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(T.row).clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Image(icon.asImageBitmap(), null, Modifier.size(T.tile))
        } else {
            IconTile(Icons.Filled.Settings, accent)
        }
        Spacer(Modifier.width(T.gap))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = T.ink)
            Text(sub, fontSize = 13.sp, color = T.muted, maxLines = 1)
        }
        if (selected) Icon(Icons.Filled.Check, null, tint = accent)
    }
}

@Composable
private fun ShapePreview(shape: String, accent: Color) {
    ComposeCanvas(Modifier.size(40.dp)) {
        val path = ThemePrefs.shapePath(
            shape, RectF(0f, 0f, size.width, size.height)
        )
        drawContext.canvas.nativeCanvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(
                    255,
                    (accent.red * 255).toInt(),
                    (accent.green * 255).toInt(),
                    (accent.blue * 255).toInt(),
                )
            },
        )
    }
}

private fun discoverPacks(pm: PackageManager): List<PackInfo> {
    val intents = listOf(
        Intent("org.adw.launcher.THEMES"),
        Intent("com.gau.go.launcherex.theme"),
        Intent(Intent.ACTION_MAIN).addCategory("com.anddoes.launcher.THEME"),
    )
    val seen = LinkedHashMap<String, PackInfo>()
    for (intent in intents) {
        val resolved = try {
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        } catch (e: Exception) {
            emptyList()
        }
        for (ri in resolved) {
            val pkg = ri.activityInfo.packageName
            if (seen.containsKey(pkg)) continue
            val label = ri.loadLabel(pm)?.toString() ?: pkg
            val bmp = try {
                val d = pm.getApplicationIcon(pkg)
                val b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                val c = Canvas(b)
                d.setBounds(0, 0, 96, 96)
                d.draw(c)
                b
            } catch (e: Exception) {
                null
            }
            seen[pkg] = PackInfo(pkg, label, bmp)
        }
    }
    return seen.values.toList()
}
