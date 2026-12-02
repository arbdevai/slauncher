package com.arbdevai.slauncher.data.backup

import android.content.Context
import android.net.Uri
import com.arbdevai.slauncher.data.repository.LauncherDataRepository
import com.arbdevai.slauncher.data.settings.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Isi file cadangan Slauncher (JSON, versi 1).
 *
 * Semua field pengaturan bersifat nullable dan tidak ditulis bila null:
 * saat impor, hanya field yang ada di file yang menimpa pengaturan,
 * field yang tidak ada dibiarkan apa adanya. Folder digabung
 * berdasarkan nama (nama sama = isi digabung, nama baru = folder baru)
 * dan aplikasi tersembunyi digabung, bukan diganti.
 */
@Serializable
data class SlauncherBackup(
    val version: Int = 1,
    val settings: BackupSettingsData? = null,
    val folders: List<BackupFolderData> = emptyList(),
    val hiddenApps: List<String> = emptyList()
)

@Serializable
data class BackupSettingsData(
    val gridColumns: Int? = null,
    val iconPackPackage: String? = null,
    val themeMode: String? = null,
    val drawerSort: String? = null,
    val recentsGestureEnabled: Boolean? = null,
    val dockApps: List<String>? = null,
    val favoriteApps: List<String>? = null,
    val wallpaperSource: String? = null,
    val wallpaperBuiltinId: String? = null,
    val deviceStatusCardEnabled: Boolean? = null
)

@Serializable
data class BackupFolderData(
    val name: String,
    val apps: List<String> = emptyList()
)

/** Ringkasan hasil impor, untuk ditampilkan sebagai status di Settings. */
data class BackupImportSummary(
    val foldersCreated: Int,
    val foldersMerged: Int,
    val appsAdded: Int,
    val hiddenAdded: Int,
    val settingsApplied: Boolean
)

/**
 * Ekspor dan impor cadangan lewat Storage Access Framework.
 * Tidak memakai library tambahan: JSON memakai kotlinx-serialization
 * yang sudah ada di proyek.
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val launcherDataRepository: LauncherDataRepository
) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    /** Menulis cadangan lengkap ke URI yang dipilih pengguna. */
    suspend fun exportTo(uri: Uri) {
        val settings = settingsRepository.settings.first()
        val folders = launcherDataRepository.snapshotFolders()
        val hidden = launcherDataRepository.snapshotHidden()
        val backup = SlauncherBackup(
            version = BACKUP_VERSION,
            settings = BackupSettingsData(
                gridColumns = settings.gridColumns,
                iconPackPackage = settings.iconPackPackage,
                themeMode = settings.themeMode,
                drawerSort = settings.drawerSort,
                recentsGestureEnabled = settings.recentsGestureEnabled,
                dockApps = settings.dockApps,
                favoriteApps = settings.favoriteApps,
                wallpaperSource = settings.wallpaperSource,
                wallpaperBuiltinId = settings.wallpaperBuiltinId,
                deviceStatusCardEnabled = settings.deviceStatusCardEnabled
            ),
            folders = folders.map { folder ->
                BackupFolderData(name = folder.name, apps = folder.packages)
            },
            hiddenApps = hidden.toList()
        )
        val text = json.encodeToString(backup)
        val written = context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(text.toByteArray(Charsets.UTF_8))
            true
        } ?: false
        if (!written) {
            throw IOException("Tidak bisa membuka file tujuan")
        }
    }

    /**
     * Membaca cadangan dari URI dan menggabungkannya dengan data saat ini.
     * Pengaturan: hanya field yang ada di file yang diterapkan. Folder:
     * nama sama digabung isinya (aplikasi yang sudah ada tidak diduplikasi),
     * nama baru dibuat. Aplikasi tersembunyi: digabung.
     */
    suspend fun importFrom(uri: Uri): BackupImportSummary {
        val text = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.readBytes().toString(Charsets.UTF_8)
        } ?: throw IOException("Tidak bisa membuka file cadangan")
        val backup = json.decodeFromString<SlauncherBackup>(text)

        var settingsApplied = false
        val backupSettings = backup.settings
        if (backupSettings != null) {
            backupSettings.gridColumns?.let { columns ->
                settingsRepository.setGridColumns(columns)
                settingsApplied = true
            }
            backupSettings.iconPackPackage?.let { pack ->
                settingsRepository.setIconPack(pack)
                settingsApplied = true
            }
            backupSettings.themeMode?.let { mode ->
                settingsRepository.setThemeMode(mode)
                settingsApplied = true
            }
            backupSettings.drawerSort?.let { sort ->
                settingsRepository.setDrawerSort(sort)
                settingsApplied = true
            }
            backupSettings.recentsGestureEnabled?.let { enabled ->
                settingsRepository.setRecentsGestureEnabled(enabled)
                settingsApplied = true
            }
            backupSettings.dockApps?.let { dock ->
                settingsRepository.setDockApps(dock)
                settingsApplied = true
            }
            backupSettings.favoriteApps?.let { favorites ->
                settingsRepository.setFavoriteApps(favorites)
                settingsApplied = true
            }
            // Pilihan wallpaper ikut dicadangkan (pola nullable yang
            // sama; backup lama tanpa field ini tetap bisa diimpor).
            // Catatan: file gambar wallpaper sendiri (filesDir) TIDAK
            // ikut dalam JSON — bila sumbernya "custom" tapi filenya
            // tidak ada di perangkat tujuan, WallpaperRepository jatuh
            // ke wallpaper sistem.
            backupSettings.wallpaperSource?.let { source ->
                settingsRepository.setWallpaperSource(source)
                settingsApplied = true
            }
            backupSettings.wallpaperBuiltinId?.let { builtinId ->
                settingsRepository.setWallpaperBuiltinId(builtinId)
                settingsApplied = true
            }
            // Kartu Device Status ikut dicadangkan (pola nullable yang
            // sama; backup lama tanpa field ini tetap bisa diimpor
            // karena ignoreUnknownKeys + field nullable).
            backupSettings.deviceStatusCardEnabled?.let { enabled ->
                settingsRepository.setDeviceStatusCardEnabled(enabled)
                settingsApplied = true
            }
        }

        var foldersCreated = 0
        var foldersMerged = 0
        var appsAdded = 0
        for (folderData in backup.folders) {
            val name = folderData.name.trim()
            if (name.isEmpty()) continue
            val existing = launcherDataRepository.findFolderByName(name)
            val folderId = if (existing != null) {
                foldersMerged++
                existing.id
            } else {
                foldersCreated++
                launcherDataRepository.createFolder(name)
            }
            val currentPackages = launcherDataRepository.snapshotFolders()
                .firstOrNull { folder -> folder.id == folderId }
                ?.packages.orEmpty().toSet()
            for (packageName in folderData.apps) {
                if (packageName !in currentPackages) {
                    launcherDataRepository.addAppToFolder(folderId, packageName)
                    appsAdded++
                }
            }
        }

        var hiddenAdded = 0
        val currentHidden = launcherDataRepository.snapshotHidden()
        for (packageName in backup.hiddenApps) {
            if (packageName !in currentHidden) {
                launcherDataRepository.hideApp(packageName)
                hiddenAdded++
            }
        }

        return BackupImportSummary(
            foldersCreated = foldersCreated,
            foldersMerged = foldersMerged,
            appsAdded = appsAdded,
            hiddenAdded = hiddenAdded,
            settingsApplied = settingsApplied
        )
    }

    companion object {
        private const val BACKUP_VERSION = 1
    }
}
