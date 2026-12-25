package com.sabbirtop111.sabbircloud.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily

// Desktop has no resource-id Font factory in this Compose version, and Compose
// Resources fonts are not generated under the custom resources directory, so the
// wordmark falls back to the platform font here. Android uses the bundled Inter TTFs.
@Composable
actual fun brandFontFamily(): FontFamily = FontFamily.Default
