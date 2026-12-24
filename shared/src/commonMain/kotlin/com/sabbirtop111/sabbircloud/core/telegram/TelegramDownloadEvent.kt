package com.sabbirtop111.sabbircloud.core.telegram

sealed interface TelegramDownloadEvent {

    data class Progress(val transferredBytes: Long, val totalBytes: Long) : TelegramDownloadEvent

    data class Completed(val localPath: String, val sizeBytes: Long) : TelegramDownloadEvent
}
