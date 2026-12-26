package com.sabbirtop111.sabbircloud.presentation.search

import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import com.sabbirtop111.sabbircloud.domain.model.DriveFolder
import com.sabbirtop111.sabbircloud.presentation.components.SelectionCapabilities

data class SearchUiState(
    val query: String = "",
    val filters: SearchFilters = SearchFilters(),
    val folders: List<DriveFolder> = emptyList(),
    val searched: Boolean = false,
    val selection: Set<String> = emptySet(),
    val selectedFiles: List<DriveFile> = emptyList(),
    val scopeName: String? = null,
    val scoped: Boolean = false,
    val recentSearches: List<String> = emptyList()
) {
    val selectionMode: Boolean get() = selection.isNotEmpty()
    val capabilities: SelectionCapabilities get() = SelectionCapabilities.of(selectedFiles)
    val allSelectedAvailableOffline: Boolean get() = selectionMode && !capabilities.anyNotAvailableOffline
    val soleFolderId: String? get() = selectedFiles.singleOrNull()?.folderId
    val allSelectedFavorite: Boolean get() = selectionMode && selectedFiles.all { it.isFavorite }
    val allSelectedArchived: Boolean get() = selectionMode && selectedFiles.all { it.isArchived }
}
