package com.arbdevai.slauncher.di

import com.arbdevai.slauncher.core.icons.IconEngine
import com.arbdevai.slauncher.core.icons.IconEngineImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binding Hilt untuk IconEngine. */
@Module
@InstallIn(SingletonComponent::class)
object IconModule {

    @Provides
    @Singleton
    fun provideIconEngine(impl: IconEngineImpl): IconEngine = impl
}
