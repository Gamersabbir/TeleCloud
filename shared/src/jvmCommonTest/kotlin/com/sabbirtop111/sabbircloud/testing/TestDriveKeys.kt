package com.sabbirtop111.sabbircloud.testing

import com.sabbirtop111.sabbircloud.core.crypto.DriveKeys
import com.sabbirtop111.sabbircloud.core.crypto.WrappedKeyRepository
import com.sabbirtop111.sabbircloud.data.local.dao.StorageChannelDao
import com.sabbirtop111.sabbircloud.data.local.entity.StorageChannelEntity
import com.sabbirtop111.sabbircloud.domain.repository.SettingsRepository

internal fun testDriveKeys(
    keys: WrappedKeyRepository = unused(),
    settings: SettingsRepository = unused(),
    channelDao: StorageChannelDao = sharedKeyChannels(emptySet())
): DriveKeys = DriveKeys(keys, channelDao, settings)

internal fun sharedKeyChannels(chatIds: Set<Long>): StorageChannelDao =
    object : StorageChannelDao by unused() {
        override suspend fun ownKeyChatIds(): List<Long> = emptyList()
        override suspend fun sharedKeyChatIds(): List<Long> = chatIds.toList()
        override suspend fun shareKeyWithUntouchedDrives() = Unit
        override suspend fun byId(chatId: Long): StorageChannelEntity? = null
    }
