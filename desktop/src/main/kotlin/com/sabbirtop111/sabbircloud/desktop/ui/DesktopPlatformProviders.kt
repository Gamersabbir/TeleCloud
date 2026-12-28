package com.sabbirtop111.sabbircloud.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.sabbirtop111.sabbircloud.desktop.BuildInfo
import com.sabbirtop111.sabbircloud.desktop.files.DesktopFileRevealer
import com.sabbirtop111.sabbircloud.desktop.files.DesktopStandardFolderPaths
import com.sabbirtop111.sabbircloud.presentation.platform.DeleteConsentLauncher
import com.sabbirtop111.sabbircloud.presentation.platform.DeviceOwnerGate
import com.sabbirtop111.sabbircloud.presentation.platform.FilePicker
import com.sabbirtop111.sabbircloud.presentation.platform.FileSharer
import com.sabbirtop111.sabbircloud.presentation.platform.FolderPicker
import com.sabbirtop111.sabbircloud.presentation.platform.ImagePicker
import com.sabbirtop111.sabbircloud.presentation.platform.LocalAppIcon
import com.sabbirtop111.sabbircloud.presentation.platform.LocalAppVersion
import com.sabbirtop111.sabbircloud.presentation.platform.LocalDeleteConsentLauncher
import com.sabbirtop111.sabbircloud.presentation.platform.LocalDeviceOwnerGate
import com.sabbirtop111.sabbircloud.presentation.platform.LocalDownloadLocationConfigurable
import com.sabbirtop111.sabbircloud.presentation.platform.LocalFilePicker
import com.sabbirtop111.sabbircloud.presentation.platform.LocalFileRevealer
import com.sabbirtop111.sabbircloud.presentation.platform.LocalFileSharer
import com.sabbirtop111.sabbircloud.presentation.platform.AppCloser
import com.sabbirtop111.sabbircloud.presentation.platform.LocalAppCloser
import kotlin.system.exitProcess
import com.sabbirtop111.sabbircloud.presentation.platform.LocalImageClipboard
import com.sabbirtop111.sabbircloud.presentation.platform.LocalFolderPicker
import com.sabbirtop111.sabbircloud.presentation.platform.LocalImagePicker
import com.sabbirtop111.sabbircloud.presentation.platform.LocalLauncherIconOptions
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMultiFilePicker
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPermissionRequester
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPlatformScreens
import com.sabbirtop111.sabbircloud.presentation.platform.LocalStandardFolders
import com.sabbirtop111.sabbircloud.presentation.platform.LocalSystemScreens
import com.sabbirtop111.sabbircloud.presentation.platform.LocalTelegramLinkOpener
import com.sabbirtop111.sabbircloud.presentation.platform.LocalUrlOpener
import com.sabbirtop111.sabbircloud.presentation.platform.AppUpdater
import com.sabbirtop111.sabbircloud.presentation.platform.LocalAppUpdater
import com.sabbirtop111.sabbircloud.presentation.platform.LocalLocalMediaScanner
import com.sabbirtop111.sabbircloud.presentation.platform.MultiFilePicker
import com.sabbirtop111.sabbircloud.presentation.platform.PermissionRequester
import com.sabbirtop111.sabbircloud.presentation.platform.PickResult
import com.sabbirtop111.sabbircloud.presentation.platform.PlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.platform.StandardFolderOption
import com.sabbirtop111.sabbircloud.presentation.platform.SystemScreens
import com.sabbirtop111.sabbircloud.presentation.platform.UrlOpener
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.desktop.resources.Res as DesktopRes
import com.sabbirtop111.sabbircloud.desktop.resources.launcher_icon_plasma
import com.sabbirtop111.sabbircloud.resources.backup_folder_documents
import com.sabbirtop111.sabbircloud.resources.backup_folder_downloads
import com.sabbirtop111.sabbircloud.resources.backup_folder_pictures
import com.sabbirtop111.sabbircloud.resources.common_category_videos
import com.sabbirtop111.sabbircloud.resources.ic_launcher
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.net.URI
import javax.swing.JFileChooser
import kotlin.concurrent.thread
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject

@Composable
fun ProvideDesktopPlatformActions(content: @Composable () -> Unit) {
    val capabilities = koinInject<PlatformCapabilities>()
    val folderPaths = koinInject<DesktopStandardFolderPaths>()

    val standardFolders = remember(folderPaths) {
        listOfNotNull(
            folderPaths.pictures?.let { StandardFolderOption(Res.string.backup_folder_pictures, it) },
            folderPaths.movies?.let { StandardFolderOption(Res.string.common_category_videos, it) },
            folderPaths.documents?.let {
                StandardFolderOption(Res.string.backup_folder_documents, it)
            },
            folderPaths.downloads?.let {
                StandardFolderOption(Res.string.backup_folder_downloads, it)
            }
        )
    }

    val urlOpener = remember {
        UrlOpener { url ->
            runCatching { Desktop.getDesktop().browse(URI(url)) }
        }
    }

    val folderPicker = remember {
        FolderPicker { onPicked ->
            thread {
                val chooser = JFileChooser().apply {
                    fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                }

                val result = if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                    PickResult.Picked(chooser.selectedFile.absolutePath)
                } else {
                    PickResult.Canceled
                }

                onPicked(result)
            }
        }
    }

    val filePicker = remember {
        FilePicker { onPicked ->
            thread {
                val dialog = FileDialog(null as Frame?, "", FileDialog.LOAD)
                dialog.isVisible = true

                val file = dialog.file
                val result = if (file == null) {
                    PickResult.Canceled
                } else {
                    PickResult.Picked(File(dialog.directory, file).absolutePath)
                }

                onPicked(result)
            }
        }
    }

    val imagePicker = remember {
        ImagePicker { onPicked ->
            thread {
                val dialog = FileDialog(null as Frame?, "", FileDialog.LOAD)
                dialog.file = IMAGE_EXTENSIONS.joinToString(";") { "*.$it" }
                dialog.setFilenameFilter { _, name ->
                    name.substringAfterLast('.', "").lowercase() in IMAGE_EXTENSIONS
                }
                dialog.isVisible = true

                val file = dialog.file
                val result = if (file == null) {
                    PickResult.Canceled
                } else {
                    PickResult.Picked(File(dialog.directory, file).absolutePath)
                }

                onPicked(result)
            }
        }
    }

    val multiFilePicker = remember {
        MultiFilePicker { onPicked ->
            thread {
                val dialog = FileDialog(null as Frame?, "", FileDialog.LOAD)
                dialog.isMultipleMode = true
                dialog.isVisible = true
                onPicked(dialog.files.orEmpty().map { it.absolutePath })
            }
        }
    }

    val fileSharer = remember {
        FileSharer { paths, _, _ ->
            paths.firstOrNull()?.let { path ->
                runCatching {
                    Desktop.getDesktop().open(File(path).parentFile)
                }
            }
        }
    }

    val imageClipboard = remember { DesktopImageClipboard() }

    val deleteConsentLauncher = remember {
        DeleteConsentLauncher { _, onResult -> onResult(true) }
    }

    val fileRevealer = remember { DesktopFileRevealer() }
    val telegramLinkOpener = remember { DesktopTelegramLinkOpener() }

    val permissionRequester = remember {
        PermissionRequester { _, onDone -> onDone() }
    }

    val systemScreens = remember {
        object : SystemScreens {
            override fun openAppSettings() = Unit

            override fun openAllFilesAccess() = Unit

            override fun openBatteryOptimization() = Unit

            override fun openAutoStartSettings() = Unit
        }
    }

    val deviceOwnerGate = remember {
        DeviceOwnerGate { _, _, _, onConfirmed -> onConfirmed() }
    }

    val appIcon: @Composable (Modifier) -> Unit = { modifier ->
        Image(
            painter = painterResource(DesktopRes.drawable.launcher_icon_plasma),
            contentDescription = null,
            modifier = modifier
        )
    }

    CompositionLocalProvider(
        LocalAppIcon provides appIcon,
        LocalLocalMediaScanner provides remember { DesktopLocalMediaScanner() },
        LocalStandardFolders provides standardFolders,
        LocalUrlOpener provides urlOpener,
        LocalAppUpdater provides remember {
            object : AppUpdater {
                override fun download(
                    apkUrl: String,
                    onProgress: (Float) -> Unit,
                    onComplete: () -> Unit,
                    onError: () -> Unit
                ) {
                    urlOpener.open(apkUrl)
                    onComplete()
                }

                override fun cancel() = Unit
            }
        },
        LocalTelegramLinkOpener provides telegramLinkOpener,
        LocalFolderPicker provides folderPicker,
        LocalFilePicker provides filePicker,
        LocalImagePicker provides imagePicker,
        LocalMultiFilePicker provides multiFilePicker,
        LocalFileSharer provides fileSharer,
        LocalAppCloser provides remember { AppCloser { exitProcess(0) } },
        LocalImageClipboard provides imageClipboard,
        LocalDeleteConsentLauncher provides deleteConsentLauncher,
        LocalPermissionRequester provides permissionRequester,
        LocalSystemScreens provides systemScreens,
        LocalDeviceOwnerGate provides deviceOwnerGate,
        LocalAppVersion provides BuildInfo.VERSION,
        LocalDownloadLocationConfigurable provides true,
        LocalPlatformScreens provides DesktopPlatformScreens,
        LocalFileRevealer provides fileRevealer,
        LocalPlatformCapabilities provides capabilities,
        LocalLauncherIconOptions provides DesktopLauncherIconOptions,
        content = content
    )
}

private val IMAGE_EXTENSIONS = listOf("jpg", "jpeg", "png", "gif", "bmp")
