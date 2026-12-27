package com.sabbirtop111.sabbircloud.presentation.components.glass

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.components.BrandWordmark

@Composable
fun GlassToolbarTitle(
    modifier: Modifier = Modifier,
    showBrand: Boolean = true,
    content: @Composable () -> Unit
) {
    GlassToolbarItem(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = TITLE_PADDING)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (showBrand) {
                BrandWordmark()
            }
            content()
        }
    }
}

private val TITLE_PADDING = 24.dp
