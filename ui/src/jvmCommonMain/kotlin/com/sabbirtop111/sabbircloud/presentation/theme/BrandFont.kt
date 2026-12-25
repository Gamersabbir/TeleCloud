package com.sabbirtop111.sabbircloud.presentation.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.sabbirtop111.sabbircloud.resources.Res
import org.jetbrains.compose.resources.Font

/**
 * Inter (OFL, via @expo-google-fonts/inter) for the places where the app name is shown as a
 * brand wordmark: the welcome step, the home top bar and the About header.
 */
val BrandFontFamily = FontFamily(
    Font(Res.font.inter_semibold, FontWeight.SemiBold),
    Font(Res.font.inter_bold, FontWeight.Bold),
    Font(Res.font.inter_extrabold, FontWeight.ExtraBold),
    Font(Res.font.inter_black, FontWeight.Black)
)
