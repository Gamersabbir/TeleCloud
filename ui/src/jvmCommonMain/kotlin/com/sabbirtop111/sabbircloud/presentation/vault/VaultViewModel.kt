package com.sabbirtop111.sabbircloud.presentation.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.core.security.vault.VaultGateStatus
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
    UNLOCKED
}

enum class VaultError {
    PIN_TOO_SHORT,
    PIN_MISMATCH,
    WRONG_PIN,
    CORRUPT,
    UNAVAILABLE
}

data class VaultUiState(
    val loading: Boolean = true,
    val mode: VaultMode = VaultMode.UNLOCK,
    val pin: String = "",
    val error: VaultError? = null,
    val lockedRemainingMs: Long = 0L,
    val busy: Boolean = false,
    val setupExists: Boolean = false
)

/**
 * Step 2 vault state machine: PIN setup, PIN unlock, persistent lockout countdown and
 * lock-on-background. File operations and recovery are later steps.
 */
class VaultViewModel(
    private val gate: VaultPinGate
) : ViewModel() {

    private val _uiState = MutableStateFlow(VaultUiState())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private var pendingPin: CharArray? = null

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
                _uiState.update { it.copy(busy = true, pin = "", error = null) }
                viewModelScope.launch(Dispatchers.Default) {
                    val result = gate.setup(pinToSetup)
                    pinToSetup.fill(0.toChar())
                    withContext(Dispatchers.Main) {
                        clearPendingPin()
                        when (result) {
                            is VaultSetupResult.Success -> _uiState.update {
                                it.copy(
                                    mode = VaultMode.UNLOCKED,
                                    busy = false,
                                    setupExists = true,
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
        }
    }

    fun restartSetup() {
        clearPendingPin()
        _uiState.update {
            it.copy(mode = VaultMode.SETUP_ENTER, pin = "", error = null, setupExists = false)
        }
    }

    fun lock() {
        gate.lock()
        _uiState.update { state ->
            if (state.mode == VaultMode.UNLOCKED || state.setupExists) {
                state.copy(
                    mode = VaultMode.UNLOCK,
                    pin = "",
                    busy = false,
                    error = null
                )
            } else {
                state.copy(pin = "", busy = false)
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
        super.onCleared()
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
            withContext(Dispatchers.Main) {
                _uiState.update { state ->
                    when {
                        unlocked -> state.copy(
                            loading = false,
                            mode = VaultMode.UNLOCKED,
                            busy = false,
                            setupExists = true,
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
