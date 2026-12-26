package com.sabbirtop111.sabbircloud.desktop.ui

import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaItem
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.io.File

/**
 * Scans the usual media folders under the user's home directory,
 * like a desktop photo manager would.
 */
class DesktopLocalMediaScanner : LocalMediaScanner {

    override suspend fun loadMedia(): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val home = File(System.getProperty("user.home") ?: return@withContext emptyList())
        val roots = listOf("Pictures", "Videos", "Movies", "Downloads", "DCIM")
            .map { File(home, it) }
            .filter { it.isDirectory }

        val items = mutableListOf<LocalMediaItem>()
        for (root in roots) {
            root.walkTopDown()
                .maxDepth(MAX_DEPTH)
                .filter { it.isFile }
                .forEach { file ->
                    val extension = file.extension.lowercase()
                    val isVideo = extension in VIDEO_EXTENSIONS
                    if (isVideo || extension in IMAGE_EXTENSIONS) {
                        items += LocalMediaItem(
                            id = file.absolutePath,
                            path = file.absolutePath,
                            name = file.name,
                            isVideo = isVideo,
                            durationMs = null,
                            dateTakenMs = file.lastModified(),
                            sizeBytes = file.length()
                        )
                    }
                }
        }

        items
            .sortedByDescending { it.dateTakenMs }
            .distinctBy { it.path }
            .take(MAX_ITEMS)
    }

    override fun open(item: LocalMediaItem) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(File(item.path))
            }
        } catch (e: Exception) {
            // No handler registered for this file.
        }
    }

    private companion object {
        const val MAX_DEPTH = 4
        const val MAX_ITEMS = 3000
        val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif")
        val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "mov", "avi", "webm", "3gp", "m4v")
    }
}
