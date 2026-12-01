package com.arbdevai.slauncher.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "launcher_settings"
)

data class LauncherSettings(
    val gridColumns: Int = 4,
    val iconPackPackage: String? = null,
    val glassEnabled: Boolean = true,
    val powerSaver: Boolean = false,
    val themeMode: String = "system",
    val drawerSort: String = "name",
    val recentsGestureEnabled: Boolean = false,
    val dockApps: List<String> = emptyList()
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val dataStore: DataStore<Preferences> = context.settingsDataStore

    val settings: Flow<LauncherSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            LauncherSettings(
                gridColumns = preferences[Keys.GRID_COLUMNS] ?: 4,
                iconPackPackage = preferences[Keys.ICON_PACK_PACKAGE],
                glassEnabled = preferences[Keys.GLASS_ENABLED] ?: true,
                powerSaver = preferences[Keys.POWER_SAVER] ?: false,
                themeMode = preferences[Keys.THEME_MODE] ?: "system",
                drawerSort = preferences[Keys.DRAWER_SORT] ?: "name",
                recentsGestureEnabled = preferences[Keys.RECENTS_GESTURE_ENABLED] ?: false,
                dockApps = preferences[Keys.DOCK_APPS]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?: emptyList()
            )
        }

    suspend fun setGridColumns(n: Int) {
        val clamped = n.coerceIn(3, 6)
        dataStore.edit { preferences ->
            preferences[Keys.GRID_COLUMNS] = clamped
        }
    }

    suspend fun setIconPack(pkg: String?) {
        dataStore.edit { preferences ->
            if (pkg == null) {
                preferences.remove(Keys.ICON_PACK_PACKAGE)
            } else {
                preferences[Keys.ICON_PACK_PACKAGE] = pkg
            }
        }
    }

    suspend fun setGlassEnabled(b: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.GLASS_ENABLED] = b
        }
    }

    suspend fun setPowerSaver(b: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.POWER_SAVER] = b
        }
    }

    suspend fun setThemeMode(mode: String) {
        dataStore.edit { preferences ->
            preferences[Keys.THEME_MODE] = mode
        }
    }

    suspend fun setDrawerSort(sort: String) {
        dataStore.edit { preferences ->
            preferences[Keys.DRAWER_SORT] = sort
        }
    }

    /**
     * Gesture Recent (geser ke atas + tahan di Home). Default mati:
     * gesture ini butuh service aksesibilitas aktif, yang hanya bisa
     * diaktifkan pengguna sendiri di pengaturan sistem.
     */
    suspend fun setRecentsGestureEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.RECENTS_GESTURE_ENABLED] = enabled
        }
    }

    suspend fun setDockApps(packages: List<String>) {
        dataStore.edit { preferences ->
            preferences[Keys.DOCK_APPS] = packages.joinToString(",")
        }
    }

    private object Keys {
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val GLASS_ENABLED = booleanPreferencesKey("glass_enabled")
        val POWER_SAVER = booleanPreferencesKey("power_saver")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DRAWER_SORT = stringPreferencesKey("drawer_sort")
        val RECENTS_GESTURE_ENABLED = booleanPreferencesKey("recents_gesture_enabled")
        val DOCK_APPS = stringPreferencesKey("dock_apps")
    }
}
