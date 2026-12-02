package com.arbdevai.slauncher.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
 *
 * v1.4.2 Bagian 1/4: slide drawer TIDAK lagi di NavHost — route
 * drawer memakai transisi default NavHost (fade 200ms) seperti
 * route lain. Slide naik/turun dimainkan MANUAL di dalam
 * DrawerScreen (graphicsLayer translationY + alpha, 300ms
 * FastOutSlowInEasing + fade 200ms; konstanta DRAWER_SLIDE_MS /
 * DRAWER_FADE_MS pindah ke sana), karena transisi NavHost kelaparan
 * frame di HP user (Redmi 9C, Helio G35): komposisi grid 64
 * aplikasi di main thread dalam jendela 300ms yang sama membuat
 * slide tidak mendapat frame dan drawer langsung muncul tanpa
 * animasi. Tutup drawer (gesture swipe-down maupun back sistem)
 * juga memainkan slide-turun manual dulu, baru popBackStack sebagai
 * aksi final — pop terjadi tepat sekali. Setelah pop, yang tersisa
 * hanyalah fade NavHost 200ms di atas konten yang sudah tidak
 * terlihat (translationY penuh + alpha 0), jadi tidak ada animasi
 * ganda. Satu nuansa saat masuk: fade NavHost 200ms dan fadeAlpha
 * manual 200ms berjalan bersamaan, jadi alpha akhir adalah hasil
 * kali keduanya — tetap satu fade-in yang mulus, bukan dua animasi
 * yang terlihat terpisah; slide-nya hanya manual.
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
        // v1.4.2 Bagian 1/4: route drawer fade-only (transisi
        // default NavHost, 200ms) — slide naik/turun dimainkan
        // MANUAL di dalam DrawerScreen, bukan di sini.
        composable("drawer") {
            DrawerScreen(
                viewModel = hiltViewModel(),
                onOpenSearch = { navController.navigate("search") },
                onOpenSettings = { navController.navigate("settings") },
                // v1.2.1 Bagian 1/4 (dikoreksi): drag ke bawah saat
                // daftar di paling atas menutup drawer
                // (DrawerCloseScrollConnection, ambang 72dp, hanya
                // drag — fling tidak pernah menutup, keputusan user
                // 05:56 WIB). v1.4.2 Bagian 1/4: onCloseDrawer di
                // sini HANYA dipanggil sebagai aksi final setelah
                // DrawerScreen memainkan slide-turun manual 300ms
                // (requestClose); back sistem juga lewat jalur itu
                // via DrawerCloseRequest, bukan pop langsung.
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

/** Durasi fade route non-drawer (home/search/settings/diagnostics). */
private const val ROUTE_FADE_MS = 200
