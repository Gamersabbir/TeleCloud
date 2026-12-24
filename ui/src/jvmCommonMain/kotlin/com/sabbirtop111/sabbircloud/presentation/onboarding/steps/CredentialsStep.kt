package com.sabbirtop111.sabbircloud.presentation.onboarding.steps

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.common.UiText
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.common_back
import com.sabbirtop111.sabbircloud.resources.onboarding_action_continue
import com.sabbirtop111.sabbircloud.resources.onboarding_api_access
import com.sabbirtop111.sabbircloud.resources.onboarding_api_hash
import com.sabbirtop111.sabbircloud.resources.onboarding_api_id
import com.sabbirtop111.sabbircloud.resources.onboarding_one_time_setup_keys
import com.sabbirtop111.sabbircloud.resources.onboarding_where_i_get_these
import org.jetbrains.compose.resources.stringResource
import com.sabbirtop111.sabbircloud.presentation.onboarding.components.OnboardingPage
import com.sabbirtop111.sabbircloud.presentation.onboarding.components.ApiGuideDialog
import com.sabbirtop111.sabbircloud.presentation.onboarding.components.OnboardingField
import com.sabbirtop111.sabbircloud.presentation.onboarding.components.ErrorAndAction
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Key

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CredentialsStep(
    working: Boolean,
    error: UiText?,
    initialApiId: String = "",
    initialApiHash: String = "",
    onBack: (() -> Unit)? = null,
    onSubmit: (String, String) -> Unit
) {
    var apiId by rememberSaveable(initialApiId) { mutableStateOf(initialApiId) }
    var apiHash by rememberSaveable(initialApiHash) { mutableStateOf(initialApiHash) }
    var showGuide by rememberSaveable { mutableStateOf(false) }

    OnboardingPage(
        icon = Icons.Filled.Key,
        title = stringResource(Res.string.onboarding_api_access),
        description = stringResource(Res.string.onboarding_one_time_setup_keys)
    ) {
        FilledTonalButton(
            onClick = { showGuide = true },
            shapes = ButtonDefaults.shapes()
        ) {
            Icon(
                Icons.AutoMirrored.Filled.HelpOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.size(8.dp))
            Text(stringResource(Res.string.onboarding_where_i_get_these))
        }

        Spacer(Modifier.height(20.dp))
        OnboardingField(
            value = apiId,
            onChange = { apiId = it },
            label = stringResource(Res.string.onboarding_api_id),
            keyboardType = KeyboardType.Number,
            enabled = !working
        )
        Spacer(Modifier.height(12.dp))
        OnboardingField(
            value = apiHash,
            onChange = { apiHash = it },
            label = stringResource(Res.string.onboarding_api_hash),
            enabled = !working
        )

        ErrorAndAction(
            working = working,
            error = error,
            actionLabel = stringResource(Res.string.onboarding_action_continue),
            enabled = apiId.isNotBlank() && apiHash.isNotBlank(),
            onAction = { onSubmit(apiId, apiHash) }
        )

        if (onBack != null) {
            Spacer(Modifier.height(4.dp))
            TextButton(
                onClick = onBack,
                enabled = !working,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = stringResource(Res.string.common_back),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showGuide) {
        ApiGuideDialog(onDismiss = { showGuide = false })
    }
}
