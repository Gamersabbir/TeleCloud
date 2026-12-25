package com.sabbirtop111.sabbircloud.core.transfer

import com.sabbirtop111.sabbircloud.core.network.NetworkStatus
import com.sabbirtop111.sabbircloud.domain.model.BackupHold
import com.sabbirtop111.sabbircloud.domain.model.UserPreferences

/** Applies to backup transfers only; uploads and downloads the user starts are never held. */
object BackupGate {

    /**
     * [nowMinutes] is the local minute of day (0..1439) supplied by the platform
     * caller; -1 means "unknown", in which case quiet hours never hold.
     */
    fun hold(
        prefs: UserPreferences,
        network: NetworkStatus,
        charging: Boolean,
        nowMinutes: Int = -1
    ): BackupHold? = when {
        nowMinutes >= 0 && isQuiet(prefs, nowMinutes) -> BackupHold.QUIET_HOURS
        prefs.backupChargingOnly && !charging -> BackupHold.CHARGER
        prefs.backupWifiOnly && network != NetworkStatus.UNMETERED -> BackupHold.WIFI
        else -> null
    }

    fun isQuiet(prefs: UserPreferences, nowMinutes: Int): Boolean =
        prefs.quietHoursEnabled &&
            isQuiet(prefs.quietStartMinutes, prefs.quietEndMinutes, nowMinutes)

    fun isQuiet(startMinutes: Int, endMinutes: Int, nowMinutes: Int): Boolean {
        val start = startMinutes.mod(24 * 60)
        val end = endMinutes.mod(24 * 60)
        val now = nowMinutes.mod(24 * 60)
        if (start == end) return false
        return if (start < end) {
            now in start until end
        } else {
            now >= start || now < end
        }
    }

    /** Minutes from [nowMinutes] until quiet hours end; 0 when not quiet then. */
    fun quietRemainingMinutes(prefs: UserPreferences, nowMinutes: Int): Int {
        if (!isQuiet(prefs, nowMinutes)) return 0
        val end = prefs.quietEndMinutes.mod(24 * 60)
        val remaining = (end - nowMinutes.mod(24 * 60)).mod(24 * 60)
        return if (remaining == 0) 24 * 60 else remaining
    }
}
