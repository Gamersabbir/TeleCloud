package com.sabbirtop111.sabbircloud.data.repository

import com.sabbirtop111.sabbircloud.core.publish.PublishScheduler

internal class CountingScheduler : PublishScheduler {
    var kicks = 0

    override fun kick() {
        kicks++
    }
}
