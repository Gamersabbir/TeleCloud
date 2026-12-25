package com.sabbirtop111.sabbircloud.domain.repository

import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.domain.model.BackupSession
import com.sabbirtop111.sabbircloud.domain.model.BackupTrigger
import kotlinx.coroutines.flow.Flow

interface BackupRepository {

    fun observeActiveSessions(): Flow<List<BackupSession>>

    fun observeLastBackupAt(chatId: Long?): Flow<Long?>

    /** Returns the session id of every drive that had something to back up. */
    suspend fun startBackup(trigger: BackupTrigger): AppResult<List<String>>

    suspend fun pauseBackup(sessionId: String)

    suspend fun resumeBackup(sessionId: String)

    suspend fun cancelBackup(sessionId: String)

    suspend fun syncActiveSessionsWithSelection()

    /** Called at startup so a session whose transfers finished while the app was dead settles. */
    suspend fun refreshActiveSessions()
}
