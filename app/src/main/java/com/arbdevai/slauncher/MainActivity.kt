package com.arbdevai.slauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.arbdevai.slauncher.ui.navigation.SlauncherNav
import com.arbdevai.slauncher.ui.settings.SettingsViewModel
import com.arbdevai.slauncher.ui.theme.SlauncherTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val navController = rememberNavController()
            val currentRoute = navController
                .currentBackStackEntryAsState().value?.destination?.route

            // Tombol kembali di layar selain Home kembali ke Home.
            // Di Home, BackHandler nonaktif sehingga sistem yang menangani.
            BackHandler(enabled = currentRoute != null && currentRoute != "home") {
                navController.navigate("home") {
                    popUpTo("home") { inclusive = true }
                    launchSingleTop = true
                }
            }

            SlauncherTheme(themeMode = settings.themeMode) {
                SlauncherNav(navController = navController)
            }
        }
    }
}
