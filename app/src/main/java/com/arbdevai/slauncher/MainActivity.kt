package com.arbdevai.slauncher

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import com.arbdevai.slauncher.feature.updater.UpdateViewModel
import com.arbdevai.slauncher.ui.drawer.DrawerCloseRequest
import com.arbdevai.slauncher.ui.navigation.SlauncherNav
import com.arbdevai.slauncher.ui.settings.SettingsViewModel
import com.arbdevai.slauncher.ui.theme.SlauncherTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Wallpaper sistem digambar OS di belakang jendela
        // (v1.2.0 Bagian 5/6): aplikasi biasa TIDAK BISA lagi membaca
        // wallpaper sistem langsung — mulai Android 13 getDrawable /
        // getWallpaperFile mengembalikan wallpaper bawaan yang salah,
        // dan mulai Android 14 keduanya selalu melempar
        // SecurityException (dok. resmi WallpaperManager; hanya
        // pemegang MANAGE_EXTERNAL_STORAGE yang masih bisa). Satu-satunya
        // cara menampilkan wallpaper sistem (statis maupun live) adalah
        // FLAG_SHOW_WALLPAPER + latar jendela transparan — cara yang
        // dipakai semua launcher (dok. getDrawable sendiri menunjuk ke
        // flag ini). WallpaperBackground menggambar bitmap sendiri bila
        // ada, atau tidak menggambar apa-apa (transparan) bila wallpaper
        // digambar sistem, jadi flag ini aman dinyalakan permanen:
        // sumber bawaan / gambar sendiri tetap menutupinya dengan
        // bitmap opak mereka.
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        enableEdgeToEdge()
        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val updateViewModel: UpdateViewModel = hiltViewModel()
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val navController = rememberNavController()
            val currentRoute = navController
                .currentBackStackEntryAsState().value?.destination?.route

            // Sekali saat aplikasi dibuka: jadwalkan cek berkala harian dan
            // cek update diam-diam di background (tidak memblokir startup,
            // tidak memaksa update; hasilnya hanya tercatat untuk Settings).
            LaunchedEffect(Unit) {
                updateViewModel.startupCheck()
            }

            // Navigasi layar utama dicatat secukupnya (bukan tiap
            // scroll/rekomposisi): drawer, pencarian, pengaturan.
            // Diagnostik dicatat sendiri oleh DiagnosticsViewModel.
            LaunchedEffect(currentRoute) {
                when (currentRoute) {
                    "drawer" -> AppLogger.log("navigasi", "Drawer dibuka.")
                    "search" -> AppLogger.log("navigasi", "Pencarian dibuka.")
                    "settings" -> AppLogger.log("navigasi", "Pengaturan dibuka.")
                }
            }

            // Tombol kembali di layar selain Home kembali ke Home.
            // Di Home, BackHandler nonaktif sehingga sistem yang menangani.
            // v1.4.2 Bagian 1/4: back di drawer TIDAK pop langsung —
            // DrawerCloseRequest meminta DrawerScreen memainkan
            // slide-turun manual dulu (300ms); popBackStack terjadi
            // sebagai aksi final di sana, tepat sekali (penjaga
            // closing di DrawerScreen mengabaikan permintaan ganda).
            BackHandler(enabled = currentRoute != null && currentRoute != "home") {
                if (currentRoute == "drawer") {
                    DrawerCloseRequest.request()
                } else {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            SlauncherTheme(themeMode = settings.themeMode) {
                SlauncherNav(navController = navController)
            }
        }
    }
}
