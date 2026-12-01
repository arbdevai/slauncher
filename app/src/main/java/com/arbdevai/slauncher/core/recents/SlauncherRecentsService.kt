package com.arbdevai.slauncher.core.recents

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Service aksesibilitas Slauncher — satu-satunya tugasnya membuka layar
 * aplikasi terkini (overview sistem) saat diminta UI.
 *
 * Kenapa jalur ini: aplikasi launcher biasa (bukan aplikasi sistem /
 * privileged) TIDAK bisa memakai jalur Quickstep Launcher3
 * (OverviewCommandHelper / SystemUiProxy / IOverviewProxy / animasi
 * Recents): SystemUI hanya mengikat service Quickstep milik komponen
 * recents yang tertulis di config sistem (`config_recentsComponentName`,
 * bawaan `com.android.launcher3`), dan memanggil IStatusBarService
 * butuh izin signature|privileged `STATUS_BAR_SERVICE`. Satu-satunya
 * API publik yang bisa membuka overview dari aplikasi biasa adalah
 * [performGlobalAction] dengan [GLOBAL_ACTION_RECENTS], dan itu hanya
 * tersedia di dalam AccessibilityService yang diaktifkan pengguna.
 *
 * Batasan yang disengaja (lihat konfigurasi res/xml/
 * recents_accessibility_service_config.xml): service ini tidak meminta
 * event apa pun (atribut eventTypes tidak dicantumkan, default
 * framework 0), tidak bisa mengambil isi jendela
 * (`canRetrieveWindowContent=false`), dan tidak bisa mengirim gestur
 * (`canPerformGestures=false`). [onAccessibilityEvent] dan
 * [onInterrupt] karena itu tidak melakukan apa pun.
 *
 * Service dibuat dan diikat oleh sistem, jadi ia bukan komponen Hilt:
 * [RecentsManager] diambil lewat entry point dari application context.
 */
class SlauncherRecentsService : AccessibilityService() {

    private fun recentsManager(): RecentsManager {
        return EntryPointAccessors.fromApplication(
            applicationContext,
            RecentsServiceEntryPoint::class.java
        ).recentsManager()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        recentsManager().register(this)
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        recentsManager().unregister(this)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        try {
            recentsManager().unregister(this)
        } catch (e: Exception) {
            // Manager mungkin sudah tidak tersedia saat proses dimatikan.
        }
        super.onDestroy()
    }

    /**
     * Tidak menerima event aksesibilitas apa pun (konfigurasi tidak
     * mencantumkan eventTypes, default framework 0); metode ini wajib
     * di-override tapi sengaja kosong.
     */
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Sengaja kosong: service ini tidak mengamati layar.
    }

    /** Tidak ada pekerjaan yang perlu dibatalkan saat interupsi. */
    override fun onInterrupt() {
        // Sengaja kosong.
    }

    /**
     * Meminta sistem menampilkan layar aplikasi terkini. Mengembalikan
     * hasil [performGlobalAction]: true bila sistem menerima aksi,
     * false bila tidak (misalnya overview tidak tersedia di perangkat).
     * Perlu diingat aksi ini bersifat toggle: bila overview sedang
     * terbuka, aksi yang sama menutupnya.
     */
    fun requestRecents(): Boolean {
        return performGlobalAction(GLOBAL_ACTION_RECENTS)
    }
}

/**
 * Entry point Hilt untuk service (service dibuat sistem, bukan Hilt,
 * jadi tidak bisa memakai @Inject langsung). Didefinisikan top-level
 * di file ini agar pemindaian Hilt menemukannya.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface RecentsServiceEntryPoint {
    fun recentsManager(): RecentsManager
}
