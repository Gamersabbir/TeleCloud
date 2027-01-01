package com.sabbirtop111.sabbircloud.presentation.home.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.collection.CollectionType
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.presentation.common.add
import com.sabbirtop111.sabbircloud.presentation.components.GroupedList
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.collection_offline_on_device
import com.sabbirtop111.sabbircloud.resources.home_active_transfers
import com.sabbirtop111.sabbircloud.resources.home_deleted_files_kept_removal
import com.sabbirtop111.sabbircloud.resources.home_transfer_history
import com.sabbirtop111.sabbircloud.resources.home_transfer_history_subtitle
import com.sabbirtop111.sabbircloud.resources.trash
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CollectionLinks(
    showArchived: Boolean,
    showHidden: Boolean,
    activeTransferCount: Int,
    offlineBytes: Long,
    onOpenCollection: (CollectionType) -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenTrash: () -> Unit
) {
    GroupedList(horizontalPadding = 0.dp) {
        CollectionType.entries.forEach { collection ->
            val visible = when (collection) {
                CollectionType.ARCHIVED -> showArchived
                CollectionType.HIDDEN -> showHidden
                else -> true
            }

            add(visible = visible) {
                CollectionRow(
                    icon = collection.icon,
                    tileColor = collection.tileColor,
                    title = stringResource(collection.titleRes),
                    subtitle = if (
                        collection == CollectionType.AVAILABLE_OFFLINE && offlineBytes > 0
                    ) {
                        stringResource(
                            Res.string.collection_offline_on_device,
                            Formatters.bytes(offlineBytes)
                        )
                    } else {
                        stringResource(collection.subtitleRes)
                    },
                    onClick = { onOpenCollection(collection) }
                )
            }
        }

        add {
            CollectionRow(
                icon = Icons.Filled.SwapVert,
                tileColor = Color(0xFF2563EB),
                title = stringResource(Res.string.home_transfer_history),
                subtitle = if (activeTransferCount > 0) {
                    pluralStringResource(
                        Res.plurals.home_active_transfers,
                        activeTransferCount,
                        activeTransferCount
                    )
                } else {
                    stringResource(Res.string.home_transfer_history_subtitle)
                },
                onClick = onOpenTransfers
            )
        }

        add {
            CollectionRow(
                icon = Icons.Filled.Delete,
                tileColor = Color(0xFFEF4444),
                title = stringResource(Res.string.trash),
                subtitle = stringResource(Res.string.home_deleted_files_kept_removal),
                onClick = onOpenTrash
            )
        }
    }
}
