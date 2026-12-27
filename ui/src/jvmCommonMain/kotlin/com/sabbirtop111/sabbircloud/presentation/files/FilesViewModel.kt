package com.sabbirtop111.sabbircloud.presentation.files

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.core.files.DeleteConsentRequest
import com.sabbirtop111.sabbircloud.core.files.FileImporter
import com.sabbirtop111.sabbircloud.core.files.ImportSource
import com.sabbirtop111.sabbircloud.core.files.ImportedFile
import com.sabbirtop111.sabbircloud.core.files.MergedFolders
import com.sabbirtop111.sabbircloud.core.files.FolderZipper
import com.sabbirtop111.sabbircloud.core.files.ZipItem
import com.sabbirtop111.sabbircloud.core.files.MimeTypes
import com.sabbirtop111.sabbircloud.core.files.PendingShare
import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import com.sabbirtop111.sabbircloud.domain.model.DriveFolder
import com.sabbirtop111.sabbircloud.domain.model.FileQuerySpec
import com.sabbirtop111.sabbircloud.domain.model.FileSortField
import com.sabbirtop111.sabbircloud.domain.model.SortDirection
import com.sabbirtop111.sabbircloud.domain.model.StorageSlice
import com.sabbirtop111.sabbircloud.domain.model.TransferProgress
import com.sabbirtop111.sabbircloud.domain.model.TransferState
import com.sabbirtop111.sabbircloud.domain.model.TransferTask
import com.sabbirtop111.sabbircloud.domain.model.TransferType
import com.sabbirtop111.sabbircloud.domain.model.UserPreferences
import com.sabbirtop111.sabbircloud.domain.repository.FileRepository
import com.sabbirtop111.sabbircloud.domain.repository.ChannelRepository
import com.sabbirtop111.sabbircloud.domain.model.DriveChannel
import com.sabbirtop111.sabbircloud.domain.repository.SettingsRepository
import com.sabbirtop111.sabbircloud.domain.repository.SyncRepository
import com.sabbirtop111.sabbircloud.domain.repository.TransferRepository
import com.sabbirtop111.sabbircloud.domain.repository.TrashRepository
import com.sabbirtop111.sabbircloud.domain.usecase.MakeAvailableOfflineUseCase
import com.sabbirtop111.sabbircloud.presentation.common.ListPosition
import com.sabbirtop111.sabbircloud.presentation.common.UiText
import com.sabbirtop111.sabbircloud.presentation.common.UserNotices
import com.sabbirtop111.sabbircloud.presentation.common.folderPathOf
import com.sabbirtop111.sabbircloud.presentation.common.toUiText
import com.sabbirtop111.sabbircloud.presentation.components.FileInfoTarget
import com.sabbirtop111.sabbircloud.presentation.components.GridZoomLevel
import com.sabbirtop111.sabbircloud.presentation.components.SelectionCapabilities
import com.sabbirtop111.sabbircloud.presentation.components.zoomedIn
import com.sabbirtop111.sabbircloud.presentation.components.zoomedOut
import com.sabbirtop111.sabbircloud.presentation.navigation.Route
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.files_copied_all
import com.sabbirtop111.sabbircloud.resources.drive_copy_done
import com.sabbirtop111.sabbircloud.resources.drive_copy_skipped
import com.sabbirtop111.sabbircloud.resources.drive_move_done
import com.sabbirtop111.sabbircloud.resources.files_copied_partial
import com.sabbirtop111.sabbircloud.resources.files_cut_count
import com.sabbirtop111.sabbircloud.resources.files_import_copied
import com.sabbirtop111.sabbircloud.resources.files_import_duplicates
import com.sabbirtop111.sabbircloud.resources.files_import_failed
import com.sabbirtop111.sabbircloud.resources.files_import_preparing
import com.sabbirtop111.sabbircloud.resources.files_import_restored
import com.sabbirtop111.sabbircloud.resources.files_import_uploading
import com.sabbirtop111.sabbircloud.resources.files_import_uploading_copied
import com.sabbirtop111.sabbircloud.resources.files_import_uploading_duplicates
import com.sabbirtop111.sabbircloud.resources.files_import_uploading_failed
import com.sabbirtop111.sabbircloud.resources.files_import_uploading_restored
import com.sabbirtop111.sabbircloud.resources.files_kept_offline_copies
import com.sabbirtop111.sabbircloud.resources.common_undo
import com.sabbirtop111.sabbircloud.resources.files_moving_to_trash
import com.sabbirtop111.sabbircloud.resources.files_renamed_count
import com.sabbirtop111.sabbircloud.resources.files_download_zip
import com.sabbirtop111.sabbircloud.resources.files_zip_done
import com.sabbirtop111.sabbircloud.resources.files_zip_done_skipped
import com.sabbirtop111.sabbircloud.resources.files_zip_empty
import com.sabbirtop111.sabbircloud.resources.files_zipping
import com.sabbirtop111.sabbircloud.resources.trash_restored
import com.sabbirtop111.sabbircloud.resources.files_queued_for_download
import com.sabbirtop111.sabbircloud.resources.files_queued_for_upload
import com.sabbirtop111.sabbircloud.resources.files_queued_partial
import com.sabbirtop111.sabbircloud.resources.files_removed_local_copies
import com.sabbirtop111.sabbircloud.resources.files_root_name
import com.sabbirtop111.sabbircloud.resources.files_share_needs_local
import com.sabbirtop111.sabbircloud.resources.files_sync_result
import com.sabbirtop111.sabbircloud.resources.message_folder_deleted
import com.sabbirtop111.sabbircloud.resources.message_folder_merged
import com.sabbirtop111.sabbircloud.resources.message_moved_count
import com.sabbirtop111.sabbircloud.resources.message_moved_to_trash_count
import com.sabbirtop111.sabbircloud.resources.message_nothing_to_download
import com.sabbirtop111.sabbircloud.resources.note_not_editable
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class FilesViewModel(
    savedStateHandle: SavedStateHandle,
    private val fileRepository: FileRepository,
    private val trashRepository: TrashRepository,
    private val transferRepository: TransferRepository,
    private val settingsRepository: SettingsRepository,
    private val syncRepository: SyncRepository,
    private val fileImporter: FileImporter,
    private val pendingShare: PendingShare,
    private val makeAvailableOffline: MakeAvailableOfflineUseCase,
    private val clipboard: FileClipboard,
    private val notices: UserNotices,
    private val mergedFolders: MergedFolders,
    private val folderZipper: FolderZipper,
    private val channelRepository: ChannelRepository
) : ViewModel() {

    private val folderId: String? = savedStateHandle.toRoute<Route.Files>().folderId

    val listPosition = ListPosition(savedStateHandle)

    private val selection = MutableStateFlow<Set<String>>(emptySet())
    private val folderSelection = MutableStateFlow<Set<String>>(emptySet())

    private val _working = MutableStateFlow<UiText?>(null)
    val working: StateFlow<UiText?> = _working.asStateFlow()

    private var rangeBase: Pair<Set<String>, Set<String>>? = null
    private val _allSelected = MutableStateFlow(false)
    private val _clickSelection = MutableStateFlow(false)
    val clickSelection: StateFlow<Boolean> = _clickSelection.asStateFlow()
    val allSelected: StateFlow<Boolean> = _allSelected.asStateFlow()

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val _folderInfoTarget = MutableStateFlow<DriveFolder?>(null)
    val folderInfoTarget: StateFlow<DriveFolder?> = _folderInfoTarget.asStateFlow()

    private val _editRequests = MutableSharedFlow<EditNoteRequest>(extraBufferCapacity = 2)
    val editRequests = _editRequests.asSharedFlow()

    private val _shareRequests = MutableSharedFlow<ShareRequest>(extraBufferCapacity = 2)
    val shareRequests = _shareRequests.asSharedFlow()

    private val _infoTarget = MutableStateFlow<FileInfoTarget?>(null)
    val infoTarget: StateFlow<FileInfoTarget?> = _infoTarget.asStateFlow()

    private val _copying = MutableStateFlow(false)
    val copying: StateFlow<Boolean> = _copying.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    fun refresh() {
        if (_refreshing.value) return
        _refreshing.update { true }

        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()

            when (val result = syncRepository.fullResync()) {
                is AppResult.Success -> {
                    val stats = result.value
                    if (stats.inserted > 0 || stats.updated > 0) {
                        _messages.tryEmit(
                            UiText.Resource(
                                Res.string.files_sync_result,
                                stats.inserted,
                                stats.updated
                            )
                        )
                    }
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }

            val elapsed = System.currentTimeMillis() - startedAt
            if (elapsed < MIN_REFRESH_VISIBLE_MS) delay((MIN_REFRESH_VISIBLE_MS - elapsed).milliseconds)
            _refreshing.update { false }
        }
    }

    private val currentFolder: Flow<DriveFolder?> = folderFlow()

    private val folderPath: Flow<List<DriveFolder>> =
        folderId?.let(fileRepository::observeFolderPath) ?: flowOf(emptyList())

    private val insideHidden: Flow<Boolean> = folderPath.map { path -> path.any { it.isHidden } }
        .distinctUntilChanged()

    private val insideArchived: Flow<Boolean> = folderPath.map { path -> path.any { it.isArchived } }
        .distinctUntilChanged()

    private val querySpec: Flow<FileQuerySpec> =
        combine(settingsRepository.preferences, insideHidden, insideArchived) { prefs, hidden, archived ->
            FileQuerySpec(
                folderId = folderId,
                filterByFolder = true,
                showHidden = hidden,
                showArchived = archived,
                sortField = prefs.sortField,
                sortDirection = prefs.sortDirection
            )
        }.distinctUntilChanged()

    val pagedFiles: Flow<PagingData<DriveFile>> = querySpec
        .flatMapLatest { fileRepository.pagedFiles(it) }
        .cachedIn(viewModelScope)

    /**
     * Follows the selected rows, so an action taken from the menu updates the menu that is still
     * open.
     */
    private val selectionCapabilities: Flow<Pair<Set<String>, SelectionCapabilities>> = selection
        .flatMapLatest { ids ->
            if (ids.isEmpty()) {
                flowOf(ids to SelectionCapabilities.of(emptyList()))
            } else {
                flow {
                    fileRepository.reconcileLocalCopies(ids.toList())
                    emitAll(
                        fileRepository.observeFilesByIds(ids.toList())
                            .map { files -> ids to SelectionCapabilities.of(files) }
                    )
                }
            }
        }

    val uiState: StateFlow<FilesUiState> = combine(
        settingsRepository.preferences,
        selectionCapabilities,
        folderSelection,
        combine(currentFolder, folderPath) { folder, path -> folder to path },
        combine(settingsRepository.preferences, insideHidden, insideArchived) { prefs, hidden, archived ->
            Triple(prefs, hidden, archived)
        }.flatMapLatest { (prefs, hidden, archived) ->
            fileRepository.observeFolders(
                parentId = folderId,
                showHidden = hidden,
                showArchived = archived,
                sortField = prefs.sortField,
                sortDirection = prefs.sortDirection
            ).map { folders -> Triple(folders, hidden, archived) }
        }
    ) { prefs: UserPreferences, selectionState, selectedFolders, location, listing ->
        val (folder, path) = location
        val (selected, capabilities) = selectionState
        val (folders, hidden, archived) = listing

        FilesUiState(
            folderId = folderId,
            folderName = folder?.name?.let(UiText::Plain)
                ?: UiText.Resource(Res.string.files_root_name),
            breadcrumbs = breadcrumbsFor(path),
            folders = folders,
            selection = selected,
            folderSelection = selectedFolders,
            viewMode = prefs.viewMode,
            gridSize = prefs.gridSize,
            sortField = prefs.sortField,
            sortDirection = prefs.sortDirection,
            showHidden = hidden,
            showArchived = archived,
            loaded = true,
            folderGone = folderId != null && (folder == null || folder.isTrashed),
            capabilities = capabilities
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FilesUiState())

    val storageByCategory: StateFlow<List<StorageSlice>> =
        fileRepository.observeStorageByCategory()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transferProgress: StateFlow<TransferProgress> =
        transferRepository.observeActiveProgress()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransferProgress())

    /** The currently uploading/backing-up task, for the floating upload island. */
    val activeUpload: StateFlow<TransferTask?> =
        transferRepository.observeActiveDownloads()
            .map { tasks ->
                val uploads = tasks.filter { task ->
                    task.type == TransferType.UPLOAD || task.type == TransferType.BACKUP
                }
                uploads.firstOrNull { it.state == TransferState.RUNNING }
                    ?: uploads.firstOrNull { it.state == TransferState.QUEUED }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var folderGoneNoticed = false

    suspend fun onFolderGone(): String? {
        val survivor = folderId
            ?.let(mergedFolders::survivorOf)
            ?.takeIf { id -> fileRepository.getFolder(id)?.isTrashed == false }

        if (!folderGoneNoticed) {
            folderGoneNoticed = true
            notices.post(
                UiText.Resource(
                    if (survivor != null) Res.string.message_folder_merged
                    else Res.string.message_folder_deleted
                )
            )
        }

        return survivor
    }

    private fun folderFlow(): Flow<DriveFolder?> =
        folderId?.let { fileRepository.observeFolder(it) }
            ?: MutableStateFlow<DriveFolder?>(null)

    private fun breadcrumbsFor(path: List<DriveFolder>): List<FolderCrumb> =
        listOf(FolderCrumb(null, UiText.Resource(Res.string.files_root_name))) +
                path.map { FolderCrumb(it.id, UiText.Plain(it.name)) }

    fun toggleSelection(fileId: String) {
        _allSelected.update { false }
        _clickSelection.update { false }
        selection.update { current ->
            if (fileId in current) current - fileId else current + fileId
        }
    }

    fun toggleFolderSelection(folderId: String) {
        _allSelected.update { false }
        _clickSelection.update { false }
        folderSelection.update { current ->
            if (folderId in current) current - folderId else current + folderId
        }
    }

    fun clearSelection() {
        _allSelected.update { false }
        selection.update { emptySet() }
        folderSelection.update { emptySet() }
    }

    fun selectAll() {
        viewModelScope.launch {
            val ids = fileRepository.fileIds(querySpec.first())

            folderSelection.update { uiState.value.folders.map { folder -> folder.id }.toSet() }
            selection.update { ids.toSet() }
            _allSelected.update { true }
            _clickSelection.update { false }
        }
    }

    fun selectOnly(fileId: String?, folderId: String?, byClick: Boolean) {
        _allSelected.update { false }
        _clickSelection.update { byClick }
        selection.update { setOfNotNull(fileId) }
        folderSelection.update { setOfNotNull(folderId) }
    }

    fun selectRange(fileIds: List<String>, folderIds: List<String>) {
        rangeJob?.cancel()
        _allSelected.update { false }
        _clickSelection.update { false }
        selection.update { fileIds.toSet() }
        folderSelection.update { folderIds.toSet() }
    }

    fun startRangeSelection() {
        rangeBase = selection.value to folderSelection.value
    }

    fun extendRangeSelection(fileIds: List<String>, folderIds: List<String>) {
        val base = rangeBase ?: return

        rangeJob?.cancel()
        _allSelected.update { false }
        _clickSelection.update { false }
        selection.update { base.first + fileIds }
        folderSelection.update { base.second + folderIds }
    }

    fun endRangeSelection() {
        rangeBase = null
    }

    private var rangeJob: Job? = null

    fun selectPositions(positions: IntRange, folders: List<DriveFolder>, extend: Boolean) {
        val base = if (extend) rangeBase ?: return else null
        val folderIds = positions.filter { it in folders.indices }.map { folders[it].id }
        val from = (positions.first - folders.size).coerceAtLeast(0)
        val to = positions.last - folders.size + 1

        rangeJob?.cancel()
        rangeJob = viewModelScope.launch {
            val all = fileRepository.fileIds(querySpec.first())
            val fileIds = if (to <= from) {
                emptyList()
            } else {
                all.subList(from.coerceAtMost(all.size), to.coerceAtMost(all.size))
            }

            _allSelected.update { false }
            _clickSelection.update { false }
            selection.update { base?.first.orEmpty() + fileIds }
            folderSelection.update { base?.second.orEmpty() + folderIds }
        }
    }

    fun zoomIn() = applyZoom(GridZoomLevel::zoomedIn)

    fun zoomOut() = applyZoom(GridZoomLevel::zoomedOut)

    private fun applyZoom(transform: (GridZoomLevel) -> GridZoomLevel) = updatePrefs { prefs ->
        val next = transform(GridZoomLevel(prefs.viewMode, prefs.gridSize))
        prefs.copy(viewMode = next.viewMode, gridSize = next.gridSize)
    }

    fun setSort(field: FileSortField, direction: SortDirection) =
        updatePrefs { it.copy(sortField = field, sortDirection = direction) }

    suspend fun createFolderIn(parentId: String?, name: String): Boolean =
        when (val result = fileRepository.createFolder(parentId, name)) {
            is AppResult.Success -> true
            is AppResult.Failure -> {
                _messages.tryEmit(result.error.toUiText())
                false
            }
        }

    fun createFolder(name: String) {
        viewModelScope.launch {
            when (val result = fileRepository.createFolder(folderId, name)) {
                is AppResult.Success -> Unit
                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    private val _renameTarget = MutableStateFlow<RenameTarget?>(null)
    val renameTarget: StateFlow<RenameTarget?> = _renameTarget.asStateFlow()

    fun requestRenameSelected() =
        requestRename(selection.value.singleOrNull(), folderSelection.value.singleOrNull())

    fun requestRename(fileId: String?, folderId: String?) {
        viewModelScope.launch {
            _renameTarget.value = when {
                fileId != null && folderId == null ->
                    fileRepository.getFile(fileId)?.let {
                        RenameTarget(it.id, it.name, isFolder = false)
                    }

                folderId != null && fileId == null ->
                    fileRepository.getFolder(folderId)?.let {
                        RenameTarget(it.id, it.name, isFolder = true)
                    }

                else -> null
            }
        }
    }

    fun dismissRename() {
        _renameTarget.value = null
    }

    fun confirmRename(newName: String) {
        val target = _renameTarget.value ?: return

        _renameTarget.value = null
        clearSelection()
        if (target.isFolder) renameFolder(target.id, newName) else renameFile(target.id, newName)
    }

    fun renameFile(fileId: String, newName: String) {
        viewModelScope.launch {
            fileRepository.renameFile(fileId, newName).let {
                if (it is AppResult.Failure) _messages.tryEmit(it.error.toUiText())
            }
        }
    }

    fun bulkRenameSelected(
        find: String,
        replace: String,
        prefix: String,
        suffix: String,
        numbering: Boolean
    ) {
        val ids = selection.value.toList()
        if (ids.isEmpty()) return

        viewModelScope.launch {
            var renamed = 0
            ids.forEachIndexed { index, id ->
                val file = fileRepository.getFile(id) ?: return@forEachIndexed
                val dot = file.name.lastIndexOf('.')
                val base = if (dot > 0) file.name.substring(0, dot) else file.name
                val ext = if (dot > 0) file.name.substring(dot) else ""
                var name = if (find.isEmpty()) base else base.replace(find, replace)
                if (numbering) name = "$name ${index + 1}"
                name = prefix + name + suffix
                val newName = name + ext
                if (newName != file.name &&
                    fileRepository.renameFile(id, newName) is AppResult.Success
                ) {
                    renamed++
                }
            }
            if (renamed > 0) {
                _messages.tryEmit(UiText.Resource(Res.string.files_renamed_count, renamed))
            }
        }
    }

    fun renameFolder(id: String, newName: String) {
        viewModelScope.launch {
            fileRepository.renameFolder(id, newName).let {
                if (it is AppResult.Failure) _messages.tryEmit(it.error.toUiText())
            }
        }
    }

    fun trashSelected() {
        val ids = selection.value.toList()
        val folderIds = folderSelection.value.toList()
        val total = ids.size + folderIds.size
        clearSelection()
        _working.value = UiText.Resource(Res.string.files_moving_to_trash, total)

        viewModelScope.launch {
            withContext(NonCancellable) {
                if (ids.isNotEmpty()) trashRepository.moveFilesToTrash(ids)
                folderIds.forEach { trashRepository.moveFolderToTrash(it) }
            }

            _working.value = null
            _messages.tryEmit(
                UiText.Resource(
                    Res.string.message_moved_to_trash_count,
                    total,
                    actionLabel = Res.string.common_undo,
                    onAction = { restoreTrashed(ids, folderIds, total) }
                )
            )
        }
    }

    private fun restoreTrashed(fileIds: List<String>, folderIds: List<String>, total: Int) {
        viewModelScope.launch {
            if (fileIds.isNotEmpty()) trashRepository.restoreFiles(fileIds)
            folderIds.forEach { trashRepository.restoreFolder(it) }
            _messages.tryEmit(UiText.Resource(Res.string.trash_restored, total))
        }
    }

    fun uploadSelected() {
        val ids = selection.value.toList()
        clearSelection()

        viewModelScope.launch {
            var failures = 0
            ids.forEach { id ->
                if (transferRepository.enqueueUpload(id) is AppResult.Failure) failures++
            }

            _messages.tryEmit(
                if (failures == 0) {
                    UiText.Resource(Res.string.files_queued_for_upload, ids.size)
                } else {
                    UiText.Resource(Res.string.files_queued_partial, ids.size - failures, failures)
                }
            )
        }
    }

    fun downloadSelected() {
        val fileIds = selection.value.toList()
        val folderIds = folderSelection.value.toList()
        clearSelection()

        viewModelScope.launch {
            val ids = (
                    fileIds + folderIds.flatMap { fileRepository.fileIdsInTree(it) }
                    ).distinct()
            if (ids.isEmpty()) {
                _messages.tryEmit(UiText.Resource(Res.string.message_nothing_to_download))
                return@launch
            }

            var failures = 0
            ids.forEach { id ->
                if (transferRepository.enqueueDownload(id) is AppResult.Failure) failures++
            }

            _messages.tryEmit(
                if (failures == 0) {
                    UiText.Resource(Res.string.files_queued_for_download, ids.size)
                } else {
                    UiText.Resource(Res.string.files_queued_partial, ids.size - failures, failures)
                }
            )
        }
    }

    fun downloadSelectedAsZip() {
        val fileIds = selection.value.toList()
        val folderIds = folderSelection.value.toList()
        if (fileIds.isEmpty() && folderIds.isEmpty()) return
        clearSelection()

        viewModelScope.launch {
            val items = mutableListOf<ZipItem>()
            val used = mutableSetOf<String>()

            fun uniqueEntry(name: String): String {
                var candidate = name
                var counter = 1
                while (!used.add(candidate)) {
                    val dot = name.lastIndexOf('.')
                    candidate = if (dot > 0) {
                        "${name.substring(0, dot)} (${counter++})${name.substring(dot)}"
                    } else {
                        "$name (${counter++})"
                    }
                }
                return candidate
            }

            fileIds.forEach { id ->
                val file = fileRepository.getFile(id) ?: return@forEach
                items += ZipItem(uniqueEntry(file.name), file)
            }

            var firstFolderName: String? = null
            val chainCache = mutableMapOf<String, List<com.sabbirtop111.sabbircloud.domain.model.DriveFolder>>()
            for (folderId in folderIds) {
                val folder = fileRepository.getFolder(folderId) ?: continue
                if (firstFolderName == null) firstFolderName = folder.name
                val rootPath = fileRepository.observeFolderPath(folderId).first()
                chainCache[folderId] = rootPath
                val prefix = rootPath.joinToString("/") { it.name }
                val ids = fileRepository.fileIdsInTree(folderId)
                val files = fileRepository.getFiles(ids)
                for (file in files) {
                    items += ZipItem(uniqueEntry("$prefix/${relativeName(file, folderId, chainCache)}"), file)
                }
            }

            if (items.isEmpty()) {
                _messages.tryEmit(UiText.Resource(Res.string.files_zip_empty))
                return@launch
            }

            val zipName = if (folderIds.size == 1 && fileIds.isEmpty()) {
                "${firstFolderName ?: "SABBIR CLOUD"}.zip"
            } else {
                "SABBIR CLOUD.zip"
            }

            _working.value = UiText.Resource(Res.string.files_zipping, 0, items.size)
            val outcome = folderZipper.zip(items, zipName) { done, total ->
                _working.value = UiText.Resource(Res.string.files_zipping, done, total)
            }
            _working.value = null

            val savedAs = outcome.savedAs
            when {
                savedAs == null ->
                    _messages.tryEmit(UiText.Resource(Res.string.files_zip_empty))

                outcome.skipped > 0 ->
                    _messages.tryEmit(
                        UiText.Resource(Res.string.files_zip_done_skipped, savedAs, outcome.skipped)
                    )

                else ->
                    _messages.tryEmit(UiText.Resource(Res.string.files_zip_done, savedAs))
            }
        }
    }

    private suspend fun relativeName(
        file: com.sabbirtop111.sabbircloud.domain.model.DriveFile,
        rootFolderId: String,
        cache: MutableMap<String, List<com.sabbirtop111.sabbircloud.domain.model.DriveFolder>>
    ): String {
        val parentId = file.folderId
        if (parentId == null || parentId == rootFolderId) return file.name
        val chain = cache[parentId]
            ?: fileRepository.observeFolderPath(parentId).first()
                .also { cache[parentId] = it }
        val rootIndex = chain.indexOfFirst { it.id == rootFolderId }
        val dirs = if (rootIndex >= 0) {
            chain.drop(rootIndex + 1).map { it.name }
        } else {
            chain.map { it.name }
        }
        return (dirs + file.name).joinToString("/")
    }

    fun setSelectedAvailableOffline(available: Boolean) {
        val ids = selection.value.toList()
        val folderIds = folderSelection.value.toList()
        clearSelection()

        viewModelScope.launch {
            val queued = makeAvailableOffline(ids, folderIds, available)
            if (queued > 0) {
                _messages.tryEmit(UiText.Resource(Res.string.files_queued_for_download, queued))
            }
        }
    }

    fun favoriteSelected(favorite: Boolean) {
        val ids = selection.value.toList()
        val folderIds = folderSelection.value.toList()
        clearSelection()

        viewModelScope.launch {
            if (ids.isNotEmpty()) fileRepository.setFilesFavorite(ids, favorite)
            folderIds.forEach { fileRepository.setFolderFavorite(it, favorite) }
        }
    }

    fun hideSelected(hidden: Boolean) {
        val ids = selection.value.toList()
        val folderIds = folderSelection.value.toList()
        clearSelection()

        viewModelScope.launch {
            if (ids.isNotEmpty()) fileRepository.setFilesHidden(ids, hidden)
            folderIds.forEach { fileRepository.setFolderHidden(it, hidden) }
        }
    }

    fun archiveSelected(archived: Boolean) {
        val ids = selection.value.toList()
        val folderIds = folderSelection.value.toList()
        clearSelection()

        viewModelScope.launch {
            if (ids.isNotEmpty()) fileRepository.setFilesArchived(ids, archived)
            folderIds.forEach { fileRepository.setFolderArchived(it, archived) }
        }
    }

    fun setFolderIcon(id: String, icon: String?) {
        clearSelection()
        viewModelScope.launch { fileRepository.setFolderIcon(id, icon) }
    }

    fun moveSelected(targetFolderId: String?) {
        val ids = selection.value.toList()
        val folderIds = folderSelection.value.toList()
        clearSelection()
        move(ids, folderIds, targetFolderId)
    }

    fun cutSelected() {
        val items = CutItems(selection.value.toList(), folderSelection.value.toList())
        val total = items.fileIds.size + items.folderIds.size
        if (total == 0) return

        clearSelection()
        clipboard.cut(items)
        _messages.tryEmit(UiText.Resource(Res.string.files_cut_count, total))
    }

    val canPaste: StateFlow<Boolean> = clipboard.items
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun paste() {
        val items = clipboard.take() ?: return
        move(items.fileIds, items.folderIds, folderId)
    }

    private fun move(ids: List<String>, folderIds: List<String>, targetFolderId: String?) {
        viewModelScope.launch {
            var failures = 0
            if (ids.isNotEmpty()) {
                val result = fileRepository.moveFiles(ids, targetFolderId)
                if (result is AppResult.Failure) {
                    _messages.tryEmit(result.error.toUiText())
                    return@launch
                }
            }

            folderIds.forEach { id ->
                val result = fileRepository.moveFolder(id, targetFolderId)
                if (result is AppResult.Failure) {
                    failures++
                    _messages.tryEmit(result.error.toUiText())
                }
            }

            if (failures == 0) _messages.tryEmit(
                UiText.Resource(
                    Res.string.message_moved_count,
                    ids.size + folderIds.size
                )
            )
        }
    }

    fun copySelected(targetFolderId: String?) {
        val ids = selection.value.toList()
        clearSelection()
        _copying.update { true }

        viewModelScope.launch {
            when (val result = fileRepository.copyFiles(ids, targetFolderId)) {
                is AppResult.Success -> _messages.tryEmit(
                    if (result.value == ids.size) {
                        UiText.Resource(Res.string.files_copied_all, result.value)
                    } else {
                        UiText.Resource(Res.string.files_copied_partial, result.value, ids.size)
                    }
                )

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }

            _copying.update { false }
        }
    }

    val otherDrives: StateFlow<List<DriveChannel>> = channelRepository.observeChannels()
        .map { channels -> channels.filter { !it.isActive } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun copySelectedToDrive(targetChatId: Long) {
        val ids = selection.value.toList()
        clearSelection()
        _copying.update { true }

        viewModelScope.launch {
            val targetName = channelRepository.observeChannels().first()
                .firstOrNull { it.chatId == targetChatId }?.displayName.orEmpty()
            when (val result = fileRepository.copyFilesToDrive(ids, targetChatId)) {
                is AppResult.Success -> {
                    val done = result.value
                    val skipped = ids.size - done
                    _messages.tryEmit(
                        when {
                            skipped == 0 -> UiText.Resource(
                                Res.string.drive_copy_done, done, targetName
                            )

                            else -> UiText.Resource(
                                Res.string.drive_copy_skipped, done, skipped
                            )
                        }
                    )
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }

            _copying.update { false }
        }
    }

    fun moveSelectedToDrive(targetChatId: Long) {
        val ids = selection.value.toList()
        clearSelection()
        _copying.update { true }

        viewModelScope.launch {
            val targetName = channelRepository.observeChannels().first()
                .firstOrNull { it.chatId == targetChatId }?.displayName.orEmpty()
            when (val result = fileRepository.moveFilesToDrive(ids, targetChatId)) {
                is AppResult.Success -> {
                    val done = result.value
                    val skipped = ids.size - done
                    _messages.tryEmit(
                        when {
                            skipped == 0 -> UiText.Resource(
                                Res.string.drive_move_done, done, targetName
                            )

                            else -> UiText.Resource(
                                Res.string.drive_copy_skipped, done, skipped
                            )
                        }
                    )
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }

            _copying.update { false }
        }
    }

    suspend fun childFolders(parentId: String?): List<DriveFolder> =
        fileRepository.observeFolders(parentId, showHidden = true, showArchived = true).first()

    suspend fun folderName(id: String): String =
        fileRepository.getFolder(id)?.name.orEmpty()

    suspend fun parentFolderId(id: String): String? = fileRepository.getFolder(id)?.parentId

    private val _deleteConsentRequests =
        MutableSharedFlow<DeleteConsentRequest>(extraBufferCapacity = 1)
    val deleteConsentRequests = _deleteConsentRequests.asSharedFlow()

    private var pendingLocalCopyIds: List<String> = emptyList()

    fun deleteLocalCopies() {
        val ids = selection.value.toList()
        clearSelection()
        removeLocalCopies(ids)
    }

    fun retryLocalCopyRemoval() {
        removeLocalCopies(pendingLocalCopyIds)
    }

    private fun removeLocalCopies(ids: List<String>) {
        if (ids.isEmpty()) return

        viewModelScope.launch {
            when (val result = fileRepository.deleteLocalCopy(ids)) {
                is AppResult.Success -> {
                    val consent = result.value.consentRequest
                    if (consent != null) {
                        pendingLocalCopyIds = ids
                        _deleteConsentRequests.tryEmit(consent)
                    } else {
                        pendingLocalCopyIds = emptyList()
                        val kept = result.value.keptOffline
                        _messages.tryEmit(
                            if (kept > 0 && result.value.deletedCount == 0) {
                                UiText.PluralResource(Res.plurals.files_kept_offline_copies, kept, kept)
                            } else {
                                UiText.PluralResource(
                                    Res.plurals.files_removed_local_copies,
                                    result.value.deletedCount,
                                    result.value.deletedCount
                                )
                            }
                        )
                    }
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    val sharedUris: StateFlow<List<String>> = pendingShare.uris

    fun acceptShare(uris: List<String>, target: String?) {
        pendingShare.clear()
        importAndUpload(uris, target)
    }

    fun dismissShare() = pendingShare.clear()

    /**
     * Imports run outside viewModelScope: preparing a large pick can take
     * minutes, and leaving this screen must not silently cancel it.
     */
    private val importScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _folderConflict = MutableStateFlow<FolderConflict?>(null)
    val folderConflict: StateFlow<FolderConflict?> = _folderConflict.asStateFlow()

    fun importAndUpload(uris: List<String>, target: String? = folderId) {
        if (uris.isEmpty()) return

        importScope.launch {
            val sources = uris.flatMap { uri -> fileImporter.expand(uri) }
            val existing = fileRepository.folderNamesIn(target)
            val clashes = sources
                .mapNotNull { it.relativeFolder.substringBefore('/').takeIf(String::isNotEmpty) }
                .distinct()
                .filter { name -> existing.any { it.equals(name, ignoreCase = true) } }
            if (clashes.isEmpty()) {
                runImport(sources, target)
                return@launch
            }

            val taken = existing.mapTo(mutableSetOf()) { it.lowercase() }
            val renamed = clashes.associateWith { name ->
                generateSequence(2) { it + 1 }
                    .map { "$name ($it)" }
                    .first { it.lowercase() !in taken }
                    .also { taken += it.lowercase() }
            }

            _folderConflict.value = FolderConflict(clashes, renamed, sources, target)
        }
    }

    fun mergeIntoExistingFolders() = resolveFolderConflict(FolderConflictChoice.MERGE)

    fun keepBothFolders() = resolveFolderConflict(FolderConflictChoice.KEEP_BOTH)

    private fun resolveFolderConflict(choice: FolderConflictChoice) {
        val size = _folderConflict.value?.names?.size ?: return
        resolveFolderConflicts(List(size) { choice })
    }

    fun resolveFolderConflicts(choices: List<FolderConflictChoice>) {
        val conflict = _folderConflict.getAndUpdate { null } ?: return
        val choiceOf = conflict.names.zip(choices).toMap()
        val sources = conflict.sources.mapNotNull { source ->
            val top = source.relativeFolder.substringBefore('/')
            when (choiceOf[top]) {
                FolderConflictChoice.SKIP -> null
                FolderConflictChoice.KEEP_BOTH -> conflict.renamed[top]
                    ?.let { source.copy(relativeFolder = it + source.relativeFolder.removePrefix(top)) }
                    ?: source

                FolderConflictChoice.MERGE, null -> source
            }
        }

        if (sources.isEmpty()) return
        importScope.launch { runImport(sources, conflict.target) }
    }

    fun cancelFolderImport() {
        _folderConflict.value = null
    }

    private val _fileConflict = MutableStateFlow<FileConflict?>(null)
    val fileConflict: StateFlow<FileConflict?> = _fileConflict.asStateFlow()

    private suspend fun runImport(sources: List<ImportSource>, target: String?) {
        _messages.tryEmit(UiText.Resource(Res.string.files_import_preparing))

        var imported = 0
        var restored = 0
        var duplicates = 0
        var copied = 0
        var failed = 0
        val clashes = mutableListOf<PendingImport>()

        for (source in sources) {
            val destination = fileRepository.resolveImportFolder(
                source.relativeFolder,
                target
            )
            val file = fileImporter.import(source.reference)
            if (file == null) {
                failed++
                continue
            }

            val existing = fileRepository.findDuplicate(file.path)
            if (existing != null) {
                if (existing.folderId == destination) {
                    duplicates++
                } else if (fileRepository.copyFiles(listOf(existing.id), destination)
                            is AppResult.Success
                ) {
                    copied++
                } else {
                    failed++
                }
                fileImporter.discard(file)
                continue
            }

            val clashing = fileRepository.fileIdsNamed(destination, file.name)
            if (clashing.isNotEmpty()) {
                clashes += PendingImport(file, destination, clashing)
                continue
            }

            when (uploadImported(file, destination)) {
                ImportOutcome.IMPORTED -> imported++
                ImportOutcome.RESTORED -> restored++
                ImportOutcome.FAILED -> failed++
            }
        }

        if (imported + restored + duplicates + copied + failed > 0) {
            _messages.tryEmit(importSummary(imported, restored, duplicates, copied, failed))
        }

        if (clashes.isNotEmpty()) _fileConflict.value = FileConflict(clashes)
    }

    private suspend fun uploadImported(file: ImportedFile, destination: String?): ImportOutcome =
        when (val result = fileRepository.importLocalFile(file.path, destination, file.name)) {
            is AppResult.Success -> if (result.value.hasRemoteCopy) {
                ImportOutcome.RESTORED
            } else {
                transferRepository.enqueueUpload(result.value.id)
                ImportOutcome.IMPORTED
            }

            is AppResult.Failure -> {
                fileImporter.discard(file)
                ImportOutcome.FAILED
            }
        }

    fun replaceExistingFiles() = resolveFileConflict(replace = true)

    fun keepBothFiles() = resolveFileConflict(replace = false)

    private fun resolveFileConflict(replace: Boolean) {
        val size = _fileConflict.value?.pending?.size ?: return
        val choice = if (replace) FileConflictChoice.REPLACE else FileConflictChoice.KEEP_BOTH
        resolveFileConflicts(List(size) { choice })
    }

    fun resolveFileConflicts(choices: List<FileConflictChoice>) {
        val conflict = _fileConflict.getAndUpdate { null } ?: return

        importScope.launch {
            val decided = conflict.pending.zip(choices)
            decided.filter { it.second == FileConflictChoice.SKIP }
                .forEach { (pending, _) -> fileImporter.discard(pending.file) }

            val replaced = decided.filter { it.second == FileConflictChoice.REPLACE }
                .flatMap { (pending, _) -> pending.clashingIds }
                .distinct()
            if (replaced.isNotEmpty()) trashRepository.moveFilesToTrash(replaced)

            val outcomes = decided.filter { it.second != FileConflictChoice.SKIP }
                .map { (pending, _) -> uploadImported(pending.file, pending.destination) }
            if (outcomes.isEmpty()) return@launch

            _messages.tryEmit(
                importSummary(
                    imported = outcomes.count { it == ImportOutcome.IMPORTED },
                    restored = outcomes.count { it == ImportOutcome.RESTORED },
                    duplicates = 0,
                    copied = 0,
                    failed = outcomes.count { it == ImportOutcome.FAILED }
                )
            )
        }
    }

    fun cancelFileImport() {
        val conflict = _fileConflict.getAndUpdate { null } ?: return
        conflict.pending.forEach { fileImporter.discard(it.file) }
    }

    private fun importSummary(
        imported: Int,
        restored: Int,
        duplicates: Int,
        copied: Int,
        failed: Int
    ): UiText = when {
        imported == 0 && restored == 0 && duplicates == 0 && copied > 0 ->
            UiText.Resource(Res.string.files_import_copied, copied)

        imported > 0 && copied > 0 ->
            UiText.Resource(Res.string.files_import_uploading_copied, imported, copied)

        imported == 0 && restored == 0 && duplicates > 0 ->
            UiText.Resource(Res.string.files_import_duplicates, duplicates)

        imported > 0 && duplicates > 0 ->
            UiText.Resource(Res.string.files_import_uploading_duplicates, imported, duplicates)

        imported == 0 && restored > 0 && failed == 0 ->
            UiText.Resource(Res.string.files_import_restored, restored)

        imported == 0 && restored == 0 ->
            UiText.Resource(Res.string.files_import_failed)

        restored > 0 && failed == 0 ->
            UiText.Resource(Res.string.files_import_uploading_restored, imported, restored)

        failed == 0 -> UiText.Resource(Res.string.files_import_uploading, imported)
        else -> UiText.Resource(Res.string.files_import_uploading_failed, imported, failed)
    }

    fun editSelectedNote() {
        val fileId = selection.value.singleOrNull() ?: return
        clearSelection()

        viewModelScope.launch {
            val file = fileRepository.getFiles(listOf(fileId)).firstOrNull() ?: return@launch
            if (!MimeTypes.isText(file.mimeType)) {
                _messages.tryEmit(UiText.Resource(Res.string.note_not_editable))
                return@launch
            }

            _editRequests.tryEmit(
                EditNoteRequest(fileId = file.id, title = file.name.substringBeforeLast('.'))
            )
        }
    }

    fun shareSelected() {
        val ids = selection.value.toList()
        if (ids.isEmpty()) return

        clearSelection()

        viewModelScope.launch {
            val files = fileRepository.getFiles(ids)
            val paths = files.mapNotNull { it.localPath }
            if (paths.isEmpty()) {
                _messages.tryEmit(UiText.Resource(Res.string.files_share_needs_local))
                return@launch
            }

            val mimeType = files.map { it.mimeType }.distinct().singleOrNull() ?: "*/*"
            _shareRequests.tryEmit(ShareRequest(paths, mimeType))
            if (paths.size < files.size) {
                _messages.tryEmit(UiText.Resource(Res.string.files_share_needs_local))
            }
        }
    }

    fun showInfoForSelection() {
        val fileId = selection.value.singleOrNull()
        val folderId = folderSelection.value.singleOrNull()

        viewModelScope.launch {
            when {
                fileId != null ->
                    fileRepository.getFiles(listOf(fileId)).firstOrNull()?.let { file ->
                        val path = fileRepository.folderPathOf(file.folderId)
                        _infoTarget.update { FileInfoTarget(file, path) }
                    }

                folderId != null ->
                    uiState.value.folders.firstOrNull { it.id == folderId }?.let { folder ->
                        _folderInfoTarget.update { folder }
                    }
            }

            clearSelection()
        }
    }

    fun dismissFolderInfo() = _folderInfoTarget.update { null }

    fun dismissInfo() = _infoTarget.update { null }

    private fun updatePrefs(transform: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    companion object {
        private const val MIN_REFRESH_VISIBLE_MS = 700L
    }
}
