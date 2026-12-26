package com.sabbirtop111.sabbircloud.presentation.search.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.domain.model.FileCategory
import com.sabbirtop111.sabbircloud.presentation.components.HorizontalScrollbar
import com.sabbirtop111.sabbircloud.presentation.components.SortMenu
import com.sabbirtop111.sabbircloud.presentation.components.glass.LocalGlassBackdrop
import com.sabbirtop111.sabbircloud.presentation.components.label
import com.sabbirtop111.sabbircloud.presentation.search.SearchUiState
import com.sabbirtop111.sabbircloud.presentation.search.SearchViewModel
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.app_backed_up
import com.sabbirtop111.sabbircloud.resources.search_size_any
import com.sabbirtop111.sabbircloud.resources.search_size_1mb
import com.sabbirtop111.sabbircloud.resources.search_size_10mb
import com.sabbirtop111.sabbircloud.resources.search_size_100mb
import com.sabbirtop111.sabbircloud.resources.files_sort
import com.sabbirtop111.sabbircloud.resources.app_not_backed_up
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SearchFilters(state: SearchUiState, viewModel: SearchViewModel) {
    val glass = LocalGlassBackdrop.current != null

    Column(
        modifier = Modifier.background(
            if (glass) Color.Transparent else MaterialTheme.colorScheme.background
        )
    ) {
        val filterScroll = rememberScrollState()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(filterScroll)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.scopeName?.let { name ->
                SearchFilterChip(
                    selected = state.scoped,
                    onClick = viewModel::toggleScope,
                    label = name,
                    leadingIcon = Icons.Outlined.Folder
                )
            }

            SearchFilterChip(
                selected = state.filters.backedUpOnly,
                onClick = { viewModel.setBackedUpOnly(!state.filters.backedUpOnly) },
                label = stringResource(Res.string.app_backed_up)
            )

            SearchFilterChip(
                selected = state.filters.notBackedUpOnly,
                onClick = { viewModel.setNotBackedUpOnly(!state.filters.notBackedUpOnly) },
                label = stringResource(Res.string.app_not_backed_up)
            )

            SearchFilterChip(
                selected = state.filters.minSizeMb == null,
                onClick = { viewModel.setMinSizeMb(null) },
                label = stringResource(Res.string.search_size_any)
            )

            SearchFilterChip(
                selected = state.filters.minSizeMb == 1,
                onClick = {
                    viewModel.setMinSizeMb(if (state.filters.minSizeMb == 1) null else 1)
                },
                label = stringResource(Res.string.search_size_1mb)
            )

            SearchFilterChip(
                selected = state.filters.minSizeMb == 10,
                onClick = {
                    viewModel.setMinSizeMb(if (state.filters.minSizeMb == 10) null else 10)
                },
                label = stringResource(Res.string.search_size_10mb)
            )

            SearchFilterChip(
                selected = state.filters.minSizeMb == 100,
                onClick = {
                    viewModel.setMinSizeMb(if (state.filters.minSizeMb == 100) null else 100)
                },
                label = stringResource(Res.string.search_size_100mb)
            )

            var showSortMenu by remember { mutableStateOf(false) }
            Box {
                SearchFilterChip(
                    selected = false,
                    onClick = { showSortMenu = true },
                    label = stringResource(Res.string.files_sort),
                    leadingIcon = Icons.AutoMirrored.Filled.Sort
                )
                SortMenu(
                    expanded = showSortMenu,
                    current = state.filters.sortField,
                    direction = state.filters.sortDirection,
                    onDismiss = { showSortMenu = false },
                    onSelect = { field, direction ->
                        showSortMenu = false
                        viewModel.setSort(field, direction)
                    }
                )
            }

            FileCategory.entries.forEach { category ->
                SearchFilterChip(
                    selected = state.filters.category == category,
                    onClick = {
                        viewModel.setCategory(
                            if (state.filters.category == category) null else category
                        )
                    },
                    label = category.label()
                )
            }
        }

        HorizontalScrollbar(filterScroll)
    }
}
