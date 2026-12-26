package com.sabbirtop111.sabbircloud.presentation.platform

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.sabbirtop111.sabbircloud.core.common.SafeLog
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Downloads the update APK with the system DownloadManager (its own notification and
 * retries included), then opens the system installer for the downloaded file.
 */
class AndroidAppUpdater(context: Context) : AppUpdater {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var job: Job? = null

    @Volatile
    private var downloadId: Long = -1L

    override fun download(
        apkUrl: String,
        onProgress: (Float) -> Unit,
        onComplete: () -> Unit,
        onError: () -> Unit
    ) {
        cancel()
        job = scope.launch {
            try {
                val manager = appContext.getSystemService(DownloadManager::class.java)
                    ?: error("DownloadManager unavailable")

                val request = DownloadManager.Request(Uri.parse(apkUrl)).apply {
                    setTitle("SABBIR CLOUD update")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                    setMimeType(APK_MIME)
                    setDestinationInExternalFilesDir(
                        appContext,
                        Environment.DIRECTORY_DOWNLOADS,
                        APK_FILE_NAME
                    )
                }
                val id = manager.enqueue(request)
                downloadId = id

                var lastProgress = -2f
                while (isActive) {
                    val (status, progress) = queryStatus(manager, id)
                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            openInstaller(manager, id)
                            onComplete()
                            return@launch
                        }

                        DownloadManager.STATUS_FAILED -> {
                            SafeLog.w(TAG, "Update download failed")
                            onError()
                            return@launch
                        }

                        else -> {
                            if (progress != lastProgress) {
                                onProgress(progress)
                                lastProgress = progress
                            }
                        }
                    }
                    delay(POLL_MS)
                }
            } catch (throwable: Throwable) {
                SafeLog.w(TAG, "Update download failed", throwable)
                onError()
            }
        }
    }

    override fun cancel() {
        job?.cancel()
        job = null
        val id = downloadId
        downloadId = -1L
        if (id >= 0) {
            runCatching {
                appContext.getSystemService(DownloadManager::class.java)?.remove(id)
            }
        }
    }

    private fun queryStatus(manager: DownloadManager, id: Long): Pair<Int, Float> {
        val cursor = manager.query(DownloadManager.Query().setFilterById(id))
        cursor.use {
            if (!it.moveToFirst()) return DownloadManager.STATUS_PENDING to -1f
            val statusIndex = it.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val downloadedIndex = it.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val totalIndex = it.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val status = if (statusIndex >= 0) it.getInt(statusIndex) else DownloadManager.STATUS_PENDING
            val downloaded = if (downloadedIndex >= 0) it.getLong(downloadedIndex) else 0L
            val total = if (totalIndex >= 0) it.getLong(totalIndex) else -1L
            val progress = if (total > 0) {
                (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            } else {
                -1f
            }
            return status to progress
        }
    }

    private fun openInstaller(manager: DownloadManager, id: Long) {
        val uri = manager.getUriForDownloadedFile(id) ?: run {
            val file = File(
                appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                APK_FILE_NAME
            )
            FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                file
            )
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
    }

    private companion object {
        const val TAG = "AndroidAppUpdater"
        const val APK_FILE_NAME = "sabbircloud-update.apk"
        const val APK_MIME = "application/vnd.android.package-archive"
        const val POLL_MS = 400L
    }
}
