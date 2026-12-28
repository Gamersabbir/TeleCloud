package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

fun interface AppCloser {

    fun closeAppCompletely()
}

val LocalAppCloser = staticCompositionLocalOf<AppCloser> {
    error("AppCloser is not provided")
}
