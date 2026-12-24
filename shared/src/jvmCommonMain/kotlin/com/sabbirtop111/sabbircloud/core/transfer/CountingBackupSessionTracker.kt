package com.sabbirtop111.sabbircloud.core.transfer

import com.sabbirtop111.sabbircloud.data.local.dao.BackupDao
import com.sabbirtop111.sabbircloud.data.local.dao.TransferDao
import com.sabbirtop111.sabbircloud.data.local.entity.BackupSessionEntity
import com.sabbirtop111.sabbircloud.domain.model.BackupSessionStatus

/** Counts live rows instead of incrementing, so canceled transfers keep the session honest. */
open class CountingBackupSessionTracker(
    private val transferDao: TransferDao,
    private val backupDao: BackupDao
) : BackupSessionTracker {

    override suspend fun refreshActive() {
        backupDao.activeSessions().forEach { refresh(it.id) }
    }

    override suspend fun refresh(sessionId: String?) {
        val id = sessionId ?: return
        val session = backupDao.sessionById(id) ?: return
        if (session.status == BackupSessionStatus.CANCELLED) return

        val counts = countSession(transferDao.bySession(id))
        val wasRunning = session.status != BackupSessionStatus.COMPLETED

        backupDao.updateSession(
            session.copy(
                totalFiles = counts.totalFiles,
                completedFiles = counts.completedFiles,
                failedFiles = counts.failedFiles,
                totalBytes = counts.totalBytes,
                transferredBytes = counts.transferredBytes,
                status = when {
                    counts.settled && counts.totalFiles == 0 -> BackupSessionStatus.CANCELLED
                    counts.settled -> BackupSessionStatus.COMPLETED
                    counts.allPaused -> BackupSessionStatus.PAUSED
                    else -> BackupSessionStatus.RUNNING
                },
                completedAt = if (counts.settled) {
                    System.currentTimeMillis()
                } else {
                    session.completedAt
                }
            )
        )

        if (counts.settled && wasRunning && counts.totalFiles > 0) {
            onSessionSettled(session, counts)
        }
    }

    protected open suspend fun onSessionSettled(session: BackupSessionEntity, counts: BackupSessionCounts) {
    }
}
