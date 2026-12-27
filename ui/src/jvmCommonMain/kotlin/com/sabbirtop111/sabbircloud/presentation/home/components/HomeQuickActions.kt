package com.sabbirtop111.sabbircloud.presentation.home.components

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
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
import com.sabbirtop111.sabbircloud.resources.files_add_files
import com.sabbirtop111.sabbircloud.resources.home_bento_transfers_active
import com.sabbirtop111.sabbircloud.resources.home_bento_transfers_idle
import com.sabbirtop111.sabbircloud.resources.home_bento_sync_sub
import com.sabbirtop111.sabbircloud.resources.home_bento_sync_title
import com.sabbirtop111.sabbircloud.resources.home_bento_upload_sub
import com.sabbirtop111.sabbircloud.resources.home_bento_upload_title
import com.sabbirtop111.sabbircloud.resources.home_bento_vault_sub
import com.sabbirtop111.sabbircloud.resources.home_bento_vault_title
import com.sabbirtop111.sabbircloud.resources.home_stat_backed_up
import com.sabbirtop111.sabbircloud.resources.home_stat_cloud_size
import com.sabbirtop111.sabbircloud.resources.home_welcome_title
import com.sabbirtop111.sabbircloud.resources.nav_files
import com.sabbirtop111.sabbircloud.resources.transfers
import org.jetbrains.compose.resources.stringResource

@Composable
fun QuickActionsRow(
    activeTransferCount: Int,
    onUpload: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenVault: () -> Unit,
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
                icon = Icons.Filled.CloudUpload,
                label = stringResource(Res.string.home_bento_upload_title),
                subtitle = stringResource(Res.string.home_bento_upload_sub),
                onClick = onUpload
            )
            QuickActionTile(
                modifier = Modifier.weight(1f),
                variant = BentoVariant.Mint,
                icon = Icons.Filled.Refresh,
                label = stringResource(Res.string.home_bento_sync_title),
                subtitle = stringResource(Res.string.home_bento_sync_sub),
                onClick = onSyncNow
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
                label = stringResource(Res.string.home_bento_vault_title),
                subtitle = stringResource(Res.string.home_bento_vault_sub),
                onClick = onOpenVault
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
    onClick: () -> Unit
) {
    val brush = when (variant) {
        BentoVariant.Primary -> Brush.linearGradient(
            listOf(Color(0xFF2563EB), Color(0xFF38BDF8))
        )

        BentoVariant.Mint -> Brush.linearGradient(
            listOf(Color(0xFF10B981), Color(0xFF38BDF8))
        )

        BentoVariant.Plain -> Brush.linearGradient(
            listOf(Color(0xFF4F46E5), Color(0xFF9333EA))
        )

        BentoVariant.Dark -> Brush.linearGradient(
            listOf(Color(0xFF1E293B), Color(0xFF0F172A))
        )
    }
    val iconTint = if (variant == BentoVariant.Dark) Color(0xFFFBBF24) else Color.White

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(brush)
            .border(1.dp, Color.White.copy(alpha = 0.14f), MaterialTheme.shapes.extraLarge)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 20.dp, y = (-20).dp)
                .size(80.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 26.dp, y = 26.dp)
                .size(104.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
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
