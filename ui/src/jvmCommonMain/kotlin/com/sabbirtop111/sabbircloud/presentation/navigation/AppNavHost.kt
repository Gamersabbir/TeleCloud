package com.sabbirtop111.sabbircloud.presentation.navigation

import com.sabbirtop111.sabbircloud.presentation.localstorage.LocalStorageScreen
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import org.jetbrains.compose.resources.stringResource
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.sabbirtop111.sabbircloud.resources.Res
import com.sabbirtop111.sabbircloud.resources.album_not_in_folder
import com.sabbirtop111.sabbircloud.resources.collection_favorites_title
import com.sabbirtop111.sabbircloud.presentation.channels.ChannelsScreen
import com.sabbirtop111.sabbircloud.presentation.collection.CollectionScreen
import com.sabbirtop111.sabbircloud.presentation.files.FilesScreen
import com.sabbirtop111.sabbircloud.presentation.gallery.GalleryScreen
import com.sabbirtop111.sabbircloud.presentation.home.HomeScreen
import com.sabbirtop111.sabbircloud.presentation.navigateTopLevel
import com.sabbirtop111.sabbircloud.presentation.platform.LocalPlatformScreens
import com.sabbirtop111.sabbircloud.presentation.navigation.NavigationTransitions.isPeerSwitch
import com.sabbirtop111.sabbircloud.presentation.navigation.NavigationTransitions.isPreview
import com.sabbirtop111.sabbircloud.presentation.navigation.NavigationTransitions.movesForward
import com.sabbirtop111.sabbircloud.presentation.note.NoteEditorScreen
import com.sabbirtop111.sabbircloud.presentation.onboarding.OnboardingScreen
import com.sabbirtop111.sabbircloud.presentation.search.SearchScreen
import com.sabbirtop111.sabbircloud.presentation.proxy.ProxyScreen
import com.sabbirtop111.sabbircloud.presentation.settings.ExclusionsScreen
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsScreen
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsSectionScreen
import com.sabbirtop111.sabbircloud.presentation.settings.SettingsSectionType
import com.sabbirtop111.sabbircloud.presentation.transfers.TransfersScreen
import com.sabbirtop111.sabbircloud.presentation.trash.TrashScreen
import com.sabbirtop111.sabbircloud.presentation.apps.AppsScreen
import com.sabbirtop111.sabbircloud.presentation.vault.VaultScreen
import com.sabbirtop111.sabbircloud.presentation.storage.LargestFilesScreen
import com.sabbirtop111.sabbircloud.presentation.storage.DuplicatesScreen
import com.sabbirtop111.sabbircloud.presentation.navigation.components.UnderBottomBar

@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: Route,
    tabSwitch: TabSwitch,
    modifier: Modifier = Modifier,
    verticalTabMotion: Boolean = false
) {
    val currentEntry by navController.currentBackStackEntryAsState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    LaunchedEffect(currentEntry) { tabSwitch.end() }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        val tab = tabSwitch.forward

        when {
            tab != null -> tabEnterFor(verticalTabMotion, tab, rtl)
            isPeerSwitch() -> tabEnterFor(verticalTabMotion, movesForward(), rtl)
            else -> NavigationTransitions.sharedAxisEnter(forward = false, rtl = rtl)
        }
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        val tab = tabSwitch.forward

        when {
            tab != null -> tabExitFor(verticalTabMotion, tab, rtl)
            isPeerSwitch() -> tabExitFor(verticalTabMotion, movesForward(), rtl)
            else -> NavigationTransitions.sharedAxisExit(forward = false, rtl = rtl)
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = {
            val tab = tabSwitch.forward

            when {
                tab != null -> tabEnterFor(verticalTabMotion, tab, rtl)
                isPeerSwitch() -> tabEnterFor(verticalTabMotion, movesForward(), rtl)
                else -> NavigationTransitions.sharedAxisEnter(forward = true, rtl = rtl)
            }
        },
        exitTransition = {
            val tab = tabSwitch.forward

            when {
                tab != null -> tabExitFor(verticalTabMotion, tab, rtl)
                isPeerSwitch() -> tabExitFor(verticalTabMotion, movesForward(), rtl)
                else -> NavigationTransitions.sharedAxisExit(forward = true, rtl = rtl)
            }
        },
        popEnterTransition = popEnter,
        popExitTransition = popExit,
        predictivePopEnterTransition = {
            if (targetState.isPreview()) NavigationTransitions.fadeThroughEnter() else popEnter()
        },
        predictivePopExitTransition = {
            if (initialState.isPreview()) NavigationTransitions.previewExit() else popExit()
        }
    ) {
        composable<Route.Onboarding> {
            OnboardingScreen(
                onOpenProxy = { navController.navigateOnce(Route.Proxy) },
                onFinished = {
                    navController.navigateOnce(Route.Home) {
                        popUpTo(Route.Onboarding) { inclusive = true }
                    }
                }
            )
        }

        composable<Route.Home> {
            UnderBottomBar {
                HomeScreen(
                    onOpenFile = { id, sequence ->
                        navController.navigateOnce(sequence.routeFor(id))
                    },
                    onOpenFolder = { navController.navigateOnce(Route.Files(it)) },
                    onOpenTransfers = { navController.navigateOnce(Route.Transfers) },
                    onOpenTrash = { navController.navigateOnce(Route.Trash) },
                    onOpenChannels = { navController.navigateOnce(Route.Channels) },
                    onOpenCollection = { navController.navigateOnce(Route.Collection(it.name)) },
                    onOpenAllFiles = {
                        navigateTopLevel(
                            navController,
                            tabSwitch,
                            TopLevelDestination.HOME.ordinal,
                            TopLevelDestination.FILES
                        )
                    },
                    onOpenCategory = { navController.navigateOnce(Route.Search(it.name)) },
                    onOpenBackupSettings = {
                        navController.navigateOnce(
                            Route.SettingsSection(SettingsSectionType.BACKUP.name)
                        )
                    },
                    onOpenSecuritySettings = {
                        navController.navigateOnce(
                            Route.SettingsSection(SettingsSectionType.SECURITY.name)
                        )
                    },
                    onOpenVault = { navController.navigateOnce(Route.Vault) },
                    onOpenSearch = { query ->
                        navController.navigateOnce(
                            Route.Search(query = query.takeIf { it.isNotBlank() })
                        )
                    },
                    onOpenApps = { navController.navigateOnce(Route.Apps) }
                )
            }
        }

        composable<Route.Files> { entry ->
            UnderBottomBar {
                val filesRoute = entry.toRoute<Route.Files>()
                val isRoot = filesRoute.folderId == null

                FilesScreen(
                    focusFileId = filesRoute.focusFileId,
                    onOpenFolder = { navController.navigateOnce(Route.Files(it)) },
                    onOpenCrumb = { folderId ->
                        val route = Route.Files(folderId)
                        if (!navController.popBackStack(route, inclusive = false)) {
                            navController.navigateOnce(route)
                        }
                    },
                    onOpenFile = { id, sequence ->
                        navController.navigateOnce(sequence.routeFor(id))
                    },
                    onOpenSearch = { folderId -> navController.navigateOnce(Route.Search(folderId = folderId)) },
                    onNewNote = { folderId ->
                        navController.navigateOnce(Route.NoteEditor(folderId = folderId))
                    },
                    onEditNote = { fileId, title ->
                        navController.navigateOnce(
                            Route.NoteEditor(fileId = fileId, title = title)
                        )
                    },
                    onBack = if (isRoot) null else ({ navController.popBackStackOnce() }),
                    onReplaceFolder = { survivorId ->
                        navController.navigate(Route.Files(survivorId)) {
                            popUpTo(filesRoute) { inclusive = true }
                        }
                    },
                    onOpenCategory = { navController.navigateOnce(Route.Search(it.name)) },
                    onOpenLocalStorage = { navController.navigateOnce(Route.LocalStorage) },
                    onOpenVault = { navController.navigateOnce(Route.Trash) },
                    onOpenGallery = { navController.navigateOnce(Route.Gallery) }
                )
            }
        }

        composable<Route.Gallery> {
            UnderBottomBar {
                val unfiledAlbumName = stringResource(Res.string.album_not_in_folder)
                val favoritesAlbumName = stringResource(Res.string.collection_favorites_title)

                GalleryScreen(
                    onOpenFile = { id, sequence ->
                        navController.navigateOnce(sequence.routeFor(id))
                    },
                    onOpenAlbum = { album ->
                        navController.navigateOnce(
                            Route.GalleryAlbum(
                                folderId = album.folderId,
                                title = if (album.favorites) favoritesAlbumName else album.name ?: unfiledAlbumName,
                                favorites = album.favorites
                            )
                        )
                    },
                    onOpenFolder = { folderId, fileId ->
                        navController.navigateOnce(Route.Files(folderId, fileId))
                    },
                    onOpenSearch = { navController.navigateOnce(Route.Search()) }
                )
            }
        }

        composable<Route.GalleryAlbum> {
            UnderBottomBar {
                GalleryScreen(
                    onOpenFile = { id, sequence ->
                        navController.navigateOnce(sequence.routeFor(id))
                    },
                    onOpenFolder = { folderId, fileId ->
                        navController.navigateOnce(Route.Files(folderId, fileId))
                    },
                    onBack = { navController.popBackStackOnce() },
                    onOpenSearch = { navController.navigateOnce(Route.Search()) }
                )
            }
        }

        composable<Route.Preview>(
            enterTransition = { NavigationTransitions.previewEnter() },
            exitTransition = { NavigationTransitions.fadeThroughExit() },
            popEnterTransition = { NavigationTransitions.fadeThroughEnter() },
            popExitTransition = { NavigationTransitions.previewExit() }
        ) {
            LocalPlatformScreens.current.Preview(
                onBack = { navController.popBackStackOnce() },
                onEditNote = { fileId, title ->
                    navController.navigateOnce(
                        Route.NoteEditor(fileId = fileId, title = title)
                    )
                }
            )
        }

        composable<Route.Transfers> {
            TransfersScreen(onBack = { navController.popBackStackOnce() })
        }

        composable<Route.Search> {
            SearchScreen(
                onBack = { navController.popBackStackOnce() },
                onOpenFile = { id, sequence ->
                    navController.navigateOnce(sequence.routeFor(id))
                },
                onOpenFolder = { folderId, fileId ->
                    navController.navigateOnce(Route.Files(folderId, fileId))
                }
            )
        }

        composable<Route.Collection> {
            CollectionScreen(
                onBack = { navController.popBackStackOnce() },
                onOpenFile = { id, sequence ->
                    navController.navigateOnce(sequence.routeFor(id))
                },
                onOpenFolder = { navController.navigateOnce(Route.Files(it)) }
            )
        }

        composable<Route.NoteEditor> {
            NoteEditorScreen(onBack = { navController.popBackStackOnce() })
        }

        composable<Route.Channels> {
            ChannelsScreen(onBack = { navController.popBackStackOnce() })
        }

        composable<Route.Trash> {
            TrashScreen(onBack = { navController.popBackStackOnce() })
        }

        composable<Route.Apps> {
            AppsScreen(onBack = { navController.popBackStackOnce() })
        }

        composable<Route.Vault> {
            VaultScreen(onBack = { navController.popBackStackOnce() })
        }

        composable<Route.Settings> {
            UnderBottomBar {
                SettingsScreen(
                    onBack = null,
                    onOpenSection = { section ->
                        navController.navigateOnce(Route.SettingsSection(section.name))
                    },
                    onOpenApps = { navController.navigateOnce(Route.Apps) }
                )
            }
        }

        composable<Route.SettingsSection> { entry ->
            val route = entry.toRoute<Route.SettingsSection>()
            val section = SettingsSectionType.entries
                .firstOrNull { it.name == route.section }
                ?: SettingsSectionType.ACCOUNT

            SettingsSectionScreen(
                section = section,
                onOpenChannels = { navController.navigateOnce(Route.Channels) },
                onBack = { navController.popBackStackOnce() },
                onOpenExclusions = { navController.navigateOnce(Route.Exclusions) },
                onOpenProxy = { navController.navigateOnce(Route.Proxy) },
                onOpenLargestFiles = { navController.navigateOnce(Route.LargestFiles) },
                onOpenDuplicates = { navController.navigateOnce(Route.DuplicateFinder) },
                onLoggedOut = {
                    navController.navigateOnce(Route.Onboarding) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable<Route.Exclusions> {
            ExclusionsScreen(onBack = { navController.popBackStackOnce() })
        }

        composable<Route.Proxy> {
            ProxyScreen(onBack = { navController.popBackStackOnce() })
        }

        composable<Route.LargestFiles> {
            LargestFilesScreen(
                onBack = { navController.popBackStackOnce() },
                onOpenFile = { id -> navController.navigateOnce(Route.Preview(fileId = id)) }
            )
        }

        composable<Route.LocalStorage> {
            LocalStorageScreen(
                onBack = { navController.popBackStackOnce() }
            )
        }

        composable<Route.DuplicateFinder> {
            DuplicatesScreen(
                onBack = { navController.popBackStackOnce() },
                onOpenFile = { id -> navController.navigateOnce(Route.Preview(fileId = id)) }
            )
        }
    }
}

private fun tabEnterFor(vertical: Boolean, forward: Boolean, rtl: Boolean) =
    if (vertical) NavigationTransitions.tabEnterVertical(forward)
    else NavigationTransitions.tabEnter(forward, rtl)

private fun tabExitFor(vertical: Boolean, forward: Boolean, rtl: Boolean) =
    if (vertical) NavigationTransitions.tabExitVertical(forward)
    else NavigationTransitions.tabExit(forward, rtl)
