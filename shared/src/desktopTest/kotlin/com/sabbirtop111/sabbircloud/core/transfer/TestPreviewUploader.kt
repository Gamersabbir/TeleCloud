package com.sabbirtop111.sabbircloud.core.transfer

import com.sabbirtop111.sabbircloud.core.crypto.StreamCrypto
import com.sabbirtop111.sabbircloud.core.media.ThumbnailMemoryCache
import com.sabbirtop111.sabbircloud.core.media.ThumbnailStore
import com.sabbirtop111.sabbircloud.core.telegram.TelegramClient
import com.sabbirtop111.sabbircloud.data.local.database.SabbirCloudDatabase
import com.sabbirtop111.sabbircloud.data.remote.telegram.ManifestCodec
import com.sabbirtop111.sabbircloud.data.repository.ActiveChannel
import com.sabbirtop111.sabbircloud.data.repository.FileManifestPublisher
import com.sabbirtop111.sabbircloud.data.repository.FolderPathResolver
import com.sabbirtop111.sabbircloud.testing.testDriveKeys
import com.sabbirtop111.sabbircloud.testing.unused

internal fun testPreviewUploader(
    database: SabbirCloudDatabase,
    telegram: TelegramClient = unused(),
    thumbnails: ThumbnailStore = unused()
): PreviewUploader = PreviewUploader(
    telegramClient = telegram,
    driveKeys = testDriveKeys(),
    streamCrypto = StreamCrypto(),
    thumbnailStore = thumbnails,
    storagePaths = unused(),
    fileDao = database.fileDao(),
    thumbnailDao = database.thumbnailDao(),
    thumbnailMemoryCache = object : ThumbnailMemoryCache {
        override fun remove(fileId: String) = Unit
        override fun clear() = Unit
    },
    manifestPublisher = FileManifestPublisher(
        telegram,
        ManifestCodec(StreamCrypto(), testDriveKeys()),
        FolderPathResolver(
            database.folderDao(),
            ActiveChannel(unused()),
            database.folderTombstoneDao()
        ),
        database.filePartDao(),
        database.captionOverrideDao()
    )
)
