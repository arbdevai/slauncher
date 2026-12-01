package com.arbdevai.slauncher.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arbdevai.slauncher.core.icons.IconEngine
import com.arbdevai.slauncher.core.icons.IconPackRepository
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.repository.AppRepository
import com.arbdevai.slauncher.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class HomeUiState(
    val apps: List<AppInfo> = emptyList(),
    val gridColumns: Int = 4,
    val dockApps: List<AppInfo> = emptyList(),
    val loading: Boolean = true
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val settingsRepository: SettingsRepository,
    private val iconPackRepository: IconPackRepository,
    private val iconEngine: IconEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _refreshDone = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            appRepository.refresh()
            _refreshDone.value = true
        }
        viewModelScope.launch {
            combine(
                appRepository.apps,
                settingsRepository.settings,
                _refreshDone
            ) { apps, settings, refreshDone ->
                Triple(apps, settings, refreshDone)
            }.collect { (apps, settings, refreshDone) ->
                val dock = resolveDock(apps, settings.dockApps)
                _uiState.value = HomeUiState(
                    apps = apps,
                    gridColumns = settings.gridColumns,
                    dockApps = dock,
                    loading = apps.isEmpty() && !refreshDone
                )
            }
        }
    }

    fun launch(context: Context, app: AppInfo) {
        appRepository.launch(context, app)
    }

    fun openAppInfo(context: Context, app: AppInfo) {
        appRepository.openAppInfo(context, app)
    }

    fun uninstall(context: Context, app: AppInfo) {
        appRepository.uninstall(context, app)
    }

    /**
     * Menambah aplikasi ke dock (maksimal 5). Bila dock sudah penuh,
     * aplikasi yang paling lama ditambahkan diganti.
     */
    fun addToDock(app: AppInfo) {
        viewModelScope.launch {
            val current = settingsRepository.settings.first().dockApps.toMutableList()
            if (current.contains(app.packageName)) return@launch
            if (current.size >= MAX_DOCK_APPS) {
                current.removeAt(0)
            }
            current.add(app.packageName)
            settingsRepository.setDockApps(current)
        }
    }

    fun removeFromDock(app: AppInfo) {
        viewModelScope.launch {
            val current = settingsRepository.settings.first().dockApps.toMutableList()
            if (current.remove(app.packageName)) {
                settingsRepository.setDockApps(current)
            }
        }
    }

    /**
     * Mengubah daftar package dock tersimpan menjadi daftar [AppInfo].
     * Bila belum ada dock tersimpan dan daftar aplikasi sudah tersedia,
     * dock default dihitung dari paket terkenal lalu disimpan.
     */
    private suspend fun resolveDock(
        apps: List<AppInfo>,
        storedDockPackages: List<String>
    ): List<AppInfo> {
        if (storedDockPackages.isNotEmpty()) {
            val byPackage = apps.associateBy { it.packageName }
            return storedDockPackages.mapNotNull { byPackage[it] }
        }
        if (apps.isEmpty()) return emptyList()
        val computed = computeDefaultDock(apps)
        settingsRepository.setDockApps(computed.map { it.packageName })
        return computed
    }

    /**
     * Dock default: satu aplikasi per kategori (telepon, pesan, browser,
     * kamera) dari paket terkenal, dilengkapi dari aplikasi pertama
     * menurut abjad bila kurang dari 4.
     */
    private fun computeDefaultDock(apps: List<AppInfo>): List<AppInfo> {
        val byPackage = apps.associateBy { it.packageName }
        val dock = mutableListOf<AppInfo>()
        val categories = listOf(
            listOf("com.google.android.dialer", "com.android.dialer"),
            listOf(
                "com.google.android.apps.messaging",
                "com.android.mms",
                "com.samsung.android.messaging"
            ),
            listOf(
                "com.android.chrome",
                "org.mozilla.firefox",
                "com.google.android.apps.chrome"
            ),
            listOf("com.google.android.GoogleCamera", "com.android.camera")
        )
        for (category in categories) {
            val found = category.firstNotNullOfOrNull { byPackage[it] }
            if (found != null) dock.add(found)
        }
        for (app in apps) {
            if (dock.size >= DEFAULT_DOCK_SIZE) break
            if (app !in dock) dock.add(app)
        }
        return dock
    }

    companion object {
        private const val MAX_DOCK_APPS = 5
        private const val DEFAULT_DOCK_SIZE = 4
    }
}
