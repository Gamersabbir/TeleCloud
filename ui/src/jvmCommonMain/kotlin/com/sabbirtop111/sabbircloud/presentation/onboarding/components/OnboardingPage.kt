package com.sabbirtop111.sabbircloud.presentation.onboarding.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.onboarding.PAGE_PADDING

@Composable
internal fun OnboardingPage(
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    title: String,
    description: String,
    brandTitle: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PAGE_PADDING, vertical = PAGE_VERTICAL_PADDING)
    ) {
        HeroShape(icon = icon, iconPainter = iconPainter)
        Spacer(Modifier.height(24.dp))
        StepTitle(title = title, description = description, brand = brandTitle)
        Spacer(Modifier.height(28.dp))
        content()
    }
}

private val PAGE_VERTICAL_PADDING = 24.dp
