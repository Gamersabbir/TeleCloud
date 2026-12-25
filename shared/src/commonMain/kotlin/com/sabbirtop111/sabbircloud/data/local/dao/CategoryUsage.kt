package com.sabbirtop111.sabbircloud.data.local.dao

import com.sabbirtop111.sabbircloud.domain.model.FileCategory

data class CategoryUsage(
    val category: FileCategory,
    val fileCount: Int,
    val totalBytes: Long
)
