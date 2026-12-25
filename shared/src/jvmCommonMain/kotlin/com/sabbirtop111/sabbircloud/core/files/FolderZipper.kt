package com.sabbirtop111.sabbircloud.core.files

import com.sabbirtop111.sabbircloud.core.telegram.TelegramClient
import com.sabbirtop111.sabbircloud.core.telegram.TelegramDownloadEvent
import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import java.io.File
import java.io.FileInputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class ZipItem(
    val entryName: String,
    val file: DriveFile
)

data class ZipOutcome(
    val savedAs: String?,
    val added: Int,
    val skipped: Int
)

/**
 * Builds a ZIP of the given files into the platform download location.
 * Local copies are zipped in place; remote-only files are downloaded first.
 * Encrypted files without a local copy are skipped: their remote copy is
 * sealed and useless outside the app.
 */
class FolderZipper(
    private val telegramClient: TelegramClient,
    private val downloadWriter: DownloadWriter
) {

    suspend fun zip(
        items: List<ZipItem>,
        zipName: String,
        onProgress: (done: Int, total: Int) -> Unit
    ): ZipOutcome = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext ZipOutcome(null, 0, 0)

        val tempDir = Files.createTempDirectory("sabbircloud-zip").toFile()
        try {
            var skipped = 0
            val prepared = ArrayList<Pair<String, File>>(items.size)
            items.forEachIndexed { index, item ->
                val source = resolveSource(item.file, tempDir)
                if (source != null) {
                    prepared += item.entryName to source
                } else {
                    skipped++
                }
                onProgress(index + 1, items.size)
            }

            if (prepared.isEmpty()) return@withContext ZipOutcome(null, 0, skipped)

            val saved = downloadWriter.write(zipName, "application/zip", null) { out ->
                ZipOutputStream(out.buffered()).use { zip ->
                    for ((entry, source) in prepared) {
                        zip.putNextEntry(ZipEntry(entry.replace('\\', '/')))
                        FileInputStream(source).use { input -> input.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }

            if (saved != null) {
                ZipOutcome(saved, prepared.size, skipped)
            } else {
                ZipOutcome(null, 0, items.size)
            }
        } finally {
            runCatching { tempDir.deleteRecursively() }
        }
    }

    private suspend fun resolveSource(file: DriveFile, tempDir: File): File? {
        file.localPath?.let { path ->
            val local = File(path)
            if (local.exists()) return local
        }
        if (file.isEncrypted) return null
        val remoteId = file.remoteFileId ?: return null
        return runCatching {
            val completed = telegramClient.downloadDocument(remoteId)
                .first { it is TelegramDownloadEvent.Completed }
            val downloaded = File((completed as TelegramDownloadEvent.Completed).localPath)
            if (downloaded.exists()) downloaded else null
        }.getOrNull()
    }
}
