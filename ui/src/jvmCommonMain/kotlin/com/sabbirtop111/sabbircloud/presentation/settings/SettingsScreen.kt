package com.sabbirtop111.sabbircloud.presentation.settings

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import com.sabbirtop111.sabbircloud.resources.settings_search_no_results
import com.sabbirtop111.sabbircloud.resources.settings_search_hint
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextField
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.unit.dp
import com.sabbirtop111.sabbircloud.presentation.components.IconTooltip
import coil3.compose.AsyncImage
import com.sabbirtop111.sabbircloud.domain.model.AppTheme
import com.sabbirtop111.sabbircloud.presentation.components.VerticalScrollbar
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassScaffold
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarItem
import com.sabbirtop111.sabbircloud.presentation.components.glass.GlassToolbarTitle
import com.sabbirtop111.sabbircloud.presentation.components.liftedTopAppBarColors
import com.sabbirtop111.sabbircloud.presentation.components.rememberToolbarLift
import com.sabbirtop111.sabbircloud.presentation.navigation.LocalBottomBarInset
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPlatformCapabilities
import com.sabbirtop111.sabbircloud.presentation.settings.components.SectionRow
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.common_back
import com.sabbirtop111.sabbircloud.resources.settings
import com.sabbirtop111.sabbircloud.resources.settings_connected_telegram
import com.sabbirtop111.sabbircloud.resources.settings_theme
import com.sabbirtop111.sabbircloud.resources.theme_dark
import com.sabbirtop111.sabbircloud.resources.theme_light
import com.sabbirtop111.sabbircloud.resources.theme_system
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: (() -> Unit)?,
    onOpenSection: (SettingsSectionType) -> Unit,
    onOpenApps: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val lifted by rememberToolbarLift(scrollState)

    var query by remember { mutableStateOf("") }
    val searching = query.isNotBlank()

    var pendingHighlight by remember { mutableStateOf<SettingsSectionType?>(null) }
    var highlightSection by remember { mutableStateOf<SettingsSectionType?>(null) }
    val highlightAnim = remember { Animatable(0f) }
    LaunchedEffect(highlightSection) {
        val target = highlightSection ?: return@LaunchedEffect
        highlightAnim.snapTo(0.30f)
        highlightAnim.animateTo(0f, animationSpec = tween(durationMillis = 1800))
        if (highlightSection == target) highlightSection = null
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) focusManager.clearFocus()
            if (event == Lifecycle.Event.ON_RESUME) {
                val pending = pendingHighlight
                if (pending != null) {
                    pendingHighlight = null
                    highlightSection = pending
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            focusManager.clearFocus()
        }
    }

    GlassScaffold(
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle { Text(stringResource(Res.string.settings)) }
                },
                navigationIcon = {
                    onBack?.let {
                        GlassToolbarItem {
                            IconTooltip(label = stringResource(Res.string.common_back)) {
                                IconButton(onClick = it) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(Res.string.common_back)
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                Spacer(Modifier.height(padding.calculateTopPadding() + 8.dp))

                TextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    singleLine = true,
                    shape = CircleShape,
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.settings_search_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    )
                )
                Spacer(Modifier.height(16.dp))

                if (!searching) {
                state.user?.let { user ->
                    Card(
                        onClick = { onOpenSection(SettingsSectionType.ACCOUNT) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    ) {
                        val displayName = listOf(user.firstName, user.lastName)
                            .filter(String::isNotBlank)
                            .joinToString(" ")
                        val details = user.username?.let { "@$it" }
                            ?: user.phoneNumber.takeIf(String::isNotBlank)?.let { "+$it" }
                            ?: stringResource(Res.string.settings_connected_telegram)
                        val initials = displayName.split(" ")
                            .filter(String::isNotBlank)
                            .take(2)
                            .joinToString("") { it.take(1).uppercase() }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                val photoPath = user.photoPath
                                if (photoPath != null) {
                                    AsyncImage(
                                        model = photoPath,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = initials,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(Res.string.settings_theme),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AppTheme.entries.forEach { theme ->
                                val selected = state.preferences.theme == theme
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHighest
                                            }
                                        )
                                        .clickable(role = Role.Button) {
                                            viewModel.update { prefs -> prefs.copy(theme = theme) }
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when (theme) {
                                            AppTheme.LIGHT -> stringResource(Res.string.theme_light)
                                            AppTheme.DARK -> stringResource(Res.string.theme_dark)
                                            AppTheme.SYSTEM -> stringResource(Res.string.theme_system)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                }

                val capabilities = LocalPlatformCapabilities.current
                val hiddenSections = buildSet {
                    if (!capabilities.supportsAutoBackup) add(SettingsSectionType.BACKUP)
                    if (!capabilities.requiresPermissions) add(SettingsSectionType.PERMISSIONS)
                    if (!capabilities.supportsNotificationSettings) add(SettingsSectionType.NOTIFICATIONS)
                    if (!capabilities.supportsInstalledApps) add(SettingsSectionType.APPS)
                }

                val needle = query.trim()
                val visibleGroups = SECTION_GROUPS
                    .map { group ->
                        group.filterNot { it in hiddenSections }
                            .filter { section ->
                                needle.isEmpty() ||
                                    SECTION_SEARCH_LABELS[section]?.any { label ->
                                        label.contains(needle, ignoreCase = true)
                                    } == true
                            }
                    }
                    .filter { it.isNotEmpty() }

                visibleGroups
                    .forEachIndexed { index, group ->
                        if (index > 0) Spacer(Modifier.height(GROUP_GAP))
                        SettingsGroup {
                            group.forEach { section ->
                                add {
                                    SectionRow(
                                        section = section,
                                        highlightAlpha = if (section == highlightSection) {
                                            highlightAnim.value
                                        } else {
                                            0f
                                        },
                                        onClick = {
                                            if (searching) {
                                                pendingHighlight = section
                                                query = ""
                                                focusManager.clearFocus()
                                            }
                                            if (section == SettingsSectionType.APPS) {
                                                onOpenApps()
                                            } else {
                                                onOpenSection(section)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                if (searching && visibleGroups.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.settings_search_no_results),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(
                    Modifier.height(
                        24.dp + padding.calculateBottomPadding() + LocalBottomBarInset.current
                    )
                )
            }

            VerticalScrollbar(
                scrollState,
                PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding()
                )
            )
        }
    }
}

// Settings search matches both languages no matter which one the UI uses.
// Mirrors the EN (values) and BN (values-bn) section titles/subtitles.
private val SECTION_SEARCH_LABELS: Map<SettingsSectionType, List<String>> = mapOf(
    SettingsSectionType.ACCOUNT to listOf(
        "Account & Cloud Drives", "Profile, indexing, connected drives, logout",
        "অ্যাকাউন্ট ও ক্লাউড ড্রাইভ", "প্রোফাইল, ইনডেক্সিং, কানেক্টেড ড্রাইভ, লগআউট"
    ),
    SettingsSectionType.BACKUP to listOf(
        "Backup & Sync Rules", "Cloud auto-sync, background schedules",
        "ব্যাকআপ ও সিঙ্ক নিয়ম", "ক্লাউড অটো-সিঙ্ক, ব্যাকগ্রাউন্ড সময়সূচী"
    ),
    SettingsSectionType.STORAGE to listOf(
        "Storage & Cache", "Storage analytics, clear cache",
        "স্টোরেজ ও ক্যাশ", "স্টোরেজ বিশ্লেষণ, ক্যাশ পরিষ্কার"
    ),
    SettingsSectionType.APPS to listOf(
        "Apps", "Installed apps, info and APK sharing",
        "অ্যাপস", "ইনস্টল করা অ্যাপ, তথ্য এবং APK শেয়ারিং"
    ),
    SettingsSectionType.PERMISSIONS to listOf(
        "Permissions", "Storage, notifications, battery",
        "অনুমতি", "স্টোরেজ, নোটিফিকেশন, ব্যাটারি"
    ),
    SettingsSectionType.SECURITY to listOf(
        "Security & Encryption", "App lock, encryption keys",
        "নিরাপত্তা ও এনক্রিপশন", "অ্যাপ লক, এনক্রিপশন কী"
    ),
    SettingsSectionType.APPEARANCE to listOf(
        "Interface & Appearance", "Themes, grid sizes, font scaling", "language",
        "ইন্টারফেস ও চেহারা", "থিম, গ্রিড সাইজ, ফন্ট স্কেলিং", "ভাষা"
    ),
    SettingsSectionType.PLAYBACK to listOf(
        "Media Playback & Player", "Streaming quality, player controls",
        "মিডিয়া প্লেব্যাক ও প্লেয়ার", "স্ট্রিমিং কোয়ালিটি, প্লেয়ার কন্ট্রোল"
    ),
    SettingsSectionType.NOTIFICATIONS to listOf(
        "Notifications & Alerts", "Backup status, push settings",
        "নোটিফিকেশন ও সতর্কতা", "ব্যাকআপ স্ট্যাটাস, পুশ সেটিংস"
    ),
    SettingsSectionType.ADVANCED to listOf(
        "Advanced", "Proxy, transfers, debugging",
        "উন্নত", "প্রক্সি, ট্রান্সফার, ডিবাগিং"
    ),
    SettingsSectionType.ABOUT to listOf(
        "Support & About", "Version, update checker, GitHub links",
        "সাপোর্ট ও সম্পর্কে", "সংস্করণ, আপডেট চেকার, GitHub লিংক"
    )
)

private val SECTION_GROUPS = listOf(
    listOf(SettingsSectionType.ACCOUNT, SettingsSectionType.BACKUP, SettingsSectionType.STORAGE),
    listOf(
        SettingsSectionType.APPEARANCE,
        SettingsSectionType.PLAYBACK,
        SettingsSectionType.NOTIFICATIONS
    ),
    listOf(
        SettingsSectionType.SECURITY,
        SettingsSectionType.APPS,
        SettingsSectionType.PERMISSIONS,
        SettingsSectionType.ADVANCED
    ),
    listOf(SettingsSectionType.ABOUT)
)

private val GROUP_GAP = 16.dp
