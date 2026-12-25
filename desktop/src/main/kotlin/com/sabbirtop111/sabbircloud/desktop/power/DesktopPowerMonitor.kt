package com.sabbirtop111.sabbircloud.desktop.power

import com.sabbirtop111.sabbircloud.core.power.PowerMonitor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class DesktopPowerMonitor : PowerMonitor {
    override val charging: Flow<Boolean> = flowOf(true)

    override fun isCharging(): Boolean = true
}
