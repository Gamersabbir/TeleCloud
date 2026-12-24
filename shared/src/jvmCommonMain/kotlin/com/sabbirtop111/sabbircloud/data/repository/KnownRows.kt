package com.sabbirtop111.sabbircloud.data.repository

import com.sabbirtop111.sabbircloud.core.telegram.RemoteDocument
import com.sabbirtop111.sabbircloud.data.local.entity.FileEntity
import com.sabbirtop111.sabbircloud.data.remote.telegram.RemoteFileManifest

internal data class KnownRows(
    val manifests: Map<RemoteDocument, RemoteFileManifest?>,
    val byId: Map<String, FileEntity>,
    val byMessage: Map<Pair<Long?, Long?>, FileEntity>,
    val splitCounts: Map<String, Int>,
    val firstPartStored: Set<String>
) {
    fun sameMessage(document: RemoteDocument): FileEntity? =
        byMessage[document.chatId to document.messageId]
            ?.takeIf { it.remoteUniqueId == document.uniqueFileId }
}
