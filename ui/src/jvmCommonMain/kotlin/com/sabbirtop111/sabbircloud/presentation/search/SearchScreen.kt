package com.sabbirtop111.sabbircloud.presentation.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.sabbirtop111.sabbircloud.presentation.common.AppBackHandler
import com.sabbirtop111.sabbircloud.presentation.common.dateFor
import com.sabbirtop111.sabbircloud.presentation.common.isInitialLoad
import com.sabbirtop111.sabbircloud.presentation.components.CollectionShortcuts
import com.sabbirtop111.sabbircloud.presentation.components.EmptyState
import com.sabbirtop111.sabbircloud.presentation.components.FileInfoSheet
import com.sabbirtop111.sabbircloud.presentation.components.FileListItem
import com.sabbirtop111.sabbircloud.presentation.components.FolderRow
import com.sabbirtop111.sabbircloud.presentation.components.IconTooltip
import com.sabbirtop111.sabbircloud.presentation.components.LazyIndexLocator
import com.sabbirtop111.sabbircloud.presentation.components.PointerMenu
import com.sabbirtop111.sabbircloud.presentation.components.RenameDialog
import com.sabbirtop111.sabbircloud.presentation.components.VerticalScrollbar
import com.sabbirtop111.sabbircloud.presentation.components.dpadExit
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassScaffold
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarItem
import com.sabbirtop111.sabbircloud.presentation.components.glass.LocalGlassBackdrop
import com.sabbirtop111.sabbircloud.presentation.components.keyboardCollection
import com.sabbirtop111.sabbircloud.presentation.components.keyboardCollectionItem
import com.sabbirtop111.sabbircloud.presentation.components.liftedTopAppBarColors
import com.sabbirtop111.sabbircloud.presentation.components.pointerBackground
import com.sabbirtop111.sabbircloud.presentation.components.rememberKeyboardCollection
import com.sabbirtop111.sabbircloud.presentation.components.rememberPointerItems
import com.sabbirtop111.sabbircloud.presentation.components.rememberToolbarLift
import com.sabbirtop111.sabbircloud.presentation.components.skeleton.CollectionSkeleton
import com.sabbirtop111.sabbircloud.presentation.files.FolderPickerHost
import com.sabbirtop111.sabbircloud.presentation.platform.LocalFileSharer
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.preview.PreviewSequence
import com.sabbirtop111.sabbircloud.presentation.search.components.SearchFilters
import com.sabbirtop111.sabbircloud.presentation.search.components.SearchSectionHeader
import com.sabbirtop111.sabbircloud.presentation.search.components.SearchSelectionBar
import com.sabbirtop111.sabbircloud.presentation.search.components.searchSelectionActions
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.app_no_results
import com.sabbirtop111.sabbircloud.resources.app_nothing_matches_search
import com.sabbirtop111.sabbircloud.resources.app_search_drive
import com.sabbirtop111.sabbircloud.resources.search_results_count
import com.sabbirtop111.sabbircloud.resources.search_recent_title
import com.sabbirtop111.sabbircloud.resources.app_search_files
import com.sabbirtop111.sabbircloud.resources.app_search_name_filter_type
import com.sabbirtop111.sabbircloud.resources.common_back
import com.sabbirtop111.sabbircloud.resources.common_clear
import com.sabbirtop111.sabbircloud.resources.common_rename
import com.sabbirtop111.sabbircloud.resources.files_copy_here
import com.sabbirtop111.sabbircloud.resources.files_copy_to
import com.sabbirtop111.sabbircloud.resources.files_move_here
import com.sabbirtop111.sabbircloud.resources.files_move_to
import com.sabbirtop111.sabbircloud.resources.files_rename_file
import com.sabbirtop111.sabbircloud.resources.preview_share_chooser_title
import com.sabbirtop111.sabbircloud.resources.search_section_files
import com.sabbirtop111.sabbircloud.resources.search_section_folders
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenFile: (String, PreviewSequence) -> Unit,
    onOpenFolder: (String, String?) -> Unit,
    viewModel: SearchViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val results = viewModel.pagedResults.collectAsLazyPagingItems()

    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)
    var showSelectionMenu by remember { mutableStateOf(false) }
    var showMovePicker by remember { mutableStateOf(false) }
    var showCopyPicker by remember { mutableStateOf(false) }

    AppBackHandler(enabled = state.selectionMode) { viewModel.clearSelection() }

    val folderStart = if (state.folders.isNotEmpty()) 1 else 0
    val fileStart = if (state.folders.isNotEmpty()) {
        folderStart + state.folders.size + if (results.itemCount > 0) 1 else 0
    } else {
        0
    }

    val resultIdAt: (Int) -> String? = { index ->
        if (index in 0 until results.itemCount) results.peek(index)?.id else null
    }
    val fileIdAt: (Int) -> String? = { index -> resultIdAt(index - fileStart) }

    val keyboard = rememberKeyboardCollection(listState) { index ->
        index >= fileStart || index in folderStart until folderStart + state.folders.size
    }

    val pointerActions = if (state.selectionMode) {
        searchSelectionActions(
            state = state,
            viewModel = viewModel,
            onOpenFolder = onOpenFolder,
            onMove = { showMovePicker = true },
            onCopy = { showCopyPicker = true },
            includeMove = true
        )
    } else {
        emptyList()
    }

    val selectionActions = if (state.selectionMode) {
        searchSelectionActions(
            state = state,
            viewModel = viewModel,
            onOpenFolder = onOpenFolder,
            onMove = { showMovePicker = true },
            onCopy = { showCopyPicker = true },
            includeMove = false
        )
    } else {
        emptyList()
    }

    val pointer = LocalPlatformCapabilities.current.usesPointerSelection
    val clickSelected by viewModel.clickSelection.collectAsStateWithLifecycle()
    val plainClick = pointer && clickSelected
    var contextMenuAt by remember { mutableStateOf<Offset?>(null) }
    var screenOrigin by remember { mutableStateOf(Offset.Zero) }
    var contextCreatedSelection by remember { mutableStateOf(false) }

    val openResult: (Int) -> Unit = { index ->
        resultIdAt(index)?.let { fileId ->
            onOpenFile(
                fileId,
                PreviewSequence(
                    nameQuery = state.query.takeIf { it.isNotBlank() },
                    categories = state.filters.category
                        ?.let { category -> listOf(category) }
                        .orEmpty(),
                    sortField = state.filters.sortField,
                    sortDirection = state.filters.sortDirection
                )
            )
        }
    }

    val locator = remember { LazyIndexLocator() }
    val clickSelection by viewModel.clickSelection.collectAsStateWithLifecycle()
    val pointerItems = rememberPointerItems(
        resetKey = state.query,
        selectionActive = state.selectionMode,
        itemCount = results.itemCount,
        clickSelection = clickSelection,
        isSelected = { index -> resultIdAt(index) in state.selection },
        selectOnly = { index, byClick ->
            resultIdAt(index)?.let { viewModel.selectOnly(it, byClick) }
        },
        toggle = { index -> resultIdAt(index)?.let(viewModel::toggleSelection) },
        selectRange = { range -> viewModel.selectRange(range.mapNotNull(resultIdAt)) },
        open = openResult,
        isSelectable = { resultIdAt(it) != null },
        indexAt = { at -> locator.indexAt(listState, at)?.let { it - fileStart } },
        onContextMenu = { at, created ->
            contextMenuAt = at
            contextCreatedSelection = created
        }
    )

    val pointerItem = pointerItems.item
    val ticks = !pointerItems.clickSelection

    val shortcuts = CollectionShortcuts(
        onToggleSelect = { index -> fileIdAt(index)?.let(viewModel::toggleSelection) },
        onSelectAll = viewModel::selectAll,
        onDelete = { index ->
            if (!state.selectionMode) fileIdAt(index)?.let(viewModel::toggleSelection)
            viewModel.trashSelected()
        },
        onBack = onBack,
        onClear = if (state.selectionMode) viewModel::clearSelection else null
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { screenOrigin = it.positionInRoot() }
    ) {
        PointerMenu(
            at = contextMenuAt?.minus(screenOrigin),
            actions = pointerActions,
            onDismiss = { acted ->
                contextMenuAt = null
                if (!acted && contextCreatedSelection) viewModel.clearSelection()
            }
        )

        GlassScaffold(
            topBar = {
                Column {
                if (state.selectionMode && !plainClick) {
                    SearchSelectionBar(
                        state = state,
                        lifted = lifted,
                        menuExpanded = showSelectionMenu,
                        onMenuExpandedChange = { showSelectionMenu = it },
                        viewModel = viewModel,
                        actions = selectionActions,
                        onMove = { showMovePicker = true }
                    )
                } else {
                    TopAppBar(
                        colors = liftedTopAppBarColors(lifted),
                        title = {
                            val glass = LocalGlassBackdrop.current != null

                            GlassToolbarItem(contentPadding = PaddingValues(horizontal = 4.dp)) {
                                OutlinedTextField(
                                    value = state.query,
                                    onValueChange = viewModel::setQuery,
                                    placeholder = { Text(stringResource(Res.string.app_search_files)) },
                                    singleLine = true,
                                    colors = if (glass) {
                                        OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent
                                        )
                                    } else {
                                        OutlinedTextFieldDefaults.colors()
                                    },
                                    modifier = Modifier.fillMaxWidth().dpadExit(),
                                    trailingIcon = {
                                        if (state.query.isNotEmpty()) {
                                            IconTooltip(label = stringResource(Res.string.common_clear)) {
                                                IconButton(onClick = { viewModel.setQuery("") }) {
                                                    Icon(
                                                        Icons.Filled.Close,
                                                        contentDescription = stringResource(Res.string.common_clear)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        },
                        navigationIcon = {
                            GlassToolbarItem {
                                IconTooltip(label = stringResource(Res.string.common_back)) {
                                    IconButton(onClick = onBack) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = stringResource(Res.string.common_back)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }

                    SearchFilters(state = state, viewModel = viewModel)
                }
            }
        ) { padding ->
            val topPadding = padding.calculateTopPadding()

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.searched && results.isInitialLoad -> CollectionSkeleton(
                        columns = 1,
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 12.dp + topPadding,
                            bottom = 12.dp + padding.calculateBottomPadding()
                        )
                    )

                    !state.searched -> {
                        if (state.recentSearches.isEmpty()) {
                            EmptyState(
                                icon = Icons.Outlined.Search,
                                title = stringResource(Res.string.app_search_drive),
                                description = stringResource(Res.string.app_search_name_filter_type),
                                modifier = Modifier.padding(top = topPadding)
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = topPadding + 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(Res.string.search_recent_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = stringResource(Res.string.common_clear),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable(role = Role.Button) {
                                                viewModel.clearRecentSearches()
                                            }
                                            .padding(8.dp)
                                    )
                                }

                                Spacer(Modifier.height(8.dp))

                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    items(state.recentSearches, key = { it }) { term ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(role = Role.Button) {
                                                    viewModel.setQuery(term)
                                                }
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.History,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                text = term,
                                                style = MaterialTheme.typography.bodyLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    results.itemCount == 0 && state.folders.isEmpty() -> EmptyState(
                        icon = Icons.Outlined.Search,
                        title = stringResource(Res.string.app_no_results),
                        description = stringResource(Res.string.app_nothing_matches_search),
                        modifier = Modifier.padding(top = topPadding)
                    )

                    else -> Box {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .keyboardCollection(
                                    keyboard,
                                    state.folders.size + results.itemCount,
                                    shortcuts
                                )
                                .then(locator.modifier)
                            .pointerBackground(
                                    enabled = pointer,
                                    onClick = viewModel::clearSelection,
                                    onContextMenu = {},
                                    onBack = onBack
                                ),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 12.dp + topPadding,
                                bottom = 12.dp + padding.calculateBottomPadding()
                            )
                        ) {
                            item(key = "results_count") {
                                Text(
                                    text = stringResource(
                                        Res.string.search_results_count,
                                        results.itemCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(start = 4.dp, bottom = 8.dp)
                                        .animateItem()
                                )
                            }

                            if (state.folders.isNotEmpty()) {
                                item(key = "folders_header") {
                                    SearchSectionHeader(
                                        title = stringResource(Res.string.search_section_folders),
                                        modifier = Modifier.animateItem()
                                    )
                                }

                                itemsIndexed(state.folders, key = { _, it -> "folder_${it.id}" }) { index, folder ->
                                    FolderRow(
                                        folder = folder,
                                        onClick = { onOpenFolder(folder.id, null) },
                                        modifier = Modifier
                                            .keyboardCollectionItem(keyboard, folderStart + index, index)
                                            .animateItem()
                                    )
                                }

                                if (results.itemCount > 0) {
                                    item(key = "files_header") {
                                        SearchSectionHeader(
                                            title = stringResource(Res.string.search_section_files),
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }
                            }

                            items(
                                count = results.itemCount,
                                key = results.itemKey { it.id }
                            ) { index ->
                                val file = results[index] ?: return@items

                                FileListItem(
                                    file = file,
                                    date = file.dateFor(state.filters.sortField),
                                    selected = file.id in state.selection,
                                    checked = file.id in state.selection && ticks,
                                    selectionMode = state.selectionMode,
                                    onClick = {
                                        if (state.selectionMode && !pointer) {
                                            viewModel.toggleSelection(file.id)
                                        } else {
                                            onOpenFile(
                                                file.id,
                                                PreviewSequence(
                                                    nameQuery = state.query.takeIf { it.isNotBlank() },
                                                    categories = state.filters.category
                                                        ?.let { category -> listOf(category) }
                                                        .orEmpty(),
                                                    sortField = state.filters.sortField,
                                                    sortDirection = state.filters.sortDirection
                                                )
                                            )
                                        }
                                    },
                                    onLongClick = { viewModel.toggleSelection(file.id) },
                                    modifier = Modifier
                                        .then(pointerItem(index))
                                        .keyboardCollectionItem(
                                            keyboard,
                                            fileStart + index,
                                            state.folders.size + index
                                        )
                                        .animateItem()
                                )
                            }
                        }

                        VerticalScrollbar(
                            listState,
                            PaddingValues(
                                top = topPadding,
                                bottom = padding.calculateBottomPadding()
                            )
                        )
                    }
                }
            }
        }
    }

    if (showMovePicker || showCopyPicker) {
        val moving = showMovePicker

        FolderPickerHost(
            title = stringResource(
                if (moving) Res.string.files_move_to else Res.string.files_copy_to
            ),
            confirmLabel = stringResource(
                if (moving) Res.string.files_move_here else Res.string.files_copy_here
            ),
            loadChildren = viewModel::childFolders,
            createFolder = viewModel::createFolderIn,
            onConfirm = { target ->
                showMovePicker = false
                showCopyPicker = false
                if (moving) viewModel.moveSelected(target) else viewModel.copySelected(target)
            },
            onDismiss = {
                showMovePicker = false
                showCopyPicker = false
            }
        )
    }

    val renameTarget by viewModel.renameTarget.collectAsStateWithLifecycle()
    renameTarget?.let { target ->
        RenameDialog(
            title = stringResource(Res.string.files_rename_file),
            initialValue = target.name,
            confirmLabel = stringResource(Res.string.common_rename),
            onConfirm = viewModel::confirmRename,
            onDismiss = viewModel::dismissRename
        )
    }

    val infoTarget by viewModel.infoTarget.collectAsStateWithLifecycle()
    infoTarget?.let { info ->
        FileInfoSheet(
            file = info.file,
            onDismiss = viewModel::dismissInfo,
            folderPath = info.folderPath,
            onOpenFolder = info.file.folderId
                ?.takeUnless { info.file.isArchived }
                ?.let { folderId -> { onOpenFolder(folderId, info.file.id) } }
        )
    }

    val fileSharer = LocalFileSharer.current
    val shareChooserTitle = stringResource(Res.string.preview_share_chooser_title)

    LaunchedEffect(Unit) {
        viewModel.shareRequests.collect { request ->
            fileSharer.share(request.paths, request.mimeType, shareChooserTitle)
        }
    }
}
