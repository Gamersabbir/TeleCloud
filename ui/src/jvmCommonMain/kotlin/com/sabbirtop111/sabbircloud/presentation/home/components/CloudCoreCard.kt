package com.sabbirtop111.sabbircloud.presentation.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.file_count
import com.sabbirtop111.sabbircloud.resources.home_backup_now
import com.sabbirtop111.sabbircloud.resources.home_cloudcore_title
import com.sabbirtop111.sabbircloud.resources.home_pending_label
import com.sabbirtop111.sabbircloud.resources.home_scanning
import com.sabbirtop111.sabbircloud.resources.home_stat_backed_up
import com.sabbirtop111.sabbircloud.resources.home_waiting_count
import com.sabbirtop111.sabbircloud.resources.nav_files
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CloudCoreCard(
    remoteBytes: Long,
    totalFiles: Int,
    backedUpCount: Int,
    pendingCount: Int,
    scanning: Boolean,
    onBackupNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.horizontalGradient(listOf(primary, tertiary)))
    ) {
        Wave(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(84.dp)
        )

        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudUpload,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(Res.string.home_cloudcore_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )

                Spacer(Modifier.weight(1f))

                if (pendingCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.home_waiting_count, pendingCount),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = Formatters.bytes(remoteBytes),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = pluralStringResource(Res.plurals.file_count, totalFiles, totalFiles),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f)
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoreStat(
                    modifier = Modifier.weight(1f),
                    value = totalFiles.toString(),
                    label = stringResource(Res.string.nav_files)
                )
                CoreStat(
                    modifier = Modifier.weight(1f),
                    value = backedUpCount.toString(),
                    label = stringResource(Res.string.home_stat_backed_up)
                )
                CoreStat(
                    modifier = Modifier.weight(1f),
                    value = pendingCount.toString(),
                    label = stringResource(Res.string.home_pending_label)
                )
            }

            if (showBackupAction) {
            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onBackupNow,
                enabled = !scanning,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { role(Role.Button) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = primary,
                    disabledContainerColor = Color.White.copy(alpha = 0.7f),
                    disabledContentColor = primary.copy(alpha = 0.6f)
                )
            ) {
                if (scanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = primary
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
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(Color.White.copy(alpha = 0.16f))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun Wave(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        fun wavePath(amplitude: Float, phase: Float, baseY: Float): Path = Path().apply {
            moveTo(0f, baseY)
            var x = 0f
            val step = width / 24f
            while (x <= width) {
                val y = baseY + kotlin.math.sin(x / width * 6.28318f + phase) * amplitude
                lineTo(x, y)
                x += step
            }
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }

        drawPath(
            path = wavePath(height * 0.22f, 0.6f, height * 0.45f),
            color = Color.White.copy(alpha = 0.10f)
        )
        drawPath(
            path = wavePath(height * 0.18f, 2.4f, height * 0.62f),
            color = Color.White.copy(alpha = 0.14f)
        )
    }
}

// Keep Offset import referenced for future wave anchors.
@Suppress("unused")
private val waveAnchor = Offset.Zero
