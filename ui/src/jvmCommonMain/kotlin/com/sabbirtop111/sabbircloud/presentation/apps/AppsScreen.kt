package com.sabbirtop111.sabbircloud.presentation.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.presentation.components.IconTooltip
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassScaffold
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarItem
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarTitle
import com.sabbirtop111.sabbircloud.presentation.components.liftedTopAppBarColors
import com.sabbirtop111.sabbircloud.presentation.components.rememberToolbarLift
import com.sabbirtop111.sabbircloud.presentation.platform.InstalledAppInfo
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.apps_empty
import com.sabbirtop111.sabbircloud.resources.apps_filter_all
import com.sabbirtop111.sabbircloud.resources.apps_filter_system
import com.sabbirtop111.sabbircloud.resources.apps_filter_user
import com.sabbirtop111.sabbircloud.resources.apps_installed_count
import com.sabbirtop111.sabbircloud.resources.apps_open_info
import com.sabbirtop111.sabbircloud.resources.apps_search_hint
import com.sabbirtop111.sabbircloud.resources.apps_share_apk
import com.sabbirtop111.sabbircloud.resources.apps_title
import com.sabbirtop111.sabbircloud.resources.common_back
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    onBack: () -> Unit,
    viewModel: AppsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)

    GlassScaffold(
        snackbarHost = {},
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle {
                        Text(stringResource(Res.string.apps_title))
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
        if (state.loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    top = padding.calculateTopPadding() + 4.dp,
                    end = 12.dp,
                    bottom = padding.calculateBottomPadding() + 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = viewModel::setQuery,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(stringResource(Res.string.apps_search_hint)) },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, contentDescription = null)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(50)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.filter == AppsFilter.ALL,
                                onClick = { viewModel.setFilter(AppsFilter.ALL) },
                                label = { Text(stringResource(Res.string.apps_filter_all)) }
                            )
                            FilterChip(
                                selected = state.filter == AppsFilter.USER,
                                onClick = { viewModel.setFilter(AppsFilter.USER) },
                                label = { Text(stringResource(Res.string.apps_filter_user)) }
                            )
                            FilterChip(
                                selected = state.filter == AppsFilter.SYSTEM,
                                onClick = { viewModel.setFilter(AppsFilter.SYSTEM) },
                                label = { Text(stringResource(Res.string.apps_filter_system)) }
                            )
                        }

                        Text(
                            text = stringResource(Res.string.apps_installed_count, state.totalCount),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.apps.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(Res.string.apps_empty),
                            modifier = Modifier.padding(top = 48.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(state.apps, key = { it.packageName }) { app ->
                        AppRow(app = app, viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(app: InstalledAppInfo, viewModel: AppsViewModel) {
    var icon by remember(app.packageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(app.packageName) {
        icon = viewModel.loadIcon(app.packageName)
    }

    val subtitle = listOfNotNull(
        app.versionName.takeIf { it.isNotBlank() }?.let { "v$it" },
        Formatters.bytes(app.sizeBytes),
        stringResource(
            if (app.isSystem) Res.string.apps_filter_system else Res.string.apps_filter_user
        )
    ).joinToString(" · ")

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val current = icon
                if (current != null) {
                    Image(
                        bitmap = current,
                        contentDescription = null,
                        modifier = Modifier.size(42.dp)
                    )
                } else {
                    Icon(Icons.Filled.Apps, contentDescription = null)
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconTooltip(label = stringResource(Res.string.apps_open_info)) {
                IconButton(onClick = { viewModel.openInfo(app.packageName) }) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = stringResource(Res.string.apps_open_info)
                    )
                }
            }
            IconTooltip(label = stringResource(Res.string.apps_share_apk)) {
                IconButton(onClick = { viewModel.shareApp(app) }) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = stringResource(Res.string.apps_share_apk)
                    )
                }
            }
        }
    }
}
