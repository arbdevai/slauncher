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
    val themeMode: String = "system",
    val drawerSort: String = "name",
    val recentsGestureEnabled: Boolean = false,
    val dockApps: List<String> = emptyList(),
    /**
     * True bila kunci dock_apps sudah pernah ditulis ke DataStore
     * (oleh seed default, tambah/hapus pengguna, atau restore
     * backup). Membedakan "belum pernah diinisialisasi" (seed
     * default sekali) dari "sengaja dikosongkan" (daftar kosong
     * adalah nilai valid, JANGAN di-seed ulang) — lihat
     * HomeViewModel.resolveDock / resolveFavorites.
     */
    val dockAppsSet: Boolean = false,
    val favoriteApps: List<String> = emptyList(),
    /**
     * Sama seperti [dockAppsSet], untuk kunci favorite_apps.
     */
    val favoriteAppsSet: Boolean = false,
    val wallpaperSource: String = WALLPAPER_SOURCE_SYSTEM,
    val wallpaperBuiltinId: String = WALLPAPER_BUILTIN_GRAPHITE,
    /**
     * Pencatat event sentuhan (Wave 4, diagnosis ghost touch; sejak
     * v1.1.1 jadi bagian layar Diagnostik). Default MATI. Sengaja
     * TIDAK ikut backup/restore JSON: ini sakelar diagnosis per
     * perangkat, bukan pengaturan produk.
     */
    val touchLoggingEnabled: Boolean = false,
    /**
     * Kartu Device Status di Home (v1.3.0 Bagian 3/4). Default
     * NYALA: kartu tampil di paling atas Home. Bila dimatikan,
     * kartu tidak dikomposisi sama sekali dan upstream repository
     * mati sendiri (WhileSubscribed) — receiver baterai + ticker
     * 30 detik berhenti. Ikut backup/restore JSON seperti
     * pengaturan produk lainnya.
     */
    val deviceStatusCardEnabled: Boolean = true,
    /**
     * Migrasi default pack Volt sekali saja (v1.4.0 Bagian 3/4).
     * True bila migrasi sudah pernah berjalan. DataStore
     * Preferences menghapus key saat ditulis null, jadi
     * `preferences.contains(ICON_PACK_PACKAGE)` TIDAK bisa
     * membedakan "belum pernah memilih" dari "memilih Sistem"
     * (keduanya sama-sama tidak ada key) — karena itu flag
     * terpisah ini yang menandai migrasi sudah jalan, bukan
     * keberadaan key pack. Lihat HomeViewModel: bila flag false
     * dan pack tersimpan null (Sistem / belum pernah memilih),
     * pack diset ke "volt"; bila pack tersimpan adalah pack
     * eksternal, pack dibiarkan apa adanya dan flag hanya
     * ditandai. Pilihan "Sistem" yang dibuat pengguna SETELAH
     * v1.4.0 tetap bertahan karena flag sudah true.
     * Sengaja TIDAK ikut backup/restore JSON: migrasi adalah
     * status sekali-per-perangkat, bukan pilihan pengguna —
     * pack-nya sendiri ("volt") yang ikut backup lewat
     * iconPackPackage.
     */
    val voltDefaultApplied: Boolean = false
)

/** Sumber wallpaper aktif di Home/Search. Nilai disimpan di DataStore. */
const val WALLPAPER_SOURCE_SYSTEM = "system"
const val WALLPAPER_SOURCE_BUILTIN = "builtin"
const val WALLPAPER_SOURCE_CUSTOM = "custom"

/** Wallpaper bawaan default (gradien netral gelap, digenerate di kode). */
const val WALLPAPER_BUILTIN_GRAPHITE = "graphite"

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
                themeMode = preferences[Keys.THEME_MODE] ?: "system",
                drawerSort = preferences[Keys.DRAWER_SORT] ?: "name",
                recentsGestureEnabled = preferences[Keys.RECENTS_GESTURE_ENABLED] ?: false,
                dockApps = preferences[Keys.DOCK_APPS]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?: emptyList(),
                dockAppsSet = preferences.contains(Keys.DOCK_APPS),
                favoriteApps = preferences[Keys.FAVORITE_APPS]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotEmpty() }
                    ?: emptyList(),
                favoriteAppsSet = preferences.contains(Keys.FAVORITE_APPS),
                wallpaperSource = preferences[Keys.WALLPAPER_SOURCE]
                    ?: WALLPAPER_SOURCE_SYSTEM,
                wallpaperBuiltinId = preferences[Keys.WALLPAPER_BUILTIN_ID]
                    ?: WALLPAPER_BUILTIN_GRAPHITE,
                touchLoggingEnabled = preferences[Keys.TOUCH_LOGGING_ENABLED]
                    ?: false,
                deviceStatusCardEnabled = preferences[Keys.DEVICE_STATUS_CARD_ENABLED]
                    ?: true,
                voltDefaultApplied = preferences[Keys.VOLT_DEFAULT_APPLIED]
                    ?: false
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

    /**
     * Daftar paket aplikasi dock. Daftar kosong yang ditulis di
     * sini adalah nilai yang valid dan disengaja (pengguna menghapus
     * semua dock) — HomeViewModel membedakannya dari "belum pernah
     * ditulis" lewat [LauncherSettings.dockAppsSet] dan TIDAK
     * me-seed ulang ke default.
     */
    suspend fun setDockApps(packages: List<String>) {
        dataStore.edit { preferences ->
            preferences[Keys.DOCK_APPS] = packages.joinToString(",")
        }
    }

    /**
     * Daftar paket aplikasi favorit di Home. Daftar kosong yang
     * ditulis di sini adalah nilai yang valid dan disengaja
     * (pengguna menghapus semua favorit, atau restore backup
     * kosong) — HomeViewModel membedakannya dari "belum pernah
     * ditulis" lewat [LauncherSettings.favoriteAppsSet] dan TIDAK
     * me-seed ulang ke default. Menulis daftar kosong menyimpan
     * string "" sehingga kuncinya tetap ada di DataStore.
     */
    suspend fun setFavoriteApps(packages: List<String>) {
        dataStore.edit { preferences ->
            preferences[Keys.FAVORITE_APPS] = packages.joinToString(",")
        }
    }

    /**
     * Sumber wallpaper: "system" (wallpaper sistem), "builtin"
     * (bawaan yang digenerate di kode), atau "custom" (gambar
     * pengguna di filesDir). Nilai di luar ketiganya ditolak dan
     * dibiarkan apa adanya.
     */
    suspend fun setWallpaperSource(source: String) {
        if (source != WALLPAPER_SOURCE_SYSTEM &&
            source != WALLPAPER_SOURCE_BUILTIN &&
            source != WALLPAPER_SOURCE_CUSTOM
        ) {
            return
        }
        dataStore.edit { preferences ->
            preferences[Keys.WALLPAPER_SOURCE] = source
        }
    }

    suspend fun setWallpaperBuiltinId(id: String) {
        dataStore.edit { preferences ->
            preferences[Keys.WALLPAPER_BUILTIN_ID] = id
        }
    }

    /**
     * Pencatat event sentuhan (Wave 4, diagnosis ghost touch; sejak
     * v1.1.1 jadi bagian layar Diagnostik). Default mati; hanya
     * dicatat bila pengguna menyalakan sakelarnya di layar Diagnostik.
     */
    suspend fun setTouchLoggingEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.TOUCH_LOGGING_ENABLED] = enabled
        }
    }

    /**
     * Kartu Device Status di Home (v1.3.0 Bagian 3/4). Default
     * nyala; mematikan sakelar menyembunyikan kartu dari Home
     * (HomeScreen mengondisikan pemanggilan DeviceStatusCard).
     */
    suspend fun setDeviceStatusCardEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.DEVICE_STATUS_CARD_ENABLED] = enabled
        }
    }

    /**
     * Menandai migrasi default pack Volt sudah berjalan (v1.4.0
     * Bagian 3/4). Dipanggil sekali oleh HomeViewModel saat cold
     * start; setelah true, migrasi tidak pernah berjalan lagi —
     * termasuk bila pengguna kemudian memilih "Sistem" sendiri.
     */
    suspend fun setVoltDefaultApplied(applied: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.VOLT_DEFAULT_APPLIED] = applied
        }
    }

    private object Keys {
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DRAWER_SORT = stringPreferencesKey("drawer_sort")
        val RECENTS_GESTURE_ENABLED = booleanPreferencesKey("recents_gesture_enabled")
        val DOCK_APPS = stringPreferencesKey("dock_apps")
        val FAVORITE_APPS = stringPreferencesKey("favorite_apps")
        val WALLPAPER_SOURCE = stringPreferencesKey("wallpaper_source")
        val WALLPAPER_BUILTIN_ID = stringPreferencesKey("wallpaper_builtin_id")
        val TOUCH_LOGGING_ENABLED = booleanPreferencesKey("touch_logging_enabled")
        val DEVICE_STATUS_CARD_ENABLED =
            booleanPreferencesKey("device_status_card_enabled")
        val VOLT_DEFAULT_APPLIED =
            booleanPreferencesKey("volt_default_applied")
    }
}
