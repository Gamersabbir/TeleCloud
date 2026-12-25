package com.sabbirtop111.sabbircloud.presentation.files

import com.sabbirtop111.sabbircloud.core.files.ImportedFile

data class PendingImport(
    val file: ImportedFile,
    val destination: String?,
    val clashingIds: List<String>
)
