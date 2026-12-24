package com.sabbirtop111.sabbircloud.core.transfer

import com.sabbirtop111.sabbircloud.core.network.NetworkStatus
import com.sabbirtop111.sabbircloud.domain.model.BackupHold
import com.sabbirtop111.sabbircloud.domain.model.UserPreferences

/** Applies to backup transfers only; uploads and downloads the user starts are never held. */
object BackupGate {

    fun hold(prefs: UserPreferences, network: NetworkStatus, charging: Boolean): BackupHold? = when {
        prefs.backupChargingOnly && !charging -> BackupHold.CHARGER
        prefs.backupWifiOnly && network != NetworkStatus.UNMETERED -> BackupHold.WIFI
        else -> null
    }
}
