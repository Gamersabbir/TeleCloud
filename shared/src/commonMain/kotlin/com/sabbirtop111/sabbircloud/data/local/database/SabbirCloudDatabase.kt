package com.sabbirtop111.sabbircloud.data.local.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import com.sabbirtop111.sabbircloud.data.local.dao.BackupDao
import com.sabbirtop111.sabbircloud.data.local.dao.CacheDao
import com.sabbirtop111.sabbircloud.data.local.dao.CaptionOverrideDao
import com.sabbirtop111.sabbircloud.data.local.dao.ExclusionDao
import com.sabbirtop111.sabbircloud.data.local.dao.FileDao
import com.sabbirtop111.sabbircloud.data.local.dao.FilePartDao
import com.sabbirtop111.sabbircloud.data.local.dao.ProxyDao
import com.sabbirtop111.sabbircloud.data.local.dao.FolderDao
import com.sabbirtop111.sabbircloud.data.local.dao.FolderTombstoneDao
import com.sabbirtop111.sabbircloud.data.local.dao.PendingDeleteDao
import com.sabbirtop111.sabbircloud.data.local.dao.PlaybackPositionDao
import com.sabbirtop111.sabbircloud.data.local.dao.StorageChannelDao
import com.sabbirtop111.sabbircloud.data.local.dao.ThumbnailDao
import com.sabbirtop111.sabbircloud.data.local.dao.TransferDao
import com.sabbirtop111.sabbircloud.data.local.entity.BackupRecordEntity
import com.sabbirtop111.sabbircloud.data.local.entity.BackupSessionEntity
import com.sabbirtop111.sabbircloud.data.local.entity.CacheEntryEntity
import com.sabbirtop111.sabbircloud.data.local.entity.CaptionOverrideEntity
import com.sabbirtop111.sabbircloud.data.local.entity.ExclusionEntity
import com.sabbirtop111.sabbircloud.data.local.entity.FileEntity
import com.sabbirtop111.sabbircloud.data.local.entity.FilePartEntity
import com.sabbirtop111.sabbircloud.data.local.entity.ProxyEntity
import com.sabbirtop111.sabbircloud.data.local.entity.FolderEntity
import com.sabbirtop111.sabbircloud.data.local.entity.FolderTombstoneEntity
import com.sabbirtop111.sabbircloud.data.local.entity.PendingDeleteEntity
import com.sabbirtop111.sabbircloud.data.local.entity.PlaybackPositionEntity
import com.sabbirtop111.sabbircloud.data.local.entity.StorageChannelEntity
import com.sabbirtop111.sabbircloud.data.local.entity.ThumbnailEntity
import com.sabbirtop111.sabbircloud.data.local.entity.TransferEntity

@Database(
    entities = [
        FileEntity::class,
        FolderEntity::class,
        TransferEntity::class,
        BackupSessionEntity::class,
        BackupRecordEntity::class,
        ExclusionEntity::class,
        ThumbnailEntity::class,
        CacheEntryEntity::class,
        StorageChannelEntity::class,
        PendingDeleteEntity::class,
        FilePartEntity::class,
        ProxyEntity::class,
        FolderTombstoneEntity::class,
        PlaybackPositionEntity::class,
        CaptionOverrideEntity::class
    ],
    version = 33,
    exportSchema = true
)
@ConstructedBy(SabbirCloudDatabaseConstructor::class)
abstract class SabbirCloudDatabase : RoomDatabase() {
    abstract fun fileDao(): FileDao
    abstract fun folderDao(): FolderDao
    abstract fun transferDao(): TransferDao
    abstract fun backupDao(): BackupDao
    abstract fun exclusionDao(): ExclusionDao
    abstract fun thumbnailDao(): ThumbnailDao
    abstract fun cacheDao(): CacheDao
    abstract fun storageChannelDao(): StorageChannelDao
    abstract fun pendingDeleteDao(): PendingDeleteDao
    abstract fun filePartDao(): FilePartDao
    abstract fun proxyDao(): ProxyDao
    abstract fun folderTombstoneDao(): FolderTombstoneDao
    abstract fun playbackPositionDao(): PlaybackPositionDao
    abstract fun captionOverrideDao(): CaptionOverrideDao

    companion object {
        const val NAME = "sabbircloud.db"
    }
}
