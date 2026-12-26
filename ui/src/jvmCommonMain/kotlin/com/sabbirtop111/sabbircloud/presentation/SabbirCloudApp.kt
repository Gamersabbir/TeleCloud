package com.sabbirtop111.sabbircloud.presentation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.sabbirtop111.sabbircloud.core.files.AppStoragePaths
import com.sabbirtop111.sabbircloud.core.update.downloadApkAsset
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.io.File

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocaleList
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sabbirtop111.sabbircloud.core.files.PendingShare
import com.sabbirtop111.sabbircloud.domain.model.AppLanguage
import com.sabbirtop111.sabbircloud.domain.model.AppTheme
import com.sabbirtop111.sabbircloud.presentation.applock.LockScreen
import com.sabbirtop111.sabbircloud.presentation.components.LocalCompactLayout
import com.sabbirtop111.sabbircloud.presentation.components.glass.LocalGlassDialogBackdrop
import com.sabbirtop111.sabbircloud.presentation.components.glass.LocalGlassDialogBackdropSlot
import com.sabbirtop111.sabbircloud.presentation.components.glass.LocalLiquidGlass
import com.sabbirtop111.sabbircloud.presentation.components.glass.glassSource
import com.sabbirtop111.sabbircloud.presentation.components.glass.liquidGlassSupported
import com.sabbirtop111.sabbircloud.presentation.components.glass.rememberGlassBackdrop
import com.sabbirtop111.sabbircloud.presentation.components.SessionBrokenDialog
import com.sabbirtop111.sabbircloud.presentation.components.DamagedUploadsDialog
import com.sabbirtop111.sabbircloud.presentation.components.UpdateDialog
import com.sabbirtop111.sabbircloud.presentation.platform.LocalAppVersion
import com.sabbirtop111.sabbircloud.presentation.platform.LocalUrlOpener
import com.sabbirtop111.sabbircloud.presentation.platform.LocalAppUpdater
import com.sabbirtop111.sabbircloud.presentation.theme.SabbirCloudTheme
import com.sabbirtop111.sabbircloud.presentation.theme.systemDarkTheme
import org.koin.compose.viewmodel.koinViewModel
import com.sabbirtop111.sabbircloud.presentation.common.platformConfiguration
import com.sabbirtop111.sabbircloud.presentation.scaffold.MainScaffold
import com.sabbirtop111.sabbircloud.core.common.NotificationTarget
import com.sabbirtop111.sabbircloud.presentation.components.BlockingProgressDialog
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.channels_opening_drive
import org.jetbrains.compose.resources.stringResource

@Composable
fun SabbirCloudApp(
    pendingShare: PendingShare,
    notificationTarget: NotificationTarget? = null,
    onTargetHandled: () -> Unit = {},
    onSplashReady: () -> Unit = {},
    apkInstaller: ((File) -> Unit)? = null,
    viewModel: AppViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppStopped()
                Lifecycle.Event.ON_START -> viewModel.onAppStarted()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val darkTheme = when (state.theme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.SYSTEM -> systemDarkTheme()
    }

    val pendingUpdate by viewModel.pendingUpdate.collectAsStateWithLifecycle()
    val forcedUpdate by viewModel.forcedUpdate.collectAsStateWithLifecycle()
    val forcedRelease = forcedUpdate?.takeIf { state.onboardingComplete }
    SideEffect {
        if (!state.loading) onSplashReady()
    }

    val storagePaths = if (apkInstaller != null) koinInject<AppStoragePaths>() else null
    var downloadState by remember {
        mutableStateOf<UpdateDownloadUiState>(UpdateDownloadUiState.Idle)
    }
    var pendingUpdateProgress by remember { mutableStateOf<Float?>(null) }
    val appUpdater = LocalAppUpdater.current
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    val downloadScope = rememberCoroutineScope()
    val startForcedDownload: () -> Unit = {
        val release = forcedRelease
        val url = release?.apkUrl
        val paths = storagePaths
        if (release != null && url != null && paths != null) {
            downloadScope.launch {
                downloadState = UpdateDownloadUiState.Downloading(0f)
                val dest = File(paths.cacheDir, "update-${release.version}.apk")
                runCatching {
                    if (dest.exists()) dest.delete()
                    downloadApkAsset(url, dest) { fraction ->
                        downloadState = UpdateDownloadUiState.Downloading(fraction)
                    }
                }.onSuccess {
                    downloadedApk = dest
                    downloadState = UpdateDownloadUiState.Ready
                }.onFailure {
                    downloadState = UpdateDownloadUiState.Failed
                }
            }
        }
    }
    val sessionBroken by viewModel.sessionBroken.collectAsStateWithLifecycle()
    val sessionRevoked by viewModel.sessionRevoked.collectAsStateWithLifecycle()
    val damagedUploadNames by viewModel.damagedUploadNames.collectAsStateWithLifecycle()
    val switchingDrive by viewModel.switchingDrive.collectAsStateWithLifecycle()
    val urlOpener = LocalUrlOpener.current

    val systemLocaleList = LocalLocaleList.current
    val targetLocaleList = remember(state.language, systemLocaleList) {
        when (state.language) {
            AppLanguage.SYSTEM -> systemLocaleList
            else -> LocaleList(Locale(state.language.code))
        }
    }

    val layoutDirection = remember(state.language, targetLocaleList) {
        val effective = when (state.language) {
            AppLanguage.SYSTEM -> AppLanguage.fromCode(targetLocaleList.localeList.firstOrNull()?.language)
            else -> state.language
        }

        if (effective.rightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr
    }

    val systemDefault = remember { java.util.Locale.getDefault() }
    val configuration = platformConfiguration()
    remember(state.language, configuration) {
        java.util.Locale.setDefault(
            when (state.language) {
                AppLanguage.SYSTEM -> systemDefault
                else -> java.util.Locale.forLanguageTag(state.language.code)
            }
        )
        true
    }

    val liquidGlass = state.liquidGlass && liquidGlassSupported

    SabbirCloudTheme(
        darkTheme = darkTheme,
        themeColor = state.themeColor,
        themeStyle = state.themeStyle,
        pureBlack = state.pureBlack
    ) {
        val dialogBackdrop = if (liquidGlass) rememberGlassBackdrop() else null
        val dialogBackdropSlot = LocalGlassDialogBackdropSlot.current
        SideEffect { dialogBackdropSlot?.value = dialogBackdrop }

        CompositionLocalProvider(
            (LocalLocaleList as ProvidableCompositionLocal<LocaleList>) provides targetLocaleList,
            LocalLayoutDirection provides layoutDirection,
            LocalCompactLayout provides state.compactLayout,
            LocalLiquidGlass provides liquidGlass,
            LocalGlassDialogBackdrop provides dialogBackdrop
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .glassSource(dialogBackdrop)
            ) {
                when {
                    state.loading -> Box(
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )

                    state.locked -> LockScreen(onUnlocked = viewModel::unlock)

                    forcedRelease != null -> ForceUpdateScreen(
                        release = forcedRelease,
                        currentVersion = LocalAppVersion.current,
                        onUpdate = { urlOpener.open(forcedRelease.pageUrl) },
                        downloadState = downloadState,
                        onStartDownload = if (apkInstaller != null && forcedRelease.apkUrl != null) {
                            startForcedDownload
                        } else {
                            null
                        },
                        onInstallDownloaded = { downloadedApk?.let { apkInstaller?.invoke(it) } }
                    )

                    else -> MainScaffold(
                        pendingShare = pendingShare,
                        onboardingComplete = state.onboardingComplete,
                        notificationTarget = notificationTarget,
                        onTargetHandled = onTargetHandled,
                        onOpenDrive = viewModel::openDrive,
                        onUpdateRequested = { viewModel.checkForUpdate(force = true) },
                        driveMissing = viewModel.driveMissing
                    )
                }
            }

            if (sessionBroken || sessionRevoked) {
                SessionBrokenDialog(
                    revoked = sessionRevoked && !sessionBroken,
                    onSignInAgain = viewModel::resetSession
                )
            }

            if (switchingDrive && forcedRelease == null && !state.locked) {
                BlockingProgressDialog(message = stringResource(Res.string.channels_opening_drive))
            }

            if (damagedUploadNames.isNotEmpty() && forcedRelease == null && !state.loading && !state.locked) {
                DamagedUploadsDialog(
                    fileNames = damagedUploadNames,
                    onDismiss = viewModel::dismissDamagedUploads
                )
            }

            pendingUpdate?.takeIf { forcedRelease == null && !state.loading && !state.locked }?.let { release ->
                UpdateDialog(
                    currentVersion = LocalAppVersion.current,
                    onOpenUrl = urlOpener::open,
                    release = release,
                    onDownload = {
                        val apkUrl = release.apkUrl
                        if (apkUrl != null) {
                            pendingUpdateProgress = -1f
                            appUpdater.download(
                                apkUrl = apkUrl,
                                onProgress = { pendingUpdateProgress = it },
                                onComplete = {
                                    pendingUpdateProgress = null
                                    viewModel.dismissUpdate()
                                },
                                onError = {
                                    pendingUpdateProgress = null
                                    urlOpener.open(release.pageUrl)
                                }
                            )
                        } else {
                            viewModel.dismissUpdate()
                            urlOpener.open(release.pageUrl)
                        }
                    },
                    progress = pendingUpdateProgress,
                    onCancelDownload = {
                        appUpdater.cancel()
                        pendingUpdateProgress = null
                    },
                    onDismiss = {
                        if (pendingUpdateProgress != null) {
                            appUpdater.cancel()
                            pendingUpdateProgress = null
                        }
                        viewModel.dismissUpdate()
                    }
                )
            }
        }
    }
}
