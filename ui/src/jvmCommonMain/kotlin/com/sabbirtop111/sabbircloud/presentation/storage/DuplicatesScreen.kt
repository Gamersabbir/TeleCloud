package com.sabbirtop111.sabbircloud.presentation.storage

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sabbirtop111.sabbircloud.domain.model.DriveFile
import com.sabbirtop111.sabbircloud.presentation.common.CollectSnackbarMessages
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.presentation.components.BottomBarSnackbarHost
import com.sabbirtop111.sabbircloud.presentation.components.FileThumbnail
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassScaffold
import com.sabbirtop111.sabbircloud.presentation.components.liftedTopAppBarColors
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.common_back
import com.sabbirtop111.sabbircloud.resources.duplicates_copies
import com.sabbirtop111.sabbircloud.resources.duplicates_empty
import com.sabbirtop111.sabbircloud.resources.duplicates_remove
import com.sabbirtop111.sabbircloud.resources.duplicates_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun DuplicatesScreen(
    onBack: () -> Unit,
    onOpenFile: (String) -> Unit,
    viewModel: DuplicatesViewModel = koinViewModel()
) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    CollectSnackbarMessages(viewModel.messages, snackbarHostState)

    GlassScaffold(
        snackbarHost = { BottomBarSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(false),
                title = { Text(stringResource(Res.string.duplicates_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.common_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (groups.isEmpty()) {
            Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(Res.string.duplicates_empty))
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(groups, key = { group -> group.files.firstOrNull()?.id ?: group.hashCode() }) { group ->
                    DuplicateGroupSection(
                        group = group,
                        onOpenFile = onOpenFile,
                        onRemoveExtras = { viewModel.removeExtras(group) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DuplicateGroupSection(
    group: DuplicateGroup,
    onOpenFile: (String) -> Unit,
    onRemoveExtras: () -> Unit
) {
    Column {
        val first = group.files.firstOrNull()
        Text(
            text = stringResource(
                Res.string.duplicates_copies,
                group.files.size,
                Formatters.bytes(group.totalBytes)
            ),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )

        group.files.forEach { file ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpenFile(file.id) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FileThumbnail(
                    file = file,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Formatters.bytes(file.sizeBytes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (first != null && group.files.size > 1) {
            TextButton(onClick = onRemoveExtras) {
                Text(stringResource(Res.string.duplicates_remove))
            }
        }
    }
}
