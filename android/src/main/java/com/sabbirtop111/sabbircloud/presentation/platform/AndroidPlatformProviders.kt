package com.sabbirtop111.sabbircloud.presentation.platform

import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.ConnectionResult
import android.net.Uri
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.provider.OpenableColumns
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sabbirtop111.sabbircloud.BuildConfig
import com.sabbirtop111.sabbircloud.R
import com.sabbirtop111.sabbircloud.core.files.DocumentTreePaths
import com.sabbirtop111.sabbircloud.core.files.StandardBackupFolder
import com.sabbirtop111.sabbircloud.core.transfer.BackupWatchService
import com.sabbirtop111.sabbircloud.core.permissions.manifestPermission
import com.sabbirtop111.sabbircloud.core.permissions.openAutoStartSettings
import com.sabbirtop111.sabbircloud.core.permissions.openAllFilesAccess
import com.sabbirtop111.sabbircloud.core.permissions.openAppSettings
import com.sabbirtop111.sabbircloud.core.permissions.openBatteryOptimization
import com.sabbirtop111.sabbircloud.domain.model.AppTheme
import com.sabbirtop111.sabbircloud.domain.model.UserPreferences
import com.sabbirtop111.sabbircloud.domain.repository.SettingsRepository
import com.sabbirtop111.sabbircloud.presentation.applock.requireDeviceOwner
import com.sabbirtop111.sabbircloud.presentation.common.openLink
import com.sabbirtop111.sabbircloud.presentation.common.shareLocalFiles
import com.sabbirtop111.sabbircloud.presentation.components.FileSystemFolderPickerDialog
import com.sabbirtop111.sabbircloud.presentation.components.FolderListResult
import com.sabbirtop111.sabbircloud.presentation.components.LocalFolderItem
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassBackdrop
import com.sabbirtop111.sabbircloud.presentation.components.glass.LocalGlassDialogBackdrop
import com.sabbirtop111.sabbircloud.presentation.components.glass.LocalGlassDialogBackdropSlot
import com.sabbirtop111.sabbircloud.presentation.theme.SabbirCloudTheme
import java.io.File
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

@Composable
fun ProvidePlatformActions(content: @Composable () -> Unit) {
    val capabilities = koinInject<PlatformCapabilities>()
    val settingsRepository = koinInject<SettingsRepository>()
    val context = LocalContext.current
    val activity = LocalActivity.current

    val prefs by settingsRepository.preferences.collectAsStateWithLifecycle(UserPreferences())
    val darkTheme = when (prefs.theme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }

    val urlOpener = remember(context) { UrlOpener { url -> openLink(context, url) } }
    val appCloser = remember(context, activity) {
        AppCloser {
            runCatching {
                context.stopService(Intent(context, BackupWatchService::class.java))
            }
            activity?.finishAffinity()
            android.os.Process.killProcess(android.os.Process.myPid())
        }
    }
    val telegramLinkOpener = remember(context) { AndroidTelegramLinkOpener(context) }

    var activeFolderPickerCallback by remember { mutableStateOf<((PickResult) -> Unit)?>(null) }
    val dialogBackdrop = remember { mutableStateOf<GlassBackdrop?>(null) }

    val folderCallback = remember { CallbackHolder<PickResult>() }
    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        val path = uri?.let { DocumentTreePaths.treeToFilePath(context, it) }
        folderCallback.fire(
            when {
                uri == null -> PickResult.Canceled
                path == null -> PickResult.Unreadable
                else -> PickResult.Picked(path)
            }
        )
    }
    val folderPicker = remember {
        FolderPicker { onPicked ->
            activeFolderPickerCallback = onPicked
        }
    }

    val fileCallback = remember { CallbackHolder<PickResult>() }
    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            fileCallback.fire(PickResult.Canceled)
        } else {
            val path = DocumentTreePaths.documentToFilePath(context, uri)
            if (path != null) {
                fileCallback.fire(PickResult.Picked(path))
            } else {
                // Cloud/other providers have no real path: copy the content to cache so
                // callers (e.g. vault add) always get a readable local file.
                thread {
                    val copy = copyPickedDocument(context, uri)
                    fileCallback.fire(
                        if (copy != null) PickResult.Picked(copy) else PickResult.Unreadable
                    )
                }
            }
        }
    }
    val filePicker = remember {
        FilePicker { onPicked ->
            fileCallback.arm(onPicked)
            fileLauncher.launch(arrayOf("*/*"))
        }
    }

    val imageCallback = remember { CallbackHolder<PickResult>() }
    val imageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) {
            imageCallback.fire(PickResult.Canceled)
        } else {
            thread {
                val copy = File(context.cacheDir, "$PICKED_IMAGES_DIR/${System.currentTimeMillis()}")
                val copied = runCatching {
                    copy.parentFile?.mkdirs()
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        copy.outputStream().use { output -> input.copyTo(output) }
                    } != null
                }.getOrDefault(false)

                imageCallback.fire(
                    if (copied) PickResult.Picked(copy.absolutePath) else PickResult.Unreadable
                )
            }
        }
    }
    val imagePicker = remember {
        ImagePicker { onPicked ->
            imageCallback.arm(onPicked)
            imageLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    val multiCallback = remember { CallbackHolder<List<String>>() }
    val multiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> multiCallback.fire(uris.map { it.toString() }) }
    val multiFilePicker = remember {
        MultiFilePicker { onPicked ->
            multiCallback.arm(onPicked)
            multiLauncher.launch(arrayOf("*/*"))
        }
    }

    val scanCallback = remember { CallbackHolder<String?>() }
    val scanLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val output = if (result.resultCode == Activity.RESULT_OK) {
            result.data?.let(GmsDocumentScanningResult::fromActivityResultIntent)
        } else {
            null
        }
        scanCallback.fire(output?.pdf?.uri?.let { copyScannedPdf(context, it) })
    }
    val documentScanner = remember(context) {
        object : DocumentScanner {
            override fun scan(onScanned: (String?) -> Unit, onUnavailable: () -> Unit) {
                val available = GoogleApiAvailability.getInstance()
                    .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
                if (!available) {
                    onUnavailable()
                    return
                }
                val hostActivity = activity
                if (hostActivity == null) {
                    onUnavailable()
                    return
                }
                scanCallback.arm(onScanned)
                try {
                    val scanClient = GmsDocumentScanning.getClient(
                        GmsDocumentScannerOptions.Builder()
                            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                            .setGalleryImportAllowed(true)
                            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_PDF)
                            .build()
                    )
                    scanClient.getStartScanIntent(hostActivity)
                        .addOnSuccessListener { intentSender ->
                            scanLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                        }
                        .addOnFailureListener {
                            scanCallback.arm {}
                            onUnavailable()
                        }
                } catch (error: Exception) {
                    scanCallback.arm {}
                    onUnavailable()
                }
            }

            override fun prepareImport(reference: String, displayName: String): String =
                renameScannedPdf(reference, displayName)
        }
    }

    val fileSharer = remember(context) {
        FileSharer { paths, mimeType, chooserTitle ->
            shareLocalFiles(context, paths, mimeType, chooserTitle)
        }
    }

    val imageClipboard = remember(context) { AndroidImageClipboard(context.applicationContext) }

    val consentCallback = remember { CallbackHolder<Boolean>() }
    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        consentCallback.fire(result.resultCode == Activity.RESULT_OK)
    }
    val deleteConsentLauncher = remember {
        DeleteConsentLauncher { request, onResult ->
            consentCallback.arm(onResult)
            consentLauncher.launch(IntentSenderRequest.Builder(request).build())
        }
    }

    val permissionCallback = remember { CallbackHolder<Unit>() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionCallback.fire(Unit) }
    val permissionRequester = remember {
        PermissionRequester { permissions, onDone ->
            val manifest = permissions.mapNotNull { it.manifestPermission }
            if (manifest.isEmpty()) {
                onDone()
            } else {
                permissionCallback.arm { onDone() }
                permissionLauncher.launch(manifest.toTypedArray())
            }
        }
    }

    val systemScreens = remember(context) {
        object : SystemScreens {
            override fun openAppSettings() = openAppSettings(context)
            override fun openAllFilesAccess() = openAllFilesAccess(context)
            override fun openBatteryOptimization() = openBatteryOptimization(context)
            override fun openAutoStartSettings() = openAutoStartSettings(context)
        }
    }

    val vaultBiometric = remember(activity) {
        AndroidVaultBiometric(activity as? FragmentActivity)
    }

    val deviceOwnerGate = remember(activity) {
        DeviceOwnerGate { title, subtitle, onDenied, onConfirmed ->
            requireDeviceOwner(
                activity = activity as? FragmentActivity,
                title = title,
                subtitle = subtitle,
                onDenied = onDenied,
                onConfirmed = onConfirmed
            )
        }
    }

    val standardFolders = remember {
        StandardBackupFolder.entries.map { StandardFolderOption(it.labelRes, it.path) }
    }

    val appIcon: @Composable (Modifier) -> Unit = { modifier ->
        AsyncImage(
            model = R.mipmap.ic_launcher_plasma,
            contentDescription = null,
            modifier = modifier
        )
    }

    val externalStorageRoot = remember {
        Environment.getExternalStorageDirectory().absolutePath
    }

    CompositionLocalProvider(
        LocalAppIcon provides appIcon,
        LocalAppUpdater provides remember { AndroidAppUpdater(context) },
        LocalLocalMediaScanner provides remember { AndroidLocalMediaScanner(context) },
        LocalStandardFolders provides standardFolders,
        LocalUrlOpener provides urlOpener,
        LocalTelegramLinkOpener provides telegramLinkOpener,
        LocalFolderPicker provides folderPicker,
        LocalFilePicker provides filePicker,
        LocalImagePicker provides imagePicker,
        LocalMultiFilePicker provides multiFilePicker,
        LocalDocumentScanner provides documentScanner,
        LocalVaultBiometric provides vaultBiometric,
        LocalFileSharer provides fileSharer,
        LocalAppCloser provides appCloser,
        LocalImageClipboard provides imageClipboard,
        LocalDeleteConsentLauncher provides deleteConsentLauncher,
        LocalPermissionRequester provides permissionRequester,
        LocalSystemScreens provides systemScreens,
        LocalDeviceOwnerGate provides deviceOwnerGate,
        LocalAppVersion provides BuildConfig.VERSION_NAME,
        LocalPlatformScreens provides AndroidPlatformScreens,
        LocalPlatformCapabilities provides capabilities,
        LocalLauncherIconOptions provides AndroidLauncherIconOptions.takeUnless { capabilities.usesRemoteControl },
        LocalGlassDialogBackdropSlot provides dialogBackdrop
    ) {
        content()

        activeFolderPickerCallback?.let { callback ->
            SabbirCloudTheme(
                darkTheme = darkTheme,
                themeColor = prefs.themeColor,
                themeStyle = prefs.themeStyle,
                pureBlack = prefs.pureBlack
            ) {
                CompositionLocalProvider(LocalGlassDialogBackdrop provides dialogBackdrop.value) {
                    FileSystemFolderPickerDialog(
                        rootPath = externalStorageRoot,
                        listSubfolders = { path ->
                            withContext(Dispatchers.IO) {
                                val dir = File(path)
                                val javaFiles = runCatching { dir.listFiles() }.getOrNull()
                                if (javaFiles == null) {
                                    FolderListResult.Unreadable
                                } else {
                                    val items = javaFiles.filter { it.isDirectory }
                                        .sortedBy { it.name.lowercase() }
                                        .map { LocalFolderItem(it.name, it.absolutePath) }
                                    FolderListResult.Success(items)
                                }
                            }
                        },
                        createSubfolder = { parentPath, name ->
                            withContext(Dispatchers.IO) {
                                runCatching { File(parentPath, name).mkdir() }.getOrDefault(false)
                            }
                        },
                        onUseSaf = {
                            val cb = callback
                            activeFolderPickerCallback = null
                            folderCallback.arm(cb)
                            folderLauncher.launch(null)
                        },
                        onConfirm = { path ->
                            activeFolderPickerCallback = null
                            callback(PickResult.Picked(path))
                        },
                        onDismiss = {
                            activeFolderPickerCallback = null
                            callback(PickResult.Canceled)
                        }
                    )
                }
            }
        }
    }
}

private const val PICKED_IMAGES_DIR = "picked-images"


private fun copyPickedDocument(context: Context, uri: Uri): String? {
    val displayName = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()?.let { raw ->
        raw.map { ch -> if (ch == '/' || ch == '\\' || ch.code < 32) '_' else ch }
            .joinToString("")
            .trim()
            .trimStart('.')
    }?.takeIf { it.isNotBlank() } ?: "picked-file"

    val copy = File(
        context.cacheDir,
        "picked_docs/${System.currentTimeMillis()}_$displayName"
    )
    return runCatching {
        copy.parentFile?.mkdirs()
        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
            copy.outputStream().use { output -> input.copyTo(output) }
        } != null && copy.isFile && copy.length() > 0L
        if (copied) copy.absolutePath else null
    }.getOrNull()
}

private fun copyScannedPdf(context: Context, uri: Uri): String? {
    val dir = File(context.cacheDir, "scans").apply { mkdirs() }
    val target = File(dir, "scan_${System.currentTimeMillis()}.pdf")
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        target.absolutePath
    }.getOrNull()
}

private fun renameScannedPdf(reference: String, displayName: String): String {
    val source = File(reference)
    if (!source.isFile) return reference

    var safe = displayName
        .replace("/", "_")
        .replace("\\", "_")
        .trim()
        .trimEnd('.')
    if (safe.isBlank()) safe = source.nameWithoutExtension
    val finalName = if (safe.endsWith(".pdf", ignoreCase = true)) safe else "$safe.pdf"

    val dir = source.parentFile ?: return reference
    var target = File(dir, finalName)
    var counter = 2
    while (target.exists() && target.absolutePath != source.absolutePath) {
        target = File(dir, "${finalName.dropLast(4)} ($counter).pdf")
        counter++
    }
    if (target.absolutePath == source.absolutePath) return reference
    return if (source.renameTo(target)) target.absolutePath else reference
}
