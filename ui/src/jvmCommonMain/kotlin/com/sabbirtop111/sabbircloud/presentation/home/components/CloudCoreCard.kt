package com.sabbirtop111.sabbircloud.presentation.home.components

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.file_count
import com.sabbirtop111.sabbircloud.resources.home_backup_now
import com.sabbirtop111.sabbircloud.resources.home_pending_label
import com.sabbirtop111.sabbircloud.resources.home_scanning
import com.sabbirtop111.sabbircloud.resources.home_stat_backed_up
import com.sabbirtop111.sabbircloud.resources.nav_files
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun CloudCoreCard(
    remoteBytes: Long,
    totalFiles: Int,
    backedUpCount: Int,
    pendingCount: Int,
    scanning: Boolean,
    backupRunning: Boolean = false,
    onBackupNow: () -> Unit,
    modifier: Modifier = Modifier,
    showBackupAction: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    val phase = if (backupRunning) runningWavePhase() else 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                Brush.linearGradient(
                    listOf(
                        scheme.primaryContainer.copy(alpha = 0.55f),
                        scheme.tertiaryContainer.copy(alpha = 0.4f),
                        scheme.surfaceContainer
                    )
                )
            )
            .border(
                width = 1.dp,
                color = scheme.primary.copy(alpha = 0.28f),
                shape = MaterialTheme.shapes.extraLarge
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            fun bgWave(amplitude: Float, phase: Float, baseY: Float, color: Color) {
                val w = size.width
                val path = Path().apply {
                    moveTo(0f, baseY)
                    var x = 0f
                    val step = w / 32f
                    while (x <= w) {
                        val u = x / w
                        val taper = sin(u * PI.toFloat()).coerceAtLeast(0.15f)
                        lineTo(x, baseY + sin(u * (2 * PI).toFloat() + phase) * amplitude * taper)
                        x += step
                    }
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            drawCircle(
                color = scheme.primary.copy(alpha = 0.10f),
                radius = size.minDimension * 0.32f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.92f, size.height * 0.08f)
            )
            drawCircle(
                color = scheme.tertiary.copy(alpha = 0.10f),
                radius = size.minDimension * 0.22f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.04f, size.height * 0.95f)
            )
            bgWave(size.height * 0.14f, 0.3f + phase, size.height * 0.66f, scheme.primary.copy(alpha = 0.20f))
            bgWave(size.height * 0.10f, 2.1f + phase, size.height * 0.82f, scheme.tertiary.copy(alpha = 0.18f))
        }
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Glass bubble with the real cloud size (mockup's "40.1 MB" bubble).
                Box(
                    modifier = Modifier
                        .size(118.dp)
                        .clip(CircleShape)
                        .background(scheme.surface.copy(alpha = 0.65f))
                        .border(
                            width = 1.5.dp,
                            color = scheme.primary.copy(alpha = 0.28f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = Formatters.bytes(remoteBytes),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = pluralStringResource(
                                Res.plurals.file_count,
                                totalFiles,
                                totalFiles
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(118.dp)
                ) {
                    WaveLines(
                        primary = scheme.primary,
                        tertiary = scheme.tertiary,
                        phase = phase,
                        modifier = Modifier.fillMaxWidth().height(118.dp)
                    )
                    Icon(
                        imageVector = Icons.Filled.CloudUpload,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(20.dp)
                            .graphicsLayer {
                                val pulse = 1f + 0.15f * sin(phase)
                                scaleX = pulse
                                scaleY = pulse
                            }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            if (totalFiles > 0) {
                val fraction = (backedUpCount.toFloat() / totalFiles).coerceIn(0f, 1f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(scheme.onSurface.copy(alpha = 0.08f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(scheme.primary, scheme.tertiary)
                                    )
                                )
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "${Formatters.percent(fraction)} · ${stringResource(Res.string.home_stat_backed_up)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (fraction >= 1f) Color(0xFF10B981) else scheme.primary,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackupAction) {
                    Button(
                        onClick = onBackupNow,
                        enabled = !scanning,
                        shape = CircleShape
                    ) {
                        if (scanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(Res.string.home_scanning),
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = stringResource(Res.string.home_backup_now),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                }

                CoreStat(
                    value = totalFiles.toString(),
                    label = stringResource(Res.string.nav_files)
                )
                Spacer(Modifier.width(18.dp))
                CoreStat(
                    value = backedUpCount.toString(),
                    label = stringResource(Res.string.home_stat_backed_up)
                )
                Spacer(Modifier.width(18.dp))
                CoreStat(
                    value = pendingCount.toString(),
                    label = stringResource(Res.string.home_pending_label)
                )
            }
        }
    }
}

@Composable
private fun CoreStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun runningWavePhase(): Float {
    val transition = rememberInfiniteTransition(label = "backupWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 2600, easing = LinearEasing)
        ),
        label = "backupWavePhase"
    )
    return phase
}

@Composable
private fun WaveLines(
    primary: Color,
    tertiary: Color,
    modifier: Modifier = Modifier,
    phase: Float = 0f
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        fun wavePath(amplitude: Float, phase: Float, baseY: Float): Path = Path().apply {
            moveTo(0f, baseY)
            var x = 0f
            val step = width / 32f
            while (x <= width) {
                val u = x / width
                val taper = sin(u * PI.toFloat()).coerceAtLeast(0.15f)
                val y = baseY + sin(u * (2 * PI).toFloat() + phase) * amplitude * taper
                lineTo(x, y)
                x += step
            }
        }

        drawPath(
            path = wavePath(height * 0.2f, 0.4f + phase, height * 0.42f),
            color = primary.copy(alpha = 0.75f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = wavePath(height * 0.16f, 2.1f + phase, height * 0.66f),
            color = tertiary.copy(alpha = 0.7f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(
            color = primary.copy(alpha = 0.9f),
            radius = 4.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(width * 0.72f, height * 0.3f)
        )
        drawRoundRect(
            color = primary.copy(alpha = 0.9f),
            topLeft = androidx.compose.ui.geometry.Offset(width * 0.62f, height * 0.62f),
            size = androidx.compose.ui.geometry.Size(14.dp.toPx(), 14.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
    }
}
