package com.arbdevai.slauncher.feature.updater

import androidx.lifecycle.ViewModel
import com.arbdevai.slauncher.BuildConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val updateManager: UpdateManager
) : ViewModel() {

    val state: StateFlow<UpdateState> = updateManager.state

    /** Label versi terinstal untuk Settings, mis. "v1.0.0 (10000)". */
    val currentVersion: String =
        "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"

    fun checkForUpdates() = updateManager.checkForUpdates()

    fun downloadUpdate() = updateManager.downloadUpdate()

    fun installDownloaded() = updateManager.installDownloaded()

    /** Dipanggil sekali saat aplikasi dibuka: jadwalkan cek berkala + cek diam-diam. */
    fun startupCheck() {
        updateManager.schedulePeriodicCheck()
        updateManager.checkForUpdates()
    }
}
