package com.sabbirtop111.sabbircloud.core.transfer

import com.sabbirtop111.sabbircloud.domain.repository.BackupRepository
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val transferModule = module {
    single<TransferErrorMessages> { ResourceTransferErrorMessages(androidContext()) }
    single<DamagedUploadNotifier> {
        AndroidDamagedUploadNotifier(androidContext(), get(), get(), get())
    }
    singleOf(::DriveLabels)
    single<BackupIssueNotifier> {
        AndroidBackupIssueNotifier(androidContext(), get(), get(), get())
    }
    singleOf(::NotifyingBackupSessionTracker) bind BackupSessionTracker::class
    singleOf(::WorkMaintenanceScheduler) bind MaintenanceScheduler::class
    singleOf(::MediaTriggerScheduler)
    singleOf(::WorkTransferScheduler) bind TransferScheduler::class
    singleOf(::WorkBackupResumeScheduler) bind BackupResumeScheduler::class
    single { MediaStoreWatcher(androidContext(), get(), lazy { get<BackupRepository>() }) }
    workerOf(::BackupResumeWorker)
    workerOf(::CacheCleanupWorker)
    workerOf(::MediaSweepWorker)
    workerOf(::MediaWatchWorker)
    workerOf(::WatchRestartWorker)
    workerOf(::ScheduledBackupWorker)
    workerOf(::TransferQueueWorker)
    workerOf(::TrashCleanupWorker)
}
