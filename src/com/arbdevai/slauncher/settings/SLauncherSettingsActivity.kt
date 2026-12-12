package com.arbdevai.slauncher.settings

import android.content.ComponentName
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.android.launcher3.R
import com.arbdevai.slauncher.theme.ThemePrefs

// Design tokens (android_mobile_ui_precision): spacing 4/8/12/16/24,
// screen margin 16, gap 12, radius 16, text levels 20/15/13/12,
// row 56dp, icon tile 36dp. Dark solid (consistent with drawer/menu,
// not navy), solid accent (system
// dynamic color, read-only), no navy, no decorative dots, no glass.
//
// Icon shape / accent / themed icons belong to the SYSTEM Wallpaper &
// style picker (proven working on LineageOS 21; it writes themed_icons
// through our GridCustomizationsProvider). This screen only links to it
// and adds what the system does not provide: icon packs.
private object T {
    val margin = 16.dp
    val gap = 12.dp
    val radius = 16.dp
    val row = 56.dp
    val tile = 36.dp
    val ink = Color(0xFFF2F2F2)
    val muted = Color(0xFFA8ADB3)
    val divider = Color(0xFF2E3236)
    val bg = Color(0xFF141619)
}

class SLauncherSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightStatusBars = false
        window.statusBarColor = android.graphics.Color.rgb(0x14, 0x16, 0x19)
        setContent { SettingsScreen() }
    }
}

private data class PackInfo(val pkg: String, val label: String, val icon: Bitmap?)

@Composable
private fun SettingsScreen() {
    val ctx = LocalContext.current
    val prefs = remember { ThemePrefs.prefs(ctx) }
    var pack by remember { mutableStateOf(ThemePrefs.iconPack(ctx)) }
    val packs = remember { discoverPacks(ctx.packageManager) }
    val accent = Color(ThemePrefs.accentColor(ctx))

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent, background = T.bg, surface = T.bg,
            onBackground = T.ink, onSurface = T.ink,
        )
    ) {
        Column(
            Modifier.fillMaxSize().background(T.bg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = T.margin)
        ) {
            Spacer(Modifier.height(24.dp))
            Text("Pengaturan SLauncher", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = T.ink)
            Text("Tema dan tampilan layar utama", fontSize = 13.sp, color = T.muted)
            Spacer(Modifier.height(24.dp))

            Section("Tampilan sistem")
            NavRow(
                "Wallpaper & gaya",
                "Bentuk ikon, warna, dan ikon bertema dari sistem",
                R.drawable.ic_palette, accent,
            ) {
                // Same picker as long-press home (OptionsPopupView).
                try {
                    ctx.startActivity(
                        Intent(Intent.ACTION_SET_WALLPAPER)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) {
                    Toast.makeText(ctx, "Pemilih wallpaper tidak ditemukan", Toast.LENGTH_SHORT)
                        .show()
                }
            }
            Spacer(Modifier.height(24.dp))

            Section("Paket ikon")
            PackRow("Bawaan", "Ikon asli aplikasi", null, pack.isEmpty(), accent) {
                pack = ""
                prefs.edit().putString(ThemePrefs.KEY_ICON_PACK, "").apply()
            }
            packs.forEach { p ->
                HorizontalDivider(color = T.divider)
                PackRow(p.label, p.pkg, p.icon, pack == p.pkg, accent) {
                    pack = p.pkg
                    prefs.edit().putString(ThemePrefs.KEY_ICON_PACK, p.pkg).apply()
                }
            }
            if (packs.isEmpty()) {
                Text(
                    "Belum ada paket ikon terpasang.",
                    fontSize = 13.sp, color = T.muted,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            Spacer(Modifier.height(24.dp))

            Section("Lainnya")
            NavRow(
                "Pengaturan lanjutan",
                "Badge notifikasi dan opsi bawaan",
                null, accent,
            ) {
                ctx.startActivity(
                    Intent().setComponent(
                        ComponentName(ctx, "com.android.launcher3.settings.SettingsActivity")
                    )
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = T.muted)
    Spacer(Modifier.height(T.gap))
}

@Composable
private fun IconTile(iconRes: Int?, accent: Color) {
    Box(
        Modifier.size(T.tile).clip(RoundedCornerShape(T.radius)).background(accent),
        contentAlignment = Alignment.Center,
    ) {
        if (iconRes != null) {
            Icon(
                painterResource(iconRes), null,
                tint = Color.White, modifier = Modifier.size(20.dp),
            )
        } else {
            Icon(
                Icons.Filled.Settings, null,
                tint = Color.White, modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun NavRow(
    title: String, sub: String, iconRes: Int?, accent: Color, onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(T.row).clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(iconRes, accent)
        Spacer(Modifier.width(T.gap))
        Column {
            Text(title, fontSize = 15.sp, color = T.ink)
            Text(sub, fontSize = 13.sp, color = T.muted)
        }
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
            IconTile(R.drawable.ic_apps, accent)
        }
        Spacer(Modifier.width(T.gap))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = T.ink)
            Text(sub, fontSize = 13.sp, color = T.muted, maxLines = 1)
        }
        if (selected) Icon(Icons.Filled.Check, null, tint = Color.White)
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
