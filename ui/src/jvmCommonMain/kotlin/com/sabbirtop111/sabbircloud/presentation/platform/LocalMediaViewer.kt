package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Full-screen photo with pinch zoom, Google Photos style. */
@Composable
expect fun LocalMediaPhoto(
    model: Any,
    contentDescription: String?,
    modifier: Modifier = Modifier
)

/**
 * Inline playback of a device-local video file. [active] is true while this
 * item is the page currently shown in the viewer pager; playback pauses
 * while it is not. [onOpenExternal] is the fallback for formats the inline
 * player cannot decode.
 */
@Composable
expect fun LocalMediaVideo(
    path: String,
    active: Boolean,
    onOpenExternal: () -> Unit,
    modifier: Modifier = Modifier
)
