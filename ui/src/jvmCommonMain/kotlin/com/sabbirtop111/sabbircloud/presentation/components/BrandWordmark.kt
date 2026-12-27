package com.sabbirtop111.sabbircloud.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sabbirtop111.sabbircloud.presentation.theme.brandFontFamily
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.app_name
import org.jetbrains.compose.resources.stringResource

/**
 * SABBIR CLOUD brand lockup: gradient cloud badge + two-tone wordmark
 * ("SABBIR" solid, "CLOUD" in shimmering Royal Blue to Cyan gradient).
 */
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
    val badgeBrush = Brush.linearGradient(listOf(scheme.primary, scheme.tertiary))
    val badgeShape = RoundedCornerShape(28)
    val nameParts = stringResource(Res.string.app_name).split(" ", limit = 2)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size((fontSize.value * 1.7f).dp)
                .clip(badgeShape)
                .background(badgeBrush)
                .border(1.dp, Color.White.copy(alpha = 0.25f), badgeShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Cloud,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size((fontSize.value * 1.05f).dp)
            )
        }

        Text(
            text = nameParts.firstOrNull().orEmpty(),
            fontFamily = brandFontFamily(),
            fontWeight = FontWeight.Black,
            fontSize = fontSize,
            letterSpacing = 1.2.sp,
            color = scheme.onSurface,
            maxLines = 1
        )

        if (nameParts.size > 1) {
            Text(
                text = nameParts[1],
                fontFamily = brandFontFamily(),
                fontWeight = FontWeight.Black,
                fontSize = fontSize,
                letterSpacing = 1.2.sp,
                style = TextStyle(brush = brush),
                maxLines = 1
            )
        }
    }
}
