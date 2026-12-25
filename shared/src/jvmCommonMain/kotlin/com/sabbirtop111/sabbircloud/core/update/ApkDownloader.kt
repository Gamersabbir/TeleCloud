package com.sabbirtop111.sabbircloud.core.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Streams a release APK to [dest] on IO, reporting 0f..1f progress. A failed or
 * cancelled download deletes the partial file so a retry never installs a truncated APK
 * (which Android reports only as "App not installed").
 */
suspend fun downloadApkAsset(
    url: String,
    dest: File,
    onProgress: (Float) -> Unit
): File = withContext(Dispatchers.IO) {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 30_000
        readTimeout = 30_000
        setRequestProperty("User-Agent", "SABBIR-Cloud")
        setRequestProperty("Accept", "application/octet-stream")
    }

    try {
        val code = connection.responseCode
        if (code !in 200..299) error("HTTP $code")
        val total = connection.contentLengthLong

        connection.inputStream.use { input ->
            dest.outputStream().use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var downloaded = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    downloaded += read
                    if (total > 0) onProgress(downloaded.toFloat() / total)
                }
            }
        }

        onProgress(1f)
        dest
    } catch (t: Throwable) {
        runCatching { dest.delete() }
        throw t
    } finally {
        connection.disconnect()
    }
}
