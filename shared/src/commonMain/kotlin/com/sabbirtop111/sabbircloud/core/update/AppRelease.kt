package com.sabbirtop111.sabbircloud.core.update

data class AppRelease(
    val version: String,
    val notes: String,
    val pageUrl: String,
    val apkUrl: String? = null,
    val apkSizeBytes: Long = 0
)
