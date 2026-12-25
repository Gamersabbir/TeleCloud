package com.sabbirtop111.sabbircloud.data.repository

import com.sabbirtop111.sabbircloud.core.crypto.StreamCrypto
import com.sabbirtop111.sabbircloud.data.local.entity.FileEntity
import com.sabbirtop111.sabbircloud.domain.model.BackupState
import com.sabbirtop111.sabbircloud.domain.model.FileCategory
import com.sabbirtop111.sabbircloud.testing.testDriveKeys
import com.sabbirtop111.sabbircloud.testing.unused
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReconcileLocalCopiesTest {

    private val harness = SyncHarness()
    private val database = harness.database
    private val repository = repository()

    @After
    fun tearDown() = harness.close()

    @Test
    fun `an unsent file keeps its path when the source is missing`() = runBlocking {
        val files = database.fileDao()
        val unsent = row("unsent", 1).copy(
            localPath = GONE,
            messageId = null,
            remoteFileId = null,
            remoteUniqueId = null,
            backupState = BackupState.NONE
        )
        files.upsert(unsent)
        files.upsert(row("sent", 2).copy(localPath = GONE))

        repository.reconcileLocalCopies(listOf("unsent", "sent"))

        assertEquals(GONE, files.byId("unsent")!!.localPath)
        assertNull(files.byId("sent")!!.localPath)
    }

    private fun row(id: String, messageId: Long) = FileEntity(
        id = id,
        folderId = null,
        name = "$id.jpg",
        sizeBytes = 10,
        mimeType = "image/jpeg",
        category = FileCategory.IMAGE,
        localPath = null,
        contentHash = null,
        chatId = TEST_CHAT,
        messageId = messageId,
        remoteFileId = "remote-$id",
        remoteUniqueId = "unique-$id",
        backupState = BackupState.BACKED_UP,
        createdAt = 1,
        modifiedAt = 1,
        addedAt = 1
    )

    private fun repository() = FileRepositoryImpl(
        fileDao = database.fileDao(),
        folderDao = database.folderDao(),
        publishScheduler = harness.scheduler,
        localCopyDeleter = unused(),
        telegramClient = harness.telegram,
        manifestCodec = harness.codec,
        folderPathResolver = harness.folderPaths,
        activeChannel = harness.activeChannel,
        noteStore = harness.noteStore,
        streamCrypto = StreamCrypto(),
        driveKeys = testDriveKeys(),
        settingsRepository = harness.settings,
        fileImporter = unused(),
        mediaMetadataExtractor = unused()
    )

    private companion object {
        const val GONE = "/no/such/folder/a.jpg"
    }
}
