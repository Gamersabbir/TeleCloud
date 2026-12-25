package com.sabbirtop111.sabbircloud.presentation.home

import com.sabbirtop111.sabbircloud.domain.model.BackupSession
import com.sabbirtop111.sabbircloud.domain.model.BackupSessionStatus
import com.sabbirtop111.sabbircloud.domain.model.BackupTrigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OpenDriveBackupTest {

    @Test
    fun `the open drive's backup is picked when several drives back up`() {
        val sessions = listOf(session("w", WORK), session("p", PHOTOS))

        assertEquals("p", sessions.ofDrive(PHOTOS)?.id)
        assertEquals("w", sessions.ofDrive(WORK)?.id)
    }

    @Test
    fun `another drive's backup is never shown`() {
        assertNull(listOf(session("w", WORK)).ofDrive(PHOTOS))
    }

    private fun session(id: String, chatId: Long) = BackupSession(
        id = id,
        trigger = BackupTrigger.MANUAL,
        status = BackupSessionStatus.RUNNING,
        totalFiles = 1,
        completedFiles = 0,
        failedFiles = 0,
        skippedFiles = 0,
        totalBytes = 1,
        transferredBytes = 0,
        startedAt = 1,
        completedAt = null,
        chatId = chatId
    )

    private companion object {
        const val PHOTOS = 1L
        const val WORK = 2L
    }
}
