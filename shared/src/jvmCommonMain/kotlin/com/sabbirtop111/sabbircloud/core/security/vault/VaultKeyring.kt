package com.sabbirtop111.sabbircloud.core.security.vault

import com.sabbirtop111.sabbircloud.core.crypto.CredentialCipher
import com.sabbirtop111.sabbircloud.core.crypto.PassphraseKdf
import com.sabbirtop111.sabbircloud.core.crypto.StreamCrypto
import java.nio.ByteBuffer
import java.security.SecureRandom

/**
 * Fixed-size vault key state.
 *
 * Plaintext layout (encrypted as one blob by the device credential cipher):
 * MAGIC(4) VERSION(1) SLOT_COUNT(1), then [SLOT_COUNT] fixed-size slots, then the fixed-size
 * backoff counters. The real PIN slot is: SALT(16) ITERATIONS(4) SEALED_MASTER_KEY(60), where
 * the sealed key is AES-256-GCM under the fixed-cost PBKDF2 PIN key. Only the real PIN slot is
 * active in this step; the remaining slots are random filler of exactly the same size.
 */
class VaultKeyring(
    private val passphraseKdf: PassphraseKdf,
    private val streamCrypto: StreamCrypto,
    private val credentialCipher: CredentialCipher,
    private val iterations: Int = PassphraseKdf.ITERATIONS
) {

    private val secureRandom = SecureRandom()

    init {
        require(iterations in 1..MAX_ITERATIONS) { "Invalid vault KDF iterations" }
    }

    fun createState(pin: CharArray, masterKey: ByteArray, nowWallMs: Long): VaultState {
        require(VaultPinPolicy.isValid(pin)) { "Invalid vault PIN" }
        require(masterKey.size == MASTER_KEY_SIZE) { "Invalid vault master key size" }

        val slots = MutableList(SLOT_COUNT) {
            ByteArray(SLOT_SIZE).also(secureRandom::nextBytes)
        }
        slots[REAL_PIN_SLOT] = buildRealPinSlot(pin, masterKey)

        return VaultState(
            slots = slots,
            highWaterWallMs = nowWallMs
        )
    }

    fun readState(blob: ByteArray): VaultState? = runCatching {
        val plaintext = credentialCipher.decrypt(blob)
        try {
            parseState(plaintext)
        } finally {
            plaintext.fill(0)
        }
    }.getOrNull()

    fun writeState(state: VaultState): ByteArray {
        require(state.slots.size == SLOT_COUNT) { "Invalid vault slot count" }
        require(state.slots.all { it.size == SLOT_SIZE }) { "Invalid vault slot size" }

        val plaintext = ByteArray(STATE_SIZE)
        try {
            val buffer = ByteBuffer.wrap(plaintext)
            buffer.put(MAGIC)
            buffer.put(VERSION)
            buffer.put(SLOT_COUNT.toByte())
            state.slots.forEach(buffer::put)
            buffer.putInt(state.failCount)
            buffer.putLong(state.highWaterWallMs)
            buffer.putLong(state.lockStartWallMs)
            buffer.putLong(state.lockDeadlineWallMs)
            buffer.putLong(state.lockStartMonoMs)
            buffer.putLong(state.lockDeadlineMonoMs)
            buffer.putLong(state.remainingAtLastRefreshMs)
            return credentialCipher.encrypt(plaintext)
        } finally {
            plaintext.fill(0)
        }
    }

    /** Returns the master key for a correct PIN, or null for a wrong PIN / unreadable slot. */
    fun tryUnlockRealMasterKey(pin: CharArray, state: VaultState): ByteArray? {
        if (!VaultPinPolicy.isValid(pin)) return null

        val slot = state.slots.getOrNull(REAL_PIN_SLOT) ?: return null
        if (slot.size != SLOT_SIZE) return null

        val salt = slot.copyOfRange(0, SALT_SIZE)
        val slotIterations = ByteBuffer.wrap(slot).getInt(SALT_SIZE)
        val sealed = slot.copyOfRange(SALT_SIZE + ITERATIONS_SIZE, SLOT_SIZE)
        if (slotIterations !in 1..MAX_ITERATIONS || sealed.size != SEALED_SIZE) {
            salt.fill(0)
            sealed.fill(0)
            return null
        }

        val pinCopy = pin.copyOf()
        var kek: ByteArray? = null
        return try {
            kek = passphraseKdf.deriveKey(pinCopy, salt, slotIterations)
            val masterKey = streamCrypto.decryptBytes(kek, sealed)
            if (masterKey.size != MASTER_KEY_SIZE) {
                masterKey.fill(0)
                null
            } else {
                masterKey
            }
        } catch (_: Exception) {
            null
        } finally {
            pinCopy.fill(0.toChar())
            kek?.fill(0)
            salt.fill(0)
            sealed.fill(0)
        }
    }

    fun replaceRealPinSlot(state: VaultState, pin: CharArray, masterKey: ByteArray) {
        require(VaultPinPolicy.isValid(pin)) { "Invalid vault PIN" }
        require(masterKey.size == MASTER_KEY_SIZE) { "Invalid vault master key size" }
        require(state.slots.size == SLOT_COUNT) { "Invalid vault slot count" }

        state.slots[REAL_PIN_SLOT] = buildRealPinSlot(pin, masterKey)
    }

    private fun buildRealPinSlot(pin: CharArray, masterKey: ByteArray): ByteArray {
        val salt = passphraseKdf.newSalt()
        val pinCopy = pin.copyOf()
        var kek: ByteArray? = null
        return try {
            kek = passphraseKdf.deriveKey(pinCopy, salt, iterations)
            val sealed = streamCrypto.encryptBytes(kek, masterKey)
            require(sealed.size == SEALED_SIZE) { "Invalid sealed vault key size" }
            ByteArray(SLOT_SIZE).also { slot ->
                ByteBuffer.wrap(slot)
                    .put(salt)
                    .putInt(iterations)
                    .put(sealed)
            }
        } finally {
            pinCopy.fill(0.toChar())
            kek?.fill(0)
        }
    }

    private fun parseState(plaintext: ByteArray): VaultState {
        require(plaintext.size == STATE_SIZE) { "Invalid vault state size" }

        val buffer = ByteBuffer.wrap(plaintext)
        val magic = ByteArray(MAGIC.size).also(buffer::get)
        require(magic.contentEquals(MAGIC)) { "Not vault state" }
        require(buffer.get() == VERSION) { "Unsupported vault state version" }
        require(buffer.get().toInt() == SLOT_COUNT) { "Invalid vault slot count" }

        val slots = MutableList(SLOT_COUNT) {
            ByteArray(SLOT_SIZE).also(buffer::get)
        }

        val failCount = buffer.int
        require(failCount >= 0) { "Invalid vault fail count" }

        return VaultState(
            slots = slots,
            failCount = failCount,
            highWaterWallMs = buffer.long,
            lockStartWallMs = buffer.long,
            lockDeadlineWallMs = buffer.long,
            lockStartMonoMs = buffer.long,
            lockDeadlineMonoMs = buffer.long,
            remainingAtLastRefreshMs = buffer.long
        )
    }

    companion object {
        const val MASTER_KEY_SIZE = 32
        const val SLOT_COUNT = 4
        const val SLOT_SIZE = 80
        const val STATE_SIZE = 378

        private const val REAL_PIN_SLOT = 0
        private const val SALT_SIZE = 16
        private const val ITERATIONS_SIZE = 4
        private const val SEALED_SIZE = 60
        private const val MAX_ITERATIONS = 10_000_000
        private const val VERSION: Byte = 1
        private val MAGIC = byteArrayOf(0x54, 0x43, 0x56, 0x31) // "TCV1"
    }
}
