package com.sabbirtop111.sabbircloud.presentation.files.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import com.sabbirtop111.sabbircloud.domain.model.DriveFolder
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
import com.sabbirtop111.sabbircloud.resources.files_segment_vault
import com.sabbirtop111.sabbircloud.resources.files_segment_telegram
import com.sabbirtop111.sabbircloud.resources.files_segment_local
import com.sabbirtop111.sabbircloud.resources.files_media_videos
import com.sabbirtop111.sabbircloud.resources.files_folders_title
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
    onOpenLocalStorage: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenGallery: () -> Unit,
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
                    folders = state.folders,
                    onOpenFolder = onOpenFolder,
                    onOpenCategory = onOpenCategory,
                    onOpenLocalStorage = onOpenLocalStorage,
                    onOpenVault = onOpenVault,
                    onOpenGallery = onOpenGallery,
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
    folders: List<DriveFolder>,
    onOpenFolder: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenLocalStorage: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        // Source segmented control (mockup): Telegram Drive is this screen;
        // the other two open their real screens.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentChip(
                modifier = Modifier.weight(1f),
                label = stringResource(Res.string.files_segment_telegram),
                selected = true,
                onClick = {}
            )
            SegmentChip(
                modifier = Modifier.weight(1f),
                label = stringResource(Res.string.files_segment_local),
                selected = false,
                onClick = onOpenLocalStorage
            )
            SegmentChip(
                modifier = Modifier.weight(1f),
                label = stringResource(Res.string.files_segment_vault),
                selected = false,
                onClick = onOpenVault
            )
        }

        if (storageByCategory.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.files_browse_type),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp)
            )

            val byCategory = storageByCategory.associateBy { it.category }
            val mediaCount = (byCategory[FileCategory.IMAGE]?.fileCount ?: 0) +
                (byCategory[FileCategory.VIDEO]?.fileCount ?: 0)
            val restSlices = listOf(
                FileCategory.BOOK,
                FileCategory.ARCHIVE,
                FileCategory.APP,
                FileCategory.OTHER
            ).mapNotNull { byCategory[it] }
            val restCount = restSlices.sumOf { it.fileCount }

            val cards = buildList {
                byCategory[FileCategory.DOCUMENT]?.let { slice ->
                    add(
                        BentoCardData(
                            title = slice.category.label(),
                            count = slice.fileCount,
                            bytes = slice.totalBytes,
                            color = slice.category.chartColor(),
                            icon = iconFor(slice.category),
                            onClick = { onOpenCategory(slice.category) }
                        )
                    )
                }
                if (mediaCount > 0) {
                    val mediaBytes = (byCategory[FileCategory.IMAGE]?.totalBytes ?: 0L) +
                        (byCategory[FileCategory.VIDEO]?.totalBytes ?: 0L)
                    add(
                        BentoCardData(
                            title = stringResource(Res.string.files_media_videos),
                            count = mediaCount,
                            bytes = mediaBytes,
                            color = FileCategory.IMAGE.chartColor(),
                            icon = iconFor(FileCategory.IMAGE),
                            onClick = onOpenGallery
                        )
                    )
                }
                byCategory[FileCategory.AUDIO]?.let { slice ->
                    add(
                        BentoCardData(
                            title = slice.category.label(),
                            count = slice.fileCount,
                            bytes = slice.totalBytes,
                            color = slice.category.chartColor(),
                            icon = iconFor(slice.category),
                            onClick = { onOpenCategory(slice.category) }
                        )
                    )
                }
                if (restSlices.isNotEmpty()) {
                    add(
                        BentoCardData(
                            title = FileCategory.OTHER.label(),
                            count = restCount,
                            bytes = restSlices.sumOf { it.totalBytes },
                            color = FileCategory.OTHER.chartColor(),
                            icon = iconFor(FileCategory.OTHER),
                            onClick = { onOpenCategory(FileCategory.OTHER) }
                        )
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                cards.chunked(2).forEach { rowCards ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowCards.forEach { card ->
                            BentoCategoryCard(
                                card = card,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (folders.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.files_folders_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp)
            )

            val palette = listOf(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.tertiaryContainer,
                MaterialTheme.colorScheme.secondaryContainer,
                MaterialTheme.colorScheme.surfaceContainerHighest
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(folders.take(6), key = { "layered-folder-${it.id}" }) { folder ->
                    val index = folders.indexOf(folder)
                    val container = palette[index % palette.size]
                    val countText = buildString {
                        if (folder.folderCount > 0) {
                            append(
                                pluralStringResource(
                                    Res.plurals.folder_count,
                                    folder.folderCount,
                                    folder.folderCount
                                )
                            )
                            append(" · ")
                        }
                        append(
                            pluralStringResource(
                                Res.plurals.file_count,
                                folder.fileCount,
                                folder.fileCount
                            )
                        )
                    }

                    Box(modifier = Modifier.size(width = 196.dp, height = 96.dp)) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-8).dp, y = 8.dp)
                                .size(width = 168.dp, height = 80.dp)
                                .clip(MaterialTheme.shapes.large)
                                .background(container.copy(alpha = 0.55f))
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(MaterialTheme.shapes.large)
                                .background(container)
                                .clickable(role = Role.Button) { onOpenFolder(folder.id) }
                                .semantics(mergeDescendants = true) {}
                                .padding(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = countText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (transferProgress.count > 0) {
            Spacer(Modifier.height(12.dp))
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
        }

        Spacer(Modifier.height(4.dp))
    }
}

private data class BentoCardData(
    val title: String,
    val count: Int,
    val bytes: Long,
    val color: Color,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun SegmentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else Color.Transparent
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BentoCategoryCard(
    card: BentoCardData,
    modifier: Modifier = Modifier
) {
    val countText = pluralStringResource(Res.plurals.file_count, card.count, card.count)

    Box(
        modifier = modifier
            .height(96.dp)
            .clip(MaterialTheme.shapes.large)
            .background(card.color.copy(alpha = 0.14f))
            .clickable(role = Role.Button, onClick = card.onClick)
            .semantics(mergeDescendants = true) {}
            .padding(12.dp)
    ) {
        Icon(
            imageVector = card.icon,
            contentDescription = null,
            tint = card.color.copy(alpha = 0.35f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 6.dp, y = 6.dp)
                .size(58.dp)
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart)
        ) {
            Text(
                text = card.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$countText · ${Formatters.bytes(card.bytes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
