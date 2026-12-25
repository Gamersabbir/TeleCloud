package com.sabbirtop111.sabbircloud.domain.repository

import com.sabbirtop111.sabbircloud.core.common.AppResult

interface KeyBackupRepository {

    suspend fun createBackup(chatId: Long, passphrase: CharArray, hint: String?): AppResult<Unit>

    suspend fun restore(chatId: Long, passphrase: CharArray): AppResult<Boolean>

    /** Stored in plaintext, so it can be read without the passphrase. */
    suspend fun backupHint(chatId: Long): AppResult<String?>
}
