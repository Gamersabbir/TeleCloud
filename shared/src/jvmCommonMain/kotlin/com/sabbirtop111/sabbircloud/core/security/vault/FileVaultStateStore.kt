package com.sabbirtop111.sabbircloud.core.security.vault

import com.sabbirtop111.sabbircloud.core.files.AppStoragePaths
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Stores only the encrypted vault state blob. The blob is fixed-size, so this file does not
 * reveal vault file metadata or which optional key slots are populated.
 */
class FileVaultStateStore(
    private val storagePaths: AppStoragePaths
) : VaultStateStore {

    private val directory: File
        get() = File(storagePaths.filesDir, DIRECTORY_NAME)

    private val stateFile: File
        get() = File(directory, STATE_FILE_NAME)

    override fun load(): ByteArray? {
        val file = stateFile
        return if (file.exists()) file.readBytes() else null
    }

    override fun clear() {
        runCatching { File(directory, STATE_FILE_NAME).delete() }
        runCatching { File(directory, TEMP_FILE_NAME).delete() }
    }

    override fun save(blob: ByteArray) {
        val dir = directory
        dir.mkdirs()

        val temporary = File(dir, TEMP_FILE_NAME)
        temporary.writeBytes(blob)
        try {
            Files.move(
                temporary.toPath(),
                stateFile.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(
                temporary.toPath(),
                stateFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING
            )
        }
    }

    private companion object {
        const val DIRECTORY_NAME = "vault"
        const val STATE_FILE_NAME = "state.bin"
        const val TEMP_FILE_NAME = "state.bin.tmp"
    }
}
