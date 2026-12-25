package com.sabbirtop111.sabbircloud.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily

/**
 * Inter for the places where the app name is shown as a brand wordmark: the welcome
 * step, the home top bar and the About header. Platform fonts are loaded from the
 * bundled TTFs (OFL) instead of Compose Resources.
 */
@Composable
expect fun brandFontFamily(): FontFamily
