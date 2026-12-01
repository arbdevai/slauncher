package com.arbdevai.slauncher.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arbdevai.slauncher.core.icons.IconEngine
import com.arbdevai.slauncher.core.icons.IconPackInfo
import com.arbdevai.slauncher.core.icons.IconPackRepository
import com.arbdevai.slauncher.data.settings.LauncherSettings
import com.arbdevai.slauncher.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val iconPackRepository: IconPackRepository,
    private val iconEngine: IconEngine
) : ViewModel() {

    val settings: StateFlow<LauncherSettings> = settingsRepository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LauncherSettings()
        )

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()

    init {
        viewModelScope.launch {
            val packs = withContext(Dispatchers.Default) {
                iconPackRepository.listInstalledIconPacks()
            }
            _iconPacks.value = packs
        }
    }

    fun setGridColumns(n: Int) {
        viewModelScope.launch { settingsRepository.setGridColumns(n) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setGlassEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setGlassEnabled(enabled) }
    }

    fun setPowerSaver(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setPowerSaver(enabled) }
    }

    fun setDrawerSort(sort: String) {
        viewModelScope.launch { settingsRepository.setDrawerSort(sort) }
    }

    /**
     * Mengganti icon pack global: disimpan ke pengaturan dan diterapkan
     * ke IconEngine (yang membatalkan cache ikon).
     */
    fun selectIconPack(pkg: String?) {
        viewModelScope.launch {
            settingsRepository.setIconPack(pkg)
            iconEngine.setIconPack(pkg)
        }
    }
}
