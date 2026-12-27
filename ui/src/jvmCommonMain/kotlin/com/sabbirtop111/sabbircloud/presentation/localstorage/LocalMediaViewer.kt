package com.sabbirtop111.sabbircloud.presentation.localstorage

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.platform.LocalLocalMediaScanner
import com.sabbirtop111.sabbircloud.presentation.platform.LocalMediaItem

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LocalMediaViewer(
    media: List<LocalMediaItem>,
    initialIndex: Int,
    statuses: Map<String, LocalBackupStatus>,
    onBackUp: (LocalMediaItem) -> Unit,
    onClose: () -> Unit
) {
    val scanner = LocalLocalMediaScanner.current
    val pagerState = rememberPagerState(initialPage = initialIndex) { media.size }
    BackHandler(onBack = onClose)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        HorizontalPager(
            state = pagerState,
            key = { media[it].id },
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(vertical = 64.dp)
        ) { page ->
            scanner.MediaPage(media[page], page == pagerState.settledPage, Modifier.fillMaxSize())
        }

        val item = media.getOrNull(pagerState.currentPage) ?: return@Box

        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(item.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        val status = statuses[item.id]
        Button(
            onClick = { onBackUp(item) },
            enabled = status == null || status == LocalBackupStatus.FAILED,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(12.dp)
        ) {
            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text(
                when (status) {
                    null -> "Back up"
                    LocalBackupStatus.WORKING -> "Preparing..."
                    LocalBackupStatus.QUEUED -> "Queued"
                    LocalBackupStatus.DONE -> "Backed up"
                    LocalBackupStatus.FAILED -> "Retry backup"
                },
                color = if (status == null || status == LocalBackupStatus.FAILED) Color.Unspecified else Color.White
            )
        }
    }
}
