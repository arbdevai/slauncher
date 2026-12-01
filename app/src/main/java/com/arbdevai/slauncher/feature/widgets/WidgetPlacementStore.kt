package com.arbdevai.slauncher.feature.widgets

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.widgetPlacementDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "widget_placements"
)

/**
 * Menyimpan daftar [WidgetPlacement] di DataStore Preferences sebagai
 * satu JSON array. Posisi widget baru selalu di akhir daftar.
 */
@Singleton
class WidgetPlacementStore @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val dataStore: DataStore<Preferences> = context.widgetPlacementDataStore

    private val json = Json { ignoreUnknownKeys = true }

    val placements: Flow<List<WidgetPlacement>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val raw = preferences[Keys.PLACEMENTS_JSON].orEmpty()
            if (raw.isBlank()) {
                emptyList()
            } else {
                try {
                    json.decodeFromString<List<WidgetPlacement>>(raw)
                } catch (e: Exception) {
                    emptyList()
                }
            }
        }

    suspend fun addPlacement(placement: WidgetPlacement) {
        dataStore.edit { preferences ->
            val current = readPlacements(preferences)
            val placed = placement.copy(position = current.size)
            preferences[Keys.PLACEMENTS_JSON] = json.encodeToString(current + placed)
        }
    }

    suspend fun removePlacement(appWidgetId: Int) {
        dataStore.edit { preferences ->
            val current = readPlacements(preferences)
            val remaining = current.filterNot { it.appWidgetId == appWidgetId }
                .mapIndexed { index, placement -> placement.copy(position = index) }
            preferences[Keys.PLACEMENTS_JSON] = json.encodeToString(remaining)
        }
    }

    suspend fun updatePlacement(placement: WidgetPlacement) {
        dataStore.edit { preferences ->
            val current = readPlacements(preferences)
            val updated = current.map {
                if (it.appWidgetId == placement.appWidgetId) placement else it
            }
            preferences[Keys.PLACEMENTS_JSON] = json.encodeToString(updated)
        }
    }

    private fun readPlacements(preferences: Preferences): List<WidgetPlacement> {
        val raw = preferences[Keys.PLACEMENTS_JSON].orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            json.decodeFromString<List<WidgetPlacement>>(raw)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private object Keys {
        val PLACEMENTS_JSON = stringPreferencesKey("placements_json")
    }
}
