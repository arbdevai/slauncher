package com.arbdevai.slauncher.data.repository

import com.arbdevai.slauncher.data.db.FolderAppEntity
import com.arbdevai.slauncher.data.db.FolderEntity
import com.arbdevai.slauncher.data.db.HiddenAppEntity
import com.arbdevai.slauncher.data.db.LauncherDao
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Satu folder beserta daftar package aplikasi di dalamnya, terurut. */
data class FolderWithApps(
    val id: Long,
    val name: String,
    val position: Int,
    val packages: List<String>
)

/**
 * Repository folder dan aplikasi tersembunyi, di atas Room.
 * Satu aplikasi hanya ada di satu folder: menambah aplikasi ke folder
 * lain memindahkannya dari folder lama. Menghapus folder tidak
 * menghapus aplikasinya — aplikasi kembali tampil di grid Home.
 */
@Singleton
class LauncherDataRepository @Inject constructor(
    private val dao: LauncherDao
) {

    val folders: Flow<List<FolderWithApps>> = combine(
        dao.observeFolders(),
        dao.observeFolderApps()
    ) { folders, folderApps ->
        folders.map { folder ->
            val packages = folderApps
                .filter { app -> app.folderId == folder.id }
                .sortedBy { app -> app.position }
                .map { app -> app.packageName }
            FolderWithApps(
                id = folder.id,
                name = folder.name,
                position = folder.position,
                packages = packages
            )
        }
    }

    val hiddenPackages: Flow<Set<String>> = dao.observeHiddenApps()
        .map { hidden -> hidden.map { app -> app.packageName }.toSet() }

    suspend fun createFolder(name: String): Long {
        val position = (dao.maxFolderPosition() ?: -1) + 1
        return dao.insertFolder(FolderEntity(name = name, position = position))
    }

    suspend fun renameFolder(id: Long, name: String): Int {
        return dao.renameFolder(id, name)
    }

    suspend fun deleteFolder(id: Long): Int {
        return dao.deleteFolder(id)
    }

    suspend fun addAppToFolder(folderId: Long, packageName: String) {
        dao.deletePackageFromAllFolders(packageName)
        val position = (dao.maxFolderAppPosition(folderId) ?: -1) + 1
        dao.insertFolderApp(
            FolderAppEntity(
                folderId = folderId,
                packageName = packageName,
                position = position
            )
        )
    }

    suspend fun removeAppFromFolder(folderId: Long, packageName: String): Int {
        return dao.deleteFolderApp(folderId, packageName)
    }

    suspend fun hideApp(packageName: String) {
        dao.insertHiddenApp(HiddenAppEntity(packageName))
    }

    suspend fun unhideApp(packageName: String): Int {
        return dao.deleteHiddenApp(packageName)
    }

    suspend fun findFolderByName(name: String): FolderEntity? {
        return dao.findFolderByName(name)
    }

    suspend fun snapshotFolders(): List<FolderWithApps> {
        return folders.first()
    }

    suspend fun snapshotHidden(): Set<String> {
        return hiddenPackages.first()
    }
}
