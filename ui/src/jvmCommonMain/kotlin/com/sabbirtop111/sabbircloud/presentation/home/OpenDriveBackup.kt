package com.sabbirtop111.sabbircloud.presentation.home

import com.sabbirtop111.sabbircloud.domain.model.BackupSession

internal fun List<BackupSession>.ofDrive(chatId: Long?): BackupSession? =
    firstOrNull { it.chatId == chatId } ?: firstOrNull { it.chatId == null }
