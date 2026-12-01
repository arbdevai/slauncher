package com.arbdevai.slauncher.core.glass

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Mode render permukaan kaca. Satu-satunya titik keputusan fallback:
 * semua token kaca membaca mode ini, tidak ada if-else SDK tersebar.
 */
enum class GlassMode {
    /** API 33+: refraksi geometris real-time via shader AGSL. */
    REFRACTION,

    /** API 31-32: blur RenderEffect, tanpa refraksi AGSL. */
    BLUR,

    /** API 30, atau kaca dimatikan / hemat daya / perangkat low-end: solid. */
    SOLID
}

object GlassCapabilities {

    /** Perangkat dengan RAM total di bawah atau sama dengan nilai ini dianggap low-end. */
    private const val LOW_RAM_TOTAL_BYTES = 4L * 1024L * 1024L * 1024L

    /**
     * True bila perangkat low-end: ditandai sistem sebagai low-RAM, atau
     * RAM totalnya 4 GB atau kurang.
     */
    fun isLowRamDevice(context: Context): Boolean {
        val activityManager = context.getSystemService(ActivityManager::class.java)
            ?: return false
        if (activityManager.isLowRamDevice) return true
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        return memoryInfo.totalMem <= LOW_RAM_TOTAL_BYTES
    }

    /**
     * Satu-satunya titik keputusan mode kaca. Urutan: pengaturan pengguna
     * dan kondisi perangkat mengalahkan kemampuan SDK.
     */
    fun resolveGlassMode(
        context: Context,
        glassEnabled: Boolean,
        powerSaver: Boolean
    ): GlassMode {
        if (!glassEnabled || powerSaver || isLowRamDevice(context)) {
            return GlassMode.SOLID
        }
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> GlassMode.REFRACTION
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> GlassMode.BLUR
            else -> GlassMode.SOLID
        }
    }
}

/**
 * Menghitung mode kaca dari pengaturan tersimpan dan kondisi perangkat.
 * Dihitung ulang tiap kali pengaturan berubah.
 */
@Composable
fun rememberGlassMode(glassEnabled: Boolean, powerSaver: Boolean): GlassMode {
    val context = LocalContext.current
    return remember(context, glassEnabled, powerSaver) {
        GlassCapabilities.resolveGlassMode(context, glassEnabled, powerSaver)
    }
}
