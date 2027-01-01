package com.sabbirtop111.sabbircloud.core.security.vault

import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.core.crypto.SecureFileDeleter
import com.sabbirtop111.sabbircloud.core.crypto.StreamCrypto
import com.sabbirtop111.sabbircloud.core.files.AppStoragePaths
import com.sabbirtop111.sabbircloud.core.telegram.RemoteDocument
import com.sabbirtop111.sabbircloud.core.telegram.RemoteDocumentPage
import com.sabbirtop111.sabbircloud.core.telegram.TelegramClient
import com.sabbirtop111.sabbircloud.core.telegram.TelegramDownloadEvent
import com.sabbirtop111.sabbircloud.core.telegram.TelegramUploadEvent
import com.sabbirtop111.sabbircloud.domain.model.DriveChannel
import com.sabbirtop111.sabbircloud.domain.repository.ChannelRepository
import com.sabbirtop111.sabbircloud.testing.unused
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultFileServiceTest {

    private val masterKey = ByteArray(32) { it.toByte() }
    private val chatId = 777L

    @Test
    fun `add commits to the index and preview decrypts the original bytes`() = runBlocking {
        val (service, telegram, root) = newService()
        val source = File(root, "secret-name.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4, 5)) }

        val outcome = service.addFile(
            masterKey = masterKey,
            chatId = chatId,
            sourcePath = source.absolutePath,
            displayName = source.name,
            mimeType = "image/jpeg",
            deleteOriginal = false,
            isUnlocked = { true }
        )

        assertTrue(outcome is VaultFileService.AddOutcome.Committed)
        val entry = (outcome as VaultFileService.AddOutcome.Committed).entry
        assertEquals(5L, entry.plainSize)
        assertTrue(source.exists())

        // No plain name anywhere on the remote side.
        assertTrue(telegram.documents.none { it.fileName.contains("secret-name") })
        assertTrue(telegram.documents.none { it.caption.contains("secret-name") })

        val index = service.loadIndex(masterKey, chatId)
        assertEquals(listOf(entry.id), index.entries.map { it.id })

        val preview = service.preparePreview(masterKey, chatId, index.entries.single())
        assertTrue(preview != null && preview.readBytes().contentEquals(byteArrayOf(1, 2, 3, 4, 5)))
        Unit
    }

    @Test
    fun `locked during add aborts the commit and keeps the original`() = runBlocking {
        val (service, _, root) = newService()
        val source = File(root, "keep-me.txt").apply { writeText("hello") }

        val outcome = service.addFile(
            masterKey = masterKey,
            chatId = chatId,
            sourcePath = source.absolutePath,
            displayName = source.name,
            mimeType = "text/plain",
            deleteOriginal = true,
            isUnlocked = { false }
        )

        assertTrue(outcome is VaultFileService.AddOutcome.LockedAbort)
        assertTrue(source.exists())

        // The uploaded orphan is reconciled from its caption on the next load.
        val index = service.loadIndex(masterKey, chatId)
        assertEquals(listOf("keep-me.txt"), index.entries.map { it.fileName })
        Unit
    }

    @Test
    fun `delete removes the entry and its documents`() = runBlocking {
        val (service, telegram, root) = newService()
        val source = File(root, "gone.pdf").apply { writeText("pdf-body") }
        val outcome = service.addFile(
            masterKey = masterKey,
            chatId = chatId,
            sourcePath = source.absolutePath,
            displayName = source.name,
            mimeType = "application/pdf",
            deleteOriginal = false,
            isUnlocked = { true }
        ) as VaultFileService.AddOutcome.Committed

        val deleted = service.deleteEntry(masterKey, chatId, outcome.entry)

        assertTrue(deleted)
        assertTrue(telegram.documents.none { it.messageId == outcome.entry.messageId })
        assertTrue(service.loadIndex(masterKey, chatId).entries.isEmpty())
        Unit
    }

    @Test
    fun `rename updates the caption and the index`() = runBlocking {
        val (service, _, root) = newService()
        val source = File(root, "old-name.txt").apply { writeText("body") }
        val outcome = service.addFile(
            masterKey = masterKey,
            chatId = chatId,
            sourcePath = source.absolutePath,
            displayName = source.name,
            mimeType = "text/plain",
            deleteOriginal = false,
            isUnlocked = { true }
        ) as VaultFileService.AddOutcome.Committed

        val renamed = service.renameEntry(
            masterKey = masterKey,
            chatId = chatId,
            entry = outcome.entry,
            newName = "new-name.txt",
            isUnlocked = { true }
        )

        assertTrue(renamed)
        assertEquals(listOf("new-name.txt"), service.loadIndex(masterKey, chatId).entries.map { it.fileName })
        Unit
    }


    private fun newService(): Triple<VaultFileService, FakeTelegram, File> {
        val root = Files.createTempDirectory("vault-test").toFile()
        val telegram = FakeTelegram()
        val storage = object : AppStoragePaths {
            override val filesDir: File = File(root, "files").apply { mkdirs() }
            override val cacheDir: File = File(root, "cache").apply { mkdirs() }
            override val externalCacheDir: File? = null
            override val externalStorageRoot: File? = null
        }
        val service = VaultFileService(
            telegramClient = telegram,
            channelRepository = FakeChannels,
            storagePaths = storage,
            streamCrypto = StreamCrypto(),
            secureFileDeleter = SecureFileDeleter()
        )
        return Triple(service, telegram, root)
    }

    private object FakeChannels : ChannelRepository by unused() {
        override fun observeChannels(): Flow<List<DriveChannel>> = flowOf(emptyList())
        override suspend fun refreshKnown(): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun create(label: String): AppResult<DriveChannel> = AppResult.Success(
            DriveChannel(
                chatId = 777L,
                title = label,
                fileCount = 0,
                remoteFileCount = 0,
                storedBytes = 0L,
                backupFolders = emptySet(),
                photoPath = null,
                isActive = true,
                isIndexed = true,
                lastOpenedAt = 0L
            )
        )
    }

    private class FakeTelegram : TelegramClient by unused() {
        val documents = mutableListOf<RemoteDocument>()
        private val storedBytes = mutableMapOf<String, ByteArray>()
        private var nextMessageId = 100L

        override fun uploadDocument(
            chatId: Long,
            localPath: String,
            fileName: String,
            mimeType: String,
            caption: String,
            thumbnailPath: String?
        ): Flow<TelegramUploadEvent> = flow {
            val bytes = File(localPath).readBytes()
            val messageId = nextMessageId++
            val document = RemoteDocument(
                chatId = chatId,
                messageId = messageId,
                remoteFileId = "remote-$messageId",
                uniqueFileId = "unique-$messageId",
                fileName = fileName,
                mimeType = mimeType,
                sizeBytes = bytes.size.toLong(),
                caption = caption,
                dateSeconds = messageId.toInt()
            )
            storedBytes[document.remoteFileId] = bytes
            documents += document
            emit(TelegramUploadEvent.Completed(document))
        }

        override fun downloadDocument(remoteFileId: String): Flow<TelegramDownloadEvent> = flow {
            val bytes = storedBytes.getValue(remoteFileId)
            val temp = File.createTempFile("dl-", ".bin").apply { writeBytes(bytes) }
            emit(TelegramDownloadEvent.Completed(temp.absolutePath, bytes.size.toLong()))
        }

        override suspend fun fetchDocuments(
            chatId: Long,
            fromMessageId: Long,
            limit: Int
        ): RemoteDocumentPage {
            val older = documents
                .filter { it.chatId == chatId && (fromMessageId == 0L || it.messageId < fromMessageId) }
                .sortedByDescending { it.messageId }
            val page = older.take(limit)
            val next = if (older.size > page.size) page.last().messageId else 0L
            return RemoteDocumentPage(page, next)
        }

        override suspend fun getDocument(chatId: Long, messageId: Long): RemoteDocument? =
            documents.firstOrNull { it.chatId == chatId && it.messageId == messageId }

        override suspend fun deleteMessages(chatId: Long, messageIds: List<Long>) {
            documents.removeAll { it.chatId == chatId && it.messageId in messageIds }
        }

        override suspend fun deleteLocalCopy(remoteFileId: String) = Unit
    }

}
