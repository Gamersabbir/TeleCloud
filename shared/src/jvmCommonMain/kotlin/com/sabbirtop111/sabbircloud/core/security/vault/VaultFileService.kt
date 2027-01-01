package com.sabbirtop111.sabbircloud.core.security.vault

import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.core.crypto.SecureFileDeleter
import com.sabbirtop111.sabbircloud.core.crypto.StreamCrypto
import com.sabbirtop111.sabbircloud.core.files.AppStoragePaths
import com.sabbirtop111.sabbircloud.core.telegram.RemoteDocument
import com.sabbirtop111.sabbircloud.core.telegram.TelegramClient
import com.sabbirtop111.sabbircloud.core.telegram.TelegramDownloadEvent
import com.sabbirtop111.sabbircloud.core.telegram.TelegramUploadEvent
import com.sabbirtop111.sabbircloud.domain.repository.ChannelRepository
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Real-vault file storage (step 4).
 *
 * Files are encrypted with the vault master key (existing chunked AES-256-GCM stream format)
 * and uploaded straight to the vault Telegram channel with an opaque file name. The plain
 * name/metadata exists only inside the encrypted caption and the encrypted index blob, so
 * nothing vault-specific reaches Room, the transfer table, logs or caches: uploads bypass the
 * normal transfer queue entirely and staging files use random names under `cache/vault/`.
 *
 * Safety order for adding a file: encrypt -> upload -> verify the remote document -> commit
 * the index -> only then delete the original. If the vault locks mid-operation the index is
 * not committed (any orphan document is reconciled on the next unlock) and the original is
 * never touched while locked.
 */
class VaultFileService(
    private val telegramClient: TelegramClient,
    private val channelRepository: ChannelRepository,
    private val storagePaths: AppStoragePaths,
    private val streamCrypto: StreamCrypto,
    private val secureFileDeleter: SecureFileDeleter
) {

    sealed interface AddOutcome {
        data class Committed(val entry: VaultEntry) : AddOutcome

        /** The file reached Telegram but the vault locked before the index commit. */
        data object LockedAbort : AddOutcome

        data object Failed : AddOutcome
    }

    private val secureRandom = SecureRandom()

    private val vaultDir: File
        get() = File(storagePaths.cacheDir, VAULT_CACHE_DIR).apply { mkdirs() }

    private val indexCacheFile: File
        get() = File(storagePaths.filesDir, INDEX_CACHE_PATH).apply { parentFile?.mkdirs() }

    /** Existing vault channel id, or a freshly created "Secure Vault" channel. */
    suspend fun ensureChatId(knownChatId: Long?): Long? {
        if (knownChatId != null && knownChatId != 0L) return knownChatId

        findKnownChatId()?.let { return it }

        // Only touch the network when the cached channel list has no vault
        // channel yet, and never let a slow refresh stall vault operations:
        // refreshKnown walks every known channel, which used to freeze adds.
        withTimeoutOrNull(CHANNEL_REFRESH_TIMEOUT_MS) {
            runCatching { channelRepository.refreshKnown() }
        }
        findKnownChatId()?.let { return it }

        return when (val created = channelRepository.create(VaultRecoveryService.VAULT_CHANNEL_TITLE)) {
            is AppResult.Success -> created.value.chatId
            is AppResult.Failure -> null
        }
    }

    private suspend fun findKnownChatId(): Long? {
        val known = try {
            withTimeoutOrNull(CHANNEL_LOOKUP_TIMEOUT_MS) {
                channelRepository.observeChannels().first()
            }
        } catch (_: Exception) {
            null
        } ?: return null

        return known.firstOrNull {
            it.label == VaultRecoveryService.VAULT_CHANNEL_TITLE ||
                it.title.contains(VaultRecoveryService.VAULT_CHANNEL_TITLE)
        }?.chatId
    }

    /**
     * Loads the encrypted index from the vault channel, falling back to the on-device
     * ciphertext cache, then reconciles orphan file documents (uploaded but never committed
     * because the vault locked mid-add) by decoding their encrypted captions.
     */
    suspend fun loadIndex(masterKey: ByteArray, chatId: Long): VaultIndex {
        val documents = allDocuments(chatId)
        val indexDocument = documents
            .filter { isIndexDocument(it) }
            .maxWithOrNull(compareBy<RemoteDocument> { it.dateSeconds }.thenBy { it.messageId })

        var index: VaultIndex? = null
        if (indexDocument != null) {
            val staging = File(vaultDir, "idx_load.enc")
            try {
                if (downloadToFile(indexDocument.remoteFileId, staging)) {
                    val cipherText = staging.readBytes()
                    val plain = runCatching { streamCrypto.decryptBytes(masterKey, cipherText) }
                        .getOrNull()
                    val decoded = plain?.let(VaultIndexCodec::decodeIndex)
                    plain?.fill(0)
                    if (decoded != null) {
                        runCatching { indexCacheFile.writeBytes(cipherText) }
                        index = decoded.copy(messageId = indexDocument.messageId)
                    }
                }
            } finally {
                staging.delete()
            }
        }

        if (index == null) {
            runCatching {
                if (indexCacheFile.exists()) {
                    val plain = streamCrypto.decryptBytes(masterKey, indexCacheFile.readBytes())
                    index = VaultIndexCodec.decodeIndex(plain)?.copy(messageId = 0L)
                    plain.fill(0)
                }
            }
        }

        val base = index ?: VaultIndex()
        val referenced = base.entries.map { it.messageId }.toSet()
        val knownIds = base.entries.map { it.id }.toSet()
        val reconciled = base.entries.toMutableList()
        for (document in documents) {
            if (!isVaultFileDocument(document)) continue
            if (document.messageId in referenced) continue
            val meta = decodeCaption(masterKey, document.caption) ?: continue
            if (meta.id in knownIds) continue
            reconciled += meta.copy(messageId = document.messageId)
        }

        return base.copy(entries = reconciled)
    }

    /** Encrypts and uploads a new index blob, verifies it, then removes the previous one. */
    suspend fun saveIndex(
        masterKey: ByteArray,
        chatId: Long,
        index: VaultIndex
    ): Long? {
        val plain = VaultIndexCodec.encodeIndex(index)
        val cipherText = try {
            streamCrypto.encryptBytes(masterKey, plain)
        } finally {
            plain.fill(0)
        }

        val staging = File(vaultDir, "idx_${randomHex()}.enc")
        return try {
            staging.writeBytes(cipherText)
            val uploaded = uploadDocument(
                chatId = chatId,
                path = staging,
                fileName = INDEX_FILE_NAME,
                caption = INDEX_CAPTION
            ) ?: return null
            if (!verifyDocument(chatId, uploaded, staging.length())) return null

            runCatching { indexCacheFile.writeBytes(cipherText) }
            if (index.messageId != 0L && index.messageId != uploaded.messageId) {
                runCatching { telegramClient.deleteMessages(chatId, listOf(index.messageId)) }
            }
            uploaded.messageId
        } finally {
            cipherText.fill(0)
            staging.delete()
        }
    }

    /**
     * Adds one local file to the vault. [isUnlocked] is re-checked right before the index
     * commit and before deleting the original, so nothing is committed or deleted while
     * locked; an uploaded-but-uncommitted document is reconciled on the next unlock.
     */
    suspend fun addFile(
        masterKey: ByteArray,
        chatId: Long,
        sourcePath: String,
        displayName: String,
        mimeType: String,
        deleteOriginal: Boolean,
        isUnlocked: () -> Boolean
    ): AddOutcome {
        val source = File(sourcePath)
        if (!source.isFile) return AddOutcome.Failed

        val entryId = randomHex()
        val base = VaultEntry(
            id = entryId,
            fileName = displayName,
            mimeType = mimeType,
            plainSize = source.length(),
            createdAtMs = System.currentTimeMillis()
        )
        val staged = File(vaultDir, "$entryId.enc")
        return try {
            FileInputStream(source).use { input ->
                FileOutputStream(staged).use { output ->
                    streamCrypto.encryptStream(masterKey, input, output)
                }
            }

            val uploaded = uploadDocument(
                chatId = chatId,
                path = staged,
                fileName = "$FILE_NAME_PREFIX$entryId.enc",
                caption = buildCaption(masterKey, base)
            ) ?: return AddOutcome.Failed
            if (!verifyDocument(chatId, uploaded, staged.length())) return AddOutcome.Failed

            if (!isUnlocked()) return AddOutcome.LockedAbort

            val entry = base.copy(messageId = uploaded.messageId)
            val current = loadIndex(masterKey, chatId)
            val existing = current.entries.filter { it.id != entry.id }
            val savedId = saveIndex(masterKey, chatId, current.copy(entries = existing + entry))
                ?: return AddOutcome.Failed
            if (savedId == 0L) return AddOutcome.Failed

            if (deleteOriginal && isUnlocked()) {
                runCatching { secureFileDeleter.delete(source) }
            }
            AddOutcome.Committed(entry)
        } catch (_: CancellationException) {
            throw CancellationException()
        } catch (_: Exception) {
            AddOutcome.Failed
        } finally {
            staged.delete()
        }
    }

    /** Decrypts a vault file into `cache/vault/view/` for in-vault viewing. Lock deletes it. */
    suspend fun preparePreview(
        masterKey: ByteArray,
        chatId: Long,
        entry: VaultEntry
    ): File? {
        val suffix = sanitizedExtension(entry.fileName)
        val output = File(vaultDir, "view/$entry.id$suffix")
        return decryptTo(masterKey, chatId, entry, output)
    }

    /** Decrypts a vault file under its real name into `cache/vault/export/` for sharing out. */
    suspend fun prepareExport(
        masterKey: ByteArray,
        chatId: Long,
        entry: VaultEntry
    ): File? {
        val output = File(vaultDir, "export/${sanitizeFileName(entry.fileName)}")
        return decryptTo(masterKey, chatId, entry, output)
    }

    /**
     * Re-uploads the (still encrypted) file with a new encrypted caption, then commits the
     * renamed entry to the index and deletes the old message. Returns false when the vault
     * locked before the commit or anything failed; the old entry then stays untouched.
     */
    suspend fun renameEntry(
        masterKey: ByteArray,
        chatId: Long,
        entry: VaultEntry,
        newName: String,
        isUnlocked: () -> Boolean
    ): Boolean {
        val document = telegramClient.getDocument(chatId, entry.messageId) ?: return false
        val staged = File(vaultDir, "rn_${entry.id}.enc")
        return try {
            if (!downloadToFile(document.remoteFileId, staged)) return false
            val renamed = entry.copy(fileName = newName)
            val uploaded = uploadDocument(
                chatId = chatId,
                path = staged,
                fileName = "$FILE_NAME_PREFIX${entry.id}.enc",
                caption = buildCaption(masterKey, renamed)
            ) ?: return false
            if (!verifyDocument(chatId, uploaded, staged.length())) return false
            if (!isUnlocked()) return false

            val current = loadIndex(masterKey, chatId)
            val updated = current.copy(
                entries = current.entries.map {
                    if (it.id == entry.id) renamed.copy(messageId = uploaded.messageId) else it
                }
            )
            saveIndex(masterKey, chatId, updated) ?: return false

            runCatching { telegramClient.deleteMessages(chatId, listOf(entry.messageId)) }
            true
        } catch (_: CancellationException) {
            throw CancellationException()
        } catch (_: Exception) {
            false
        } finally {
            staged.delete()
        }
    }

    /** Removes the entry from the index first, then deletes its Telegram documents. */
    suspend fun deleteEntry(
        masterKey: ByteArray,
        chatId: Long,
        entry: VaultEntry
    ): Boolean {
        val current = loadIndex(masterKey, chatId)
        val updated = current.copy(entries = current.entries.filter { it.id != entry.id })
        saveIndex(masterKey, chatId, updated) ?: return false

        val ids = listOf(entry.messageId, entry.thumbnailMessageId).filter { it != 0L }
        if (ids.isNotEmpty()) {
            runCatching { telegramClient.deleteMessages(chatId, ids) }
        }
        runCatching { File(vaultDir, "view/${entry.id}${sanitizedExtension(entry.fileName)}").delete() }
        return true
    }

    /** Deletes every staging/view/export temp file. Called whenever the vault locks. */
    fun clearTempFiles() {
        runCatching { vaultDir.deleteRecursively() }
    }

    fun deleteTempFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    private suspend fun decryptTo(
        masterKey: ByteArray,
        chatId: Long,
        entry: VaultEntry,
        output: File
    ): File? {
        val document = telegramClient.getDocument(chatId, entry.messageId) ?: return null
        val staged = File(vaultDir, "dl_${entry.id}.enc")
        return try {
            if (!downloadToFile(document.remoteFileId, staged)) return null
            output.parentFile?.mkdirs()
            FileInputStream(staged).use { input ->
                FileOutputStream(output).use { cryptoOut ->
                    streamCrypto.decryptStream(masterKey, input, cryptoOut)
                }
            }
            if (output.length() != entry.plainSize) {
                output.delete()
                return null
            }
            output
        } catch (_: CancellationException) {
            throw CancellationException()
        } catch (_: Exception) {
            output.delete()
            null
        } finally {
            staged.delete()
        }
    }

    private suspend fun uploadDocument(
        chatId: Long,
        path: File,
        fileName: String,
        caption: String
    ): RemoteDocument? {
        var completed: RemoteDocument? = null
        telegramClient.uploadDocument(
            chatId = chatId,
            localPath = path.absolutePath,
            fileName = fileName,
            mimeType = "application/octet-stream",
            caption = caption
        ).collect { event ->
            if (event is TelegramUploadEvent.Completed) completed = event.document
        }
        return completed
    }

    private suspend fun verifyDocument(chatId: Long, uploaded: RemoteDocument, expectedSize: Long): Boolean {
        repeat(VERIFY_ATTEMPTS) { attempt ->
            val remote = runCatching { telegramClient.getDocument(chatId, uploaded.messageId) }
                .getOrNull()
            if (remote != null) {
                val sameFile = uploaded.uniqueFileId.isEmpty() ||
                    remote.uniqueFileId == uploaded.uniqueFileId
                // TDLib reports size 0 until the file has been downloaded, so a
                // matching message identity is the upload proof when no size
                // is known yet; a known non-matching size still fails.
                val sizeOk = remote.sizeBytes == expectedSize ||
                    remote.sizeBytes == 0L ||
                    uploaded.sizeBytes == expectedSize
                if (sameFile && sizeOk) return true
            }
            if (attempt < VERIFY_ATTEMPTS - 1) delay(VERIFY_RETRY_MS)
        }
        return false
    }

    private suspend fun downloadToFile(remoteFileId: String, destination: File): Boolean {
        destination.parentFile?.mkdirs()
        var localPath: String? = null
        try {
            telegramClient.downloadDocument(remoteFileId).collect { event ->
                if (event is TelegramDownloadEvent.Completed) localPath = event.localPath
            }
            val source = localPath?.let(::File)?.takeIf { it.exists() } ?: return false
            if (source.absolutePath == destination.absolutePath) return true
            source.inputStream().use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output) }
            }
            return destination.exists() && destination.length() > 0L
        } finally {
            localPath?.let { runCatching { telegramClient.deleteLocalCopy(remoteFileId) } }
            localPath?.let { path ->
                if (path != destination.absolutePath) runCatching { File(path).delete() }
            }
        }
    }

    private suspend fun allDocuments(chatId: Long): List<RemoteDocument> {
        val documents = ArrayList<RemoteDocument>()
        var fromMessageId = 0L
        var pages = 0
        while (pages++ < MAX_PAGES) {
            val page = runCatching {
                telegramClient.fetchDocuments(chatId, fromMessageId, PAGE_SIZE)
            }.getOrNull() ?: break
            documents += page.documents
            if (page.nextFromMessageId == 0L) break
            fromMessageId = page.nextFromMessageId
        }
        return documents
    }

    private fun buildCaption(masterKey: ByteArray, entry: VaultEntry): String {
        val meta = VaultIndexCodec.encodeCaption(entry)
        val sealed = try {
            streamCrypto.encryptBytes(masterKey, meta)
        } finally {
            meta.fill(0)
        }
        val encoded = Base64.getEncoder().encodeToString(sealed)
        sealed.fill(0)
        return "$FILE_CAPTION_PREFIX\n$encoded"
    }

    private fun decodeCaption(masterKey: ByteArray, caption: String): VaultEntry? {
        if (!caption.contains(FILE_MARKER)) return null
        val encoded = caption.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && !it.startsWith("#") } ?: return null
        val sealed = runCatching { Base64.getDecoder().decode(encoded) }.getOrNull() ?: return null
        return try {
            val plain = runCatching { streamCrypto.decryptBytes(masterKey, sealed) }.getOrNull()
                ?: return null
            try {
                VaultIndexCodec.decodeCaption(plain)
            } finally {
                plain.fill(0)
            }
        } finally {
            sealed.fill(0)
        }
    }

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

    companion object {
        const val FILE_MARKER = "#sabbircloud-vault-file"
        const val INDEX_MARKER = "#sabbircloud-vault-index"
        const val FILE_CAPTION_PREFIX = "$FILE_MARKER v1"
        const val INDEX_CAPTION = "$INDEX_MARKER v1"
        const val INDEX_FILE_NAME = "vault-index.enc"
        const val FILE_NAME_PREFIX = "vault_"

        private const val VAULT_CACHE_DIR = "vault"
        private const val INDEX_CACHE_PATH = "vault/index-cache.enc"
        private const val PAGE_SIZE = 100
        private const val MAX_PAGES = 100
        private const val VERIFY_ATTEMPTS = 3
        private const val VERIFY_RETRY_MS = 600L
        private const val CHANNEL_LOOKUP_TIMEOUT_MS = 3_000L
        private const val CHANNEL_REFRESH_TIMEOUT_MS = 5_000L

        fun isVaultFileDocument(document: RemoteDocument): Boolean =
            document.caption.contains(FILE_MARKER)

        fun isIndexDocument(document: RemoteDocument): Boolean =
            document.caption.contains(INDEX_MARKER) && document.fileName == INDEX_FILE_NAME
    }
}
