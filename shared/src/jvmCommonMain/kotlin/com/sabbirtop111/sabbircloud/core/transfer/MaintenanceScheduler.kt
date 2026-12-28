package com.sabbirtop111.sabbircloud.core.transfer

interface MaintenanceScheduler {

    fun scheduleUpdateCheck(enabled: Boolean)

    fun scheduleAll(
        backupEnabled: Boolean,
        backupIntervalHours: Int,
        wifiOnly: Boolean,
        chargingOnly: Boolean,
        instantBackup: Boolean = false,
        updateChecks: Boolean = true
    )

    fun setBackgroundWatch(enabled: Boolean)

    /** Re-arm the background watch after the task is swiped away. */
    fun scheduleWatchRestart() {}
}
