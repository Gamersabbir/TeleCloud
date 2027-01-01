package com.sabbirtop111.sabbircloud.core.security.vault

import com.sabbirtop111.sabbircloud.core.crypto.CredentialCipher
import com.sabbirtop111.sabbircloud.core.crypto.PassphraseKdf
import com.sabbirtop111.sabbircloud.core.crypto.StreamCrypto
import com.sabbirtop111.sabbircloud.core.files.AppStoragePaths
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultPinGateTest {

    private val cipher = PrefixCipher

    @Test
    fun `correct PIN unlocks after setup`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)

        val setup = gate.setup("123456".toCharArray()) as VaultSetupResult.Success
        setup.session.withKey { key ->
            assertEquals(VaultKeyring.MASTER_KEY_SIZE, key.size)
        }

        val unlocked = gate.unlock("123456".toCharArray()) as VaultUnlockResult.Success
        assertTrue(gate.isUnlocked())
        unlocked.session.withKey { key ->
            assertEquals(VaultKeyring.MASTER_KEY_SIZE, key.size)
        }
    }

    @Test
    fun `wrong PIN lockout persists and wall clock changes do not bypass it`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)
        gate.setup("123456".toCharArray())

        val wrong = gate.unlock("000000".toCharArray()) as VaultUnlockResult.WrongPin
        assertEquals(5_000L, wrong.retryAfterMs)

        val restartedGate = newGate(store, clock)
        val lockedAfterRestart = restartedGate.unlock("123456".toCharArray())
            as VaultUnlockResult.Locked
        assertEquals(5_000L, lockedAfterRestart.retryAfterMs)

        clock.wallMs += 3_600_000L
        val lockedAfterWallForward = restartedGate.unlock("123456".toCharArray())
            as VaultUnlockResult.Locked
        assertEquals(5_000L, lockedAfterWallForward.retryAfterMs)

        clock.wallMs -= 7_200_000L
        clock.monoMs += 4_999L
        val lockedOneMsEarly = restartedGate.unlock("123456".toCharArray())
            as VaultUnlockResult.Locked
        assertEquals(1L, lockedOneMsEarly.retryAfterMs)

        clock.monoMs += 1L
        assertTrue(restartedGate.unlock("123456".toCharArray()) is VaultUnlockResult.Success)

        val wrongAgain = restartedGate.unlock("000000".toCharArray())
            as VaultUnlockResult.WrongPin
        assertEquals(5_000L, wrongAgain.retryAfterMs)
    }

    @Test
    fun `remaining lockout is reanchored after monotonic epoch reset`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)
        gate.setup("123456".toCharArray())
        gate.unlock("000000".toCharArray())

        clock.monoMs = 0L
        clock.wallMs += 3_600_000L
        val lockedAfterReset = gate.unlock("123456".toCharArray()) as VaultUnlockResult.Locked
        assertEquals(5_000L, lockedAfterReset.retryAfterMs)

        val stillLocked = gate.unlock("123456".toCharArray()) as VaultUnlockResult.Locked
        assertEquals(5_000L, stillLocked.retryAfterMs)

        clock.monoMs = 5_000L
        assertTrue(gate.unlock("123456".toCharArray()) is VaultUnlockResult.Success)
    }

    @Test
    fun `backoff delays escalate then cap`() {
        val delays = (1..9).map(VaultBackoff::delayForFailure)

        assertEquals(
            listOf(5_000L, 15_000L, 30_000L, 60_000L, 120_000L, 300_000L, 900_000L, 3_600_000L, 3_600_000L),
            delays
        )
    }

    @Test
    fun `persisted vault state is fixed size`() {
        val firstStore = MemoryVaultStateStore()
        val secondStore = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)

        newGate(firstStore, clock).setup("123456".toCharArray())
        newGate(secondStore, clock).setup("9876543210".toCharArray())

        assertNotNull(firstStore.blob)
        assertNotNull(secondStore.blob)
        assertEquals(firstStore.blob!!.size, secondStore.blob!!.size)
        assertEquals(VaultKeyring.STATE_SIZE + PrefixCipher.PREFIX_SIZE, firstStore.blob!!.size)
    }

    @Test
    fun `lock wipes the session key`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)
        val session = (gate.setup("123456".toCharArray()) as VaultSetupResult.Success).session

        var captured: ByteArray? = null
        session.withKey { captured = it }

        gate.lock()

        assertTrue(session.isLocked)
        assertTrue(captured!!.all { it == 0.toByte() })
        assertThrows(IllegalStateException::class.java) {
            session.withKey { }
        }
    }

    @Test
    fun `invalid PIN, duplicate setup and corrupt state are rejected`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)

        assertTrue(gate.unlock("123456".toCharArray()) is VaultUnlockResult.NotSetUp)
        assertTrue(gate.setup("12345".toCharArray()) is VaultSetupResult.InvalidPin)
        assertTrue(gate.setup("12345a".toCharArray()) is VaultSetupResult.InvalidPin)
        assertTrue(gate.setup("123456".toCharArray()) is VaultSetupResult.Success)
        assertTrue(gate.setup("654321".toCharArray()) is VaultSetupResult.AlreadySetUp)

        store.save(byteArrayOf(1, 2, 3))
        assertTrue(gate.unlock("123456".toCharArray()) is VaultUnlockResult.CorruptState)
    }

    @Test
    fun `status and remaining lockout reflect persisted state`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)

        assertEquals(VaultGateStatus.NOT_SET_UP, gate.status())
        assertEquals(0L, gate.remainingLockMs())

        gate.setup("123456".toCharArray())
        assertEquals(VaultGateStatus.READY, gate.status())
        assertEquals(0L, gate.remainingLockMs())

        gate.unlock("000000".toCharArray())

        val restartedGate = newGate(store, clock)
        assertEquals(VaultGateStatus.READY, restartedGate.status())
        assertEquals(5_000L, restartedGate.remainingLockMs())

        clock.wallMs += 3_600_000L
        assertEquals(5_000L, restartedGate.remainingLockMs())

        clock.monoMs += 5_000L
        assertEquals(0L, restartedGate.remainingLockMs())
    }

    @Test
    fun `recovery and biometric flags persist in state`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)
        gate.setup("123456".toCharArray())

        assertTrue(!gate.recoveryReady())
        assertTrue(!gate.biometricReady())
        assertEquals(null, gate.vaultChatId())

        assertTrue(gate.markRecoveryReady(12_345L))
        assertTrue(gate.recoveryReady())
        assertEquals(12_345L, gate.vaultChatId())

        val sealed = ByteArray(60) { 7 }
        assertTrue(gate.storeBiometricSealed(sealed))
        assertTrue(gate.biometricReady())
        assertArrayEquals(sealed, gate.biometricSealed())

        val restartedGate = newGate(store, clock)
        assertTrue(restartedGate.recoveryReady())
        assertTrue(restartedGate.biometricReady())
        assertEquals(12_345L, restartedGate.vaultChatId())
    }

    @Test
    fun `restoreWithMasterKey imports the key under a new PIN`() {
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val sourceGate = newGate(MemoryVaultStateStore(), clock)
        sourceGate.setup("123456".toCharArray())
        val masterKey = sourceGate.masterKeyCopyForBackup()!!
        assertEquals(VaultKeyring.MASTER_KEY_SIZE, masterKey.size)

        val restoredGate = newGate(MemoryVaultStateStore(), clock)
        val result = restoredGate.restoreWithMasterKey(masterKey, "654321".toCharArray(), 999L)
        masterKey.fill(0)

        assertTrue(result is VaultSetupResult.Success)
        assertTrue(restoredGate.recoveryReady())
        assertEquals(999L, restoredGate.vaultChatId())
        assertTrue(restoredGate.unlock("654321".toCharArray()) is VaultUnlockResult.Success)
    }

    @Test
    fun `unlockWithMasterKey honors an active lockout`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)
        gate.setup("123456".toCharArray())
        val masterKey = gate.masterKeyCopyForBackup()!!

        gate.unlock("000000".toCharArray())

        val locked = gate.unlockWithMasterKey(masterKey)
        assertTrue(locked is VaultUnlockResult.Locked)
        assertEquals(5_000L, (locked as VaultUnlockResult.Locked).retryAfterMs)

        clock.monoMs += 5_000L
        val unlocked = gate.unlockWithMasterKey(masterKey)
        masterKey.fill(0)
        assertTrue(unlocked is VaultUnlockResult.Success)
    }

    @Test
    fun `wipeLocalState removes the local vault`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)
        gate.setup("123456".toCharArray())
        assertEquals(VaultGateStatus.READY, gate.status())

        gate.wipeLocalState()

        assertEquals(VaultGateStatus.NOT_SET_UP, gate.status())
        assertTrue(!gate.isUnlocked())
    }

    @Test
    fun `decoy PIN unlocks a separate decoy session and real PIN still works`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)
        gate.setup("123456".toCharArray())

        assertTrue(!gate.hasDecoyPin())
        assertTrue(gate.setDecoyPin("654321".toCharArray()))
        assertTrue(gate.hasDecoyPin())

        // The decoy flag and slot survive a restart (same store, new gate).
        val restarted = newGate(store, clock)
        assertTrue(restarted.hasDecoyPin())

        gate.lock()
        val decoyUnlock = gate.unlock("654321".toCharArray()) as VaultUnlockResult.Success
        assertTrue(decoyUnlock.session.decoy)

        gate.lock()
        val realUnlock = gate.unlock("123456".toCharArray()) as VaultUnlockResult.Success
        assertTrue(!realUnlock.session.decoy)
    }

    @Test
    fun `decoy PIN must differ from the real PIN`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)
        gate.setup("123456".toCharArray())

        assertTrue(!gate.setDecoyPin("123456".toCharArray()))
        assertTrue(!gate.hasDecoyPin())
        assertTrue(gate.matchesRealPin("123456".toCharArray()))
        assertTrue(!gate.matchesRealPin("654321".toCharArray()))
    }

    @Test
    fun `clearing the decoy PIN revokes decoy access`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)
        gate.setup("123456".toCharArray())
        gate.setDecoyPin("654321".toCharArray())

        assertTrue(gate.clearDecoyPin())
        assertTrue(!gate.hasDecoyPin())

        gate.lock()
        val result = gate.unlock("654321".toCharArray())
        assertTrue(result is VaultUnlockResult.WrongPin)
    }

    @Test
    fun `decoy cannot be changed from inside a decoy session`() {
        val store = MemoryVaultStateStore()
        val clock = FakeClock(wallMs = 1_700_000_000_000L, monoMs = 100_000L)
        val gate = newGate(store, clock)
        gate.setup("123456".toCharArray())
        gate.setDecoyPin("654321".toCharArray())
        gate.lock()
        gate.unlock("654321".toCharArray())

        assertTrue(!gate.setDecoyPin("111111".toCharArray()))
        assertTrue(!gate.clearDecoyPin())
    }

    @Test
    fun `file state store round trips only the encrypted blob`() {
        val root = Files.createTempDirectory("vault-state-test").toFile()
        try {
            val paths = object : AppStoragePaths {
                override val filesDir: File = root
                override val cacheDir: File = root
                override val externalCacheDir: File? = null
                override val externalStorageRoot: File? = null
            }
            val blob = ByteArray(37) { it.toByte() }

            FileVaultStateStore(paths).save(blob)

            assertArrayEquals(blob, FileVaultStateStore(paths).load())
            assertEquals(blob.size, File(root, "vault/state.bin").length().toInt())
        } finally {
            root.deleteRecursively()
        }
    }

    private fun newGate(store: VaultStateStore, clock: VaultClock): VaultPinGate =
        VaultPinGate(
            stateStore = store,
            keyring = VaultKeyring(
                passphraseKdf = PassphraseKdf(),
                streamCrypto = StreamCrypto(),
                credentialCipher = cipher,
                iterations = TEST_ITERATIONS
            ),
            clock = clock
        )

    private class FakeClock(
        var wallMs: Long,
        var monoMs: Long
    ) : VaultClock {

        override fun wallTimeMs(): Long = wallMs

        override fun monotonicMs(): Long = monoMs
    }

    private class MemoryVaultStateStore : VaultStateStore {

        var blob: ByteArray? = null

        override fun load(): ByteArray? = blob?.copyOf()

        override fun save(blob: ByteArray) {
            this.blob = blob.copyOf()
        }

        override fun clear() {
            blob = null
        }
    }

    private object PrefixCipher : CredentialCipher {

        const val PREFIX_SIZE = 3

        private val prefix = byteArrayOf(7, 8, 9)

        override fun encrypt(plaintext: ByteArray): ByteArray = prefix + plaintext

        override fun decrypt(ciphertext: ByteArray): ByteArray {
            require(ciphertext.size >= PREFIX_SIZE && ciphertext.copyOfRange(0, PREFIX_SIZE).contentEquals(prefix)) {
                "Invalid test ciphertext"
            }
            return ciphertext.copyOfRange(PREFIX_SIZE, ciphertext.size)
        }
    }

    private companion object {
        const val TEST_ITERATIONS = 1_000
    }
}
