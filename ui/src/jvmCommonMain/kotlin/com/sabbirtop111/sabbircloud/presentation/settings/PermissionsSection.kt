package com.sabbirtop111.sabbircloud.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sabbirtop111.sabbircloud.core.permissions.AppPermission
import com.sabbirtop111.sabbircloud.core.permissions.PermissionChecker
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPermissionRequester
import com.sabbirtop111.sabbircloud.presentation.platform.LocalSystemScreens
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.settings.components.PermissionRow
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.permission_auto_start_title
import com.sabbirtop111.sabbircloud.resources.permission_auto_start_rationale
import org.jetbrains.compose.resources.stringResource
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsClickRow

/**
 * Falls back to the app's settings page once the system stops showing the dialog, the only way back
 * from a permanent denial.
 */
@Composable
fun PermissionsSection(permissionChecker: PermissionChecker) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var statuses by remember { mutableStateOf(permissionChecker.statuses()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                statuses = permissionChecker.statuses()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionRequester = LocalPermissionRequester.current
    val systemScreens = LocalSystemScreens.current
    val capabilities = LocalPlatformCapabilities.current

    SettingsGroup {
        AppPermission.entries.forEach { permission ->
            val granted = statuses[permission] == true
            add(visible = permissionChecker.isRequestable(permission)) {
                PermissionRow(
                    permission = permission,
                    granted = granted,
                    onClick = {
                        when {
                            granted -> systemScreens.openAppSettings()
                            permission == AppPermission.UNRESTRICTED_BATTERY ->
                                systemScreens.openBatteryOptimization()

                            permission.isSpecialAccess -> systemScreens.openAllFilesAccess()
                            else -> permissionRequester.request(listOf(permission)) {
                                statuses = permissionChecker.statuses()
                            }
                        }
                    }
                )
            }
        }
    }
    if (capabilities.supportsBackupConditions) {
        SettingsGroup {
            add {
                SettingsClickRow(
                    icon = Icons.Filled.Bolt,
                    title = stringResource(Res.string.permission_auto_start_title),
                    subtitle = stringResource(Res.string.permission_auto_start_rationale),
                    onClick = { systemScreens.openAutoStartSettings() }
                )
            }
        }
    }

}
