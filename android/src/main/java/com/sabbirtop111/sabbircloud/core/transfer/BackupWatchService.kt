package com.sabbirtop111.sabbircloud.core.transfer

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.sabbirtop111.sabbircloud.R
import com.sabbirtop111.sabbircloud.core.common.AppNotifications
import com.sabbirtop111.sabbircloud.core.common.AppResult
import com.sabbirtop111.sabbircloud.core.common.SafeLog
import com.sabbirtop111.sabbircloud.core.telegram.TelegramAuthState
import com.sabbirtop111.sabbircloud.domain.model.BackupTrigger
import com.sabbirtop111.sabbircloud.domain.repository.BackupRepository
import com.sabbirtop111.sabbircloud.domain.repository.SettingsRepository
import com.sabbirtop111.sabbircloud.domain.repository.TelegramAuthRepository
import com.sabbirtop111.sabbircloud.presentation.MainActivity
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.ext.android.inject

/**
 * Keeps the process alive while instant auto-backup is on, so folder watching keeps working
 * after the user closes the app. Some OEMs (notably ColorOS) freeze every background job of a
 * swiped-away app until the next manual launch; a foreground service is exempt from that.
 * Also sweeps every 15 minutes as the floor under the media trigger.
 */
class BackupWatchService : Service() {

    private val settingsRepository: SettingsRepository by inject()
    private val telegramAuthRepository: TelegramAuthRepository by inject()
    private val backupRepository: BackupRepository by inject()
    private val mediaTriggerScheduler: MediaTriggerScheduler by inject()
    private val appNotifications: AppNotifications by inject()

    private val maintenanceScheduler: MaintenanceScheduler by inject()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var watcher: Job? = null

    @Volatile
    private var notificationVisible: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        appNotifications.createChannels()
        ServiceCompat.startForeground(
            this,
            AppNotifications.NOTIFICATION_ID_WATCH,
            notification(notificationVisible),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )

        watcher?.cancel()
        watcher = scope.launch {
            while (isActive) {
                val keep = runCatching { tick() }
                    .getOrElse {
                        SafeLog.w(TAG, "Background watch tick failed", it)
                        true
                    }
                if (!keep) break
                delay(SWEEP_INTERVAL_MS.milliseconds)
            }
        }

        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Task swiped away. Where a foreground service keeps running this is a no-op;
        // where the process is killed anyway, an expedited restart brings the watch back.
        runCatching { maintenanceScheduler.scheduleWatchRestart() }
            .onFailure { SafeLog.w(TAG, "Watch restart scheduling failed", it) }
        super.onTaskRemoved(rootIntent)
    }

    /** Returns false when watch conditions no longer hold and the service should stop. */
    private suspend fun tick(): Boolean {
        val prefs = settingsRepository.preferences.first()
        if (!prefs.autoBackupEnabled || !prefs.instantBackupEnabled || !prefs.keepBackgroundWatch) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return false
        }

        if (prefs.watchNotificationEnabled != notificationVisible) {
            notificationVisible = prefs.watchNotificationEnabled
            ServiceCompat.startForeground(
                this,
                AppNotifications.NOTIFICATION_ID_WATCH,
                notification(notificationVisible),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        }

        mediaTriggerScheduler.schedule()
        runCatching {
            settingsRepository.update {
                it.copy(lastBackgroundCheckAt = System.currentTimeMillis())
            }
        }.onFailure { SafeLog.w(TAG, "Recording background check failed", it) }

        val started = telegramAuthRepository.startFromStoredCredentials()
        if (started is AppResult.Failure || started.getOrNull() != true) return true

        val ready = withTimeoutOrNull(AUTH_TIMEOUT_MS.milliseconds) {
            telegramAuthRepository.authState.first { it == TelegramAuthState.Ready }
        } != null
        if (!ready) return true

        backupRepository.startBackup(BackupTrigger.AUTOMATIC)
        SafeLog.d(TAG, "Background watch sweep finished")
        return true
    }

    private fun notification(visible: Boolean) =
        NotificationCompat.Builder(
            this,
            if (visible) AppNotifications.CHANNEL_BACKUP_WATCH
            else AppNotifications.CHANNEL_BACKUP_WATCH_HIDDEN
        )
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notification_watch_title))
            .setContentText(getString(R.string.notification_watch_text))
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    REQUEST_OPEN,
                    Intent(this, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "BackupWatchService"
        private const val REQUEST_OPEN = 1
        private const val SWEEP_INTERVAL_MS = 15 * 60_000L
        private const val AUTH_TIMEOUT_MS = 45_000L

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, BackupWatchService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, BackupWatchService::class.java))
        }
    }
}
