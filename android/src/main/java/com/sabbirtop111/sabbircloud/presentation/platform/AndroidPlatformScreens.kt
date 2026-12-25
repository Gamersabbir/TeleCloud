package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.runtime.Composable
import com.sabbirtop111.sabbircloud.presentation.preview.PreviewScreen

object AndroidPlatformScreens : PlatformScreens {

    @Composable
    override fun Preview(onBack: () -> Unit, onEditNote: (String, String) -> Unit) {
        PreviewScreen(onBack = onBack, onEditNote = onEditNote)
    }
}
