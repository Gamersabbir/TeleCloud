package com.sabbirtop111.sabbircloud.core.security.vault

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Bip39PhraseTest {

    @Test
    fun `zero entropy matches the standard test vector`() {
        val words = Bip39Phrase.fromEntropy(ByteArray(16))

        assertEquals(
            listOf(
                "abandon", "abandon", "abandon", "abandon", "abandon", "abandon",
                "abandon", "abandon", "abandon", "abandon", "abandon", "about"
            ),
            words
        )
        assertTrue(Bip39Phrase.isValid(words))
    }

    @Test
    fun `generated phrases are valid 12 word phrases`() {
        repeat(20) {
            val words = Bip39Phrase.generate()

            assertEquals(Bip39Phrase.WORD_COUNT, words.size)
            assertTrue(words.all { it in BIP39_WORDS })
            assertTrue(Bip39Phrase.isValid(words))
        }
    }

    @Test
    fun `tampered checksum is rejected`() {
        val words = Bip39Phrase.fromEntropy(ByteArray(16)).toMutableList()
        words[11] = "abandon"

        assertFalse(Bip39Phrase.isValid(words))
    }

    @Test
    fun `unknown words and wrong counts are rejected`() {
        val words = Bip39Phrase.fromEntropy(ByteArray(16)).toMutableList()
        words[0] = "notaword"

        assertFalse(Bip39Phrase.isValid(words))
        assertFalse(Bip39Phrase.isValid(words.dropLast(1)))
        assertFalse(Bip39Phrase.isValid(emptyList()))
    }

    @Test
    fun `normalize handles case and extra whitespace`() {
        val normalized = Bip39Phrase.normalize("  Abandon   ABANDON\nabout  ")

        assertEquals(listOf("abandon", "abandon", "about"), normalized)
    }
}
