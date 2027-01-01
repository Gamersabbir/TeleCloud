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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.sabbirtop111.sabbircloud.presentation.platform.LocalVaultBiometric
import com.sabbirtop111.sabbircloud.resources.home_bento_vault_title
import com.sabbirtop111.sabbircloud.resources.vault_back_to_setup
import com.sabbirtop111.sabbircloud.resources.vault_confirm_subtitle
import com.sabbirtop111.sabbircloud.resources.vault_confirm_title
import com.sabbirtop111.sabbircloud.resources.vault_continue
import com.sabbirtop111.sabbircloud.resources.vault_empty_subtitle
import com.sabbirtop111.sabbircloud.resources.vault_empty_title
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
                Lifecycle.Event.ON_STOP -> viewModel.lock()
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
                    onLock = viewModel::lock,
                    recoveryReady = state.recoveryReady,
                    phraseWords = state.phraseWords,
                    phraseBusy = state.phraseBusy,
                    biometricReady = state.biometricReady,
                    biometricSupported = biometric.isSupported,
                    onStartRecovery = viewModel::startRecoverySetup,
                    onConfirmRecovery = viewModel::confirmRecoverySaved,
                    onCancelRecovery = viewModel::cancelRecoverySetup,
                    onEnrollBiometric = {
                        viewModel.enrollBiometric(biometric, bioPromptTitle, bioPromptSubtitle)
                    }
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
    onLock: () -> Unit,
    recoveryReady: Boolean,
    phraseWords: List<String>,
    phraseBusy: Boolean,
    biometricReady: Boolean,
    biometricSupported: Boolean,
    onStartRecovery: () -> Unit,
    onConfirmRecovery: () -> Unit,
    onCancelRecovery: () -> Unit,
    onEnrollBiometric: () -> Unit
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
            text = stringResource(Res.string.vault_empty_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(Res.string.vault_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (phraseWords.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onCancelRecovery, enabled = !phraseBusy) {
                    Text(stringResource(Res.string.common_cancel))
                }
                Button(onClick = onConfirmRecovery, enabled = !phraseBusy) {
                    if (phraseBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    } else {
                        Text(stringResource(Res.string.vault_recovery_saved))
                    }
                }
            }
        } else if (!recoveryReady) {
            Spacer(Modifier.height(8.dp))
            Button(onClick = onStartRecovery) {
                Text(stringResource(Res.string.vault_recovery_create_action))
            }
        } else {
            Text(
                text = stringResource(Res.string.vault_recovery_secured),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (biometricSupported && !biometricReady && phraseWords.isEmpty()) {
            OutlinedButton(onClick = onEnrollBiometric) {
                Icon(
                    imageVector = Icons.Filled.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.vault_biometric_enable))
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(onClick = onLock) {
            Text(stringResource(Res.string.vault_lock_action))
        }
    }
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
