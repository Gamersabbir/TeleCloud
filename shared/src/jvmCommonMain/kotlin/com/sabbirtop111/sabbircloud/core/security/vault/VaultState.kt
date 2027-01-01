package com.sabbirtop111.sabbircloud.core.security.vault

/** Wall-clock and monotonic-clock reads used by the vault backoff state machine. */
interface VaultClock {

    fun wallTimeMs(): Long

    fun monotonicMs(): Long
}

class SystemVaultClock : VaultClock {

    override fun wallTimeMs(): Long = System.currentTimeMillis()

    override fun monotonicMs(): Long = System.nanoTime() / 1_000_000L
}

/**
 * Persists the already-encrypted fixed-size vault state blob. Implementations must store the
 * bytes without interpreting them: no plaintext names, sizes, paths or attempt metadata may be
 * added around the blob.
 */
interface VaultStateStore {

    fun load(): ByteArray?

    fun save(blob: ByteArray)

    /** Deletes the local vault state (used before a phrase restore overwrites it). */
    fun clear() {}
}

/**
 * An unlocked vault master key. The key exists only in this object; [lock] wipes it in place.
 * Callers must not retain the array passed to [withKey] after the block returns.
 */
class VaultSession internal constructor(
    private val masterKey: ByteArray,
    /** True when unlocked with the decoy PIN: local-only files, no recovery or biometric. */
    val decoy: Boolean = false
) {

    @Volatile
    var isLocked: Boolean = false
        private set

    fun <T> withKey(block: (ByteArray) -> T): T {
        check(!isLocked) { "Vault is locked" }
        return block(masterKey)
    }

    fun lock() {
        if (!isLocked) {
            masterKey.fill(0)
            isLocked = true
        }
    }
}

sealed interface VaultSetupResult {

    data class Success(val session: VaultSession) : VaultSetupResult

    data object AlreadySetUp : VaultSetupResult

    data object InvalidPin : VaultSetupResult

    data object Unavailable : VaultSetupResult
}

sealed interface VaultUnlockResult {

    data class Success(val session: VaultSession) : VaultUnlockResult

    data class WrongPin(val retryAfterMs: Long) : VaultUnlockResult

    data class Locked(val retryAfterMs: Long) : VaultUnlockResult

    data object InvalidPin : VaultUnlockResult

    data object NotSetUp : VaultUnlockResult

    data object CorruptState : VaultUnlockResult

    data object Unavailable : VaultUnlockResult
}

object VaultPinPolicy {

    const val MIN_LENGTH = 6
    const val MAX_LENGTH = 64

    fun isValid(pin: CharArray): Boolean =
        pin.size in MIN_LENGTH..MAX_LENGTH && pin.all { it in '0'..'9' }
}

/**
 * Decrypted vault state layout. This is only ever held in memory long enough to verify a PIN or
 * update the backoff counters; the persisted form is encrypted by the device credential cipher.
 * All four key slots always exist at a fixed size so the presence or absence of an optional slot
 * cannot be inferred from the blob.
 */
class VaultState(
    val slots: MutableList<ByteArray>,
    var failCount: Int = 0,
    var highWaterWallMs: Long = 0L,
    var lockStartWallMs: Long = 0L,
    var lockDeadlineWallMs: Long = 0L,
    var lockStartMonoMs: Long = 0L,
    var lockDeadlineMonoMs: Long = 0L,
    var remainingAtLastRefreshMs: Long = 0L,
    var recoveryReady: Boolean = false,
    var biometricReady: Boolean = false,
    var decoyReady: Boolean = false,
    var vaultChatId: Long = 0L
) {

    fun resetBackoff() {
        failCount = 0
        lockStartWallMs = 0L
        lockDeadlineWallMs = 0L
        lockStartMonoMs = 0L
        lockDeadlineMonoMs = 0L
        remainingAtLastRefreshMs = 0L
    }
}

object VaultBackoff {

    private val DELAYS_MS = longArrayOf(
        5_000L,
        15_000L,
        30_000L,
        60_000L,
        120_000L,
        300_000L,
        900_000L,
        3_600_000L
    )

    fun delayForFailure(failCount: Int): Long {
        if (failCount <= 0) return 0L
        return DELAYS_MS[(failCount - 1).coerceAtMost(DELAYS_MS.lastIndex)]
    }

    /**
     * Returns the remaining lock time and whether the state changed.
     *
     * Within one boot the monotonic deadline is authoritative, so moving the wall clock forward
     * or backward cannot shorten the wait. The wall clock is tracked as a high-water mark: it
     * never moves backward for backoff purposes. If the monotonic epoch has reset (reboot), the
     * last persisted remaining time is re-anchored onto the new monotonic epoch; wall-clock
     * elapsed time across the reboot is not trusted as a shortcut.
     */
    fun refresh(state: VaultState, clock: VaultClock): Pair<Long, Boolean> {
        val wallNow = clock.wallTimeMs()
        val monoNow = clock.monotonicMs()
        var changed = false

        val effectiveWall = maxOf(wallNow, state.highWaterWallMs)
        if (effectiveWall != state.highWaterWallMs) {
            state.highWaterWallMs = effectiveWall
            changed = true
        }

        if (state.failCount <= 0) return 0L to changed

        if (monoNow < state.lockStartMonoMs) {
            val remaining = state.remainingAtLastRefreshMs.takeIf { it > 0L }
                ?: (state.lockDeadlineWallMs - effectiveWall)
            if (remaining <= 0L) return 0L to changed

            state.lockStartWallMs = effectiveWall
            state.lockDeadlineWallMs = effectiveWall + remaining
            state.lockStartMonoMs = monoNow
            state.lockDeadlineMonoMs = monoNow + remaining
            state.remainingAtLastRefreshMs = remaining
            return remaining to true
        }

        val remainingMono = (state.lockDeadlineMonoMs - monoNow).coerceAtLeast(0L)
        if (remainingMono != state.remainingAtLastRefreshMs) {
            state.remainingAtLastRefreshMs = remainingMono
            changed = true
        }
        return remainingMono to changed
    }

    /**
     * Counts one verification attempt and arms its lockout window. The gate persists this
     * before running the PIN check, so killing the app mid-verification cannot erase the
     * attempt; a correct PIN resets the counters afterwards.
     */
    fun recordAttempt(state: VaultState, clock: VaultClock): Long {
        val effectiveWall = maxOf(clock.wallTimeMs(), state.highWaterWallMs)
        val monoNow = clock.monotonicMs()
        val delay = delayForFailure(state.failCount + 1)

        state.failCount += 1
        state.highWaterWallMs = effectiveWall
        state.lockStartWallMs = effectiveWall
        state.lockDeadlineWallMs = effectiveWall + delay
        state.lockStartMonoMs = monoNow
        state.lockDeadlineMonoMs = monoNow + delay
        state.remainingAtLastRefreshMs = delay
        return delay
    }
}
