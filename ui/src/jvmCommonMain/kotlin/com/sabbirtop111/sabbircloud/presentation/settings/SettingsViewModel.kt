package com.sabbirtop111.sabbircloud.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.core.common.AppError
import com.sabbirtop111.sabbircloud.core.common.SafeLog
import com.sabbirtop111.sabbircloud.core.media.PhotoOcrIndexer
import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.core.files.DeleteConsentRequest
import com.sabbirtop111.sabbircloud.core.files.SpaceCleanupScheduler
import com.sabbirtop111.sabbircloud.core.logging.DebugLogRecorder
import com.sabbirtop111.sabbircloud.core.network.NetworkMonitor
import com.sabbirtop111.sabbircloud.core.permissions.PermissionChecker
import com.sabbirtop111.sabbircloud.core.power.PowerMonitor
import com.sabbirtop111.sabbircloud.core.telegram.TelegramConnectionState
import com.sabbirtop111.sabbircloud.core.telegram.TelegramUser
import com.sabbirtop111.sabbircloud.core.transfer.BackupGate
import com.sabbirtop111.sabbircloud.core.transfer.MaintenanceScheduler
import com.sabbirtop111.sabbircloud.core.transfer.TransferScheduler
import com.sabbirtop111.sabbircloud.core.update.UpdateChecker
import com.sabbirtop111.sabbircloud.data.repository.LocalDataWiper
import com.sabbirtop111.sabbircloud.domain.model.BackupTrigger
import com.sabbirtop111.sabbircloud.domain.model.DriveChannel
import com.sabbirtop111.sabbircloud.domain.model.UserPreferences
import com.sabbirtop111.sabbircloud.domain.repository.BackupRepository
import com.sabbirtop111.sabbircloud.domain.repository.CacheRepository
import com.sabbirtop111.sabbircloud.domain.repository.ChannelRepository
import com.sabbirtop111.sabbircloud.domain.repository.FileRepository
import com.sabbirtop111.sabbircloud.domain.repository.KeyBackupRepository
import com.sabbirtop111.sabbircloud.domain.repository.SettingsRepository
import com.sabbirtop111.sabbircloud.domain.repository.SyncRepository
import com.sabbirtop111.sabbircloud.domain.repository.TelegramAuthRepository
import com.sabbirtop111.sabbircloud.domain.repository.TransferRepository
import com.sabbirtop111.sabbircloud.presentation.common.UiText
import com.sabbirtop111.sabbircloud.presentation.common.toUiText
import com.sabbirtop111.sabbircloud.presentation.files.ShareRequest
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.about_no_update
import com.sabbirtop111.sabbircloud.resources.about_update_check_failed
import com.sabbirtop111.sabbircloud.resources.files_removed_local_copies
import com.sabbirtop111.sabbircloud.resources.message_backing_up_new_folder
import com.sabbirtop111.sabbircloud.resources.message_cache_cleared
import com.sabbirtop111.sabbircloud.resources.message_key_backup_saved
import com.sabbirtop111.sabbircloud.resources.message_key_restored
import com.sabbirtop111.sabbircloud.resources.message_rebuild_done
import com.sabbirtop111.sabbircloud.resources.message_thumbnails_cleared
import com.sabbirtop111.sabbircloud.resources.message_wrong_passphrase
import com.sabbirtop111.sabbircloud.resources.rebuild_locked_files
import com.sabbirtop111.sabbircloud.resources.settings_debug_log_empty
import com.sabbirtop111.sabbircloud.resources.photo_text_indexed
import com.sabbirtop111.sabbircloud.resources.settings_free_up_none
import com.sabbirtop111.sabbircloud.resources.settings_free_up_space_started
import com.sabbirtop111.sabbircloud.resources.settings_nothing_to_remove
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val telegramAuthRepository: TelegramAuthRepository,
    private val cacheRepository: CacheRepository,
    private val fileRepository: FileRepository,
    private val keyBackupRepository: KeyBackupRepository,
    private val syncRepository: SyncRepository,
    private val localDataWiper: LocalDataWiper,
    private val channelRepository: ChannelRepository,
    private val backupRepository: BackupRepository,
    private val maintenanceScheduler: MaintenanceScheduler,
    private val transferScheduler: TransferScheduler,
    val permissionChecker: PermissionChecker,
    private val updateChecker: UpdateChecker,
    private val debugLogRecorder: DebugLogRecorder,
    private val spaceCleanupScheduler: SpaceCleanupScheduler,
    private val transferRepository: TransferRepository,
    private val networkMonitor: NetworkMonitor,
    private val powerMonitor: PowerMonitor,
    private val photoOcrIndexer: PhotoOcrIndexer
) : ViewModel() {

    private val user = MutableStateFlow<TelegramUser?>(null)

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val _shareRequests = MutableSharedFlow<ShareRequest>(extraBufferCapacity = 1)
    val shareRequests = _shareRequests.asSharedFlow()

    private val _keyBackupWorking = MutableStateFlow(false)
    val keyBackupWorking: StateFlow<Boolean> = _keyBackupWorking.asStateFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.preferences,
        user,
        telegramAuthRepository.connectionState,
        cacheRepository.observeStats(),
        syncRepository.syncing
    ) { prefs, currentUser, connection, cacheStats, syncing ->
        SettingsUiState(
            preferences = prefs,
            user = currentUser,
            connection = connection,
            cacheStats = cacheStats,
            syncing = syncing,
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    init {
        viewModelScope.launch {
            cacheRepository.refreshStats()
            loadUser()

            telegramAuthRepository.connectionState.collect { state ->
                if (state == TelegramConnectionState.READY && user.value == null) loadUser()
            }
        }
    }

    private suspend fun loadUser() {
        when (val result = telegramAuthRepository.getCurrentUser()) {
            is AppResult.Success -> user.value = result.value
            is AppResult.Failure -> Unit
        }
    }

    fun indexPhotoText() {
        viewModelScope.launch {
            val count = photoOcrIndexer.indexPending()
            _messages.tryEmit(UiText.Resource(Res.string.photo_text_indexed, count))
        }
    }

    fun update(transform: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch {
            val previous = settingsRepository.preferences.first()
            settingsRepository.update(transform)
            val current = settingsRepository.preferences.first()

            // Side effects of a settings change must never crash the app.
            runCatching {
                if (current.linkPreviews != previous.linkPreviews) {
                    cacheRepository.clearLinkThumbnails()
                }

                if (current.allowMeteredTransfers != previous.allowMeteredTransfers) {
                    transferScheduler.rekick(current.allowMeteredTransfers)
                } else if (current.backupChargingOnly != previous.backupChargingOnly ||
                    current.backupWifiOnly != previous.backupWifiOnly ||
                    current.quietHoursEnabled != previous.quietHoursEnabled ||
                    current.quietStartMinutes != previous.quietStartMinutes ||
                    current.quietEndMinutes != previous.quietEndMinutes
                ) {
                    val now = java.util.Calendar.getInstance()
                    val hold = BackupGate.hold(
                        current,
                        networkMonitor.currentStatus(),
                        powerMonitor.isCharging(),
                        now.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
                            now.get(java.util.Calendar.MINUTE)
                    )

                    if (hold != null) transferRepository.requeueRunningBackups()
                    transferScheduler.kick(current.allowMeteredTransfers)
                }

                if (current.updateCheckEnabled != previous.updateCheckEnabled) {
                    maintenanceScheduler.scheduleUpdateCheck(current.updateCheckEnabled)
                }

                backupRepository.syncActiveSessionsWithSelection()
            }.onFailure { SafeLog.w(TAG, "Settings side effects failed", it) }
            if (current.scheduleKey() != previous.scheduleKey()) rescheduleWork()
        }
    }

    private fun UserPreferences.scheduleKey() = listOf(
        autoBackupEnabled,
        backupIntervalHours,
        backupWifiOnly,
        backupChargingOnly,
        instantBackupEnabled
    )

    private suspend fun scanForNewBackupWork() {
        val result = runCatching { backupRepository.startBackup(BackupTrigger.MANUAL) }
            .getOrElse {
                SafeLog.w(TAG, "Scanning for new backup work failed", it)
                return
            }

        when (result) {
            is AppResult.Success -> if (result.value.isNotEmpty()) {
                _messages.tryEmit(UiText.Resource(Res.string.message_backing_up_new_folder))
            }

            is AppResult.Failure -> if (result.error == AppError.BackupFoldersUnreadable) {
                _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    private suspend fun rescheduleWork() {
        runCatching {
            val prefs = settingsRepository.preferences.first()

            maintenanceScheduler.scheduleAll(
                backupEnabled = prefs.autoBackupEnabled && prefs.backupIntervalHours > 0,
                backupIntervalHours = prefs.backupIntervalHours,
                wifiOnly = prefs.backupWifiOnly,
                chargingOnly = prefs.backupChargingOnly,
                instantBackup = prefs.instantBackupEnabled,
                updateChecks = prefs.updateCheckEnabled
            )
        }.onFailure { SafeLog.w(TAG, "Rescheduling work failed", it) }
    }

    private companion object {
        const val TAG = "SettingsViewModel"
    }

    private val activeDrive = settingsRepository.preferences
        .map { it.storageChatId }
        .distinctUntilChanged()
        .flatMapLatest { chatId ->
            channelRepository.observeChannels().map { channels ->
                channels.firstOrNull { it.chatId == chatId }
            }
        }

    val currentDrive: StateFlow<DriveChannel?> = activeDrive
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val backupFolders: StateFlow<Set<String>> = activeDrive
        .map { it?.backupFolders.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val pausedBackupFolders: StateFlow<Set<String>> = activeDrive
        .map { it?.pausedBackupFolders.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val replacingBackupFolders: StateFlow<Set<String>> = activeDrive
        .map { it?.replacingBackupFolders.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun addBackupFolder(path: String) {
        editBackupFolders { it + path }
    }

    fun removeBackupFolder(path: String) {
        editBackupFolders { it - path }
    }

    fun setBackupFolderReplacing(path: String, replacing: Boolean) {
        viewModelScope.launch {
            val chatId = settingsRepository.preferences.first().storageChatId ?: return@launch
            channelRepository.setBackupFolderReplacing(chatId, path, replacing)
        }
    }

    fun setBackupFolderPaused(path: String, paused: Boolean) {
        viewModelScope.launch {
            runCatching {
                val chatId = settingsRepository.preferences.first().storageChatId ?: return@runCatching

                channelRepository.setBackupFolderPaused(chatId, path, paused)
                backupRepository.syncActiveSessionsWithSelection()
                rescheduleWork()
                if (!paused) scanForNewBackupWork()
            }.onFailure { SafeLog.w(TAG, "Updating backup folder pause failed", it) }
        }
    }

    private fun editBackupFolders(transform: (Set<String>) -> Set<String>) {
        viewModelScope.launch {
            runCatching {
                val chatId = settingsRepository.preferences.first().storageChatId ?: return@runCatching
                val before = channelRepository.backupFolders(chatId)
                val after = transform(before)
                if (after == before) return@runCatching

                channelRepository.setBackupFolders(chatId, after)
                runCatching { backupRepository.syncActiveSessionsWithSelection() }
                    .onFailure { SafeLog.w(TAG, "Syncing backup sessions failed", it) }
                rescheduleWork()
                if ((after - before).isNotEmpty()) scanForNewBackupWork()
            }.onFailure { SafeLog.w(TAG, "Editing backup folders failed", it) }
        }
    }

    fun notify(message: UiText) {
        _messages.tryEmit(message)
    }

    /**
     * Turns encryption on only after the key backup is saved, so nothing is sealed with an
     * unrecoverable key.
     */
    fun backUpEncryptionKey(passphrase: String, hint: String, enableEncryption: Boolean) {
        val chatId = currentDrive.value?.chatId ?: return
        _keyBackupWorking.value = true

        viewModelScope.launch {
            val result = try {
                keyBackupRepository.createBackup(
                    chatId,
                    passphrase.toCharArray(),
                    hint.takeIf { it.isNotBlank() }
                )
            } finally {
                _keyBackupWorking.value = false
            }

            when (result) {
                is AppResult.Success -> {
                    if (enableEncryption) channelRepository.setEncryptUploads(chatId, true)
                    _messages.tryEmit(UiText.Resource(Res.string.message_key_backup_saved))
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    /** Only callable once a key backup exists. */
    fun enableEncryption() = setEncryptUploads(true)

    fun disableEncryption() = setEncryptUploads(false)

    private fun setEncryptUploads(encrypt: Boolean) {
        val chatId = currentDrive.value?.chatId ?: return
        viewModelScope.launch { channelRepository.setEncryptUploads(chatId, encrypt) }
    }

    private val _keyHint = MutableStateFlow<KeyHint>(KeyHint.Unknown)
    val keyHint: StateFlow<KeyHint> = _keyHint.asStateFlow()
    private var keyHintJob: Job? = null

    fun loadKeyHint() {
        val chatId = currentDrive.value?.chatId ?: return
        keyHintJob?.cancel()
        _keyHint.value = KeyHint.Loading

        keyHintJob = viewModelScope.launch {
            _keyHint.value = when (val result = keyBackupRepository.backupHint(chatId)) {
                is AppResult.Success -> KeyHint.Loaded(result.value)
                is AppResult.Failure -> {
                    if (result.error == AppError.NotFound) KeyHint.Missing else KeyHint.Failed
                }
            }
        }
    }

    fun restoreEncryptionKey(passphrase: String, enableEncryption: Boolean = false) {
        val chatId = currentDrive.value?.chatId ?: return
        _keyBackupWorking.value = true

        viewModelScope.launch {
            val result = try {
                keyBackupRepository.restore(chatId, passphrase.toCharArray())
            } finally {
                _keyBackupWorking.value = false
            }

            when (result) {
                is AppResult.Success -> {
                    if (result.value) {
                        if (enableEncryption) channelRepository.setEncryptUploads(chatId, true)
                        _messages.tryEmit(UiText.Resource(Res.string.message_key_restored))
                        syncRepository.fullResync()
                    } else {
                        _messages.tryEmit(UiText.Resource(Res.string.message_wrong_passphrase))
                    }
                }

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    val reclaimableBytes: StateFlow<Long> = fileRepository.observeReclaimableBytes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private val _deleteConsentRequests = MutableSharedFlow<DeleteConsentRequest>(extraBufferCapacity = 1)
    val deleteConsentRequests = _deleteConsentRequests.asSharedFlow()

    val indexedSoFar: StateFlow<Int> = syncRepository.indexedSoFar
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun reportNothingToFree() {
        _messages.tryEmit(UiText.Resource(Res.string.settings_free_up_none))
    }

    fun freeUpSpace() {
        if (!fileRepository.needsLocalCopyConsent()) {
            spaceCleanupScheduler.freeUpSpace()
            _messages.tryEmit(UiText.Resource(Res.string.settings_free_up_space_started))
            return
        }

        viewModelScope.launch {
            when (val result = fileRepository.freeUpSpace()) {
                is AppResult.Success -> {
                    val consent = result.value.consentRequest

                    if (consent != null) {
                        _deleteConsentRequests.tryEmit(consent)
                    } else {
                        _messages.tryEmit(
                            if (result.value.deletedCount == 0) {
                                UiText.Resource(Res.string.settings_nothing_to_remove)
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

    fun clearCache() {
        viewModelScope.launch {
            cacheRepository.clearAll()
            _messages.tryEmit(UiText.Resource(Res.string.message_cache_cleared))
        }
    }

    fun clearThumbnails() {
        viewModelScope.launch {
            cacheRepository.clearThumbnails()
            _messages.tryEmit(UiText.Resource(Res.string.message_thumbnails_cleared))
        }
    }

    fun checkForUpdates() {
        if (_updateState.value is UpdateState.Checking) return

        viewModelScope.launch {
            _updateState.value = UpdateState.Checking

            val release = updateChecker.newerRelease().getOrElse {
                _messages.tryEmit(UiText.Resource(Res.string.about_update_check_failed))
                _updateState.value = UpdateState.Idle
                return@launch
            }

            settingsRepository.update { it.copy(notifiedUpdateVersion = release?.version ?: "") }
            settingsRepository.update { it.copy(lastUpdateCheckAt = System.currentTimeMillis()) }

            _updateState.value = if (release == null) {
                _messages.tryEmit(UiText.Resource(Res.string.about_no_update))
                UpdateState.Idle
            } else {
                UpdateState.Available(release)
            }
        }
    }

    fun dismissUpdate() {
        _updateState.value = UpdateState.Idle
    }

    fun shareDebugLog() {
        viewModelScope.launch {
            val log = withContext(Dispatchers.IO) { debugLogRecorder.export() }

            if (log == null) {
                _messages.tryEmit(UiText.Resource(Res.string.settings_debug_log_empty))
            } else {
                _shareRequests.tryEmit(ShareRequest(listOf(log.absolutePath), "text/plain"))
            }
        }
    }

    fun resync() {
        viewModelScope.launch {
            when (val result = syncRepository.fullResync()) {
                is AppResult.Success -> _messages.tryEmit(
                    if (result.value.lockedFiles > 0) {
                        UiText.PluralResource(Res.plurals.rebuild_locked_files, result.value.lockedFiles,
                            result.value.lockedFiles
                        )
                    } else {
                        UiText.Resource(Res.string.message_rebuild_done,
                            result.value.inserted,
                            result.value.updated,
                            result.value.detachedFromRemote
                        )
                    }
                )

                is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
            }
        }
    }

    private val _loggingOut = MutableStateFlow(false)
    val loggingOut: StateFlow<Boolean> = _loggingOut.asStateFlow()

    fun logout(onLoggedOut: () -> Unit) {
        if (_loggingOut.value) return
        _loggingOut.value = true

        viewModelScope.launch {
            try {
                when (val result = telegramAuthRepository.logout()) {
                    is AppResult.Success -> {
                        withContext(NonCancellable) {
                            localDataWiper.wipe()
                            settingsRepository.clearTelegramCredentials()
                            settingsRepository.update {
                                it.copy(
                                    onboardingComplete = false,
                                    storageChatId = null,
                                    backupFolders = emptySet()
                                )
                            }
                        }

                        onLoggedOut()
                    }

                    is AppResult.Failure -> _messages.tryEmit(result.error.toUiText())
                }
            } finally {
                _loggingOut.value = false
            }
        }
    }
}
