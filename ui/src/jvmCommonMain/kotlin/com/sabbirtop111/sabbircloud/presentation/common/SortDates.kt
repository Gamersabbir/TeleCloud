package com.sabbirtop111.sabbircloud.presentation.common

import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import com.sabbirtop111.sabbircloud.domain.model.FileSortField

fun DriveFile.dateFor(field: FileSortField): Long = when (field) {
    FileSortField.DATE_ADDED -> addedAt
    FileSortField.DATE_TAKEN -> createdAt
    else -> modifiedAt
}
