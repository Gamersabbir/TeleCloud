package com.sabbirtop111.sabbircloud.domain.usecase

data class ExclusionCandidate(
    val absolutePath: String,
    val sizeBytes: Long,
    val mimeType: String,
    val isHidden: Boolean
)
