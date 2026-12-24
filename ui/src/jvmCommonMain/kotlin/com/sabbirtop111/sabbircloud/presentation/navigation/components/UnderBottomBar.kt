package com.sabbirtop111.sabbircloud.presentation.navigation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.sabbirtop111.sabbircloud.presentation.navigation.LocalBottomBarInset
import com.sabbirtop111.sabbircloud.presentation.navigation.LocalBottomBarHeight

/** Read per screen, so an outgoing screen's padding stays steady while it animates away. */
@Composable
internal fun UnderBottomBar(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalBottomBarInset provides LocalBottomBarHeight.current,
        content = content
    )
}
