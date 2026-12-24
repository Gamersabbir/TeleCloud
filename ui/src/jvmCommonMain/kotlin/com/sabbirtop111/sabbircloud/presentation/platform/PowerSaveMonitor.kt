package com.sabbirtop111.sabbircloud.presentation.platform

import kotlinx.coroutines.flow.Flow

interface PowerSaveMonitor {

    val powerSaving: Flow<Boolean>
}
