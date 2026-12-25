package com.sabbirtop111.sabbircloud.core.transfer

interface BackupIssueNotifier {

    suspend fun foldersUnreadable(chatId: Long)

    fun foldersReadable(chatId: Long)
}
