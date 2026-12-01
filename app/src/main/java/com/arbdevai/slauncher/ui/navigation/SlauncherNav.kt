package com.arbdevai.slauncher.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.arbdevai.slauncher.ui.drawer.DrawerScreen
import com.arbdevai.slauncher.ui.home.HomeScreen
import com.arbdevai.slauncher.ui.search.SearchScreen
import com.arbdevai.slauncher.ui.settings.SettingsScreen

/**
 * Navigasi utama Slauncher: home, drawer, search, settings.
 * Transisi antar layar: slide horizontal + fade.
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
        enterTransition = {
            slideInHorizontally { width -> width } + fadeIn()
        },
        exitTransition = {
            slideOutHorizontally { width -> -width } + fadeOut()
        },
        popEnterTransition = {
            slideInHorizontally { width -> -width } + fadeIn()
        },
        popExitTransition = {
            slideOutHorizontally { width -> width } + fadeOut()
        }
    ) {
        composable("home") {
            HomeScreen(
                viewModel = hiltViewModel(),
                onOpenDrawer = { navController.navigate("drawer") },
                onOpenSearch = { navController.navigate("search") }
            )
        }
        composable("drawer") {
            DrawerScreen(
                viewModel = hiltViewModel(),
                onOpenSearch = { navController.navigate("search") },
                onOpenSettings = { navController.navigate("settings") }
            )
        }
        composable("search") {
            SearchScreen(viewModel = hiltViewModel())
        }
        composable("settings") {
            SettingsScreen(viewModel = hiltViewModel())
        }
    }
}
