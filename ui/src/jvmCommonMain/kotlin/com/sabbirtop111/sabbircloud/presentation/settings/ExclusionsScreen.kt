package com.sabbirtop111.sabbircloud.presentation.settings

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sabbirtop111.sabbircloud.domain.model.Exclusion
import com.sabbirtop111.sabbircloud.domain.model.ExclusionType
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.presentation.common.add
import com.sabbirtop111.sabbircloud.presentation.components.CollectionShortcuts
import com.sabbirtop111.sabbircloud.presentation.components.ConfirmDialog
import com.sabbirtop111.sabbircloud.presentation.components.EmptyState
import com.sabbirtop111.sabbircloud.presentation.components.IconTooltip
import com.sabbirtop111.sabbircloud.presentation.components.VerticalScrollbar
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassScaffold
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarItem
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarTitle
import com.sabbirtop111.sabbircloud.presentation.components.keyboardCollection
import com.sabbirtop111.sabbircloud.presentation.components.keyboardCollectionItem
import com.sabbirtop111.sabbircloud.presentation.components.liftedTopAppBarColors
import com.sabbirtop111.sabbircloud.presentation.components.rememberKeyboardCollection
import com.sabbirtop111.sabbircloud.presentation.components.rememberToolbarLift
import com.sabbirtop111.sabbircloud.presentation.settings.dialogs.AddExclusionDialog
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.common_back
import com.sabbirtop111.sabbircloud.resources.exclusions_dot_names
import com.sabbirtop111.sabbircloud.resources.settings_add_exclusion
import com.sabbirtop111.sabbircloud.resources.settings_excluded_files_folders_skipped
import com.sabbirtop111.sabbircloud.resources.settings_exclusion_remove_message
import com.sabbirtop111.sabbircloud.resources.settings_exclusions
import com.sabbirtop111.sabbircloud.resources.settings_no_exclusions
import com.sabbirtop111.sabbircloud.resources.settings_remove
import com.sabbirtop111.sabbircloud.resources.settings_remove_exclusion
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExclusionsScreen(
    onBack: () -> Unit,
    viewModel: ExclusionsViewModel = koinViewModel()
) {
    val exclusions by viewModel.exclusions.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var exclusionToRemove by remember { mutableStateOf<Exclusion?>(null) }

    exclusionToRemove?.let { exclusion ->
        ConfirmDialog(
            title = stringResource(Res.string.settings_remove_exclusion),
            message = stringResource(Res.string.settings_exclusion_remove_message, exclusion.value),
            confirmLabel = stringResource(Res.string.settings_remove),
            destructive = true,
            onConfirm = {
                exclusionToRemove = null
                viewModel.remove(exclusion.id)
            },
            onDismiss = { exclusionToRemove = null }
        )
    }

    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)

    GlassScaffold(
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle { Text(stringResource(Res.string.settings_exclusions)) }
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
        },
        floatingActionButton = {
            IconTooltip(label = stringResource(Res.string.settings_add_exclusion)) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = stringResource(Res.string.settings_add_exclusion)
                    )
                }
            }
        }
    ) { padding ->
        if (exclusions.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Block,
                title = stringResource(Res.string.settings_no_exclusions),
                description = stringResource(Res.string.settings_excluded_files_folders_skipped),
                modifier = Modifier.padding(padding)
            )
            return@GlassScaffold
        }

        val keyboard = rememberKeyboardCollection(listState)
        val shortcuts = CollectionShortcuts(
            onToggleSelect = { index ->
                exclusions.getOrNull(index)?.let { viewModel.setEnabled(it.id, !it.enabled) }
            },
            onDelete = { index -> exclusions.getOrNull(index)?.let { exclusionToRemove = it } },
            onBack = onBack
        )

        Box {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .keyboardCollection(keyboard, exclusions.size, shortcuts),
                contentPadding = padding.add(top = 8.dp, bottom = 96.dp)
            ) {
                itemsIndexed(exclusions, key = { _, it -> it.id }) { index, exclusion ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val actions = Modifier.focusProperties { canFocus = keyboard.current == index }

                    Row(
                        modifier = Modifier
                            .keyboardCollectionItem(keyboard, index)
                            .animateItem()
                            .fillMaxWidth()
                            .toggleable(
                                value = exclusion.enabled,
                                interactionSource = interactionSource,
                                indication = ripple(),
                                role = Role.Switch,
                                onValueChange = { viewModel.setEnabled(exclusion.id, it) }
                            )
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayValue(exclusion),
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = labelFor(exclusion.type),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = exclusion.enabled,
                            onCheckedChange = null
                        )

                        IconTooltip(label = stringResource(Res.string.settings_remove)) {
                            IconButton(onClick = { exclusionToRemove = exclusion }, modifier = actions) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = stringResource(Res.string.settings_remove)
                                )
                            }
                        }
                    }
                }
            }

            VerticalScrollbar(
                listState,
                PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding()
                )
            )
        }
    }

    if (showAddDialog) {
        AddExclusionDialog(
            onAdd = { type, value ->
                viewModel.add(type, value)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun displayValue(exclusion: Exclusion): String = when (exclusion.type) {
    ExclusionType.HIDDEN -> stringResource(Res.string.exclusions_dot_names)
    ExclusionType.MAX_SIZE -> exclusion.value.toLongOrNull()?.let(Formatters::bytes) ?: exclusion.value
    else -> exclusion.value
}
