package com.sabbirtop111.sabbircloud.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.core.update.AppRelease
import com.sabbirtop111.sabbircloud.presentation.common.MarkdownText
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.update_required_button
import com.sabbirtop111.sabbircloud.resources.update_required_message
import com.sabbirtop111.sabbircloud.resources.update_required_title
import org.jetbrains.compose.resources.stringResource

/**
 * Shown instead of the app content while a newer release exists: there is no way past
 * this screen except updating. The caller only sets the release after a successful
 * check, so an offline launch (or GitHub being unreachable) never traps the user here.
 */
@Composable
fun ForceUpdateScreen(
    release: AppRelease,
    currentVersion: String,
    onUpdate: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(32.dp)
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = stringResource(Res.string.update_required_title, release.version),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(
                    Res.string.update_required_message,
                    currentVersion,
                    release.version
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (release.notes.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                MarkdownText(
                    text = release.notes,
                    onOpenUrl = { onUpdate() }
                )
            }

            Spacer(Modifier.height(28.dp))

            Button(onClick = onUpdate, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.update_required_button))
            }
        }
    }
}
