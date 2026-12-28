package com.sabbirtop111.sabbircloud

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.sabbirtop111.sabbircloud.core.common.AppNotifications
import com.sabbirtop111.sabbircloud.core.common.SafeLog
import com.sabbirtop111.sabbircloud.core.logging.DebugLogController
import com.sabbirtop111.sabbircloud.core.logging.DebugLogRecorder
import com.sabbirtop111.sabbircloud.core.proxy.ProxyFailover
import com.sabbirtop111.sabbircloud.core.telegram.ForegroundReconnector
import com.sabbirtop111.sabbircloud.core.telegram.TelegramClient
import com.sabbirtop111.sabbircloud.core.telegram.TelegramConnectionState
import com.sabbirtop111.sabbircloud.core.publish.PublishScheduler
import com.sabbirtop111.sabbircloud.core.transfer.MaintenanceScheduler
import com.sabbirtop111.sabbircloud.core.transfer.MediaStoreWatcher
import com.sabbirtop111.sabbircloud.di.appModules
import com.sabbirtop111.sabbircloud.data.repository.FolderOwnershipRepair
import com.sabbirtop111.sabbircloud.domain.repository.FileRepository
import com.sabbirtop111.sabbircloud.domain.repository.SettingsRepository
import com.sabbirtop111.sabbircloud.domain.repository.TransferRepository
import com.sabbirtop111.sabbircloud.domain.repository.TrashRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin

/** Last uncaught crash, written before process death; shown once on next launch. */
internal const val LAST_CRASH_FILE = "last_crash.txt"

class SabbirCloudApplication : Application(), SingletonImageLoader.Factory {

    private val imageLoader: ImageLoader by inject()

    private val appNotifications: AppNotifications by inject()

    private val maintenanceScheduler: MaintenanceScheduler by inject()

    private val settingsRepository: SettingsRepository by inject()

    private val transferRepository: TransferRepository by inject()

    private val fileRepository: FileRepository by inject()

    private val folderOwnershipRepair: FolderOwnershipRepair by inject()

    private val trashRepository: TrashRepository by inject()

    private val mediaStoreWatcher: MediaStoreWatcher by inject()

    private val publishScheduler: PublishScheduler by inject()

    private val proxyFailover: ProxyFailover by inject()

    private val debugLogController: DebugLogController by inject()

    private val debugLogRecorder: DebugLogRecorder by inject()

    private val telegramClient: TelegramClient by inject()

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun newImageLoader(context: PlatformContext): ImageLoader = imageLoader

    override fun onCreate() {
        super.onCreate()
        SafeLog.verbose = BuildConfig.DEBUG

        // Installed before Koin starts so even an early startup failure is
        // captured to a file and can be shown on the next launch.
        installCrashLogging()

        runCatching {
            startKoin {
                androidContext(this@SabbirCloudApplication)
                workManagerFactory()
                modules(appModules)
            }
        }.onFailure { SafeLog.w(TAG, "Koin failed to start", it) }

        runCatching { appNotifications.createChannels() }
            .onFailure { SafeLog.w(TAG, "Notification channels failed", it) }
        runCatching { mediaStoreWatcher.start() }
            .onFailure { SafeLog.w(TAG, "Media watcher failed to start", it) }
        runCatching { proxyFailover.start(applicationScope) }
            .onFailure { SafeLog.w(TAG, "Proxy failover failed to start", it) }

        // The Telegram client is resolved lazily inside runCatching on every
        // callback: eagerly touching it here must never abort startup.
        runCatching {
            ForegroundReconnector(
                scope = applicationScope,
                connectionState = {
                    runCatching { telegramClient.connectionState.value }
                        .getOrDefault(TelegramConnectionState.CONNECTING)
                },
                reconnect = {
                    runCatching { telegramClient.reconnect() }
                        .onFailure { SafeLog.w(TAG, "Foreground reconnect failed", it) }
                }
            ).register(this)
        }.onFailure { SafeLog.w(TAG, "Foreground reconnector failed to start", it) }

        runCatching { debugLogController.start(applicationScope, alwaysVerbose = BuildConfig.DEBUG) }
            .onFailure { SafeLog.w(TAG, "Debug log failed to start", it) }

        applicationScope.launch {
            runCatching {
                settingsRepository.preferences
                    .map {
                        it.autoBackupEnabled && it.instantBackupEnabled && it.keepBackgroundWatch
                    }
                    .distinctUntilChanged()
                    .collect { maintenanceScheduler.setBackgroundWatch(it) }
            }.onFailure { SafeLog.w(TAG, "Background watch sync failed", it) }
        }

        applicationScope.launch {
            // Each recovery step is isolated: one failing must never crash every cold start.
            runCatching { transferRepository.recoverOrphanedTransfers() }
                .onFailure { SafeLog.w(TAG, "Transfer recovery failed", it) }
            runCatching { fileRepository.sweepImportOrphans() }
                .onFailure { SafeLog.w(TAG, "Import sweep failed", it) }
            // Let the first frame settle before heavier hygiene repairs (low-end phones).
            kotlinx.coroutines.delay(2_000L)
            runCatching { folderOwnershipRepair.runOnce() }
                .onFailure { SafeLog.w(TAG, "Folder ownership repair failed", it) }
            runCatching { folderOwnershipRepair.refileStrayFiles() }
                .onFailure { SafeLog.w(TAG, "Stray file refill failed", it) }
            runCatching { publishScheduler.kick() }
                .onFailure { SafeLog.w(TAG, "Publish kick failed", it) }
            runCatching { trashRepository.repairTrashTree() }
                .onFailure { SafeLog.w(TAG, "Trash repair failed", it) }

            runCatching {
                val prefs = settingsRepository.preferences.first()
                maintenanceScheduler.scheduleAll(
                    backupEnabled = prefs.autoBackupEnabled && prefs.backupIntervalHours > 0,
                    backupIntervalHours = prefs.backupIntervalHours,
                    wifiOnly = prefs.backupWifiOnly,
                    chargingOnly = prefs.backupChargingOnly,
                    instantBackup = prefs.instantBackupEnabled,
                    updateChecks = prefs.updateCheckEnabled
                )
            }.onFailure { SafeLog.w(TAG, "Maintenance scheduling failed", it) }
        }
    }

    /**
     * Records the stack trace of any uncaught crash into the debug log (Settings > Advanced >
     * Share debug log) before delegating to the default handler, so field crashes can be
     * diagnosed from the exported log instead of guessed at.
     */
    private fun installCrashLogging() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val report = buildString {
                    append("Crash report\n")
                    append("Time (epoch ms): ").append(System.currentTimeMillis()).append('\n')
                    append("Thread: ").append(thread.name).append('\n')
                    append("Error: ").append(throwable).append('\n')
                    append(throwable.stackTraceToString())
                }
                java.io.File(filesDir, LAST_CRASH_FILE).writeText(report)
            }
            runCatching {
                debugLogRecorder.write('E', TAG, "Uncaught on ${thread.name}", throwable)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    private companion object {
        const val TAG = "SabbirCloudApplication"
    }
}
