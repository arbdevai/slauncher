package com.arbdevai.slauncher.ui.drawer

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.repository.AppRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class DrawerUiState(
    val apps: List<AppInfo> = emptyList(),
    val query: String = "",
    val loading: Boolean = true
)

@HiltViewModel
class DrawerViewModel @Inject constructor(
    private val appRepository: AppRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _loading = MutableStateFlow(true)

    private val _uiState = MutableStateFlow(DrawerUiState())
    val uiState: StateFlow<DrawerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            appRepository.apps.first()
            _loading.value = false
        }
        viewModelScope.launch {
            combine(
                appRepository.apps,
                _query,
                _loading
            ) { apps, query, loading ->
                val visible = if (query.isBlank()) {
                    apps
                } else {
                    appRepository.search(query)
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
}
