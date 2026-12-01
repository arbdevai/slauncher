package com.arbdevai.slauncher.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Satu folder aplikasi di Home.
 *
 * @param id kunci utama, dibuat otomatis.
 * @param name nama folder yang tampil di grid dan di sheet folder.
 * @param position urutan folder di grid Home, dihitung saat folder dibuat.
 */
@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Int
)

/**
 * Keanggotaan satu aplikasi di satu folder. Kunci utama gabungan
 * folderId + packageName; satu aplikasi hanya ada di satu folder
 * dalam satu waktu. Baris ikut terhapus saat foldernya dihapus.
 */
@Entity(
    tableName = "folder_apps",
    primaryKeys = ["folderId", "packageName"],
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("folderId")]
)
data class FolderAppEntity(
    val folderId: Long,
    val packageName: String,
    val position: Int
)

/** Satu aplikasi yang disembunyikan dari Home, drawer, dan search. */
@Entity(tableName = "hidden_apps")
data class HiddenAppEntity(
    @PrimaryKey val packageName: String
)

@Dao
interface LauncherDao {

    @Query("SELECT * FROM folders ORDER BY position ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folder_apps ORDER BY position ASC")
    fun observeFolderApps(): Flow<List<FolderAppEntity>>

    @Query("SELECT * FROM hidden_apps")
    fun observeHiddenApps(): Flow<List<HiddenAppEntity>>

    @Insert
    suspend fun insertFolder(folder: FolderEntity): Long

    @Query("UPDATE folders SET name = :name WHERE id = :id")
    suspend fun renameFolder(id: Long, name: String): Int

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolder(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFolderApp(app: FolderAppEntity)

    @Query("DELETE FROM folder_apps WHERE folderId = :folderId AND packageName = :packageName")
    suspend fun deleteFolderApp(folderId: Long, packageName: String): Int

    @Query("DELETE FROM folder_apps WHERE packageName = :packageName")
    suspend fun deletePackageFromAllFolders(packageName: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHiddenApp(app: HiddenAppEntity)

    @Query("DELETE FROM hidden_apps WHERE packageName = :packageName")
    suspend fun deleteHiddenApp(packageName: String): Int

    @Query("SELECT MAX(position) FROM folders")
    suspend fun maxFolderPosition(): Int?

    @Query("SELECT MAX(position) FROM folder_apps WHERE folderId = :folderId")
    suspend fun maxFolderAppPosition(folderId: Long): Int?

    @Query("SELECT * FROM folders WHERE name = :name LIMIT 1")
    suspend fun findFolderByName(name: String): FolderEntity?

    @Query("SELECT * FROM folders")
    suspend fun getAllFolders(): List<FolderEntity>

    @Query("SELECT * FROM folder_apps")
    suspend fun getAllFolderApps(): List<FolderAppEntity>

    @Query("SELECT * FROM hidden_apps")
    suspend fun getAllHiddenApps(): List<HiddenAppEntity>
}

/**
 * Database lokal launcher (`launcher.db`, versi 1): folder, isi folder,
 * dan aplikasi tersembunyi. Versi 1 belum pernah dirilis, jadi migrasi
 * destruktif dipakai bila skema berubah di masa depan.
 */
@Database(
    entities = [FolderEntity::class, FolderAppEntity::class, HiddenAppEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LauncherDatabase : RoomDatabase() {

    abstract fun launcherDao(): LauncherDao
}
