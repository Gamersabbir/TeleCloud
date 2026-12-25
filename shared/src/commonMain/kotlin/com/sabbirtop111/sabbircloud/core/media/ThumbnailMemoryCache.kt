package com.sabbirtop111.sabbircloud.core.media

interface ThumbnailMemoryCache {

    fun remove(fileId: String)

    fun clear()
}
