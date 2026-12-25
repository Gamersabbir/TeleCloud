package com.sabbirtop111.sabbircloud.data.repository

data class FolderStatePull(
    val folderChanges: Int = 0,
    val changedOverrides: Set<Long> = emptySet()
)
