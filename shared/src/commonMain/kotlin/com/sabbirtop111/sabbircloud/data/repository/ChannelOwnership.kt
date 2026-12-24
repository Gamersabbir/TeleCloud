package com.sabbirtop111.sabbircloud.data.repository

import com.sabbirtop111.sabbircloud.data.local.dao.ExclusionDao
import com.sabbirtop111.sabbircloud.data.local.dao.FileDao
import com.sabbirtop111.sabbircloud.data.local.dao.FolderDao

/** Rows from before multichannel support carry no owner; the first channel to open adopts them. */
class ChannelOwnership(
    private val fileDao: FileDao,
    private val folderDao: FolderDao,
    private val exclusionDao: ExclusionDao
) {

    suspend fun claimUnowned(chatId: Long) {
        fileDao.claimUnownedRows(chatId)
        folderDao.claimUnownedRows(chatId)
        exclusionDao.claimUnownedRows(chatId)
    }
}
