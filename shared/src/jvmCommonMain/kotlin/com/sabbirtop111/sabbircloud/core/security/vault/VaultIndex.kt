package com.sabbirtop111.sabbircloud.core.security.vault

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

/** One file inside the real vault. Metadata lives only in the encrypted index and caption. */
data class VaultEntry(
    val id: String,
    val fileName: String,
    val mimeType: String,
    val plainSize: Long,
    val createdAtMs: Long,
    /** Telegram message id of the encrypted file document; 0 inside caption metadata. */
    val messageId: Long = 0L,
    val thumbnailMessageId: Long = 0L
) {
    val isImage: Boolean get() = mimeType.startsWith("image/")
    val isVideo: Boolean get() = mimeType.startsWith("video/")
}

/** The whole vault contents. Persisted only as an encrypted blob, never in Room. */
data class VaultIndex(
    val entries: List<VaultEntry> = emptyList(),
    /** Telegram message id of the index document itself; 0 when no index exists yet. */
    val messageId: Long = 0L
)

/**
 * Binary layouts for the encrypted vault index and the per-file caption metadata.
 *
 * Index:  MAGIC(4) VERSION(1) COUNT(4), then per entry:
 * ID, NAME, MIME (length-prefixed UTF-8), PLAIN_SIZE(8), CREATED_AT(8), MESSAGE_ID(8),
 * THUMBNAIL_MESSAGE_ID(8).
 *
 * Caption metadata uses the same entry record with a different magic, so a damaged or lost
 * index can be rebuilt from the file documents' encrypted captions alone.
 */
object VaultIndexCodec {

    private val INDEX_MAGIC = byteArrayOf(0x54, 0x56, 0x49, 0x31) // "TVI1"
    private val CAPTION_MAGIC = byteArrayOf(0x54, 0x56, 0x43, 0x31) // "TVC1"
    private const val VERSION = 1
    private const val MAX_STRING_BYTES = 4096
    private const val MAX_ENTRIES = 1_000_000

    fun encodeIndex(index: VaultIndex): ByteArray {
        val entries = index.entries
        check(entries.size <= MAX_ENTRIES) { "Too many vault entries" }
        val out = ByteArrayOutputStream()
        val data = DataOutputStream(out)
        data.write(INDEX_MAGIC)
        data.writeByte(VERSION)
        data.writeInt(entries.size)
        entries.forEach { writeEntry(data, it) }
        data.flush()
        return out.toByteArray()
    }

    fun decodeIndex(bytes: ByteArray): VaultIndex? {
        val data = DataInputStream(ByteArrayInputStream(bytes))
        return try {
            if (!readMagic(data, INDEX_MAGIC)) return null
            if (data.readUnsignedByte() != VERSION) return null
            val count = data.readInt()
            if (count < 0 || count > MAX_ENTRIES) return null
            val entries = ArrayList<VaultEntry>(count)
            repeat(count) {
                entries.add(readEntry(data) ?: return null)
            }
            if (data.available() != 0) return null
            VaultIndex(entries)
        } catch (_: Exception) {
            null
        }
    }

    /** Caption metadata record (message ids are meaningless there and stored as zero). */
    fun encodeCaption(entry: VaultEntry): ByteArray {
        val out = ByteArrayOutputStream()
        val data = DataOutputStream(out)
        data.write(CAPTION_MAGIC)
        data.writeByte(VERSION)
        writeEntry(data, entry.copy(messageId = 0L, thumbnailMessageId = 0L))
        data.flush()
        return out.toByteArray()
    }

    fun decodeCaption(bytes: ByteArray): VaultEntry? {
        val data = DataInputStream(ByteArrayInputStream(bytes))
        return try {
            if (!readMagic(data, CAPTION_MAGIC)) return null
            if (data.readUnsignedByte() != VERSION) return null
            val entry = readEntry(data) ?: return null
            if (data.available() != 0) return null
            entry
        } catch (_: Exception) {
            null
        }
    }

    private fun writeEntry(data: DataOutputStream, entry: VaultEntry) {
        writeString(data, entry.id)
        writeString(data, entry.fileName)
        writeString(data, entry.mimeType)
        data.writeLong(entry.plainSize)
        data.writeLong(entry.createdAtMs)
        data.writeLong(entry.messageId)
        data.writeLong(entry.thumbnailMessageId)
    }

    private fun readEntry(data: DataInputStream): VaultEntry? {
        val id = readString(data) ?: return null
        val fileName = readString(data) ?: return null
        val mimeType = readString(data) ?: return null
        if (id.isEmpty() || fileName.isEmpty()) return null
        return VaultEntry(
            id = id,
            fileName = fileName,
            mimeType = mimeType,
            plainSize = data.readLong(),
            createdAtMs = data.readLong(),
            messageId = data.readLong(),
            thumbnailMessageId = data.readLong()
        )
    }

    private fun writeString(data: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_STRING_BYTES) { "Vault string too long" }
        data.writeInt(bytes.size)
        data.write(bytes)
    }

    private fun readString(data: DataInputStream): String? {
        val size = data.readInt()
        if (size < 0 || size > MAX_STRING_BYTES) return null
        val bytes = ByteArray(size)
        data.readFully(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    private fun readMagic(data: DataInputStream, magic: ByteArray): Boolean {
        val header = ByteArray(magic.size)
        data.readFully(header)
        return header.contentEquals(magic)
    }
}
