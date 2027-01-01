package com.sabbirtop111.sabbircloud.presentation

import android.app.AlertDialog
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.Settings
import androidx.core.content.FileProvider

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.sabbirtop111.sabbircloud.LAST_CRASH_FILE
import com.sabbirtop111.sabbircloud.core.common.AppNotifications
import com.sabbirtop111.sabbircloud.core.common.SafeLog
import com.sabbirtop111.sabbircloud.core.common.NotificationTarget
import com.sabbirtop111.sabbircloud.core.files.PendingShare
import com.sabbirtop111.sabbircloud.core.media.PipController
import com.sabbirtop111.sabbircloud.core.security.vault.VaultPinGate
import com.sabbirtop111.sabbircloud.domain.repository.SettingsRepository
import com.sabbirtop111.sabbircloud.domain.model.BackupTrigger
import com.sabbirtop111.sabbircloud.domain.repository.BackupRepository
import com.sabbirtop111.sabbircloud.presentation.platform.LauncherIconSwitcher
import com.sabbirtop111.sabbircloud.presentation.platform.ProvidePlatformActions
import com.sabbirtop111.sabbircloud.presentation.platform.ProvideTvFocus
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

/** BiometricPrompt requires a FragmentActivity. */
class MainActivity : FragmentActivity() {

    private val settingsRepository: SettingsRepository by inject()
    private val backupRepository: BackupRepository by inject()
    private val pipController: PipController by inject()
    private val vaultPinGate: VaultPinGate by inject()

    /**
     * The launch theme can only name a static color, so the window is repainted with the theme's
     * color to hide the seam.
     */
    private fun applyWindowBackground() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

        val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val dark = nightMode == Configuration.UI_MODE_NIGHT_YES
        val scheme = if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)

        window.setBackgroundDrawable(scheme.background.toArgb().toDrawable())
    }

    private fun observeScreenshotProtection() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    combine(
                        settingsRepository.preferences
                            .map { it.appLockEnabled || it.blockScreenCapture }
                            .distinctUntilChanged(),
                        vaultPinGate.screenVisible
                    ) { prefLocked, vaultVisible -> prefLocked || vaultVisible }
                        .distinctUntilChanged()
                        .collect { locked ->
                            if (locked) {
                                window.setFlags(
                                    WindowManager.LayoutParams.FLAG_SECURE,
                                    WindowManager.LayoutParams.FLAG_SECURE
                                )
                            } else {
                                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            }

                            pipController.setSecureWindow(locked)
                        }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    SafeLog.w(TAG, "Screenshot protection observation failed", e)
                }
            }
        }
    }

    private fun observeLauncherIcon() {
        lifecycleScope.launch {
            try {
                settingsRepository.preferences
                    .map { it.launcherIcon }
                    .distinctUntilChanged()
                    .collect { icon ->
                        withContext(Dispatchers.IO) {
                            LauncherIconSwitcher.apply(applicationContext, icon)
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                SafeLog.w(TAG, "Launcher icon observation failed", e)
            }
        }
    }

    private fun observeRecentsVisibility() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    settingsRepository.preferences
                        .map { it.hideFromRecents }
                        .distinctUntilChanged()
                        .collect { hide ->
                            runCatching {
                                getSystemService(ActivityManager::class.java)
                                    ?.appTasks
                                    ?.forEach { it.setExcludeFromRecents(hide) }
                            }.onFailure {
                                SafeLog.w(TAG, "Recents visibility update failed", it)
                            }
                        }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    SafeLog.w(TAG, "Recents visibility observation failed", e)
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        pipController.enter(this)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pipController.onModeChanged(isInPictureInPictureMode)
    }

    private companion object {
        const val TAG = "MainActivity"
        const val MAX_CRASH_REPORT_CHARS = 6_000
    }

    private var splashReady = false

    private val pendingShare: PendingShare by inject()

    private val notificationTarget = MutableStateFlow<NotificationTarget?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == AppNotifications.ACTION_BACKUP_NOW) {
            lifecycleScope.launch {
                runCatching { backupRepository.startBackup(BackupTrigger.MANUAL) }
            }
        }

        val shared = sharedUris(intent)
        val sharedText = intent?.takeIf { it.action == Intent.ACTION_SEND }
            ?.getStringExtra(Intent.EXTRA_TEXT)

        pendingShare.offer(shared.map { it.toString() })
        pendingShare.offerText(sharedText)

        notificationTarget.value = when {
            intent?.action == AppNotifications.ACTION_BACKUP_NOW ->
                NotificationTarget(AppNotifications.DESTINATION_HOME)

            shared.isNotEmpty() -> NotificationTarget(AppNotifications.DESTINATION_FILES)
            !sharedText.isNullOrBlank() -> NotificationTarget(AppNotifications.DESTINATION_NOTE)
            else -> targetOf(intent)
        }
    }

    private fun sharedUris(intent: Intent?): List<Uri> = when (intent?.action) {
        Intent.ACTION_SEND ->
            listOfNotNull(
                IntentCompat.getParcelableExtra(
                    intent,
                    Intent.EXTRA_STREAM,
                    Uri::class.java
                )
            )

        Intent.ACTION_SEND_MULTIPLE ->
            IntentCompat.getParcelableArrayListExtra(
                intent,
                Intent.EXTRA_STREAM,
                Uri::class.java
            ).orEmpty()

        else -> emptyList()
    }

    private fun targetOf(intent: Intent?): NotificationTarget? {
        val opened = intent?.takeIf { it.action == AppNotifications.ACTION_OPEN_DESTINATION }

        val chatId = opened
            ?.takeIf { it.hasExtra(AppNotifications.EXTRA_CHAT_ID) }
            ?.getLongExtra(AppNotifications.EXTRA_CHAT_ID, 0)

        return opened
            ?.getStringExtra(AppNotifications.EXTRA_DESTINATION)
            ?.let { NotificationTarget(it, chatId) }
    }

    private val Intent?.isFromHistory: Boolean
        get() = this != null && flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0

    private fun clearNotificationTarget() {
        notificationTarget.value = null
        intent?.removeExtra(AppNotifications.EXTRA_CHAT_ID)
    }

    /**
     * If the previous launch crashed, its stack trace was saved to a file before
     * the process died. Show it once (with a Copy button) so field crashes can
     * be reported exactly instead of being guessed at, then delete the file.
     */
    private fun showPendingCrashReport(): Boolean {
        val crashFile = File(filesDir, LAST_CRASH_FILE)
        val report = runCatching {
            if (crashFile.exists()) crashFile.readText().takeIf { it.isNotBlank() } else null
        }.getOrNull() ?: return false

        // Dismiss the splash so the dialog is visible. The caller skips the
        // normal UI for this launch (it would crash again before the report
        // could be read), and the file is deleted only once actually shown.
        splashReady = true

        val dialog = AlertDialog.Builder(this)
            .setTitle("Previous launch crashed")
            .setMessage(report.take(MAX_CRASH_REPORT_CHARS))
            .setPositiveButton("Copy report") { _, _ ->
                runCatching {
                    val clipboard =
                        getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("crash report", report))
                }
            }
            .setNegativeButton("Close", null)
            .create()
        dialog.setOnShowListener { runCatching { crashFile.delete() } }
        dialog.setOnDismissListener { runCatching { finish() } }
        window.decorView.post { runCatching { dialog.show() } }
        return true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { !splashReady }
        if (showPendingCrashReport()) return
        lifecycleScope.launch {
            delay(5_000L)
            splashReady = true
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        applyWindowBackground()
        observeScreenshotProtection()
        observeLauncherIcon()
        observeRecentsVisibility()

        if (savedInstanceState != null || intent.isFromHistory) {
            intent?.removeExtra(AppNotifications.EXTRA_CHAT_ID)
        }

        runCatching { handleIntent(intent) }
            .onFailure { SafeLog.w(TAG, "Launch intent handling failed", it) }

        setContent {
            ProvideTvFocus {
                ProvidePlatformActions {
                    SabbirCloudApp(
                        pendingShare = pendingShare,
                        notificationTarget = notificationTarget.collectAsStateWithLifecycle().value,
                        onTargetHandled = ::clearNotificationTarget,
                        onSplashReady = { splashReady = true },
                        apkInstaller = { file ->
                            if (packageManager.canRequestPackageInstalls()) {
                                val uri = FileProvider.getUriForFile(
                                    this@MainActivity,
                                    "$packageName.fileprovider",
                                    file
                                )
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(
                                        uri,
                                        "application/vnd.android.package-archive"
                                    )
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                startActivity(intent)
                            } else {
                                startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                        Uri.parse("package:$packageName")
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
