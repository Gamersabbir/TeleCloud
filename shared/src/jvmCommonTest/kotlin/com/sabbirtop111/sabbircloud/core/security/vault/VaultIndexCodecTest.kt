package com.sabbirtop111.sabbircloud.core.security.vault

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultIndexCodecTest {

    private val entry = VaultEntry(
        id = "0123456789abcdef0123456789abcdef",
        fileName = "গোপন ছবি.jpg",
        mimeType = "image/jpeg",
        plainSize = 123_456L,
        createdAtMs = 1_700_000_000_000L,
        messageId = 4242L,
        thumbnailMessageId = 4243L
    )

    @Test
    fun `index round trips entries`() {
        val index = VaultIndex(
            entries = listOf(
                entry,
                entry.copy(id = "fedcba9876543210fedcba9876543210", fileName = "clip.mp4", messageId = 5000L)
            )
        )

        val decoded = VaultIndexCodec.decodeIndex(VaultIndexCodec.encodeIndex(index))

        assertEquals(index.entries, decoded?.entries)
    }

    @Test
    fun `caption metadata round trips without message ids`() {
        val decoded = VaultIndexCodec.decodeCaption(VaultIndexCodec.encodeCaption(entry))

        assertEquals(entry.id, decoded?.id)
        assertEquals(entry.fileName, decoded?.fileName)
        assertEquals(entry.mimeType, decoded?.mimeType)
        assertEquals(0L, decoded?.messageId)
        assertEquals(0L, decoded?.thumbnailMessageId)
    }

    @Test
    fun `garbage and truncated blobs are rejected`() {
        assertNull(VaultIndexCodec.decodeIndex(byteArrayOf(1, 2, 3)))
        assertNull(VaultIndexCodec.decodeCaption(byteArrayOf(9, 9, 9, 9, 9)))

        val encoded = VaultIndexCodec.encodeIndex(VaultIndex(listOf(entry)))
        assertNull(VaultIndexCodec.decodeIndex(encoded.copyOf(encoded.size - 1)))
        assertTrue(VaultIndexCodec.decodeIndex(encoded) != null)
    }
}
