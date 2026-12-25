package com.sabbirtop111.sabbircloud.core.transfer

import android.content.Context
import com.sabbirtop111.sabbircloud.R
import com.sabbirtop111.sabbircloud.core.common.AppNotifications

class AndroidDamagedUploadNotifier(
    private val context: Context,
    private val damagedUploads: DamagedUploads,
    private val appNotifications: AppNotifications,
    private val driveLabels: DriveLabels
) : DamagedUploadNotifier {

    override suspend fun report(fileName: String, chatId: Long?) {
        if (damagedUploads.isShown) {
            damagedUploads.add(fileName)
        } else {
            appNotifications.notifyFailure(
                title = driveLabels.titled(
                    context.getString(R.string.notification_upload_damaged),
                    chatId
                ),
                message = fileName,
                chatId = chatId
            )
        }
    }
}
