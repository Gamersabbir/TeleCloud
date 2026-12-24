package com.sabbirtop111.sabbircloud.desktop.transfer

import com.sabbirtop111.sabbircloud.core.transfer.BackupResumeScheduler

class DesktopBackupResumeScheduler : BackupResumeScheduler {
    override fun resumeWhen(chargingOnly: Boolean, wifiOnly: Boolean) = Unit
}
