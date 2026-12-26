package com.sabbirtop111.sabbircloud.presentation.settings

import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Language

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sabbirtop111.sabbircloud.presentation.theme.brandFontFamily

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.about_check_updates
import com.sabbirtop111.sabbircloud.resources.about_check_updates_summary
import com.sabbirtop111.sabbircloud.resources.about_checking
import com.sabbirtop111.sabbircloud.resources.about_section_project
import com.sabbirtop111.sabbircloud.resources.about_section_updates
import com.sabbirtop111.sabbircloud.resources.about_source_code
import com.sabbirtop111.sabbircloud.resources.about_source_code_summary
import com.sabbirtop111.sabbircloud.resources.about_tagline
import com.sabbirtop111.sabbircloud.resources.about_telegram
import com.sabbirtop111.sabbircloud.resources.about_telegram_summary
import com.sabbirtop111.sabbircloud.resources.about_update_ready
import com.sabbirtop111.sabbircloud.resources.about_update_download_failed
import com.sabbirtop111.sabbircloud.resources.about_discord
import com.sabbirtop111.sabbircloud.resources.about_discord_summary
import com.sabbirtop111.sabbircloud.resources.about_website
import com.sabbirtop111.sabbircloud.resources.about_website_summary
import com.sabbirtop111.sabbircloud.resources.about_version
import com.sabbirtop111.sabbircloud.resources.app_name
import com.sabbirtop111.sabbircloud.core.update.AppLinks
import com.sabbirtop111.sabbircloud.presentation.common.UiText
import com.sabbirtop111.sabbircloud.presentation.platform.LocalAppIcon
import com.sabbirtop111.sabbircloud.presentation.platform.LocalAppUpdater
import com.sabbirtop111.sabbircloud.presentation.platform.LocalAppVersion
import com.sabbirtop111.sabbircloud.presentation.platform.LocalUrlOpener
import com.sabbirtop111.sabbircloud.presentation.components.UpdateDialog

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    val urlOpener = LocalUrlOpener.current
    val appUpdater = LocalAppUpdater.current
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val checking = updateState is UpdateState.Checking
    var updateProgress by remember { mutableStateOf<Float?>(null) }
    var updateDownloadFailed by remember { mutableStateOf(false) }

    LaunchedEffect(updateDownloadFailed) {
        if (updateDownloadFailed) {
            viewModel.notify(UiText.Resource(Res.string.about_update_download_failed))
            updateDownloadFailed = false
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        LocalAppIcon.current(
            Modifier
                .size(88.dp)
                .clip(MaterialTheme.shapes.extraLarge)
        )

        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(Res.string.app_name),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = brandFontFamily(),
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.4).sp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary
                    )
                )
            )
        )

        Text(
            text = stringResource(Res.string.about_version, LocalAppVersion.current),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = stringResource(Res.string.about_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }

    SettingsSectionTitle(stringResource(Res.string.about_section_updates))
    SettingsGroup {
        add {
            SettingsClickRow(
                title = stringResource(Res.string.about_check_updates),
                icon = Icons.Filled.Update,
                subtitle = when (val current = updateState) {
                    is UpdateState.Available -> stringResource(
                        Res.string.about_update_ready,
                        current.release.version
                    )

                    UpdateState.Checking -> stringResource(Res.string.about_checking)
                    UpdateState.Idle -> stringResource(Res.string.about_check_updates_summary)
                },
                onClick = { if (!checking) viewModel.checkForUpdates() },
                trailing = if (checking) {
                    { LoadingIndicator(modifier = Modifier.size(24.dp)) }
                } else null
            )
        }

    }

    SettingsSectionTitle(stringResource(Res.string.about_section_project))
    SettingsGroup {
        add {
            SettingsClickRow(
                title = stringResource(Res.string.about_source_code),
                icon = Icons.Filled.Code,
                subtitle = stringResource(Res.string.about_source_code_summary),
                onClick = { urlOpener.open(AppLinks.REPOSITORY) }
            )
        }

        add {
            SettingsClickRow(
                title = stringResource(Res.string.about_telegram),
                icon = Icons.AutoMirrored.Filled.Send,
                subtitle = stringResource(Res.string.about_telegram_summary),
                onClick = { urlOpener.open(AppLinks.TELEGRAM) }
            )
        }

        add {
            SettingsClickRow(
                title = stringResource(Res.string.about_website),
                icon = Icons.Filled.Language,
                subtitle = stringResource(Res.string.about_website_summary),
                onClick = { urlOpener.open(AppLinks.WEBSITE) }
            )
        }

        add {
            SettingsClickRow(
                title = stringResource(Res.string.about_discord),
                icon = Icons.Filled.Forum,
                subtitle = stringResource(Res.string.about_discord_summary),
                onClick = { urlOpener.open(AppLinks.DISCORD) }
            )
        }
    }

    (updateState as? UpdateState.Available)?.let { available ->
        UpdateDialog(
            currentVersion = LocalAppVersion.current,
            onOpenUrl = urlOpener::open,
            release = available.release,
            onDownload = {
                val release = available.release
                val apkUrl = release.apkUrl
                if (apkUrl != null) {
                    updateDownloadFailed = false
                    updateProgress = -1f
                    appUpdater.download(
                        apkUrl = apkUrl,
                        onProgress = { updateProgress = it },
                        onComplete = {
                            updateProgress = null
                            viewModel.dismissUpdate()
                        },
                        onError = {
                            updateProgress = null
                            updateDownloadFailed = true
                        }
                    )
                } else {
                    viewModel.dismissUpdate()
                    urlOpener.open(release.pageUrl)
                }
            },
            progress = updateProgress,
            onCancelDownload = {
                appUpdater.cancel()
                updateProgress = null
            },
            onDismiss = {
                if (updateProgress != null) {
                    appUpdater.cancel()
                    updateProgress = null
                }
                viewModel.dismissUpdate()
            }
        )
    }
}
