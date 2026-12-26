package com.sabbirtop111.sabbircloud.presentation.home.components

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.presentation.platform.LocalAppIcon
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.about_tagline
import com.sabbirtop111.sabbircloud.resources.common_upload
import com.sabbirtop111.sabbircloud.resources.files_add_files
import com.sabbirtop111.sabbircloud.resources.home_quick_backup
import com.sabbirtop111.sabbircloud.resources.home_bento_backup_sub
import com.sabbirtop111.sabbircloud.resources.home_bento_transfers_active
import com.sabbirtop111.sabbircloud.resources.home_bento_transfers_idle
import com.sabbirtop111.sabbircloud.resources.home_bento_upload_sub
import com.sabbirtop111.sabbircloud.resources.home_bento_vault_sub
import com.sabbirtop111.sabbircloud.resources.home_stat_backed_up
import com.sabbirtop111.sabbircloud.resources.home_stat_cloud_size
import com.sabbirtop111.sabbircloud.resources.home_welcome_title
import com.sabbirtop111.sabbircloud.resources.nav_files
import com.sabbirtop111.sabbircloud.resources.transfers
import com.sabbirtop111.sabbircloud.resources.trash
import org.jetbrains.compose.resources.stringResource

@Composable
fun QuickActionsRow(
    scanning: Boolean,
    activeTransferCount: Int,
    onUpload: () -> Unit,
    onBackupNow: () -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                modifier = Modifier.weight(1f),
                variant = BentoVariant.Primary,
                icon = Icons.Filled.Upload,
                label = stringResource(Res.string.common_upload),
                subtitle = stringResource(Res.string.home_bento_upload_sub),
                onClick = onUpload
            )
            QuickActionTile(
                modifier = Modifier.weight(1f),
                variant = BentoVariant.Mint,
                icon = Icons.Filled.CloudUpload,
                label = stringResource(Res.string.home_quick_backup),
                subtitle = stringResource(Res.string.home_bento_backup_sub),
                loading = scanning,
                onClick = onBackupNow
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                modifier = Modifier.weight(1f),
                variant = BentoVariant.Plain,
                icon = Icons.Filled.SwapVert,
                label = stringResource(Res.string.transfers),
                subtitle = if (activeTransferCount > 0) {
                    stringResource(Res.string.home_bento_transfers_active, activeTransferCount)
                } else {
                    stringResource(Res.string.home_bento_transfers_idle)
                },
                onClick = onOpenTransfers
            )
            QuickActionTile(
                modifier = Modifier.weight(1f),
                variant = BentoVariant.Dark,
                icon = Icons.Filled.Lock,
                label = stringResource(Res.string.trash),
                subtitle = stringResource(Res.string.home_bento_vault_sub),
                onClick = onOpenTrash
            )
        }
    }
}

private enum class BentoVariant { Primary, Mint, Plain, Dark }

@Composable
private fun QuickActionTile(
    modifier: Modifier = Modifier,
    variant: BentoVariant,
    icon: ImageVector,
    label: String,
    subtitle: String,
    loading: Boolean = false,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val tileBrush: Brush? = if (variant == BentoVariant.Primary) {
        Brush.horizontalGradient(listOf(scheme.primary, scheme.tertiary))
    } else {
        null
    }
    val tileColor = when (variant) {
        BentoVariant.Primary -> Color.Transparent
        BentoVariant.Mint -> scheme.tertiaryContainer
        BentoVariant.Plain -> scheme.surfaceContainer
        BentoVariant.Dark -> scheme.inverseSurface
    }
    val titleColor = when (variant) {
        BentoVariant.Primary -> Color.White
        BentoVariant.Mint -> scheme.onTertiaryContainer
        BentoVariant.Plain -> scheme.onSurface
        BentoVariant.Dark -> scheme.inverseOnSurface
    }
    val subtitleColor = when (variant) {
        BentoVariant.Primary -> Color.White.copy(alpha = 0.85f)
        BentoVariant.Mint -> scheme.onTertiaryContainer.copy(alpha = 0.75f)
        BentoVariant.Plain -> scheme.onSurfaceVariant
        BentoVariant.Dark -> scheme.inverseOnSurface.copy(alpha = 0.75f)
    }
    val chipColor = when (variant) {
        BentoVariant.Primary -> Color.White.copy(alpha = 0.22f)
        BentoVariant.Mint -> scheme.surface.copy(alpha = 0.55f)
        BentoVariant.Plain -> scheme.primaryContainer
        BentoVariant.Dark -> Color.White.copy(alpha = 0.16f)
    }
    val iconTint = when (variant) {
        BentoVariant.Primary -> Color.White
        BentoVariant.Mint -> scheme.tertiary
        BentoVariant.Plain -> scheme.primary
        BentoVariant.Dark -> scheme.inverseOnSurface
    }

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .then(
                when {
                    tileBrush != null -> Modifier.background(tileBrush)
                    else -> Modifier.background(tileColor)
                }
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(chipColor),
                contentAlignment = Alignment.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = if (variant == BentoVariant.Primary) Color.White else scheme.primary
                    )
                } else {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (variant == BentoVariant.Plain) {
                Spacer(Modifier.height(8.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(0f, h * 0.5f)
                        var x = 0f
                        val step = w / 24f
                        while (x <= w) {
                            val u = x / w
                            lineTo(x, h * 0.5f + kotlin.math.sin(u * 6.28318f) * h * 0.32f)
                            x += step
                        }
                    }
                    drawPath(
                        path = path,
                        color = scheme.primary.copy(alpha = 0.55f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

@Composable
fun StatsStrip(
    totalFiles: Int,
    backedUpCount: Int,
    cloudBytes: Long,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatBox(
            modifier = Modifier.weight(1f),
            value = totalFiles.toString(),
            label = stringResource(Res.string.nav_files)
        )
        StatBox(
            modifier = Modifier.weight(1f),
            value = backedUpCount.toString(),
            label = stringResource(Res.string.home_stat_backed_up)
        )
        StatBox(
            modifier = Modifier.weight(1f),
            value = Formatters.bytes(cloudBytes),
            label = stringResource(Res.string.home_stat_cloud_size)
        )
    }
}

@Composable
private fun StatBox(
    modifier: Modifier = Modifier,
    value: String,
    label: String
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WelcomeHero(
    onAddFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(scheme.primary, scheme.tertiary)
                )
            )
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LocalAppIcon.current(
            Modifier
                .size(72.dp)
                .clip(MaterialTheme.shapes.large)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(Res.string.home_welcome_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = scheme.onPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.about_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onPrimary.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(onClick = onAddFiles) {
            Text(stringResource(Res.string.files_add_files))
        }
    }
}
