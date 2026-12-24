package com.sabbirtop111.sabbircloud.presentation.settings.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sabbirtop111.sabbircloud.core.permissions.AppPermission
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPermissionRequester
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsGroup
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsSwitchRow
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsUiState
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsViewModel
import com.sabbirtop111.sabbircloud.presentation.settings.components.PermissionRow
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.settings_backup_results
import com.sabbirtop111.sabbircloud.resources.settings_failures
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NotificationsSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    val prefs = state.preferences
    val permissionChecker = viewModel.permissionChecker
    val permissionRequester = LocalPermissionRequester.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var allowed by remember { mutableStateOf(permissionChecker.isGranted(AppPermission.NOTIFICATIONS)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                allowed = permissionChecker.isGranted(AppPermission.NOTIFICATIONS)
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SettingsGroup {
        add(visible = !allowed && permissionChecker.isRequestable(AppPermission.NOTIFICATIONS)) {
            PermissionRow(
                permission = AppPermission.NOTIFICATIONS,
                granted = false,
                onClick = {
                    permissionRequester.request(listOf(AppPermission.NOTIFICATIONS)) {
                        allowed = permissionChecker.isGranted(AppPermission.NOTIFICATIONS)
                    }
                }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.Notifications,
                title = stringResource(Res.string.settings_backup_results),
                checked = prefs.backupNotifications,
                onChange = { value ->
                    viewModel.update { it.copy(backupNotifications = value) }
                }
            )
        }

        add {
            SettingsSwitchRow(
                icon = Icons.Filled.ErrorOutline,
                title = stringResource(Res.string.settings_failures),
                checked = prefs.failureNotifications,
                onChange = { value ->
                    viewModel.update { it.copy(failureNotifications = value) }
                }
            )
        }
    }
}
