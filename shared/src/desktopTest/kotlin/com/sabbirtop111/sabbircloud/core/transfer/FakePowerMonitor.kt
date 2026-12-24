package com.sabbirtop111.sabbircloud.core.transfer

import com.sabbirtop111.sabbircloud.core.power.PowerMonitor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakePowerMonitor(initial: Boolean) : PowerMonitor {
    private val state = MutableStateFlow(initial)
    override val charging: Flow<Boolean> = state

    override fun isCharging(): Boolean = state.value
}
