package com.sabbirtop111.sabbircloud.presentation.onboarding.components

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.sabbirtop111.sabbircloud.presentation.theme.brandFontFamily

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPlatformCapabilities

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StepTitle(title: String, description: String, brand: Boolean = false) {
    Column(
        modifier = Modifier
            .semantics(mergeDescendants = true) { heading() }
            .focusable(enabled = !LocalPlatformCapabilities.current.usesRemoteControl)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmallEmphasized.copy(
                fontFamily = if (brand) brandFontFamily() else FontFamily.Default,
                fontWeight = if (brand) FontWeight.Black else null,
                letterSpacing = if (brand) (-0.5).sp else TextUnit.Unspecified
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
