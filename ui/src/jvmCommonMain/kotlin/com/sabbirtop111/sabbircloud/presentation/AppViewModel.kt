package com.sabbirtop111.sabbircloud.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.core.common.SafeLog
import com.sabbirtop111.sabbircloud.core.security.AppLockManager
import com.sabbirtop111.sabbircloud.core.telegram.TelegramAuthState
import com.sabbirtop111.sabbircloud.core.transfer.DamagedUploads
import com.sabbirtop111.sabbircloud.core.update.AppRelease
import com.sabbirtop111.sabbircloud.core.update.UpdateChecker
import com.sabbirtop111.sabbircloud.core.update.UpdateNotices
import com.sabbirtop111.sabbircloud.data.repository.LocalDataWiper
import com.sabbirtop111.sabbircloud.domain.model.BackupTrigger
import com.sabbirtop111.sabbircloud.domain.model.LayoutDensity
import com.sabbirtop111.sabbircloud.domain.repository.BackupRepository
import com.sabbirtop111.sabbircloud.domain.repository.ChannelRepository
import com.sabbirtop111.sabbircloud.domain.repository.SettingsRepository
import com.sabbirtop111.sabbircloud.domain.repository.SyncRepository
import com.sabbirtop111.sabbircloud.domain.repository.TelegramAuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import com.sabbirtop111.sabbircloud.presentation.platform.PowerSaveMonitor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

class AppViewModel(
    private val settingsRepository: SettingsRepository,
    private val telegramAuthRepository: TelegramAuthRepository,
    private val syncRepository: SyncRepository,
    private val backupRepository: BackupRepository,
    private val channelRepository: ChannelRepository,
    private val appLockManager: AppLockManager,
    private val localDataWiper: LocalDataWiper,
    private val updateChecker: UpdateChecker,
    private val damagedUploads: DamagedUploads,
    private val powerSaveMonitor: PowerSaveMonitor,
    private val updateNotices: UpdateNotices
) : ViewModel() {

    val damagedUploadNames: StateFlow<List<String>> = damagedUploads.pending

    private val _sessionBroken = MutableStateFlow(false)
    val sessionBroken: StateFlow<Boolean> = _sessionBroken.asStateFlow()

    private val _sessionRevoked = MutableStateFlow(false)
    val sessionRevoked: StateFlow<Boolean> = _sessionRevoked.asStateFlow()

    private val _driveMissing = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val driveMissing = _driveMissing.asSharedFlow()

    private val _pendingUpdate = MutableStateFlow<AppRelease?>(null)
    val pendingUpdate: StateFlow<AppRelease?> = _pendingUpdate.asStateFlow()

    private val _forcedUpdate = MutableStateFlow<AppRelease?>(null)
    val forcedUpdate: StateFlow<AppRelease?> = _forcedUpdate.asStateFlow()
    private var updateCheckedThisSession = false

    private val _switchingDrive = MutableStateFlow(false)
    val switchingDrive: StateFlow<Boolean> = _switchingDrive.asStateFlow()

    @Volatile
    private var driveReady = false

    private var following: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val glassPaused: Flow<Boolean> = settingsRepository.preferences
        .map { it.liquidGlass && it.liquidGlassBatterySaver }
        .distinctUntilChanged()
        .flatMapLatest { watch -> if (watch) powerSaveMonitor.powerSaving else flowOf(false) }

    val uiState: StateFlow<AppUiState> = combine(
        settingsRepository.preferences,
        appLockManager.locked,
        glassPaused
    ) { prefs, locked, paused ->
        AppUiState(
            loading = false,
            onboardingComplete = prefs.onboardingComplete,
            theme = prefs.theme,
            language = prefs.language,
            themeColor = prefs.themeColor,
            themeStyle = prefs.themeStyle,
            pureBlack = prefs.pureBlack,
            liquidGlass = prefs.liquidGlass && !paused,
            compactLayout = prefs.layoutDensity == LayoutDensity.COMPACT,
            locked = locked
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        SafeLog.e(TAG, "UI state flow failed", error)
        emit(AppUiState())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState())

    init {
        viewModelScope.launch {
            try {
                appLockManager.onAppStarted()
                backupRepository.refreshActiveSessions()
                val started = telegramAuthRepository.startFromStoredCredentials()
                if (started is AppResult.Failure) _sessionBroken.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                SafeLog.e(TAG, "Session start failed", e)
            }
        }

        checkForUpdate()

        updateNotices.found
            .onEach { release ->
                _forcedUpdate.value = release
                _pendingUpdate.value = release
            }
            .catch { error ->
                if (error is CancellationException) throw error
                SafeLog.e(TAG, "Update notices failed", error)
            }
            .launchIn(viewModelScope)

        telegramAuthRepository.sessionRevoked
            .onEach { if (uiState.value.onboardingComplete) _sessionRevoked.value = true }
            .catch { error ->
                if (error is CancellationException) throw error
                SafeLog.e(TAG, "Session revoked observation failed", error)
            }
            .launchIn(viewModelScope)

        combine(telegramAuthRepository.authState, uiState) { auth, ui ->
            !ui.loading && ui.onboardingComplete && auth == TelegramAuthState.WaitingForPhoneNumber
        }
            .filter { it }
            .onEach { _sessionRevoked.value = true }
            .catch { error ->
                if (error is CancellationException) throw error
                SafeLog.e(TAG, "Auth observation failed", error)
            }
            .launchIn(viewModelScope)

        combine(
            telegramAuthRepository.authState.map { it == TelegramAuthState.Ready },
            uiState.map { it.onboardingComplete }
        ) { ready, onboarded -> ready && onboarded }
            .distinctUntilChanged()
            .onEach { ready ->
                try {
                    if (!ready) {
                        driveReady = false
                        stopFollowing()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    SafeLog.e(TAG, "Drive readiness reset failed", e)
                }
            }
            .filter { it }
            .onEach {
                try {
                    channelRepository.refreshKnown()

                    if (channelRepository.activeDriveMissing()) {
                        _driveMissing.tryEmit(Unit)
                        return@onEach
                    }

                    driveReady = true
                    syncRepository.syncOnStart()
                    catchUpBackup()
                    viewModelScope.launch {
                        try {
                            syncRepository.catchUpWithRemote()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Throwable) {
                            SafeLog.e(TAG, "Remote catch-up failed", e)
                        }
                    }
                    startFollowing()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    SafeLog.e(TAG, "Drive start sync failed", e)
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                SafeLog.e(TAG, "Drive observation failed", error)
            }
            .launchIn(viewModelScope)
    }

    /** Folders live with each drive, so the check has to ask every channel. */
    private suspend fun catchUpBackup() {
        val channels = channelRepository.observeChannels().first()
        if (channels.all { it.backingUpFolders.isEmpty() }) return
        backupRepository.startBackup(BackupTrigger.SCHEDULED)
    }

    fun onAppStopped() {
        appLockManager.onAppStopped()
        stopFollowing()
    }

    fun onAppStarted() {
        viewModelScope.launch {
            try {
                appLockManager.onAppStarted()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                SafeLog.e(TAG, "App start (lock) failed", e)
            }
        }
        if (driveReady) {
            viewModelScope.launch {
                try {
                    syncRepository.catchUpWithRemote()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    SafeLog.e(TAG, "App start catch-up failed", e)
                }
            }
            startFollowing()
        }
    }

    private fun startFollowing() {
        if (following?.isActive == true) return
        following = viewModelScope.launch {
            try {
                syncRepository.followRemoteChanges()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                SafeLog.e(TAG, "Following remote changes failed", e)
            }
        }
    }

    private fun stopFollowing() {
        following?.cancel()
        following = null
    }

    /**
     * Runs at startup at most once an hour ([force] is for the notification tap, which
     * asks again right away); the anonymous GitHub API quota is shared per IP, so opening
     * the app must not spend it every time. A newer release is always exposed as [forcedUpdate] so the app
     * blocks the old build until it is updated; [pendingUpdate] additionally drives the
     * dismissible dialog, honouring the skipped version like before. A failed check
     * (offline, GitHub unreachable) leaves the app usable until the next cold start.
     */
    fun checkForUpdate(force: Boolean = false) {
        viewModelScope.launch {
          try {
            val prefs = settingsRepository.preferences.first()
            if (!prefs.onboardingComplete) return@launch
            if (!force && updateCheckedThisSession) return@launch
            val elapsed = System.currentTimeMillis() - prefs.lastUpdateCheckAt
            if (!force && prefs.lastUpdateCheckAt > 0 && elapsed < UPDATE_CHECK_INTERVAL_MS) {
                return@launch
            }
            updateCheckedThisSession = true

            val release = updateChecker.newerRelease().getOrElse { return@launch }
            settingsRepository.update { it.copy(lastUpdateCheckAt = System.currentTimeMillis()) }
            _forcedUpdate.value = release
            if (release?.version == prefs.skippedUpdateVersion) return@launch
            _pendingUpdate.value = release
          } catch (e: CancellationException) {
            throw e
          } catch (e: Throwable) {
            SafeLog.e(TAG, "Startup update check failed", e)
          }
        }
    }

    fun resetSession() {
        viewModelScope.launch {
            withContext(NonCancellable) {
                telegramAuthRepository.logout()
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

            _sessionBroken.value = false
            _sessionRevoked.value = false
            _forcedUpdate.value = null
            _pendingUpdate.value = null
            updateCheckedThisSession = false
        }
    }

    suspend fun openDrive(chatId: Long): Boolean {
        val target = channelRepository.observeChannels().first().firstOrNull { it.chatId == chatId }
        if (target == null || target.isActive) return false

        val indicator = viewModelScope.launch {
            delay(SWITCH_INDICATOR_DELAY_MS.milliseconds)
            _switchingDrive.value = true
        }

        return try {
            viewModelScope.launch { channelRepository.switchTo(chatId) }

            withTimeoutOrNull(SWITCH_TIMEOUT_MS.milliseconds) {
                settingsRepository.preferences.first { it.storageChatId == chatId }
            } != null
        } finally {
            indicator.cancel()
            _switchingDrive.value = false
        }
    }

    fun dismissUpdate() {
        _pendingUpdate.value = null
    }

    fun dismissDamagedUploads() = damagedUploads.dismiss()

    fun unlock() = appLockManager.unlock()

    private companion object {
        const val UPDATE_CHECK_INTERVAL_MS = 60L * 60 * 1000
        const val SWITCH_INDICATOR_DELAY_MS = 300L
        const val SWITCH_TIMEOUT_MS = 10_000L
        const val TAG = "AppViewModel"
    }
}
