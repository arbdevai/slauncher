package com.arbdevai.slauncher.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arbdevai.slauncher.core.device.ScreenLockManager
import com.arbdevai.slauncher.core.icons.IconEngine
import com.arbdevai.slauncher.core.icons.IconPackInfo
import com.arbdevai.slauncher.core.icons.IconPackRepository
import com.arbdevai.slauncher.core.icons.VoltIconPack
import com.arbdevai.slauncher.core.recents.RecentsManager
import com.arbdevai.slauncher.data.backup.BackupManager
import com.arbdevai.slauncher.data.repository.AppRepository
import com.arbdevai.slauncher.data.repository.LauncherDataRepository
import com.arbdevai.slauncher.data.settings.LauncherSettings
import com.arbdevai.slauncher.data.settings.SettingsRepository
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_BUILTIN
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_CUSTOM
import com.arbdevai.slauncher.data.settings.WALLPAPER_SOURCE_SYSTEM
import com.arbdevai.slauncher.data.wallpaper.BuiltinWallpaper
import com.arbdevai.slauncher.data.wallpaper.WallpaperRepository
import com.arbdevai.slauncher.feature.diagnostics.AppLogger
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Satu aplikasi tersembunyi beserta labelnya untuk daftar di Settings. */
data class HiddenAppItem(
    val packageName: String,
    val label: String
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val iconPackRepository: IconPackRepository,
    private val iconEngine: IconEngine,
    private val appRepository: AppRepository,
    private val launcherDataRepository: LauncherDataRepository,
    private val screenLockManager: ScreenLockManager,
    private val recentsManager: RecentsManager,
    private val backupManager: BackupManager,
    private val wallpaperRepository: WallpaperRepository
) : ViewModel() {

    val settings: StateFlow<LauncherSettings> = settingsRepository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LauncherSettings()
        )

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()

    /**
     * Daftar aplikasi tersembunyi dengan label yang bisa dibaca.
     * Paket yang sudah tidak terinstal tetap tampil dengan package name.
     */
    val hiddenApps: StateFlow<List<HiddenAppItem>> = combine(
        appRepository.apps,
        launcherDataRepository.hiddenPackages
    ) { apps, hidden ->
        val byPackage = apps.associateBy { app -> app.packageName }
        hidden.map { packageName ->
            HiddenAppItem(
                packageName = packageName,
                label = byPackage[packageName]?.label ?: packageName
            )
        }.sortedBy { item -> item.label }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _deviceAdminActive = MutableStateFlow(screenLockManager.isAdminActive())
    val deviceAdminActive: StateFlow<Boolean> = _deviceAdminActive.asStateFlow()

    private val _recentsServiceActive =
        MutableStateFlow(recentsManager.isServiceEnabled())
    val recentsServiceActive: StateFlow<Boolean> = _recentsServiceActive.asStateFlow()

    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus.asStateFlow()

    /** Wallpaper bawaan (gradien netral, digenerate di kode). */
    val builtinWallpapers: List<BuiltinWallpaper> =
        wallpaperRepository.builtinWallpapers()

    private val _wallpaperStatus = MutableStateFlow<String?>(null)
    val wallpaperStatus: StateFlow<String?> = _wallpaperStatus.asStateFlow()

    /**
     * Daftar aplikasi favorit di Home dengan label yang bisa dibaca.
     * Paket yang sudah tidak terinstal tetap tampil dengan package name.
     */
    val favoriteApps: StateFlow<List<HiddenAppItem>> = combine(
        appRepository.apps,
        settingsRepository.settings
    ) { apps, settings ->
        val byPackage = apps.associateBy { app -> app.packageName }
        settings.favoriteApps.map { packageName ->
            HiddenAppItem(
                packageName = packageName,
                label = byPackage[packageName]?.label ?: packageName
            )
        }.sortedBy { item -> item.label }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            val packs = withContext(Dispatchers.Default) {
                iconPackRepository.listInstalledIconPacks()
            }
            _iconPacks.value = packs
        }
    }

    fun setGridColumns(n: Int) {
        viewModelScope.launch {
            settingsRepository.setGridColumns(n)
            AppLogger.log("pengaturan", "Kolom grid diubah ke $n.")
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
            val label = when (mode) {
                "light" -> "Terang"
                "dark" -> "Gelap"
                else -> "Sistem"
            }
            AppLogger.log("pengaturan", "Tema diubah ke $label.")
        }
    }

    fun setDrawerSort(sort: String) {
        viewModelScope.launch {
            settingsRepository.setDrawerSort(sort)
            AppLogger.log("pengaturan", "Urutan drawer diubah ke $sort.")
        }
    }

    /** Mengaktifkan/mematikan gesture Recent (geser ke atas + tahan). */
    fun setRecentsGestureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRecentsGestureEnabled(enabled)
            AppLogger.log(
                "pengaturan",
                "Gesture Recent " + if (enabled) "dinyalakan." else "dimatikan."
            )
        }
    }

    /** Menampilkan/menyembunyikan kartu Device Status di Home. */
    fun setDeviceStatusCardEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDeviceStatusCardEnabled(enabled)
            AppLogger.log(
                "pengaturan",
                "Kartu Device Status " + if (enabled) "dinyalakan." else "dimatikan."
            )
        }
    }

    /** Membaca ulang status service aksesibilitas Recent dari sistem. */
    fun refreshRecentsServiceState() {
        _recentsServiceActive.value = recentsManager.isServiceEnabled()
    }

    /** Intent ke halaman Aksesibilitas sistem untuk mengaktifkan service. */
    fun recentsAccessibilitySettingsIntent(): Intent {
        return recentsManager.accessibilitySettingsIntent()
    }

    /**
     * Mengganti icon pack global: disimpan ke pengaturan dan diterapkan
     * ke IconEngine (yang membatalkan cache ikon).
     */
    fun selectIconPack(pkg: String?) {
        viewModelScope.launch {
            settingsRepository.setIconPack(pkg)
            iconEngine.setIconPack(pkg)
            val label = when (pkg) {
                null -> "sistem (bawaan)"
                VoltIconPack.VOLT_ICON_PACK_ID -> "Volt (bawaan)"
                else -> pkg
            }
            AppLogger.log(
                "pengaturan",
                "Icon pack diganti: $label."
            )
        }
    }

    /** Membaca ulang status admin perangkat dari sistem. */
    fun refreshDeviceAdminState() {
        _deviceAdminActive.value = screenLockManager.isAdminActive()
    }

    /** Intent sistem untuk meminta pengguna mengaktifkan admin perangkat. */
    fun deviceAdminActivationIntent(): Intent {
        return screenLockManager.activationIntent()
    }

    /** Menonaktifkan admin perangkat Slauncher. */
    fun deactivateDeviceAdmin() {
        screenLockManager.deactivateAdmin()
        refreshDeviceAdminState()
        AppLogger.log("pengaturan", "Admin perangkat dinonaktifkan.")
    }

    fun unhideApp(packageName: String) {
        viewModelScope.launch {
            launcherDataRepository.unhideApp(packageName)
            AppLogger.log("pengaturan", "Aplikasi ditampilkan kembali.")
        }
    }

    /** Menulis cadangan ke URI yang dipilih pengguna lewat SAF. */
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                backupManager.exportTo(uri)
                _backupStatus.value = "Cadangan tersimpan."
                AppLogger.log("pengaturan", "Cadangan tersimpan.")
            } catch (e: Exception) {
                _backupStatus.value = "Cadangan gagal: ${e.message}"
                AppLogger.log("pengaturan", "Cadangan gagal: ${e.message}")
            }
        }
    }

    /** Membaca file cadangan dan menggabungkannya dengan data saat ini. */
    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                val summary = backupManager.importFrom(uri)
                _backupStatus.value = "Pulih: ${summary.foldersCreated} folder baru, " +
                    "${summary.foldersMerged} folder digabung, " +
                    "${summary.appsAdded} aplikasi ditambah, " +
                    "${summary.hiddenAdded} aplikasi tersembunyi."
                AppLogger.log(
                    "pengaturan",
                    "Pulihkan cadangan: ${summary.foldersCreated} folder baru, " +
                        "${summary.foldersMerged} digabung, " +
                        "${summary.appsAdded} aplikasi, " +
                        "${summary.hiddenAdded} tersembunyi."
                )
            } catch (e: Exception) {
                _backupStatus.value = "Pulihkan gagal: ${e.message}"
                AppLogger.log("pengaturan", "Pulihkan gagal: ${e.message}")
            }
        }
    }

    fun clearBackupStatus() {
        _backupStatus.value = null
    }

    /** Sumber wallpaper: "system" (sistem), "builtin", atau "custom". */
    fun setWallpaperSource(source: String) {
        viewModelScope.launch {
            settingsRepository.setWallpaperSource(source)
            _wallpaperStatus.value = when (source) {
                WALLPAPER_SOURCE_SYSTEM -> "Wallpaper sistem dipakai."
                WALLPAPER_SOURCE_BUILTIN -> "Wallpaper bawaan dipakai."
                WALLPAPER_SOURCE_CUSTOM -> "Wallpaper sendiri dipakai."
                else -> null
            }
            val label = when (source) {
                WALLPAPER_SOURCE_SYSTEM -> "sistem"
                WALLPAPER_SOURCE_BUILTIN -> "bawaan"
                WALLPAPER_SOURCE_CUSTOM -> "sendiri"
                else -> source
            }
            AppLogger.log("pengaturan", "Wallpaper diubah ke $label.")
        }
    }

    /** Memilih satu wallpaper bawaan (sekaligus mengaktifkan sumber bawaan). */
    fun setWallpaperBuiltin(id: String) {
        viewModelScope.launch {
            settingsRepository.setWallpaperBuiltinId(id)
            settingsRepository.setWallpaperSource(WALLPAPER_SOURCE_BUILTIN)
            _wallpaperStatus.value = "Wallpaper bawaan dipakai."
            AppLogger.log("pengaturan", "Wallpaper bawaan dipakai.")
        }
    }

    /**
     * Menyimpan gambar pilihan pengguna sebagai wallpaper sendiri lalu
     * mengaktifkannya. Bila gambar gagal dibaca/didekode, sumber tidak
     * diubah dan status menampilkan kegagalan.
     */
    fun saveCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                wallpaperRepository.saveCustomWallpaper(uri)
            }
            if (saved) {
                settingsRepository.setWallpaperSource(WALLPAPER_SOURCE_CUSTOM)
                _wallpaperStatus.value = "Wallpaper sendiri dipakai."
                AppLogger.log("pengaturan", "Wallpaper sendiri disimpan dan dipakai.")
            } else {
                _wallpaperStatus.value =
                    "Gambar tidak bisa dipakai sebagai wallpaper."
                AppLogger.log("pengaturan", "Wallpaper sendiri gagal disimpan.")
            }
        }
    }
}
