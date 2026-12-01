package com.arbdevai.slauncher.core.glass

import android.app.ActivityManager
import android.content.Context

/**
 * Kemampuan perangkat terkait tampilan launcher.
 *
 * v1.1.4: seluruh sistem mode kaca dihapus bersama Liquid Glass
 * (`GlassMode`, `resolveGlassMode`, `rememberGlassMode` — refraksi AGSL /
 * blur / solid per SDK tidak ada lagi; semua permukaan solid). Yang
 * tersisa hanya [isLowRamDevice], dipakai plate ikon ([IconEngineImpl]
 * / [AppIcon]) untuk varian frosted yang lebih opak di perangkat
 * low-RAM.
 */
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
}
