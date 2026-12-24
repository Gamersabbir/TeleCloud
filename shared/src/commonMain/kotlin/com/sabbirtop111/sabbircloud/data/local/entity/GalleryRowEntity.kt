package com.sabbirtop111.sabbircloud.data.local.entity

import androidx.room.Embedded

data class GalleryRowEntity(
    val isHeader: Int,
    val day: String,
    @Embedded val file: FileEntity?
)
