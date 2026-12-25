package com.sabbirtop111.sabbircloud.data.local.entity

data class DuplicateHash(
    val contentHash: String,
    val copies: Int,
    val totalBytes: Long
)
