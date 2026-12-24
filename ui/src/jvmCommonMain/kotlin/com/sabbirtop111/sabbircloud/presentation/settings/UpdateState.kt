package com.sabbirtop111.sabbircloud.presentation.settings

import com.sabbirtop111.sabbircloud.core.update.AppRelease

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class Available(val release: AppRelease) : UpdateState
}
