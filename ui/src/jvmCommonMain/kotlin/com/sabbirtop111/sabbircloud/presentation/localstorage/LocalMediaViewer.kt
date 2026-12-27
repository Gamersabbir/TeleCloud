package com.sabbirtop111.sabbircloud.presentation.localstorage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.common.AppBackHandler
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaItem
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaPhoto
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaVideo
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.common_back
import com.sabbirtop111.sabbircloud.resources.localstorage_backed_up
import com.sabbirtop111.sabbircloud.resources.localstorage_backup
import com.sabbirtop111.sabbircloud.resources.localstorage_backup_failed_retry
import com.sabbirtop111.sabbircloud.resources.localstorage_open_external
import com.sabbirtop111.sabbircloud.resources.localstorage_uploading_percent
import org.jetbrains.compose.resources.stringResource
import java.io.File

/**
 * Full-screen Google-Photos-style viewer for device-local media: pinch-zoom
 * photos, in-app video playback, swipe between items, and a Backup action
 * that sends the current file to the cloud drive.
 */
@Composable
fun LocalMediaViewer(
    items: List<LocalMediaItem>,
    initialIndex: Int,
    backupStates: Map<String, LocalBackupState>,
    onBackup: (LocalMediaItem) -> Unit,
    onOpenExternal: (LocalMediaItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, items.lastIndex),
        pageCount = { items.size }
    )
    var chromeVisible by remember { mutableStateOf(true) }

    AppBackHandler(enabled = true, onBack = onDismiss)

    val currentIndex = pagerState.currentPage.coerceIn(0, items.lastIndex)
    val current = items[currentIndex]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val item = items[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { chromeVisible = !chromeVisible },
                contentAlignment = Alignment.Center
            ) {
                if (item.isVideo) {
                    LocalMediaVideo(
                        path = item.path,
                        active = page == currentIndex,
                        onOpenExternal = { onOpenExternal(item) },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LocalMediaPhoto(
                        model = File(item.path),
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        if (chromeVisible) {
            ViewerTopBar(
                item = current,
                index = currentIndex,
                total = items.size,
                onBack = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )
            ViewerBottomBar(
                item = current,
                backupState = backupStates[current.id],
                onBackup = { onBackup(current) },
                onOpenExternal = { onOpenExternal(current) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun ViewerTopBar(
    item: LocalMediaItem,
    index: Int,
    total: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.common_back),
                tint = Color.White
            )
        }
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = buildString {
                append(Formatters.dateTime(item.dateTakenMs))
                if (item.sizeBytes > 0) {
                    append(" · ")
                    append(Formatters.bytes(item.sizeBytes))
                }
                if (item.isVideo && item.durationMs != null && item.durationMs > 0) {
                    append(" · ")
                    append(Formatters.duration(item.durationMs))
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = "${index + 1} / $total",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ViewerBottomBar(
    item: LocalMediaItem,
    backupState: LocalBackupState?,
    onBackup: () -> Unit,
    onOpenExternal: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        if (backupState is LocalBackupState.Uploading) {
            LinearProgressIndicator(
                progress = { backupState.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
            )
            Spacer(Modifier.height(10.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackupButton(
                state = backupState,
                onBackup = onBackup,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            IconButton(
                onClick = onOpenExternal,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = Icons.Filled.OpenInNew,
                    contentDescription = stringResource(Res.string.localstorage_open_external),
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun BackupButton(
    state: LocalBackupState?,
    onBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val successGreen = Color(0xFF2E7D32)
    when (state) {
        is LocalBackupState.Uploading -> Button(
            onClick = {},
            enabled = false,
            modifier = modifier.height(50.dp),
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Filled.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(
                    Res.string.localstorage_uploading_percent,
                    (state.progress * 100).toInt()
                )
            )
        }

        is LocalBackupState.Done -> Button(
            onClick = {},
            enabled = false,
            modifier = modifier.height(50.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = successGreen,
                disabledContainerColor = successGreen,
                disabledContentColor = Color.White
            )
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(text = stringResource(Res.string.localstorage_backed_up))
        }

        is LocalBackupState.Failed -> Button(
            onClick = onBackup,
            modifier = modifier.height(50.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            )
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(text = stringResource(Res.string.localstorage_backup_failed_retry))
        }

        null -> Button(
            onClick = onBackup,
            modifier = modifier.height(50.dp),
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Filled.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(text = stringResource(Res.string.localstorage_backup))
        }
    }
}
