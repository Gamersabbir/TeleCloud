package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import coil3.compose.AsyncImage

@Composable
actual fun LocalMediaPhoto(
    model: Any,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        modifier = modifier.fillMaxSize()
    )
}

/** Desktop already has a VLC preview elsewhere; local files open externally. */
@Composable
actual fun LocalMediaVideo(
    path: String,
    active: Boolean,
    onOpenExternal: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(path) {
        onOpenExternal()
    }
}
