package com.sabbirtop111.sabbircloud.core.transfer

interface BackupResumeScheduler {
    fun resumeWhen(chargingOnly: Boolean, wifiOnly: Boolean)

    /** Schedules a wake-up after [delayMs]; used when a backup is held by quiet hours. */
    fun resumeAfterDelay(delayMs: Long) = Unit
}
