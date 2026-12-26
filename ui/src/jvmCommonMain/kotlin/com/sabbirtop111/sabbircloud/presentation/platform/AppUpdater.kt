package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Downloads an update APK inside the app and hands it to the system installer.
 * Progress is a fraction in [0, 1], or negative when the total size is unknown.
 */
interface AppUpdater {

    fun download(
        apkUrl: String,
        onProgress: (Float) -> Unit,
        onComplete: () -> Unit,
        onError: () -> Unit
    )

    fun cancel()
}

val LocalAppUpdater = staticCompositionLocalOf<AppUpdater> {
    error("AppUpdater is not provided")
}
