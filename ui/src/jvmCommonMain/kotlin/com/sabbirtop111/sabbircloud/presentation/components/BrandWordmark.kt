package com.sabbirtop111.sabbircloud.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sabbirtop111.sabbircloud.presentation.theme.brandFontFamily
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.app_name
import org.jetbrains.compose.resources.stringResource

/** "SABBIR CLOUD" brand line: cloud mark + gently shimmering Royal Blue to Cyan gradient text. */
@Composable
fun BrandWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 15.sp
) {
    val scheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "brandShimmer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "brandPhase"
    )
    val brush = Brush.linearGradient(
        colors = listOf(scheme.tertiary, scheme.primary, scheme.tertiary),
        start = Offset(-400f + phase * 800f, 0f),
        end = Offset(400f + phase * 800f, 0f)
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Cloud,
            contentDescription = null,
            tint = scheme.primary,
            modifier = Modifier.size((fontSize.value * 1.25f).dp)
        )
        Text(
            text = stringResource(Res.string.app_name),
            fontFamily = brandFontFamily(),
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
            letterSpacing = 1.4.sp,
            style = TextStyle(brush = brush),
            maxLines = 1,
            modifier = Modifier
        )
    }
}
