package com.arbdevai.slauncher.core.icons

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Entry point Hilt untuk mengambil [IconEngine] dari composable yang
 * tidak memiliki akses injeksi langsung (misalnya komponen UI generik
 * yang dipakai dari luar graph Hilt).
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface IconEngineEntryPoint {

    fun iconEngine(): IconEngine
}
