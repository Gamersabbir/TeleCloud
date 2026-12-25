package com.sabbirtop111.sabbircloud.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.core.update.AppRelease
import com.sabbirtop111.sabbircloud.presentation.common.MarkdownText
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.update_download_button
import com.sabbirtop111.sabbircloud.resources.update_download_failed
import com.sabbirtop111.sabbircloud.resources.update_download_open_page
import com.sabbirtop111.sabbircloud.resources.update_downloading
import com.sabbirtop111.sabbircloud.resources.update_install_button
import com.sabbirtop111.sabbircloud.resources.update_ready_note
import com.sabbirtop111.sabbircloud.resources.update_required_button
import com.sabbirtop111.sabbircloud.resources.update_required_message
import com.sabbirtop111.sabbircloud.resources.update_required_title
import org.jetbrains.compose.resources.stringResource

sealed interface UpdateDownloadUiState {

    data object Idle : UpdateDownloadUiState

    data class Downloading(val fraction: Float) : UpdateDownloadUiState

    data object Ready : UpdateDownloadUiState

    data object Failed : UpdateDownloadUiState
}

/**
 * Shown instead of the app content while a newer release exists: there is no way past
 * this screen except updating. When [onStartDownload] is provided (Android), the APK is
 * downloaded in-app with progress and then handed to the system installer; otherwise the
 * button opens the release page in a browser.
 */
@Composable
fun ForceUpdateScreen(
    release: AppRelease,
    currentVersion: String,
    onUpdate: () -> Unit,
    downloadState: UpdateDownloadUiState = UpdateDownloadUiState.Idle,
    onStartDownload: (() -> Unit)? = null,
    onInstallDownloaded: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(32.dp)
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = stringResource(Res.string.update_required_title, release.version),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(
                    Res.string.update_required_message,
                    currentVersion,
                    release.version
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (release.notes.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                MarkdownText(
                    text = release.notes,
                    onOpenUrl = { onUpdate() }
                )
            }

            Spacer(Modifier.height(28.dp))

            when {
                onStartDownload == null -> {
                    Button(onClick = onUpdate, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(Res.string.update_required_button))
                    }
                }

                downloadState is UpdateDownloadUiState.Downloading -> {
                    LinearProgressIndicator(
                        progress = { downloadState.fraction },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(
                            Res.string.update_downloading,
                            (downloadState.fraction * 100).toInt()
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                downloadState == UpdateDownloadUiState.Ready -> {
                    Text(
                        text = stringResource(Res.string.update_ready_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onInstallDownloaded, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(Res.string.update_install_button))
                    }
                }

                downloadState == UpdateDownloadUiState.Failed -> {
                    Text(
                        text = stringResource(Res.string.update_download_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onStartDownload, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(Res.string.update_download_button))
                    }
                    TextButton(onClick = onUpdate) {
                        Text(stringResource(Res.string.update_download_open_page))
                    }
                }

                else -> {
                    Button(onClick = onStartDownload, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(Res.string.update_download_button))
                    }
                    TextButton(onClick = onUpdate) {
                        Text(stringResource(Res.string.update_download_open_page))
                    }
                }
            }
        }
    }
}
