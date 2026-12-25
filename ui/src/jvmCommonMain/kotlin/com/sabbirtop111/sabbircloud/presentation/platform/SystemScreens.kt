package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

interface SystemScreens {

    fun openAppSettings()

    fun openAllFilesAccess()

    fun openBatteryOptimization()

    fun openAutoStartSettings()
}

val LocalSystemScreens = staticCompositionLocalOf<SystemScreens> {
    error("SystemScreens is not provided")
}
