package com.sabbirtop111.sabbircloud.desktop.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.sabbirtop111.sabbircloud.core.crypto.CredentialCipher
import com.sabbirtop111.sabbircloud.core.crypto.FileWrappedKeyRepository
import com.sabbirtop111.sabbircloud.core.crypto.KeyBackupCodec
import com.sabbirtop111.sabbircloud.core.crypto.PassphraseKdf
import com.sabbirtop111.sabbircloud.core.crypto.SecureFileDeleter
import com.sabbirtop111.sabbircloud.core.crypto.StreamCrypto
import com.sabbirtop111.sabbircloud.core.crypto.TdlibDatabaseKeyProviderImpl
import com.sabbirtop111.sabbircloud.core.crypto.WrappedKeyRepository
import com.sabbirtop111.sabbircloud.core.dispatchers.DefaultDispatcherProvider
import com.sabbirtop111.sabbircloud.core.dispatchers.DispatcherProvider
import com.sabbirtop111.sabbircloud.core.files.AppStoragePaths
import com.sabbirtop111.sabbircloud.core.files.DownloadWriter
import com.sabbirtop111.sabbircloud.core.files.FileImporter
import com.sabbirtop111.sabbircloud.core.files.LocalCopyDeleter
import com.sabbirtop111.sabbircloud.core.files.PendingShare
import com.sabbirtop111.sabbircloud.core.files.SpaceCleanupScheduler
import com.sabbirtop111.sabbircloud.core.files.sharedFilesModule
import com.sabbirtop111.sabbircloud.core.logging.debugLogModule
import com.sabbirtop111.sabbircloud.core.media.ChannelPhotoPreparer
import com.sabbirtop111.sabbircloud.core.media.MediaMetadataExtractor
import com.sabbirtop111.sabbircloud.core.media.ThumbnailMemoryCache
import com.sabbirtop111.sabbircloud.core.media.ThumbnailStore
import com.sabbirtop111.sabbircloud.core.network.NetworkMonitor
import com.sabbirtop111.sabbircloud.core.permissions.PermissionChecker
import com.sabbirtop111.sabbircloud.core.power.PowerMonitor
import com.sabbirtop111.sabbircloud.core.proxy.ProxyProbe
import com.sabbirtop111.sabbircloud.core.publish.PublishOutboxDrainer
import com.sabbirtop111.sabbircloud.core.publish.PublishScheduler
import com.sabbirtop111.sabbircloud.core.security.AppLockManager
import com.sabbirtop111.sabbircloud.core.security.vault.FileVaultStateStore
import com.sabbirtop111.sabbircloud.core.security.vault.VaultKeyring
import com.sabbirtop111.sabbircloud.core.security.vault.VaultPinGate
import com.sabbirtop111.sabbircloud.core.security.vault.VaultDecoyService
import com.sabbirtop111.sabbircloud.core.security.vault.VaultFileService
import com.sabbirtop111.sabbircloud.core.security.vault.VaultRecoveryService
import com.sabbirtop111.sabbircloud.core.security.vault.VaultStateStore
import com.sabbirtop111.sabbircloud.core.telegram.DesktopTelegramClient
import com.sabbirtop111.sabbircloud.core.telegram.TdlibDatabaseKeyProvider
import com.sabbirtop111.sabbircloud.core.telegram.TelegramClient
import com.sabbirtop111.sabbircloud.core.telegram.TelegramPacer
import com.sabbirtop111.sabbircloud.core.transfer.BackupIssueNotifier
import com.sabbirtop111.sabbircloud.core.transfer.BackupResumeScheduler
import com.sabbirtop111.sabbircloud.core.transfer.BackupSessionTracker
import com.sabbirtop111.sabbircloud.core.transfer.CountingBackupSessionTracker
import com.sabbirtop111.sabbircloud.core.transfer.DamagedUploadNotifier
import com.sabbirtop111.sabbircloud.core.transfer.MaintenanceScheduler
import com.sabbirtop111.sabbircloud.core.transfer.TransferErrorMessages
import com.sabbirtop111.sabbircloud.core.transfer.TransferScheduler
import com.sabbirtop111.sabbircloud.core.transfer.transferEngineModule
import com.sabbirtop111.sabbircloud.core.update.UpdateChecker
import com.sabbirtop111.sabbircloud.core.update.UpdateNotices
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_10_11
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_11_12
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_12_13
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_13_14
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_14_15
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_15_16
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_16_17
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_17_18
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_18_19
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_19_20
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_20_21
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_21_22
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_22_23
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_23_24
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_24_25
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_25_26
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_26_27
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_27_28
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_28_29
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_1_2
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_29_30
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_30_31
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_31_32
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_32_33
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_2_3
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_3_4
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_4_5
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_5_6
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_6_7
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_7_8
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_8_9
import com.sabbirtop111.sabbircloud.data.local.database.MIGRATION_9_10
import com.sabbirtop111.sabbircloud.data.local.database.SabbirCloudDatabase
import com.sabbirtop111.sabbircloud.data.local.database.daosModule
import com.sabbirtop111.sabbircloud.data.repository.LocalDataWiper
import com.sabbirtop111.sabbircloud.data.repository.repositoryModule
import com.sabbirtop111.sabbircloud.desktop.BuildInfo
import com.sabbirtop111.sabbircloud.desktop.DesktopPlatformCapabilities
import com.sabbirtop111.sabbircloud.desktop.power.DesktopPowerSaveMonitor
import com.sabbirtop111.sabbircloud.desktop.crypto.DpapiCredentialCipher
import com.sabbirtop111.sabbircloud.desktop.crypto.LocalKeyCredentialCipher
import com.sabbirtop111.sabbircloud.desktop.data.DesktopLocalDataWiper
import com.sabbirtop111.sabbircloud.desktop.files.DesktopDownloadWriter
import com.sabbirtop111.sabbircloud.desktop.files.DesktopFileImporter
import com.sabbirtop111.sabbircloud.desktop.files.DesktopLocalCopyDeleter
import com.sabbirtop111.sabbircloud.desktop.files.DesktopPendingShare
import com.sabbirtop111.sabbircloud.desktop.files.DesktopSpaceCleanupScheduler
import com.sabbirtop111.sabbircloud.desktop.files.DesktopStandardFolderPaths
import com.sabbirtop111.sabbircloud.desktop.files.DesktopStoragePaths
import com.sabbirtop111.sabbircloud.desktop.media.DesktopChannelPhotoPreparer
import com.sabbirtop111.sabbircloud.desktop.media.DesktopMediaMetadataExtractor
import com.sabbirtop111.sabbircloud.desktop.media.DesktopThumbnailStore
import com.sabbirtop111.sabbircloud.desktop.media.ExternalMediaPlayer
import com.sabbirtop111.sabbircloud.desktop.media.MediaStreamServer
import com.sabbirtop111.sabbircloud.desktop.media.NoopThumbnailMemoryCache
import com.sabbirtop111.sabbircloud.desktop.network.DesktopNetworkMonitor
import com.sabbirtop111.sabbircloud.desktop.permissions.DesktopPermissionChecker
import com.sabbirtop111.sabbircloud.desktop.power.DesktopPowerMonitor
import com.sabbirtop111.sabbircloud.desktop.publish.DesktopPublishScheduler
import com.sabbirtop111.sabbircloud.desktop.startup.DesktopAutoStart
import com.sabbirtop111.sabbircloud.desktop.transfer.DesktopBackupIssueNotifier
import com.sabbirtop111.sabbircloud.desktop.transfer.DesktopBackupResumeScheduler
import com.sabbirtop111.sabbircloud.desktop.transfer.DesktopDamagedUploadNotifier
import com.sabbirtop111.sabbircloud.desktop.transfer.DesktopFolderWatcher
import com.sabbirtop111.sabbircloud.desktop.transfer.DesktopMaintenanceScheduler
import com.sabbirtop111.sabbircloud.desktop.transfer.DesktopTransferErrorMessages
import com.sabbirtop111.sabbircloud.desktop.transfer.DesktopTransferScheduler
import com.sabbirtop111.sabbircloud.desktop.tray.DesktopBackgroundPolicy
import com.sabbirtop111.sabbircloud.domain.usecase.useCaseModule
import com.sabbirtop111.sabbircloud.presentation.di.sharedUiModule
import com.sabbirtop111.sabbircloud.presentation.platform.PlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.platform.PowerSaveMonitor
import com.sabbirtop111.sabbircloud.presentation.platform.StandardFolderPaths
import java.io.File
import kotlinx.coroutines.Dispatchers
import okio.Path.Companion.toOkioPath
import org.koin.core.module.dsl.singleOf
import com.sabbirtop111.sabbircloud.core.media.PhotoTextRecognizer
import com.sabbirtop111.sabbircloud.core.media.NoOpPhotoTextRecognizer
import org.koin.dsl.bind
import org.koin.dsl.module

val desktopModule = module {
    includes(
        daosModule,
        repositoryModule,
        useCaseModule,
        sharedFilesModule,
        debugLogModule,
        transferEngineModule,
        sharedUiModule
    )

    singleOf(::DesktopStoragePaths) bind AppStoragePaths::class
    single<PhotoTextRecognizer> { NoOpPhotoTextRecognizer }

    single<CredentialCipher> {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        if (os.contains("win")) DpapiCredentialCipher() else LocalKeyCredentialCipher(get())
    }

    singleOf(::FileWrappedKeyRepository) bind WrappedKeyRepository::class
    singleOf(::TdlibDatabaseKeyProviderImpl) bind TdlibDatabaseKeyProvider::class
    singleOf(::DefaultDispatcherProvider) bind DispatcherProvider::class
    singleOf(::StreamCrypto)
    single<com.sabbirtop111.sabbircloud.presentation.platform.InstalledAppsLoader> {
        com.sabbirtop111.sabbircloud.desktop.ui.DesktopInstalledApps
    }
    singleOf(::SecureFileDeleter)
    singleOf(::PassphraseKdf)
    singleOf(::KeyBackupCodec)
    singleOf(::TelegramPacer)
    singleOf(::ProxyProbe)
    singleOf(::AppLockManager)
    singleOf(::FileVaultStateStore) bind VaultStateStore::class
    single { VaultKeyring(get(), get(), get()) }
    single { VaultPinGate(get(), get()) }
    singleOf(::VaultRecoveryService)
    singleOf(::VaultFileService)
    singleOf(::VaultDecoyService)
    single { UpdateChecker(BuildInfo.VERSION) }
    singleOf(::UpdateNotices)
    singleOf(::DesktopPermissionChecker) bind PermissionChecker::class
    singleOf(::DesktopStandardFolderPaths) bind StandardFolderPaths::class
    singleOf(::DesktopPlatformCapabilities) bind PlatformCapabilities::class
    singleOf(::DesktopPowerSaveMonitor) bind PowerSaveMonitor::class
    singleOf(::PublishOutboxDrainer)
    singleOf(::DesktopNetworkMonitor) bind NetworkMonitor::class
    singleOf(::DesktopPowerMonitor) bind PowerMonitor::class
    singleOf(::DesktopTransferErrorMessages) bind TransferErrorMessages::class
    singleOf(::DesktopBackupIssueNotifier) bind BackupIssueNotifier::class
    singleOf(::DesktopDamagedUploadNotifier) bind DamagedUploadNotifier::class
    singleOf(::DesktopDownloadWriter) bind DownloadWriter::class
    single { MediaStreamServer() }
    singleOf(::ExternalMediaPlayer)
    singleOf(::DesktopFileImporter) bind FileImporter::class
    singleOf(::DesktopPendingShare) bind PendingShare::class
    singleOf(::DesktopLocalCopyDeleter) bind LocalCopyDeleter::class
    singleOf(::DesktopSpaceCleanupScheduler) bind SpaceCleanupScheduler::class
    singleOf(::DesktopMediaMetadataExtractor) bind MediaMetadataExtractor::class
    singleOf(::DesktopThumbnailStore) bind ThumbnailStore::class
    singleOf(::DesktopChannelPhotoPreparer) bind ChannelPhotoPreparer::class
    singleOf(::NoopThumbnailMemoryCache) bind ThumbnailMemoryCache::class
    singleOf(::CountingBackupSessionTracker) bind BackupSessionTracker::class
    singleOf(::DesktopTransferScheduler) bind TransferScheduler::class
    singleOf(::DesktopBackupResumeScheduler) bind BackupResumeScheduler::class
    singleOf(::DesktopMaintenanceScheduler) bind MaintenanceScheduler::class
    singleOf(::DesktopFolderWatcher)
    singleOf(::DesktopAutoStart)
    singleOf(::DesktopBackgroundPolicy)
    singleOf(::DesktopLocalDataWiper) bind LocalDataWiper::class
    singleOf(::DesktopPublishScheduler) bind PublishScheduler::class

    single<TelegramClient> {
        DesktopTelegramClient(get(), get(), get(), BuildInfo.VERSION)
    }

    single<DataStore<Preferences>> {
        val storagePaths = get<AppStoragePaths>()
        PreferenceDataStoreFactory.createWithPath {
            File(File(storagePaths.filesDir, "datastore"), "settings.preferences_pb")
                .apply { parentFile?.mkdirs() }
                .toOkioPath()
        }
    }

    single<SabbirCloudDatabase> {
        val storagePaths = get<AppStoragePaths>()
        Room.databaseBuilder<SabbirCloudDatabase>(
            name = File(storagePaths.filesDir, "sabbircloud.db").absolutePath
        )
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13,
                MIGRATION_13_14,
                MIGRATION_14_15,
                MIGRATION_15_16,
                MIGRATION_16_17,
                MIGRATION_17_18,
                MIGRATION_18_19,
                MIGRATION_19_20,
                MIGRATION_20_21,
                MIGRATION_21_22,
                MIGRATION_22_23,
                MIGRATION_23_24,
                MIGRATION_24_25,
                MIGRATION_25_26,
                MIGRATION_26_27,
                MIGRATION_27_28,
                MIGRATION_28_29,
                MIGRATION_29_30,
                MIGRATION_30_31,
                MIGRATION_31_32,
                MIGRATION_32_33
            )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }
}
