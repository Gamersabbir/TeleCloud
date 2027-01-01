package com.sabbirtop111.sabbircloud.presentation.home

import com.sabbirtop111.sabbircloud.presentation.navigation.ForegroundBus
import com.sabbirtop111.sabbircloud.core.telegram.TelegramConnectionState
import com.sabbirtop111.sabbircloud.domain.model.SortDirection
import com.sabbirtop111.sabbircloud.domain.model.FileSortField
import com.sabbirtop111.sabbircloud.domain.model.FileQuerySpec
import com.sabbirtop111.sabbircloud.domain.model.FileCategory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.core.network.NetworkMonitor
import com.sabbirtop111.sabbircloud.core.network.NetworkStatus
import com.sabbirtop111.sabbircloud.core.permissions.PermissionChecker
import com.sabbirtop111.sabbircloud.core.power.PowerMonitor
import com.sabbirtop111.sabbircloud.core.publish.PublishScheduler
import com.sabbirtop111.sabbircloud.core.security.AppLockManager
import com.sabbirtop111.sabbircloud.core.transfer.BackupGate
import com.sabbirtop111.sabbircloud.data.local.dao.FileDao
import com.sabbirtop111.sabbircloud.data.local.dao.FolderDao
import com.sabbirtop111.sabbircloud.data.repository.ActiveChannel
import com.sabbirtop111.sabbircloud.domain.model.BackupSession
import com.sabbirtop111.sabbircloud.domain.model.BackupTrigger
import com.sabbirtop111.sabbircloud.domain.model.DriveChannel
import com.sabbirtop111.sabbircloud.domain.model.PendingUploads
import com.sabbirtop111.sabbircloud.domain.model.StorageSlice
import com.sabbirtop111.sabbircloud.domain.model.TransferProgress
import com.sabbirtop111.sabbircloud.domain.model.TransferSection
import com.sabbirtop111.sabbircloud.domain.model.UserPreferences
import com.sabbirtop111.sabbircloud.domain.repository.BackupRepository
import com.sabbirtop111.sabbircloud.domain.repository.ChannelRepository
import com.sabbirtop111.sabbircloud.domain.repository.FileRepository
import com.sabbirtop111.sabbircloud.domain.repository.SettingsRepository
import com.sabbirtop111.sabbircloud.domain.repository.SyncRepository
import com.sabbirtop111.sabbircloud.domain.repository.TelegramAuthRepository
import com.sabbirtop111.sabbircloud.domain.repository.TransferRepository
import com.sabbirtop111.sabbircloud.presentation.common.UiText
import com.sabbirtop111.sabbircloud.presentation.common.toUiText
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.home_backing_up_new_files
import com.sabbirtop111.sabbircloud.resources.home_nothing_new_to_back_up
import com.sabbirtop111.sabbircloud.resources.home_queued_files
import com.sabbirtop111.sabbircloud.resources.home_removed_files
import com.sabbirtop111.sabbircloud.resources.home_unavailable_files
import com.sabbirtop111.sabbircloud.resources.home_switched_drive
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import com.sabbirtop111.sabbircloud.data.mapper.toDomain
import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import com.sabbirtop111.sabbircloud.domain.model.DriveFolder
import com.sabbirtop111.sabbircloud.domain.model.TransferState
import com.sabbirtop111.sabbircloud.domain.model.TransferType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val fileRepository: FileRepository,
    private val transferRepository: TransferRepository,
    private val backupRepository: BackupRepository,
    private val syncRepository: SyncRepository,
    private val telegramAuthRepository: TelegramAuthRepository,
    private val networkMonitor: NetworkMonitor,
    private val permissionChecker: PermissionChecker,
    private val appLockManager: AppLockManager,
    private val settingsRepository: SettingsRepository,
    private val fileDao: FileDao,
    private val activeChannel: ActiveChannel,
    private val channelRepository: ChannelRepository,
    private val powerMonitor: PowerMonitor,
    private val folderDao: FolderDao,
    private val publishScheduler: PublishScheduler
) : ViewModel() {

    private val missingPermissions = MutableStateFlow(permissionChecker.missingCritical())
    private val _scanning = MutableStateFlow(false)
    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 4)

    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    private val activeDrive: Flow<DriveChannel?> = activeChannel.observe()
        .flatMapLatest { chatId ->
            channelRepository.observeChannels().map { channels ->
                channels.firstOrNull { it.chatId == chatId }
            }
        }

    val driveCount: StateFlow<Int> = channelRepository.observeChannels()
        .map { it.size }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1)

    private val _userFirstName = MutableStateFlow<String?>(null)

    /** Real Telegram first name for the greeting header (mockup's "Hello …"). */
    val userFirstName: StateFlow<String?> = _userFirstName.asStateFlow()

    private val _userPhotoPath = MutableStateFlow<String?>(null)

    val userPhotoPath: StateFlow<String?> = _userPhotoPath.asStateFlow()

    private val homeSearchQuery = MutableStateFlow("")
    private val homeSearchCategory = MutableStateFlow<FileCategory?>(null)

    /** UI reads these directly, so clearing the VM flows clears the bar everywhere. */
    val homeSearchQueryText: StateFlow<String> = homeSearchQuery.asStateFlow()
    val homeSearchCategoryState: StateFlow<FileCategory?> = homeSearchCategory.asStateFlow()

    init {
        viewModelScope.launch {
            ForegroundBus.events.collect {
                homeSearchQuery.value = ""
                homeSearchCategory.value = null
            }
        }
        viewModelScope.launch {
            loadCurrentUser()
            telegramAuthRepository.connectionState.collect { connection ->
                if (connection == TelegramConnectionState.READY && _userFirstName.value == null) {
                    loadCurrentUser()
                }
            }
        }
        saveRecentHomeSearches()
    }

    private suspend fun loadCurrentUser() {
        val result = telegramAuthRepository.getCurrentUser()
        if (result is AppResult.Success) {
            val fullName = listOf(result.value.firstName, result.value.lastName)
                .filter { it.isNotBlank() }
                .joinToString(" ")
            _userFirstName.value = fullName.takeIf { it.isNotBlank() } ?: _userFirstName.value
            _userPhotoPath.value = result.value.photoPath ?: _userPhotoPath.value
        }
    }

    @OptIn(FlowPreview::class)
    private fun saveRecentHomeSearches() {
        viewModelScope.launch {
            homeSearchQuery
                .debounce(800.milliseconds)
                .distinctUntilChanged()
                .collect { term ->
                    val trimmed = term.trim()
                    if (trimmed.length >= 2) {
                        runCatching {
                            settingsRepository.update { prefs ->
                                val rest = prefs.recentSearches.filter {
                                    !it.equals(trimmed, ignoreCase = true)
                                }
                                prefs.copy(recentSearches = (listOf(trimmed) + rest).take(8))
                            }
                        }
                    }
                }
        }
    }

    /** Combined upload/backup speed for the live sync status line. */
    val uploadSpeedBytesPerSecond: StateFlow<Long> =
        transferRepository.observeActiveDownloads()
            .map { tasks ->
                tasks.filter { task ->
                    (task.type == TransferType.UPLOAD || task.type == TransferType.BACKUP) &&
                        task.state == TransferState.RUNNING
                }.sumOf { it.speedBytesPerSecond }
            }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    /** Live Home search results: debounced name query + optional category, active drive only. */
    @OptIn(FlowPreview::class)
    val homeSearchResults: StateFlow<List<DriveFile>> =
        combine(
            homeSearchQuery.debounce(250.milliseconds).distinctUntilChanged(),
            homeSearchCategory,
            activeDrive
        ) { text, category, channel ->
            if (text.isBlank() && category == null) {
                null
            } else {
                FileQuerySpec(
                    chatId = channel?.chatId,
                    nameQuery = text.trim().takeIf { it.isNotBlank() },
                    categories = category?.let { listOf(it) } ?: emptyList(),
                    showArchived = true,
                    sortField = FileSortField.NAME,
                    sortDirection = SortDirection.ASCENDING
                )
            }
        }
            .distinctUntilChanged()
            .flatMapLatest { spec ->
                if (spec == null) {
                    flowOf(emptyList())
                } else {
                    fileRepository.observeFiles(spec).map { it.take(12) }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Folder matches for the Home search bar, shown above the file results. */
    @OptIn(FlowPreview::class)
    val homeSearchFolders: StateFlow<List<DriveFolder>> =
        combine(
            homeSearchQuery.debounce(250.milliseconds).distinctUntilChanged(),
            homeSearchCategory
        ) { text, category ->
            if (category == null) text.trim().takeIf { it.isNotBlank() } else null
        }
            .distinctUntilChanged()
            .flatMapLatest { term ->
                if (term == null) {
                    flowOf(emptyList())
                } else {
                    fileRepository.searchFolders(
                        nameQuery = term,
                        showHidden = false,
                        showArchived = true
                    ).map { it.take(4) }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val homeRecentSearches: StateFlow<List<String>> =
        settingsRepository.preferences
            .map { it.recentSearches }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setHomeSearchQuery(value: String) {
        homeSearchQuery.value = value
    }

    fun setHomeSearchCategory(value: FileCategory?) {
        homeSearchCategory.value = value
    }

    fun clearHomeSearch() {
        homeSearchQuery.value = ""
        homeSearchCategory.value = null
    }

    fun clearHomeRecentSearches() {
        viewModelScope.launch {
            runCatching {
                settingsRepository.update { it.copy(recentSearches = emptyList()) }
            }
        }
    }

    fun cycleDrive(direction: Int) {
        viewModelScope.launch {
            val channels = channelRepository.observeChannels().first()
            if (channels.size < 2) return@launch

            val index = channels.indexOfFirst { it.isActive }
            if (index < 0) return@launch

            val target = channels[(index + direction).mod(channels.size)]

            if (channelRepository.switchTo(target.chatId) is AppResult.Success) {
                _messages.tryEmit(
                    UiText.Resource(Res.string.home_switched_drive, target.displayName)
                )
            }
        }
    }

    @OptIn(FlowPreview::class)
    private val counts: Flow<HomeCounts> = activeChannel.observe().flatMapLatest { chatId ->
        fileDao.observeHomeAggregates(chatId)
            .debounce(COUNTS_DEBOUNCE_MS.milliseconds)
            .distinctUntilChanged()
            .map { aggregates ->
                val unavailable = if (aggregates.localOnly > 0) {
                    transferRepository.unavailablePendingCount(chatId)
                } else {
                    0
                }

                HomeCounts(
                    total = aggregates.total,
                    remoteBytes = aggregates.remoteBytes,
                    backedUp = aggregates.backedUp,
                    pending = aggregates.queued,
                    failed = aggregates.failed,
                    localOnly = (aggregates.localOnly - unavailable).coerceAtLeast(0),
                    unavailable = unavailable,
                    offlineBytes = aggregates.offlineBytes
                )
            }
    }

    private val countsAndStorage: Flow<Triple<HomeCounts, List<StorageSlice>, Long?>> = combine(
        counts,
        fileRepository.observeStorageByCategory(),
        activeChannel.observe().flatMapLatest { backupRepository.observeLastBackupAt(it) }
    ) { totals, slices, lastBackupAt -> Triple(totals, slices, lastBackupAt) }

    private val transfers: Flow<Pair<TransferProgress, Int>> = activeChannel.observe()
        .flatMapLatest { chatId ->
            combine(
                transferRepository.observeActiveProgress(chatId),
                transferRepository.observeSectionCount(TransferSection.FAILED, chatId)
            ) { progress, failed -> progress to failed }
        }

    private val openDriveSession: Flow<BackupSession?> = combine(
        backupRepository.observeActiveSessions(),
        activeChannel.observe()
    ) { sessions, chatId -> sessions.ofDrive(chatId) }
        .distinctUntilChanged()

    val uiState: StateFlow<HomeUiState> = combine(
        countsAndStorage,
        combine(
            fileRepository.observeRecent(12),
            observeOnThisDay()
        ) { recents, onThisDay -> recents to onThisDay },
        fileRepository.observeFavoriteFolders(),
        transfers,
        combine(
            openDriveSession,
            telegramAuthRepository.connectionState,
            networkMonitor.status,
            missingPermissions,
            combine(
                settingsRepository.preferences,
                syncRepository.syncing,
                activeDrive,
                powerMonitor.charging,
                ::HomeSettings
            )
        ) { session, connection, network, missing, settings ->
            val (prefs, syncing, drive, charging) = settings

            HomeMisc(
                syncing,
                session,
                connection,
                network,
                missing,
                drive,
                prefs.autoBackupEnabled,
                prefs.appLockEnabled,
                prefs.showArchivedFiles,
                prefs.showHiddenFiles,
                prefs.showRecentFiles,
                BackupGate.hold(prefs, network, charging, run {
                    val now = java.util.Calendar.getInstance()
                    now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE)
                })
            )
        }
    ) { countsWithStorage, recentsPair, favorites, transferState, misc ->
        val (recents, onThisDay) = recentsPair
        val (progress, failedTransfers) = transferState
        val (counts, storage, lastBackupAt) = countsWithStorage
        val (syncing, session, connection, network, missing, drive) = misc
        val appLockEnabled = misc.appLockEnabled
        val showArchived = misc.showArchivedSection
        val showHidden = misc.showHiddenSection

        HomeUiState(
            loading = false,
            connection = connection,
            offline = network == NetworkStatus.UNAVAILABLE,
            totalFiles = counts.total,
            remoteBytes = counts.remoteBytes,
            backedUpCount = counts.backedUp,
            pendingCount = counts.pending,
            localOnlyCount = counts.localOnly,
            notBackedUpCount = counts.notBackedUp,
            failedCount = counts.failed,
            recentFiles = recents,
            onThisDayFiles = onThisDay,
            favoriteFolders = favorites,
            activeBackup = session,
            missingPermissions = missing,
            backupFoldersSelected = drive?.activeBackupFolders?.isNotEmpty() == true,
            activeChannel = drive,
            storage = storage,
            autoBackupEnabled = misc.autoBackupEnabled,
            lastBackupAt = lastBackupAt,
            appLockEnabled = appLockEnabled,
            rebuilding = syncing,
            showArchivedSection = showArchived,
            showHiddenSection = showHidden,
            showRecentSection = misc.showRecentSection,
            activeTransferCount = progress.count,
            transferProgress = progress,
            failedTransferCount = failedTransfers,
            offlineBytes = counts.offlineBytes,
            backupHold = misc.backupHold
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeOnThisDay(): Flow<List<DriveFile>> =
        combine(
            settingsRepository.preferences.map { it.showOnThisDay }.distinctUntilChanged(),
            activeChannel.observe()
        ) { enabled, chatId -> enabled to chatId }
            .flatMapLatest { (enabled, chatId) ->
                if (!enabled) {
                    flowOf(emptyList())
                } else {
                    val now = java.util.Calendar.getInstance()
                    val monthDay = String.format(
                        java.util.Locale.ROOT,
                        "%02d-%02d",
                        now.get(java.util.Calendar.MONTH) + 1,
                        now.get(java.util.Calendar.DAY_OF_MONTH)
                    )
                    val dayStart = now.apply {
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    fileDao.observeOnThisDay(chatId, monthDay, dayStart, 12)
                        .map { entities -> entities.map { it.toDomain() } }
                }
            }
            .catch { emit(emptyList()) }

    /** A folder scan never reaches files added by hand, or canceled or failed on their way up. */
    fun backUpPending() {
        if (_scanning.value) return

        viewModelScope.launch {
            _scanning.value = true
            val messages = when (val result = transferRepository.enqueuePendingUploads()) {
                is AppResult.Success -> pendingUploadMessages(result.value)
                is AppResult.Failure -> listOf(result.error.toUiText())
            }

            _scanning.value = false
            messages.forEach { _messages.tryEmit(it) }
        }
    }

    private fun pendingUploadMessages(result: PendingUploads): List<UiText> = buildList {
        addAll(missingFileMessages(result.removed, result.unavailable))
        result.rejection?.let { add(it.toUiText()) }

        if (result.queued > 0) {
            add(UiText.PluralResource(Res.plurals.home_queued_files, result.queued, result.queued))
        } else if (isEmpty()) {
            add(UiText.Resource(Res.string.home_nothing_new_to_back_up))
        }
    }

    val pendingSync: StateFlow<PendingSync> = activeChannel.observe()
        .flatMapLatest { chatId ->
            combine(
                fileDao.observePendingPublishCount(chatId),
                folderDao.observePendingPublishCount(chatId)
            ) { files, folders -> PendingSync(files, folders > 0) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PendingSync())

    fun syncNow() = publishScheduler.kick()

    fun retryFailedTransfers() {
        viewModelScope.launch { transferRepository.retryFailed(activeChannel.observe().first()) }
    }

    val sections: StateFlow<HomeSections> = settingsRepository.preferences
        .map(HomeSections::of)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeSections.of(UserPreferences()))

    fun claimFirstConnect(): Boolean = firstConnectClaimed.compareAndSet(false, true)

    private val lockedPromptDismissed = MutableStateFlow(false)

    val lockedFilesPrompt: StateFlow<Int> = combine(
        activeChannel.observe(),
        syncRepository.lockedFileCounts,
        lockedPromptDismissed
    ) { chatId, counts, dismissed ->
        if (dismissed || chatId == null) 0 else counts[chatId] ?: 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun dismissLockedFilesPrompt() {
        lockedPromptDismissed.value = true
    }

    fun scanNow() {
        if (_scanning.value) return

        viewModelScope.launch {
            _scanning.value = true
            val messages = when (val result = backupRepository.startBackup(BackupTrigger.MANUAL)) {
                is AppResult.Success -> scanMessages(foundNew = result.value.isNotEmpty())
                is AppResult.Failure -> listOf(result.error.toUiText())
            }

            _scanning.value = false
            messages.forEach { _messages.tryEmit(it) }
        }
    }

    private suspend fun scanMessages(foundNew: Boolean): List<UiText> {
        val chatId = activeChannel.id()
        val removed = transferRepository.removeMissingFiles(chatId)
        val unavailable = transferRepository.unavailablePendingCount(chatId)

        return buildList {
            if (foundNew) add(UiText.Resource(Res.string.home_backing_up_new_files))
            addAll(missingFileMessages(removed, unavailable))
            if (isEmpty()) add(UiText.Resource(Res.string.home_nothing_new_to_back_up))
        }
    }

    private fun missingFileMessages(removed: Int, unavailable: Int): List<UiText> = buildList {
        if (removed > 0) {
            add(UiText.PluralResource(Res.plurals.home_removed_files, removed, removed))
        }

        if (unavailable > 0) {
            add(UiText.PluralResource(Res.plurals.home_unavailable_files, unavailable, unavailable))
        }
    }

    fun pauseBackup(sessionId: String) {
        viewModelScope.launch { backupRepository.pauseBackup(sessionId) }
    }

    fun resumeBackup(sessionId: String) {
        viewModelScope.launch { backupRepository.resumeBackup(sessionId) }
    }

    fun cancelBackup(sessionId: String) {
        viewModelScope.launch { backupRepository.cancelBackup(sessionId) }
    }

    fun lockNow() = appLockManager.lockNow()

    fun refreshPermissions() {
        missingPermissions.value = permissionChecker.missingCritical()
    }

    private companion object {
        const val COUNTS_DEBOUNCE_MS = 300L
        val firstConnectClaimed = AtomicBoolean(false)
    }
}
