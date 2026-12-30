package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.ui.graphics.ImageBitmap

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val versionName: String,
    val sizeBytes: Long,
    val isSystem: Boolean
)

interface InstalledAppsLoader {

    suspend fun loadApps(): List<InstalledAppInfo>

    suspend fun loadIcon(packageName: String): ImageBitmap?

    fun openAppInfo(packageName: String)

    suspend fun shareAppApk(app: InstalledAppInfo)
}
