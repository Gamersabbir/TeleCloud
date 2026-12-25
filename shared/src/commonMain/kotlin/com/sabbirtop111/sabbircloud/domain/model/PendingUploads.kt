package com.sabbirtop111.sabbircloud.domain.model

import com.sabbirtop111.sabbircloud.core.common.AppError

data class PendingUploads(
    val queued: Int,
    val removed: Int = 0,
    val unavailable: Int = 0,
    val rejection: AppError? = null
)
