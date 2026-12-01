package com.arbdevai.slauncher.data.model

import android.content.ComponentName
import android.os.UserHandle

data class AppInfo(
    val packageName: String,
    val label: String,
    val componentName: ComponentName,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val user: UserHandle
)
