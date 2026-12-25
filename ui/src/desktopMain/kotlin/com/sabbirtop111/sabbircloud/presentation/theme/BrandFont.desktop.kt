package com.sabbirtop111.sabbircloud.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

@Composable
actual fun brandFontFamily(): FontFamily = FontFamily(
    Font("font/inter_semibold.ttf", FontWeight.SemiBold),
    Font("font/inter_bold.ttf", FontWeight.Bold),
    Font("font/inter_extrabold.ttf", FontWeight.ExtraBold),
    Font("font/inter_black.ttf", FontWeight.Black)
)
