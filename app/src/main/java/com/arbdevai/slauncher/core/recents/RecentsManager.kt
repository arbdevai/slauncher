package com.arbdevai.slauncher.core.recents

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Titik kontak tunggal antara UI dan [SlauncherRecentsService].
 *
 * Service aksesibilitas dimiliki dan diikat oleh sistem, bukan oleh
 * aplikasi: UI tidak bisa memanggilnya langsung. Service mendaftarkan
 * dirinya ke sini saat [AccessibilityService.onServiceConnected] dan
 * melepas pendaftaran saat dilepas/dihancurkan; selama tidak terdaftar,
 * [openRecents] mengembalikan false dan gesture tidak melakukan apa pun.
 *
 * Manager ini TIDAK melakukan apa pun selain membuka layar aplikasi
 * terkini: ia tidak membaca event aksesibilitas, tidak mengambil isi
 * jendela, dan tidak mengirim gestur.
 */
@Singleton
class RecentsManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private var boundService: SlauncherRecentsService? = null

    /** Dipanggil service saat sistem mengikatnya. */
    fun register(service: SlauncherRecentsService) {
        boundService = service
    }

    /** Dipanggil service saat sistem melepasnya. */
    fun unregister(service: SlauncherRecentsService) {
        if (boundService === service) {
            boundService = null
        }
    }

    /**
     * Membuka layar aplikasi terkini lewat aksi global aksesibilitas.
     * Mengembalikan false bila service belum aktif atau sistem menolak
     * aksi (misalnya tidak ada aplikasi terkini untuk ditampilkan).
     */
    fun openRecents(): Boolean {
        val service = boundService ?: return false
        return try {
            service.requestRecents()
        } catch (e: Exception) {
            false
        }
    }

    /**
     * True bila service terdaftar di Pengaturan > Aksesibilitas dan
     * sedang aktif menurut [AccessibilityManager]. Ini sumber status
     * yang ditampilkan di Settings; [boundService] saja tidak cukup
     * karena service bisa terdaftar tapi belum diikat sistem.
     */
    fun isServiceEnabled(): Boolean {
        val accessibilityManager =
            context.getSystemService(AccessibilityManager::class.java)
                ?: return false
        val component = ComponentName(context, SlauncherRecentsService::class.java)
        return accessibilityManager
            .getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK
            )
            // getId() memakai flattenToShortString, bukan flattenToString.
            .any { info -> info.id == component.flattenToShortString() }
    }

    /** Intent ke halaman Aksesibilitas sistem untuk mengaktifkan service. */
    fun accessibilitySettingsIntent(): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }
}
