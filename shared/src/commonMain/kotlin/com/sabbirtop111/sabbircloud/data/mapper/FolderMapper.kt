package com.sabbirtop111.sabbircloud.data.mapper

import com.sabbirtop111.sabbircloud.data.local.dao.FolderWithCount
import com.sabbirtop111.sabbircloud.data.local.entity.FolderEntity
import com.sabbirtop111.sabbircloud.domain.model.DriveFolder

fun FolderEntity.toDomain(): DriveFolder = DriveFolder(
    id = id,
    parentId = parentId,
    name = name,
    isHidden = isHidden,
    isArchived = isArchived,
    isFavorite = isFavorite,
    isAvailableOffline = isAvailableOffline,
    icon = icon,
    trashedAt = trashedAt,
    createdAt = createdAt,
    modifiedAt = modifiedAt
)

fun FolderWithCount.toDomain(): DriveFolder = folder.toDomain().copy(
    fileCount = fileCount,
    folderCount = folderCount
)
