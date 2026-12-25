package com.sabbirtop111.sabbircloud.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import android.widget.RemoteViews
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sabbirtop111.sabbircloud.R
import com.sabbirtop111.sabbircloud.core.common.AppNotifications
import com.sabbirtop111.sabbircloud.data.local.dao.FileDao
import com.sabbirtop111.sabbircloud.data.repository.ActiveChannel
import com.sabbirtop111.sabbircloud.domain.repository.BackupRepository
import com.sabbirtop111.sabbircloud.presentation.MainActivity
import java.util.Date
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Home-screen widget showing the active drive's backup status: last backup
 * time and how many files are still waiting. Tapping it opens the app.
 */
class BackupWidgetProvider : AppWidgetProvider(), KoinComponent {

    private val activeChannel: ActiveChannel by inject()
    private val backupRepository: BackupRepository by inject()
    private val fileDao: FileDao by inject()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        scheduleRefresh(context)
    }

    internal suspend fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_backup)
        val chatId = activeChannel.id()

        val status: String
        val detail: String
        if (chatId == null) {
            status = context.getString(R.string.widget_never)
            detail = ""
        } else {
            val lastBackupAt = backupRepository.observeLastBackupAt(chatId).first()
            val aggregates = fileDao.observeHomeAggregates(chatId).first()
            status = if (lastBackupAt == null) {
                context.getString(R.string.widget_never)
            } else {
                context.getString(R.string.widget_last_backup, formatTime(lastBackupAt))
            }
            val pending = aggregates.queued + aggregates.localOnly
            detail = if (pending > 0) {
                context.getString(R.string.widget_pending, pending)
            } else {
                context.getString(R.string.widget_all_done)
            }
        }

        views.setTextViewText(R.id.widget_status, status)
        views.setTextViewText(R.id.widget_detail, detail)
        views.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    action = AppNotifications.ACTION_OPEN_DESTINATION
                    putExtra(AppNotifications.EXTRA_DESTINATION, AppNotifications.DESTINATION_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun formatTime(time: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            .format(Date(time))

    companion object {
        private const val REFRESH_WORK = "backup_widget_refresh"

        /** Fire-and-forget refresh of every placed widget, e.g. after a backup settles. */
        fun updateAll(context: Context) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                refreshAllNow(context)
            }
        }

        internal suspend fun refreshAllNow(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, BackupWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            val provider = BackupWidgetProvider()
            ids.forEach { provider.updateWidget(context, manager, it) }
        }

        fun scheduleRefresh(context: Context) {
            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                REFRESH_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        BackupWidgetProvider.refreshAllNow(applicationContext)
        return Result.success()
    }
}
