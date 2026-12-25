package com.sabbirtop111.sabbircloud.presentation.trash

import com.sabbirtop111.sabbircloud.domain.model.TrashItem

internal data class TrashTreeCache(
    val children: Map<String, List<TrashItem>> = emptyMap(),
    val counts: Map<String, Int> = emptyMap()
)
