package com.sabbirtop111.sabbircloud.presentation.onboarding.steps

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sabbirtop111.sabbircloud.core.permissions.AppPermission
import com.sabbirtop111.sabbircloud.core.permissions.PermissionChecker
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPermissionRequester
import com.sabbirtop111.sabbircloud.presentation.platform.LocalSystemScreens
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.onboarding_allow_all_files
import com.sabbirtop111.sabbircloud.resources.onboarding_allow_media
import com.sabbirtop111.sabbircloud.resources.onboarding_continue
import com.sabbirtop111.sabbircloud.resources.onboarding_continue_without
import com.sabbirtop111.sabbircloud.resources.onboarding_files_access_covers_documents
import com.sabbirtop111.sabbircloud.resources.onboarding_looking_for_drives
import com.sabbirtop111.sabbircloud.resources.onboarding_storage_access
import com.sabbirtop111.sabbircloud.resources.onboarding_sabbircloud_needs_media_files
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.sabbirtop111.sabbircloud.presentation.onboarding.components.OnboardingPage
import com.sabbirtop111.sabbircloud.presentation.onboarding.components.BigButton
import androidx.compose.material.icons.filled.Photo

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PermissionsStep(working: Boolean, onResolved: () -> Unit) {
    var mediaRequested by rememberSaveable { mutableStateOf(false) }
    val mediaPermissions = listOf(
        AppPermission.MEDIA_IMAGES,
        AppPermission.MEDIA_VIDEO,
        AppPermission.NOTIFICATIONS
    )
    val permissionChecker = koinInject<PermissionChecker>()
    val permissionRequester = LocalPermissionRequester.current
    val systemScreens = LocalSystemScreens.current

    fun mediaAccess(): Boolean = mediaPermissions.all { permissionChecker.isGranted(it) }

    var mediaGranted by remember { mutableStateOf(mediaAccess()) }

    var allFilesGranted by remember { mutableStateOf(permissionChecker.hasAllFilesAccess()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mediaGranted = mediaAccess()
                allFilesGranted = permissionChecker.hasAllFilesAccess()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    OnboardingPage(
        icon = Icons.Filled.Photo,
        title = stringResource(Res.string.onboarding_storage_access),
        description = stringResource(Res.string.onboarding_sabbircloud_needs_media_files)
    ) {
        val askForMedia = !mediaGranted && !mediaRequested

        BigButton(
            label = when {
                working -> stringResource(Res.string.onboarding_looking_for_drives)
                askForMedia -> stringResource(Res.string.onboarding_allow_media)
                !allFilesGranted -> stringResource(Res.string.onboarding_allow_all_files)
                else -> stringResource(Res.string.onboarding_continue)
            },
            enabled = !working,
            loading = working,
            onClick = {
                when {
                    askForMedia -> permissionRequester.request(mediaPermissions) { mediaRequested = true }
                    !allFilesGranted -> systemScreens.openAllFilesAccess()
                    else -> onResolved()
                }
            }
        )

        if ((mediaRequested || mediaGranted) && !allFilesGranted) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.onboarding_files_access_covers_documents),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onResolved,
                shapes = ButtonDefaults.shapes(),
                enabled = !working,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(Res.string.onboarding_continue_without)) }
        }
    }
}
