package com.sabbirtop111.sabbircloud.data.repository

import com.sabbirtop111.sabbircloud.core.publish.PublishScheduler
import com.sabbirtop111.sabbircloud.data.local.dao.FileDao
import com.sabbirtop111.sabbircloud.data.local.dao.FolderDao
import com.sabbirtop111.sabbircloud.data.local.dao.FolderTombstoneDao
import com.sabbirtop111.sabbircloud.data.local.entity.FolderTombstoneEntity

class EmptyBackupFolders(
    private val folderDao: FolderDao,
    private val fileDao: FileDao,
    private val tombstoneDao: FolderTombstoneDao,
    private val publishScheduler: PublishScheduler
) {

    suspend fun remove(folderIds: Collection<String>, createdSince: Long) {
        val deletedAt = System.currentTimeMillis()
        var removed = 0

        for (start in folderIds) {
            var cursor: String? = start
            var guard = 0

            while (cursor != null && guard++ < MAX_DEPTH) {
                val folder = folderDao.byId(cursor) ?: break
                if (folder.createdAt < createdSince || folder.trashedAt != null) break
                if (folderDao.childCount(folder.id) > 0 || fileDao.countInFolder(folder.id) > 0) break

                tombstoneDao.upsert(
                    listOf(FolderTombstoneEntity(folder.id, folder.chatId, deletedAt, pendingPublish = true))
                )
                folderDao.delete(folder.id)
                removed++
                cursor = folder.parentId
            }
        }

        if (removed > 0) publishScheduler.kick()
    }

    private companion object {
        const val MAX_DEPTH = 64
    }
}
