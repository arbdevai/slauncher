package com.arbdevai.slauncher.di

import com.arbdevai.slauncher.data.repository.AppRepository
import com.arbdevai.slauncher.data.repository.LauncherAppsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAppRepository(impl: LauncherAppsRepository): AppRepository = impl
}
