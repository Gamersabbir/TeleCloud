package com.sabbirtop111.sabbircloud.desktop.ui

import androidx.compose.ui.graphics.ImageBitmap
import com.sabbirtop111.sabbircloud.presentation.platform.InstalledAppInfo
import com.sabbirtop111.sabbircloud.presentation.platform.InstalledAppsLoader

object DesktopInstalledApps : InstalledAppsLoader {

    override suspend fun loadApps(): List<InstalledAppInfo> = emptyList()

    override suspend fun loadIcon(packageName: String): ImageBitmap? = null

    override fun openAppInfo(packageName: String) = Unit

    override suspend fun shareAppApk(app: InstalledAppInfo) = Unit
}
