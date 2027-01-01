package com.sabbirtop111.sabbircloud.core.security.vault

import com.sabbirtop111.sabbircloud.core.crypto.SecureFileDeleter
import com.sabbirtop111.sabbircloud.core.crypto.StreamCrypto
import com.sabbirtop111.sabbircloud.core.files.AppStoragePaths
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.SecureRandom

/**
 * Decoy vault storage (step 5). Everything stays on this device:
 *
 * - encrypted file blobs under `files/vault-decoy/blobs/<id>.enc` (chunked AES-256-GCM),
 * - an encrypted index blob (`index.enc`) and per-file encrypted caption sidecars (`meta/`),
 * - no Telegram channel, no Room rows, nothing in logs or transfer tables.
 *
 * Decrypted preview/export temps go to the same `cache/vault/` directory the real vault uses,
 * so the existing lock cleanup wipes them. Reinstalling the app loses the decoy vault: the
 * setup dialog warns about this before the decoy PIN is accepted.
 */
class VaultDecoyService(
    private val storagePaths: AppStoragePaths,
    private val streamCrypto: StreamCrypto,
    private val secureFileDeleter: SecureFileDeleter
) {

    private val secureRandom = SecureRandom()

    private val rootDir: File
        get() = File(storagePaths.filesDir, DECOY_DIR).apply { mkdirs() }

    private val blobsDir: File
        get() = File(rootDir, "blobs").apply { mkdirs() }

    private val metaDir: File
        get() = File(rootDir, "meta").apply { mkdirs() }

    private val indexFile: File
        get() = File(rootDir, "index.enc")

    private val viewDir: File
        get() = File(storagePaths.cacheDir, "vault/view").apply { mkdirs() }

    private val exportDir: File
        get() = File(storagePaths.cacheDir, "vault/export").apply { mkdirs() }

    /** Loads the local encrypted index and reconciles any caption sidecars it does not know. */
    fun loadIndex(masterKey: ByteArray): VaultIndex {
        val fromIndex = readIndex(masterKey)
        val knownIds = fromIndex.entries.map { it.id }.toSet()
        val reconciled = fromIndex.entries.toMutableList()

        metaDir.listFiles()?.forEach { meta ->
            if (!meta.name.endsWith(".meta")) return@forEach
            val entry = readMeta(masterKey, meta) ?: return@forEach
            if (entry.id in knownIds) return@forEach
            if (!File(blobsDir, "${entry.id}.enc").isFile) return@forEach
            reconciled += entry
        }

        return fromIndex.copy(entries = reconciled)
    }

    /**
     * Encrypts one local file into the decoy store. The original is deleted only after the
     * blob, its caption sidecar and the index commit all succeeded (and never while locked).
     */
    fun addFile(
        masterKey: ByteArray,
        sourcePath: String,
        displayName: String,
        mimeType: String,
        deleteOriginal: Boolean,
        isUnlocked: () -> Boolean
    ): VaultFileService.AddOutcome {
        val source = File(sourcePath)
        if (!source.isFile) return VaultFileService.AddOutcome.Failed

        val entryId = randomHex()
        val entry = VaultEntry(
            id = entryId,
            fileName = displayName,
            mimeType = mimeType,
            plainSize = source.length(),
            createdAtMs = System.currentTimeMillis()
        )
        val blob = File(blobsDir, "$entryId.enc")
        return try {
            FileInputStream(source).use { input ->
                FileOutputStream(blob).use { output ->
                    streamCrypto.encryptStream(masterKey, input, output)
                }
            }
            if (blob.length() != streamCrypto.storedSize(entry.plainSize)) {
                return VaultFileService.AddOutcome.Failed
            }
            if (!writeMeta(masterKey, entry)) return VaultFileService.AddOutcome.Failed

            if (!isUnlocked()) return VaultFileService.AddOutcome.LockedAbort

            val current = loadIndex(masterKey)
            val updated = current.copy(
                entries = current.entries.filter { it.id != entry.id } + entry
            )
            if (!saveIndex(masterKey, updated)) return VaultFileService.AddOutcome.Failed

            if (deleteOriginal && isUnlocked()) {
                runCatching { secureFileDeleter.delete(source) }
            }
            VaultFileService.AddOutcome.Committed(entry)
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            VaultFileService.AddOutcome.Failed
        }
    }

    fun preparePreview(masterKey: ByteArray, entry: VaultEntry): File? {
        val output = File(viewDir, "${entry.id}${sanitizedExtension(entry.fileName)}")
        return decryptBlob(masterKey, entry, output)
    }

    fun prepareExport(masterKey: ByteArray, entry: VaultEntry): File? {
        val output = File(exportDir, sanitizeFileName(entry.fileName))
        return decryptBlob(masterKey, entry, output)
    }

    fun renameEntry(
        masterKey: ByteArray,
        entry: VaultEntry,
        newName: String,
        isUnlocked: () -> Boolean
    ): Boolean {
        if (!isUnlocked()) return false
        val current = loadIndex(masterKey)
        if (current.entries.none { it.id == entry.id }) return false
        val renamed = entry.copy(fileName = newName)
        if (!writeMeta(masterKey, renamed)) return false
        val updated = current.copy(
            entries = current.entries.map { if (it.id == entry.id) renamed else it }
        )
        return saveIndex(masterKey, updated)
    }

    fun deleteEntry(masterKey: ByteArray, entry: VaultEntry): Boolean {
        val current = loadIndex(masterKey)
        val updated = current.copy(entries = current.entries.filter { it.id != entry.id })
        if (!saveIndex(masterKey, updated)) return false

        File(blobsDir, "${entry.id}.enc").delete()
        File(metaDir, "${entry.id}.meta").delete()
        File(viewDir, "${entry.id}${sanitizedExtension(entry.fileName)}").delete()
        return true
    }

    /** Deletes the whole local decoy store (forgot-PIN restore and decoy removal). */
    fun wipeAll() {
        runCatching { rootDir.deleteRecursively() }
    }

    private fun decryptBlob(masterKey: ByteArray, entry: VaultEntry, output: File): File? {
        val blob = File(blobsDir, "${entry.id}.enc")
        if (!blob.isFile) return null
        return try {
            FileInputStream(blob).use { input ->
                FileOutputStream(output).use { cryptoOut ->
                    streamCrypto.decryptStream(masterKey, input, cryptoOut)
                }
            }
            if (output.length() != entry.plainSize) {
                output.delete()
                return null
            }
            output
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            output.delete()
            null
        }
    }

    private fun readIndex(masterKey: ByteArray): VaultIndex {
        if (!indexFile.isFile) return VaultIndex()
        return runCatching {
            val plain = streamCrypto.decryptBytes(masterKey, indexFile.readBytes())
            try {
                VaultIndexCodec.decodeIndex(plain) ?: VaultIndex()
            } finally {
                plain.fill(0)
            }
        }.getOrDefault(VaultIndex())
    }

    private fun saveIndex(masterKey: ByteArray, index: VaultIndex): Boolean = runCatching {
        val plain = VaultIndexCodec.encodeIndex(index)
        val cipherText = try {
            streamCrypto.encryptBytes(masterKey, plain)
        } finally {
            plain.fill(0)
        }
        try {
            val temp = File(rootDir, "index.enc.tmp")
            temp.writeBytes(cipherText)
            try {
                Files.move(
                    temp.toPath(),
                    indexFile.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: Exception) {
                Files.move(temp.toPath(), indexFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            true
        } finally {
            cipherText.fill(0)
        }
    }.getOrDefault(false)

    private fun writeMeta(masterKey: ByteArray, entry: VaultEntry): Boolean = runCatching {
        val meta = VaultIndexCodec.encodeCaption(entry)
        val sealed = try {
            streamCrypto.encryptBytes(masterKey, meta)
        } finally {
            meta.fill(0)
        }
        try {
            File(metaDir, "${entry.id}.meta").writeBytes(sealed)
            true
        } finally {
            sealed.fill(0)
        }
    }.getOrDefault(false)

    private fun readMeta(masterKey: ByteArray, metaFile: File): VaultEntry? = runCatching {
        val plain = streamCrypto.decryptBytes(masterKey, metaFile.readBytes())
        try {
            VaultIndexCodec.decodeCaption(plain)
        } finally {
            plain.fill(0)
        }
    }.getOrNull()

    private fun randomHex(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sanitizedExtension(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "")
            .filter { it.isLetterOrDigit() }
            .take(8)
        return if (ext.isEmpty()) ".bin" else ".$ext.lowercase()"
    }

    private fun sanitizeFileName(fileName: String): String {
        val cleaned = fileName.map { ch ->
            if (ch.isLetterOrDigit() || ch == '.' || ch == '-' || ch == '_' || ch == ' ') ch else '_'
        }.joinToString("").trim().trimStart('.')
        return cleaned.ifBlank { "vault-file" }
    }

    private companion object {
        const val DECOY_DIR = "vault-decoy"
    }
}
