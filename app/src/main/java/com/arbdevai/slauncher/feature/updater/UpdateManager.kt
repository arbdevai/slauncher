package com.arbdevai.slauncher.feature.updater

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Orkestrator updater: satu sumber kebenaran [state] untuk Settings,
 * cek manual, unduh + verifikasi, instal, dan penjadwalan cek berkala.
 * Cek tidak pernah memblokir startup dan tidak pernah memaksa update:
 * hasilnya hanya dicatat untuk Settings (dan notifikasi bila cek berkala
 * menemukan update).
 */
@Singleton
class UpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val checker: UpdateChecker,
    private val downloader: UpdateDownloader,
    private val installer: UpdateInstaller
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow<UpdateState>(UpdateState.NotChecked)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var downloadedApk: File? = null
    private var runningJob: Job? = null

    /** Cek release terbaru di background; abaikan bila cek/unduh sedang jalan. */
    fun checkForUpdates() {
        val current = _state.value
        if (current is UpdateState.Checking || current is UpdateState.Downloading) return
        runningJob?.cancel()
        runningJob = scope.launch {
            _state.value = UpdateState.Checking
            AppLogger.log("pembaruan", "Memeriksa pembaruan...")
            try {
                when (val result = checker.checkForUpdate()) {
                    is UpdateCheckResult.UpToDate -> {
                        downloadedApk = null
                        _state.value = UpdateState.UpToDate
                        AppLogger.log(
                            "pembaruan",
                            "Tidak ada pembaruan (versi terbaru)."
                        )
                    }
                    is UpdateCheckResult.Available -> {
                        downloadedApk = null
                        _state.value = UpdateState.Available(
                            versionName = result.versionName,
                            sizeBytes = result.sizeBytes,
                            downloadUrl = result.downloadUrl,
                            assetName = result.assetName
                        )
                        AppLogger.log(
                            "pembaruan",
                            "Pembaruan tersedia: v${result.versionName}."
                        )
                    }
                }
            } catch (e: Exception) {
                _state.value = UpdateState.Failed(
                    "Tidak dapat memeriksa pembaruan: ${e.message ?: "kesalahan jaringan"}"
                )
                AppLogger.log(
                    "pembaruan",
                    "Cek pembaruan gagal: ${shortError(e)}",
                    AppLogger.LogLevel.ERROR
                )
            }
        }
    }

    /** Unduh APK update yang tersedia, lalu verifikasi 4 lapis. */
    fun downloadUpdate() {
        val available = _state.value as? UpdateState.Available ?: return
        runningJob?.cancel()
        runningJob = scope.launch {
            try {
                downloader.cleanUpdatesDir()
                _state.value = UpdateState.Downloading(0f)
                AppLogger.log(
                    "pembaruan",
                    "Mengunduh pembaruan v${available.versionName}..."
                )
                val apkFile = downloader.download(
                    url = available.downloadUrl,
                    fileName = available.assetName.removeSuffix(".apk")
                ) { progress ->
                    if (progress >= 0f) _state.value = UpdateState.Downloading(progress)
                }
                if (!installer.isApkValid(apkFile, available.sizeBytes)) {
                    apkFile.delete()
                    downloadedApk = null
                    _state.value = UpdateState.Failed(
                        "Berkas unduhan tidak lolos verifikasi dan sudah dihapus."
                    )
                    AppLogger.log(
                        "pembaruan",
                        "Unduhan tidak lolos verifikasi, file dihapus.",
                        AppLogger.LogLevel.ERROR
                    )
                    return@launch
                }
                downloadedApk = apkFile
                _state.value = UpdateState.Downloaded
                AppLogger.log(
                    "pembaruan",
                    "Pembaruan v${available.versionName} diunduh dan terverifikasi."
                )
            } catch (e: Exception) {
                downloadedApk = null
                _state.value = UpdateState.Failed(
                    "Unduhan gagal: ${e.message ?: "kesalahan jaringan"}"
                )
                AppLogger.log(
                    "pembaruan",
                    "Unduhan gagal: ${shortError(e)}",
                    AppLogger.LogLevel.ERROR
                )
            }
        }
    }

    /**
     * Instal APK yang sudah terverifikasi. Bila izin sumber tak dikenal
     * belum aktif, buka halaman pengaturannya dan minta pengguna mengetuk
     * Instal lagi setelah mengizinkan.
     */
    fun installDownloaded() {
        val apkFile = downloadedApk ?: return
        if (!apkFile.exists()) {
            downloadedApk = null
            _state.value = UpdateState.Failed("Berkas unduhan tidak ditemukan.")
            AppLogger.log(
                "pembaruan",
                "Instal dibatalkan: berkas unduhan tidak ditemukan.",
                AppLogger.LogLevel.ERROR
            )
            return
        }
        if (!installer.canInstall()) {
            installer.openUnknownSourcesSettings()
            _state.value = UpdateState.Failed(
                "Izinkan instalasi dari sumber ini di pengaturan, lalu ketuk Instal lagi."
            )
            AppLogger.log(
                "pembaruan",
                "Instal menunggu izin sumber tak dikenal.",
                AppLogger.LogLevel.PERINGATAN
            )
            return
        }
        AppLogger.log("pembaruan", "Memasang pembaruan...")
        installer.install(apkFile)
    }

    /** Jadwalkan cek berkala 24 jam (KEEP bila sudah ada). */
    fun schedulePeriodicCheck() {
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UPDATE_CHECK_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    companion object {
        const val UPDATE_CHECK_WORK_NAME = "slauncher-update-check"

        /** Pesan error singkat (satu baris, maks 120 karakter) untuk log. */
        private fun shortError(e: Exception): String {
            val firstLine = (e.message ?: "kesalahan jaringan")
                .lineSequence().firstOrNull()?.trim().orEmpty()
            return firstLine.ifEmpty { "kesalahan jaringan" }.take(120)
        }
    }
}
