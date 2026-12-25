package com.sabbirtop111.sabbircloud.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.components.FocusRingHost
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassAlertDialog
import com.sabbirtop111.sabbircloud.presentation.settings.components.ModeOption
import com.sabbirtop111.sabbircloud.presentation.settings.components.RemoveRow
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.backup_folder_keep_versions
import com.sabbirtop111.sabbircloud.resources.backup_folder_keep_versions_summary
import com.sabbirtop111.sabbircloud.resources.backup_folder_replace
import com.sabbirtop111.sabbircloud.resources.backup_folder_replace_summary
import com.sabbirtop111.sabbircloud.resources.backup_folder_when_changed
import com.sabbirtop111.sabbircloud.resources.common_cancel
import com.sabbirtop111.sabbircloud.resources.common_category_videos
import com.sabbirtop111.sabbircloud.resources.common_category_photos
import com.sabbirtop111.sabbircloud.resources.backup_folder_filter_all
import com.sabbirtop111.sabbircloud.resources.backup_folder_filter
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BackupFolderDialog(
    title: String,
    replacing: Boolean,
    onSelectReplacing: (Boolean) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit,
    filterMode: String = "ALL",
    onSelectFilterMode: (String) -> Unit = {}
) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            FocusRingHost {
                Column {
                    Text(
                        text = stringResource(Res.string.backup_folder_when_changed),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(Modifier.height(8.dp))
                    ModeOption(
                        label = stringResource(Res.string.backup_folder_keep_versions),
                        summary = stringResource(Res.string.backup_folder_keep_versions_summary),
                        selected = !replacing,
                        onClick = { onSelectReplacing(false) }
                    )

                    ModeOption(
                        label = stringResource(Res.string.backup_folder_replace),
                        summary = stringResource(Res.string.backup_folder_replace_summary),
                        selected = replacing,
                        onClick = { onSelectReplacing(true) }
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = stringResource(Res.string.backup_folder_filter),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(Modifier.height(8.dp))
                    ModeOption(
                        label = stringResource(Res.string.backup_folder_filter_all),
                        summary = "",
                        selected = filterMode == "ALL",
                        onClick = { onSelectFilterMode("ALL") }
                    )

                    ModeOption(
                        label = stringResource(Res.string.common_category_photos),
                        summary = "",
                        selected = filterMode == "PHOTOS",
                        onClick = { onSelectFilterMode("PHOTOS") }
                    )

                    ModeOption(
                        label = stringResource(Res.string.common_category_videos),
                        summary = "",
                        selected = filterMode == "VIDEOS",
                        onClick = { onSelectFilterMode("VIDEOS") }
                    )

                    if (onRemove != null) {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        RemoveRow(onClick = onRemove)
                    }
                }
            }
        },
        confirmButton = { FocusRingHost {} },
        dismissButton = {
            FocusRingHost {
                OutlinedButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes()
                ) { Text(stringResource(Res.string.common_cancel)) }
            }
        }
    )
}
