package com.sabbirtop111.sabbircloud.core.media

import com.sabbirtop111.sabbircloud.data.repository.ActiveChannel
import com.sabbirtop111.sabbircloud.data.local.dao.FileDao
import kotlinx.coroutines.flow.first

class PhotoOcrIndexer(
    private val fileDao: FileDao,
    private val activeChannel: ActiveChannel,
    private val recognizer: PhotoTextRecognizer
) {

    /** Indexes every local photo of the active drive that has no text yet. Returns how many were processed. */
    suspend fun indexPending(): Int {
        val chatId = activeChannel.observe().first()
        val pending = fileDao.imagesWithoutOcrText(chatId)
        var indexed = 0
        for (entity in pending) {
            val path = entity.localPath ?: continue
            indexPath(entity.id, path)
            indexed++
        }
        return indexed
    }

    suspend fun indexPath(fileId: String, path: String) {
        val text = runCatching { recognizer.recognizeText(path) }.getOrNull()
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.take(MAX_TEXT_LENGTH)
        fileDao.setOcrText(fileId, text.orEmpty())
    }

    private companion object {
        const val MAX_TEXT_LENGTH = 4000
    }
}
