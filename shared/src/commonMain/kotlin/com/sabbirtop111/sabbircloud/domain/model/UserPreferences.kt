package com.sabbirtop111.sabbircloud.domain.model

data class UserPreferences(
    val onboardingComplete: Boolean = false,
    val storageChatId: Long? = null,

    val autoBackupEnabled: Boolean = false,
    val instantBackupEnabled: Boolean = true,
    val startWithComputer: Boolean = true,
    val backupFolders: Set<String> = emptySet(),
    val backupWifiOnly: Boolean = false,
    val downloadDirectory: String? = null,
    val keepFolderStructure: Boolean = true,
    val autoDownloadLimitMb: Int = AutoDownload.DEFAULT_LIMIT_MB,
    val autoDownloadWifiOnly: Boolean = false,
    val backupChargingOnly: Boolean = false,
    val backupIntervalHours: Int = 24,
    val backupMaxFileSizeMb: Int = 0,

    val maxCacheSizeMb: Int = 1024,
    val trashAutoClearDays: Int = 30,

    val appLockEnabled: Boolean = false,
    val blockScreenCapture: Boolean = false,
    val autoLockTimeoutMinutes: Int = 5,
    val encryptFiles: Boolean = false,
    val deleteAfterUpload: Boolean = false,
    val encryptThumbnails: Boolean = true,
    val keyBackupCreated: Boolean = false,
    val folderOwnershipRepaired: Boolean = false,

    val theme: AppTheme = AppTheme.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val launcherIcon: LauncherIcon = LauncherIcon.PLASMA,
    val themeColor: ThemeColor? = null,
    val themeStyle: ThemeStyle = ThemeStyle.VIBRANT,
    val pureBlack: Boolean = false,
    val liquidGlass: Boolean = false,
    val liquidGlassBatterySaver: Boolean = true,
    val viewMode: ViewMode = ViewMode.GRID,
    val gridSize: Int = 3,
    val galleryViewMode: ViewMode = ViewMode.GRID,
    val galleryGridSize: Int = 3,
    val albumGridSize: Int = 3,
    val layoutDensity: LayoutDensity = LayoutDensity.COMFORTABLE,
    val showHiddenFiles: Boolean = true,
    val showArchivedFiles: Boolean = true,
    val showRecentFiles: Boolean = true,
    val linkPreviews: Boolean = true,
    val textPreviewScale: Float = 1f,

    val sortField: FileSortField = FileSortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASCENDING,
    val gallerySortField: FileSortField = FileSortField.DATE_TAKEN,
    val gallerySortDirection: SortDirection = SortDirection.DESCENDING,
    val albumSortField: FileSortField = FileSortField.DATE_TAKEN,
    val albumSortDirection: SortDirection = SortDirection.DESCENDING,
    val collectionSortField: FileSortField = FileSortField.DATE_ADDED,
    val collectionSortDirection: SortDirection = SortDirection.DESCENDING,

    val backgroundPlayback: Boolean = false,
    val resumePlayback: Boolean = true,
    val streamBeforeDownload: Boolean = true,
    val preferredAudioLanguage: String = "",
    val preferredSubtitleLanguage: String = "",

    val backupNotifications: Boolean = true,
    val failureNotifications: Boolean = true,

    val transferConcurrency: Int = 2,
    val transferRetryCount: Int = 3,
    val allowMeteredTransfers: Boolean = true,
    val debugLogging: Boolean = false,

    val updateCheckEnabled: Boolean = true,
    val lastUpdateCheckAt: Long = 0L,
    val notifiedUpdateVersion: String = "",
    val skippedUpdateVersion: String = "",

    val proxyEnabled: Boolean = false,
    val activeProxyId: String = "",
    val stripPhotoLocation: Boolean = false
,
    val showOnThisDay: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietStartMinutes: Int = 23 * 60,
    val quietEndMinutes: Int = 7 * 60,
    val backupFolderFilters: Set<String> = emptySet(),
    val keepBackgroundWatch: Boolean = false,
    val lastBackgroundCheckAt: Long = 0L
    val recentSearches: List<String> = emptyList(),
)

val UserPreferences.backupFolderFiltersMap: Map<String, BackupFolderFilter>
    get() = BackupFolderFilter.parse(backupFolderFilters)
