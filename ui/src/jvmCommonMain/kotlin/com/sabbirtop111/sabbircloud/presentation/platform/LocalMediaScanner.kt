package com.sabbirtop111.sabbircloud.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf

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
 * Lists photos and videos from anywhere on this device and opens them
 * in the platform viewer.
 */
interface LocalMediaScanner {

    suspend fun loadMedia(): List<LocalMediaItem>

    fun open(item: LocalMediaItem)
}

val LocalLocalMediaScanner = staticCompositionLocalOf<LocalMediaScanner> {
    error("LocalMediaScanner is not provided")
}
