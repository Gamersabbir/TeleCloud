package com.sabbirtop111.sabbircloud.presentation.scaffold

import com.sabbirtop111.sabbircloud.presentation.navigation.ForegroundBus
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import kotlin.math.abs
import com.sabbirtop111.sabbircloud.presentation.navigation.TabRefreshBus
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.PointerEventPass
import com.sabbirtop111.sabbircloud.presentation.navigation.TabSwitch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass
import com.sabbirtop111.sabbircloud.core.common.NotificationDestinations
import com.sabbirtop111.sabbircloud.core.common.NotificationTarget
import com.sabbirtop111.sabbircloud.core.files.PendingShare
import com.sabbirtop111.sabbircloud.presentation.components.glass.LocalLiquidGlass
import com.sabbirtop111.sabbircloud.presentation.components.glass.glassSource
import com.sabbirtop111.sabbircloud.presentation.components.glass.rememberGlassBackdrop
import com.sabbirtop111.sabbircloud.presentation.components.enterFromSideOnly
import com.sabbirtop111.sabbircloud.presentation.files.fab.FilesFabHost
import com.sabbirtop111.sabbircloud.presentation.files.fab.FilesFabState
import com.sabbirtop111.sabbircloud.presentation.files.fab.LocalFilesFab
import com.sabbirtop111.sabbircloud.presentation.navigation.AppNavHost
import com.sabbirtop111.sabbircloud.presentation.navigation.BottomBarHeight
import com.sabbirtop111.sabbircloud.presentation.navigation.LocalBottomBarHeight
import com.sabbirtop111.sabbircloud.presentation.navigation.Route
import com.sabbirtop111.sabbircloud.presentation.navigation.TopLevelDestination
import com.sabbirtop111.sabbircloud.presentation.navigation.hasOpenNote
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import com.sabbirtop111.sabbircloud.presentation.DpRect
import com.sabbirtop111.sabbircloud.presentation.navigateTopLevel

@Composable
internal fun MainScaffold(
    pendingShare: PendingShare,
    onboardingComplete: Boolean,
    notificationTarget: NotificationTarget?,
    onTargetHandled: () -> Unit,
    onOpenDrive: suspend (Long) -> Boolean,
    onUpdateRequested: () -> Unit,
    driveMissing: Flow<Unit>
) {
    val navController = rememberNavController()

    val rootLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(rootLifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) ForegroundBus.emit()
        }
        rootLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { rootLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val tabSwitch = remember { TabSwitch() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val useRail = windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND
    )
    val isTopLevel = TopLevelDestination.entries.any { destination ->
        currentDestination.belongsTo(destination, useRail)
    }

    var lastTabClickMs by remember { mutableLongStateOf(0L) }
    var lastTabClickDest by remember { mutableStateOf<TopLevelDestination?>(null) }

    /** Returns true when this tap completes a double-tap on the active tab (refresh fired). */
    fun onTabClicked(destination: TopLevelDestination): Boolean {
        val now = System.currentTimeMillis()
        val isCurrent = currentDestination.belongsTo(destination, useRail)
        val refreshed = isCurrent && destination == lastTabClickDest &&
            now - lastTabClickMs < DOUBLE_TAP_MS
        if (refreshed) {
            TabRefreshBus.emit(destination)
        }
        if (destination == TopLevelDestination.HOME) {
            ForegroundBus.emit()
        }
        lastTabClickDest = destination
        lastTabClickMs = now
        return refreshed
    }

    val swipeTabIndex = TopLevelDestination.entries.indexOfFirst { destination ->
        currentDestination.belongsTo(destination, useRail)
    }

    val startDestination: Route = if (onboardingComplete) Route.Home else Route.Onboarding

    LaunchedEffect(Unit) {
        driveMissing.collect {
            val graphReady = withTimeoutOrNull(NAV_READY_TIMEOUT_MS.milliseconds) {
                while (navController.currentBackStackEntry == null) delay(NAV_READY_POLL_MS.milliseconds)
                true
            } == true

            if (graphReady) navController.navigate(Route.Channels)
        }
    }

    LaunchedEffect(onboardingComplete) {
        if (onboardingComplete) return@LaunchedEffect

        val graphReady = withTimeoutOrNull(NAV_READY_TIMEOUT_MS.milliseconds) {
            while (navController.currentBackStackEntry == null) delay(NAV_READY_POLL_MS.milliseconds)
            true
        } == true

        if (!graphReady) return@LaunchedEffect
        if (navController.currentDestination?.hasRoute(Route.Onboarding::class) == true) {
            return@LaunchedEffect
        }

        navController.navigate(Route.Onboarding) { popUpTo(0) { inclusive = true } }
    }

    LaunchedEffect(notificationTarget, onboardingComplete) {
        val target = notificationTarget ?: return@LaunchedEffect
        if (!onboardingComplete) return@LaunchedEffect

        val graphReady = withTimeoutOrNull(NAV_READY_TIMEOUT_MS.milliseconds) {
            while (navController.currentBackStackEntry == null) delay(NAV_READY_POLL_MS.milliseconds)
            true
        } == true

        if (!graphReady) return@LaunchedEffect

        val chatId = target.chatId

        if (chatId != null && !navController.hasOpenNote() && onOpenDrive(chatId)) {
            navController.popBackStack(Route.Home, inclusive = false)
        }

        when (target.destination) {
            NotificationDestinations.HOME -> if (!navController.hasOpenNote()) {
                navController.popBackStack(Route.Home, inclusive = false)
            }

            NotificationDestinations.TRANSFERS -> navController.navigate(Route.Transfers)
            NotificationDestinations.FILES -> navController.navigate(Route.Files())
            NotificationDestinations.NOTE -> navController.navigate(
                Route.NoteEditor(sharedText = pendingShare.text.value)
            )

            NotificationDestinations.UPDATE -> onUpdateRequested()

            else -> Unit
        }

        onTargetHandled()
    }

    val showRail = useRail && isTopLevel
    val railSide = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1 else -1

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(
                if (!useRail && isTopLevel) {
                    Modifier.pointerInput(swipeTabIndex) {
                        var firstX = 0f
                        var firstY = 0f
                        var lastX = 0f
                        var lastY = 0f

                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                firstX = offset.x
                                firstY = offset.y
                                lastX = offset.x
                                lastY = offset.y
                            },
                            onHorizontalDrag = { change, _ ->
                                lastX = change.position.x
                                lastY = change.position.y
                            },
                            onDragEnd = {
                                val dx = lastX - firstX
                                val dy = lastY - firstY
                                if (abs(dx) > 100.dp.toPx() && abs(dx) > abs(dy)) {
                                    // FB/IG style: swipe right -> previous (left) tab, swipe left -> next (right) tab.
                                    val targetIndex = swipeTabIndex + if (dx > 0) -1 else 1
                                    val target = TopLevelDestination.entries.getOrNull(targetIndex)
                                    if (target != null) {
                                        navigateTopLevel(
                                            navController,
                                            tabSwitch,
                                            swipeTabIndex,
                                            target
                                        )
                                    }
                                }
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        AnimatedVisibility(
            visible = showRail,
            enter = expandHorizontally(railSizeSpec(), expandFrom = Alignment.Start) +
                    slideInHorizontally(barSlideSpec()) { width -> railSide * width },
            exit = shrinkHorizontally(railSizeSpec(), shrinkTowards = Alignment.Start) +
                    slideOutHorizontally(barSlideSpec()) { width -> railSide * width }
        ) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.enterFromSideOnly()
            ) {
                TopLevelDestination.entries.forEach { destination ->
                    val selected =
                        currentDestination.belongsTo(destination, useRail)

                    NavigationRailItem(
                        selected = selected,
                        onClick = {
                            val refreshed = onTabClicked(destination)
                            if (!refreshed && currentDestination?.hasRoute(destination.route::class) != true) {
                                val from = TopLevelDestination.entries.indexOfFirst {
                                    currentDestination.belongsTo(it, useRail)
                                }

                                navigateTopLevel(navController, tabSwitch, from, destination)
                            }
                        },
                        icon = {
                            Icon(
                                if (selected) destination.selectedIcon else destination.icon,
                                contentDescription = stringResource(destination.labelRes)
                            )
                        },
                        label = { Text(stringResource(destination.labelRes)) }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            val navBackdrop = if (LocalLiquidGlass.current) rememberGlassBackdrop() else null
            val filesFab = remember { FilesFabState() }

            CompositionLocalProvider(
                LocalBottomBarHeight provides if (showRail) 0.dp else BottomBarHeight,
                LocalFilesFab provides filesFab
            ) {
                AppNavHost(
                    navController = navController,
                    startDestination = startDestination,
                    tabSwitch = tabSwitch,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (showRail) {
                                Modifier.consumeWindowInsets(
                                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                                        .only(WindowInsetsSides.Start)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .glassSource(navBackdrop)
,
                    verticalTabMotion = useRail
                )
            }

            if (!useRail) {
                var navSlots by remember { mutableStateOf(emptyMap<Int, DpRect>()) }

                val topLevelIndex = TopLevelDestination.entries.indexOfFirst { destination ->
                    currentDestination.belongsTo(destination, useRail)
                }
                var selectedNavIndex by remember { mutableIntStateOf(0) }
                LaunchedEffect(topLevelIndex) {
                    if (topLevelIndex >= 0) selectedNavIndex = topLevelIndex
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isTopLevel,
                    enter = slideInVertically(barSlideSpec()) { height -> height } +
                            fadeIn(tween(BAR_SLIDE_MS)),
                    exit = slideOutVertically(barSlideSpec()) { height -> height } +
                            fadeOut(tween(BAR_SLIDE_MS)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    FloatingNavigationBar(
                        backdrop = navBackdrop,
                        selectedIndex = selectedNavIndex,
                        onNavigate = { destination ->
                            val refreshed = onTabClicked(destination)
                            val currentDest = TopLevelDestination.entries.getOrNull(topLevelIndex)
                            if (!refreshed && destination != currentDest) {
                                navigateTopLevel(
                                    navController,
                                    tabSwitch,
                                    selectedNavIndex,
                                    destination
                                )
                            }
                        },
                        slots = navSlots,
                        onSlotMeasured = { index, slot ->
                            if (navSlots[index] != slot) navSlots = navSlots + (index to slot)
                        }
                    )
                }
            }

            NoticeHost(
                bottomInset = if (!useRail && isTopLevel) BottomBarHeight else 0.dp,
                backdrop = navBackdrop,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            FilesFabHost(
                state = filesFab,
                onFilesScreen = currentDestination?.hasRoute(Route.Files::class) == true,
                navigationKey = backStackEntry?.id
            )
        }
    }
}

/** One spec for both directions so the bar leaves exactly the way it arrives. */
private fun railSizeSpec() = tween<IntSize>(
    durationMillis = BAR_SLIDE_MS,
    easing = FastOutSlowInEasing
)

private fun barSlideSpec() = tween<IntOffset>(
    durationMillis = BAR_SLIDE_MS,
    easing = FastOutSlowInEasing
)

private fun NavDestination?.belongsTo(destination: TopLevelDestination, rail: Boolean): Boolean {
    if (this == null) return false
    if (hasRoute(destination.route::class)) return true

    return when (destination) {
        TopLevelDestination.GALLERY -> hasRoute(Route.GalleryAlbum::class)
        TopLevelDestination.SETTINGS -> rail && (
                hasRoute(Route.SettingsSection::class) ||
                        hasRoute(Route.Channels::class) ||
                        hasRoute(Route.Exclusions::class) ||
                        hasRoute(Route.Proxy::class)
                )

        else -> false
    }
}

private const val BAR_SLIDE_MS = 450

private const val DOUBLE_TAP_MS = 600L

private const val NAV_READY_TIMEOUT_MS = 5_000L
private const val NAV_READY_POLL_MS = 50L
