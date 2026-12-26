package com.sabbirtop111.sabbircloud.presentation.localstorage

import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaItem

enum class LocalMediaFilter {
    ALL,
    PHOTOS,
    VIDEOS
}

sealed interface LocalListItem {

    val key: String

    data class DayHeader(val dayStartMillis: Long) : LocalListItem {
        override val key: String get() = "local-day-$dayStartMillis"
    }

    data class Media(val item: LocalMediaItem) : LocalListItem {
        override val key: String get() = "local-media-${item.id}"
    }
}

data class LocalStorageUiState(
    val loading: Boolean = true,
    val filter: LocalMediaFilter = LocalMediaFilter.ALL,
    val items: List<LocalListItem> = emptyList(),
    val photoCount: Int = 0,
    val videoCount: Int = 0
)
