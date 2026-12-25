package com.sabbirtop111.sabbircloud.presentation.common

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Replaces whatever is on screen: a queue would leave the newest result waiting behind stale text.
 */
@Composable
fun CollectSnackbarMessages(messages: Flow<UiText>, hostState: SnackbarHostState) {
    val scope = rememberCoroutineScope()

    LaunchedEffect(messages, hostState) {
        messages.collect { message ->
            val text = message.load()
            val actionLabel = message.loadActionLabel()
            hostState.currentSnackbarData?.dismiss()
            scope.launch {
                val result = if (actionLabel != null) {
                    hostState.showSnackbar(
                        message = text,
                        actionLabel = actionLabel,
                        duration = SnackbarDuration.Long,
                        withDismissAction = true
                    )
                } else {
                    hostState.showSnackbar(text)
                }
                if (result == SnackbarResult.ActionPerformed) {
                    message.actionCallback()?.invoke()
                }
            }
        }
    }
}
