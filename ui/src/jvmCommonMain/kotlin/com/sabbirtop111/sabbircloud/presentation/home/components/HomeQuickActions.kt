package com.sabbirtop111.sabbircloud.presentation.home.components

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Delete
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
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.Upload,
            label = stringResource(Res.string.common_upload),
            onClick = onUpload
        )
        QuickActionTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.CloudUpload,
            label = stringResource(Res.string.home_quick_backup),
            loading = scanning,
            onClick = onBackupNow
        )
        QuickActionTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.SwapVert,
            label = stringResource(Res.string.transfers),
            badgeCount = activeTransferCount,
            onClick = onOpenTransfers
        )
        QuickActionTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.Delete,
            label = stringResource(Res.string.trash),
            onClick = onOpenTrash
        )
    }
}

@Composable
private fun QuickActionTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    loading: Boolean = false,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 8.dp, top = 8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onError,
                    fontWeight = FontWeight.Bold
                )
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
