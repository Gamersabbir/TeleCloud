package com.sabbirtop111.sabbircloud.desktop.files

import com.sabbirtop111.sabbircloud.core.files.DownloadWriter
import com.sabbirtop111.sabbircloud.core.files.FileCopyFinder
import com.sabbirtop111.sabbircloud.core.files.FileNameUtils
import com.sabbirtop111.sabbircloud.core.files.FilePartialDownload
import com.sabbirtop111.sabbircloud.core.files.PartialDownload
import com.sabbirtop111.sabbircloud.domain.repository.SettingsRepository
import java.io.File
import java.io.OutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class DesktopDownloadWriter(
    private val settingsRepository: SettingsRepository
) : DownloadWriter {

    override fun write(
        fileName: String,
        mimeType: String,
        folderPath: String?,
        body: (OutputStream) -> Unit
    ): String? {
        val destination = runCatching {
            val target = directoryFor(folderPath)
            target.mkdirs()

            val unique = FileNameUtils.uniqueName(FileNameUtils.sanitize(fileName)) { candidate ->
                File(target, candidate).exists()
            }
            File(target, unique)
        }.getOrNull() ?: return null

        return runCatching {
            destination.outputStream().use(body)
            destination.absolutePath
        }.getOrElse {
            destination.delete()
            null
        }
    }

    override fun openPartial(
        fileName: String,
        mimeType: String,
        folderPath: String?,
        token: String?
    ): PartialDownload? = runCatching {
        FilePartialDownload.open(directoryFor(folderPath), fileName, token)
    }.getOrNull()

    override fun freeBytes(folderPath: String?): Long? = runCatching {
        val target = directoryFor(folderPath)
        target.mkdirs()
        target.usableSpace.takeIf { it > 0 }
    }.getOrNull()

    override fun downloadRoot(): File = directoryFor(null)

    override fun findCopy(
        fileName: String,
        folderPath: String?,
        sizeBytes: Long,
        contentHash: String
    ): String? = runCatching {
        FileCopyFinder.find(
            directoryFor(folderPath),
            FileNameUtils.sanitize(fileName),
            sizeBytes,
            contentHash
        )
    }.getOrNull()

    private fun directoryFor(folderPath: String?): File {
        val configured = runBlocking { settingsRepository.preferences.first() }.downloadDirectory
        val base = configured?.let(::File)
            ?: File(System.getProperty("user.home"), "Downloads")
        val root = File(base, ROOT_DIR)

        return folderPath
            ?.split('/')
            ?.filter { it.isNotBlank() }
            ?.fold(root) { parent, segment -> File(parent, FileNameUtils.sanitize(segment)) }
            ?: root
    }

    private companion object {
        const val ROOT_DIR = "SABBIR-Cloud"
    }
}
