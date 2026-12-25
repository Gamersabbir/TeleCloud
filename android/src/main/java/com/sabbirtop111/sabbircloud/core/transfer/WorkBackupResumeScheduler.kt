package com.sabbirtop111.sabbircloud.core.transfer

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class WorkBackupResumeScheduler(
    private val context: Context
) : BackupResumeScheduler {

    override fun resumeWhen(chargingOnly: Boolean, wifiOnly: Boolean) {
        val request = OneTimeWorkRequestBuilder<BackupResumeWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiresCharging(chargingOnly)
                    .setRequiredNetworkType(
                        if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
                    )
                    .build()
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            BackupResumeWorker.UNIQUE_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    override fun resumeAfterDelay(delayMs: Long) {
        if (delayMs <= 0) return
        val request = OneTimeWorkRequestBuilder<BackupResumeWorker>()
            .setInitialDelay(delayMs, java.util.concurrent.TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            BackupResumeWorker.UNIQUE_NAME + "_quiet",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
