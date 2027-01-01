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

        val masterKey = keyring.tryUnlockRealMasterKey(pin, state)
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

        val newSession = VaultSession(masterKey)
        session = newSession
        return VaultUnlockResult.Success(newSession)
    }

    @Synchronized
    fun lock() {
        session?.lock()
        session = null
    }
}
