package com.sabbirtop111.sabbircloud.desktop.ui

import androidx.compose.runtime.Composable
import com.sabbirtop111.sabbircloud.presentation.platform.PlatformScreens

object DesktopPlatformScreens : PlatformScreens {

    @Composable
    override fun Preview(onBack: () -> Unit, onEditNote: (String, String) -> Unit) {
        DesktopPreviewScreen(onBack = onBack)
    }
}
