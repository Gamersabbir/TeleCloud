package com.sabbirtop111.sabbircloud.presentation.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sabbirtop111.sabbircloud.presentation.components.IconTooltip
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassScaffold
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarItem
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarTitle
import com.sabbirtop111.sabbircloud.presentation.components.liftedTopAppBarColors
import com.sabbirtop111.sabbircloud.presentation.components.rememberToolbarLift
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.common_back
import com.sabbirtop111.sabbircloud.resources.common_cancel
import com.sabbirtop111.sabbircloud.core.security.vault.VaultEntry
import com.sabbirtop111.sabbircloud.presentation.platform.LocalFilePicker
import com.sabbirtop111.sabbircloud.presentation.platform.LocalFileSharer
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaPhoto
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaVideo
import com.sabbirtop111.sabbircloud.presentation.platform.LocalVaultBiometric
import com.sabbirtop111.sabbircloud.presentation.platform.PickResult
import java.io.File
import com.sabbirtop111.sabbircloud.resources.home_bento_vault_title
import com.sabbirtop111.sabbircloud.resources.vault_back_to_setup
import com.sabbirtop111.sabbircloud.resources.vault_confirm_subtitle
import com.sabbirtop111.sabbircloud.resources.vault_confirm_title
import com.sabbirtop111.sabbircloud.resources.vault_continue
import com.sabbirtop111.sabbircloud.resources.vault_empty_subtitle
import com.sabbirtop111.sabbircloud.resources.vault_add_confirm
import com.sabbirtop111.sabbircloud.resources.vault_decoy_confirm_hint
import com.sabbirtop111.sabbircloud.resources.vault_decoy_pin_hint
import com.sabbirtop111.sabbircloud.resources.vault_decoy_remove_action
import com.sabbirtop111.sabbircloud.resources.vault_decoy_remove_message
import com.sabbirtop111.sabbircloud.resources.vault_decoy_remove_title
import com.sabbirtop111.sabbircloud.resources.vault_decoy_same_error
import com.sabbirtop111.sabbircloud.resources.vault_decoy_setup_action
import com.sabbirtop111.sabbircloud.resources.vault_decoy_setup_title
import com.sabbirtop111.sabbircloud.resources.vault_decoy_setup_warning
import com.sabbirtop111.sabbircloud.resources.vault_add_file
import com.sabbirtop111.sabbircloud.resources.vault_add_title
import com.sabbirtop111.sabbircloud.resources.vault_copy_phrase
import com.sabbirtop111.sabbircloud.resources.vault_delete_action
import com.sabbirtop111.sabbircloud.resources.vault_delete_confirm_message
import com.sabbirtop111.sabbircloud.resources.vault_delete_confirm_title
import com.sabbirtop111.sabbircloud.resources.vault_delete_original
import com.sabbirtop111.sabbircloud.resources.vault_empty_title
import com.sabbirtop111.sabbircloud.resources.vault_export_action
import com.sabbirtop111.sabbircloud.resources.vault_file_error
import com.sabbirtop111.sabbircloud.resources.vault_file_name_hint
import com.sabbirtop111.sabbircloud.resources.vault_files_title
import com.sabbirtop111.sabbircloud.resources.vault_open_unsupported
import com.sabbirtop111.sabbircloud.resources.vault_rename_action
import com.sabbirtop111.sabbircloud.resources.vault_forgot_pin
import com.sabbirtop111.sabbircloud.resources.vault_error_corrupt
import com.sabbirtop111.sabbircloud.resources.vault_error_unavailable
import com.sabbirtop111.sabbircloud.resources.vault_lock_action
import com.sabbirtop111.sabbircloud.resources.vault_pin_mismatch
import com.sabbirtop111.sabbircloud.resources.vault_pin_short
import com.sabbirtop111.sabbircloud.resources.vault_biometric_enable
import com.sabbirtop111.sabbircloud.resources.vault_biometric_prompt_subtitle
import com.sabbirtop111.sabbircloud.resources.vault_biometric_prompt_title
import com.sabbirtop111.sabbircloud.resources.vault_biometric_use
import com.sabbirtop111.sabbircloud.resources.vault_pin_wrong
import com.sabbirtop111.sabbircloud.resources.vault_recovery_create_action
import com.sabbirtop111.sabbircloud.resources.vault_recovery_saved
import com.sabbirtop111.sabbircloud.resources.vault_recovery_secured
import com.sabbirtop111.sabbircloud.resources.vault_recovery_subtitle
import com.sabbirtop111.sabbircloud.resources.vault_recovery_title
import com.sabbirtop111.sabbircloud.resources.vault_recovery_warning
import com.sabbirtop111.sabbircloud.resources.vault_restore_action
import com.sabbirtop111.sabbircloud.resources.vault_restore_hint
import com.sabbirtop111.sabbircloud.resources.vault_restore_invalid
import com.sabbirtop111.sabbircloud.resources.vault_restore_not_found
import com.sabbirtop111.sabbircloud.resources.vault_restore_subtitle
import com.sabbirtop111.sabbircloud.resources.vault_restore_title
import com.sabbirtop111.sabbircloud.resources.vault_setup_subtitle
import com.sabbirtop111.sabbircloud.resources.vault_setup_title
import com.sabbirtop111.sabbircloud.resources.vault_try_again_in
import com.sabbirtop111.sabbircloud.resources.vault_unlock_action
import com.sabbirtop111.sabbircloud.resources.vault_unlock_subtitle
import com.sabbirtop111.sabbircloud.resources.vault_unlock_title
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    onBack: () -> Unit,
    viewModel: VaultViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val biometric = LocalVaultBiometric.current
    val filePicker = LocalFilePicker.current
    val fileSharer = LocalFileSharer.current
    val bioPromptTitle = stringResource(Res.string.vault_biometric_prompt_title)
    val bioPromptSubtitle = stringResource(Res.string.vault_biometric_prompt_subtitle)
    val lifted by rememberToolbarLift(rememberScrollState())

    DisposableEffect(viewModel) {
        viewModel.setScreenVisible(true)
        onDispose {
            viewModel.setScreenVisible(false)
            viewModel.lock()
        }
    }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                Lifecycle.Event.ON_START -> viewModel.refreshLockState()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.lockedRemainingMs > 0L) {
        if (state.lockedRemainingMs > 0L) {
            while (viewModel.uiState.value.lockedRemainingMs > 0L) {
                delay(200L)
                viewModel.tickCountdown(200L)
            }
        }
    }

    GlassScaffold(
        snackbarHost = {},
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle {
                        Text(stringResource(Res.string.home_bento_vault_title))
                    }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconTooltip(label = stringResource(Res.string.common_back)) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(Res.string.common_back)
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            when {
                state.loading -> CircularProgressIndicator()
                state.mode == VaultMode.UNLOCKED -> VaultUnlockedContent(
                    state = state,
                    biometricSupported = biometric.isSupported,
                    onLock = viewModel::lock,
                    onStartRecovery = viewModel::startRecoverySetup,
                    onConfirmRecovery = viewModel::confirmRecoverySaved,
                    onCancelRecovery = viewModel::cancelRecoverySetup,
                    onEnrollBiometric = {
                        viewModel.enrollBiometric(biometric, bioPromptTitle, bioPromptSubtitle)
                    },
                    onAddClick = {
                        viewModel.beginExternalFlow()
                        filePicker.pick { result ->
                            viewModel.endExternalFlow()
                            when (result) {
                                is PickResult.Picked -> viewModel.prepareAdd(result.path)
                                PickResult.Unreadable -> viewModel.onPickUnreadable()
                                PickResult.Canceled -> Unit
                            }
                        }
                    },
                    onPendingAddNameChange = viewModel::onPendingAddNameChange,
                    onDeleteOriginalChange = viewModel::onDeleteOriginalCheckedChange,
                    onConfirmAdd = viewModel::confirmAdd,
                    onCancelAdd = viewModel::cancelAdd,
                    onOpenEntry = viewModel::openEntry,
                    onExportEntry = { entry ->
                        viewModel.exportEntry(entry) { path, mime ->
                            fileSharer.share(listOf(path), mime, entry.fileName)
                        }
                    },
                    onStartRename = viewModel::startRename,
                    onRenameInputChange = viewModel::onRenameInputChange,
                    onConfirmRename = viewModel::confirmRename,
                    onCancelRename = viewModel::cancelRename,
                    onRequestDelete = viewModel::requestDelete,
                    onConfirmDelete = viewModel::confirmDelete,
                    onCancelDelete = viewModel::cancelDelete,
                    onClosePreview = viewModel::closePreview,
                    onOpenDecoySetup = viewModel::openDecoySetup,
                    onRequestRemoveDecoy = viewModel::requestRemoveDecoy,
                    onDecoyPinChange = viewModel::onDecoyPinInput,
                    onDecoyPinConfirmChange = viewModel::onDecoyPinConfirmInput,
                    onConfirmDecoySetup = viewModel::confirmDecoySetup,
                    onCancelDecoySetup = viewModel::cancelDecoySetup,
                    onConfirmRemoveDecoy = viewModel::confirmRemoveDecoy,
                    onCancelRemoveDecoy = viewModel::cancelRemoveDecoy
                )
                state.mode == VaultMode.RESTORE_PHRASE -> VaultRestoreContent(
                    state = state,
                    onInputChange = viewModel::onRestoreInputChange,
                    onSubmit = viewModel::submitRestore,
                    onCancel = viewModel::cancelRestore
                )
                else -> VaultPinContent(
                    state = state,
                    onDigit = viewModel::onDigit,
                    onBackspace = viewModel::onBackspace,
                    onSubmit = viewModel::submit,
                    onRestartSetup = viewModel::restartSetup,
                    onBiometricUnlock = if (state.mode == VaultMode.UNLOCK &&
                        state.biometricReady && biometric.isSupported
                    ) {
                        {
                            viewModel.unlockWithBiometric(
                                biometric,
                                bioPromptTitle,
                                bioPromptSubtitle
                            )
                        }
                    } else {
                        null
                    },
                    onRestore = if (state.mode == VaultMode.SETUP_ENTER &&
                        !state.restoringSetup
                    ) {
                        viewModel::startRestore
                    } else {
                        null
                    },
                    onForgotPin = if (state.mode == VaultMode.UNLOCK && state.recoveryReady) {
                        viewModel::startForgotPinRestore
                    } else {
                        null
                    }
                )
            }
        }
    }
}

@Composable
private fun VaultUnlockedContent(
    state: VaultUiState,
    biometricSupported: Boolean,
    onLock: () -> Unit,
    onStartRecovery: () -> Unit,
    onConfirmRecovery: () -> Unit,
    onCancelRecovery: () -> Unit,
    onEnrollBiometric: () -> Unit,
    onAddClick: () -> Unit,
    onPendingAddNameChange: (String) -> Unit,
    onDeleteOriginalChange: (Boolean) -> Unit,
    onConfirmAdd: () -> Unit,
    onCancelAdd: () -> Unit,
    onOpenEntry: (VaultEntry) -> Unit,
    onExportEntry: (VaultEntry) -> Unit,
    onStartRename: (VaultEntry) -> Unit,
    onRenameInputChange: (String) -> Unit,
    onConfirmRename: () -> Unit,
    onCancelRename: () -> Unit,
    onRequestDelete: (String) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onClosePreview: () -> Unit,
    onOpenDecoySetup: () -> Unit,
    onRequestRemoveDecoy: () -> Unit,
    onDecoyPinChange: (String) -> Unit,
    onDecoyPinConfirmChange: (String) -> Unit,
    onConfirmDecoySetup: () -> Unit,
    onCancelDecoySetup: () -> Unit,
    onConfirmRemoveDecoy: () -> Unit,
    onCancelRemoveDecoy: () -> Unit
) {
    if (state.phraseWords.isNotEmpty()) {
        VaultPhrasePanel(
            phraseWords = state.phraseWords,
            phraseBusy = state.phraseBusy,
            onConfirmRecovery = onConfirmRecovery,
            onCancelRecovery = onCancelRecovery
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.vault_files_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            Button(onClick = onAddClick, enabled = !state.fileOpBusy) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.vault_add_file))
            }
        }

        when {
            state.filesLoading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            state.entries.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(Res.string.vault_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(Res.string.vault_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.entries, key = { it.id }) { entry ->
                    VaultFileRow(
                        entry = entry,
                        enabled = !state.fileOpBusy && !state.openBusy,
                        onOpen = { onOpenEntry(entry) },
                        onRename = { onStartRename(entry) },
                        onExport = { onExportEntry(entry) },
                        onDelete = { onRequestDelete(entry.id) }
                    )
                }
            }
        }

        if (state.fileOpBusy || state.openBusy) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp))
            }
        }

        if (state.filesError) {
            Text(
                text = stringResource(Res.string.vault_file_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!state.isDecoy && !state.recoveryReady) {
            OutlinedButton(
                onClick = onStartRecovery,
                enabled = !state.fileOpBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(Res.string.vault_recovery_create_action))
            }
        } else if (!state.isDecoy) {
            Text(
                text = stringResource(Res.string.vault_recovery_secured),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (biometricSupported && !state.biometricReady && !state.isDecoy) {
            OutlinedButton(
                onClick = onEnrollBiometric,
                enabled = !state.fileOpBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.vault_biometric_enable))
            }
        }

        if (!state.isDecoy) {
            if (!state.hasDecoy) {
                OutlinedButton(
                    onClick = onOpenDecoySetup,
                    enabled = !state.fileOpBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(Res.string.vault_decoy_setup_action))
                }
            } else {
                OutlinedButton(
                    onClick = onRequestRemoveDecoy,
                    enabled = !state.fileOpBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(Res.string.vault_decoy_remove_action))
                }
            }
        }

        Button(
            onClick = onLock,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(Res.string.vault_lock_action))
        }
    }

    VaultDialogs(
        state = state,
        onPendingAddNameChange = onPendingAddNameChange,
        onDeleteOriginalChange = onDeleteOriginalChange,
        onConfirmAdd = onConfirmAdd,
        onCancelAdd = onCancelAdd,
        onRenameInputChange = onRenameInputChange,
        onConfirmRename = onConfirmRename,
        onCancelRename = onCancelRename,
        onConfirmDelete = onConfirmDelete,
        onCancelDelete = onCancelDelete,
        onClosePreview = onClosePreview,
        onExportEntry = onExportEntry,
        onDecoyPinInput = onDecoyPinChange,
        onDecoyPinConfirmInput = onDecoyPinConfirmChange,
        onConfirmDecoySetup = onConfirmDecoySetup,
        onCancelDecoySetup = onCancelDecoySetup,
        onConfirmRemoveDecoy = onConfirmRemoveDecoy,
        onCancelRemoveDecoy = onCancelRemoveDecoy
    )
}

@Composable
private fun VaultPhrasePanel(
    phraseWords: List<String>,
    phraseBusy: Boolean,
    onConfirmRecovery: () -> Unit,
    onCancelRecovery: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(Res.string.vault_recovery_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = stringResource(Res.string.vault_recovery_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        phraseWords.chunked(3).forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEachIndexed { colIndex, word ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${rowIndex * 3 + colIndex + 1}. $word",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
        Text(
            text = stringResource(Res.string.vault_recovery_warning),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        val clipboard = LocalClipboardManager.current
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onCancelRecovery, enabled = !phraseBusy) {
                Text(stringResource(Res.string.common_cancel))
            }
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(phraseWords.joinToString(" ")))
                },
                enabled = !phraseBusy
            ) {
                Text(stringResource(Res.string.vault_copy_phrase))
            }
            Button(onClick = onConfirmRecovery, enabled = !phraseBusy) {
                if (phraseBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                } else {
                    Text(stringResource(Res.string.vault_recovery_saved))
                }
            }
        }
    }
}

@Composable
private fun VaultFileRow(
    entry: VaultEntry,
    enabled: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(role = Role.Button, enabled = enabled, onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = when {
                entry.isImage -> Icons.Filled.Image
                entry.isVideo -> Icons.Filled.Movie
                else -> Icons.Filled.Description
            },
            contentDescription = null,
            modifier = Modifier.size(26.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.fileName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatVaultSize(entry.plainSize),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRename, enabled = enabled) {
            Icon(
                imageVector = Icons.Filled.EditNote,
                contentDescription = stringResource(Res.string.vault_rename_action),
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onExport, enabled = enabled) {
            Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = stringResource(Res.string.vault_export_action),
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onDelete, enabled = enabled) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = stringResource(Res.string.vault_delete_action),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun VaultDialogs(
    state: VaultUiState,
    onPendingAddNameChange: (String) -> Unit,
    onDeleteOriginalChange: (Boolean) -> Unit,
    onConfirmAdd: () -> Unit,
    onCancelAdd: () -> Unit,
    onRenameInputChange: (String) -> Unit,
    onConfirmRename: () -> Unit,
    onCancelRename: () -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onClosePreview: () -> Unit,
    onExportEntry: (VaultEntry) -> Unit,
    onDecoyPinInput: (String) -> Unit,
    onDecoyPinConfirmInput: (String) -> Unit,
    onConfirmDecoySetup: () -> Unit,
    onCancelDecoySetup: () -> Unit,
    onConfirmRemoveDecoy: () -> Unit,
    onCancelRemoveDecoy: () -> Unit
) {
    if (state.pendingAddPath != null) {
        AlertDialog(
            onDismissRequest = onCancelAdd,
            title = { Text(stringResource(Res.string.vault_add_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.pendingAddName,
                        onValueChange = onPendingAddNameChange,
                        label = { Text(stringResource(Res.string.vault_file_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = formatVaultSize(state.pendingAddSize),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.deleteOriginalChecked,
                            onCheckedChange = onDeleteOriginalChange
                        )
                        Text(
                            text = stringResource(Res.string.vault_delete_original),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = onConfirmAdd, enabled = !state.fileOpBusy) {
                    Text(stringResource(Res.string.vault_add_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelAdd, enabled = !state.fileOpBusy) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        )
    }

    if (state.renameEntryId != null) {
        AlertDialog(
            onDismissRequest = onCancelRename,
            title = { Text(stringResource(Res.string.vault_rename_action)) },
            text = {
                OutlinedTextField(
                    value = state.renameInput,
                    onValueChange = onRenameInputChange,
                    label = { Text(stringResource(Res.string.vault_file_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = onConfirmRename, enabled = !state.fileOpBusy) {
                    Text(stringResource(Res.string.vault_rename_action))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelRename, enabled = !state.fileOpBusy) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        )
    }

    if (state.deleteEntryId != null) {
        AlertDialog(
            onDismissRequest = onCancelDelete,
            title = { Text(stringResource(Res.string.vault_delete_confirm_title)) },
            text = { Text(stringResource(Res.string.vault_delete_confirm_message)) },
            confirmButton = {
                Button(onClick = onConfirmDelete, enabled = !state.fileOpBusy) {
                    Text(stringResource(Res.string.vault_delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelDelete, enabled = !state.fileOpBusy) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        )
    }

    if (state.showDecoySetup) {
        val decoyErrorText = when (state.decoyError) {
            VaultError.PIN_TOO_SHORT -> stringResource(Res.string.vault_pin_short)
            VaultError.PIN_MISMATCH -> stringResource(Res.string.vault_pin_mismatch)
            VaultError.DECOY_SAME_AS_REAL -> stringResource(Res.string.vault_decoy_same_error)
            VaultError.UNAVAILABLE -> stringResource(Res.string.vault_error_unavailable)
            else -> null
        }
        AlertDialog(
            onDismissRequest = onCancelDecoySetup,
            title = { Text(stringResource(Res.string.vault_decoy_setup_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(Res.string.vault_decoy_setup_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = state.decoyPinInput,
                        onValueChange = onDecoyPinInput,
                        label = { Text(stringResource(Res.string.vault_decoy_pin_hint)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.decoyPinConfirm,
                        onValueChange = onDecoyPinConfirmInput,
                        label = { Text(stringResource(Res.string.vault_decoy_confirm_hint)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (decoyErrorText != null) {
                        Text(
                            text = decoyErrorText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = onConfirmDecoySetup) {
                    Text(stringResource(Res.string.vault_decoy_setup_action))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelDecoySetup) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        )
    }

    if (state.showRemoveDecoy) {
        AlertDialog(
            onDismissRequest = onCancelRemoveDecoy,
            title = { Text(stringResource(Res.string.vault_decoy_remove_title)) },
            text = { Text(stringResource(Res.string.vault_decoy_remove_message)) },
            confirmButton = {
                Button(onClick = onConfirmRemoveDecoy) {
                    Text(stringResource(Res.string.vault_decoy_remove_action))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelRemoveDecoy) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        )
    }

    val openPath = state.openFilePath
    if (openPath != null) {
        val openEntry = state.entries.firstOrNull { it.fileName == state.openFileName }
        Dialog(
            onDismissRequest = onClosePreview,
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.openFileName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClosePreview) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(Res.string.common_cancel)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            state.openMime.startsWith("image/") -> LocalMediaPhoto(
                                model = File(openPath),
                                contentDescription = state.openFileName,
                                modifier = Modifier.fillMaxSize()
                            )
                            state.openMime.startsWith("video/") -> LocalMediaVideo(
                                path = openPath,
                                active = true,
                                onOpenExternal = {},
                                modifier = Modifier.fillMaxSize()
                            )
                            else -> Text(
                                text = stringResource(Res.string.vault_open_unsupported),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                    if (openEntry != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = { onExportEntry(openEntry) },
                                enabled = !state.fileOpBusy
                            ) {
                                Text(stringResource(Res.string.vault_export_action))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatVaultSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIndex = -1
    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex++
    }
    val text = if (value >= 100.0) value.toInt().toString() else "%.1f".format(value)
    return "$text ${units[unitIndex]}"
}

@Composable
private fun VaultRestoreContent(
    state: VaultUiState,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit
) {
    val errorText = when (state.error) {
        VaultError.RESTORE_INVALID -> stringResource(Res.string.vault_restore_invalid)
        VaultError.RESTORE_NOT_FOUND -> stringResource(Res.string.vault_restore_not_found)
        VaultError.UNAVAILABLE -> stringResource(Res.string.vault_error_unavailable)
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            modifier = Modifier.size(52.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(Res.string.vault_restore_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(Res.string.vault_restore_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        OutlinedTextField(
            value = state.restoreInput,
            onValueChange = onInputChange,
            placeholder = { Text(stringResource(Res.string.vault_restore_hint)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }
        Button(
            onClick = onSubmit,
            enabled = !state.restoreBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (state.restoreBusy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp))
            } else {
                Text(stringResource(Res.string.vault_restore_action))
            }
        }
        TextButton(onClick = onCancel, enabled = !state.restoreBusy) {
            Text(stringResource(Res.string.common_cancel))
        }
    }
}

@Composable
private fun VaultPinContent(
    state: VaultUiState,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
    onRestartSetup: () -> Unit,
    onBiometricUnlock: (() -> Unit)? = null,
    onRestore: (() -> Unit)? = null,
    onForgotPin: (() -> Unit)? = null
) {
    val title = when (state.mode) {
        VaultMode.SETUP_ENTER -> stringResource(Res.string.vault_setup_title)
        VaultMode.SETUP_CONFIRM -> stringResource(Res.string.vault_confirm_title)
        VaultMode.UNLOCK -> stringResource(Res.string.vault_unlock_title)
        VaultMode.UNLOCKED -> stringResource(Res.string.vault_unlock_title)
        VaultMode.RESTORE_PHRASE -> stringResource(Res.string.vault_restore_title)
    }
    val subtitle = when (state.mode) {
        VaultMode.SETUP_ENTER -> stringResource(Res.string.vault_setup_subtitle)
        VaultMode.SETUP_CONFIRM -> stringResource(Res.string.vault_confirm_subtitle)
        VaultMode.UNLOCK -> stringResource(Res.string.vault_unlock_subtitle)
        VaultMode.UNLOCKED -> stringResource(Res.string.vault_unlock_subtitle)
        VaultMode.RESTORE_PHRASE -> stringResource(Res.string.vault_restore_subtitle)
    }
    val actionLabel = when (state.mode) {
        VaultMode.UNLOCK -> stringResource(Res.string.vault_unlock_action)
        else -> stringResource(Res.string.vault_continue)
    }
    val errorText = when (state.error) {
        VaultError.PIN_TOO_SHORT -> stringResource(Res.string.vault_pin_short)
        VaultError.PIN_MISMATCH -> stringResource(Res.string.vault_pin_mismatch)
        VaultError.WRONG_PIN -> stringResource(Res.string.vault_pin_wrong)
        VaultError.CORRUPT -> stringResource(Res.string.vault_error_corrupt)
        VaultError.UNAVAILABLE -> stringResource(Res.string.vault_error_unavailable)
        VaultError.RESTORE_INVALID -> stringResource(Res.string.vault_restore_invalid)
        VaultError.RESTORE_NOT_FOUND -> stringResource(Res.string.vault_restore_not_found)
        VaultError.FILE_OP_FAILED -> stringResource(Res.string.vault_file_error)
        VaultError.DECOY_SAME_AS_REAL -> stringResource(Res.string.vault_decoy_same_error)
        null -> null
    }

    val locked = state.lockedRemainingMs > 0L
    val padEnabled = !state.busy && !locked

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            modifier = Modifier.size(52.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        PinDots(pinLength = state.pin.length)

        Box(modifier = Modifier.height(20.dp), contentAlignment = Alignment.Center) {
            when {
                locked -> Text(
                    text = stringResource(
                        Res.string.vault_try_again_in,
                        formatRemaining(state.lockedRemainingMs)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
                errorText != null -> Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
        }

        VaultPinPad(
            enabled = padEnabled,
            onDigit = onDigit,
            onBackspace = onBackspace
        )

        Button(
            onClick = onSubmit,
            enabled = state.pin.length >= 6 && !state.busy && !locked,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (state.busy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp))
            } else {
                Text(actionLabel)
            }
        }

        if (onBiometricUnlock != null) {
            OutlinedButton(onClick = onBiometricUnlock, enabled = !locked && !state.busy) {
                Icon(
                    imageVector = Icons.Filled.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.vault_biometric_use))
            }
        }

        if (state.mode == VaultMode.SETUP_CONFIRM) {
            TextButton(onClick = onRestartSetup, enabled = !state.busy) {
                Text(stringResource(Res.string.vault_back_to_setup))
            }
        }

        if (onRestore != null) {
            TextButton(onClick = onRestore, enabled = !state.busy) {
                Text(stringResource(Res.string.vault_restore_action))
            }
        }

        if (onForgotPin != null) {
            TextButton(onClick = onForgotPin, enabled = !state.busy) {
                Text(stringResource(Res.string.vault_forgot_pin))
            }
        }
    }
}

@Composable
private fun PinDots(pinLength: Int) {
    val total = maxOf(6, pinLength).coerceAtMost(12)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(total) { index ->
            val filled = index < pinLength
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(
                        if (filled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
            )
        }
    }
}

@Composable
private fun VaultPinPad(
    enabled: Boolean,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit
) {
    val rows = listOf(
        listOf(1, 2, 3),
        listOf(4, 5, 6),
        listOf(7, 8, 9),
        listOf(-1, 0, -2)
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.alpha(if (enabled) 1f else 0.4f)
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { key ->
                    when {
                        key >= 0 -> PinPadKey(
                            label = key.toString(),
                            enabled = enabled,
                            onClick = { onDigit(key) }
                        )
                        key == -2 -> PinPadKey(
                            label = "⌫",
                            enabled = enabled,
                            onClick = onBackspace
                        )
                        else -> Spacer(Modifier.size(72.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PinPadKey(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(role = Role.Button, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun formatRemaining(remainingMs: Long): String {
    val totalSeconds = (remainingMs + 999L) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (minutes > 0L) {
        "$minutes:${seconds.toString().padStart(2, '0')}"
    } else {
        "${seconds}s"
    }
}
