package com.sabbirtop111.sabbircloud.core.security.vault

import com.sabbirtop111.sabbircloud.core.crypto.SecureFileDeleter
import com.sabbirtop111.sabbircloud.core.crypto.StreamCrypto
import com.sabbirtop111.sabbircloud.core.files.AppStoragePaths
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultDecoyServiceTest {

    private val masterKey = ByteArray(32) { (it * 3).toByte() }

    @Test
    fun `add preview rename and delete stay local`() {
        val (service, root) = newService()
        val source = File(root, "decoy-photo.jpg").apply { writeBytes(byteArrayOf(9, 8, 7, 6)) }

        val outcome = service.addFile(
            masterKey = masterKey,
            sourcePath = source.absolutePath,
            displayName = source.name,
            mimeType = "image/jpeg",
            deleteOriginal = false,
            isUnlocked = { true }
        ) as VaultFileService.AddOutcome.Committed

        assertTrue(source.exists())
        val index = service.loadIndex(masterKey)
        assertEquals(listOf("decoy-photo.jpg"), index.entries.map { it.fileName })

        val preview = service.preparePreview(masterKey, outcome.entry)
        assertTrue(preview != null && preview.readBytes().contentEquals(byteArrayOf(9, 8, 7, 6)))

        assertTrue(service.renameEntry(masterKey, outcome.entry, "renamed.jpg") { true })
        assertEquals(listOf("renamed.jpg"), service.loadIndex(masterKey).entries.map { it.fileName })

        assertTrue(service.deleteEntry(masterKey, outcome.entry.copy(fileName = "renamed.jpg")))
        assertTrue(service.loadIndex(masterKey).entries.isEmpty())

        val blob = File(root, "files/vault-decoy/blobs/${outcome.entry.id}.enc")
        assertTrue(!blob.exists())
    }

    @Test
    fun `locked during add keeps the original and reconciles from the sidecar`() {
        val (service, root) = newService()
        val source = File(root, "keep.txt").apply { writeText("decoy-body") }

        val outcome = service.addFile(
            masterKey = masterKey,
            sourcePath = source.absolutePath,
            displayName = source.name,
            mimeType = "text/plain",
            deleteOriginal = true,
            isUnlocked = { false }
        )

        assertEquals(VaultFileService.AddOutcome.LockedAbort, outcome)
        assertTrue(source.exists())
        assertEquals(listOf("keep.txt"), service.loadIndex(masterKey).entries.map { it.fileName })
    }

    @Test
    fun `wipeAll removes the whole decoy store`() {
        val (service, root) = newService()
        val source = File(root, "gone.txt").apply { writeText("x") }
        service.addFile(
            masterKey = masterKey,
            sourcePath = source.absolutePath,
            displayName = source.name,
            mimeType = "text/plain",
            deleteOriginal = false,
            isUnlocked = { true }
        )

        service.wipeAll()

        assertTrue(!File(root, "files/vault-decoy").exists())
        assertTrue(service.loadIndex(masterKey).entries.isEmpty())
    }

    private fun newService(): Pair<VaultDecoyService, File> {
        val root = Files.createTempDirectory("decoy-test").toFile()
        val storage = object : AppStoragePaths {
            override val filesDir: File = File(root, "files").apply { mkdirs() }
            override val cacheDir: File = File(root, "cache").apply { mkdirs() }
            override val externalCacheDir: File? = null
            override val externalStorageRoot: File? = null
        }
        return VaultDecoyService(storage, StreamCrypto(), SecureFileDeleter()) to root
    }
}
