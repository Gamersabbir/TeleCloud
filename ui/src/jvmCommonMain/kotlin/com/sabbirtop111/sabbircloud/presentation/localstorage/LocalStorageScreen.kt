package com.sabbirtop111.sabbircloud.presentation.localstorage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil3.compose.AsyncImage
import com.sabbirtop111.sabbircloud.domain.model.FileCategory
import com.sabbirtop111.sabbircloud.domain.repository.FileRepository
import com.sabbirtop111.sabbircloud.domain.repository.TransferRepository
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.presentation.components.EmptyState
import com.sabbirtop111.sabbircloud.presentation.components.IconTooltip
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassScaffold
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarItem
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarTitle
import com.sabbirtop111.sabbircloud.presentation.components.glassAwareTopAppBarColors
import com.sabbirtop111.sabbircloud.presentation.components.label
import com.sabbirtop111.sabbircloud.presentation.gallery.components.DayHeaderRow
import com.sabbirtop111.sabbircloud.presentation.platform.LocalLocalMediaScanner
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaItem
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.common_back
import com.sabbirtop111.sabbircloud.resources.localstorage_all
import com.sabbirtop111.sabbircloud.resources.localstorage_empty_desc
import com.sabbirtop111.sabbircloud.resources.localstorage_empty_title
import com.sabbirtop111.sabbircloud.resources.localstorage_filtered_count
import com.sabbirtop111.sabbircloud.resources.localstorage_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalStorageScreen(onBack: () -> Unit) {
    val scanner = LocalLocalMediaScanner.current
    val fileRepository = koinInject<FileRepository>()
    val transferRepository = koinInject<TransferRepository>()
    val factory = remember(scanner, fileRepository, transferRepository) {
        viewModelFactory {
            initializer {
                LocalStorageViewModel(scanner, fileRepository, transferRepository)
            }
        }
    }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    val viewModel: LocalStorageViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    GlassScaffold(
        topBar = {
            TopAppBar(
                colors = glassAwareTopAppBarColors(),
                title = {
                    GlassToolbarTitle {
                        Text(stringResource(Res.string.localstorage_title))
                    }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconTooltip(label = stringResource(Res.string.common_back)) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(Res.string.common_back)
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
        ) {
            Text(
                text = stringResource(
                    Res.string.localstorage_filtered_count,
                    state.photoCount,
                    state.videoCount
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LocalFilterChip(
                    label = stringResource(Res.string.localstorage_all),
                    selected = state.filter == LocalMediaFilter.ALL,
                    onClick = { viewModel.setFilter(LocalMediaFilter.ALL) }
                )
                LocalFilterChip(
                    label = FileCategory.IMAGE.label(),
                    selected = state.filter == LocalMediaFilter.PHOTOS,
                    onClick = { viewModel.setFilter(LocalMediaFilter.PHOTOS) }
                )
                LocalFilterChip(
                    label = FileCategory.VIDEO.label(),
                    selected = state.filter == LocalMediaFilter.VIDEOS,
                    onClick = { viewModel.setFilter(LocalMediaFilter.VIDEOS) }
                )
            }

            when {
                state.loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }

                state.items.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.PhotoLibrary,
                    title = stringResource(Res.string.localstorage_empty_title),
                    description = stringResource(Res.string.localstorage_empty_desc),
                    modifier = Modifier.padding(top = 24.dp)
                )

                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 4.dp,
                        bottom = 12.dp + padding.calculateBottomPadding()
                    ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        items = state.items,
                        key = { it.key },
                        span = { item ->
                            if (item is LocalListItem.DayHeader) {
                                GridItemSpan(maxLineSpan)
                            } else {
                                GridItemSpan(1)
                            }
                        }
                    ) { item ->
                        when (item) {
                            is LocalListItem.DayHeader -> DayHeaderRow(
                                dayStartMillis = item.dayStartMillis
                            )

                            is LocalListItem.Media -> LocalMediaTile(
                                item = item.item,
                                backupState = state.backupStates[item.item.id],
                                onClick = {
                                    viewerIndex = state.media.indexOf(item.item)
                                        .takeIf { it >= 0 }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    viewerIndex?.let { index ->
        if (index in state.media.indices) {
            LocalMediaViewer(
                items = state.media,
                initialIndex = index,
                backupStates = state.backupStates,
                onBackup = { viewModel.backup(it) },
                onOpenExternal = { viewModel.open(it) },
                onDismiss = { viewerIndex = null },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun LocalFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerHighest
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LocalMediaTile(
    item: LocalMediaItem,
    backupState: LocalBackupState?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        AsyncImage(
            model = File(item.path),
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (backupState != null) {
            BackupBadge(
                state = backupState,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
            )
        }

        if (item.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }

            item.durationMs?.takeIf { it > 0L }?.let { duration ->
                Text(
                    text = Formatters.duration(duration),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun BackupBadge(
    state: LocalBackupState,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            is LocalBackupState.Done -> Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF66BB6A),
                modifier = Modifier.size(13.dp)
            )

            is LocalBackupState.Uploading -> CircularProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.size(13.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )

            is LocalBackupState.Failed -> Icon(
                imageVector = Icons.Filled.Error,
                contentDescription = null,
                tint = Color(0xFFEF5350),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
