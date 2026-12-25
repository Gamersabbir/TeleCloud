package com.sabbirtop111.sabbircloud.data.local.database

import org.koin.dsl.module

val daosModule = module {
    single { get<SabbirCloudDatabase>().storageChannelDao() }
    single { get<SabbirCloudDatabase>().fileDao() }
    single { get<SabbirCloudDatabase>().folderDao() }
    single { get<SabbirCloudDatabase>().transferDao() }
    single { get<SabbirCloudDatabase>().backupDao() }
    single { get<SabbirCloudDatabase>().exclusionDao() }
    single { get<SabbirCloudDatabase>().thumbnailDao() }
    single { get<SabbirCloudDatabase>().cacheDao() }
    single { get<SabbirCloudDatabase>().pendingDeleteDao() }
    single { get<SabbirCloudDatabase>().filePartDao() }
    single { get<SabbirCloudDatabase>().proxyDao() }
    single { get<SabbirCloudDatabase>().folderTombstoneDao() }
    single { get<SabbirCloudDatabase>().playbackPositionDao() }
    single { get<SabbirCloudDatabase>().captionOverrideDao() }
}
