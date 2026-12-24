package com.sabbirtop111.sabbircloud.presentation.files

import com.sabbirtop111.sabbircloud.core.files.ImportSource

data class FolderConflict(
    val names: List<String>,
    val renamed: Map<String, String>,
    val sources: List<ImportSource>,
    val target: String?
)
