package com.sabbirtop111.sabbircloud.presentation.common

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first

/**
 * Restores the saved scroll position once, then leaves the user alone.
 *
 * The restore waits until either the saved index is loaded or the user has
 * scrolled on their own; paging appends must never yank the list back while
 * the user is browsing. Saving runs unconditionally so a manual jump (for
 * example scroll-to-top on tab re-tap) is what gets remembered.
 */
@Composable
fun LazyGridState.rememberPosition(position: ListPosition, itemCount: Int) {
    val currentCount by rememberUpdatedState(itemCount)

    LaunchedEffect(this) {
        if (position.index == 0 && position.offset == 0) return@LaunchedEffect

        val (_, first) = snapshotFlow { currentCount to firstVisibleItemIndex }
            .first { (loaded, visible) -> visible != 0 || loaded > position.index }

        if (first == 0 && position.index > 0) {
            scrollToItem(position.index, position.offset)
        }
    }

    LaunchedEffect(this) {
        snapshotFlow { firstVisibleItemIndex to firstVisibleItemScrollOffset }
            .collect { (index, offset) -> position.remember(index, offset) }
    }
}

@Composable
fun LazyListState.rememberPosition(position: ListPosition, itemCount: Int) {
    val currentCount by rememberUpdatedState(itemCount)

    LaunchedEffect(this) {
        if (position.index == 0 && position.offset == 0) return@LaunchedEffect

        val (_, first) = snapshotFlow { currentCount to firstVisibleItemIndex }
            .first { (loaded, visible) -> visible != 0 || loaded > position.index }

        if (first == 0 && position.index > 0) {
            scrollToItem(position.index, position.offset)
        }
    }

    LaunchedEffect(this) {
        snapshotFlow { firstVisibleItemIndex to firstVisibleItemScrollOffset }
            .collect { (index, offset) -> position.remember(index, offset) }
    }
}
