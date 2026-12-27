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

/** Backup progress of one device-local file towards the cloud drive. */
sealed interface LocalBackupState {

    data class Uploading(val progress: Float) : LocalBackupState

    data object Done : LocalBackupState

    data object Failed : LocalBackupState
}

data class LocalStorageUiState(
    val loading: Boolean = true,
    val filter: LocalMediaFilter = LocalMediaFilter.ALL,
    val items: List<LocalListItem> = emptyList(),
    /** The filtered media as a flat list, for the full-screen pager. */
    val media: List<LocalMediaItem> = emptyList(),
    val photoCount: Int = 0,
    val videoCount: Int = 0,
    val backupStates: Map<String, LocalBackupState> = emptyMap()
)
