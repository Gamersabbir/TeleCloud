package com.sabbirtop111.sabbircloud.presentation.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.core.security.vault.Bip39Phrase
import com.sabbirtop111.sabbircloud.core.security.vault.VaultGateStatus
import com.sabbirtop111.sabbircloud.core.security.vault.VaultRecoveryService
import com.sabbirtop111.sabbircloud.presentation.platform.VaultBiometric
import com.sabbirtop111.sabbircloud.core.security.vault.VaultPinGate
import com.sabbirtop111.sabbircloud.core.security.vault.VaultPinPolicy
import com.sabbirtop111.sabbircloud.core.security.vault.VaultSetupResult
import com.sabbirtop111.sabbircloud.core.security.vault.VaultUnlockResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class VaultMode {
    SETUP_ENTER,
    SETUP_CONFIRM,
    UNLOCK,
    UNLOCKED,
    RESTORE_PHRASE
}

enum class VaultError {
    PIN_TOO_SHORT,
    PIN_MISMATCH,
    WRONG_PIN,
    CORRUPT,
    UNAVAILABLE,
    RESTORE_INVALID,
    RESTORE_NOT_FOUND
}

data class VaultUiState(
    val loading: Boolean = true,
    val mode: VaultMode = VaultMode.UNLOCK,
    val pin: String = "",
    val error: VaultError? = null,
    val lockedRemainingMs: Long = 0L,
    val busy: Boolean = false,
    val setupExists: Boolean = false,
    val recoveryReady: Boolean = false,
    val biometricReady: Boolean = false,
    val phraseWords: List<String> = emptyList(),
    val phraseBusy: Boolean = false,
    val restoreInput: String = "",
    val restoreBusy: Boolean = false,
    val restoringSetup: Boolean = false
)

/**
 * Step 2 vault state machine: PIN setup, PIN unlock, persistent lockout countdown and
 * lock-on-background. File operations and recovery are later steps.
 */
class VaultViewModel(
    private val gate: VaultPinGate,
    private val recoveryService: VaultRecoveryService
) : ViewModel() {

    private val _uiState = MutableStateFlow(VaultUiState())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private var pendingPin: CharArray? = null
    private var restoredMasterKey: ByteArray? = null
    private var restoredChatId: Long = 0L

    init {
        loadGateState()
    }

    fun setScreenVisible(visible: Boolean) {
        gate.setScreenVisible(visible)
    }

    fun onDigit(digit: Int) {
        if (digit !in 0..9) return
        _uiState.update { state ->
            if (!state.canEditPin()) {
                state
            } else if (state.pin.length >= VaultPinPolicy.MAX_LENGTH) {
                state
            } else {
                state.copy(pin = state.pin + digit, error = null)
            }
        }
    }

    fun onBackspace() {
        _uiState.update { state ->
            if (!state.canEditPin() || state.pin.isEmpty()) {
                state
            } else {
                state.copy(pin = state.pin.dropLast(1))
            }
        }
    }

    fun submit() {
        val state = _uiState.value
        if (state.loading || state.busy || state.mode == VaultMode.UNLOCKED ||
            state.lockedRemainingMs > 0L
        ) {
            return
        }

        if (state.mode == VaultMode.RESTORE_PHRASE) {
            submitRestore()
            return
        }

        val pinChars = state.pin.toCharArray()
        val valid = VaultPinPolicy.isValid(pinChars)
        if (!valid) {
            pinChars.fill(0.toChar())
            _uiState.update { it.copy(error = VaultError.PIN_TOO_SHORT) }
            return
        }

        when (state.mode) {
            VaultMode.SETUP_ENTER -> {
                pendingPin?.fill(0.toChar())
                pendingPin = pinChars
                _uiState.update {
                    it.copy(mode = VaultMode.SETUP_CONFIRM, pin = "", error = null)
                }
            }

            VaultMode.SETUP_CONFIRM -> {
                val first = pendingPin
                if (first == null) {
                    pinChars.fill(0.toChar())
                    restartSetup()
                    return
                }

                val matches = first.contentEquals(pinChars)
                if (!matches) {
                    pinChars.fill(0.toChar())
                    _uiState.update { it.copy(pin = "", error = VaultError.PIN_MISMATCH) }
                    return
                }

                val pinToSetup = pinChars.copyOf()
                pinChars.fill(0.toChar())
                val wasRestoring = restoredMasterKey != null
                val masterToRestore = restoredMasterKey
                val chatIdToRestore = restoredChatId
                _uiState.update { it.copy(busy = true, pin = "", error = null) }
                viewModelScope.launch(Dispatchers.Default) {
                    val result = if (masterToRestore != null) {
                        gate.restoreWithMasterKey(masterToRestore, pinToSetup, chatIdToRestore)
                    } else {
                        gate.setup(pinToSetup)
                    }
                    pinToSetup.fill(0.toChar())
                    withContext(Dispatchers.Main) {
                        clearPendingPin()
                        clearRestoredKey()
                        when (result) {
                            is VaultSetupResult.Success -> _uiState.update {
                                it.copy(
                                    mode = VaultMode.UNLOCKED,
                                    busy = false,
                                    setupExists = true,
                                    recoveryReady = wasRestoring || it.recoveryReady,
                                    restoringSetup = false,
                                    lockedRemainingMs = 0L,
                                    error = null
                                )
                            }
                            VaultSetupResult.AlreadySetUp -> _uiState.update {
                                it.copy(
                                    mode = VaultMode.UNLOCK,
                                    busy = false,
                                    setupExists = true
                                )
                            }
                            VaultSetupResult.InvalidPin -> _uiState.update {
                                it.copy(busy = false, error = VaultError.PIN_TOO_SHORT)
                            }
                            VaultSetupResult.Unavailable -> _uiState.update {
                                it.copy(busy = false, error = VaultError.UNAVAILABLE)
                            }
                        }
                    }
                }
            }

            VaultMode.UNLOCK -> {
                _uiState.update { it.copy(busy = true, pin = "", error = null) }
                viewModelScope.launch(Dispatchers.Default) {
                    val result = gate.unlock(pinChars)
                    pinChars.fill(0.toChar())
                    withContext(Dispatchers.Main) {
                        when (result) {
                            is VaultUnlockResult.Success -> _uiState.update {
                                it.copy(
                                    mode = VaultMode.UNLOCKED,
                                    busy = false,
                                    setupExists = true,
                                    lockedRemainingMs = 0L,
                                    error = null
                                )
                            }
                            is VaultUnlockResult.WrongPin -> _uiState.update {
                                it.copy(
                                    busy = false,
                                    setupExists = true,
                                    lockedRemainingMs = result.retryAfterMs,
                                    error = VaultError.WRONG_PIN
                                )
                            }
                            is VaultUnlockResult.Locked -> _uiState.update {
                                it.copy(
                                    busy = false,
                                    setupExists = true,
                                    lockedRemainingMs = result.retryAfterMs,
                                    error = null
                                )
                            }
                            VaultUnlockResult.InvalidPin -> _uiState.update {
                                it.copy(busy = false, error = VaultError.PIN_TOO_SHORT)
                            }
                            VaultUnlockResult.NotSetUp -> _uiState.update {
                                it.copy(
                                    mode = VaultMode.SETUP_ENTER,
                                    busy = false,
                                    setupExists = false
                                )
                            }
                            VaultUnlockResult.CorruptState -> _uiState.update {
                                it.copy(busy = false, error = VaultError.CORRUPT)
                            }
                            VaultUnlockResult.Unavailable -> _uiState.update {
                                it.copy(busy = false, error = VaultError.UNAVAILABLE)
                            }
                        }
                    }
                }
            }

            VaultMode.UNLOCKED -> Unit
            VaultMode.RESTORE_PHRASE -> Unit
        }
    }

    fun restartSetup() {
        clearPendingPin()
        clearRestoredKey()
        _uiState.update {
            it.copy(
                mode = VaultMode.SETUP_ENTER,
                pin = "",
                error = null,
                setupExists = false,
                restoringSetup = false
            )
        }
    }

    fun startRestore() {
        val state = _uiState.value
        if (state.loading || state.setupExists) return
        _uiState.update {
            it.copy(mode = VaultMode.RESTORE_PHRASE, restoreInput = "", error = null)
        }
    }

    fun onRestoreInputChange(value: String) {
        _uiState.update { it.copy(restoreInput = value, error = null) }
    }

    fun cancelRestore() {
        _uiState.update {
            it.copy(
                mode = VaultMode.SETUP_ENTER,
                restoreInput = "",
                error = null,
                restoringSetup = false
            )
        }
    }

    /** Forgot-PIN path: wipe the local state, then restore from the recovery phrase. */
    fun startForgotPinRestore() {
        val state = _uiState.value
        if (state.mode != VaultMode.UNLOCK || !state.recoveryReady) return
        gate.wipeLocalState()
        clearRestoredKey()
        _uiState.update {
            it.copy(
                mode = VaultMode.RESTORE_PHRASE,
                pin = "",
                error = null,
                setupExists = false,
                restoreInput = "",
                restoringSetup = false
            )
        }
    }

    fun submitRestore() {
        val state = _uiState.value
        if (state.mode != VaultMode.RESTORE_PHRASE || state.restoreBusy) return

        val words = Bip39Phrase.normalize(state.restoreInput)
        if (!Bip39Phrase.isValid(words)) {
            _uiState.update { it.copy(error = VaultError.RESTORE_INVALID) }
            return
        }

        _uiState.update { it.copy(restoreBusy = true, error = null) }
        viewModelScope.launch(Dispatchers.Default) {
            val phraseChars = Bip39Phrase.phraseToCharArray(words)
            val found = try {
                recoveryService.findVaultKey(phraseChars, gate.vaultChatId())
            } catch (_: Exception) {
                null
            } finally {
                phraseChars.fill(0.toChar())
            }
            withContext(Dispatchers.Main) {
                if (found == null) {
                    _uiState.update {
                        it.copy(restoreBusy = false, error = VaultError.RESTORE_NOT_FOUND)
                    }
                } else {
                    restoredMasterKey = found.masterKey
                    restoredChatId = found.chatId
                    _uiState.update {
                        it.copy(
                            mode = VaultMode.SETUP_ENTER,
                            restoreBusy = false,
                            restoreInput = "",
                            restoringSetup = true,
                            error = null
                        )
                    }
                }
            }
        }
    }

    fun startRecoverySetup() {
        val state = _uiState.value
        if (state.mode != VaultMode.UNLOCKED || state.recoveryReady || state.phraseBusy) return
        _uiState.update { it.copy(phraseWords = Bip39Phrase.generate(), error = null) }
    }

    fun cancelRecoverySetup() {
        val state = _uiState.value
        if (state.phraseBusy) return
        _uiState.update { it.copy(phraseWords = emptyList(), error = null) }
    }

    fun confirmRecoverySaved() {
        val state = _uiState.value
        val words = state.phraseWords
        if (words.isEmpty() || state.phraseBusy) return

        val masterKey = gate.masterKeyCopyForBackup()
        if (masterKey == null) {
            _uiState.update { it.copy(error = VaultError.UNAVAILABLE) }
            return
        }

        _uiState.update { it.copy(phraseBusy = true, error = null) }
        viewModelScope.launch(Dispatchers.Default) {
            val phraseChars = Bip39Phrase.phraseToCharArray(words)
            val result = try {
                recoveryService.createVaultBackup(masterKey, phraseChars)
            } catch (_: Exception) {
                AppResult.Failure(com.sabbirtop111.sabbircloud.core.common.AppError.Unknown(null))
            } finally {
                phraseChars.fill(0.toChar())
                masterKey.fill(0)
            }
            withContext(Dispatchers.Main) {
                if (result is AppResult.Success) {
                    val ready = gate.markRecoveryReady(result.value)
                    _uiState.update {
                        it.copy(
                            phraseBusy = false,
                            phraseWords = emptyList(),
                            recoveryReady = ready || it.recoveryReady,
                            error = if (ready) null else VaultError.UNAVAILABLE
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(phraseBusy = false, error = VaultError.UNAVAILABLE)
                    }
                }
            }
        }
    }

    fun enrollBiometric(biometric: VaultBiometric, title: String, subtitle: String) {
        val state = _uiState.value
        if (state.mode != VaultMode.UNLOCKED || state.biometricReady ||
            !biometric.isSupported
        ) {
            return
        }
        val masterKey = gate.masterKeyCopyForBackup() ?: return
        biometric.encapsulate(masterKey, title, subtitle) { sealed ->
            masterKey.fill(0)
            if (sealed != null && gate.storeBiometricSealed(sealed)) {
                _uiState.update { it.copy(biometricReady = true) }
            }
            sealed?.fill(0)
        }
    }

    fun unlockWithBiometric(biometric: VaultBiometric, title: String, subtitle: String) {
        val state = _uiState.value
        if (state.mode != VaultMode.UNLOCK || state.busy || state.lockedRemainingMs > 0L ||
            !biometric.isSupported
        ) {
            return
        }
        val sealed = gate.biometricSealed() ?: return
        biometric.decapsulate(sealed, title, subtitle) { key ->
            sealed.fill(0)
            if (key == null) return@decapsulate
            _uiState.update { it.copy(busy = true, error = null) }
            viewModelScope.launch(Dispatchers.Default) {
                val result = gate.unlockWithMasterKey(key)
                key.fill(0)
                withContext(Dispatchers.Main) {
                    when (result) {
                        is VaultUnlockResult.Success -> _uiState.update {
                            it.copy(
                                mode = VaultMode.UNLOCKED,
                                busy = false,
                                lockedRemainingMs = 0L,
                                error = null
                            )
                        }
                        is VaultUnlockResult.Locked -> _uiState.update {
                            it.copy(
                                busy = false,
                                lockedRemainingMs = result.retryAfterMs,
                                error = null
                            )
                        }
                        else -> _uiState.update { it.copy(busy = false) }
                    }
                }
            }
        }
    }

    fun lock() {
        gate.lock()
        clearRestoredKey()
        _uiState.update { state ->
            if (state.mode == VaultMode.UNLOCKED || state.setupExists) {
                state.copy(
                    mode = VaultMode.UNLOCK,
                    pin = "",
                    busy = false,
                    error = null,
                    phraseWords = emptyList(),
                    restoreInput = "",
                    restoringSetup = false
                )
            } else {
                state.copy(
                    pin = "",
                    busy = false,
                    phraseWords = emptyList(),
                    restoreInput = "",
                    restoringSetup = false
                )
            }
        }
    }

    fun refreshLockState() {
        loadGateState()
    }

    fun tickCountdown(elapsedMs: Long) {
        _uiState.update { state ->
            val remaining = (state.lockedRemainingMs - elapsedMs).coerceAtLeast(0L)
            state.copy(
                lockedRemainingMs = remaining,
                error = if (remaining == 0L) null else state.error
            )
        }
    }

    override fun onCleared() {
        gate.setScreenVisible(false)
        gate.lock()
        clearPendingPin()
        clearRestoredKey()
        super.onCleared()
    }

    private fun clearRestoredKey() {
        restoredMasterKey?.fill(0)
        restoredMasterKey = null
        restoredChatId = 0L
    }

    private fun loadGateState() {
        viewModelScope.launch(Dispatchers.Default) {
            val unlocked = gate.activeSession() != null
            val status = gate.status()
            val remaining = if (status == VaultGateStatus.READY && !unlocked) {
                gate.remainingLockMs()
            } else {
                0L
            }
            val recoveryReady = gate.recoveryReady()
            val biometricReady = gate.biometricReady()
            withContext(Dispatchers.Main) {
                _uiState.update { state ->
                    when {
                        unlocked -> state.copy(
                            loading = false,
                            mode = VaultMode.UNLOCKED,
                            busy = false,
                            setupExists = true,
                            recoveryReady = recoveryReady,
                            biometricReady = biometricReady,
                            lockedRemainingMs = 0L,
                            pin = ""
                        )
                        status == VaultGateStatus.NOT_SET_UP -> state.copy(
                            loading = false,
                            mode = VaultMode.SETUP_ENTER,
                            busy = false,
                            setupExists = false,
                            lockedRemainingMs = 0L,
                            pin = "",
                            error = null
                        )
                        status == VaultGateStatus.CORRUPT -> state.copy(
                            loading = false,
                            mode = VaultMode.UNLOCK,
                            busy = false,
                            setupExists = true,
                            lockedRemainingMs = 0L,
                            pin = "",
                            error = VaultError.CORRUPT
                        )
                        status == VaultGateStatus.UNAVAILABLE -> state.copy(
                            loading = false,
                            mode = VaultMode.UNLOCK,
                            busy = false,
                            lockedRemainingMs = 0L,
                            pin = "",
                            error = VaultError.UNAVAILABLE
                        )
                        else -> state.copy(
                            loading = false,
                            mode = VaultMode.UNLOCK,
                            busy = false,
                            setupExists = true,
                            recoveryReady = recoveryReady,
                            biometricReady = biometricReady,
                            lockedRemainingMs = remaining,
                            pin = ""
                        )
                    }
                }
            }
        }
    }

    private fun clearPendingPin() {
        pendingPin?.fill(0.toChar())
        pendingPin = null
    }

    private fun VaultUiState.canEditPin(): Boolean =
        !loading && !busy && mode != VaultMode.UNLOCKED && lockedRemainingMs <= 0L
}
