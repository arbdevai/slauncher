package com.arbdevai.slauncher.core.device

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Receiver admin perangkat Slauncher. Tidak melakukan apa pun sendiri:
 * keberadaannya sebagai admin aktif adalah syarat sistem agar
 * DevicePolicyManager.lockNow() diizinkan. Pengguna mengaktifkannya
 * lewat alur sistem (ACTION_ADD_DEVICE_ADMIN) dari Settings.
 */
class SlauncherDeviceAdminReceiver : DeviceAdminReceiver()

/**
 * Mengunci layar lewat DevicePolicyManager. Kunci hanya bisa dilakukan
 * bila receiver di atas sudah aktif sebagai admin perangkat; bila belum
 * aktif, pemanggil memakai fallback (misalnya membuka pencarian).
 */
@Singleton
class ScreenLockManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val devicePolicyManager: DevicePolicyManager? =
        context.getSystemService(DevicePolicyManager::class.java)

    private val adminComponent =
        ComponentName(context, SlauncherDeviceAdminReceiver::class.java)

    fun isAdminActive(): Boolean {
        return devicePolicyManager?.isAdminActive(adminComponent) == true
    }

    /** Intent sistem untuk meminta pengguna mengaktifkan admin perangkat. */
    fun activationIntent(): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Slauncher memerlukan akses admin perangkat untuk mengunci layar saat Home diketuk dua kali."
            )
        }
    }

    /**
     * Mengunci layar sekarang. Mengembalikan false bila admin belum aktif
     * atau penguncian gagal, sehingga pemanggil bisa memakai fallback.
     */
    fun lockNow(): Boolean {
        if (!isAdminActive()) return false
        return try {
            devicePolicyManager?.lockNow()
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Menonaktifkan admin perangkat Slauncher (melepas kunci layar). */
    fun deactivateAdmin() {
        try {
            devicePolicyManager?.removeActiveAdmin(adminComponent)
        } catch (e: Exception) {
            // Penonaktifan gagal; status dibaca ulang dari sistem.
        }
    }
}
