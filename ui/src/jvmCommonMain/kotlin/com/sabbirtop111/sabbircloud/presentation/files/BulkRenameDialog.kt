package com.sabbirtop111.sabbircloud.presentation.files

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.components.FocusRingHost
import com.sabbirtop111.sabbircloud.presentation.components.dpadExit
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassAlertDialog
import com.sabbirtop111.sabbircloud.presentation.settings.components.ModeOption
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.bulk_rename_find
import com.sabbirtop111.sabbircloud.resources.bulk_rename_numbering
import com.sabbirtop111.sabbircloud.resources.bulk_rename_prefix
import com.sabbirtop111.sabbircloud.resources.bulk_rename_replace_with
import com.sabbirtop111.sabbircloud.resources.bulk_rename_suffix
import com.sabbirtop111.sabbircloud.resources.common_cancel
import com.sabbirtop111.sabbircloud.resources.common_rename
import com.sabbirtop111.sabbircloud.resources.files_bulk_rename
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BulkRenameDialog(
    onConfirm: (find: String, replace: String, prefix: String, suffix: String, numbering: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var find by rememberSaveable { mutableStateOf("") }
    var replace by rememberSaveable { mutableStateOf("") }
    var prefix by rememberSaveable { mutableStateOf("") }
    var suffix by rememberSaveable { mutableStateOf("") }
    var numbering by rememberSaveable { mutableStateOf(false) }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.files_bulk_rename)) },
        text = {
            FocusRingHost {
                Column {
                    OutlinedTextField(
                        value = find,
                        onValueChange = { find = it },
                        singleLine = true,
                        label = { Text(stringResource(Res.string.bulk_rename_find)) },
                        modifier = Modifier.dpadExit()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = replace,
                        onValueChange = { replace = it },
                        singleLine = true,
                        label = { Text(stringResource(Res.string.bulk_rename_replace_with)) },
                        modifier = Modifier.dpadExit()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = prefix,
                        onValueChange = { prefix = it },
                        singleLine = true,
                        label = { Text(stringResource(Res.string.bulk_rename_prefix)) },
                        modifier = Modifier.dpadExit()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = suffix,
                        onValueChange = { suffix = it },
                        singleLine = true,
                        label = { Text(stringResource(Res.string.bulk_rename_suffix)) },
                        modifier = Modifier.dpadExit()
                    )
                    Spacer(Modifier.height(10.dp))
                    ModeOption(
                        label = stringResource(Res.string.bulk_rename_numbering),
                        summary = "",
                        selected = numbering,
                        onClick = { numbering = !numbering }
                    )
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                Button(
                    onClick = { onConfirm(find, replace, prefix, suffix, numbering) },
                    shapes = ButtonDefaults.shapes(),
                    enabled = find.isNotEmpty() || prefix.isNotEmpty() || suffix.isNotEmpty() || numbering
                ) { Text(stringResource(Res.string.common_rename)) }
            }
        },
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
