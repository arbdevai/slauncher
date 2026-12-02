package com.arbdevai.slauncher.ui.drawer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Sinyal tutup drawer dari tombol back sistem (v1.4.2 Bagian 1/4).
 *
 * Pola yang sama dengan DrawerStaggerGate di DrawerScreen.kt:
 * object level file yang bertahan selama proses hidup. BackHandler
 * tinggal di MainActivity, di luar DrawerScreen, dan tidak boleh
 * memanggil popBackStack langsung — tutup drawer kini memainkan
 * slide-turun manual dulu (300ms) di dalam DrawerScreen, baru pop
 * sebagai aksi final.
 *
 * Cara kerja: [request] menaikkan counter [requests]; DrawerScreen
 * mengumpulkan flow ini (melewati nilai awal) dan memanggil
 * requestClose() internalnya. Counter tidak pernah di-reset — nilai
 * awal dilewati tiap DrawerScreen baru, jadi buka ulang drawer
 * tidak langsung menutup sendiri. Penjaga satu-tutup ada di
 * DrawerScreen (requestClose mengabaikan bila sudah closing), jadi
 * back yang ditekan dua kali cepat tetap menghasilkan satu pop.
 */
object DrawerCloseRequest {
    private val _requests = MutableStateFlow(0)
    val requests: StateFlow<Int> = _requests.asStateFlow()

    /** Minta DrawerScreen menutup dengan slide-turun manual. */
    fun request() {
        _requests.value += 1
    }
}
