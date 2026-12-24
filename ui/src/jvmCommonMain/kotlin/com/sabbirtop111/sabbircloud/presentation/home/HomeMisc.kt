package com.sabbirtop111.sabbircloud.presentation.home

import com.sabbirtop111.sabbircloud.core.network.NetworkStatus
import com.sabbirtop111.sabbircloud.core.permissions.AppPermission
import com.sabbirtop111.sabbircloud.core.telegram.TelegramConnectionState
import com.sabbirtop111.sabbircloud.domain.model.BackupHold
import com.sabbirtop111.sabbircloud.domain.model.BackupSession
import com.sabbirtop111.sabbircloud.domain.model.DriveChannel

internal data class HomeMisc(
    val syncing: Boolean,
    val session: BackupSession?,
    val connection: TelegramConnectionState,
    val network: NetworkStatus,
    val missing: List<AppPermission>,
    val activeDrive: DriveChannel?,
    val autoBackupEnabled: Boolean,
    val appLockEnabled: Boolean,
    val showArchivedSection: Boolean,
    val showHiddenSection: Boolean,
    val showRecentSection: Boolean,
    val backupHold: BackupHold?
)
