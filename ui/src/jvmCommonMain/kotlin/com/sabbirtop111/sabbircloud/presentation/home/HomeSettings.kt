package com.sabbirtop111.sabbircloud.presentation.home

import com.sabbirtop111.sabbircloud.domain.model.DriveChannel
import com.sabbirtop111.sabbircloud.domain.model.UserPreferences

internal data class HomeSettings(
    val prefs: UserPreferences,
    val syncing: Boolean,
    val activeDrive: DriveChannel?,
    val charging: Boolean
)
