package com.sabbirtop111.sabbircloud.presentation.files.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import com.sabbirtop111.sabbircloud.domain.model.FileCategory
import com.sabbirtop111.sabbircloud.domain.model.StorageSlice
import com.sabbirtop111.sabbircloud.domain.model.TransferProgress
import com.sabbirtop111.sabbircloud.domain.model.ViewMode
import com.sabbirtop111.sabbircloud.presentation.common.add
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.presentation.common.dateFor
import com.sabbirtop111.sabbircloud.presentation.components.CollectionShortcuts
import com.sabbirtop111.sabbircloud.presentation.components.chartColor
import com.sabbirtop111.sabbircloud.presentation.components.iconFor
import com.sabbirtop111.sabbircloud.presentation.components.label
import com.sabbirtop111.sabbircloud.presentation.components.FastScroller
import com.sabbirtop111.sabbircloud.presentation.components.FastScrollerGutter
import com.sabbirtop111.sabbircloud.presentation.components.FileGridItem
import com.sabbirtop111.sabbircloud.presentation.components.FileListItem
import com.sabbirtop111.sabbircloud.presentation.components.FolderGridItem
import com.sabbirtop111.sabbircloud.presentation.components.FolderRow
import com.sabbirtop111.sabbircloud.presentation.components.LazyIndexLocator
import com.sabbirtop111.sabbircloud.presentation.components.keyboardCollection
import com.sabbirtop111.sabbircloud.presentation.components.keyboardCollectionItem
import com.sabbirtop111.sabbircloud.presentation.components.pinchZoom
import com.sabbirtop111.sabbircloud.presentation.components.pointerBackground
import com.sabbirtop111.sabbircloud.presentation.components.rememberDragSelect
import com.sabbirtop111.sabbircloud.presentation.components.rememberKeyboardCollection
import com.sabbirtop111.sabbircloud.presentation.components.rememberPointerItems
import com.sabbirtop111.sabbircloud.presentation.components.skeleton.GridItemSkeleton
import com.sabbirtop111.sabbircloud.presentation.components.skeleton.ListItemSkeleton
import com.sabbirtop111.sabbircloud.presentation.components.skeleton.rememberShimmerBrush
import com.sabbirtop111.sabbircloud.presentation.files.FilesUiState
import com.sabbirtop111.sabbircloud.presentation.files.FilesViewModel
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.preview.PreviewSequence
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.nav_files
import com.sabbirtop111.sabbircloud.resources.file_count
import com.sabbirtop111.sabbircloud.resources.files_browse_type
import com.sabbirtop111.sabbircloud.resources.files_uploading_status
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FilesContent(
    onContextMenu: (Offset, Boolean) -> Unit,
    onBackgroundMenu: (Offset) -> Unit,
    highlightedFileId: String?,
    gridState: LazyGridState,
    state: FilesUiState,
    files: LazyPagingItems<DriveFile>,
    padding: PaddingValues,
    onOpenFolder: (String) -> Unit,
    onOpenFile: (String, PreviewSequence) -> Unit,
    onRequestTrash: () -> Unit,
    onBack: (() -> Unit)?,
    storageByCategory: List<StorageSlice>,
    transferProgress: TransferProgress,
    onOpenCategory: (FileCategory) -> Unit,
    viewModel: FilesViewModel
) {
    val columns = if (state.viewMode == ViewMode.GRID) state.gridSize else 1
    val keyboard = rememberKeyboardCollection(gridState, columns)
    val itemCount = state.folders.size + files.itemCount

    val toggleAt: (Int) -> Unit = { index ->
        if (index < state.folders.size) {
            viewModel.toggleFolderSelection(state.folders[index].id)
        } else {
            files.peek(index - state.folders.size)?.let { viewModel.toggleSelection(it.id) }
        }
    }

    val selectIfNone: (Int) -> Unit = { index -> if (!state.selectionMode) toggleAt(index) }
    val pointer = LocalPlatformCapabilities.current.usesPointerSelection

    val openAt: (Int) -> Unit = { index ->
        if (index < state.folders.size) {
            viewModel.clearSelection()
            onOpenFolder(state.folders[index].id)
        } else {
            files.peek(index - state.folders.size)?.let { file ->
                onOpenFile(
                    file.id,
                    state.previewSequence
                )
            }
        }
    }

    val selectedAt: (Int) -> Boolean = { index ->
        if (index < state.folders.size) {
            state.folders[index].id in state.folderSelection
        } else {
            files.peek(index - state.folders.size)?.id in state.selection
        }
    }

    val selectOnlyAt: (Int, Boolean) -> Unit = { index, byClick ->
        if (index < state.folders.size) {
            viewModel.selectOnly(null, state.folders[index].id, byClick)
        } else {
            files.peek(index - state.folders.size)?.let {
                viewModel.selectOnly(it.id, null, byClick)
            }
        }
    }

    fun loadedIdsIn(range: IntRange): Pair<List<String>, List<String>>? {
        val folderIds = mutableListOf<String>()
        val fileIds = mutableListOf<String>()

        for (position in range) {
            if (position < state.folders.size) {
                folderIds += state.folders[position].id
            } else {
                val fileIndex = position - state.folders.size
                if (fileIndex >= files.itemCount) continue
                fileIds += files.peek(fileIndex)?.id ?: return null
            }
        }

        return fileIds to folderIds
    }

    val locator = remember { LazyIndexLocator() }
    val clickSelection by viewModel.clickSelection.collectAsStateWithLifecycle()

    val pointerItems = rememberPointerItems(
        resetKey = state.folderId,
        selectionActive = state.selectionMode,
        itemCount = itemCount,
        clickSelection = clickSelection,
        isSelected = selectedAt,
        selectOnly = selectOnlyAt,
        toggle = toggleAt,
        selectRange = { range ->
            loadedIdsIn(range)?.let { (fileIds, folderIds) -> viewModel.selectRange(fileIds, folderIds) }
                ?: viewModel.selectPositions(range, state.folders, extend = false)
        },
        open = openAt,
        isSelectable = { it < state.folders.size + files.itemCount },
        indexAt = { locator.indexAt(gridState, it) },
        onContextMenu = onContextMenu
    )

    val pointerItem = pointerItems.item
    val ticks = !pointerItems.clickSelection

    val shortcuts = CollectionShortcuts(
        onToggleSelect = toggleAt,
        onSelectAll = viewModel::selectAll,
        onDelete = { index ->
            selectIfNone(index)
            onRequestTrash()
        },
        onRename = { index ->
            if (index < state.folders.size) {
                viewModel.requestRename(null, state.folders[index].id)
            } else {
                files.peek(index - state.folders.size)?.let { viewModel.requestRename(it.id, null) }
            }
        },
        onCut = { index ->
            selectIfNone(index)
            viewModel.cutSelected()
        },
        onPaste = viewModel::paste,
        onBack = onBack,
        onClear = if (state.selectionMode) viewModel::clearSelection else null
    )

    val dragSelect = rememberDragSelect(
        gridState = gridState,
        onStart = viewModel::startRangeSelection,
        onRange = { range ->
            loadedIdsIn(range)?.let { (fileIds, folderIds) -> viewModel.extendRangeSelection(fileIds, folderIds) }
                ?: viewModel.selectPositions(range, state.folders, extend = true)
        },
        onEnd = viewModel::endRangeSelection
    )

    val isRoot = state.folderId == null
    val gridPadding = if (isRoot) {
        PaddingValues(bottom = padding.calculateBottomPadding())
    } else {
        padding
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isRoot) {
                FilesRootHeader(
                    storageByCategory = storageByCategory,
                    transferProgress = transferProgress,
                    onOpenCategory = onOpenCategory,
                    modifier = Modifier.padding(top = padding.calculateTopPadding())
                )
            }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .weight(1f)
                .keyboardCollection(
                    keyboard,
                    itemCount,
                    shortcuts,
                    label = stringResource(Res.string.nav_files)
                )
                .pinchZoom(onZoomIn = viewModel::zoomIn, onZoomOut = viewModel::zoomOut)
                .then(if (pointer) locator.modifier else dragSelect)
                .pointerBackground(
                    enabled = pointer,
                    onClick = viewModel::clearSelection,
                    onContextMenu = onBackgroundMenu,
                    onBack = onBack
                ),
            contentPadding = gridPadding.add(
                horizontal = 12.dp,
                top = 12.dp,
                bottom = 100.dp,
                end = if (pointer) FastScrollerGutter - 8.dp else 0.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                count = state.folders.size,
                key = { "folder-${state.folders[it].id}" },
                span = {
                    if (state.viewMode == ViewMode.GRID) GridItemSpan(1)
                    else GridItemSpan(maxLineSpan)
                }
            ) { index ->
                val folder = state.folders[index]
                val folderSelected = folder.id in state.folderSelection

                if (state.viewMode == ViewMode.GRID) {
                    FolderGridItem(
                        folder = folder,
                        selected = folderSelected,
                        checked = folderSelected && ticks,
                        onClick = {
                            if (state.selectionMode && !pointer) {
                                viewModel.toggleFolderSelection(folder.id)
                            } else {
                                viewModel.clearSelection()
                                onOpenFolder(folder.id)
                            }
                        },
                        onLongClick = { viewModel.toggleFolderSelection(folder.id) },
                        modifier = Modifier
                            .then(pointerItem(index))
                            .keyboardCollectionItem(keyboard, index)
                            .animateItem()
                    )
                } else {
                    FolderRow(
                        folder = folder,
                        selected = folderSelected,
                        checked = folderSelected && ticks,
                        onClick = {
                            if (state.selectionMode && !pointer) {
                                viewModel.toggleFolderSelection(folder.id)
                            } else {
                                viewModel.clearSelection()
                                onOpenFolder(folder.id)
                            }
                        },
                        onLongClick = { viewModel.toggleFolderSelection(folder.id) },
                        modifier = Modifier
                            .then(pointerItem(index))
                            .keyboardCollectionItem(keyboard, index)
                            .animateItem()
                    )
                }
            }

            items(
                count = files.itemCount,
                key = files.itemKey { "file-${it.id}" }
            ) { index ->
                val file = files[index]
                if (file == null) {
                    if (state.viewMode == ViewMode.GRID) {
                        GridItemSkeleton(rememberShimmerBrush())
                    } else {
                        ListItemSkeleton(rememberShimmerBrush())
                    }
                    return@items
                }

                val selected = file.id in state.selection
                val highlighted = file.id == highlightedFileId

                if (state.viewMode == ViewMode.GRID) {
                    FileGridItem(
                        file = file,
                        selected = selected,
                        checked = selected && ticks,
                        onClick = {
                            if (state.selectionMode && !pointer) viewModel.toggleSelection(file.id)
                            else onOpenFile(
                                file.id,
                                state.previewSequence
                            )
                        },
                        onLongClick = { viewModel.toggleSelection(file.id) },
                        modifier = Modifier
                            .then(pointerItem(state.folders.size + index))
                            .keyboardCollectionItem(keyboard, state.folders.size + index)
                            .animateItem()
                            .focusHighlight(highlighted)
                    )
                } else {
                    FileListItem(
                        file = file,
                        date = file.dateFor(state.sortField),
                        selected = selected,
                        checked = selected && ticks,
                        selectionMode = state.selectionMode,
                        onClick = {
                            if (state.selectionMode && !pointer) viewModel.toggleSelection(file.id)
                            else onOpenFile(
                                file.id,
                                state.previewSequence
                            )
                        },
                        onLongClick = { viewModel.toggleSelection(file.id) },
                        modifier = Modifier
                            .then(pointerItem(state.folders.size + index))
                            .keyboardCollectionItem(keyboard, state.folders.size + index)
                            .animateItem()
                            .focusHighlight(highlighted)
                    )
                }
            }
        }
        }

        FastScroller(
            state = gridState,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    top = padding.calculateTopPadding() + if (isRoot) 168.dp else 12.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp
                )
        )
    }
}

@Composable
private fun FilesRootHeader(
    storageByCategory: List<StorageSlice>,
    transferProgress: TransferProgress,
    onOpenCategory: (FileCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        if (transferProgress.count > 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(14.dp)
            ) {
                Text(
                    text = stringResource(
                        Res.string.files_uploading_status,
                        transferProgress.count,
                        (transferProgress.fraction * 100).roundToInt()
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { transferProgress.fraction },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        if (storageByCategory.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.files_browse_type),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(storageByCategory, key = { "cat-${it.category.name}" }) { slice ->
                    val color = slice.category.chartColor()
                    val count = pluralStringResource(
                        Res.plurals.file_count,
                        slice.fileCount,
                        slice.fileCount
                    )
                    Column(
                        modifier = Modifier
                            .width(132.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(color.copy(alpha = 0.13f))
                            .clickable(role = Role.Button) { onOpenCategory(slice.category) }
                            .semantics(mergeDescendants = true) {}
                            .padding(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(color.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconFor(slice.category),
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = slice.category.label(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$count · ${Formatters.bytes(slice.totalBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** Draws over the item, since both item shapes paint their own background. */
@Composable
private fun Modifier.focusHighlight(active: Boolean): Modifier {
    val alpha by animateFloatAsState(
        targetValue = if (active) FOCUS_TINT_ALPHA else 0f,
        label = "focusHighlight"
    )
    val tint = MaterialTheme.colorScheme.secondary

    return drawWithContent {
        drawContent()
        if (alpha <= 0f) return@drawWithContent

        val corners = CornerRadius(FOCUS_TINT_RADIUS.toPx())
        drawRoundRect(color = tint, alpha = alpha * FOCUS_FILL_SCALE, cornerRadius = corners)

        // A tint alone disappears against a bright thumbnail, so the outline
        // carries the signal and the fill only softens it.
        drawRoundRect(
            color = tint,
            alpha = alpha,
            cornerRadius = corners,
            style = Stroke(width = FOCUS_OUTLINE_WIDTH.toPx())
        )
    }
}

private const val FOCUS_TINT_ALPHA = 0.9f
private const val FOCUS_FILL_SCALE = 0.25f
private val FOCUS_OUTLINE_WIDTH = 3.dp
private val FOCUS_TINT_RADIUS = 18.dp
