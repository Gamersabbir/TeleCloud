package com.sabbirtop111.sabbircloud.presentation.home.components

import androidx.compose.ui.graphics.SolidColor
import com.sabbirtop111.sabbircloud.resources.home_stat_failed
import com.sabbirtop111.sabbircloud.resources.home_stat_backed_up
import com.sabbirtop111.sabbircloud.resources.home_pending_label
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.domain.model.BackupHold
import com.sabbirtop111.sabbircloud.domain.model.BackupSessionStatus
import com.sabbirtop111.sabbircloud.presentation.common.AgeBucket
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.presentation.home.HomeUiState
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.app_backed_up
import com.sabbirtop111.sabbircloud.resources.backup_age_days
import com.sabbirtop111.sabbircloud.resources.backup_age_hours
import com.sabbirtop111.sabbircloud.resources.backup_age_minutes
import com.sabbirtop111.sabbircloud.resources.common_cancel
import com.sabbirtop111.sabbircloud.resources.common_pause
import com.sabbirtop111.sabbircloud.resources.common_resume
import com.sabbirtop111.sabbircloud.resources.common_retry
import com.sabbirtop111.sabbircloud.resources.home_back_up_pending
import com.sabbirtop111.sabbircloud.resources.home_backing_up
import com.sabbirtop111.sabbircloud.resources.home_backup_all_in_telegram
import com.sabbirtop111.sabbircloud.resources.home_backup_at
import com.sabbirtop111.sabbircloud.resources.home_backup_auto_off
import com.sabbirtop111.sabbircloud.resources.home_backup_just_now
import com.sabbirtop111.sabbircloud.resources.home_backup_never
import com.sabbirtop111.sabbircloud.resources.home_backup_nothing_to_back_up
import com.sabbirtop111.sabbircloud.resources.home_backup_paused
import com.sabbirtop111.sabbircloud.resources.home_backup_waiting_charger
import com.sabbirtop111.sabbircloud.resources.home_backup_waiting_wifi
import com.sabbirtop111.sabbircloud.resources.home_backup_waiting_quiet
import com.sabbirtop111.sabbircloud.resources.home_choose_folders
import com.sabbirtop111.sabbircloud.resources.home_failed_count
import com.sabbirtop111.sabbircloud.resources.home_not_backed_up_count
import com.sabbirtop111.sabbircloud.resources.home_scan_now
import com.sabbirtop111.sabbircloud.resources.home_scanning
import com.sabbirtop111.sabbircloud.resources.home_session_detail
import com.sabbirtop111.sabbircloud.resources.home_session_progress
import com.sabbirtop111.sabbircloud.resources.home_status_rebuilding
import com.sabbirtop111.sabbircloud.resources.home_transfers_done
import com.sabbirtop111.sabbircloud.resources.home_transfers_failed
import com.sabbirtop111.sabbircloud.resources.home_transfers_in_progress
import com.sabbirtop111.sabbircloud.resources.home_waiting_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BackupCard(
    state: HomeUiState,
    scanning: Boolean,
    onChooseFolders: () -> Unit,
    onScanNow: () -> Unit,
    onBackUpPending: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onOpenTransfers: () -> Unit,
    onRetryFailedTransfers: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        val idle = state.activeBackup == null && !state.rebuilding
        val transfersRunning = idle && state.transferProgress.count > 0
        val transfersFailedOnly = idle && !transfersRunning && state.failedTransferCount > 0

        val statusIcon = when {
            state.rebuilding -> Icons.Filled.CloudSync
            transfersRunning -> Icons.Filled.SwapVert
            transfersFailedOnly -> Icons.Outlined.ErrorOutline
            state.failedCount > 0 -> Icons.Outlined.ErrorOutline
            state.activeBackup?.status == BackupSessionStatus.PAUSED -> Icons.Filled.CloudSync
            state.activeBackup?.status == BackupSessionStatus.RUNNING -> Icons.Filled.CloudUpload
            state.pendingCount > 0 -> Icons.Filled.CloudUpload
            state.offline -> Icons.Filled.CloudOff
            else -> Icons.Filled.CloudDone
        }

        val alert = transfersFailedOnly || (idle && state.failedCount > 0)
        val accent = if (alert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        val surface = MaterialTheme.colorScheme.surfaceContainer
        val tint = MaterialTheme.colorScheme.primary

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = if (alert) {
                            listOf(Color(0xFF7F1D1D), Color(0xFF450A0A))
                        } else {
                            listOf(Color(0xFF1E293B), Color(0xFF1D4ED8))
                        },
                        start = androidx.compose.ui.geometry.Offset.Zero,
                        end = androidx.compose.ui.geometry.Offset.Infinite
                    )
                )
                .then(
                    if (transfersRunning) {
                        Modifier.clickable(role = Role.Button, onClick = onOpenTransfers)
                    } else {
                        Modifier
                    }
                )
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val chipBrush: Brush = SolidColor(Color.White.copy(alpha = if (alert) 0.14f else 0.20f))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(chipBrush)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = if (alert) Color(0xFFFCA5A5) else Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = when {
                            state.activeBackup?.status == BackupSessionStatus.RUNNING ->
                                stringResource(
                                    when (state.backupHold) {
                                        BackupHold.CHARGER -> Res.string.home_backup_waiting_charger
                                        BackupHold.WIFI -> Res.string.home_backup_waiting_wifi
                                        BackupHold.QUIET_HOURS -> Res.string.home_backup_waiting_quiet
                                        null -> Res.string.home_backing_up
                                    }
                                )

                            state.activeBackup?.status == BackupSessionStatus.PAUSED ->
                                stringResource(Res.string.home_backup_paused)

                            state.rebuilding -> stringResource(Res.string.home_status_rebuilding)
                            transfersRunning -> pluralStringResource(
                                Res.plurals.home_transfers_in_progress,
                                state.transferProgress.count,
                                state.transferProgress.count
                            )

                            transfersFailedOnly -> pluralStringResource(
                                Res.plurals.home_transfers_failed,
                                state.failedTransferCount,
                                state.failedTransferCount
                            )

                            state.totalFiles == 0 ->
                                stringResource(Res.string.home_backup_nothing_to_back_up)

                            state.failedCount > 0 ->
                                stringResource(Res.string.home_failed_count, state.failedCount)

                            state.pendingCount > 0 ->
                                stringResource(Res.string.home_waiting_count, state.pendingCount)

                            state.notBackedUpCount > 0 -> stringResource(
                                Res.string.home_not_backed_up_count,
                                state.notBackedUpCount
                            )

                            else -> stringResource(Res.string.app_backed_up)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )

                    val session = state.activeBackup

                    Text(
                        text = when {
                            session != null -> stringResource(
                                Res.string.home_session_detail,
                                pluralStringResource(
                                    Res.plurals.home_session_progress,
                                    session.totalFiles,
                                    session.completedFiles,
                                    session.totalFiles
                                ),
                                Formatters.bytes(session.transferredBytes),
                                Formatters.bytes(session.totalBytes)
                            )

                            transfersRunning -> stringResource(
                                Res.string.home_transfers_done,
                                Formatters.percent(state.transferProgress.fraction),
                                Formatters.bytes(state.transferProgress.doneBytes),
                                Formatters.bytes(state.transferProgress.totalBytes)
                            )

                            else -> backupFreshnessLabel(
                                autoBackupEnabled = state.autoBackupEnabled,
                                lastBackupAt = state.lastBackupAt,
                                totalFiles = state.totalFiles,
                                backedUpCount = state.backedUpCount
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (alert) Color(0xFFFECACA) else Color.White.copy(alpha = 0.78f)
                    )
                }
            }

            if (state.totalFiles > 0) {
                Spacer(Modifier.height(16.dp))
                BackupStatsRow(state = state)
            }

            HeroTransfers(
                progress = state.transferProgress,
                showProgress = transfersRunning,
                dark = true,
                failedCount = if (idle && !transfersFailedOnly) state.failedTransferCount else 0,
                onOpenTransfers = onOpenTransfers,
                onRetryFailed = onRetryFailedTransfers
            )

            var lastSession by remember { mutableStateOf(state.activeBackup) }
            state.activeBackup?.let { lastSession = it }

            AnimatedVisibility(
                visible = state.activeBackup != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                lastSession?.let { session ->
                    Column {
                        Spacer(Modifier.height(16.dp))
                        LinearWavyProgressIndicator(
                            progress = { session.progress },
                            amplitude = {
                                if (session.status == BackupSessionStatus.RUNNING) 1f else 0f
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        HeroTransfers(
                            progress = state.transferProgress,
                            showProgress = false,
                            dark = true,
                            failedCount = state.failedTransferCount,
                            onOpenTransfers = onOpenTransfers,
                            onRetryFailed = onRetryFailedTransfers
                        )

                        Spacer(Modifier.height(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (session.status == BackupSessionStatus.PAUSED) {
                                Button(
                                    onClick = { onResume(session.id) },
                                    shapes = ButtonDefaults.shapes(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF1E293B)
                                    )
                                ) { Text(stringResource(Res.string.common_resume)) }
                            } else {
                                Button(
                                    onClick = { onPause(session.id) },
                                    shapes = ButtonDefaults.shapes(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF1E293B)
                                    )
                                ) { Text(stringResource(Res.string.common_pause)) }
                            }

                            OutlinedButton(
                                onClick = { onCancel(session.id) },
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White
                                ),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f))
                            ) { Text(stringResource(Res.string.common_cancel)) }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = state.rebuilding && state.activeBackup == null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            AnimatedVisibility(
                visible = state.activeBackup == null && !transfersRunning,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(Modifier.height(16.dp))
                    val foldersSelected = state.backupFoldersSelected
                    val pending = state.localOnlyCount

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = when {
                                pending > 0 -> onBackUpPending
                                foldersSelected -> onScanNow
                                else -> onChooseFolders
                            },
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF1E293B)
                            ),
                            enabled = !scanning
                        ) {
                            Text(
                                when {
                                    scanning -> stringResource(Res.string.home_scanning)
                                    pending > 0 -> pluralStringResource(
                                        Res.plurals.home_back_up_pending,
                                        pending,
                                        pending
                                    )

                                    foldersSelected -> stringResource(Res.string.home_scan_now)
                                    else -> stringResource(Res.string.home_choose_folders)
                                }
                            )
                        }

                        if (transfersFailedOnly) {
                            OutlinedButton(
                                onClick = onRetryFailedTransfers,
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White
                                ),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f))
                            ) { Text(stringResource(Res.string.common_retry)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun backupFreshnessLabel(
    autoBackupEnabled: Boolean,
    lastBackupAt: Long?,
    totalFiles: Int,
    backedUpCount: Int
): String = when {
    !autoBackupEnabled -> stringResource(Res.string.home_backup_auto_off)
    /* Files indexed from an existing channel are already safe even though this
       device never ran a session, so claiming "no backup yet" would be wrong. */
    lastBackupAt == null && totalFiles > 0 && backedUpCount >= totalFiles ->
        stringResource(Res.string.home_backup_all_in_telegram)

    lastBackupAt == null -> stringResource(Res.string.home_backup_never)
    else -> when (val age = Formatters.relativeAge(lastBackupAt)) {
        AgeBucket.JustNow -> stringResource(Res.string.home_backup_just_now)
        is AgeBucket.Minutes -> stringResource(
            Res.string.home_backup_at,
            pluralStringResource(Res.plurals.backup_age_minutes, age.value, age.value)
        )

        is AgeBucket.Hours -> stringResource(
            Res.string.home_backup_at,
            pluralStringResource(Res.plurals.backup_age_hours, age.value, age.value)
        )

        is AgeBucket.Days -> stringResource(
            Res.string.home_backup_at,
            pluralStringResource(Res.plurals.backup_age_days, age.value, age.value)
        )

        is AgeBucket.Longer -> stringResource(
            Res.string.home_backup_at,
            Formatters.date(age.epochMillis)
        )
    }
}

@Composable
private fun BackupStatsRow(state: HomeUiState) {
    val scheme = MaterialTheme.colorScheme
    val fraction =
        if (state.totalFiles > 0) state.backedUpCount.toFloat() / state.totalFiles else 0f

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BackupStatBox(
                modifier = Modifier.weight(1f),
                value = state.backedUpCount.toString(),
                label = stringResource(Res.string.home_stat_backed_up),
                tint = Color(0xFF34D399)
            )
            BackupStatBox(
                modifier = Modifier.weight(1f),
                value = state.pendingCount.toString(),
                label = stringResource(Res.string.home_pending_label),
                tint = Color(0xFFFBBF24)
            )
            BackupStatBox(
                modifier = Modifier.weight(1f),
                value = state.failedCount.toString(),
                label = stringResource(Res.string.home_stat_failed),
                tint = Color(0xFFFCA5A5)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(MaterialTheme.shapes.large)
                        .background(
                            Brush.horizontalGradient(
                                listOf(scheme.primary, scheme.tertiary)
                            )
                        )
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = Formatters.percent(fraction),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF34D399)
            )
        }
    }
}

@Composable
private fun BackupStatBox(
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(Color.White.copy(alpha = 0.10f))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = tint,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
