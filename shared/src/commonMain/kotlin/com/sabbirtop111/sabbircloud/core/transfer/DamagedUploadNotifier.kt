package com.sabbirtop111.sabbircloud.core.transfer

fun interface DamagedUploadNotifier {
    suspend fun report(fileName: String, chatId: Long?)
}
