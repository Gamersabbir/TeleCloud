package com.sabbirtop111.sabbircloud.presentation.proxy.components

import androidx.compose.runtime.Composable
import com.sabbirtop111.sabbircloud.core.telegram.TelegramProxyType
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.proxy_type_http
import com.sabbirtop111.sabbircloud.resources.proxy_type_mtproto
import com.sabbirtop111.sabbircloud.resources.proxy_type_socks5
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun typeLabel(type: TelegramProxyType): String = stringResource(
    when (type) {
        TelegramProxyType.SOCKS5 -> Res.string.proxy_type_socks5
        TelegramProxyType.MTPROTO -> Res.string.proxy_type_mtproto
        TelegramProxyType.HTTP -> Res.string.proxy_type_http
    }
)
