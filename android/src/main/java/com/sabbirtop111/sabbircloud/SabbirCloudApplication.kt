package com.sabbirtop111.sabbircloud

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.sabbirtop111.sabbircloud.core.common.AppNotifications
import com.sabbirtop111.sabbircloud.core.common.SafeLog
import com.sabbirtop111.sabbircloud.core.logging.DebugLogController
import com.sabbirtop111.sabbircloud.core.proxy.ProxyFailover
import com.sabbirtop111.sabbircloud.core.telegram.ForegroundReconnector
import com.sabbirtop111.sabbircloud.core.telegram.TelegramClient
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin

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

    private val telegramClient: TelegramClient by inject()

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun newImageLoader(context: PlatformContext): ImageLoader = imageLoader

    override fun onCreate() {
        super.onCreate()
        SafeLog.verbose = BuildConfig.DEBUG

        startKoin {
            androidContext(this@SabbirCloudApplication)
            workManagerFactory()
            modules(appModules)
        }

        appNotifications.createChannels()
        mediaStoreWatcher.start()
        proxyFailover.start(applicationScope)

        ForegroundReconnector(
            scope = applicationScope,
            connectionState = { telegramClient.connectionState.value },
            reconnect = telegramClient::reconnect
        ).register(this)

        debugLogController.start(applicationScope, alwaysVerbose = BuildConfig.DEBUG)

        applicationScope.launch {
            transferRepository.recoverOrphanedTransfers()
            fileRepository.sweepImportOrphans()
            folderOwnershipRepair.runOnce()
            folderOwnershipRepair.refileStrayFiles()
            publishScheduler.kick()
            trashRepository.repairTrashTree()

            val prefs = settingsRepository.preferences.first()
            maintenanceScheduler.scheduleAll(
                backupEnabled = prefs.autoBackupEnabled && prefs.backupIntervalHours > 0,
                backupIntervalHours = prefs.backupIntervalHours,
                wifiOnly = prefs.backupWifiOnly,
                chargingOnly = prefs.backupChargingOnly,
                instantBackup = prefs.instantBackupEnabled,
                updateChecks = prefs.updateCheckEnabled
            )
        }
    }
}
