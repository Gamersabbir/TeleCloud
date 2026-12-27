package com.sabbirtop111.sabbircloud.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.sabbirtop111.sabbircloud.presentation.theme.brandFontFamily
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.app_name
import org.jetbrains.compose.resources.stringResource

/** "SABBIR CLOUD" brand line shown above the title on every top-level page. */
@Composable
fun BrandWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 15.sp
) {
    Text(
        text = stringResource(Res.string.app_name),
        fontFamily = brandFontFamily(),
        fontWeight = FontWeight.ExtraBold,
        fontSize = fontSize,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        modifier = modifier
    )
}
