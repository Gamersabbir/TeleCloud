package com.sabbirtop111.sabbircloud.desktop.transfer

import com.sabbirtop111.sabbircloud.core.transfer.BackupIssueNotifier

class DesktopBackupIssueNotifier : BackupIssueNotifier {

    override suspend fun foldersUnreadable(chatId: Long) = Unit

    override fun foldersReadable(chatId: Long) = Unit
}
