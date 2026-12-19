package com.arbdevai.slauncher.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.VectorDrawable
import android.os.Bundle
import android.provider.Settings
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowRight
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.android.launcher3.InvariantDeviceProfile
import com.android.launcher3.LauncherPrefs
import com.android.launcher3.R
import com.android.launcher3.notification.NotificationListener
import com.android.launcher3.util.SettingsCache
import com.arbdevai.slauncher.backup.LayoutBackup
import com.arbdevai.slauncher.theme.BuiltinIconStyles
import com.arbdevai.slauncher.theme.ThemePrefs
import com.arbdevai.slauncher.theme.WallpaperBlur
import com.arbdevai.slauncher.update.SLauncherUpdater
import com.arbdevai.slauncher.widget.SummaryWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Design tokens (android_mobile_ui_precision): spacing 4/8/12/16/24,
// screen margin 16, gap 12, radius 16, text levels 20/15/13/12,
// row 56dp, icon tile 36dp. Dark solid #141619 (consistent with
// drawer/menu, not navy), solid accent (system dynamic color,
// read-only), no decorative dots, no glass.
//
// Sources of truth (audited, no duplicates):
// - Icon shape/accent: SYSTEM Wallpaper & style picker.
// - Themed (mono) icons: LauncherPrefs.THEMED_ICONS — the same pref the
//   system picker writes via GridCustomizationsProvider; toggling here
//   and in the picker stay in sync.
// - Grid: InvariantDeviceProfile GRID_NAME via setCurrentGrid — the same
//   path GridCustomizationsProvider uses for the system picker.
// - Badge: Settings.Secure notification_badging (system-owned, cannot be
//   written by a normal app) + NotificationListener access. This screen
//   shows real status and deep-links to the correct system page.
// - Two-line drawer labels / add-icon / rotation: donor prefs with real
//   consumers in core.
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
    // Solid per-category tile colors (system accent read grey on the
    // user's wallpaper; white icons stay readable on all of these).
    val catTampilan = Color(0xFF0E7C86)
    val catGrid = Color(0xFF1A73E8)
    val catHome = Color(0xFFE8710A)
    val catBackup = Color(0xFF188038)
    val catLainnya = Color(0xFF7B1FA2)
}

private enum class Page(val title: String, val sub: String) {
    HOME("Pengaturan SLauncher", "Tema, layar utama, dan cadangan layout"),
    TAMPILAN("Tampilan", "Wallpaper, gaya, dan ikon bertema"),
    GRID("Grid & paket ikon", "Ukuran grid dan paket ikon"),
    LAYAR("Layar utama", "Notifikasi, label, dan perilaku home"),
    CADANGAN("Cadangan layout", "Simpan dan pulihkan layout"),
    LAINNYA("Lainnya", "Opsi bawaan Launcher3"),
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
    val launcherPrefs = remember { LauncherPrefs.get(ctx) }
    var pack by remember { mutableStateOf(ThemePrefs.iconPack(ctx)) }
    var style by remember { mutableStateOf(ThemePrefs.iconStyle(ctx)) }
    var iconSizePercent by remember {
        mutableIntStateOf(ThemePrefs.iconSizePercent(ctx))
    }
    var widgetStyle by remember { mutableStateOf(ThemePrefs.widgetStyle(ctx)) }
    var drawerOpacity by remember {
        mutableIntStateOf(ThemePrefs.drawerOpacityPercent(ctx))
    }
    var folderOpacity by remember {
        mutableIntStateOf(ThemePrefs.folderOpacityPercent(ctx))
    }
    var folderAlwaysOpen by remember {
        mutableStateOf(ThemePrefs.folderAlwaysOpen(ctx))
    }
    val packs = remember { discoverPacks(ctx.packageManager) }
    // Real installed apps as preview samples; previews render through
    // the same BuiltinIconStyles engine as home/drawer icons.
    val samples = remember { sampleAppComponents(ctx) }
    fun selectStyle(id: String) {
        style = id
        pack = ""
        prefs.edit()
            .putString(ThemePrefs.KEY_ICON_STYLE, id)
            .putString(ThemePrefs.KEY_ICON_PACK, "")
            .apply()
    }
    fun selectPack(pkg: String) {
        pack = pkg
        style = ""
        prefs.edit()
            .putString(ThemePrefs.KEY_ICON_PACK, pkg)
            .putString(ThemePrefs.KEY_ICON_STYLE, "")
            .apply()
    }
    val accent = Color(ThemePrefs.accentColor(ctx))

    var mono by remember { mutableStateOf(launcherPrefs.get(LauncherPrefs.THEMED_ICONS)) }
    var twoLine by remember {
        mutableStateOf(launcherPrefs.get(LauncherPrefs.ENABLE_TWOLINE_ALLAPPS_TOGGLE))
    }
    var addIcon by remember {
        mutableStateOf(LauncherPrefs.getPrefs(ctx).getBoolean("pref_add_icon_to_home", true))
    }
    var rotation by remember { mutableStateOf(launcherPrefs.get(LauncherPrefs.ALLOW_ROTATION)) }

    val idp = remember { InvariantDeviceProfile.INSTANCE.get(ctx) }
    val gridOptions = remember { idp.parseAllGridOptions(ctx) }
    var gridName by remember {
        mutableStateOf(
            gridOptions.firstOrNull {
                it.numRows == idp.numRows && it.numColumns == idp.numColumns
            }?.name ?: ""
        )
    }

    // Badge status is re-read on every recomposition trigger below.
    var badgeTick by remember { mutableIntStateOf(0) }
    val badgeOn = remember(badgeTick) {
        SettingsCache.INSTANCE.get(ctx).getValue(SettingsCache.NOTIFICATION_BADGING_URI)
    }
    val listenerOn = remember(badgeTick) { isListenerEnabled(ctx) }

    var page by remember { mutableStateOf(Page.HOME) }
    BackHandler(enabled = page != Page.HOME) { page = Page.HOME }
    var pendingImport by remember { mutableStateOf<LayoutBackup.Parsed?>(null) }
    var importReport by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val error = LayoutBackup.exportTo(ctx, uri)
            Toast.makeText(
                ctx,
                if (error == null) "Layout tersimpan"
                else "Gagal menyimpan layout: $error",
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    // Ringkasan widget weather: coarse location only. Status is
    // re-read after the permission dialog via locTick.
    var locTick by remember { mutableIntStateOf(0) }
    val locGranted = remember(locTick) {
        SummaryWidgetProvider.hasLocationPermission(ctx)
    }
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        locTick++
        if (granted) {
            SummaryWidgetProvider.updateAll(ctx)
            Toast.makeText(ctx, "Lokasi cuaca diizinkan", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                ctx, "Tanpa izin, widget tetap tampil tanpa cuaca",
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    // Kaca buram (blur wallpaper) v0.5.17: status re-read on every
    // resume (returning from the system all-files-access page) and
    // polled briefly while the blur bitmap is being prepared.
    var blurTick by remember { mutableIntStateOf(0) }
    val blurStatus = remember(blurTick) {
        WallpaperBlur.ensure(ctx)
        WallpaperBlur.status(ctx)
    }
    DisposableEffect(ctx) {
        val activity = ctx as? ComponentActivity
        val observer = object : androidx.lifecycle.DefaultLifecycleObserver {
            override fun onResume(owner: androidx.lifecycle.LifecycleOwner) {
                blurTick++
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    LaunchedEffect(blurStatus) {
        if (blurStatus == WallpaperBlur.Status.PREPARING) {
            delay(700)
            blurTick++
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val parsed = LayoutBackup.parse(ctx, uri)
            if (parsed == null) {
                Toast.makeText(ctx, "File bukan cadangan SLauncher yang valid", Toast.LENGTH_LONG)
                    .show()
            } else {
                pendingImport = parsed
            }
        }
    }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (page != Page.HOME) {
                    Icon(
                        Icons.Filled.ArrowBack, "Kembali", tint = T.ink,
                        modifier = Modifier.size(24.dp).clickable { page = Page.HOME },
                    )
                    Spacer(Modifier.width(T.gap))
                }
                Column {
                    Text(page.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = T.ink)
                    Text(page.sub, fontSize = 13.sp, color = T.muted)
                }
            }
            Spacer(Modifier.height(24.dp))

            if (page == Page.HOME) {
                CategoryRow("Tampilan", "Wallpaper, gaya, ikon bertema",
                    R.drawable.ic_palette, T.catTampilan) { page = Page.TAMPILAN }
                HorizontalDivider(color = T.divider)
                CategoryRow("Grid & paket ikon", "Ukuran grid, paket ikon",
                    R.drawable.ic_apps, T.catGrid) { page = Page.GRID }
                HorizontalDivider(color = T.divider)
                CategoryRow("Layar utama", "Notifikasi, label drawer, rotasi",
                    R.drawable.ic_select_windows, T.catHome) { page = Page.LAYAR }
                HorizontalDivider(color = T.divider)
                CategoryRow("Cadangan layout", "Simpan dan pulihkan layout",
                    R.drawable.ic_pin, T.catBackup) { page = Page.CADANGAN }
                HorizontalDivider(color = T.divider)
                CategoryRow("Lainnya", "Opsi bawaan Launcher3",
                    R.drawable.ic_setting, T.catLainnya) { page = Page.LAINNYA }
            }

            if (page == Page.TAMPILAN) {
            Section("Tampilan")
            NavRow(
                "Wallpaper & gaya",
                "Bentuk ikon dan warna dari sistem",
                R.drawable.ic_palette, T.catTampilan,
            ) {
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
            HorizontalDivider(color = T.divider)
            ToggleRow(
                "Ikon bertema",
                "Ikon monokrom mengikuti warna sistem",
                R.drawable.ic_visibility, T.catTampilan, mono,
            ) { v ->
                mono = v
                launcherPrefs.put(LauncherPrefs.THEMED_ICONS, v)
            }
            Spacer(Modifier.height(24.dp))
            Section("Kaca buram (blur wallpaper)")
            Text(
                when (blurStatus) {
                    WallpaperBlur.Status.ACTIVE ->
                        "Aktif · dock, tombol Cari, folder, widget " +
                            "Ringkasan + Arus, latar drawer, dan menu " +
                            "tekan lama memakai wallpaper buram"
                    WallpaperBlur.Status.PREPARING ->
                        "Izin aktif · sedang menyiapkan efek buram…"
                    WallpaperBlur.Status.ENGINE_WALLPAPER ->
                        "Wallpaper engine terdeteksi · blur tidak bisa " +
                            "mengambil gambarnya, kaca tetap bening"
                    WallpaperBlur.Status.UNAVAILABLE ->
                        "Izin aktif, tapi wallpaper belum terbaca · " +
                            "kaca tetap bening"
                    WallpaperBlur.Status.NO_PERMISSION ->
                        "Belum aktif · perlu izin akses semua file"
                },
                fontSize = 15.sp, color = T.ink,
            )
            Text(
                when (blurStatus) {
                    WallpaperBlur.Status.ENGINE_WALLPAPER ->
                        "Wallpaper yang sedang jalan dirender engine " +
                            "(live wallpaper), jadi gambarnya tidak bisa " +
                            "diambil untuk diburamkan. Izin akses semua " +
                            "file tidak akan mengaktifkan blur selama " +
                            "engine ini aktif. Ganti ke wallpaper gambar " +
                            "diam lewat Wallpaper & gaya kalau mau efek " +
                            "buram; kaca tetap bening seperti sekarang."
                    else ->
                        "Efek kaca buram membaca wallpaper gambar diam " +
                            "kamu lalu memburamkannya sekali untuk latar " +
                            "dock, tombol Cari, folder, widget " +
                            "Ringkasan + Arus, drawer, dan menu tekan " +
                            "lama. Android hanya " +
                            "mengizinkan itu dengan izin akses semua file " +
                            "(izin luas). SLauncher hanya memakainya " +
                            "membaca wallpaper; gambarnya tidak diunggah " +
                            "atau dibagikan. Tanpa izin, kaca tetap bening."
                },
                fontSize = 13.sp, color = T.muted,
            )
            Spacer(Modifier.height(T.gap))
            Button(onClick = {
                // System all-files-access page for this package.
                val opened = try {
                    ctx.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            android.net.Uri.parse("package:" + ctx.packageName),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    true
                } catch (e: Exception) {
                    false
                }
                if (!opened) {
                    try {
                        ctx.startActivity(
                            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                        Toast.makeText(
                            ctx, "Halaman izin tidak ditemukan",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }) {
                Text(
                    when (blurStatus) {
                        WallpaperBlur.Status.ACTIVE,
                        WallpaperBlur.Status.PREPARING,
                        WallpaperBlur.Status.UNAVAILABLE ->
                            "Kelola izin akses semua file"
                        else -> "Izinkan akses semua file"
                    }
                )
            }
            Spacer(Modifier.height(24.dp))
            Section("Latar drawer")
            Text(
                "Kepekatan latar $drawerOpacity%",
                fontSize = 15.sp, color = T.ink,
            )
            Text(
                "Makin kecil makin tembus wallpaper; minimal 40% agar label tetap terbaca. " +
                    "Saat kaca buram aktif, slider ini mengatur kepekatan tint di atas blur drawer",
                fontSize = 13.sp, color = T.muted,
            )
            Slider(
                value = drawerOpacity.toFloat(),
                onValueChange = { drawerOpacity = it.toInt() },
                onValueChangeFinished = {
                    // Read at every All Apps state transition, so it
                    // applies on the next drawer open, no restart.
                    prefs.edit()
                        .putInt(ThemePrefs.KEY_DRAWER_OPACITY_PERCENT, drawerOpacity)
                        .apply()
                    Toast.makeText(
                        ctx, "Latar drawer $drawerOpacity% diterapkan",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                valueRange = ThemePrefs.DRAWER_OPACITY_MIN_PERCENT.toFloat()..
                    ThemePrefs.DRAWER_OPACITY_MAX_PERCENT.toFloat(),
                steps = 11,
            )
            Row(Modifier.fillMaxWidth()) {
                Text("40%", fontSize = 12.sp, color = T.muted)
                Spacer(Modifier.weight(1f))
                Text("100%", fontSize = 12.sp, color = T.muted)
            }
            Spacer(Modifier.height(24.dp))
            Section("Folder")
            ToggleRow(
                "Folder selalu terbuka",
                "Folder tampil sebagai panel besar tanpa nama, ukuran mengikuti isi",
                R.drawable.ic_apps, T.catTampilan, folderAlwaysOpen,
            ) { v ->
                folderAlwaysOpen = v
                prefs.edit()
                    .putBoolean(ThemePrefs.KEY_FOLDER_ALWAYS_OPEN, v)
                    .apply()
            }
            Text(
                "Kepekatan latar folder $folderOpacity%",
                fontSize = 15.sp, color = T.ink,
            )
            Text(
                "Untuk panel folder selalu terbuka dan folder popup; " +
                    "makin kecil makin tembus wallpaper",
                fontSize = 13.sp, color = T.muted,
            )
            Slider(
                value = folderOpacity.toFloat(),
                onValueChange = { folderOpacity = it.toInt() },
                onValueChangeFinished = {
                    prefs.edit()
                        .putInt(ThemePrefs.KEY_FOLDER_OPACITY_PERCENT, folderOpacity)
                        .apply()
                    // Popup folder reads the setting on every open; the
                    // always-open panel repaints on next model reload.
                    Toast.makeText(
                        ctx, "Latar folder $folderOpacity% diterapkan",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                valueRange = ThemePrefs.FOLDER_OPACITY_MIN_PERCENT.toFloat()..
                    ThemePrefs.FOLDER_OPACITY_MAX_PERCENT.toFloat(),
                steps = 14,
            )
            Row(Modifier.fillMaxWidth()) {
                Text("25% kaca", fontSize = 12.sp, color = T.muted)
                Spacer(Modifier.weight(1f))
                Text("100%", fontSize = 12.sp, color = T.muted)
            }
            Text(
                "Folder di home langsung tampil terbuka; seret aplikasi " +
                    "masuk atau keluar seperti folder biasa. Folder di dock " +
                    "tetap popup.",
                fontSize = 13.sp, color = T.muted,
            )
            Spacer(Modifier.height(24.dp))
            Section("Widget Ringkasan")
            NavRow(
                "Lokasi untuk cuaca widget",
                if (locGranted) "Diizinkan · ketuk untuk mengelola izin"
                else "Belum diizinkan · ketuk untuk mengizinkan",
                R.drawable.ic_location, T.catTampilan,
            ) {
                if (locGranted) {
                    // Revoking is a system decision; deep-link there.
                    try {
                        ctx.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:" + ctx.packageName),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (e: Exception) {
                        Toast.makeText(
                            ctx, "Halaman izin tidak ditemukan",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                } else {
                    locationLauncher.launch(
                        android.Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                }
            }
            HorizontalDivider(color = T.divider)
            Text(
                "Gaya widget",
                fontSize = 15.sp, color = T.ink,
            )
            Text(
                "Warna aksen mengikuti wallpaper",
                fontSize = 13.sp, color = T.muted,
            )
            listOf(
                Triple(ThemePrefs.WIDGET_STYLE_BENTO, "Bento",
                    "Empat ubin: jam, cuaca, baterai, suhu") to R.drawable.ic_widget,
                Triple(ThemePrefs.WIDGET_STYLE_CLASSIC, "Klasik",
                    "Satu kartu seperti versi sebelumnya") to R.drawable.ic_select_windows,
                Triple(ThemePrefs.WIDGET_STYLE_DUO, "Dua Ubin",
                    "Ubin jam besar dan ubin cuaca") to R.drawable.ic_split_vertical,
                Triple(ThemePrefs.WIDGET_STYLE_STRIP, "Strip",
                    "Satu baris ramping: jam, cuaca, baterai") to R.drawable.ic_two_lines,
            ).forEachIndexed { i, (item, icon) ->
                if (i > 0) HorizontalDivider(color = T.divider)
                SelectRow(item.second, item.third, icon, T.catTampilan,
                    widgetStyle == item.first) {
                    if (widgetStyle != item.first) {
                        widgetStyle = item.first
                        prefs.edit()
                            .putString(ThemePrefs.KEY_WIDGET_STYLE, item.first)
                            .apply()
                        // Applies to already-placed widgets immediately.
                        SummaryWidgetProvider.updateAll(ctx)
                        Toast.makeText(
                            ctx, "Gaya widget ${item.second} diterapkan",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
            Text(
                "Tambah widget: tekan lama home → Widget → SLauncher Ringkasan",
                fontSize = 13.sp, color = T.muted,
            )
            }

            if (page == Page.GRID) {
            Section("Ukuran grid")
            gridOptions.forEachIndexed { i, opt ->
                if (i > 0) HorizontalDivider(color = T.divider)
                SelectRow(
                    if (opt.numColumns == 4 && opt.numRows == 4)
                        "4 × 4 · Preview" else "${opt.numColumns} × ${opt.numRows}",
                    when {
                        opt.name == gridName -> "Dipakai sekarang"
                        opt.numColumns == 4 && opt.numRows == 4 ->
                            "Ikon besar ala preview, drawer 4 kolom"
                        else -> "Ketuk untuk memakai"
                    },
                    R.drawable.ic_apps, T.catGrid, opt.name == gridName,
                ) {
                    if (opt.name != gridName) {
                        gridName = opt.name
                        idp.setCurrentGrid(ctx, opt.name)
                        Toast.makeText(
                            ctx, "Grid ${opt.numColumns} × ${opt.numRows} diterapkan",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
            Text(
                "Layout tiap grid tersimpan terpisah: pindah ke 4 × 4 " +
                    "mulai dari layout bawaan grid itu, dan balik ke " +
                    "5 × 5 layout lamamu utuh seperti semula.",
                fontSize = 13.sp, color = T.muted,
            )
            Spacer(Modifier.height(24.dp))

            Section("Ukuran ikon")
            Text(
                "$iconSizePercent% dari ukuran grid",
                fontSize = 15.sp, color = T.ink,
            )
            Text(
                "Berlaku di layar utama, dock, dan drawer",
                fontSize = 13.sp, color = T.muted,
            )
            Slider(
                value = iconSizePercent.toFloat(),
                onValueChange = { iconSizePercent = it.toInt() },
                onValueChangeFinished = {
                    // Grid stays the base-size source of truth; the
                    // percent only scales it in InvariantDeviceProfile.
                    // onConfigChanged re-inits the grid and notifies
                    // Launcher (same path as setCurrentGrid), so the
                    // new size applies without a manual restart.
                    prefs.edit()
                        .putInt(ThemePrefs.KEY_ICON_SIZE_PERCENT, iconSizePercent)
                        .apply()
                    idp.onConfigChanged(ctx)
                    Toast.makeText(
                        ctx, "Ukuran ikon $iconSizePercent% diterapkan",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                valueRange = ThemePrefs.ICON_SIZE_MIN_PERCENT.toFloat()..
                    ThemePrefs.ICON_SIZE_MAX_PERCENT.toFloat(),
                steps = 11,
            )
            Row(Modifier.fillMaxWidth()) {
                Text("80%", fontSize = 12.sp, color = T.muted)
                Spacer(Modifier.weight(1f))
                Text("110%", fontSize = 12.sp, color = T.muted)
                Spacer(Modifier.weight(1f))
                Text("140%", fontSize = 12.sp, color = T.muted)
            }
            Spacer(Modifier.height(24.dp))

            Section("Gaya ikon bawaan")
            // Before/after proof for the main style, rendered from
            // real installed apps through the same engine.
            Text("Sebelum", fontSize = 12.sp, color = T.muted)
            Spacer(Modifier.height(4.dp))
            PreviewStrip(rememberPreviewBitmaps(ctx, samples, ""))
            Spacer(Modifier.height(8.dp))
            Text("Sesudah S Fresh", fontSize = 12.sp, color = T.muted)
            Spacer(Modifier.height(4.dp))
            PreviewStrip(rememberPreviewBitmaps(ctx, samples, BuiltinIconStyles.STYLE_FRESH))
            Spacer(Modifier.height(T.gap))
            StyleRow(
                "Bawaan", "Ikon asli aplikasi tanpa polesan",
                rememberPreviewBitmaps(ctx, samples, ""),
                style.isEmpty() && pack.isEmpty(),
            ) { selectStyle("") }
            HorizontalDivider(color = T.divider)
            StyleRow(
                "S Fresh", "Ikon asli lebih cerah, tile bersih konsisten",
                rememberPreviewBitmaps(ctx, samples, BuiltinIconStyles.STYLE_FRESH),
                style == BuiltinIconStyles.STYLE_FRESH,
            ) { selectStyle(BuiltinIconStyles.STYLE_FRESH) }
            HorizontalDivider(color = T.divider)
            StyleRow(
                "S Volt", "Tile gelap, glyph lime",
                rememberPreviewBitmaps(ctx, samples, BuiltinIconStyles.STYLE_VOLT),
                style == BuiltinIconStyles.STYLE_VOLT,
            ) { selectStyle(BuiltinIconStyles.STYLE_VOLT) }
            HorizontalDivider(color = T.divider)
            StyleRow(
                "S Mono", "Tile terang, glyph hitam",
                rememberPreviewBitmaps(ctx, samples, BuiltinIconStyles.STYLE_MONO),
                style == BuiltinIconStyles.STYLE_MONO,
            ) { selectStyle(BuiltinIconStyles.STYLE_MONO) }
            HorizontalDivider(color = T.divider)
            StyleRow(
                "S Warna", "Tile warna dominan aplikasi, glyph putih",
                rememberPreviewBitmaps(ctx, samples, BuiltinIconStyles.STYLE_WARNA),
                style == BuiltinIconStyles.STYLE_WARNA,
            ) { selectStyle(BuiltinIconStyles.STYLE_WARNA) }
            Spacer(Modifier.height(24.dp))

            Section("Paket ikon eksternal")
            if (packs.isEmpty()) {
                Text(
                    "Belum ada paket ikon terpasang.",
                    fontSize = 13.sp, color = T.muted,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            packs.forEachIndexed { i, p ->
                if (i > 0) HorizontalDivider(color = T.divider)
                PackRow(p.label, p.pkg, p.icon, pack == p.pkg, T.catGrid) {
                    selectPack(p.pkg)
                }
            }
            }

            if (page == Page.LAYAR) {
            Section("Layar utama")
            NavRow(
                "Titik notifikasi",
                when {
                    !badgeOn -> "Mati di pengaturan sistem"
                    !listenerOn -> "Perlu izin akses notifikasi"
                    else -> "Aktif"
                },
                R.drawable.ic_touch, T.catHome,
            ) {
                badgeTick++
                val intent = if (badgeOn && !listenerOn) {
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                } else {
                    Intent("android.settings.NOTIFICATION_SETTINGS")
                }
                try {
                    ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) {
                    Toast.makeText(ctx, "Pengaturan notifikasi tidak ditemukan", Toast.LENGTH_SHORT)
                        .show()
                }
            }
            HorizontalDivider(color = T.divider)
            ToggleRow(
                "Label drawer 2 baris",
                "Nama aplikasi panjang tidak terpotong",
                R.drawable.ic_two_lines, T.catHome, twoLine,
            ) { v ->
                twoLine = v
                launcherPrefs.put(LauncherPrefs.ENABLE_TWOLINE_ALLAPPS_TOGGLE, v)
                idp.onConfigChanged(ctx)
            }
            HorizontalDivider(color = T.divider)
            ToggleRow(
                "Tambah ikon aplikasi baru",
                "Aplikasi baru langsung ke layar utama",
                R.drawable.ic_install_no_shadow, T.catHome, addIcon,
            ) { v ->
                addIcon = v
                LauncherPrefs.getPrefs(ctx).edit()
                    .putBoolean("pref_add_icon_to_home", v).apply()
            }
            HorizontalDivider(color = T.divider)
            ToggleRow(
                "Putar layar utama",
                "Ikuti rotasi perangkat",
                R.drawable.ic_split_horizontal, T.catHome, rotation,
            ) { v ->
                rotation = v
                launcherPrefs.put(LauncherPrefs.ALLOW_ROTATION, v)
            }
            }

            if (page == Page.CADANGAN) {
            Section("Cadangan layout")
            NavRow(
                "Simpan layout",
                "Home, dock, folder, widget, dan tema",
                R.drawable.ic_pin, T.catBackup,
            ) {
                val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                exportLauncher.launch("slauncher-layout-$stamp.json")
            }
            HorizontalDivider(color = T.divider)
            NavRow(
                "Pulihkan layout",
                "Layout sekarang dicadangkan dulu otomatis",
                R.drawable.ic_widget, T.catBackup,
            ) {
                importLauncher.launch(arrayOf("application/json", "*/*"))
            }
            }

            if (page == Page.LAINNYA) {
            Section("Pembaruan")
            UpdateSection()
            Spacer(Modifier.height(24.dp))
            Section("Lainnya")
            NavRow(
                "Pengaturan lanjutan",
                "Opsi bawaan Launcher3",
                R.drawable.ic_setting, T.catLainnya,
            ) {
                ctx.startActivity(
                    Intent().setComponent(
                        ComponentName(ctx, "com.android.launcher3.settings.SettingsActivity")
                    )
                )
            }
            }
            Spacer(Modifier.height(32.dp))
        }

        pendingImport?.let { parsed ->
            AlertDialog(
                onDismissRequest = { pendingImport = null },
                title = { Text("Pulihkan layout?") },
                text = {
                    Text(
                        "Cadangan berisi ${parsed.itemCount} item" +
                            (parsed.gridLabel?.let { ", grid $it" } ?: "") +
                            ". Layout sekarang dicadangkan otomatis dan bisa " +
                            "dipulihkan dari file cadangan terakhir."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingImport = null
                        importReport = LayoutBackup.importParsed(ctx, parsed)
                        // Refresh visible state after import.
                        pack = ThemePrefs.iconPack(ctx)
                        style = ThemePrefs.iconStyle(ctx)
                        mono = launcherPrefs.get(LauncherPrefs.THEMED_ICONS)
                        twoLine = launcherPrefs.get(LauncherPrefs.ENABLE_TWOLINE_ALLAPPS_TOGGLE)
                        badgeTick++
                    }) { Text("Pulihkan") }
                },
                dismissButton = {
                    TextButton(onClick = { pendingImport = null }) { Text("Batal") }
                },
            )
        }
        importReport?.let { report ->
            AlertDialog(
                onDismissRequest = { importReport = null },
                title = { Text("Hasil pemulihan") },
                text = { Text(report) },
                confirmButton = {
                    TextButton(onClick = { importReport = null }) { Text("OK") }
                },
            )
        }
    }
}

/**
 * In-app update (GitHub Releases). Auto-checks quietly when this
 * section first appears; never touches home. Download is streamed
 * with progress and the APK is verified (package, higher
 * versionCode, same signing certificate) before install is offered.
 */
@Composable
private fun UpdateSection() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val installed = remember { SLauncherUpdater.installedVersionName(ctx) }
    var state by remember { mutableStateOf<SLauncherUpdater.State>(SLauncherUpdater.State.Idle) }

    fun check() {
        if (state is SLauncherUpdater.State.Checking ||
            state is SLauncherUpdater.State.Downloading
        ) return
        state = SLauncherUpdater.State.Checking
        scope.launch { state = SLauncherUpdater.check(ctx) }
    }
    // Quiet auto-check on opening this page.
    LaunchedEffect(Unit) { check() }

    Row(
        Modifier.fillMaxWidth().height(T.row),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(R.drawable.ic_update, T.catLainnya)
        Spacer(Modifier.width(T.gap))
        Column(Modifier.weight(1f)) {
            Text("SLauncher $installed", fontSize = 15.sp, color = T.ink)
            Text(
                when (val s = state) {
                    is SLauncherUpdater.State.Idle -> "Versi terpasang"
                    is SLauncherUpdater.State.Checking -> "Memeriksa pembaruan…"
                    is SLauncherUpdater.State.UpToDate -> "Sudah versi terbaru"
                    is SLauncherUpdater.State.Available ->
                        "Versi ${s.versionName} tersedia"
                    is SLauncherUpdater.State.Downloading ->
                        "Mengunduh ${(s.progress * 100).toInt()}%"
                    is SLauncherUpdater.State.ReadyToInstall ->
                        "Versi ${s.versionName} siap dipasang"
                    is SLauncherUpdater.State.Error -> s.message
                },
                fontSize = 13.sp,
                color = if (state is SLauncherUpdater.State.Error) {
                    Color(0xFFF28B82)
                } else T.muted,
            )
        }
    }

    when (val s = state) {
        is SLauncherUpdater.State.Available -> {
            if (s.notes.isNotBlank()) {
                Text(
                    s.notes.take(500),
                    fontSize = 13.sp, color = T.muted,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            Button(onClick = {
                state = SLauncherUpdater.State.Downloading(0f, 0L, s.assetSize)
                scope.launch {
                    state = SLauncherUpdater.download(ctx, s) { state = it }
                }
            }) { Text("Unduh & pasang") }
        }
        is SLauncherUpdater.State.Downloading -> {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { s.progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "${s.downloadedBytes / 1_000_000} dari " +
                    "${s.totalBytes / 1_000_000} MB",
                fontSize = 12.sp, color = T.muted,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        is SLauncherUpdater.State.ReadyToInstall -> {
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                if (SLauncherUpdater.canRequestPackageInstalls(ctx)) {
                    try {
                        SLauncherUpdater.triggerInstall(ctx, s.apkFile)
                    } catch (e: Exception) {
                        state = SLauncherUpdater.State.Error(
                            "Gagal membuka pemasang: ${e.message}"
                        )
                    }
                } else {
                    Toast.makeText(
                        ctx,
                        "Izinkan pemasangan dari SLauncher, lalu ketuk Pasang lagi",
                        Toast.LENGTH_LONG,
                    ).show()
                    SLauncherUpdater.openInstallPermissionSettings(ctx)
                }
            }) { Text("Pasang versi ${s.versionName}") }
        }
        is SLauncherUpdater.State.Checking -> {
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator(Modifier.size(24.dp))
        }
        else -> {
            Spacer(Modifier.height(8.dp))
            Button(onClick = { check() }) { Text("Cek pembaruan") }
        }
    }
}

private fun isListenerEnabled(ctx: Context): Boolean {
    val enabled = try {
        Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners")
    } catch (e: SecurityException) {
        null
    } ?: return false
    val mine = ComponentName(ctx, NotificationListener::class.java)
    return enabled.contains(mine.flattenToString()) ||
        enabled.contains(mine.flattenToShortString())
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
            // painterResource hanya menerima VectorDrawable/raster;
            // adaptive-icon dan layer drawable melempar
            // IllegalArgumentException (crash v0.3.0: ic_launcher_home).
            // Render non-vector lewat ImageView platform supaya tipe
            // drawable apa pun tidak bisa menjatuhkan layar setting.
            val ctx = LocalContext.current
            val drawable = remember(iconRes) {
                ContextCompat.getDrawable(ctx, iconRes)
            }
            if (drawable is VectorDrawable) {
                Icon(
                    painterResource(iconRes), null,
                    tint = Color.White, modifier = Modifier.size(20.dp),
                )
            } else {
                AndroidView(
                    factory = { c ->
                        ImageView(c).apply {
                            setImageDrawable(drawable)
                            setColorFilter(android.graphics.Color.WHITE)
                        }
                    },
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            Icon(
                Icons.Filled.Settings, null,
                tint = Color.White, modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CategoryRow(
    title: String, sub: String, iconRes: Int, color: Color, onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(T.row).clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(iconRes, color)
        Spacer(Modifier.width(T.gap))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = T.ink)
            Text(sub, fontSize = 13.sp, color = T.muted, maxLines = 1)
        }
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = T.muted)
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
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = T.ink)
            Text(sub, fontSize = 13.sp, color = T.muted, maxLines = 1)
        }
    }
}

@Composable
private fun ToggleRow(
    title: String, sub: String, iconRes: Int?, accent: Color,
    checked: Boolean, onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(T.row).clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(iconRes, accent)
        Spacer(Modifier.width(T.gap))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = T.ink)
            Text(sub, fontSize = 13.sp, color = T.muted, maxLines = 1)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SelectRow(
    title: String, sub: String, iconRes: Int?, accent: Color,
    selected: Boolean, onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(T.row).clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(iconRes, accent)
        Spacer(Modifier.width(T.gap))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = T.ink)
            Text(sub, fontSize = 13.sp, color = T.muted, maxLines = 1)
        }
        if (selected) Icon(Icons.Filled.Check, null, tint = Color.White)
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

@Composable
private fun PreviewStrip(bitmaps: List<Bitmap>) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        bitmaps.forEach { bmp ->
            Image(bmp.asImageBitmap(), null, Modifier.size(40.dp))
        }
    }
}

@Composable
private fun StyleRow(
    title: String, sub: String, previews: List<Bitmap>,
    selected: Boolean, onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = T.ink)
            Text(sub, fontSize = 13.sp, color = T.muted, maxLines = 1)
            Spacer(Modifier.height(8.dp))
            PreviewStrip(previews)
        }
        if (selected) Icon(Icons.Filled.Check, null, tint = Color.White)
    }
}

@Composable
private fun rememberPreviewBitmaps(
    ctx: Context, samples: List<ComponentName>, styleId: String,
): List<Bitmap> = remember(samples, styleId) {
    samples.mapNotNull { comp ->
        try {
            val base = ctx.packageManager.getActivityIcon(comp)
            val styled = BuiltinIconStyles.applyStyle(styleId, base, comp.packageName)
            val bmp = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            styled.setBounds(0, 0, 144, 144)
            styled.draw(canvas)
            bmp
        } catch (e: Exception) {
            null
        }
    }
}

/** Up to 4 recognizable installed launcher apps for icon previews. */
private fun sampleAppComponents(ctx: Context): List<ComponentName> {
    val pm = ctx.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = try {
        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
    } catch (e: Exception) {
        emptyList()
    }
    val byPackage = LinkedHashMap<String, ComponentName>()
    for (ri in resolved) {
        val pkg = ri.activityInfo.packageName
        if (!byPackage.containsKey(pkg)) {
            byPackage[pkg] = ComponentName(pkg, ri.activityInfo.name)
        }
    }
    val preferred = listOf(
        "whatsapp", "chrome", "youtube", "instagram", "telegram",
        "spotify", "gmail", "maps", "camera", "settings",
    )
    val picked = mutableListOf<ComponentName>()
    for (key in preferred) {
        val hit = byPackage.entries.firstOrNull { it.key.contains(key) }
        if (hit != null && hit.value !in picked) picked.add(hit.value)
        if (picked.size == 4) break
    }
    for (comp in byPackage.values) {
        if (picked.size == 4) break
        if (comp !in picked) picked.add(comp)
    }
    return picked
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
