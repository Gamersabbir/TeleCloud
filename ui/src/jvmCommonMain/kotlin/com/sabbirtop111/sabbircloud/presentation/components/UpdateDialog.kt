package com.sabbirtop111.sabbircloud.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassAlertDialog
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.about_update_cancel
import com.sabbirtop111.sabbircloud.resources.about_update_download
import com.sabbirtop111.sabbircloud.resources.about_update_downloading
import com.sabbirtop111.sabbircloud.resources.about_update_downloading_unknown
import com.sabbirtop111.sabbircloud.resources.about_update_from
import com.sabbirtop111.sabbircloud.resources.about_update_later
import com.sabbirtop111.sabbircloud.resources.about_update_title
import com.sabbirtop111.sabbircloud.core.update.AppRelease
import com.sabbirtop111.sabbircloud.presentation.common.MarkdownText

@Composable
fun UpdateDialog(
    release: AppRelease,
    currentVersion: String,
    onOpenUrl: (String) -> Unit,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
    progress: Float? = null,
    onCancelDownload: () -> Unit = {}
) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.about_update_title, release.version)) },
        text = {
            FocusRingHost {
                Box {
                    val notesScroll = rememberScrollState()

                    Column(modifier = Modifier.verticalScroll(notesScroll)) {
                        Text(
                            text = stringResource(
                                Res.string.about_update_from,
                                currentVersion,
                                release.version
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (release.notes.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            MarkdownText(
                                text = release.notes,
                                onOpenUrl = onOpenUrl
                            )
                        }

                        if (progress != null) {
                            Spacer(Modifier.height(16.dp))
                            if (progress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = stringResource(
                                        Res.string.about_update_downloading,
                                        (progress * 100).toInt()
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = stringResource(Res.string.about_update_downloading_unknown),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    VerticalScrollbar(notesScroll)
                }
            }
        },
        confirmButton = {
            FocusRingHost {
                if (progress == null) {
                    Button(onClick = onDownload, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(Res.string.about_update_download))
                    }
                } else {
                    OutlinedButton(onClick = onCancelDownload, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(Res.string.about_update_cancel))
                    }
                }
            }
        },
        dismissButton = {
            if (progress == null) {
                FocusRingHost {
                    OutlinedButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(Res.string.about_update_later))
                    }
                }
            }
        }
    )
}
