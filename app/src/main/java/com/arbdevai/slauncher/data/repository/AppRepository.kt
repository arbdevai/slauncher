package com.arbdevai.slauncher.data.repository

import android.content.Context
import com.arbdevai.slauncher.data.model.AppInfo
import com.arbdevai.slauncher.data.model.ShortcutInfo
import kotlinx.coroutines.flow.StateFlow

interface AppRepository {

    val apps: StateFlow<List<AppInfo>>

    suspend fun refresh()

    fun search(query: String): List<AppInfo>

    fun launch(context: Context, app: AppInfo)

    fun openAppInfo(context: Context, app: AppInfo)

    fun uninstall(context: Context, app: AppInfo)

    fun getShortcuts(app: AppInfo): List<ShortcutInfo>

    fun launchShortcut(context: Context, app: AppInfo, shortcutId: String)
}
