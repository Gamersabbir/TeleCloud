package com.sabbirtop111.sabbircloud.presentation.preview

import com.sabbirtop111.sabbircloud.domain.model.DriveFile

data class PreviewUiState(
    val files: List<DriveFile> = emptyList(),
    val initialIndex: Int = 0,
    val ready: Boolean = false,
    val closed: Boolean = false
)
