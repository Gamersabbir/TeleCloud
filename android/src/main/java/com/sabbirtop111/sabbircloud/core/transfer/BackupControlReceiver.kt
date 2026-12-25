package com.sabbirtop111.sabbircloud.core.transfer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sabbirtop111.sabbircloud.R
import com.sabbirtop111.sabbircloud.core.common.AppNotifications
import com.sabbirtop111.sabbircloud.domain.model.BackupSessionStatus
import com.sabbirtop111.sabbircloud.domain.repository.BackupRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Handles Pause/Resume actions on backup notifications, so a backup can be
 * controlled without opening the app.
 */
class BackupControlReceiver : BroadcastReceiver(), KoinComponent {

    private val backupRepository: BackupRepository by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val chatId = if (intent.hasExtra(AppNotifications.EXTRA_CHAT_ID)) {
            intent.getLongExtra(AppNotifications.EXTRA_CHAT_ID, 0L)
        } else {
            null
        }
        val notifications = AppNotifications(context)
        val pending = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val sessions = backupRepository.observeActiveSessions().first()
                val mine = sessions.filter { chatId == null || it.chatId == chatId }
                when (intent.action) {
                    AppNotifications.ACTION_PAUSE_BACKUP -> {
                        mine.filter { it.status == BackupSessionStatus.RUNNING }
                            .forEach { backupRepository.pauseBackup(it.id) }
                        notifications.notifyBackupPaused(
                            title = context.getString(R.string.notification_backup_paused_title),
                            message = context.getString(R.string.notification_backup_paused_message),
                            chatId = chatId
                        )
                    }

                    AppNotifications.ACTION_RESUME_BACKUP -> {
                        mine.filter { it.status == BackupSessionStatus.PAUSED }
                            .forEach { backupRepository.resumeBackup(it.id) }
                        notifications.cancelBackupPaused(chatId)
                    }
                }
            } catch (e: Exception) {
                // The in-app controls remain available; never crash from a tap.
                android.util.Log.w("BackupControl", "control action failed", e)
            } finally {
                pending.finish()
            }
        }
    }
}
