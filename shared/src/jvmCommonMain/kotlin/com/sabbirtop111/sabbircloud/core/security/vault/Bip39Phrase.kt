package com.sabbirtop111.sabbircloud.core.security.vault

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

/**
 * 12-word BIP39 recovery phrases for the vault.
 *
 * A phrase encodes 128 bits of entropy plus a 4-bit SHA-256 checksum. The phrase itself is the
 * recovery secret: it is only ever fed into PBKDF2 (see [com.sabbirtop111.sabbircloud.core.crypto.KeyBackupCodec])
 * and is never stored or logged in plaintext.
 */
object Bip39Phrase {

    const val WORD_COUNT = 12
    private const val ENTROPY_BYTES = 16

    private val secureRandom = SecureRandom()
    private val indexByWord: Map<String, Int> by lazy {
        BIP39_WORDS.withIndex().associate { (index, word) -> word to index }
    }

    fun generate(): List<String> {
        val entropy = ByteArray(ENTROPY_BYTES).also(secureRandom::nextBytes)
        return fromEntropy(entropy)
    }

    fun fromEntropy(entropy: ByteArray): List<String> {
        require(entropy.size == ENTROPY_BYTES) { "Entropy must be 16 bytes" }

        val checksum = checksumOf(entropy)
        val bits = StringBuilder(132)
        for (byte in entropy) {
            bits.append((byte.toInt() and 0xFF).toString(2).padStart(8, '0'))
        }
        bits.append(checksum.toString(2).padStart(4, '0'))

        return (0 until WORD_COUNT).map { wordIndex ->
            val start = wordIndex * 11
            val index = bits.substring(start, start + 11).toInt(2)
            BIP39_WORDS[index]
        }
    }

    fun normalize(input: String): List<String> =
        input.trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotEmpty() }

    fun isValid(words: List<String>): Boolean {
        if (words.size != WORD_COUNT) return false

        val bits = StringBuilder(132)
        for (word in words) {
            val index = indexByWord[word] ?: return false
            bits.append(index.toString(2).padStart(11, '0'))
        }

        val entropyBits = bits.substring(0, 128)
        val entropy = ByteArray(ENTROPY_BYTES) { byteIndex ->
            entropyBits.substring(byteIndex * 8, byteIndex * 8 + 8).toInt(2).toByte()
        }
        val expectedChecksum = checksumOf(entropy)
        val actualChecksum = bits.substring(128).toInt(2)
        return expectedChecksum == actualChecksum
    }

    fun phraseToCharArray(words: List<String>): CharArray =
        words.joinToString(" ").toCharArray()

    private fun checksumOf(entropy: ByteArray): Int {
        val digest = MessageDigest.getInstance("SHA-256").digest(entropy)
        return (digest[0].toInt() and 0xFF) shr 4
    }
}
