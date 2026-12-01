package com.arbdevai.slauncher.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.arbdevai.slauncher.feature.diagnostics.DiagnosticsScreen
import com.arbdevai.slauncher.ui.drawer.DrawerScreen
import com.arbdevai.slauncher.ui.home.HomeScreen
import com.arbdevai.slauncher.ui.search.SearchScreen
import com.arbdevai.slauncher.ui.settings.SettingsScreen

/**
 * Navigasi utama Slauncher: home, drawer, search, settings,
 * diagnostics.
 *
 * Transisi vertikal (Wave 2): tidak ada lagi slide horizontal.
 * Drawer naik dari bawah saat dibuka dan turun kembali ke bawah
 * saat ditutup — baik saat kembali ke Home (pop) maupun saat
 * navigasi maju ke search/settings. Route lain (search, settings)
 * hanya fade, supaya arah geraknya tidak bertabrakan dengan drawer.
 */
@Composable
fun SlauncherNav(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = "home",
        modifier = modifier,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() }
    ) {
        composable("home") {
            HomeScreen(
                viewModel = hiltViewModel(),
                onOpenDrawer = { navController.navigate("drawer") },
                onOpenSearch = { navController.navigate("search") },
                onOpenSettings = { navController.navigate("settings") }
            )
        }
        composable(
            route = "drawer",
            enterTransition = {
                slideInVertically { height -> height } + fadeIn()
            },
            exitTransition = {
                slideOutVertically { height -> height } + fadeOut()
            },
            popEnterTransition = {
                slideInVertically { height -> height } + fadeIn()
            },
            popExitTransition = {
                slideOutVertically { height -> height } + fadeOut()
            }
        ) {
            DrawerScreen(
                viewModel = hiltViewModel(),
                onOpenSearch = { navController.navigate("search") },
                onOpenSettings = { navController.navigate("settings") },
                // v1.2.1 Bagian 1/4 (dikoreksi): drag ke bawah saat
                // daftar di paling atas menutup drawer
                // (DrawerCloseScrollConnection, ambang 72dp, hanya
                // drag — fling tidak pernah menutup, keputusan user
                // 05:56 WIB); back sistem tetap lewat pop back stack
                // bawaan NavHost.
                onCloseDrawer = { navController.popBackStack() }
            )
        }
        composable("search") {
            SearchScreen(viewModel = hiltViewModel())
        }
        composable("settings") {
            SettingsScreen(
                viewModel = hiltViewModel(),
                onOpenDiagnostics = { navController.navigate("diagnostics") }
            )
        }
        composable("diagnostics") {
            DiagnosticsScreen(
                viewModel = hiltViewModel(),
                onBack = { navController.popBackStack() }
            )
        }
    }
}
