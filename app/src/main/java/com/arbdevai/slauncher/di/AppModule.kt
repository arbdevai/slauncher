package com.arbdevai.slauncher.di

import android.content.Context
import androidx.room.Room
import com.arbdevai.slauncher.data.db.LauncherDao
import com.arbdevai.slauncher.data.db.LauncherDatabase
import com.arbdevai.slauncher.data.repository.AppRepository
import com.arbdevai.slauncher.data.repository.LauncherAppsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAppRepository(impl: LauncherAppsRepository): AppRepository = impl

    /**
     * Database lokal launcher. fallbackToDestructiveMigration dipakai
     * karena database masih versi 1 dan belum pernah dirilis: belum ada
     * data pengguna yang perlu dipertahankan lewat migrasi.
     */
    @Provides
    @Singleton
    fun provideLauncherDatabase(
        @ApplicationContext context: Context
    ): LauncherDatabase {
        return Room.databaseBuilder(
            context,
            LauncherDatabase::class.java,
            "launcher.db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    @Singleton
    fun provideLauncherDao(database: LauncherDatabase): LauncherDao {
        return database.launcherDao()
    }
}
