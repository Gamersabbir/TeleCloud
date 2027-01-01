package com.sabbirtop111.sabbircloud.presentation.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.core.security.vault.Bip39Phrase
import com.sabbirtop111.sabbircloud.core.security.vault.VaultEntry
import com.sabbirtop111.sabbircloud.core.security.vault.VaultDecoyService
import com.sabbirtop111.sabbircloud.core.security.vault.VaultFileService
import com.sabbirtop111.sabbircloud.core.security.vault.VaultGateStatus
import java.io.File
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
    RESTORE_NOT_FOUND,
    FILE_OP_FAILED,
    DECOY_SAME_AS_REAL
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
    val restoringSetup: Boolean = false,
    val entries: List<VaultEntry> = emptyList(),
    val filesLoading: Boolean = false,
    val filesError: Boolean = false,
    val fileOpBusy: Boolean = false,
    val pendingAddPath: String? = null,
    val pendingAddName: String = "",
    val pendingAddSize: Long = 0L,
    val deleteOriginalChecked: Boolean = true,
    val openFilePath: String? = null,
    val openFileName: String = "",
    val openMime: String = "",
    val openBusy: Boolean = false,
    val renameEntryId: String? = null,
    val renameInput: String = "",
    val deleteEntryId: String? = null,
    val isDecoy: Boolean = false,
    val hasDecoy: Boolean = false,
    val showDecoySetup: Boolean = false,
    val decoyPinInput: String = "",
    val decoyPinConfirm: String = "",
    val decoyError: VaultError? = null,
    val showRemoveDecoy: Boolean = false
)

/**
 * Step 2 vault state machine: PIN setup, PIN unlock, persistent lockout countdown and
 * lock-on-background. File operations and recovery are later steps.
 */
class VaultViewModel(
    private val gate: VaultPinGate,
    private val recoveryService: VaultRecoveryService,
    private val fileService: VaultFileService,
    private val decoyService: VaultDecoyService
) : ViewModel() {

    private val _uiState = MutableStateFlow(VaultUiState())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private var pendingPin: CharArray? = null
    private var restoredMasterKey: ByteArray? = null
    private var restoredChatId: Long = 0L

    /** Own picker/share/biometric flows must not trigger an accidental vault lock. */
    @Volatile
    private var externalFlowUntilMs: Long = 0L

    init {
        loadGateState()
    }

    fun setScreenVisible(visible: Boolean) {
        gate.setScreenVisible(visible)
    }

    fun beginExternalFlow(durationMs: Long = 30_000L) {
        externalFlowUntilMs = System.currentTimeMillis() + durationMs
    }

    fun endExternalFlow() {
        externalFlowUntilMs = 0L
    }

    /** Lock on background, unless one of the vault's own external flows is running. */
    fun onAppBackgrounded() {
        if (System.currentTimeMillis() < externalFlowUntilMs) return
        lock()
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
                                    isDecoy = false,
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
                        if (result is VaultSetupResult.Success) loadFiles()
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
                                    isDecoy = result.session.decoy,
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
                        if (result is VaultUnlockResult.Success) loadFiles()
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
        decoyService.wipeAll()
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
        if (state.mode != VaultMode.UNLOCKED || state.isDecoy || state.recoveryReady ||
            state.phraseBusy
        ) {
            return
        }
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
        if (state.mode != VaultMode.UNLOCKED || state.isDecoy || state.biometricReady ||
            !biometric.isSupported
        ) {
            return
        }
        val masterKey = gate.masterKeyCopyForBackup() ?: return
        beginExternalFlow(20_000L)
        biometric.encapsulate(masterKey, title, subtitle) { sealed ->
            endExternalFlow()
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
        beginExternalFlow(20_000L)
        biometric.decapsulate(sealed, title, subtitle) { key ->
            endExternalFlow()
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
                                isDecoy = false,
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
                    if (result is VaultUnlockResult.Success) loadFiles()
                }
            }
        }
    }

    // ---------- Step 5: decoy PIN ----------

    fun openDecoySetup() {
        val state = _uiState.value
        if (state.mode != VaultMode.UNLOCKED || state.isDecoy || state.hasDecoy) return
        _uiState.update {
            it.copy(
                showDecoySetup = true,
                decoyPinInput = "",
                decoyPinConfirm = "",
                decoyError = null
            )
        }
    }

    fun onDecoyPinInput(value: String) {
        _uiState.update {
            it.copy(decoyPinInput = value.filter { ch -> ch.isDigit() }.take(64), decoyError = null)
        }
    }

    fun onDecoyPinConfirmInput(value: String) {
        _uiState.update {
            it.copy(decoyPinConfirm = value.filter { ch -> ch.isDigit() }.take(64), decoyError = null)
        }
    }

    fun cancelDecoySetup() {
        _uiState.update {
            it.copy(showDecoySetup = false, decoyPinInput = "", decoyPinConfirm = "", decoyError = null)
        }
    }

    fun confirmDecoySetup() {
        val state = _uiState.value
        if (!state.showDecoySetup || state.isDecoy || state.hasDecoy) return

        val pinChars = state.decoyPinInput.toCharArray()
        val confirmChars = state.decoyPinConfirm.toCharArray()
        try {
            if (!VaultPinPolicy.isValid(pinChars)) {
                _uiState.update { it.copy(decoyError = VaultError.PIN_TOO_SHORT) }
                return
            }
            if (!pinChars.contentEquals(confirmChars)) {
                _uiState.update { it.copy(decoyError = VaultError.PIN_MISMATCH) }
                return
            }
            if (gate.matchesRealPin(pinChars)) {
                _uiState.update { it.copy(decoyError = VaultError.DECOY_SAME_AS_REAL) }
                return
            }
            val saved = gate.setDecoyPin(pinChars)
            _uiState.update {
                if (saved) {
                    it.copy(
                        showDecoySetup = false,
                        hasDecoy = true,
                        decoyPinInput = "",
                        decoyPinConfirm = "",
                        decoyError = null
                    )
                } else {
                    it.copy(decoyError = VaultError.UNAVAILABLE)
                }
            }
        } finally {
            pinChars.fill(0.toChar())
            confirmChars.fill(0.toChar())
        }
    }

    fun requestRemoveDecoy() {
        val state = _uiState.value
        if (state.mode != VaultMode.UNLOCKED || state.isDecoy || !state.hasDecoy) return
        _uiState.update { it.copy(showRemoveDecoy = true) }
    }

    fun cancelRemoveDecoy() {
        _uiState.update { it.copy(showRemoveDecoy = false) }
    }

    fun confirmRemoveDecoy() {
        val state = _uiState.value
        if (state.isDecoy || !state.hasDecoy) return
        if (gate.clearDecoyPin()) {
            decoyService.wipeAll()
            _uiState.update { it.copy(showRemoveDecoy = false, hasDecoy = false) }
        } else {
            _uiState.update { it.copy(showRemoveDecoy = false) }
        }
    }

    // ---------- Step 4: vault files ----------

    fun loadFiles() {
        val state = _uiState.value
        if (state.filesLoading || !gate.isUnlocked()) return
        val masterKey = gate.masterKeyCopyForBackup() ?: return
        _uiState.update { it.copy(filesLoading = true, filesError = false) }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val decoy = gate.activeSession()?.decoy == true
                val decoyPresent = gate.hasDecoyPin()
                val loadedEntries = if (decoy) {
                    decoyService.loadIndex(masterKey).entries
                } else {
                    val chatId = fileService.ensureChatId(gate.vaultChatId())
                    if (chatId == null) {
                        withContext(Dispatchers.Main) {
                            _uiState.update { it.copy(filesLoading = false, filesError = true) }
                        }
                        return@launch
                    }
                    gate.setVaultChatId(chatId)
                    fileService.loadIndex(masterKey, chatId).entries
                }
                withContext(Dispatchers.Main) {
                    if (gate.isUnlocked()) {
                        _uiState.update {
                            it.copy(
                                filesLoading = false,
                                filesError = false,
                                isDecoy = decoy,
                                hasDecoy = decoyPresent,
                                entries = loadedEntries.sortedByDescending { e -> e.createdAtMs }
                            )
                        }
                    }
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                throw kotlinx.coroutines.CancellationException()
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(filesLoading = false, filesError = true) }
                }
            } finally {
                masterKey.fill(0)
            }
        }
    }

    fun onPickUnreadable() {
        _uiState.update { it.copy(filesError = true) }
    }

    fun prepareAdd(path: String) {
        val file = File(path)
        if (!file.isFile) {
            _uiState.update { it.copy(filesError = true) }
            return
        }
        _uiState.update {
            it.copy(
                pendingAddPath = path,
                pendingAddName = sanitizeVaultName(file.name),
                pendingAddSize = file.length(),
                deleteOriginalChecked = true,
                filesError = false
            )
        }
    }

    fun onPendingAddNameChange(value: String) {
        _uiState.update { it.copy(pendingAddName = value.take(MAX_VAULT_NAME_LENGTH)) }
    }

    fun onDeleteOriginalCheckedChange(checked: Boolean) {
        _uiState.update { it.copy(deleteOriginalChecked = checked) }
    }

    fun cancelAdd() {
        _uiState.update {
            it.copy(pendingAddPath = null, pendingAddName = "", pendingAddSize = 0L)
        }
    }

    fun confirmAdd() {
        val state = _uiState.value
        val path = state.pendingAddPath ?: return
        if (state.mode != VaultMode.UNLOCKED || state.fileOpBusy) return
        val masterKey = gate.masterKeyCopyForBackup() ?: return
        val displayName = sanitizeVaultName(state.pendingAddName).ifBlank { "vault-file" }
        _uiState.update { it.copy(fileOpBusy = true, filesError = false) }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val outcome = if (gate.activeSession()?.decoy == true) {
                    decoyService.addFile(
                        masterKey = masterKey,
                        sourcePath = path,
                        displayName = displayName,
                        mimeType = mimeTypeForName(displayName),
                        deleteOriginal = state.deleteOriginalChecked,
                        isUnlocked = { gate.isUnlocked() }
                    )
                } else {
                    val chatId = fileService.ensureChatId(gate.vaultChatId())
                    if (chatId == null) {
                        withContext(Dispatchers.Main) {
                            _uiState.update { it.copy(fileOpBusy = false, filesError = true) }
                        }
                        return@launch
                    }
                    gate.setVaultChatId(chatId)
                    fileService.addFile(
                        masterKey = masterKey,
                        chatId = chatId,
                        sourcePath = path,
                        displayName = displayName,
                        mimeType = mimeTypeForName(displayName),
                        deleteOriginal = state.deleteOriginalChecked,
                        isUnlocked = { gate.isUnlocked() }
                    )
                }
                withContext(Dispatchers.Main) {
                    _uiState.update { current ->
                        val committed = outcome as? VaultFileService.AddOutcome.Committed
                        current.copy(
                            fileOpBusy = false,
                            pendingAddPath = null,
                            pendingAddName = "",
                            pendingAddSize = 0L,
                            filesError = outcome is VaultFileService.AddOutcome.Failed,
                            entries = if (committed != null && gate.isUnlocked()) {
                                (current.entries + committed.entry)
                                    .sortedByDescending { e -> e.createdAtMs }
                            } else {
                                current.entries
                            }
                        )
                    }
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                throw kotlinx.coroutines.CancellationException()
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(fileOpBusy = false, filesError = true, pendingAddPath = null)
                    }
                }
            } finally {
                masterKey.fill(0)
            }
        }
    }

    fun openEntry(entry: VaultEntry) {
        val state = _uiState.value
        if (state.mode != VaultMode.UNLOCKED || state.fileOpBusy || state.openBusy) return
        val masterKey = gate.masterKeyCopyForBackup() ?: return
        _uiState.update { it.copy(openBusy = true, filesError = false) }
        viewModelScope.launch(Dispatchers.Default) {
            var preparedPath: String? = null
            try {
                preparedPath = if (gate.activeSession()?.decoy == true) {
                    decoyService.preparePreview(masterKey, entry)?.absolutePath
                } else {
                    val chatId = gate.vaultChatId() ?: fileService.ensureChatId(null)
                    if (chatId != null) {
                        fileService.preparePreview(masterKey, chatId, entry)?.absolutePath
                    } else {
                        null
                    }
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                throw kotlinx.coroutines.CancellationException()
            } catch (_: Exception) {
                preparedPath = null
            } finally {
                masterKey.fill(0)
            }
            withContext(Dispatchers.Main) {
                if (preparedPath != null && gate.isUnlocked()) {
                    _uiState.update {
                        it.copy(
                            openBusy = false,
                            openFilePath = preparedPath,
                            openFileName = entry.fileName,
                            openMime = entry.mimeType
                        )
                    }
                } else {
                    fileService.deleteTempFile(preparedPath)
                    _uiState.update { it.copy(openBusy = false, filesError = preparedPath == null) }
                }
            }
        }
    }

    fun closePreview() {
        val path = _uiState.value.openFilePath
        _uiState.update {
            it.copy(openFilePath = null, openFileName = "", openMime = "")
        }
        fileService.deleteTempFile(path)
    }

    fun exportEntry(entry: VaultEntry, share: (path: String, mimeType: String) -> Unit) {
        val state = _uiState.value
        if (state.mode != VaultMode.UNLOCKED || state.fileOpBusy) return
        val masterKey = gate.masterKeyCopyForBackup() ?: return
        _uiState.update { it.copy(fileOpBusy = true, filesError = false) }
        viewModelScope.launch(Dispatchers.Default) {
            var preparedPath: String? = null
            try {
                preparedPath = if (gate.activeSession()?.decoy == true) {
                    decoyService.prepareExport(masterKey, entry)?.absolutePath
                } else {
                    val chatId = gate.vaultChatId() ?: fileService.ensureChatId(null)
                    if (chatId != null) {
                        fileService.prepareExport(masterKey, chatId, entry)?.absolutePath
                    } else {
                        null
                    }
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                throw kotlinx.coroutines.CancellationException()
            } catch (_: Exception) {
                preparedPath = null
            } finally {
                masterKey.fill(0)
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(fileOpBusy = false, filesError = preparedPath == null) }
                if (preparedPath != null && gate.isUnlocked()) {
                    beginExternalFlow()
                    share(preparedPath, entry.mimeType)
                } else if (preparedPath != null) {
                    fileService.deleteTempFile(preparedPath)
                }
            }
        }
    }

    fun startRename(entry: VaultEntry) {
        val state = _uiState.value
        if (state.mode != VaultMode.UNLOCKED || state.fileOpBusy) return
        _uiState.update { it.copy(renameEntryId = entry.id, renameInput = entry.fileName) }
    }

    fun onRenameInputChange(value: String) {
        _uiState.update { it.copy(renameInput = value.take(MAX_VAULT_NAME_LENGTH)) }
    }

    fun cancelRename() {
        _uiState.update { it.copy(renameEntryId = null, renameInput = "") }
    }

    fun confirmRename() {
        val state = _uiState.value
        val entryId = state.renameEntryId ?: return
        val entry = state.entries.firstOrNull { it.id == entryId } ?: return
        if (state.fileOpBusy) return
        val newName = sanitizeVaultName(state.renameInput)
        if (newName.isBlank() || newName == entry.fileName) {
            cancelRename()
            return
        }
        val masterKey = gate.masterKeyCopyForBackup() ?: return
        _uiState.update { it.copy(fileOpBusy = true, filesError = false) }
        viewModelScope.launch(Dispatchers.Default) {
            var done = false
            try {
                done = if (gate.activeSession()?.decoy == true) {
                    decoyService.renameEntry(masterKey, entry, newName) { gate.isUnlocked() }
                } else {
                    val chatId = gate.vaultChatId() ?: fileService.ensureChatId(null)
                    chatId != null && fileService.renameEntry(
                    masterKey = masterKey,
                    chatId = chatId,
                    entry = entry,
                    newName = newName,
                        isUnlocked = { gate.isUnlocked() }
                    )
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                throw kotlinx.coroutines.CancellationException()
            } catch (_: Exception) {
                done = false
            } finally {
                masterKey.fill(0)
            }
            withContext(Dispatchers.Main) {
                _uiState.update { current ->
                    current.copy(
                        fileOpBusy = false,
                        filesError = !done && gate.isUnlocked(),
                        renameEntryId = null,
                        renameInput = "",
                        entries = if (done && gate.isUnlocked()) {
                            current.entries.map { existing ->
                                if (existing.id == entry.id) existing.copy(fileName = newName) else existing
                            }
                        } else {
                            current.entries
                        }
                    )
                }
            }
        }
    }

    fun requestDelete(entryId: String) {
        if (_uiState.value.fileOpBusy) return
        _uiState.update { it.copy(deleteEntryId = entryId) }
    }

    fun cancelDelete() {
        _uiState.update { it.copy(deleteEntryId = null) }
    }

    fun confirmDelete() {
        val state = _uiState.value
        val entryId = state.deleteEntryId ?: return
        val entry = state.entries.firstOrNull { it.id == entryId } ?: return
        if (state.fileOpBusy) return
        val masterKey = gate.masterKeyCopyForBackup() ?: return
        _uiState.update { it.copy(fileOpBusy = true, filesError = false) }
        viewModelScope.launch(Dispatchers.Default) {
            var done = false
            try {
                done = if (gate.activeSession()?.decoy == true) {
                    decoyService.deleteEntry(masterKey, entry)
                } else {
                    val chatId = gate.vaultChatId() ?: fileService.ensureChatId(null)
                    chatId != null && fileService.deleteEntry(masterKey, chatId, entry)
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                throw kotlinx.coroutines.CancellationException()
            } catch (_: Exception) {
                done = false
            } finally {
                masterKey.fill(0)
            }
            withContext(Dispatchers.Main) {
                val wasOpen = _uiState.value.openFileName == entry.fileName
                _uiState.update { current ->
                    current.copy(
                        fileOpBusy = false,
                        filesError = !done && gate.isUnlocked(),
                        deleteEntryId = null,
                        entries = if (done && gate.isUnlocked()) {
                            current.entries.filter { it.id != entry.id }
                        } else {
                            current.entries
                        },
                        openFilePath = if (done && wasOpen) null else current.openFilePath,
                        openFileName = if (done && wasOpen) "" else current.openFileName,
                        openMime = if (done && wasOpen) "" else current.openMime
                    )
                }
                if (done && wasOpen) fileService.deleteTempFile(state.openFilePath)
            }
        }
    }

    fun lock() {
        gate.lock()
        externalFlowUntilMs = 0L
        clearRestoredKey()
        viewModelScope.launch(Dispatchers.IO) { fileService.clearTempFiles() }
        _uiState.update { state ->
            if (state.mode == VaultMode.UNLOCKED || state.setupExists) {
                state.copy(
                    mode = VaultMode.UNLOCK,
                    pin = "",
                    busy = false,
                    error = null,
                    phraseWords = emptyList(),
                    restoreInput = "",
                    restoringSetup = false,
                    entries = emptyList(),
                    filesLoading = false,
                    filesError = false,
                    fileOpBusy = false,
                    pendingAddPath = null,
                    pendingAddName = "",
                    pendingAddSize = 0L,
                    openFilePath = null,
                    openFileName = "",
                    openMime = "",
                    openBusy = false,
                    renameEntryId = null,
                    renameInput = "",
                    deleteEntryId = null,
                    isDecoy = false,
                    showDecoySetup = false,
                    decoyPinInput = "",
                    decoyPinConfirm = "",
                    decoyError = null,
                    showRemoveDecoy = false
                )
            } else {
                state.copy(
                    pin = "",
                    busy = false,
                    phraseWords = emptyList(),
                    restoreInput = "",
                    restoringSetup = false,
                    entries = emptyList(),
                    filesLoading = false,
                    filesError = false,
                    fileOpBusy = false,
                    pendingAddPath = null,
                    pendingAddName = "",
                    pendingAddSize = 0L,
                    openFilePath = null,
                    openFileName = "",
                    openMime = "",
                    openBusy = false,
                    renameEntryId = null,
                    renameInput = "",
                    deleteEntryId = null,
                    isDecoy = false,
                    showDecoySetup = false,
                    decoyPinInput = "",
                    decoyPinConfirm = "",
                    decoyError = null,
                    showRemoveDecoy = false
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
        fileService.clearTempFiles()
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
            val decoySession = gate.activeSession()?.decoy == true
            val decoyPresent = gate.hasDecoyPin()
            withContext(Dispatchers.Main) {
                _uiState.update { state ->
                    when {
                        unlocked -> state.copy(
                            loading = false,
                            mode = VaultMode.UNLOCKED,
                            busy = false,
                            setupExists = true,
                            isDecoy = decoySession,
                            hasDecoy = decoyPresent,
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
                            isDecoy = false,
                            recoveryReady = recoveryReady,
                            biometricReady = biometricReady,
                            lockedRemainingMs = remaining,
                            pin = ""
                        )
                    }
                }
                if (unlocked) loadFiles()
            }
        }
    }

    private fun clearPendingPin() {
        pendingPin?.fill(0.toChar())
        pendingPin = null
    }

    private fun sanitizeVaultName(name: String): String =
        name.map { ch -> if (ch == '/' || ch == '\\' || ch.code < 32) '_' else ch }
            .joinToString("")
            .trim()
            .trimStart('.')

    private fun VaultUiState.canEditPin(): Boolean =
        !loading && !busy && mode != VaultMode.UNLOCKED && lockedRemainingMs <= 0L
}

private const val MAX_VAULT_NAME_LENGTH = 80

private fun mimeTypeForName(name: String): String {
    val ext = name.substringAfterLast('.', "").lowercase()
    return when (ext) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "mp4" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "mov" -> "video/quicktime"
        "mp3" -> "audio/mpeg"
        "pdf" -> "application/pdf"
        "txt" -> "text/plain"
        else -> "application/octet-stream"
    }
}
