package com.sabbirtop111.sabbircloud.core.security.vault

import com.sabbirtop111.sabbircloud.core.common.AppError
import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.core.crypto.KeyBackupCodec
import com.sabbirtop111.sabbircloud.core.files.AppStoragePaths
import com.sabbirtop111.sabbircloud.core.telegram.RemoteDocument
import com.sabbirtop111.sabbircloud.core.telegram.TelegramClient
import com.sabbirtop111.sabbircloud.core.telegram.TelegramDownloadEvent
import com.sabbirtop111.sabbircloud.core.telegram.TelegramException
import com.sabbirtop111.sabbircloud.core.telegram.TelegramUploadEvent
import com.sabbirtop111.sabbircloud.domain.repository.ChannelRepository
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * Telegram side of vault recovery. The vault master key is sealed with the recovery phrase
 * (existing PBKDF2 + AES-256-GCM key-backup codec) and uploaded as a document to a dedicated
 * vault channel. The PIN never seals this backup, and the key is never routed through the
 * normal drive-key store.
 */
class VaultRecoveryService(
    private val channelRepository: ChannelRepository,
    private val telegramClient: TelegramClient,
    private val keyBackupCodec: KeyBackupCodec,
    private val storagePaths: AppStoragePaths
) {

    data class Found(
        val chatId: Long,
        /** Owned by the caller; wipe after importing it into the gate. */
        val masterKey: ByteArray
    )

    suspend fun createVaultBackup(
        masterKey: ByteArray,
        passphrase: CharArray
    ): AppResult<Long> = runTelegram {
        val channel = when (val created = channelRepository.create(VAULT_CHANNEL_TITLE)) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return@runTelegram created
        }

        val blob = keyBackupCodec.encode(masterKey, passphrase, hint = null, ownKey = true)
        if (!upload(channel.chatId, blob)) {
            return@runTelegram AppResult.Failure(
                AppError.UnsupportedOperation("Vault backup upload did not complete")
            )
        }

        AppResult.Success(channel.chatId)
    }

    suspend fun findVaultKey(
        passphrase: CharArray,
        preferredChatId: Long? = null
    ): Found? {
        runCatching { channelRepository.refreshKnown() }

        val knownIds = try {
            channelRepository.observeChannels().first().map { it.chatId }
        } catch (_: Exception) {
            emptyList()
        }
        val candidates = listOfNotNull(preferredChatId) + knownIds.filter { it != preferredChatId }

        for (chatId in candidates) {
            val document = vaultBackupDocument(chatId) ?: continue
            val blob = download(document) ?: continue
            val key = keyBackupCodec.decode(blob, passphrase) ?: continue
            if (key.size != VaultKeyring.MASTER_KEY_SIZE) {
                key.fill(0)
                continue
            }
            return Found(chatId = chatId, masterKey = key)
        }

        return null
    }

    private suspend fun vaultBackupDocument(chatId: Long): RemoteDocument? {
        var fromMessageId = 0L
        var pages = 0

        while (pages++ < MAX_PAGES) {
            val page = telegramClient.fetchDocuments(chatId, fromMessageId, PAGE_SIZE)
            page.documents.firstOrNull { isVaultBackup(it) }?.let { return it }
            if (page.nextFromMessageId == 0L) return null
            fromMessageId = page.nextFromMessageId
        }

        return null
    }

    private suspend fun upload(chatId: Long, blob: ByteArray): Boolean {
        var uploaded = false
        val staging = File(storagePaths.cacheDir, KeyBackupCodec.BACKUP_FILE_NAME)
        staging.writeBytes(blob)

        try {
            telegramClient.uploadDocument(
                chatId = chatId,
                localPath = staging.absolutePath,
                fileName = KeyBackupCodec.BACKUP_FILE_NAME,
                mimeType = "application/octet-stream",
                caption = VAULT_BACKUP_CAPTION
            ).collect { event ->
                if (event is TelegramUploadEvent.Completed) uploaded = true
            }
        } finally {
            staging.delete()
        }

        return uploaded
    }

    private suspend fun download(document: RemoteDocument): ByteArray? {
        var localPath: String? = null
        telegramClient.downloadDocument(document.remoteFileId).collect { event ->
            if (event is TelegramDownloadEvent.Completed) localPath = event.localPath
        }

        val bytes = localPath?.let(::File)?.takeIf { it.exists() }?.readBytes()
        runCatching { telegramClient.deleteLocalCopy(document.remoteFileId) }
        return bytes
    }

    private suspend fun <T> runTelegram(block: suspend () -> AppResult<T>): AppResult<T> =
        try {
            block()
        } catch (error: TelegramException) {
            AppResult.Failure(
                if (error.isRateLimit) AppError.RateLimited(error.retryAfterSeconds ?: 0)
                else AppError.TelegramError(error.code, error.message)
            )
        } catch (_: CancellationException) {
            throw CancellationException()
        } catch (error: Exception) {
            AppResult.Failure(AppError.Unknown(error.message))
        }

    companion object {
        const val VAULT_CHANNEL_TITLE = "Secure Vault"
        const val VAULT_MARKER = "#vault"
        const val VAULT_BACKUP_CAPTION = "#sabbircloud-keybackup $VAULT_MARKER"

        private const val PAGE_SIZE = 100
        private const val MAX_PAGES = 20

        fun isVaultBackup(document: RemoteDocument): Boolean =
            document.caption.contains(VAULT_MARKER) &&
                (document.fileName == KeyBackupCodec.BACKUP_FILE_NAME ||
                    document.caption.startsWith("#sabbircloud-keybackup"))
    }
}
