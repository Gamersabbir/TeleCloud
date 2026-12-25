package com.sabbirtop111.sabbircloud.data.mapper

import com.sabbirtop111.sabbircloud.data.local.entity.AlbumSummary
import com.sabbirtop111.sabbircloud.domain.model.MediaAlbum

fun AlbumSummary.toDomain(): MediaAlbum = MediaAlbum(
    folderId = folderId,
    name = name,
    itemCount = itemCount,
    coverFileId = coverFileId,
    latestAt = latestAt
)
