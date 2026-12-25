package com.sabbirtop111.sabbircloud.data.repository

import com.sabbirtop111.sabbircloud.core.files.AppStoragePaths
import com.sabbirtop111.sabbircloud.testing.unused
import java.io.File

internal class FakeStoragePaths : AppStoragePaths by unused() {
    private val root = File.createTempFile("sabbircloud-paths", "").also {
        it.delete()
        it.mkdirs()
    }

    override val cacheDir: File = File(root, "cache").also { it.mkdirs() }
    override val filesDir: File = File(root, "files").also { it.mkdirs() }
}
