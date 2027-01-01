package com.sabbirtop111.sabbircloud.presentation.home

import com.sabbirtop111.sabbircloud.resources.home_apps_subtitle
import com.sabbirtop111.sabbircloud.resources.home_apps_title
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.LinearProgressIndicator
import kotlinx.coroutines.delay
import com.sabbirtop111.sabbircloud.presentation.navigation.TopLevelDestination
import com.sabbirtop111.sabbircloud.presentation.navigation.TabRefreshBus
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import com.sabbirtop111.sabbircloud.presentation.home.components.HomeSearchBar
import com.sabbirtop111.sabbircloud.presentation.components.BrandWordmark
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.filled.Person
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sabbirtop111.sabbircloud.presentation.theme.brandFontFamily

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import java.time.LocalTime
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sabbirtop111.sabbircloud.domain.model.BackupSessionStatus
import com.sabbirtop111.sabbircloud.domain.model.FileCategory
import com.sabbirtop111.sabbircloud.domain.model.FileSortField
import com.sabbirtop111.sabbircloud.domain.model.SortDirection
import com.sabbirtop111.sabbircloud.presentation.collection.CollectionType
import com.sabbirtop111.sabbircloud.presentation.common.CollectSnackbarMessages
import com.sabbirtop111.sabbircloud.presentation.common.Formatters
import com.sabbirtop111.sabbircloud.presentation.common.add
import com.sabbirtop111.sabbircloud.presentation.components.BottomBarSnackbarHost
import com.sabbirtop111.sabbircloud.presentation.components.ConfirmDialog
import com.sabbirtop111.sabbircloud.presentation.components.ConnectionDot
import com.sabbirtop111.sabbircloud.presentation.components.ConnectionIndicator
import com.sabbirtop111.sabbircloud.presentation.components.DriveAvatarSwitcher
import com.sabbirtop111.sabbircloud.presentation.components.FileThumbnail
import com.sabbirtop111.sabbircloud.presentation.components.FolderGlyph
import com.sabbirtop111.sabbircloud.presentation.components.HorizontalScrollbar
import com.sabbirtop111.sabbircloud.presentation.components.IconTooltip
import com.sabbirtop111.sabbircloud.presentation.components.PermissionWarningCard
import com.sabbirtop111.sabbircloud.presentation.components.VerticalScrollbar
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassScaffold
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarItem
import com.sabbirtop111.sabbircloud.presentation.components.glassAwareTopAppBarColors
import com.sabbirtop111.sabbircloud.presentation.components.horizontalBleed
import com.sabbirtop111.sabbircloud.presentation.components.horizontalFadingEdges
import com.sabbirtop111.sabbircloud.presentation.components.keyboardCollection
import com.sabbirtop111.sabbircloud.presentation.components.keyboardCollectionItem
import com.sabbirtop111.sabbircloud.presentation.components.rememberKeyboardCollection
import com.sabbirtop111.sabbircloud.presentation.home.components.BackupCard
import com.sabbirtop111.sabbircloud.presentation.home.components.CloudCoreCard
import com.sabbirtop111.sabbircloud.presentation.home.components.CollectionLinks
import com.sabbirtop111.sabbircloud.presentation.home.components.PendingSyncCard
import com.sabbirtop111.sabbircloud.presentation.home.components.SectionHeader
import com.sabbirtop111.sabbircloud.presentation.home.components.StorageCard
import com.sabbirtop111.sabbircloud.presentation.home.components.QuickActionsRow
import com.sabbirtop111.sabbircloud.presentation.home.components.WelcomeHero
import com.sabbirtop111.sabbircloud.presentation.navigation.LocalBottomBarInset
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPermissionRequester
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.preview.PreviewSequence
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.app_name
import com.sabbirtop111.sabbircloud.resources.files_add_files
import com.sabbirtop111.sabbircloud.resources.home_cancel_backup_action
import com.sabbirtop111.sabbircloud.resources.home_cancel_backup_title
import com.sabbirtop111.sabbircloud.resources.home_greeting_afternoon
import com.sabbirtop111.sabbircloud.resources.home_greeting_evening
import com.sabbirtop111.sabbircloud.resources.home_greeting_morning
import com.sabbirtop111.sabbircloud.resources.home_search_hint
import com.sabbirtop111.sabbircloud.resources.home_recent_activity
import com.sabbirtop111.sabbircloud.resources.home_lock_app
import com.sabbirtop111.sabbircloud.resources.home_open_drives
import com.sabbirtop111.sabbircloud.resources.home_queued_uploads_discarded_files
import com.sabbirtop111.sabbircloud.resources.home_section_favorites
import com.sabbirtop111.sabbircloud.resources.home_section_recent
import com.sabbirtop111.sabbircloud.resources.home_section_on_this_day
import com.sabbirtop111.sabbircloud.resources.home_section_storage
import com.sabbirtop111.sabbircloud.resources.home_sync_status
import com.sabbirtop111.sabbircloud.resources.home_see_all
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    onOpenFile: (String, PreviewSequence) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenCollection: (CollectionType) -> Unit,
    onOpenAllFiles: () -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenBackupSettings: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenSearch: (String) -> Unit,
    onOpenApps: () -> Unit,
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sections by viewModel.sections.collectAsStateWithLifecycle()
    var lastConnectionStatus by remember { mutableStateOf<ConnectionStatus?>(null) }
    val scanning by viewModel.scanning.collectAsStateWithLifecycle()
    val pendingSync by viewModel.pendingSync.collectAsStateWithLifecycle()
    val userFirstName by viewModel.userFirstName.collectAsStateWithLifecycle()
    val userPhotoPath by viewModel.userPhotoPath.collectAsStateWithLifecycle()
    val uploadSpeed by viewModel.uploadSpeedBytesPerSecond.collectAsStateWithLifecycle()
    val homeSearchResults by viewModel.homeSearchResults.collectAsStateWithLifecycle()
    val homeSearchFolders by viewModel.homeSearchFolders.collectAsStateWithLifecycle()
    val homeRecentSearches by viewModel.homeRecentSearches.collectAsStateWithLifecycle()
    val homeSearchQuery by viewModel.homeSearchQueryText.collectAsStateWithLifecycle()
    val homeSearchCategory by viewModel.homeSearchCategoryState.collectAsStateWithLifecycle()


    var shownSync by remember { mutableStateOf(pendingSync) }
    if (pendingSync.visible) shownSync = pendingSync

    val homeListState = rememberLazyListState()

    LaunchedEffect(Unit) {
        viewModel.clearHomeSearch()
    }

    var tabRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(tabRefreshing) {
        if (tabRefreshing) {
            delay(900)
            tabRefreshing = false
        }
    }

    LaunchedEffect(Unit) {
        TabRefreshBus.events.collect { destination ->
            if (destination == TopLevelDestination.HOME) {
                tabRefreshing = true
                homeListState.animateScrollToItem(0)
                viewModel.refreshPermissions()
                viewModel.syncNow()
            }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissionRequester = LocalPermissionRequester.current
    val capabilities = LocalPlatformCapabilities.current

    val lockedFiles by viewModel.lockedFilesPrompt.collectAsStateWithLifecycle()
    if (lockedFiles > 0) {
        EncryptedFilesDialog(
            count = lockedFiles,
            onOpenSettings = {
                viewModel.dismissLockedFilesPrompt()
                onOpenSecuritySettings()
            },
            onDismiss = viewModel::dismissLockedFilesPrompt
        )
    }

    var confirmCancelBackup by remember { mutableStateOf<String?>(null) }
    confirmCancelBackup?.let { sessionId ->
        ConfirmDialog(
            title = stringResource(Res.string.home_cancel_backup_title),
            message = stringResource(Res.string.home_queued_uploads_discarded_files),
            confirmLabel = stringResource(Res.string.home_cancel_backup_action),
            destructive = true,
            onConfirm = {
                confirmCancelBackup = null
                viewModel.cancelBackup(sessionId)
            },
            onDismiss = { confirmCancelBackup = null }
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshPermissions()
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val status = rememberConnectionStatus(
        offline = state.offline,
        connection = state.connection,
        known = !state.loading,
        claimFirstConnect = viewModel::claimFirstConnect
    )

    CollectSnackbarMessages(viewModel.messages, snackbarHostState)

    val greeting = stringResource(
        when {
            LocalTime.now().hour < 12 -> Res.string.home_greeting_morning
            LocalTime.now().hour < 17 -> Res.string.home_greeting_afternoon
            else -> Res.string.home_greeting_evening
        }
    )
    val displayName = userFirstName
    val greetingTitle = if (displayName != null) "$greeting, $displayName" else greeting
    val brandCollapsed by remember {
        derivedStateOf {
            homeListState.firstVisibleItemIndex > 0 ||
                homeListState.firstVisibleItemScrollOffset > 32
        }
    }

    GlassScaffold(
        snackbarHost = { BottomBarSnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(bottom = 4.dp)
            ) {
                AnimatedVisibility(
                    visible = !brandCollapsed,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    BrandWordmark(
                        modifier = Modifier.padding(top = 8.dp),
                        fontSize = 19.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val photoPath = userPhotoPath
                    if (photoPath != null) {
                        AsyncImage(
                            model = photoPath,
                            contentDescription = greetingTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            val initial = userFirstName?.firstOrNull()?.uppercase()
                            if (initial != null) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = greetingTitle,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greetingTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        AnimatedVisibility(
                            visible = status != null || uploadSpeed > 0,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            val shown = status ?: lastConnectionStatus

                            if (shown != null || uploadSpeed > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ConnectionDot(
                                        status = shown?.indicator ?: ConnectionIndicator.CONNECTED
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (uploadSpeed > 0) {
                                            stringResource(
                                                Res.string.home_sync_status,
                                                Formatters.speed(uploadSpeed)
                                            )
                                        } else {
                                            shown?.let { stringResource(it.labelRes) }.orEmpty()
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when {
                                            uploadSpeed > 0 -> Color(0xFF10B981)

                                            shown?.indicator == ConnectionIndicator.CONNECTED ->
                                                Color(0xFF10B981)

                                            shown?.indicator == ConnectionIndicator.WORKING ->
                                                MaterialTheme.colorScheme.primary

                                            shown?.indicator == ConnectionIndicator.OFFLINE ->
                                                MaterialTheme.colorScheme.error

                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        lastConnectionStatus = status ?: lastConnectionStatus
                    }

                    if (state.appLockEnabled) {
                        GlassToolbarItem {
                            IconTooltip(label = stringResource(Res.string.home_lock_app)) {
                                IconButton(onClick = viewModel::lockNow) {
                                    Icon(
                                        Icons.Filled.Lock,
                                        contentDescription = stringResource(Res.string.home_lock_app)
                                    )
                                }
                            }
                        }
                    }

                    state.activeChannel?.let { channel ->
                        val driveCount by viewModel.driveCount.collectAsStateWithLifecycle()

                        IconTooltip(label = stringResource(Res.string.home_open_drives)) {
                            IconButton(
                                onClick = onOpenChannels,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                DriveAvatarSwitcher(
                                    channel = channel,
                                    canCycle = driveCount > 1,
                                    onCycle = viewModel::cycleDrive,
                                    size = AVATAR_SIZE,
                                    contentDescription = stringResource(
                                        Res.string.home_open_drives
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (state.loading) {
            HomeSkeleton(
                sections = sections,
                showBackupCard = capabilities.supportsAutoBackup,
                contentPadding = padding.add(
                    horizontal = 16.dp,
                    top = 8.dp,
                    bottom = 28.dp + LocalBottomBarInset.current
                )
            )
            return@GlassScaffold
        }

        Box {

            if (tabRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp)
                )
            }

            LazyColumn(
                state = homeListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding.add(
                    horizontal = 16.dp,
                    top = 8.dp,
                    bottom = 28.dp + LocalBottomBarInset.current
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (state.missingPermissions.isNotEmpty()) {
                    item(key = "permissions") {
                        Column(Modifier.animateItem()) {
                            PermissionWarningCard(
                                missing = state.missingPermissions,
                                onGrant = {
                                    permissionRequester.request(state.missingPermissions) {
                                        viewModel.refreshPermissions()
                                    }
                                }
                            )
                        }
                    }
                }

                item(key = "home-search") {
                    Column(Modifier.animateItem()) {
                        HomeSearchBar(
                            query = homeSearchQuery,
                            onQueryChange = { value -> viewModel.setHomeSearchQuery(value) },
                            results = homeSearchResults,
                            recentSearches = homeRecentSearches,
                            onClearRecent = { viewModel.clearHomeRecentSearches() },
                            selectedCategory = homeSearchCategory,
                            onCategoryChange = { category -> viewModel.setHomeSearchCategory(category) },
                            onOpenFile = { file ->
                                onOpenFile(
                                    file.id,
                                    PreviewSequence(
                                        sortField = FileSortField.NAME,
                                        sortDirection = SortDirection.ASCENDING
                                    )
                                )
                            },
                            folderResults = homeSearchFolders,
                            onOpenFolder = { folder -> onOpenFolder(folder.id) },
                            onSeeAllResults = onOpenSearch
                        )
                    }
                }

                val showWelcome = state.totalFiles == 0 && !state.rebuilding && state.favoriteFolders.isEmpty()

                if (showWelcome) {
                    item(key = "welcome") {
                        Column(Modifier.animateItem()) {
                            WelcomeHero(onAddFiles = onOpenAllFiles)
                        }
                    }
                }

                if (state.totalFiles > 0) {
                    item(key = "cloud-core") {
                        Column(Modifier.animateItem()) {
                            CloudCoreCard(
                                remoteBytes = state.remoteBytes,
                                totalFiles = state.totalFiles,
                                backedUpCount = state.backedUpCount,
                                pendingCount = state.pendingCount,
                                scanning = scanning,
                                backupRunning = scanning ||
                                    state.activeBackup?.status == BackupSessionStatus.RUNNING,
                                showBackupAction = capabilities.supportsAutoBackup,
                                onBackupNow = {
                                    if (state.pendingCount > 0) viewModel.backUpPending() else viewModel.scanNow()
                                }
                            )
                        }
                    }
                }

                if (capabilities.supportsAutoBackup) {
                    item(key = "quick-actions") {
                        Column(Modifier.animateItem()) {
                            QuickActionsRow(
                                activeTransferCount = state.activeTransferCount,
                                onUpload = onOpenAllFiles,
                                onSyncNow = viewModel::syncNow,
                                onOpenTransfers = onOpenTransfers,
                                onOpenVault = onOpenVault,
                                showVault = capabilities.supportsSecretVault
                            )
                        }
                    }
                }

                if (capabilities.supportsInstalledApps) {
                    item(key = "apps") {
                        Column(Modifier.animateItem()) {
                            AppsEntryCard(onClick = onOpenApps)
                        }
                    }
                }

                if (capabilities.supportsAutoBackup) {
                    item(key = "backup") {
                        Column(Modifier.animateItem()) {
                            BackupCard(
                                state = state,
                                scanning = scanning,
                                onChooseFolders = onOpenBackupSettings,
                                onScanNow = viewModel::scanNow,
                                onBackUpPending = viewModel::backUpPending,
                                onPause = viewModel::pauseBackup,
                                onResume = viewModel::resumeBackup,
                                onCancel = { confirmCancelBackup = it },
                                onOpenTransfers = onOpenTransfers,
                                onRetryFailedTransfers = viewModel::retryFailedTransfers
                            )
                        }
                    }
                }

                if (pendingSync.visible) {
                    item(key = "pending-sync") {
                        Column(Modifier.animateItem()) {
                            PendingSyncCard(pending = shownSync, onSyncNow = viewModel::syncNow)
                        }
                    }
                }

                if (state.favoriteFolders.isNotEmpty()) {
                    item(key = "favorites") {
                        Column(Modifier.animateItem()) {
                            SectionHeader(
                                title = stringResource(Res.string.home_section_favorites),
                                actionLabel = stringResource(Res.string.home_see_all),
                                onAction = { onOpenCollection(CollectionType.FAVORITES) }
                            )
                            Spacer(Modifier.height(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                state.favoriteFolders.take(5).forEach { folder ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.medium)
                                            .clickable(role = Role.Button) { onOpenFolder(folder.id) }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FolderGlyph(icon = folder.icon)
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            folder.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.showRecentSection && state.recentFiles.isNotEmpty()) {
                    item(key = "recent") {
                        Column(Modifier.animateItem()) {
                            SectionHeader(stringResource(Res.string.home_recent_activity))
                            Spacer(Modifier.height(8.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.recentFiles.take(4).forEach { file ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.large)
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .clickable(role = Role.Button) {
                                                onOpenFile(
                                                    file.id,
                                                    PreviewSequence(
                                                        sortField = FileSortField.DATE_ADDED,
                                                        sortDirection = SortDirection.DESCENDING
                                                    )
                                                )
                                            }
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box {
                                            FileThumbnail(
                                                file = file,
                                                contentDescription = file.name,
                                                modifier = Modifier
                                                    .size(width = 76.dp, height = 54.dp)
                                                    .clip(MaterialTheme.shapes.medium)
                                            )
                                            file.durationMs?.takeIf { it > 0 }?.let { duration ->
                                                Text(
                                                    text = Formatters.duration(duration),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(4.dp)
                                                        .clip(MaterialTheme.shapes.extraSmall)
                                                        .background(Color.Black.copy(alpha = 0.55f))
                                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = file.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${Formatters.bytes(file.sizeBytes)} · ${Formatters.date(file.addedAt)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        DecorativeWaveform(
                                            seed = file.name.hashCode(),
                                            modifier = Modifier
                                                .width(52.dp)
                                                .height(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.onThisDayFiles.isNotEmpty()) {
                    item(key = "on-this-day") {
                        Column(Modifier.animateItem()) {
                            SectionHeader(stringResource(Res.string.home_section_on_this_day))
                            Spacer(Modifier.height(8.dp))

                            val dayState = rememberLazyListState()
                            val dayKeyboard = rememberKeyboardCollection(dayState, horizontal = true)

                            Column(Modifier.horizontalBleed(16.dp)) {
                                LazyRow(
                                    state = dayState,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    modifier = Modifier
                                        .horizontalFadingEdges(dayState, 24.dp)
                                        .keyboardCollection(
                                            dayKeyboard,
                                            state.onThisDayFiles.size,
                                            label = stringResource(Res.string.home_section_on_this_day)
                                        )
                                ) {
                                    itemsIndexed(state.onThisDayFiles, key = { _, it -> it.id }) { index, file ->
                                        Column(
                                            modifier = Modifier
                                                .keyboardCollectionItem(dayKeyboard, index)
                                                .width(112.dp)
                                                .clip(MaterialTheme.shapes.large)
                                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                                .clickable(role = Role.Button) {
                                                    onOpenFile(
                                                        file.id,
                                                        PreviewSequence(
                                                            sortField = FileSortField.DATE_ADDED,
                                                            sortDirection = SortDirection.DESCENDING
                                                        )
                                                    )
                                                }
                                                .padding(6.dp)
                                        ) {
                                            FileThumbnail(
                                                file = file,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(100.dp)
                                                    .clip(MaterialTheme.shapes.medium)
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = file.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 2.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalScrollbar(
                                    dayState,
                                    Modifier.padding(start = 16.dp, top = 6.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }

                if (state.storage.any { it.totalBytes > 0 }) {
                    item(key = "storage") {
                        Column(Modifier.animateItem()) {
                            SectionHeader(stringResource(Res.string.home_section_storage))
                            Spacer(Modifier.height(8.dp))
                            StorageCard(
                                slices = state.storage,
                                onOpenAllFiles = onOpenAllFiles,
                                onOpenCategory = onOpenCategory,
                                modifier = Modifier.focusable(
                                    enabled = LocalPlatformCapabilities.current.usesRemoteControl
                                )
                            )
                        }
                    }
                }

                item(key = "collections") {
                    Column(Modifier.animateItem()) {
                        CollectionLinks(
                            showArchived = state.showArchivedSection,
                            showHidden = state.showHiddenSection,
                            activeTransferCount = state.activeTransferCount,
                            offlineBytes = state.offlineBytes,
                            onOpenCollection = onOpenCollection,
                            onOpenTransfers = onOpenTransfers,
                            onOpenTrash = onOpenTrash
                        )
                    }
                }
            }

            VerticalScrollbar(
                homeListState,
                PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding()
                )
            )
        }
    }
}

private val AVATAR_SIZE = 32.dp

/** Deterministic decorative audio-style bars, as in the mockup's Recent Activity rows. */
@Composable
private fun DecorativeWaveform(
    seed: Int,
    modifier: Modifier = Modifier
) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    Canvas(modifier = modifier) {
        val bars = 14
        val gap = size.width / bars
        val barWidth = gap * 0.45f
        var state = seed
        for (i in 0 until bars) {
            state = state * 1103515245 + 12345
            val frac = ((state ushr 8) % 100) / 100f
            val barHeight = size.height * (0.25f + frac * 0.75f)
            val x = i * gap + (gap - barWidth) / 2f
            val y = (size.height - barHeight) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun AppsEntryCard(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Apps,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.home_apps_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(Res.string.home_apps_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
