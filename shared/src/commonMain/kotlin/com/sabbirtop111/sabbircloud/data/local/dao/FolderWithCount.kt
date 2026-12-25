package com.sabbirtop111.sabbircloud.data.local.dao

import androidx.room.Embedded
import com.sabbirtop111.sabbircloud.data.local.entity.FolderEntity

data class FolderWithCount(
    @Embedded val folder: FolderEntity,
    val fileCount: Int,
    val folderCount: Int
)
