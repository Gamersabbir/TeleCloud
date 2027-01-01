package com.sabbirtop111.sabbircloud.core.security.vault

import java.security.SecureRandom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VaultGateStatus {
    NOT_SET_UP,
    READY,
    CORRUPT,
    UNAVAILABLE
}

/**
 * PIN verification and session gate for the real vault in this step.
 *
 * Backoff state is persisted inside the encrypted fixed-size vault state before it is relied on,
 * so closing the app cannot reset the attempt count or an active lockout. Locking wipes the
 * session master key immediately; nothing here retains a key copy for later index writes.
 */
class VaultPinGate(
    private val stateStore: VaultStateStore,
    private val keyring: VaultKeyring,
    private val clock: VaultClock = SystemVaultClock()
) {

    private val secureRandom = SecureRandom()

    @Volatile
    private var session: VaultSession? = null

    private val _screenVisible = MutableStateFlow(false)

    /** True while the vault screen is composed; the Android window uses it for FLAG_SECURE. */
    val screenVisible: StateFlow<Boolean> = _screenVisible.asStateFlow()

    fun setScreenVisible(visible: Boolean) {
        _screenVisible.value = visible
    }

    fun activeSession(): VaultSession? = session?.takeUnless { it.isLocked }

    fun isUnlocked(): Boolean = activeSession() != null

    @Synchronized
    fun status(): VaultGateStatus {
        val blob = try {
            stateStore.load()
        } catch (_: Exception) {
            return VaultGateStatus.UNAVAILABLE
        } ?: return VaultGateStatus.NOT_SET_UP

        return if (keyring.readState(blob) != null) {
            VaultGateStatus.READY
        } else {
            VaultGateStatus.CORRUPT
        }
    }

    /** Remaining lockout without making a PIN attempt; 0 when no lockout is active. */
    @Synchronized
    fun remainingLockMs(): Long {
        val blob = try {
            stateStore.load()
        } catch (_: Exception) {
            return 0L
        } ?: return 0L

        val state = keyring.readState(blob) ?: return 0L
        val (remainingMs, changed) = VaultBackoff.refresh(state, clock)
        if (changed) {
            try {
                stateStore.save(keyring.writeState(state))
            } catch (_: Exception) {
                // The in-memory remaining time is still correct for this call; the next
                // attempt or refresh will retry persisting it.
            }
        }
        return remainingMs
    }

    fun recoveryReady(): Boolean = loadState()?.recoveryReady ?: false

    fun biometricReady(): Boolean = loadState()?.biometricReady ?: false

    fun hasDecoyPin(): Boolean = loadState()?.decoyReady ?: false

    /** True when [pin] verifies against the real PIN slot. Never counts as a PIN attempt. */
    @Synchronized
    fun matchesRealPin(pin: CharArray): Boolean {
        if (!VaultPinPolicy.isValid(pin)) return false
        val state = loadState() ?: return false
        val key = keyring.tryUnlockRealMasterKey(pin, state) ?: return false
        key.fill(0)
        return true
    }

    /**
     * Sets (or replaces) the decoy PIN with a fresh local-only decoy master key. Only a real
     * session may do this, and the decoy PIN must differ from the real PIN. The decoy key is
     * never sealed by the recovery phrase and never leaves the device.
     */
    @Synchronized
    fun setDecoyPin(pin: CharArray): Boolean {
        val session = activeSession() ?: return false
        if (session.decoy) return false
        if (!VaultPinPolicy.isValid(pin)) return false
        val state = loadState() ?: return false
        val realKey = keyring.tryUnlockRealMasterKey(pin, state)
        if (realKey != null) {
            realKey.fill(0)
            return false
        }

        val decoyMasterKey = ByteArray(VaultKeyring.MASTER_KEY_SIZE).also(secureRandom::nextBytes)
        return try {
            keyring.sealDecoySlot(state, pin, decoyMasterKey)
            state.decoyReady = true
            saveState(state)
        } catch (_: Exception) {
            false
        } finally {
            decoyMasterKey.fill(0)
        }
    }

    /** Removes the decoy PIN slot. Only a real session may do this. */
    @Synchronized
    fun clearDecoyPin(): Boolean {
        val session = activeSession() ?: return false
        if (session.decoy) return false
        val state = loadState() ?: return false
        keyring.clearDecoySlot(state)
        state.decoyReady = false
        return saveState(state)
    }

    fun vaultChatId(): Long? = loadState()?.vaultChatId?.takeIf { it != 0L }

    /** Stores the vault channel id without implying a phrase backup exists yet. */
    @Synchronized
    fun setVaultChatId(chatId: Long): Boolean {
        if (activeSession() == null || chatId == 0L) return false
        val state = loadState() ?: return false
        state.vaultChatId = chatId
        return saveState(state)
    }

    @Synchronized
    fun markRecoveryReady(chatId: Long): Boolean {
        if (activeSession() == null) return false
        val state = loadState() ?: return false
        state.recoveryReady = true
        state.vaultChatId = chatId
        return saveState(state)
    }

    /** A copy of the session master key for sealing into a recovery backup. Caller wipes it. */
    fun masterKeyCopyForBackup(): ByteArray? =
        activeSession()?.withKey { it.copyOf() }

    @Synchronized
    fun storeBiometricSealed(sealed: ByteArray): Boolean {
        if (activeSession() == null || sealed.size != BIOMETRIC_SEALED_SIZE) return false
        val state = loadState() ?: return false

        val slot = ByteArray(VaultKeyring.SLOT_SIZE).also { random ->
            secureRandom.nextBytes(random)
            sealed.copyInto(random, BIOMETRIC_SEALED_OFFSET)
        }
        state.slots[BIOMETRIC_SLOT] = slot
        state.biometricReady = true
        return saveState(state)
    }

    fun biometricSealed(): ByteArray? {
        val state = loadState() ?: return null
        if (!state.biometricReady) return null
        val slot = state.slots.getOrNull(BIOMETRIC_SLOT) ?: return null
        if (slot.size != VaultKeyring.SLOT_SIZE) return null
        return slot.copyOfRange(BIOMETRIC_SEALED_OFFSET, BIOMETRIC_SEALED_OFFSET + BIOMETRIC_SEALED_SIZE)
    }

    @Synchronized
    fun clearBiometric(): Boolean {
        if (activeSession() == null) return false
        val state = loadState() ?: return false
        state.slots[BIOMETRIC_SLOT] = ByteArray(VaultKeyring.SLOT_SIZE).also(secureRandom::nextBytes)
        state.biometricReady = false
        return saveState(state)
    }

    /**
     * Creates the local vault state around a master key recovered from a phrase-sealed backup.
     * The caller keeps ownership of [masterKey] and wipes its copy after this returns.
     */
    @Synchronized
    fun restoreWithMasterKey(
        masterKey: ByteArray,
        newPin: CharArray,
        chatId: Long
    ): VaultSetupResult {
        if (!VaultPinPolicy.isValid(newPin)) return VaultSetupResult.InvalidPin
        if (masterKey.size != VaultKeyring.MASTER_KEY_SIZE) return VaultSetupResult.Unavailable

        val existing = try {
            stateStore.load()
        } catch (_: Exception) {
            return VaultSetupResult.Unavailable
        }
        if (existing != null) return VaultSetupResult.AlreadySetUp

        try {
            val state = keyring.createState(newPin, masterKey, clock.wallTimeMs())
            state.recoveryReady = true
            state.vaultChatId = chatId
            stateStore.save(keyring.writeState(state))
        } catch (_: Exception) {
            return VaultSetupResult.Unavailable
        }

        session?.lock()
        val newSession = VaultSession(masterKey.copyOf())
        session = newSession
        return VaultSetupResult.Success(newSession)
    }

    /**
     * Unlocks with an already-unwrapped master key (biometric slot). Still honors an active
     * PIN lockout, so biometrics cannot bypass the wait. Caller wipes its copy afterwards.
     */
    @Synchronized
    fun unlockWithMasterKey(masterKey: ByteArray): VaultUnlockResult {
        if (masterKey.size != VaultKeyring.MASTER_KEY_SIZE) {
            return VaultUnlockResult.CorruptState
        }

        session?.lock()
        session = null

        val blob = try {
            stateStore.load()
        } catch (_: Exception) {
            return VaultUnlockResult.Unavailable
        } ?: return VaultUnlockResult.NotSetUp

        val state = keyring.readState(blob) ?: return VaultUnlockResult.CorruptState
        val (remainingMs, changed) = VaultBackoff.refresh(state, clock)
        if (remainingMs > 0L) {
            if (changed) saveState(state)
            return VaultUnlockResult.Locked(remainingMs)
        }

        state.resetBackoff()
        if (!saveState(state)) return VaultUnlockResult.Unavailable

        val newSession = VaultSession(masterKey.copyOf())
        session = newSession
        return VaultUnlockResult.Success(newSession)
    }

    /** Drops the local state so a phrase restore can import the recovered key afresh. */
    @Synchronized
    fun wipeLocalState() {
        session?.lock()
        session = null
        try {
            stateStore.clear()
        } catch (_: Exception) {
            // Nothing else safe to do; a failed delete will surface as a corrupt/ready state.
        }
    }

    private fun loadState(): VaultState? {
        val blob = try {
            stateStore.load()
        } catch (_: Exception) {
            return null
        } ?: return null
        return keyring.readState(blob)
    }

    private fun saveState(state: VaultState): Boolean = try {
        stateStore.save(keyring.writeState(state))
        true
    } catch (_: Exception) {
        false
    }

    @Synchronized
    fun setup(pin: CharArray): VaultSetupResult {
        if (!VaultPinPolicy.isValid(pin)) return VaultSetupResult.InvalidPin

        val existing = try {
            stateStore.load()
        } catch (_: Exception) {
            return VaultSetupResult.Unavailable
        }
        if (existing != null) return VaultSetupResult.AlreadySetUp

        val masterKey = ByteArray(VaultKeyring.MASTER_KEY_SIZE).also(secureRandom::nextBytes)
        try {
            val state = keyring.createState(pin, masterKey, clock.wallTimeMs())
            stateStore.save(keyring.writeState(state))
        } catch (_: Exception) {
            masterKey.fill(0)
            return VaultSetupResult.Unavailable
        }

        val newSession = VaultSession(masterKey)
        session = newSession
        return VaultSetupResult.Success(newSession)
    }

    @Synchronized
    fun unlock(pin: CharArray): VaultUnlockResult {
        if (!VaultPinPolicy.isValid(pin)) return VaultUnlockResult.InvalidPin

        session?.lock()
        session = null

        val blob = try {
            stateStore.load()
        } catch (_: Exception) {
            return VaultUnlockResult.Unavailable
        } ?: return VaultUnlockResult.NotSetUp

        val state = keyring.readState(blob) ?: return VaultUnlockResult.CorruptState

        val (remainingMs, changed) = VaultBackoff.refresh(state, clock)
        if (remainingMs > 0L) {
            if (changed) {
                try {
                    stateStore.save(keyring.writeState(state))
                } catch (_: Exception) {
                    return VaultUnlockResult.Unavailable
                }
            }
            return VaultUnlockResult.Locked(remainingMs)
        }

        // Persist the attempt (and its lockout window) before verifying the PIN. If the app
        // is killed during the check, the attempt still counts. A correct PIN resets the
        // counters below; a wrong PIN simply leaves this persisted state in place.
        val attemptDelayMs = VaultBackoff.recordAttempt(state, clock)
        try {
            stateStore.save(keyring.writeState(state))
        } catch (_: Exception) {
            return VaultUnlockResult.Unavailable
        }

        val realKey = keyring.tryUnlockRealMasterKey(pin, state)
        val decoyKey = if (realKey == null && state.decoyReady) {
            keyring.tryUnlockDecoyMasterKey(pin, state)
        } else {
            null
        }
        val masterKey = realKey ?: decoyKey
        if (masterKey == null) {
            return VaultUnlockResult.WrongPin(attemptDelayMs)
        }

        state.resetBackoff()
        try {
            stateStore.save(keyring.writeState(state))
        } catch (_: Exception) {
            masterKey.fill(0)
            return VaultUnlockResult.Unavailable
        }

        val newSession = VaultSession(masterKey, decoy = decoyKey != null)
        session = newSession
        return VaultUnlockResult.Success(newSession)
    }

    @Synchronized
    fun lock() {
        session?.lock()
        session = null
    }
    private companion object {
        const val BIOMETRIC_SLOT = 2
        const val BIOMETRIC_SEALED_OFFSET = 20
        const val BIOMETRIC_SEALED_SIZE = 60
    }

}
