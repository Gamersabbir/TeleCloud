package com.sabbirtop111.sabbircloud.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import java.io.File

@Composable
actual fun brandFontFamily(): FontFamily = remember {
    fun fontFromResource(name: String, weight: FontWeight): Font {
        val stream = object {}.javaClass.classLoader?.getResourceAsStream("font/$name")
            ?: error("Missing bundled font: $name")
        val temp = File.createTempFile("brandfont-", ".ttf")
        stream.use { input -> temp.outputStream().use { output -> input.copyTo(output) } }
        return Font(temp, weight)
    }

    FontFamily(
        fontFromResource("inter_semibold.ttf", FontWeight.SemiBold),
        fontFromResource("inter_bold.ttf", FontWeight.Bold),
        fontFromResource("inter_extrabold.ttf", FontWeight.ExtraBold),
        fontFromResource("inter_black.ttf", FontWeight.Black)
    )
}
