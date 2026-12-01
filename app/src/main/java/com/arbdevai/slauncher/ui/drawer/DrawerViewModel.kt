package com.arbdevai.slauncher.ui.drawer

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.repository.AppRepository
import com.arbdevai.slauncher.data.repository.FolderWithApps
import com.arbdevai.slauncher.data.repository.LauncherDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DrawerUiState(
    val apps: List<AppInfo> = emptyList(),
    val query: String = "",
    val loading: Boolean = true
)

@HiltViewModel
class DrawerViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val launcherDataRepository: LauncherDataRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _loading = MutableStateFlow(true)

    private val _uiState = MutableStateFlow(DrawerUiState())
    val uiState: StateFlow<DrawerUiState> = _uiState.asStateFlow()

    val folders: StateFlow<List<FolderWithApps>> = launcherDataRepository.folders
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            appRepository.apps.first()
            _loading.value = false
        }
        viewModelScope.launch {
            combine(
                appRepository.apps,
                _query,
                _loading,
                launcherDataRepository.hiddenPackages
            ) { apps, query, loading, hidden ->
                val base = apps.filter { app ->
                    app.packageName !in hidden
                }
                val visible = if (query.isBlank()) {
                    base
                } else {
                    appRepository.search(query).filter { app ->
                        app.packageName !in hidden
                    }
                }
                DrawerUiState(
                    apps = visible,
                    query = query,
                    loading = loading
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun setQuery(query: String) {
        _query.value = query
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

    fun hideApp(app: AppInfo) {
        viewModelScope.launch {
            launcherDataRepository.hideApp(app.packageName)
        }
    }

    fun addToFolder(folderId: Long, app: AppInfo) {
        viewModelScope.launch {
            launcherDataRepository.addAppToFolder(folderId, app.packageName)
        }
    }

    fun createFolder(name: String, app: AppInfo) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@launch
            val folderId = launcherDataRepository.createFolder(trimmed)
            launcherDataRepository.addAppToFolder(folderId, app.packageName)
        }
    }
}
