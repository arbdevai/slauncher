package com.arbdevai.slauncher.di

import android.content.Context
import com.arbdevai.slauncher.feature.updater.GithubApi
import com.arbdevai.slauncher.feature.updater.UpdateChecker
import com.arbdevai.slauncher.feature.updater.UpdateDownloader
import com.arbdevai.slauncher.feature.updater.UpdateInstaller
import com.arbdevai.slauncher.feature.updater.UpdateManager
import com.arbdevai.slauncher.feature.updater.createGithubApi
import com.arbdevai.slauncher.feature.updater.createUpdateHttpClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

/** Binding Hilt untuk in-app updater (Retrofit + OkHttp + WorkManager). */
@Module
@InstallIn(SingletonComponent::class)
object UpdateModule {

    @Provides
    @Singleton
    fun provideUpdateHttpClient(): OkHttpClient = createUpdateHttpClient()

    @Provides
    @Singleton
    fun provideGithubApi(client: OkHttpClient): GithubApi {
        val json = Json { ignoreUnknownKeys = true }
        return createGithubApi(json, client)
    }

    @Provides
    @Singleton
    fun provideUpdateChecker(api: GithubApi): UpdateChecker = UpdateChecker(api)

    @Provides
    @Singleton
    fun provideUpdateDownloader(
        @ApplicationContext context: Context,
        client: OkHttpClient
    ): UpdateDownloader = UpdateDownloader(context, client)

    @Provides
    @Singleton
    fun provideUpdateInstaller(
        @ApplicationContext context: Context
    ): UpdateInstaller = UpdateInstaller(context)

    @Provides
    @Singleton
    fun provideUpdateManager(
        @ApplicationContext context: Context,
        checker: UpdateChecker,
        downloader: UpdateDownloader,
        installer: UpdateInstaller
    ): UpdateManager = UpdateManager(context, checker, downloader, installer)
}
