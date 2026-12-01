package com.arbdevai.slauncher

import android.app.Application
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class SlauncherApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Muat log sesi sebelumnya dari file, lalu catat start
        // aplikasi (versi + versionCode) sebagai entri pertama.
        AppLogger.init(this)
        // Pencatat crash tak tertangkap (v1.1.5 Bagian 1/2): jejak
        // crash ditulis sinkron ke filesDir/logs/ lalu crash
        // diteruskan ke default handler (aplikasi tetap crash
        // normal, hanya jejaknya tercatat untuk Diagnostik).
        AppLogger.installCrashHandler(this)
        AppLogger.log(
            "aplikasi",
            "Slauncher dibuka (v${BuildConfig.VERSION_NAME}, " +
                "${BuildConfig.VERSION_CODE})."
        )
    }
}
