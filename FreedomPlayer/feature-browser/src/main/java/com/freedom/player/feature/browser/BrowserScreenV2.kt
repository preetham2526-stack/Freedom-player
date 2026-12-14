@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.freedom.player.feature.browser

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.FolderIcon
import com.freedom.player.feature.networkstorage.NetworkStorageManager
import com.freedom.player.feature.networkstorage.ui.NetworkStorageScreen
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.freedom.player.core.data.BrowserStartupPrefs
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.WatchState
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.network.fcast.FCastController
import com.freedom.player.core.data.AppSettings
import android.content.ClipboardManager
import android.content.ClipData
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

/**
 * Folder Browser Screen V2 — Complete Fossify-inspired experience:
 * - Multi-volume support (Internal Storage, SD Cards, USB OTG drives)
 * - Independent column count control for folders and video files
 * - Multi-selection mode on long-press with top action bar and circular checkmarks
 * - Real file actions (Rename, Delete, Properties, Copy/Move to, Share)
 * - 16:9 thumbnails via ThumbnailEngine with red "NEW" and duration badges
 * - Red unplayed badges on folders with white text
 * - Change view type (Grid / List) & Group By (None, Date, Duration, Size)
 * - Permanent FAB (accent blue when last played exists, neutral otherwise)
 * - Left edge swipe gesture to open Hamburger Menu
 * - Pure Zero-Bloat Compose Foundation architecture
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BrowserScreenV2(
    folders: List<MediaFolder>,
    onOpenSettings: () -> Unit,
    onPlayVideo: (title: String, path: String?, mediaId: Long, dateModifiedMs: Long, isPortrait: Boolean) -> Unit,
    onPlayBookmark: (title: String, path: String, positionMs: Long, mediaId: Long, dateModifiedMs: Long, isPortrait: Boolean) -> Unit = { title, path, _, mediaId, dateModifiedMs, isPortrait ->
        onPlayVideo(title, path, mediaId, dateModifiedMs, isPortrait)
    },
    modifier: Modifier = Modifier,
    castController: FCastController? = null,
    onReturnToPlayer: (() -> Unit)? = null,
    onSettingsUpdated: ((AppSettings) -> Unit)? = null,
    initialSettings: AppSettings? = null,
    initialStartupPrefs: BrowserStartupPrefs? = null,
    isMiniPlayerVisible: Boolean = false,
    onBottomNavVisibilityChanged: ((Boolean) -> Unit)? = null,
    onPlayYouTubeVideo: ((com.freedom.player.core.network.youtube.YouTubeResolvedVideo) -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val repo = remember { MediaStoreRepository(context) }
    val libraryStore = remember { MediaLibraryStore(context) }
    var appSettings by remember { mutableStateOf(initialSettings ?: libraryStore.getInitialAppSettings()) }
    LaunchedEffect(initialSettings) {
        if (initialSettings != null) {
            appSettings = initialSettings
        }
    }
    val thumbEngine = remember { ThumbnailEngine(context) }.apply {
        framePositionPercent = appSettings.thumbnailFramePosition
    }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    fun triggerSelectionHaptic() {
        if (appSettings.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    // Navigation state — persisted synchronously via libraryStore fastPrefs to avoid bundle serialization crashes
    val savedFolder = remember { initialStartupPrefs?.activeBrowserFolder ?: libraryStore.getActiveBrowserFolder() }
    var currentFolderId by remember { mutableStateOf(savedFolder.first) }
    var currentFolderName by remember { mutableStateOf(savedFolder.second) }
    var currentFolderRelativePath by remember { mutableStateOf(savedFolder.third) }
    var currentFolderStorageLabel by remember { mutableStateOf<String?>(null) }
    var currentFolderVideoCount by remember { mutableStateOf(0) }
    var isFreshFolderEntry by remember { mutableStateOf(false) }
    var explicitHighlightVideoPath by remember { mutableStateOf<String?>(null) }
    val globalSearchListState = rememberPersistedLazyListState("globalSearchList")
    val globalSearchGridState = rememberPersistedLazyGridState("globalSearchGrid")
    val folderListState = rememberPersistedLazyListState("folderList")
    val folderGridState = rememberPersistedLazyGridState("folderGrid")
    val videoListState = rememberPersistedLazyListState("videoList_${currentFolderId ?: "null"}")
    val videoGridState = rememberPersistedLazyGridState("videoGrid_${currentFolderId ?: "null"}")

    // MX Player-style PauseOnScroll coordinator:
    // When the user is actively dragging, flinging, or scrubbing the fast-scrollbar,
    // background thumbnail decoding is paused to allocate 100% CPU/GPU throughput to 60fps scrolling.
    val isListOrGridScrolling by remember {
        derivedStateOf {
            videoGridState.isScrollInProgress ||
            videoListState.isScrollInProgress ||
            folderGridState.isScrollInProgress ||
            folderListState.isScrollInProgress ||
            globalSearchGridState.isScrollInProgress ||
            globalSearchListState.isScrollInProgress
        }
    }

    LaunchedEffect(isListOrGridScrolling) {
        ThumbnailEngine.isPaused = isListOrGridScrolling
    }


    LaunchedEffect(currentFolderId, currentFolderName, currentFolderRelativePath) {
        libraryStore.setActiveBrowserFolder(currentFolderId, currentFolderName, currentFolderRelativePath)
    }

    val networkStorageManager = remember { NetworkStorageManager.getInstance(context) }
    val networkProfiles by networkStorageManager.profiles.collectAsState()

    val defaultTabsOrder = listOf("local", "network", "recent", "playlist", "search", "settings")
    val orderTabs = remember(appSettings.bottomNavTabsOrder) {
        val parsed = appSettings.bottomNavTabsOrder.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val combined = parsed + defaultTabsOrder.filter { it !in parsed }
        combined.distinct()
    }
    val enabledTabs = remember(appSettings.bottomNavTabsEnabled) {
        val parsed = appSettings.bottomNavTabsEnabled.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        parsed.toSet()
    }
    val visibleRibbonTabs = remember(orderTabs, enabledTabs) {
        val visible = orderTabs.filter { it in enabledTabs }
        if ("local" !in visible) listOf("local") + visible else visible
    }
    val contentPages = remember(visibleRibbonTabs) {
        val pages = visibleRibbonTabs.filter { it != "settings" && it != "search" }
        if (pages.isEmpty()) listOf("local") else pages
    }
    val initialBrowserTab = remember(contentPages) {
        (initialStartupPrefs?.activeBrowserTab ?: libraryStore.getActiveBrowserTab())
            .coerceIn(0, (contentPages.size - 1).coerceAtLeast(0))
    }
    val pagerState = rememberPagerState(
        initialPage = initialBrowserTab,
        pageCount = { contentPages.size.coerceAtLeast(1) }
    )

    LaunchedEffect(contentPages.size) {
        if (pagerState.currentPage >= contentPages.size) {
            pagerState.scrollToPage(0)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        libraryStore.setActiveBrowserTab(pagerState.currentPage)
    }

    val folderVideosCache = remember { android.util.LruCache<String, List<MediaFile>>(16) }
    var folderVideos by remember { mutableStateOf<List<MediaFile>>(emptyList()) }
    var isLoadingVideos by remember { mutableStateOf(false) }

    // Search query & focus controller
    var searchQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var searchFocusTrigger by remember { mutableStateOf(0L) }
    var isSearchActiveInFolder by remember(currentFolderId) { mutableStateOf(false) }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }

    LaunchedEffect(searchFocusTrigger) {
        if (searchFocusTrigger > 0L) {
            kotlinx.coroutines.delay(120)
            try {
                searchFocusRequester.requestFocus()
                keyboardController?.show()
            } catch (e: Exception) {
                // FocusRequester may not be in composition if view transition is occurring
            }
        }
    }

    // Folder screen view type (Grid vs List, independent from video view type)
    var folderIsListView by remember {
        mutableStateOf(initialStartupPrefs?.folderIsListView ?: libraryStore.getFolderViewTypeSync())
    }

    // Global default video view type (Grid vs List)
    var globalVideoIsListView by remember {
        mutableStateOf(initialStartupPrefs?.globalVideoIsListView ?: libraryStore.getGlobalVideoViewTypeSync())
    }

    // Per-folder video view type overrides (folderId -> isListView)
    var perFolderViewTypeMap by remember {
        mutableStateOf(initialStartupPrefs?.perFolderViewTypeMap ?: libraryStore.getPerFolderViewTypeMapSync())
    }

    // Active view type for the current folder
    val currentFolderViewTypePref = remember(currentFolderId, perFolderViewTypeMap, globalVideoIsListView) {
        val folderPref = currentFolderId?.let { perFolderViewTypeMap[it] }
        if (folderPref != null) {
            folderPref to true
        } else {
            globalVideoIsListView to false
        }
    }
    val activeVideoIsListView = currentFolderViewTypePref.first
    val isCurrentFolderCustomViewType = currentFolderViewTypePref.second

    // Active view type based on current view (folders vs videos)
    val isListView = if (currentFolderId == null) folderIsListView else activeVideoIsListView


    // Group By state with decoupled Folder and Video settings + fast persistence
    val initialFolderGroup = remember { initialStartupPrefs?.folderGroupBy ?: libraryStore.getFolderGroupBySync() }
    var folderGroupByOption by remember {
        mutableStateOf(initialFolderGroup.first)
    }
    var folderGroupByAscending by remember {
        mutableStateOf(initialFolderGroup.second)
    }
    val initialGlobalVideoGroup = remember { initialStartupPrefs?.globalVideoGroupBy ?: libraryStore.getGlobalVideoGroupBySync() }
    var globalVideoGroupByOption by remember {
        mutableStateOf(initialGlobalVideoGroup.first)
    }
    var globalVideoGroupByAscending by remember {
        mutableStateOf(initialGlobalVideoGroup.second)
    }
    var perFolderGroupMap by remember {
        mutableStateOf(initialStartupPrefs?.perFolderGroupMap ?: libraryStore.getPerFolderGroupMapSync())
    }

    // Active video group by preference: resolves folder-specific override, fallback to global video group by
    val currentFolderGroupPref = remember(currentFolderId, perFolderGroupMap, globalVideoGroupByOption, globalVideoGroupByAscending) {
        if (currentFolderId != null) {
            val pref = perFolderGroupMap[currentFolderId]
            if (pref != null) (pref.groupBy to pref.ascending) to true
            else (globalVideoGroupByOption to globalVideoGroupByAscending) to false
        } else {
            (globalVideoGroupByOption to globalVideoGroupByAscending) to false
        }
    }
    val activeVideoGroupByOption = currentFolderGroupPref.first.first
    val activeVideoGroupByAscending = currentFolderGroupPref.first.second
    val isCurrentFolderCustomGroup = currentFolderGroupPref.second


    // Column counts (Independent for folders vs videos, with per-folder overrides)
    var folderColumnCount by remember { mutableStateOf(initialStartupPrefs?.folderColumnCount ?: libraryStore.getFolderColumnCountSync()) }
    var globalVideoColumnCount by remember { mutableStateOf(initialStartupPrefs?.globalVideoColumnCount ?: libraryStore.getGlobalVideoColumnCountSync()) }
    var perFolderColumnCountMap by remember { mutableStateOf(initialStartupPrefs?.perFolderColumnCountMap ?: libraryStore.getPerFolderColumnCountMapSync()) }

    val currentFolderColumnCountPref = remember(currentFolderId, perFolderColumnCountMap, globalVideoColumnCount) {
        val folderOverride = currentFolderId?.let { perFolderColumnCountMap[it] }
        if (folderOverride != null) {
            folderOverride to true
        } else {
            globalVideoColumnCount to false
        }
    }
    val activeVideoColumnCount = currentFolderColumnCountPref.first
    val isCurrentFolderCustomColumnCount = currentFolderColumnCountPref.second

    // Folder list sorting state (independent from video sorting)
    val initialFolderSort = remember { initialStartupPrefs?.folderSort ?: libraryStore.getFolderSortSync() }
    var folderSortModeName by remember {
        mutableStateOf(initialFolderSort.first)
    }
    val folderSortMode = remember(folderSortModeName) {
        runCatching { SortMode.valueOf(folderSortModeName) }.getOrDefault(SortMode.Title)
    }
    var folderSortAscending by remember {
        mutableStateOf(initialFolderSort.second)
    }

    // Global default video sorting state
    val initialGlobalVideoSort = remember { initialStartupPrefs?.globalVideoSort ?: libraryStore.getGlobalVideoSortSync() }
    var globalVideoSortModeName by remember {
        mutableStateOf(initialGlobalVideoSort.first)
    }
    var globalVideoSortAscending by remember {
        mutableStateOf(initialGlobalVideoSort.second)
    }

    // Per-folder video sorting overrides (folderId -> FolderSortPref)
    var perFolderSortMap by remember {
        mutableStateOf(initialStartupPrefs?.perFolderSortMap ?: libraryStore.getPerFolderSortMapSync())
    }

    // Active video sort for the current folder
    val currentFolderSortPref = remember(currentFolderId, perFolderSortMap, globalVideoSortModeName, globalVideoSortAscending) {
        val folderPref = currentFolderId?.let { perFolderSortMap[it] }
        if (folderPref != null) {
            val mode = runCatching { SortMode.valueOf(folderPref.sortMode) }.getOrDefault(SortMode.Title)
            Triple(mode, folderPref.sortAscending, true)
        } else {
            val mode = runCatching { SortMode.valueOf(globalVideoSortModeName) }.getOrDefault(SortMode.Title)
            Triple(mode, globalVideoSortAscending, false)
        }
    }
    val activeVideoSortMode = currentFolderSortPref.first
    val activeVideoSortAscending = currentFolderSortPref.second
    val isCurrentFolderCustomSort = currentFolderSortPref.third

    // Unplayed counts per folder: keyed by folder.id. Initialized synchronously from fastPrefs for 0ms cold start.
    var unplayedCounts by remember { mutableStateOf<Map<String, Int>>(initialStartupPrefs?.unplayedCounts ?: libraryStore.getFastUnplayedCounts()) }
    val watchStates by libraryStore.watchStatesFlow.collectAsState()

    // Last played for FAB, folder highlighting, and video blue title designation
    val liveLastPlayed by libraryStore.lastPlayedFlow.collectAsState()
    var lastPlayedPath by remember { mutableStateOf<String?>(if (initialStartupPrefs != null) initialStartupPrefs.lastPlayedPath else libraryStore.getFastLastPlayedPath()) }
    var lastPlayedTitle by remember { mutableStateOf<String?>(if (initialStartupPrefs != null) initialStartupPrefs.lastPlayedTitle else libraryStore.getFastLastPlayedTitle()) }
    var lastPlayedFolderId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(liveLastPlayed) {
        val live = liveLastPlayed
        if (live != null) {
            lastPlayedPath = live.mediaPath
            lastPlayedTitle = live.title
            withContext(Dispatchers.IO) {
                val matched = repo.getFolderIdForPath(live.mediaPath)
                withContext(Dispatchers.Main) {
                    lastPlayedFolderId = matched
                }
            }
        }
    }

    // Multi-Selection State (in-memory)
    var selectionMode by remember { mutableStateOf(false) }
    var selectedFolderIds by remember { mutableStateOf(setOf<String>()) }
    var selectedVideoIds by remember { mutableStateOf(setOf<Long>()) }

    // Hamburger menu drawer overlay and associated dialogs
    var showHamburgerMenu by remember { mutableStateOf(false) }

    // App settings and privacy (Single Source of Truth: NetworkPrivacyGate)
    val privacyModeEnabled by com.freedom.player.core.network.NetworkPrivacyGate.isPrivacyMode.collectAsState()
    var favoriteFolderIds by remember { mutableStateOf(setOf<String>()) }
    var favoriteFilePaths by remember { mutableStateOf(setOf<String>()) }

    // Global video search results (when searching on root screen)
    var searchGlobalVideos by remember { mutableStateOf<List<MediaFile>>(emptyList()) }
    var isSearchingVideos by remember { mutableStateOf(false) }

    // Floating Copy/Move progress window state

    // Dialogs & Background operation state
    val dialogsState = remember { BrowserDialogsState() }
    val copyMoveState = remember { BrowserCopyMoveState() }

    // Refresh trigger for data updates
    var refreshKey by remember { mutableIntStateOf(0) }

    val pullRefreshOffset = remember { Animatable(0f) }
    val nestedScrollConnection = remember(appSettings.refreshMethod) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.Drag && available.y < 0 && pullRefreshOffset.value > 0f) {
                    val newOffset = (pullRefreshOffset.value + available.y).coerceAtLeast(0f)
                    val consumed = pullRefreshOffset.value - newOffset
                    scope.launch { pullRefreshOffset.snapTo(newOffset) }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val allowPull = appSettings.refreshMethod == "BOTH" || appSettings.refreshMethod == "PULL_TO_REFRESH"
                if (allowPull && source == NestedScrollSource.Drag && available.y > 0) {
                    val newOffset = (pullRefreshOffset.value + available.y * 0.45f).coerceAtMost(200f)
                    val consumedY = newOffset - pullRefreshOffset.value
                    scope.launch { pullRefreshOffset.snapTo(newOffset) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullRefreshOffset.value >= 100f) {
                    triggerSelectionHaptic()
                    refreshKey++
                    Toast.makeText(context, "Library refreshed", Toast.LENGTH_SHORT).show()
                }
                pullRefreshOffset.animateTo(0f)
                return Velocity.Zero
            }
        }
    }

    var hasPromptedAllFilesOnLaunch by remember { mutableStateOf(false) }

    fun requireAllFilesAccess(action: () -> Unit) {
        if (StoragePermissionHelper.hasAllFilesAccess(context)) {
            action()
        } else {
            dialogsState.pendingActionAfterPermission = action
            dialogsState.showAllFilesPermissionDialog = true
        }
    }

    LaunchedEffect(Unit) {
        if (!StoragePermissionHelper.hasAllFilesAccess(context) && !hasPromptedAllFilesOnLaunch) {
            hasPromptedAllFilesOnLaunch = true
            dialogsState.showAllFilesPermissionDialog = true
        }
    }

    // Automatically detect when user returns from Android Settings after granting permission
    val lifecycleOwner = LocalLifecycleOwner.current
    var skipInitialBrowserOnResume by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val isColdOnResume = skipInitialBrowserOnResume
                skipInitialBrowserOnResume = false
                if (isColdOnResume) {
                    return@LifecycleEventObserver
                }
                var handledPermission = false
                if (StoragePermissionHelper.hasAllFilesAccess(context)) {
                    if (dialogsState.showAllFilesPermissionDialog) {
                        dialogsState.showAllFilesPermissionDialog = false
                    }
                    val pending = dialogsState.pendingActionAfterPermission
                    if (pending != null) {
                        dialogsState.pendingActionAfterPermission = null
                        pending.invoke()
                        handledPermission = true
                        refreshKey++
                    }
                }
                val latestSettings = libraryStore.getInitialAppSettings()
                if (latestSettings != appSettings) {
                    appSettings = latestSettings
                    thumbEngine.framePositionPercent = latestSettings.thumbnailFramePosition
                }
                folderIsListView = libraryStore.getFolderViewTypeSync()
                globalVideoIsListView = libraryStore.getGlobalVideoViewTypeSync()
                folderColumnCount = libraryStore.getFolderColumnCountSync()
                globalVideoColumnCount = libraryStore.getGlobalVideoColumnCountSync()
                val (fMode, fAsc) = libraryStore.getFolderSortSync()
                folderSortModeName = fMode
                folderSortAscending = fAsc
                val (gMode, gAsc) = libraryStore.getGlobalVideoSortSync()
                globalVideoSortModeName = gMode
                globalVideoSortAscending = gAsc
                val (fGrp, fGrpAsc) = libraryStore.getFolderGroupBySync()
                folderGroupByOption = fGrp
                folderGroupByAscending = fGrpAsc
                val (gGrp, gGrpAsc) = libraryStore.getGlobalVideoGroupBySync()
                globalVideoGroupByOption = gGrp
                globalVideoGroupByAscending = gGrpAsc
                perFolderSortMap = libraryStore.getPerFolderSortMapSync()
                perFolderViewTypeMap = libraryStore.getPerFolderViewTypeMapSync()
                perFolderGroupMap = libraryStore.getPerFolderGroupMapSync()
                perFolderColumnCountMap = libraryStore.getPerFolderColumnCountMapSync()
                val fastPath = libraryStore.getFastLastPlayedPath()
                if (fastPath != null && fastPath != lastPlayedPath) {
                    lastPlayedPath = fastPath
                    lastPlayedTitle = libraryStore.getFastLastPlayedTitle()
                }
                if (!handledPermission && (appSettings.refreshMethod == "BOTH" || appSettings.refreshMethod == "AUTO_RELOAD")) {
                    refreshKey++
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Dynamic folder list (refreshes on USB/SD insertion and file operations)
    var displayFolders by remember(folders) { mutableStateOf(folders) }

    // Merge pinned network servers into main folders view
    val pinnedNetworkFolders = remember(networkProfiles) {
        networkProfiles.filter { it.isPinnedToMain }.map { p ->
            MediaFolder(
                id = "net:${p.id}",
                name = p.name,
                videoCount = 0,
                relativePath = p.pathOrShare,
                storageLabel = "NET:${p.type.name}"
            )
        }
    }
    val effectiveFolders = remember(displayFolders, pinnedNetworkFolders) {
        if (pinnedNetworkFolders.isEmpty()) displayFolders else pinnedNetworkFolders + displayFolders
    }

    // Reload folders on refreshKey increment or hidden files change (skips initial duplicate on cold start)
    var isFirstLaunchFoldersLoad by remember { mutableStateOf(true) }
    LaunchedEffect(refreshKey, appSettings.showHiddenFiles) {
        if (isFirstLaunchFoldersLoad) {
            isFirstLaunchFoldersLoad = false
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val fresh = repo.getFoldersWithVideos(showHiddenFiles = appSettings.showHiddenFiles)
            withContext(Dispatchers.Main) {
                displayFolders = fresh
            }
        }
    }

    // Load unplayed counts & last played in a single pass (off main thread; skips empty initial frame)
    // Reactively recomputes when displayFolders change, refreshKey increments, watchStates update, or hidden files setting toggles
    LaunchedEffect(displayFolders, refreshKey, watchStates, appSettings.showHiddenFiles) {
        if (displayFolders.isEmpty()) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val last = libraryStore.getLastPlayed()
            val currentWatchStates = if (watchStates.isNotEmpty()) watchStates else libraryStore.getAllWatchStates()
            val counts = repo.getFolderUnplayedCounts(currentWatchStates, showHiddenFiles = appSettings.showHiddenFiles)
            val matchedFolderId = if (last != null) repo.getFolderIdForPath(last.mediaPath) else null

            // Persist into fastPrefs so next app launch has 0ms frame-0 unplayed counts
            libraryStore.saveFastUnplayedCounts(counts)

            withContext(Dispatchers.Main) {
                unplayedCounts = counts
                lastPlayedFolderId = matchedFolderId
                lastPlayedPath = last?.mediaPath
                lastPlayedTitle = last?.title
            }
        }
    }

    // Load videos when entering a folder with instant 0ms cache-seeding
    LaunchedEffect(currentFolderId, refreshKey, appSettings.showHiddenFiles) {
        val fid = currentFolderId
        if (fid != null) {
            val cached = folderVideosCache.get(fid)
            if (cached != null) {
                folderVideos = cached
                isLoadingVideos = false
            } else {
                isLoadingVideos = true
            }

            withContext(Dispatchers.IO) {
                val videos = repo.getVideosInFolder(fid, showHiddenFiles = appSettings.showHiddenFiles)
                val fastPath = libraryStore.getFastLastPlayedPath()
                val fastTitle = libraryStore.getFastLastPlayedTitle()

                // If not cached, briefly pause for the slide animation so frame rendering remains 60fps
                if (cached == null) {
                    val animDuration = (220 * appSettings.animationScale).toLong().coerceIn(0L, 500L)
                    if (animDuration > 0) {
                        kotlinx.coroutines.delay(animDuration)
                    }
                }

                withContext(Dispatchers.Main) {
                    folderVideos = videos
                    folderVideosCache.put(fid, videos)
                    if (fastPath != null) {
                        lastPlayedPath = fastPath
                        lastPlayedTitle = fastTitle
                    }
                    isLoadingVideos = false
                }
            }
        } else {
            folderVideos = emptyList()
        }
    }

    // Load favorites, app settings, sort preferences, and view type settings
    var isFirstLaunchPrefsLoad by remember { mutableStateOf(true) }
    LaunchedEffect(refreshKey) {
        if (isFirstLaunchPrefsLoad) {
            isFirstLaunchPrefsLoad = false
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val favs = libraryStore.getFavoriteFolders()
            val favFiles = libraryStore.getFavoriteFiles()
            val settings = libraryStore.getAppSettings()
            val (fMode, fAsc) = libraryStore.getFolderSort()
            val (gMode, gAsc) = libraryStore.getGlobalVideoSort()
            val perFolder = libraryStore.getPerFolderSortMap()
            val fViewType = libraryStore.getFolderViewType()
            val gViewType = libraryStore.getGlobalVideoViewType()
            val perFolderVT = libraryStore.getPerFolderViewTypeMap()
            val (fGrp, fGrpAsc) = libraryStore.getFolderGroupBy()
            val (gGrp, gGrpAsc) = libraryStore.getGlobalVideoGroupBy()
            val perFolderGrp = libraryStore.getPerFolderGroupMap()
            val fCols = libraryStore.getFolderColumnCountSync()
            val gCols = libraryStore.getGlobalVideoColumnCountSync()
            val perFolderCols = libraryStore.getPerFolderColumnCountMapSync()
            withContext(Dispatchers.Main) {
                favoriteFolderIds = favs
                favoriteFilePaths = favFiles
                appSettings = settings
                thumbEngine.framePositionPercent = settings.thumbnailFramePosition
                com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(settings.privacyMode)
                folderSortModeName = fMode
                folderSortAscending = fAsc
                globalVideoSortModeName = gMode
                globalVideoSortAscending = gAsc
                perFolderSortMap = perFolder
                folderIsListView = fViewType
                globalVideoIsListView = gViewType
                perFolderViewTypeMap = perFolderVT
                folderGroupByOption = fGrp
                folderGroupByAscending = fGrpAsc
                globalVideoGroupByOption = gGrp
                globalVideoGroupByAscending = gGrpAsc
                perFolderGroupMap = perFolderGrp
                folderColumnCount = fCols
                globalVideoColumnCount = gCols
                perFolderColumnCountMap = perFolderCols
            }
        }
    }

    // Global video search when querying from root folder view
    LaunchedEffect(searchQuery, currentFolderId) {
        if (currentFolderId == null && searchQuery.isNotBlank()) {
            isSearchingVideos = true
            withContext(Dispatchers.IO) {
                val results = repo.searchAllVideos(searchQuery.trim())
                withContext(Dispatchers.Main) {
                    searchGlobalVideos = results
                    isSearchingVideos = false
                }
            }
        } else {
            searchGlobalVideos = emptyList()
            isSearchingVideos = false
        }
    }

    // Derived active folder object
    val currentFolder = remember(currentFolderId, displayFolders, currentFolderName, currentFolderVideoCount, currentFolderRelativePath, currentFolderStorageLabel) {
        currentFolderId?.let { id ->
            displayFolders.find { it.id == id } ?: MediaFolder(
                id = id,
                name = currentFolderName,
                videoCount = currentFolderVideoCount,
                relativePath = currentFolderRelativePath,
                storageLabel = currentFolderStorageLabel
            )
        }
    }

    // Handle system back press
    BackHandler(enabled = showHamburgerMenu || selectionMode || currentFolderId != null || searchQuery.isNotBlank() || isSearchActiveInFolder || pagerState.currentPage != 0) {
        when {
            showHamburgerMenu -> showHamburgerMenu = false
            selectionMode -> {
                selectionMode = false
                selectedFolderIds = emptySet()
                selectedVideoIds = emptySet()
            }
            isSearchActiveInFolder -> {
                isSearchActiveInFolder = false
                searchQuery = ""
            }
            searchQuery.isNotBlank() -> searchQuery = ""
            currentFolderId != null -> {
                if (!appSettings.scrollFolderToLastPlayed) {
                    BrowserScrollStateCache.clearFolderPositions(currentFolderId!!)
                }
                currentFolderId = null
                currentFolderName = ""
                currentFolderRelativePath = ""
                currentFolderStorageLabel = null
                currentFolderVideoCount = 0
                searchQuery = ""
            }
            pagerState.currentPage != 0 -> {
                scope.launch {
                    pagerState.animateScrollToPage(0)
                }
            }
        }
    }

    val totalCount = if (currentFolderId == null) displayFolders.size else folderVideos.size
    val selectedCount = if (currentFolderId == null) selectedFolderIds.size else selectedVideoIds.size
    val isAnySelectedFavorite = if (currentFolderId == null && selectedVideoIds.isEmpty()) {
        selectedFolderIds.any { favoriteFolderIds.contains(it) }
    } else {
        val targetVideos = if (currentFolderId != null) {
            folderVideos.filter { selectedVideoIds.contains(it.id) }
        } else {
            searchGlobalVideos.filter { selectedVideoIds.contains(it.id) }
        }
        targetVideos.any { favoriteFilePaths.contains(it.path) }
    }

    // Bottom Navigation Bar visibility (Dynamic Ribbon with customizable tabs)
    val isBottomNavVisible = !selectionMode && visibleRibbonTabs.size > 1
    LaunchedEffect(isBottomNavVisible) {
        onBottomNavVisibilityChanged?.invoke(isBottomNavVisible)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                userScrollEnabled = currentFolderId == null && !selectionMode
            ) { page ->
                val pageKey = contentPages.getOrNull(page) ?: "local"
                if (pageKey == "local") {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Header: Selection Action Bar OR Normal Pill Search Bar
                        BrowserTopHeader(
                selectionMode = selectionMode,
                selectedCount = selectedCount,
                totalCount = totalCount,
                isAnySelectedFavorite = isAnySelectedFavorite,
                searchQuery = searchQuery,
                onQueryChange = { searchQuery = it },
                currentFolder = currentFolder,
                searchBarStyle = appSettings.searchBarStyle,
                onClearSelection = {
                    selectionMode = false
                    selectedFolderIds = emptySet()
                    selectedVideoIds = emptySet()
                },
                onSelectAll = {
                    if (currentFolderId == null) {
                        selectedFolderIds = displayFolders.map { it.id }.toSet()
                    } else {
                        selectedVideoIds = folderVideos.map { it.id }.toSet()
                    }
                },

                onShare = {
                    scope.launch(Dispatchers.IO) {
                        val toShare = if (currentFolderId == null && selectedVideoIds.isEmpty()) {
                            val selectedFolders = displayFolders.filter { selectedFolderIds.contains(it.id) }
                            selectedFolders.flatMap { repo.getVideosInFolder(it.id) }
                        } else if (currentFolderId != null) {
                            folderVideos.filter { selectedVideoIds.contains(it.id) }
                        } else {
                            searchGlobalVideos.filter { selectedVideoIds.contains(it.id) }
                        }
                        withContext(Dispatchers.Main) {
                            if (toShare.isNotEmpty()) {
                                shareVideos(context, toShare)
                            } else {
                                Toast.makeText(context, "No videos to share", Toast.LENGTH_SHORT).show()
                            }
                            selectionMode = false
                            selectedFolderIds = emptySet()
                            selectedVideoIds = emptySet()
                        }
                    }
                },
                onCopyPath = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val paths = if (currentFolderId == null && selectedVideoIds.isEmpty()) {
                        displayFolders.filter { selectedFolderIds.contains(it.id) }.map { it.relativePath }
                    } else if (currentFolderId != null) {
                        folderVideos.filter { selectedVideoIds.contains(it.id) }.map { it.path }
                    } else {
                        searchGlobalVideos.filter { selectedVideoIds.contains(it.id) }.map { it.path }
                    }
                    if (paths.isNotEmpty()) {
                        val clip = ClipData.newPlainText("Paths", paths.joinToString("\n"))
                        clipboard?.setPrimaryClip(clip)
                        Toast.makeText(context, "Copied ${paths.size} path(s) to clipboard", Toast.LENGTH_SHORT).show()
                    }
                    selectionMode = false
                    selectedFolderIds = emptySet()
                    selectedVideoIds = emptySet()
                },
                onOpenWith = {
                    val vid = if (currentFolderId != null) {
                        folderVideos.firstOrNull { it.id == selectedVideoIds.firstOrNull() }
                    } else {
                        searchGlobalVideos.firstOrNull { it.id == selectedVideoIds.firstOrNull() }
                    }
                    if (vid != null) {
                        openVideoWith(context, vid)
                    }
                    selectionMode = false
                    selectedFolderIds = emptySet()
                    selectedVideoIds = emptySet()
                },
                onMarkAs = { dialogsState.showMarkAsDialog = true },
                onDelete = {
                    requireAllFilesAccess {
                        dialogsState.showDeleteConfirm = true
                    }
                },
                onRename = {
                    requireAllFilesAccess {
                        if (selectedCount > 1) {
                            dialogsState.showBatchRenameDialog = true
                        } else {
                            dialogsState.showRenameDialog = true
                        }
                    }
                },
                onProperties = { dialogsState.showPropertiesDialog = true },
                onCopyTo = {
                    requireAllFilesAccess {
                        dialogsState.isMoveOperation = false
                        dialogsState.showFolderPickerDialog = true
                    }
                },
                onMoveTo = {
                    requireAllFilesAccess {
                        dialogsState.isMoveOperation = true
                        dialogsState.showFolderPickerDialog = true
                    }
                },
                onAddToFavorites = {
                    scope.launch(Dispatchers.IO) {
                        if (currentFolderId == null && selectedVideoIds.isEmpty()) {
                            val selected = selectedFolderIds.toList()
                            selected.forEach { fid ->
                                libraryStore.toggleFavoriteFolder(fid)
                            }
                            val updatedFavs = libraryStore.getFavoriteFolders()
                            withContext(Dispatchers.Main) {
                                favoriteFolderIds = updatedFavs
                                val msg = if (selected.any { updatedFavs.contains(it) }) "Added to Favorites" else "Removed from Favorites"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                selectionMode = false
                                selectedFolderIds = emptySet()
                                selectedVideoIds = emptySet()
                            }
                        } else {
                            val targetVideos = if (currentFolderId != null) {
                                folderVideos.filter { selectedVideoIds.contains(it.id) }
                            } else {
                                searchGlobalVideos.filter { selectedVideoIds.contains(it.id) }
                            }
                            val paths = targetVideos.map { it.path }
                            val anyFav = paths.any { favoriteFilePaths.contains(it) }
                            val updatedFavFiles = favoriteFilePaths.toMutableSet()
                            if (anyFav) {
                                updatedFavFiles.removeAll(paths.toSet())
                            } else {
                                updatedFavFiles.addAll(paths)
                            }
                            libraryStore.setFavoriteFiles(updatedFavFiles)
                            withContext(Dispatchers.Main) {
                                favoriteFilePaths = updatedFavFiles
                                val msg = if (!anyFav) "Added to Favorites" else "Removed from Favorites"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                selectionMode = false
                                selectedFolderIds = emptySet()
                                selectedVideoIds = emptySet()
                            }
                        }
                    }
                },
                onAddToPlaylist = {
                    showAddToPlaylistDialog = true
                },
                onPlaySelected = {
                    scope.launch(Dispatchers.IO) {
                        val selectedVideos = if (currentFolderId != null) {
                            folderVideos.filter { selectedVideoIds.contains(it.id) }
                        } else {
                            searchGlobalVideos.filter { selectedVideoIds.contains(it.id) }
                        }
                        withContext(Dispatchers.Main) {
                            if (selectedVideos.isNotEmpty()) {
                                val queueItems = selectedVideos.map {
                                    com.freedom.player.core.data.model.PlaylistItem(
                                        title = it.name,
                                        path = it.path,
                                        mediaId = it.id,
                                        durationMs = it.durationMillis,
                                        sizeBytes = it.sizeBytes,
                                        dateModifiedMs = it.dateModifiedMs,
                                        isPortrait = it.isPortrait
                                    )
                                }
                                libraryStore.activePlayQueue = com.freedom.player.core.data.model.PlayQueue(
                                    source = com.freedom.player.core.data.model.PlayQueueSource.SELECTION,
                                    sourceTitle = "Selected Videos",
                                    items = queueItems,
                                    currentIndex = 0
                                )
                                val first = selectedVideos.first()
                                selectionMode = false
                                selectedFolderIds = emptySet()
                                selectedVideoIds = emptySet()
                                onPlayVideo(first.name, first.path, first.id, first.dateModifiedMs, first.isPortrait)
                            }
                        }
                    }
                },
                focusRequester = searchFocusRequester,
                isSearchActiveInFolder = isSearchActiveInFolder,
                onSearchActiveInFolderChange = { active ->
                    isSearchActiveInFolder = active
                    if (active) {
                        searchFocusTrigger = System.currentTimeMillis()
                    }
                },
                onBack = {
                    if (isSearchActiveInFolder) {
                        isSearchActiveInFolder = false
                        searchQuery = ""
                    } else {
                        currentFolderId?.let { fid ->
                            if (!appSettings.scrollFolderToLastPlayed) {
                                BrowserScrollStateCache.clearFolderPositions(fid)
                            }
                        }
                        currentFolderId = null
                        currentFolderName = ""
                        currentFolderRelativePath = ""
                        currentFolderStorageLabel = null
                        currentFolderVideoCount = 0
                        searchQuery = ""
                    }
                },
                onOpenHamburger = { showHamburgerMenu = true },
                onOpenViewType = { dialogsState.showViewTypeDialog = true },
                onOpenGroupBy = { dialogsState.showGroupByDialog = true },
                onOpenSettings = onOpenSettings,
                onOpenSort = { dialogsState.showSortDialog = true },
                onOpenColumnCount = { dialogsState.showColumnCountDialog = true },
                onOpenFolderColor = { dialogsState.showFolderColorDialog = true },
                onOpenBadgeColor = { dialogsState.showBadgeColorDialog = true },
                onRefresh = {
                    triggerSelectionHaptic()
                    refreshKey++
                    Toast.makeText(context, "Library refreshed", Toast.LENGTH_SHORT).show()
                }
            )

            // Content Area with NestedScroll Pull-To-Refresh
            BrowserContentArea(
                modifier = Modifier.weight(1f),
                currentFolderId = currentFolderId,
                displayFolders = effectiveFolders,
                folderVideos = folderVideos,
                searchGlobalVideos = searchGlobalVideos,
                searchQuery = searchQuery,
                isSearchingVideos = isSearchingVideos,
                isLoadingVideos = isLoadingVideos,
                isListView = isListView,
                folderColumnCount = folderColumnCount,
                activeVideoColumnCount = activeVideoColumnCount,
                folderSortMode = folderSortMode,
                folderSortAscending = folderSortAscending,
                activeVideoSortMode = activeVideoSortMode,
                activeVideoSortAscending = activeVideoSortAscending,
                folderGroupByOption = folderGroupByOption,
                folderGroupByAscending = folderGroupByAscending,
                activeVideoGroupByOption = activeVideoGroupByOption,
                activeVideoGroupByAscending = activeVideoGroupByAscending,
                unplayedCounts = unplayedCounts,
                watchStates = watchStates,
                lastPlayedFolderId = lastPlayedFolderId,
                lastPlayedPath = lastPlayedPath,
                favoriteFolderIds = favoriteFolderIds,
                favoriteFilePaths = favoriteFilePaths,
                selectionMode = selectionMode,
                selectedFolderIds = selectedFolderIds,
                selectedVideoIds = selectedVideoIds,
                appSettings = appSettings,
                colors = colors,
                thumbEngine = thumbEngine,
                nestedScrollConnection = nestedScrollConnection,
                pullRefreshOffset = pullRefreshOffset,
                globalSearchListState = globalSearchListState,
                globalSearchGridState = globalSearchGridState,
                folderListState = folderListState,
                folderGridState = folderGridState,
                videoListState = videoListState,
                videoGridState = videoGridState,
                isFreshFolderEntry = isFreshFolderEntry,
                onConsumedFreshFolderEntry = { isFreshFolderEntry = false },
                explicitHighlightVideoPath = explicitHighlightVideoPath,
                onConsumedHighlightVideoPath = { explicitHighlightVideoPath = null },
                onOpenFolder = { folder ->
                    if (folder.id.startsWith("net:")) {
                        scope.launch {
                            pagerState.animateScrollToPage(1)
                        }
                        return@BrowserContentArea
                    }
                    if (!appSettings.scrollFolderToLastPlayed) {
                        BrowserScrollStateCache.clearFolderPositions(folder.id)
                    }
                    isFreshFolderEntry = true
                    searchQuery = ""
                    currentFolderId = folder.id
                    currentFolderName = folder.name
                    currentFolderRelativePath = folder.relativePath
                    currentFolderStorageLabel = folder.storageLabel
                    currentFolderVideoCount = folder.videoCount
                },
                onToggleFolderSelection = { fid: String ->
                    selectedFolderIds = if (selectedFolderIds.contains(fid)) selectedFolderIds - fid else selectedFolderIds + fid
                },
                onStartFolderSelection = { fid: String ->
                    triggerSelectionHaptic()
                    selectionMode = true
                    selectedFolderIds = setOf(fid)
                },
                onToggleVideoSelection = { vid ->
                    selectedVideoIds = if (selectedVideoIds.contains(vid)) selectedVideoIds - vid else selectedVideoIds + vid
                },
                onStartVideoSelection = { vid ->
                    triggerSelectionHaptic()
                    selectionMode = true
                    selectedVideoIds = setOf(vid)
                },
                onPlayVideo = onPlayVideo,
                onNavigateToFolderForVideo = { video ->
                    scope.launch(Dispatchers.IO) {
                        val fid = repo.getFolderIdForPath(video.path)
                        val f = fid?.let { id -> displayFolders.find { it.id == id } }
                        withContext(Dispatchers.Main) {
                            if (f != null) {
                                if (!appSettings.scrollFolderToLastPlayed) {
                                    BrowserScrollStateCache.clearFolderPositions(f.id)
                                }
                                isFreshFolderEntry = true
                                searchQuery = ""
                                currentFolderId = f.id
                                currentFolderName = f.name
                                currentFolderRelativePath = f.relativePath
                                currentFolderStorageLabel = f.storageLabel
                                currentFolderVideoCount = f.videoCount
                            }
                        }
                    }
                }
            )
        }
    } else if (pageKey == "network") {
            NetworkStorageScreen(
                storageManager = networkStorageManager,
                thumbnailFramePosition = appSettings.thumbnailFramePosition,
                appSettings = appSettings,
                isMiniPlayerVisible = isMiniPlayerVisible,
                modifier = Modifier.fillMaxSize(),
                onUnlockPrivacy = {
                    val updated = appSettings.copy(privacyMode = false)
                    appSettings = updated
                    libraryStore.primeCachedAppSettings(updated)
                    com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(false)
                    onSettingsUpdated?.invoke(updated)
                    scope.launch(Dispatchers.IO) {
                        libraryStore.setAppSettings(updated)
                    }
                },
                onOpenNetworkStream = {
                    dialogsState.showNetworkStream = true
                },
                onSettingsUpdated = { updated ->
                    appSettings = updated
                    onSettingsUpdated?.invoke(updated)
                },
                onPlayYouTubeVideo = onPlayYouTubeVideo,
                onPlayVideo = { title, streamUri, _ ->
                    onPlayVideo(title, streamUri, 0L, 0L, false)
                }
            )
        } else if (pageKey == "recent") {
            RecentVideosScreen(
                libraryStore = libraryStore,
                storageManager = networkStorageManager,
                repo = repo,
                thumbEngine = thumbEngine,
                thumbnailFramePosition = appSettings.thumbnailFramePosition,
                onPlayLocalVideo = { title, path, mediaId, dateModifiedMs, isPortrait ->
                    onPlayVideo(title, path, mediaId, dateModifiedMs, isPortrait)
                },
                onPlayNetworkVideo = { title, streamUri, _ ->
                    onPlayVideo(title, streamUri, 0L, 0L, false)
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (pageKey == "playlist") {
            LaunchedEffect(pageKey, isMiniPlayerVisible) {
                favoriteFilePaths = libraryStore.getFavoriteFiles()
            }
            BrowserPlaylistsPage(
                libraryStore = libraryStore,
                repo = repo,
                thumbEngine = thumbEngine,
                networkStorageManager = networkStorageManager,
                favoriteFilePaths = favoriteFilePaths,
                onToggleFavoriteVideo = { videoPath ->
                    scope.launch {
                        libraryStore.toggleFavoriteFile(videoPath)
                        favoriteFilePaths = libraryStore.getFavoriteFiles()
                    }
                },
                onShowVideoInFolder = { video ->
                    scope.launch {
                        val folderId = repo.getFolderIdForPath(video.path)
                        if (folderId != null) {
                            val matchingFolder = effectiveFolders.find { it.id == folderId }
                            val localPage = contentPages.indexOf("local")
                            if (localPage >= 0) {
                                pagerState.animateScrollToPage(localPage)
                            }
                            searchQuery = ""
                            isFreshFolderEntry = true
                            explicitHighlightVideoPath = video.path
                            currentFolderId = folderId
                            currentFolderName = matchingFolder?.name ?: java.io.File(video.path).parentFile?.name ?: "Folder"
                            currentFolderRelativePath = matchingFolder?.relativePath ?: ""
                            currentFolderStorageLabel = matchingFolder?.storageLabel ?: ""
                            currentFolderVideoCount = matchingFolder?.videoCount ?: 0
                        }
                    }
                },
                onPlayVideo = { title, path, mediaId, dateModifiedMs, isPortrait ->
                    onPlayVideo(title, path, mediaId, dateModifiedMs, isPortrait)
                },
                onPlayBookmark = onPlayBookmark,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    // Bottom Navigation Bar (Dynamic Ribbon with customizable tabs)
    if (isBottomNavVisible) {
        val currentTabKey = contentPages.getOrNull(pagerState.currentPage) ?: "local"
        BrowserBottomNavBar(
            visibleTabs = visibleRibbonTabs,
            currentTabId = currentTabKey,
            onTabClick = { tabId ->
                triggerSelectionHaptic()
                if (tabId == "settings") {
                    onOpenSettings()
                } else if (tabId == "search") {
                    val localPage = contentPages.indexOf("local")
                    if (localPage >= 0 && pagerState.currentPage != localPage) {
                        scope.launch {
                            pagerState.scrollToPage(localPage)
                        }
                    }
                    if (currentFolderId != null) {
                        isSearchActiveInFolder = true
                    }
                    searchFocusTrigger = System.currentTimeMillis()
                } else {
                    if (currentFolderId != null && tabId == "local") {
                        currentFolderId = null
                        searchQuery = ""
                    }
                    val targetPage = contentPages.indexOf(tabId)
                    if (targetPage >= 0) {
                        scope.launch {
                            pagerState.scrollToPage(targetPage)
                        }
                    }
                }
            },
            isPrivacyMode = privacyModeEnabled
        )
    }

    if (showAddToPlaylistDialog) {
        val targetVideos = remember(selectedVideoIds, folderVideos, searchGlobalVideos) {
            if (currentFolderId != null) {
                folderVideos.filter { selectedVideoIds.contains(it.id) }
            } else {
                searchGlobalVideos.filter { selectedVideoIds.contains(it.id) }
            }
        }
        AddToPlaylistDialog(
            libraryStore = libraryStore,
            targetVideos = targetVideos,
            onDismiss = {
                showAddToPlaylistDialog = false
                selectionMode = false
                selectedFolderIds = emptySet()
                selectedVideoIds = emptySet()
            },
            onSuccess = { plName ->
                Toast.makeText(context, "Added ${targetVideos.size} video(s) to $plName", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

// Resume Last Played FAB
if (pagerState.currentPage == 0) {
    BrowserResumeFab(
                selectionMode = selectionMode,
                currentFolderId = currentFolderId,
                folderVideos = folderVideos,
                watchStates = watchStates,
                lastPlayedPath = lastPlayedPath,
                lastPlayedTitle = lastPlayedTitle,
                displayFolders = effectiveFolders,
                colors = colors,
                context = context,
                scope = scope,
                repo = repo,
                onPlayVideo = onPlayVideo,
                isBottomNavVisible = isBottomNavVisible,
                isMiniPlayerVisible = isMiniPlayerVisible
            )
        }

        // Floating Copy/Move Progress Window (only composed when actively copying/moving)
        if (copyMoveState.isCopyingInProgress) {
            BrowserCopyMoveOverlay(
                isCopyingInProgress = copyMoveState.isCopyingInProgress,
                isCopyMinimized = copyMoveState.isCopyMinimized,
                onSetMinimized = { copyMoveState.isCopyMinimized = it },
                isMoveOperation = dialogsState.isMoveOperation,
                copyTitle = copyMoveState.copyTitle,
                copyCurrentFileName = copyMoveState.copyCurrentFileName,
                copyItemIndex = copyMoveState.copyItemIndex,
                copyTotalItems = copyMoveState.copyTotalItems,
                copyBytesCopied = copyMoveState.copyBytesCopied,
                copyTotalBytes = copyMoveState.copyTotalBytes,
                onCancel = {
                    copyMoveState.copyJob?.cancel()
                    copyMoveState.isCopyingInProgress = false
                    Toast.makeText(context, "Operation cancelled", Toast.LENGTH_SHORT).show()
                },
                colors = colors,
                isBottomNavVisible = isBottomNavVisible
            )
        }

        // Hamburger Menu Overlay
        HamburgerMenuOverlay(
            visible = showHamburgerMenu,
            onDismiss = { showHamburgerMenu = false },
            privacyModeEnabled = privacyModeEnabled,
            onTogglePrivacy = { newMode ->
                val updated = appSettings.copy(privacyMode = newMode)
                appSettings = updated
                libraryStore.primeCachedAppSettings(updated)
                com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(newMode)
                onSettingsUpdated?.invoke(updated)
                scope.launch(Dispatchers.IO) {
                    libraryStore.setAppSettings(updated)
                }
            },
            onOpenSettings = {
                showHamburgerMenu = false
                onOpenSettings()
            },
            onOpenThemePicker = {
                showHamburgerMenu = false
                dialogsState.showThemePicker = true
            },
            onOpenEqualizer = {
                showHamburgerMenu = false
                dialogsState.showEqualizer = true
            },
            onOpenNetworkStream = {
                showHamburgerMenu = false
                dialogsState.showNetworkStream = true
            },
            onOpenFCast = {
                showHamburgerMenu = false
                dialogsState.showFCast = true
            },
            onOpenHelp = {
                showHamburgerMenu = false
                dialogsState.showHelp = true
            }
        )

        // All 17 Modal Dialogs (deferred composition: only evaluated when an active dialog is requested)
        if (dialogsState.hasAnyActiveDialog()) {
            BrowserDialogHost(
                dialogsState = dialogsState,
                copyMoveState = copyMoveState,
                currentFolderId = currentFolderId,
                currentFolderRelativePath = currentFolderRelativePath,
                displayFolders = effectiveFolders,
                folderVideos = folderVideos,
                selectedFolderIds = selectedFolderIds,
                selectedVideoIds = selectedVideoIds,
                onClearSelection = {
                    selectionMode = false
                    selectedFolderIds = emptySet()
                    selectedVideoIds = emptySet()
                },
                folderSortMode = folderSortMode,
                folderSortAscending = folderSortAscending,
                activeVideoSortMode = activeVideoSortMode,
                activeVideoSortAscending = activeVideoSortAscending,
                isCurrentFolderCustomSort = isCurrentFolderCustomSort,
                isListView = isListView,
                isCurrentFolderCustomViewType = isCurrentFolderCustomViewType,
                folderColumnCount = folderColumnCount,
                activeVideoColumnCount = activeVideoColumnCount,
                isCurrentFolderCustomColumnCount = isCurrentFolderCustomColumnCount,
                folderGroupByOption = folderGroupByOption,
                folderGroupByAscending = folderGroupByAscending,
                activeVideoGroupByOption = activeVideoGroupByOption,
                activeVideoGroupByAscending = activeVideoGroupByAscending,
                isCurrentFolderCustomGroup = isCurrentFolderCustomGroup,
                appSettings = appSettings,
                colors = colors,
                libraryStore = libraryStore,
                repo = repo,
                context = context,
                scope = scope,
                onRefresh = { refreshKey++ },
                onSettingsUpdated = onSettingsUpdated,
                onPlayVideo = onPlayVideo,
                onUpdateAppSettings = { appSettings = it },
                onUpdateFolderSort = { modeName, asc ->
                    folderSortModeName = modeName
                    folderSortAscending = asc
                },
                onUpdateGlobalVideoSort = { modeName, asc ->
                    globalVideoSortModeName = modeName
                    globalVideoSortAscending = asc
                },
                onUpdatePerFolderSortMap = { perFolderSortMap = it },
                onUpdateFolderViewType = { folderIsListView = it },
                onUpdateGlobalVideoViewType = { globalVideoIsListView = it },
                onUpdatePerFolderViewTypeMap = { perFolderViewTypeMap = it },
                onUpdateFolderColumnCount = { folderColumnCount = it },
                onUpdateGlobalVideoColumnCount = { globalVideoColumnCount = it },
                onUpdatePerFolderColumnCountMap = { perFolderColumnCountMap = it },
                onUpdateFolderGroupBy = { opt, asc ->
                    folderGroupByOption = opt
                    folderGroupByAscending = asc
                },
                onUpdateGlobalVideoGroupBy = { opt, asc ->
                    globalVideoGroupByOption = opt
                    globalVideoGroupByAscending = asc
                },
                watchStates = watchStates,
                unplayedCounts = unplayedCounts,
                onUpdateWatchStates = { libraryStore.updateWatchStatesOptimistic(it) },
                onUpdateUnplayedCounts = { unplayedCounts = it }
            )
        }

        // Floating Cast Mini-Bar
        BrowserCastMiniBar(
            castController = castController,
            onReturnToPlayer = onReturnToPlayer,
            colors = colors,
            scope = scope
        )

        // Left-edge gesture detection strip for hamburger menu (isolated strictly to the leftmost 24dp)
        // Leaving 100% of the screen width for frictionless, 120Hz smooth HorizontalPager drag physics
        if (!showHamburgerMenu && !selectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(24.dp)
                    .pointerInput(Unit) {
                        var totalDragX = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDragX = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                totalDragX += dragAmount
                                if (totalDragX > 30f) {
                                    showHamburgerMenu = true
                                }
                            }
                        )
                    }
            )
        }
    }
}

@Composable
private fun BrowserBottomNavBar(
    visibleTabs: List<String>,
    currentTabId: String,
    onTabClick: (String) -> Unit,
    isPrivacyMode: Boolean
) {
    if (visibleTabs.size <= 1) return

    val colors = LocalFreedomColors.current
    val activePillColor = colors.accent.copy(alpha = 0.18f)
    val isCompactTabs = visibleTabs.size >= 5

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.chromeSurface)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = if (isCompactTabs) 4.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleTabs.forEach { tabId ->
                val isSelected = currentTabId == tabId
                val (title, iconRes) = when (tabId) {
                    "network" -> "Network" to if (isSelected) CoreUiR.drawable.ic_m3_cloud else CoreUiR.drawable.ic_m3_cloud_outline
                    "recent" -> "Recent" to CoreUiR.drawable.ic_m3_history
                    "playlist" -> "Playlists" to if (isSelected) CoreUiR.drawable.ic_m3_star else CoreUiR.drawable.ic_m3_star_outline
                    "search" -> "Search" to CoreUiR.drawable.ic_m3_search
                    "settings" -> "Settings" to if (isSelected) CoreUiR.drawable.ic_m3_settings else CoreUiR.drawable.ic_m3_settings_outline
                    else -> (if (isCompactTabs) "Local" else "Local Media") to if (isSelected) CoreUiR.drawable.ic_m3_folder else CoreUiR.drawable.ic_m3_folder_outline
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onTabClick(tabId) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(if (isCompactTabs) 46.dp else 56.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) activePillColor else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Image(
                                    painter = painterResource(iconRes),
                                    contentDescription = title,
                                    colorFilter = ColorFilter.tint(if (isSelected) colors.accent else colors.textSecondary),
                                    modifier = Modifier.size(20.dp)
                                )
                                if (tabId == "network" && isPrivacyMode) {
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Image(
                                        painter = painterResource(CoreUiR.drawable.ic_m3_lock),
                                        contentDescription = "Privacy Protected",
                                        colorFilter = ColorFilter.tint(if (isSelected) colors.accent else colors.textSecondary),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        BasicText(
                            text = title,
                            style = TextStyle(
                                color = if (isSelected) colors.accent else colors.textSecondary,
                                fontSize = if (isCompactTabs) 10.sp else 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}


