package com.sabbirtop111.sabbircloud.data.repository

import com.sabbirtop111.sabbircloud.data.remote.telegram.RemoteCaptionOverride

internal object CaptionOverrideMerge {

    fun merge(vararg sources: List<RemoteCaptionOverride>): List<RemoteCaptionOverride> =
        sources.asList().flatten()
            .groupBy { it.messageId }
            .map { (_, copies) -> copies.maxWith(compareBy({ it.clock }, { it.caption })) }
            .sortedBy { it.messageId }
}
