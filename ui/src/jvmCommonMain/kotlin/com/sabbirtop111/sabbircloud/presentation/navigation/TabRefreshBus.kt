package com.sabbirtop111.sabbircloud.presentation.navigation

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** One-shot "refresh this tab" signals emitted by double-tapping its dock icon. */
object TabRefreshBus {
    private val _events = MutableSharedFlow<TopLevelDestination>(extraBufferCapacity = 4)
    val events: SharedFlow<TopLevelDestination> = _events.asSharedFlow()

    fun emit(destination: TopLevelDestination) {
        _events.tryEmit(destination)
    }
}
