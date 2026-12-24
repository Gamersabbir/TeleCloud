package com.sabbirtop111.sabbircloud.core.transfer

import com.sabbirtop111.sabbircloud.core.crypto.StreamCrypto
import com.sabbirtop111.sabbircloud.core.dispatchers.DispatcherProvider
import com.sabbirtop111.sabbircloud.core.files.AppStoragePaths
import com.sabbirtop111.sabbircloud.core.files.DownloadWriter
import com.sabbirtop111.sabbircloud.core.files.Hashing
import com.sabbirtop111.sabbircloud.core.files.PartialDownload
import com.sabbirtop111.sabbircloud.core.telegram.TelegramClient
import com.sabbirtop111.sabbircloud.core.telegram.TelegramDownloadEvent
import com.sabbirtop111.sabbircloud.data.local.entity.FileEntity
import com.sabbirtop111.sabbircloud.data.local.entity.FolderEntity
import com.sabbirtop111.sabbircloud.data.local.entity.TransferEntity
import com.sabbirtop111.sabbircloud.data.remote.telegram.ManifestCodec
import com.sabbirtop111.sabbircloud.data.repository.ActiveChannel
import com.sabbirtop111.sabbircloud.data.repository.CountingScheduler
import com.sabbirtop111.sabbircloud.data.repository.FakeSettings
import com.sabbirtop111.sabbircloud.data.repository.FolderPathResolver
import com.sabbirtop111.sabbircloud.data.repository.SyncHarness
import com.sabbirtop111.sabbircloud.data.repository.TEST_CHAT
import com.sabbirtop111.sabbircloud.domain.model.BackupState
import com.sabbirtop111.sabbircloud.domain.model.FileCategory
import com.sabbirtop111.sabbircloud.domain.model.TransferState
import com.sabbirtop111.sabbircloud.domain.model.TransferType
import com.sabbirtop111.sabbircloud.domain.model.UserPreferences
import com.sabbirtop111.sabbircloud.testing.testDriveKeys
import com.sabbirtop111.sabbircloud.testing.unused
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadDestinationTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val workDir: File = Files.createTempDirectory("dest").toFile()
    private val saved = File(workDir, "saved.jpg")
    private val content = byteArrayOf(1, 2, 3)
    private val fetched = mutableListOf<String>()
    private val writtenTo = mutableListOf<String?>()

    @After
    fun tearDown() {
        harness.close()
        workDir.deleteRecursively()
    }

    @Test
    fun `an identical copy already on disk completes without downloading`() = runBlocking {
        prepare(contentHash = Hashing.sha256(content.inputStream()))

        val outcome = executor(copy = "/downloads/a (1).jpg").execute(transfer())

        assertEquals(TransferOutcome.Completed, outcome)
        assertTrue(fetched.isEmpty())
        assertEquals("/downloads/a (1).jpg", database.fileDao().byId("f1")!!.localPath)
        assertEquals(TransferState.COMPLETED, transfer().state)
    }

    @Test
    fun `without a known hash the file is downloaded again`() = runBlocking {
        prepare(contentHash = null)

        executor(copy = "/downloads/a.jpg").execute(transfer())

        assertEquals(listOf("r1"), fetched)
        assertEquals(saved.absolutePath, database.fileDao().byId("f1")!!.localPath)
    }

    @Test
    fun `downloads keep the drive folder by default`() = runBlocking {
        prepare(contentHash = null)

        executor().execute(transfer())

        assertEquals(listOf<String?>("Work"), writtenTo)
    }

    @Test
    fun `downloads go straight to the download folder when the structure is off`() = runBlocking {
        prepare(contentHash = null)

        executor(prefs = UserPreferences(keepFolderStructure = false)).execute(transfer())

        assertEquals(listOf<String?>(null), writtenTo)
    }

    private suspend fun transfer() = database.transferDao().byId("t1")!!

    private suspend fun prepare(contentHash: String?) {
        database.folderDao().upsert(
            FolderEntity(
                id = "w",
                chatId = TEST_CHAT,
                parentId = null,
                name = "Work",
                createdAt = 1,
                modifiedAt = 1
            )
        )

        database.fileDao().upsert(
            FileEntity(
                id = "f1",
                folderId = "w",
                name = "a.jpg",
                sizeBytes = content.size.toLong(),
                mimeType = "image/jpeg",
                category = FileCategory.IMAGE,
                localPath = null,
                contentHash = contentHash,
                chatId = TEST_CHAT,
                messageId = 10,
                remoteFileId = "r1",
                remoteUniqueId = "u1",
                backupState = BackupState.BACKED_UP,
                createdAt = 1,
                modifiedAt = 1,
                addedAt = 1
            )
        )

        database.transferDao().upsert(
            TransferEntity(
                id = "t1",
                type = TransferType.DOWNLOAD,
                fileId = "f1",
                displayName = "a.jpg",
                localPath = null,
                chatId = TEST_CHAT,
                messageId = 10,
                remoteFileId = "r1",
                sizeBytes = content.size.toLong(),
                state = TransferState.RUNNING,
                createdAt = 1,
                updatedAt = 1
            )
        )
    }

    private fun executor(
        prefs: UserPreferences = UserPreferences(),
        copy: String? = null
    ): TransferExecutor {
        val settings = FakeSettings(prefs)
        val codec = ManifestCodec(StreamCrypto(), testDriveKeys())

        val telegram = object : TelegramClient by unused() {
            override fun downloadDocument(remoteFileId: String): Flow<TelegramDownloadEvent> {
                fetched += remoteFileId
                val file = File(workDir, "tdlib-$remoteFileId").apply { writeBytes(content) }
                return flowOf(TelegramDownloadEvent.Completed(file.absolutePath, file.length()))
            }

            override suspend fun deleteLocalCopy(remoteFileId: String) = Unit
        }

        val writer = object : DownloadWriter {
            override fun write(
                fileName: String,
                mimeType: String,
                folderPath: String?,
                body: (OutputStream) -> Unit
            ): String {
                writtenTo += folderPath
                saved.outputStream().use(body)
                return saved.absolutePath
            }

            override fun openPartial(
                fileName: String,
                mimeType: String,
                folderPath: String?,
                token: String?
            ): PartialDownload? = error("not used")

            override fun freeBytes(folderPath: String?): Long? = null

            override fun findCopy(
                fileName: String,
                folderPath: String?,
                sizeBytes: Long,
                contentHash: String
            ): String? = copy
        }

        val paths = object : AppStoragePaths by unused() {
            override val filesDir: File = workDir
        }

        val dispatchers = object : DispatcherProvider {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.IO
            override val default = Dispatchers.Default
        }

        return TransferExecutor(
            messages = namedErrorMessages(),
            storagePaths = paths,
            telegramClient = telegram,
            transferDao = database.transferDao(),
            fileDao = database.fileDao(),
            backupDao = database.backupDao(),
            manifestCodec = codec,
            folderPathResolver = FolderPathResolver(
                database.folderDao(),
                ActiveChannel(settings),
                database.folderTombstoneDao()
            ),
            thumbnailStore = unused(),
            streamCrypto = StreamCrypto(),
            driveKeys = testDriveKeys(settings = settings),
            downloadWriter = writer,
            fileImporter = unused(),
            settingsRepository = settings,
            filePartDao = database.filePartDao(),
            partUploader = PartUploader(
                storagePaths = unused(),
                telegramClient = unused(),
                filePartDao = database.filePartDao(),
                manifestCodec = codec,
                streamCrypto = StreamCrypto(),
                driveKeys = testDriveKeys(),
                thumbnailStore = unused(),
                dispatchers = unused<DispatcherProvider>(),
                pendingDeleteDao = database.pendingDeleteDao(),
                publishScheduler = unused()
            ),
            partDownloader = PartDownloader(
                telegramClient = telegram,
                filePartDao = database.filePartDao(),
                streamCrypto = StreamCrypto(),
                driveKeys = testDriveKeys(),
                dispatchers = dispatchers
            ),
            previewUploader = testPreviewUploader(database),
            localCopyDeleter = unused(),
            uploadVerifier = UploadVerifier(telegram, StreamCrypto(), testDriveKeys()),
            publishScheduler = CountingScheduler()
        )
    }
}
