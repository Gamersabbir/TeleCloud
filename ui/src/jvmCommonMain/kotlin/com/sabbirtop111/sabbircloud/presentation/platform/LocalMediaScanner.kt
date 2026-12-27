package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import java.io.File

/**
 * One photo/video that lives on this device (outside the cloud index),
 * as found by scanning device storage like Google Photos does.
 */
data class LocalMediaItem(
    val id: String,
    val path: String,
    val name: String,
    val isVideo: Boolean,
    val durationMs: Long?,
    val dateTakenMs: Long,
    val sizeBytes: Long
)

/**
 * Lists photos and videos from anywhere on this device and renders them
 * inside the in-app viewer.
 */
interface LocalMediaScanner {

    suspend fun loadMedia(): List<LocalMediaItem>

    fun open(item: LocalMediaItem)

    /** One viewer page. Platforms without an in-app player fall back to [open] for video. */
    @Composable
    fun MediaPage(item: LocalMediaItem, isActive: Boolean, modifier: Modifier) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            AsyncImage(
                model = File(item.path),
                contentDescription = item.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            if (item.isVideo) {
                IconButton(onClick = { open(item) }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = item.name, tint = Color.White)
                }
            }
        }
    }
}

val LocalLocalMediaScanner = staticCompositionLocalOf<LocalMediaScanner> {
    error("LocalMediaScanner is not provided")
}
