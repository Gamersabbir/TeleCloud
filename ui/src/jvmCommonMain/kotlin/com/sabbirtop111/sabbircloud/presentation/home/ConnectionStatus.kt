package com.sabbirtop111.sabbircloud.presentation.home

import com.sabbirtop111.sabbircloud.presentation.components.ConnectionIndicator
import org.jetbrains.compose.resources.StringResource

internal data class ConnectionStatus(
    val indicator: ConnectionIndicator,
    val labelRes: StringResource
)
