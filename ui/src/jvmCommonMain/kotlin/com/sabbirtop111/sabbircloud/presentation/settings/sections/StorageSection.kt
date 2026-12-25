package com.sabbirtop111.sabbircloud.presentation.settings.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sabbirtop111.sabbircloud.domain.model.AutoDownload
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.presentation.components.ChoiceDialog
import com.sabbirtop111.sabbircloud.presentation.components.ConfirmDialog
import com.sabbirtop111.sabbircloud.presentation.platform.LocalDownloadLocationConfigurable
import com.sabbirtop111.sabbircloud.presentation.platform.LocalFolderPicker
import com.sabbirtop111.sabbircloud.presentation.platform.PickResult
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsClickRow
import com.sabbirtop111.sabbircloud.resources.settings_index_photo_text_summary
import com.sabbirtop111.sabbircloud.resources.settings_index_photo_text
import com.sabbirtop111.sabbircloud.resources.duplicates_title
import com.sabbirtop111.sabbircloud.resources.largest_files_title
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsGroup
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsSliderRow
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsSwitchRow
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsUiState
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsViewModel
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.common_clear
import com.sabbirtop111.sabbircloud.resources.auto_download_limit_labels
import com.sabbirtop111.sabbircloud.resources.common_free_space
import com.sabbirtop111.sabbircloud.resources.settings_auto_clear_trash
import com.sabbirtop111.sabbircloud.resources.settings_auto_download
import com.sabbirtop111.sabbircloud.resources.settings_auto_download_wifi_only
import com.sabbirtop111.sabbircloud.resources.settings_cache_current_size
import com.sabbirtop111.sabbircloud.resources.settings_cache_limit
import com.sabbirtop111.sabbircloud.resources.settings_clear_cache_action
import com.sabbirtop111.sabbircloud.resources.settings_clear_thumbnails_action
import com.sabbirtop111.sabbircloud.resources.settings_clear_thumbnails_title
import com.sabbirtop111.sabbircloud.resources.settings_download_location
import com.sabbirtop111.sabbircloud.resources.settings_download_location_default
import com.sabbirtop111.sabbircloud.resources.settings_download_location_reset
import com.sabbirtop111.sabbircloud.resources.settings_free_up_none
import com.sabbirtop111.sabbircloud.resources.settings_free_up_space_title
import com.sabbirtop111.sabbircloud.resources.settings_free_up_subtitle
import com.sabbirtop111.sabbircloud.resources.settings_gallery_previews_regenerated_browse
import com.sabbirtop111.sabbircloud.resources.settings_group_files
import com.sabbirtop111.sabbircloud.resources.settings_group_space
import com.sabbirtop111.sabbircloud.resources.settings_keep_folder_structure
import com.sabbirtop111.sabbircloud.resources.settings_keep_folder_structure_summary
import com.sabbirtop111.sabbircloud.resources.settings_local_copies_files_already
import com.sabbirtop111.sabbircloud.resources.trash_clear_labels
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun StorageSection(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onClearCache: () -> Unit,
    onOpenLargestFiles: () -> Unit,
    onOpenDuplicates: () -> Unit
) {
    val prefs = state.preferences
    val reclaimable by viewModel.reclaimableBytes.collectAsStateWithLifecycle()

    var showTrashDialog by remember { mutableStateOf(false) }
    var showAutoDownloadDialog by remember { mutableStateOf(false) }
    var confirmFreeUpSpace by remember { mutableStateOf(false) }
    var confirmClearThumbnails by remember { mutableStateOf(false) }

    if (confirmClearThumbnails) {
        ConfirmDialog(
            title = stringResource(Res.string.settings_clear_thumbnails_title),
            message = stringResource(Res.string.settings_gallery_previews_regenerated_browse),
            confirmLabel = stringResource(Res.string.common_clear),
            onConfirm = {
                confirmClearThumbnails = false
                viewModel.clearThumbnails()
            },
            onDismiss = { confirmClearThumbnails = false }
        )
    }

    if (confirmFreeUpSpace) {
        ConfirmDialog(
            title = stringResource(
                Res.string.settings_free_up_space_title,
                Formatters.bytes(reclaimable)
            ),
            message = stringResource(Res.string.settings_local_copies_files_already),
            confirmLabel = stringResource(Res.string.common_free_space),
            destructive = true,
            onConfirm = {
                confirmFreeUpSpace = false
                viewModel.freeUpSpace()
            },
            onDismiss = { confirmFreeUpSpace = false }
        )
    }

    if (showTrashDialog) {
        ChoiceDialog(
            title = stringResource(Res.string.settings_auto_clear_trash),
            options = trashDayOptions.map { it to trashDaysLabel(it) },
            selected = prefs.trashAutoClearDays,
            onSelect = { days ->
                showTrashDialog = false
                viewModel.update { it.copy(trashAutoClearDays = days) }
            },
            onDismiss = { showTrashDialog = false }
        )
    }

    if (showAutoDownloadDialog) {
        ChoiceDialog(
            title = stringResource(Res.string.settings_auto_download),
            options = autoDownloadOptions.map { it to autoDownloadLabel(it) },
            selected = prefs.autoDownloadLimitMb,
            onSelect = { limit ->
                showAutoDownloadDialog = false
                viewModel.update { it.copy(autoDownloadLimitMb = limit) }
            },
            onDismiss = { showAutoDownloadDialog = false }
        )
    }

    val downloadLocationConfigurable = LocalDownloadLocationConfigurable.current
    val downloadFolderPicker = LocalFolderPicker.current

    SettingsGroup(stringResource(Res.string.settings_group_files)) {
        add(visible = downloadLocationConfigurable) {
            SettingsClickRow(
                icon = Icons.Filled.FileDownload,
                title = stringResource(Res.string.settings_download_location),
                subtitle = prefs.downloadDirectory
                    ?: stringResource(Res.string.settings_download_location_default),
                onClick = {
                    downloadFolderPicker.pick { result ->
                        if (result is PickResult.Picked) {
                            viewModel.update { it.copy(downloadDirectory = result.path) }
                        }
                    }
                }
            )
        }

        add(visible = downloadLocationConfigurable && prefs.downloadDirectory != null) {
            SettingsClickRow(
                icon = Icons.Filled.RestartAlt,
                title = stringResource(Res.string.settings_download_location_reset),
                subtitle = stringResource(Res.string.settings_download_location_default),
                onClick = { viewModel.update { it.copy(downloadDirectory = null) } }
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.DataUsage,
                title = stringResource(Res.string.largest_files_title),
                onClick = onOpenLargestFiles
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.ContentCopy,
                title = stringResource(Res.string.duplicates_title),
                onClick = onOpenDuplicates
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.TextFields,
                title = stringResource(Res.string.settings_index_photo_text),
                subtitle = stringResource(Res.string.settings_index_photo_text_summary),
                onClick = { viewModel.indexPhotoText() }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.AccountTree,
                title = stringResource(Res.string.settings_keep_folder_structure),
                subtitle = stringResource(Res.string.settings_keep_folder_structure_summary),
                checked = prefs.keepFolderStructure,
                onChange = { value ->
                    viewModel.update { it.copy(keepFolderStructure = value) }
                }
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.Downloading,
                title = stringResource(Res.string.settings_auto_download),
                subtitle = autoDownloadLabel(prefs.autoDownloadLimitMb),
                onClick = { showAutoDownloadDialog = true }
            )
        }

        add(visible = prefs.autoDownloadLimitMb != AutoDownload.OFF) {
            SettingsSwitchRow(
                icon = Icons.Filled.Wifi,
                title = stringResource(Res.string.settings_auto_download_wifi_only),
                checked = prefs.autoDownloadWifiOnly,
                onChange = { value ->
                    viewModel.update { it.copy(autoDownloadWifiOnly = value) }
                }
            )
        }
    }

    SettingsGroup(stringResource(Res.string.settings_group_space)) {
        add {
            SettingsClickRow(
                icon = Icons.Filled.CleaningServices,
                title = stringResource(Res.string.common_free_space),
                subtitle = if (reclaimable > 0) {
                    stringResource(
                        Res.string.settings_free_up_subtitle,
                        Formatters.bytes(reclaimable)
                    )
                } else {
                    stringResource(Res.string.settings_free_up_none)
                },
                onClick = {
                    if (reclaimable > 0) {
                        confirmFreeUpSpace = true
                    } else {
                        viewModel.reportNothingToFree()
                    }
                }
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.ClearAll,
                title = stringResource(Res.string.settings_clear_cache_action),
                subtitle = stringResource(
                    Res.string.settings_cache_current_size,
                    Formatters.bytes(state.cacheStats.totalBytes)
                ),
                onClick = onClearCache
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.HideImage,
                title = stringResource(Res.string.settings_clear_thumbnails_action),
                subtitle = Formatters.bytes(state.cacheStats.thumbnailBytes),
                onClick = { confirmClearThumbnails = true }
            )
        }

        add {
            SettingsSliderRow(
                icon = Icons.Filled.SdStorage,
                title = stringResource(Res.string.settings_cache_limit),
                value = prefs.maxCacheSizeMb / 256,
                range = 1..16,
                onChange = { value ->
                    viewModel.update { it.copy(maxCacheSizeMb = value * 256) }
                },
                valueLabel = { Formatters.bytes(it * 256L * 1024 * 1024) }
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.AutoDelete,
                title = stringResource(Res.string.settings_auto_clear_trash),
                subtitle = trashDaysLabel(prefs.trashAutoClearDays),
                onClick = { showTrashDialog = true }
            )
        }
    }
}

private val autoDownloadOptions = listOf(AutoDownload.OFF, 5, 10, 25, 50, 100, AutoDownload.NO_LIMIT)

@Composable
private fun autoDownloadLabel(mb: Int): String =
    labelFor(Res.array.auto_download_limit_labels, autoDownloadOptions, mb) { "$it MB" }

private val trashDayOptions = listOf(0, 1, 7, 30, 90, 365)

@Composable
private fun trashDaysLabel(days: Int): String =
    labelFor(Res.array.trash_clear_labels, trashDayOptions, days) { "$it d" }
