package com.arbdevai.slauncher.ui.search

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.model.ShortcutInfo
import com.arbdevai.slauncher.data.repository.AppRepository
import com.arbdevai.slauncher.data.repository.LauncherDataRepository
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

data class SearchUiState(
    val query: String = "",
    val results: List<AppInfo> = emptyList(),
    val firstResultShortcuts: List<ShortcutInfo> = emptyList(),
    val selectedApp: AppInfo? = null,
    val selectedShortcuts: List<ShortcutInfo> = emptyList()
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val launcherDataRepository: LauncherDataRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val hiddenPackages: StateFlow<Set<String>> =
        launcherDataRepository.hiddenPackages.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    fun setQuery(query: String) {
        viewModelScope.launch {
            val results = if (query.isBlank()) {
                emptyList()
            } else {
                val hidden = hiddenPackages.value
                appRepository.search(query).filter { app ->
                    app.packageName !in hidden
                }
            }
            val firstShortcuts = if (results.isNotEmpty()) {
                withContext(Dispatchers.Default) {
                    appRepository.getShortcuts(results.first())
                }
            } else {
                emptyList()
            }
            _uiState.value = _uiState.value.copy(
                query = query,
                results = results,
                firstResultShortcuts = firstShortcuts,
                selectedApp = null,
                selectedShortcuts = emptyList()
            )
        }
    }

    /** Memuat shortcut untuk aplikasi yang di-long-press di hasil pencarian. */
    fun showShortcuts(app: AppInfo) {
        viewModelScope.launch {
            val shortcuts = withContext(Dispatchers.Default) {
                appRepository.getShortcuts(app)
            }
            _uiState.value = _uiState.value.copy(
                selectedApp = app,
                selectedShortcuts = shortcuts
            )
        }
    }

    fun hideShortcuts() {
        _uiState.value = _uiState.value.copy(
            selectedApp = null,
            selectedShortcuts = emptyList()
        )
    }

    fun launch(context: Context, app: AppInfo) {
        appRepository.launch(context, app)
    }

    fun launchShortcut(context: Context, app: AppInfo, shortcutId: String) {
        appRepository.launchShortcut(context, app, shortcutId)
    }
}
