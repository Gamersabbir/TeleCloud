package com.sabbirtop111.sabbircloud.desktop.media

import com.sabbirtop111.sabbircloud.core.media.ThumbnailMemoryCache

class NoopThumbnailMemoryCache : ThumbnailMemoryCache {

    override fun remove(fileId: String) {
    }

    override fun clear() {
    }
}
