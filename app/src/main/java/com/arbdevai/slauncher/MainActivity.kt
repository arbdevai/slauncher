package com.arbdevai.slauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.arbdevai.slauncher.core.glass.rememberGlassMode
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import com.arbdevai.slauncher.feature.updater.UpdateViewModel
import com.arbdevai.slauncher.ui.navigation.SlauncherNav
import com.arbdevai.slauncher.ui.settings.SettingsViewModel
import com.arbdevai.slauncher.ui.theme.LocalGlassBackdrop
import com.arbdevai.slauncher.ui.theme.LocalGlassMode
import com.arbdevai.slauncher.ui.theme.SlauncherTheme
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
            BackHandler(enabled = currentRoute != null && currentRoute != "home") {
                navController.navigate("home") {
                    popUpTo("home") { inclusive = true }
                    launchSingleTop = true
                }
            }

            // Lapisan backdrop dan mode kaca disediakan sekali di sini
            // untuk semua layar: dock, bilah pencarian, dan menu.
            val backdrop = rememberLayerBackdrop()
            val glassMode = rememberGlassMode(
                glassEnabled = settings.glassEnabled,
                powerSaver = settings.powerSaver
            )

            SlauncherTheme(themeMode = settings.themeMode) {
                CompositionLocalProvider(
                    LocalGlassMode provides glassMode,
                    LocalGlassBackdrop provides backdrop
                ) {
                    SlauncherNav(navController = navController)
                }
            }
        }
    }
}
