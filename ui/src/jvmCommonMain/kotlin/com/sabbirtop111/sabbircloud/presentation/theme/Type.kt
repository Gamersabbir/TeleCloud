package com.sabbirtop111.sabbircloud.presentation.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified

private const val SCALE = 0.9f

private fun TextUnit.scaled(): TextUnit = if (isSpecified) this * SCALE else this

private fun TextStyle.scaled(): TextStyle = copy(
    fontSize = fontSize.scaled(),
    lineHeight = lineHeight.scaled()
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val SabbirCloudTypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.scaled(),
        displayLargeEmphasized = base.displayLargeEmphasized.scaled(),
        displayMedium = base.displayMedium.scaled(),
        displayMediumEmphasized = base.displayMediumEmphasized.scaled(),
        displaySmall = base.displaySmall.scaled(),
        displaySmallEmphasized = base.displaySmallEmphasized.scaled(),
        headlineLarge = base.headlineLarge.scaled(),
        headlineLargeEmphasized = base.headlineLargeEmphasized.scaled(),
        headlineMedium = base.headlineMedium.scaled(),
        headlineMediumEmphasized = base.headlineMediumEmphasized.scaled(),
        headlineSmall = base.headlineSmall.scaled(),
        headlineSmallEmphasized = base.headlineSmallEmphasized.scaled(),
        titleLarge = base.titleLarge.scaled(),
        titleLargeEmphasized = base.titleLargeEmphasized.scaled(),
        titleMedium = base.titleMedium.scaled(),
        titleMediumEmphasized = base.titleMediumEmphasized.scaled(),
        titleSmall = base.titleSmall.scaled(),
        titleSmallEmphasized = base.titleSmallEmphasized.scaled(),
        bodyLarge = base.bodyLarge.scaled(),
        bodyLargeEmphasized = base.bodyLargeEmphasized.scaled(),
        bodyMedium = base.bodyMedium.scaled(),
        bodyMediumEmphasized = base.bodyMediumEmphasized.scaled(),
        bodySmall = base.bodySmall.scaled(),
        bodySmallEmphasized = base.bodySmallEmphasized.scaled(),
        labelLarge = base.labelLarge.scaled(),
        labelLargeEmphasized = base.labelLargeEmphasized.scaled(),
        labelMedium = base.labelMedium.scaled(),
        labelMediumEmphasized = base.labelMediumEmphasized.scaled(),
        labelSmall = base.labelSmall.scaled(),
        labelSmallEmphasized = base.labelSmallEmphasized.scaled()
    )
}

/**
 * Applies [fontFamily] to every text style so the whole app renders in the
 * bundled Inter family instead of the device default font (which themed
 * devices may replace with a display/handwriting font).
 */
fun Typography.withFontFamily(fontFamily: FontFamily): Typography = copy(
    displayLarge = displayLarge.copy(fontFamily = fontFamily),
    displayLargeEmphasized = displayLargeEmphasized.copy(fontFamily = fontFamily),
    displayMedium = displayMedium.copy(fontFamily = fontFamily),
    displayMediumEmphasized = displayMediumEmphasized.copy(fontFamily = fontFamily),
    displaySmall = displaySmall.copy(fontFamily = fontFamily),
    displaySmallEmphasized = displaySmallEmphasized.copy(fontFamily = fontFamily),
    headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
    headlineLargeEmphasized = headlineLargeEmphasized.copy(fontFamily = fontFamily),
    headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
    headlineMediumEmphasized = headlineMediumEmphasized.copy(fontFamily = fontFamily),
    headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
    headlineSmallEmphasized = headlineSmallEmphasized.copy(fontFamily = fontFamily),
    titleLarge = titleLarge.copy(fontFamily = fontFamily),
    titleLargeEmphasized = titleLargeEmphasized.copy(fontFamily = fontFamily),
    titleMedium = titleMedium.copy(fontFamily = fontFamily),
    titleMediumEmphasized = titleMediumEmphasized.copy(fontFamily = fontFamily),
    titleSmall = titleSmall.copy(fontFamily = fontFamily),
    titleSmallEmphasized = titleSmallEmphasized.copy(fontFamily = fontFamily),
    bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
    bodyLargeEmphasized = bodyLargeEmphasized.copy(fontFamily = fontFamily),
    bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
    bodyMediumEmphasized = bodyMediumEmphasized.copy(fontFamily = fontFamily),
    bodySmall = bodySmall.copy(fontFamily = fontFamily),
    bodySmallEmphasized = bodySmallEmphasized.copy(fontFamily = fontFamily),
    labelLarge = labelLarge.copy(fontFamily = fontFamily),
    labelLargeEmphasized = labelLargeEmphasized.copy(fontFamily = fontFamily),
    labelMedium = labelMedium.copy(fontFamily = fontFamily),
    labelMediumEmphasized = labelMediumEmphasized.copy(fontFamily = fontFamily),
    labelSmall = labelSmall.copy(fontFamily = fontFamily),
    labelSmallEmphasized = labelSmallEmphasized.copy(fontFamily = fontFamily)
)
