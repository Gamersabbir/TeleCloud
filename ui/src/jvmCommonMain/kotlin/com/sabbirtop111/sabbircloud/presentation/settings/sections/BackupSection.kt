package com.sabbirtop111.sabbircloud.presentation.settings.sections

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.filled.Wifi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sabbirtop111.sabbircloud.presentation.common.UiText
import com.sabbirtop111.sabbircloud.domain.model.BackupFolderFilter
import com.sabbirtop111.sabbircloud.presentation.components.ChoiceDialog
import com.sabbirtop111.sabbircloud.presentation.components.ConfirmDialog
import com.sabbirtop111.sabbircloud.presentation.platform.LocalFolderPicker
import com.sabbirtop111.sabbircloud.presentation.platform.LocalAppCloser
import com.sabbirtop111.sabbircloud.resources.settings_close_app_completely
import com.sabbirtop111.sabbircloud.resources.settings_close_app_completely_summary
import com.sabbirtop111.sabbircloud.resources.settings_hide_from_recents
import com.sabbirtop111.sabbircloud.resources.settings_hide_from_recents_summary
import com.sabbirtop111.sabbircloud.resources.settings_watch_notification
import com.sabbirtop111.sabbircloud.resources.settings_watch_notification_summary
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.platform.LocalStandardFolders
import com.sabbirtop111.sabbircloud.presentation.platform.PickResult
import com.sabbirtop111.sabbircloud.presentation.settings.BackupFolderDialog
import com.sabbirtop111.sabbircloud.presentation.settings.DividedSwitch
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsClickRow
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsGroup
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsSectionTitle
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsSwitchRow
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsUiState
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsViewModel
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.backup_folder_keep_versions
import com.sabbirtop111.sabbircloud.resources.backup_folder_remove_message
import com.sabbirtop111.sabbircloud.resources.backup_folder_replace
import com.sabbirtop111.sabbircloud.resources.backup_folder_subtitle
import com.sabbirtop111.sabbircloud.resources.backup_interval_labels
import com.sabbirtop111.sabbircloud.resources.backup_interval_with_sweep
import com.sabbirtop111.sabbircloud.resources.backup_size_limit_labels
import com.sabbirtop111.sabbircloud.resources.settings_add_another_folder
import com.sabbirtop111.sabbircloud.resources.settings_automatic_backup
import com.sabbirtop111.sabbircloud.resources.settings_back_new_files_instantly
import com.sabbirtop111.sabbircloud.resources.settings_back_new_media_instantly
import com.sabbirtop111.sabbircloud.resources.settings_backup_folders_title
import com.sabbirtop111.sabbircloud.resources.settings_backup_interval
import com.sabbirtop111.sabbircloud.resources.settings_choose_folder_device
import com.sabbirtop111.sabbircloud.resources.settings_delete_after_upload
import com.sabbirtop111.sabbircloud.resources.settings_strip_location_title
import com.sabbirtop111.sabbircloud.resources.settings_strip_location_summary
import com.sabbirtop111.sabbircloud.resources.settings_delete_after_upload_confirm
import com.sabbirtop111.sabbircloud.resources.settings_delete_after_upload_summary
import com.sabbirtop111.sabbircloud.resources.settings_delete_after_upload_turn_on
import com.sabbirtop111.sabbircloud.resources.settings_exclusions
import com.sabbirtop111.sabbircloud.resources.settings_files_folders_skipped_backup
import com.sabbirtop111.sabbircloud.resources.settings_folder_unreadable
import com.sabbirtop111.sabbircloud.resources.settings_group_rules
import com.sabbirtop111.sabbircloud.resources.settings_group_schedule
import com.sabbirtop111.sabbircloud.resources.settings_no_folders_selected
import com.sabbirtop111.sabbircloud.resources.settings_only_charging
import com.sabbirtop111.sabbircloud.resources.settings_remove
import com.sabbirtop111.sabbircloud.resources.settings_quiet_end
import com.sabbirtop111.sabbircloud.resources.settings_quiet_start
import com.sabbirtop111.sabbircloud.resources.settings_quiet_hours_summary
import com.sabbirtop111.sabbircloud.resources.settings_quiet_hours
import com.sabbirtop111.sabbircloud.resources.settings_keep_background_watch
import com.sabbirtop111.sabbircloud.resources.settings_keep_background_watch_summary
import com.sabbirtop111.sabbircloud.resources.settings_last_background_check
import com.sabbirtop111.sabbircloud.resources.settings_remove_backup_folder
import com.sabbirtop111.sabbircloud.resources.settings_skip_files_larger_than
import com.sabbirtop111.sabbircloud.resources.settings_start_with_computer
import com.sabbirtop111.sabbircloud.resources.settings_start_with_computer_summary
import com.sabbirtop111.sabbircloud.resources.settings_uploads_new_files_soon
import com.sabbirtop111.sabbircloud.resources.settings_uploads_photos_videos_soon
import com.sabbirtop111.sabbircloud.resources.settings_wi_fi_only
import com.sabbirtop111.sabbircloud.resources.settings_wi_fi_only_summary
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun BackupSection(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onOpenExclusions: () -> Unit
) {
    val prefs = state.preferences
    val capabilities = LocalPlatformCapabilities.current

    var folderToRemove by remember { mutableStateOf<String?>(null) }
    var folderToEdit by remember { mutableStateOf<String?>(null) }
    var showQuietStartDialog by remember { mutableStateOf(false) }
    var showQuietEndDialog by remember { mutableStateOf(false) }
    var folderJustAdded by remember { mutableStateOf(false) }

    val addFolder: (String) -> Unit = { path ->
        viewModel.addBackupFolder(path)
        folderJustAdded = true
        folderToEdit = path
    }

    val folderUnreadableMessage = UiText.Resource(Res.string.settings_folder_unreadable)
    val folderPicker = LocalFolderPicker.current
    val onPickBackupFolder = {
        folderPicker.pick { result ->
            when (result) {
                is PickResult.Canceled -> Unit
                is PickResult.Unreadable -> viewModel.notify(folderUnreadableMessage)
                is PickResult.Picked -> addFolder(result.path)
            }
        }
    }

    var showIntervalDialog by remember { mutableStateOf(false) }
    var showSizeLimitDialog by remember { mutableStateOf(false) }
    var confirmDeleteAfterUpload by remember { mutableStateOf(false) }

    if (showIntervalDialog) {
        ChoiceDialog(
            title = stringResource(Res.string.settings_backup_interval),
            options = intervalOptions.map { it to intervalLabel(it) },
            selected = prefs.backupIntervalHours,
            onSelect = { hours ->
                showIntervalDialog = false
                viewModel.update { it.copy(backupIntervalHours = hours) }
            },
            onDismiss = { showIntervalDialog = false }
        )
    }

    if (showSizeLimitDialog) {
        ChoiceDialog(
            title = stringResource(Res.string.settings_skip_files_larger_than),
            options = sizeLimitOptions.map { it to sizeLimitLabel(it) },
            selected = prefs.backupMaxFileSizeMb,
            onSelect = { limit ->
                showSizeLimitDialog = false
                viewModel.update { it.copy(backupMaxFileSizeMb = limit) }
            },
            onDismiss = { showSizeLimitDialog = false }
        )
    }

    if (showQuietStartDialog) {
        ChoiceDialog(
            title = stringResource(Res.string.settings_quiet_start),
            options = quietHourOptions.map { it to "%02d:00".format(it / 60) },
            selected = prefs.quietStartMinutes,
            onSelect = { minutes ->
                showQuietStartDialog = false
                viewModel.update { it.copy(quietStartMinutes = minutes) }
            },
            onDismiss = { showQuietStartDialog = false }
        )
    }

    if (showQuietEndDialog) {
        ChoiceDialog(
            title = stringResource(Res.string.settings_quiet_end),
            options = quietHourOptions.map { it to "%02d:00".format(it / 60) },
            selected = prefs.quietEndMinutes,
            onSelect = { minutes ->
                showQuietEndDialog = false
                viewModel.update { it.copy(quietEndMinutes = minutes) }
            },
            onDismiss = { showQuietEndDialog = false }
        )
    }

    if (confirmDeleteAfterUpload) {
        ConfirmDialog(
            title = stringResource(Res.string.settings_delete_after_upload_confirm),
            message = stringResource(Res.string.settings_delete_after_upload_summary),
            confirmLabel = stringResource(Res.string.settings_delete_after_upload_turn_on),
            onConfirm = {
                confirmDeleteAfterUpload = false
                viewModel.update { it.copy(deleteAfterUpload = true) }
            },
            onDismiss = { confirmDeleteAfterUpload = false },
            destructive = true
        )
    }

    val replacingFolders by viewModel.replacingBackupFolders.collectAsStateWithLifecycle()

    folderToEdit?.let { folder ->
        val standard = LocalStandardFolders.current.firstOrNull { it.path == folder }
        val folderFilters = BackupFolderFilter.parse(prefs.backupFolderFilters)
        val currentFilter = folderFilters[folder]

        BackupFolderDialog(
            title = standard?.let { stringResource(it.label) } ?: folderName(folder),
            replacing = folder in replacingFolders,
            onSelectReplacing = { replacing ->
                folderToEdit = null
                folderJustAdded = false
                viewModel.setBackupFolderReplacing(folder, replacing)
            },
            filterMode = currentFilter?.mode?.name ?: "ALL",
            onSelectFilterMode = { mode ->
                folderToEdit = null
                folderJustAdded = false
                val base = folderFilters[folder] ?: BackupFolderFilter()
                val updated = if (mode == base.mode.name) base else base.copy(
                    mode = runCatching { BackupFolderFilter.Mode.valueOf(mode) }
                        .getOrDefault(BackupFolderFilter.Mode.ALL)
                )
                val entries = folderFilters.filterKeys { it != folder } +
                    if (updated.isDefault) emptyMap() else
                        mapOf(folder to updated)
                viewModel.update { it.copy(
                    backupFolderFilters = entries.map { (path, f) ->
                        BackupFolderFilter.encode(path, f)
                    }.toSet()
                ) }
            },
            onRemove = if (standard == null && !folderJustAdded) {
                {
                    folderToEdit = null
                    folderToRemove = folder
                }
            } else {
                null
            },
            onDismiss = {
                folderToEdit = null
                folderJustAdded = false
            }
        )
    }

    folderToRemove?.let { folder ->
        ConfirmDialog(
            title = stringResource(Res.string.settings_remove_backup_folder),
            message = stringResource(Res.string.backup_folder_remove_message, folder),
            confirmLabel = stringResource(Res.string.settings_remove),
            destructive = true,
            onConfirm = {
                folderToRemove = null
                viewModel.removeBackupFolder(folder)
            },
            onDismiss = { folderToRemove = null }
        )
    }

    val lastBackgroundCheckLabel = remember(prefs.lastBackgroundCheckAt) {
        if (prefs.lastBackgroundCheckAt > 0) {
            SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                .format(Date(prefs.lastBackgroundCheckAt))
        } else {
            null
        }
    }

    SettingsGroup(stringResource(Res.string.settings_group_schedule)) {
        add {
            SettingsSwitchRow(
                icon = Icons.Filled.Backup,
                title = stringResource(Res.string.settings_automatic_backup),
                checked = prefs.autoBackupEnabled,
                onChange = { value ->
                    viewModel.update { it.copy(autoBackupEnabled = value) }
                }
            )
        }

        add(visible = prefs.autoBackupEnabled) {
            SettingsSwitchRow(
                icon = Icons.Filled.Bolt,
                title = stringResource(
                    if (capabilities.supportsBackupConditions) {
                        Res.string.settings_back_new_media_instantly
                    } else {
                        Res.string.settings_back_new_files_instantly
                    }
                ),
                subtitle = stringResource(
                    if (capabilities.supportsBackupConditions) {
                        Res.string.settings_uploads_photos_videos_soon
                    } else {
                        Res.string.settings_uploads_new_files_soon
                    }
                ),
                checked = prefs.instantBackupEnabled,
                onChange = { value ->
                    viewModel.update { it.copy(instantBackupEnabled = value) }
                }
            )
        }

        add(
            visible = prefs.autoBackupEnabled &&
                prefs.instantBackupEnabled &&
                capabilities.supportsBackupConditions
        ) {
            val watchSummary = stringResource(Res.string.settings_keep_background_watch_summary)
            val lastCheckText = if (lastBackgroundCheckLabel != null) {
                stringResource(
                    Res.string.settings_last_background_check,
                    lastBackgroundCheckLabel
                )
            } else {
                null
            }

            SettingsSwitchRow(
                icon = Icons.Filled.WatchLater,
                title = stringResource(Res.string.settings_keep_background_watch),
                subtitle = if (lastCheckText == null) {
                    watchSummary
                } else {
                    watchSummary + "\n" + lastCheckText
                },
                checked = prefs.keepBackgroundWatch,
                onChange = { value ->
                    viewModel.update { it.copy(keepBackgroundWatch = value) }
                }
            )

        }

        add(
            visible = prefs.autoBackupEnabled &&
                prefs.instantBackupEnabled &&
                capabilities.supportsBackupConditions
        ) {
            SettingsSwitchRow(
                icon = Icons.Filled.WatchLater,
                title = stringResource(Res.string.settings_watch_notification),
                subtitle = stringResource(Res.string.settings_watch_notification_summary),
                checked = prefs.watchNotificationEnabled,
                onChange = { value ->
                    viewModel.update { it.copy(watchNotificationEnabled = value) }
                }
            )
        }

        add(visible = capabilities.supportsBackupConditions) {
            SettingsSwitchRow(
                icon = Icons.Filled.Block,
                title = stringResource(Res.string.settings_hide_from_recents),
                subtitle = stringResource(Res.string.settings_hide_from_recents_summary),
                checked = prefs.hideFromRecents,
                onChange = { value ->
                    viewModel.update { it.copy(hideFromRecents = value) }
                }
            )
        }

        add {
            val appCloser = LocalAppCloser.current
            SettingsClickRow(
                icon = Icons.Filled.PowerSettingsNew,
                title = stringResource(Res.string.settings_close_app_completely),
                subtitle = stringResource(Res.string.settings_close_app_completely_summary),
                onClick = { appCloser.closeAppCompletely() }
            )
        }

        add(visible = prefs.autoBackupEnabled && capabilities.supportsStartWithComputer) {
            SettingsSwitchRow(
                icon = Icons.Filled.PowerSettingsNew,
                title = stringResource(Res.string.settings_start_with_computer),
                subtitle = stringResource(Res.string.settings_start_with_computer_summary),
                checked = prefs.startWithComputer,
                onChange = { value ->
                    viewModel.update { it.copy(startWithComputer = value) }
                }
            )
        }

        add(visible = prefs.autoBackupEnabled) {
            SettingsClickRow(
                icon = Icons.Filled.Schedule,
                title = stringResource(Res.string.settings_backup_interval),
                subtitle = if (prefs.instantBackupEnabled) {
                    stringResource(
                        Res.string.backup_interval_with_sweep,
                        intervalLabel(prefs.backupIntervalHours)
                    )
                } else {
                    intervalLabel(prefs.backupIntervalHours)
                },
                onClick = { showIntervalDialog = true }
            )
        }
    }

    SettingsGroup(stringResource(Res.string.settings_group_rules)) {
        add(visible = capabilities.supportsBackupConditions) {
            SettingsSwitchRow(
                icon = Icons.Filled.Wifi,
                title = stringResource(Res.string.settings_wi_fi_only),
                subtitle = stringResource(Res.string.settings_wi_fi_only_summary),
                checked = prefs.backupWifiOnly,
                onChange = { value -> viewModel.update { it.copy(backupWifiOnly = value) } }
            )
        }

        add(visible = capabilities.supportsBackupConditions) {
            SettingsSwitchRow(
                icon = Icons.Filled.BatteryChargingFull,
                title = stringResource(Res.string.settings_only_charging),
                checked = prefs.backupChargingOnly,
                onChange = { value ->
                    viewModel.update { it.copy(backupChargingOnly = value) }
                }
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.DataUsage,
                title = stringResource(Res.string.settings_skip_files_larger_than),
                subtitle = sizeLimitLabel(prefs.backupMaxFileSizeMb),
                onClick = { showSizeLimitDialog = true }
            )
        }

        add(visible = capabilities.supportsBackupConditions) {
            SettingsSwitchRow(
                icon = Icons.Filled.Schedule,
                title = stringResource(Res.string.settings_quiet_hours),
                subtitle = stringResource(Res.string.settings_quiet_hours_summary),
                checked = prefs.quietHoursEnabled,
                onChange = { value -> viewModel.update { it.copy(quietHoursEnabled = value) } }
            )
        }

        add(visible = capabilities.supportsBackupConditions && prefs.quietHoursEnabled) {
            SettingsClickRow(
                icon = Icons.Filled.Schedule,
                title = stringResource(Res.string.settings_quiet_start),
                subtitle = "%02d:%02d".format(prefs.quietStartMinutes / 60, prefs.quietStartMinutes % 60),
                onClick = { folderToEdit = null; showQuietStartDialog = true }
            )
        }

        add(visible = capabilities.supportsBackupConditions && prefs.quietHoursEnabled) {
            SettingsClickRow(
                icon = Icons.Filled.Schedule,
                title = stringResource(Res.string.settings_quiet_end),
                subtitle = "%02d:%02d".format(prefs.quietEndMinutes / 60, prefs.quietEndMinutes % 60),
                onClick = { showQuietEndDialog = true }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.DeleteSweep,
                title = stringResource(Res.string.settings_delete_after_upload),
                subtitle = stringResource(Res.string.settings_delete_after_upload_summary),
                checked = prefs.deleteAfterUpload,
                onChange = { value ->
                    if (value) {
                        confirmDeleteAfterUpload = true
                    } else {
                        viewModel.update { it.copy(deleteAfterUpload = false) }
                    }
                }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.LocationOff,
                title = stringResource(Res.string.settings_strip_location_title),
                subtitle = stringResource(Res.string.settings_strip_location_summary),
                checked = prefs.stripPhotoLocation,
                onChange = { value ->
                    viewModel.update { it.copy(stripPhotoLocation = value) }
                }
            )
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.Block,
                title = stringResource(Res.string.settings_exclusions),
                subtitle = stringResource(Res.string.settings_files_folders_skipped_backup),
                onClick = onOpenExclusions
            )
        }
    }

    SettingsSectionTitle(stringResource(Res.string.settings_backup_folders_title))

    val backupFolders by viewModel.backupFolders.collectAsStateWithLifecycle()
    val pausedFolders by viewModel.pausedBackupFolders.collectAsStateWithLifecycle()

    if (prefs.autoBackupEnabled && (backupFolders - pausedFolders).isEmpty()) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Text(
                text = stringResource(Res.string.settings_no_folders_selected),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(16.dp)
            )
        }

        Spacer(Modifier.height(8.dp))
    }

    val standardFolders = LocalStandardFolders.current
    val standardPaths = standardFolders.map { it.path }.toSet()
    val customFolders = backupFolders.filterNot { it in standardPaths }

    SettingsGroup {
        standardFolders.forEach { folder ->
            add {
                val selected = folder.path in backupFolders

                SettingsClickRow(
                    icon = Icons.Filled.Folder,
                    title = stringResource(folder.label),
                    subtitle = if (selected) {
                        backupFolderSubtitle(folder.path, folder.path in replacingFolders)
                    } else {
                        folder.path
                    },
                    onClick = if (selected) {
                        { folderToEdit = folder.path }
                    } else {
                        { addFolder(folder.path) }
                    },
                    trailing = {
                        DividedSwitch(
                            checked = selected,
                            contentDescription = stringResource(folder.label),
                            onCheckedChange = { checked ->
                                if (checked) {
                                    addFolder(folder.path)
                                } else {
                                    viewModel.removeBackupFolder(folder.path)
                                }
                            }
                        )
                    }
                )
            }
        }

        customFolders.forEach { folder ->
            add {
                SettingsClickRow(
                    icon = Icons.Filled.Folder,
                    title = folderName(folder),
                    subtitle = backupFolderSubtitle(folder, folder in replacingFolders),
                    onClick = { folderToEdit = folder },
                    trailing = {
                        DividedSwitch(
                            checked = folder !in pausedFolders,
                            contentDescription = folderName(folder),
                            onCheckedChange = { on ->
                                viewModel.setBackupFolderPaused(folder, paused = !on)
                            }
                        )
                    }
                )
            }
        }

        add {
            SettingsClickRow(
                icon = Icons.Filled.CreateNewFolder,
                title = stringResource(Res.string.settings_add_another_folder),
                subtitle = stringResource(Res.string.settings_choose_folder_device),
                onClick = { onPickBackupFolder() }
            )
        }
    }
}

@Composable
private fun backupFolderSubtitle(path: String, replacing: Boolean): String =
    stringResource(
        Res.string.backup_folder_subtitle,
        path,
        stringResource(
            if (replacing) Res.string.backup_folder_replace else Res.string.backup_folder_keep_versions
        )
    )

private fun folderName(path: String): String =
    path.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\')

private val intervalOptions = listOf(1, 2, 4, 6, 12, 24, 48)

@Composable
private fun intervalLabel(hours: Int): String =
    labelFor(Res.array.backup_interval_labels, intervalOptions, hours) { "$it h" }

private val sizeLimitOptions = listOf(0, 100, 500, 1000, 2000, 4000)

private val quietHourOptions: List<Int> = (0 until 24).map { it * 60 }

@Composable
private fun sizeLimitLabel(mb: Int): String =
    labelFor(Res.array.backup_size_limit_labels, sizeLimitOptions, mb) { "$it MB" }
