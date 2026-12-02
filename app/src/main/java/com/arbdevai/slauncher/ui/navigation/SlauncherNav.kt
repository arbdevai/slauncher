package com.arbdevai.slauncher.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
 *
 * v1.3.1 Bagian 4/8: spek animasi dibuat EKSPLISIT (sebelumnya
 * implisit/default — `slideInVertically { height -> height } +
 * fadeIn()` tanpa animationSpec, dan fade route lain tanpa durasi).
 * Drawer: slide 300ms FastOutSlowInEasing + fade 200ms, masuk
 * maupun keluar (pop). Route lain: fade 200ms. Arah dan wiring
 * tidak berubah; animasi di sini fungsional (transisi navigasi),
 * bukan dekoratif — tanpa blur/glass, tanpa bounce/overshoot.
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
        enterTransition = { fadeIn(animationSpec = tween(ROUTE_FADE_MS)) },
        exitTransition = { fadeOut(animationSpec = tween(ROUTE_FADE_MS)) },
        popEnterTransition = { fadeIn(animationSpec = tween(ROUTE_FADE_MS)) },
        popExitTransition = { fadeOut(animationSpec = tween(ROUTE_FADE_MS)) }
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
                slideInVertically(
                    animationSpec = tween(
                        DRAWER_SLIDE_MS,
                        easing = FastOutSlowInEasing
                    )
                ) { height -> height } +
                    fadeIn(animationSpec = tween(DRAWER_FADE_MS))
            },
            exitTransition = {
                slideOutVertically(
                    animationSpec = tween(
                        DRAWER_SLIDE_MS,
                        easing = FastOutSlowInEasing
                    )
                ) { height -> height } +
                    fadeOut(animationSpec = tween(DRAWER_FADE_MS))
            },
            popEnterTransition = {
                slideInVertically(
                    animationSpec = tween(
                        DRAWER_SLIDE_MS,
                        easing = FastOutSlowInEasing
                    )
                ) { height -> height } +
                    fadeIn(animationSpec = tween(DRAWER_FADE_MS))
            },
            popExitTransition = {
                slideOutVertically(
                    animationSpec = tween(
                        DRAWER_SLIDE_MS,
                        easing = FastOutSlowInEasing
                    )
                ) { height -> height } +
                    fadeOut(animationSpec = tween(DRAWER_FADE_MS))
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

/** Durasi transisi drawer (v1.3.1 Bagian 4/8): slide 300ms + fade 200ms. */
private const val DRAWER_SLIDE_MS = 300
private const val DRAWER_FADE_MS = 200

/** Durasi fade route non-drawer (home/search/settings/diagnostics). */
private const val ROUTE_FADE_MS = 200
