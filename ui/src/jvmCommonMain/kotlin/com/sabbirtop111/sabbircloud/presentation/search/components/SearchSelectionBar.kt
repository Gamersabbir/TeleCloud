package com.sabbirtop111.sabbircloud.presentation.search.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.sabbirtop111.sabbircloud.presentation.components.ActionMenu
import com.sabbirtop111.sabbircloud.presentation.components.IconTooltip
import com.sabbirtop111.sabbircloud.presentation.components.MenuAction
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarItem
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarTitle
import com.sabbirtop111.sabbircloud.presentation.components.liftedTopAppBarColors
import com.sabbirtop111.sabbircloud.presentation.search.SearchUiState
import com.sabbirtop111.sabbircloud.presentation.search.SearchViewModel
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.common_actions
import com.sabbirtop111.sabbircloud.resources.common_clear
import com.sabbirtop111.sabbircloud.resources.common_select_all
import com.sabbirtop111.sabbircloud.resources.files_move
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchSelectionBar(
    state: SearchUiState,
    lifted: Boolean,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    viewModel: SearchViewModel,
    actions: List<MenuAction>,
    onMove: () -> Unit
) {
    TopAppBar(
        colors = liftedTopAppBarColors(lifted),
        title = {
            GlassToolbarTitle(showBrand = false) { Text(state.selection.size.toString()) }
        },
        navigationIcon = {
            GlassToolbarItem {
                IconTooltip(label = stringResource(Res.string.common_clear)) {
                    IconButton(onClick = viewModel::clearSelection) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(Res.string.common_clear)
                        )
                    }
                }
            }
        },
        actions = {
            GlassToolbarItem {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTooltip(label = stringResource(Res.string.common_select_all)) {
                        IconButton(onClick = viewModel::selectAll) {
                            Icon(
                                Icons.Filled.SelectAll,
                                contentDescription = stringResource(Res.string.common_select_all)
                            )
                        }
                    }

                    IconTooltip(label = stringResource(Res.string.files_move)) {
                        IconButton(onClick = onMove) {
                            Icon(
                                Icons.AutoMirrored.Filled.DriveFileMove,
                                contentDescription = stringResource(Res.string.files_move)
                            )
                        }
                    }

                    Box {
                        IconTooltip(label = stringResource(Res.string.common_actions)) {
                            IconButton(onClick = { onMenuExpandedChange(true) }) {
                                Icon(
                                    Icons.Filled.MoreVert,
                                    contentDescription = stringResource(Res.string.common_actions)
                                )
                            }
                        }

                        ActionMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { onMenuExpandedChange(false) },
                            actions = actions
                        )
                    }
                }
            }
        }
    )
}
