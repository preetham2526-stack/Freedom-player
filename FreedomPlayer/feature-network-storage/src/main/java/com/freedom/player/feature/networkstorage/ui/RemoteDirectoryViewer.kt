@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.freedom.player.feature.networkstorage.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.ui.components.ColorPickerPreviewMode
import com.freedom.player.core.ui.components.MaterialColorPickerDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.freedom.player.core.ui.components.cleanDisplayTitle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.BackArrowIcon
import com.freedom.player.core.ui.components.BackIcon
import com.freedom.player.core.ui.components.DeleteIcon
import com.freedom.player.core.ui.components.InfoIcon
import com.freedom.player.core.ui.components.LazyGridFastScrollbar
import com.freedom.player.core.ui.components.LazyListFastScrollbar
import com.freedom.player.core.ui.components.RenameIcon
import com.freedom.player.core.ui.components.SearchIcon
import com.freedom.player.core.ui.components.SortBarsIcon
import com.freedom.player.core.ui.components.ThreeDotsIcon
import com.freedom.player.core.ui.components.touchTarget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.freedom.player.feature.networkstorage.NetworkStorageManager
import com.freedom.player.feature.networkstorage.download.RemoteMediaDownloader
import com.freedom.player.feature.networkstorage.model.LastPlayedNetworkVideo
import com.freedom.player.feature.networkstorage.model.NetworkServerProfile
import com.freedom.player.feature.networkstorage.model.RemoteMarkAsOption
import com.freedom.player.feature.networkstorage.model.RemoteMediaFolder
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import com.freedom.player.feature.networkstorage.model.RemoteWatchState
import com.freedom.player.feature.networkstorage.thumbnail.NetworkThumbnailLoader
import com.freedom.player.feature.networkstorage.util.NetworkErrorSanitizer
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun RemoteDirectoryViewer(
    profile: NetworkServerProfile,
    storageManager: NetworkStorageManager,
    initialPath: String = "",
    thumbnailFramePosition: Float = 0.15f,
    appSettings: AppSettings = remember { AppSettings() },
    isMiniPlayerVisible: Boolean = false,
    onSettingsUpdated: ((AppSettings) -> Unit)? = null,
    onBack: () -> Unit,
    onPlayVideo: (title: String, streamUri: String, sizeBytes: Long) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val thumbnailLoader = remember {
        NetworkThumbnailLoader(context).apply {
            framePositionPercent = thumbnailFramePosition
        }
    }
    LaunchedEffect(thumbnailFramePosition) {
        thumbnailLoader.framePositionPercent = thumbnailFramePosition
    }
    val viewPrefs = remember { RemoteBrowserViewPrefs(context) }
    val watchStates by storageManager.watchStates.collectAsState()
    val lastPlayedNetworkVideo by storageManager.lastPlayedVideo.collectAsState()

    var selectedFolder by remember { mutableStateOf<RemoteMediaFolder?>(null) }
    var folders by remember { mutableStateOf<List<RemoteMediaFolder>>(emptyList()) }
    var videos by remember { mutableStateOf<List<RemoteMediaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lastPlayedId by remember { mutableStateOf<String?>(null) }

    // Per-server + per-folder View Type (Grid vs List)
    var folderIsListView by remember(profile.id) { mutableStateOf(viewPrefs.getFolderIsListView(profile.id)) }
    var globalVideoIsListView by remember(profile.id) { mutableStateOf(viewPrefs.getGlobalVideoIsListView(profile.id)) }
    var perFolderViewTypeMap by remember(profile.id) { mutableStateOf(viewPrefs.getPerFolderViewTypeMap(profile.id)) }
    val currentFolderViewTypePref = remember(selectedFolder?.path, perFolderViewTypeMap, globalVideoIsListView) {
        val fPath = selectedFolder?.path
        val folderPref = fPath?.let { perFolderViewTypeMap[it] }
        if (folderPref != null) folderPref to true else globalVideoIsListView to false
    }
    val activeVideoIsListView = currentFolderViewTypePref.first
    val isCurrentFolderCustomViewType = currentFolderViewTypePref.second
    val isListView = if (selectedFolder == null) folderIsListView else activeVideoIsListView

    // Per-server + per-folder Column Count
    var folderColumnCount by remember(profile.id) { mutableIntStateOf(viewPrefs.getFolderColumnCount(profile.id)) }
    var globalVideoColumnCount by remember(profile.id) { mutableIntStateOf(viewPrefs.getGlobalVideoColumnCount(profile.id)) }
    var perFolderColumnCountMap by remember(profile.id) { mutableStateOf(viewPrefs.getPerFolderColumnCountMap(profile.id)) }
    val currentFolderColumnCountPref = remember(selectedFolder?.path, perFolderColumnCountMap, globalVideoColumnCount) {
        val fPath = selectedFolder?.path
        val folderPref = fPath?.let { perFolderColumnCountMap[it] }
        if (folderPref != null) folderPref to true else globalVideoColumnCount to false
    }
    val activeVideoColumnCount = currentFolderColumnCountPref.first
    val isCurrentFolderCustomColumnCount = currentFolderColumnCountPref.second

    // Per-server + per-folder Sort Mode & Direction
    val initFolderSort = remember(profile.id) { viewPrefs.getFolderSort(profile.id) }
    var folderSortMode by remember(profile.id) { mutableStateOf(initFolderSort.first) }
    var folderSortAscending by remember(profile.id) { mutableStateOf(initFolderSort.second) }
    val initGlobalVideoSort = remember(profile.id) { viewPrefs.getGlobalVideoSort(profile.id) }
    var globalVideoSortMode by remember(profile.id) { mutableStateOf(initGlobalVideoSort.first) }
    var globalVideoSortAscending by remember(profile.id) { mutableStateOf(initGlobalVideoSort.second) }
    var perFolderSortMap by remember(profile.id) { mutableStateOf(viewPrefs.getPerFolderSortMap(profile.id)) }
    val currentFolderSortPref = remember(selectedFolder?.path, perFolderSortMap, globalVideoSortMode, globalVideoSortAscending) {
        val fPath = selectedFolder?.path
        val folderPref = fPath?.let { perFolderSortMap[it] }
        if (folderPref != null) Triple(folderPref.first, folderPref.second, true)
        else Triple(globalVideoSortMode, globalVideoSortAscending, false)
    }
    val activeVideoSortMode = currentFolderSortPref.first
    val activeVideoSortAscending = currentFolderSortPref.second
    val isCurrentFolderCustomSort = currentFolderSortPref.third

    // Per-server + per-folder Group By
    val initFolderGroup = remember(profile.id) { viewPrefs.getFolderGroupBy(profile.id) }
    var folderGroupByOption by remember(profile.id) { mutableStateOf(initFolderGroup.first) }
    var folderGroupByAscending by remember(profile.id) { mutableStateOf(initFolderGroup.second) }
    val initGlobalVideoGroup = remember(profile.id) { viewPrefs.getGlobalVideoGroupBy(profile.id) }
    var globalVideoGroupByOption by remember(profile.id) { mutableStateOf(initGlobalVideoGroup.first) }
    var globalVideoGroupByAscending by remember(profile.id) { mutableStateOf(initGlobalVideoGroup.second) }
    var perFolderGroupMap by remember(profile.id) { mutableStateOf(viewPrefs.getPerFolderGroupMap(profile.id)) }
    val currentFolderGroupPref = remember(selectedFolder?.path, perFolderGroupMap, globalVideoGroupByOption, globalVideoGroupByAscending) {
        val fPath = selectedFolder?.path
        val folderPref = fPath?.let { perFolderGroupMap[it] }
        if (folderPref != null) Triple(folderPref.first, folderPref.second, true)
        else Triple(globalVideoGroupByOption, globalVideoGroupByAscending, false)
    }
    val activeVideoGroupByOption = currentFolderGroupPref.first
    val activeVideoGroupByAscending = currentFolderGroupPref.second
    val isCurrentFolderCustomGroup = currentFolderGroupPref.third

    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var downloadingItem by remember { mutableStateOf<RemoteMediaItem?>(null) }
    var downloadBytesCopied by remember { mutableLongStateOf(0L) }
    var downloadBytesTotal by remember { mutableLongStateOf(0L) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    var showSortDialog by remember { mutableStateOf(false) }
    var showViewTypeDialog by remember { mutableStateOf(false) }
    var showColumnCountDialog by remember { mutableStateOf(false) }
    var showGroupByDialog by remember { mutableStateOf(false) }
    var showPropertiesDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showMarkAsDialog by remember { mutableStateOf(false) }
    var showFolderColorDialog by remember { mutableStateOf(false) }
    var showBadgeColorDialog by remember { mutableStateOf(false) }
    var pinnedFolders by remember { mutableStateOf(storageManager.getPinnedFolders(profile.id)) }
    var favoriteVideos by remember { mutableStateOf(storageManager.getFavoriteVideos(profile.id)) }

    val folderGridState = rememberLazyGridState()
    val folderListState = rememberLazyListState()
    val videoGridState = rememberLazyGridState()
    val videoListState = rememberLazyListState()

    fun triggerSelectionHaptic() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun loadServerFolders(forceRefresh: Boolean = false) {
        if (forceRefresh) isRefreshing = true else isLoading = folders.isEmpty()
        errorMessage = null
        scope.launch {
            val res = storageManager.scanFoldersWithVideos(profile.id, forceRefresh = forceRefresh)
            isLoading = false
            isRefreshing = false
            if (res.isSuccess) {
                folders = res.getOrDefault(emptyList())
            } else {
                errorMessage = NetworkErrorSanitizer.sanitize(res.exceptionOrNull())
            }
        }
    }

    fun loadFolderVideos(folder: RemoteMediaFolder) {
        isLoading = true
        errorMessage = null
        scope.launch {
            val res = storageManager.listFiles(profile.id, folder.path, showHidden = appSettings.showHiddenFiles)
            isLoading = false
            if (res.isSuccess) {
                videos = res.getOrDefault(emptyList()).filter { !it.isDirectory }
            } else {
                errorMessage = NetworkErrorSanitizer.sanitize(res.exceptionOrNull())
            }
        }
    }

    LaunchedEffect(profile.id) {
        val cached = storageManager.getCachedFolders(profile.id)
        if (cached.isNotEmpty()) {
            folders = cached
            isLoading = false
        }
        loadServerFolders(forceRefresh = true)
    }

    LaunchedEffect(folders) {
        if (selectedFolder == null && folders.isNotEmpty()) {
            val savedPath = storageManager.getActiveFolderPath(profile.id)
            if (savedPath != null) {
                val matching = folders.find { it.path == savedPath }
                if (matching != null) {
                    selectedFolder = matching
                }
            }
        }
    }

    LaunchedEffect(selectedFolder) {
        selectionMode = false
        selectedIds = emptySet()
        isSearchActive = false
        searchQuery = ""
        val f = selectedFolder
        storageManager.setActiveFolderPath(profile.id, f?.path)
        if (f != null) {
            loadFolderVideos(f)
        } else {
            videos = emptyList()
        }
    }

    LaunchedEffect(selectedFolder, videos, appSettings.scrollFolderToLastPlayed) {
        if (appSettings.scrollFolderToLastPlayed && selectedFolder != null && videos.isNotEmpty()) {
            val lp = lastPlayedNetworkVideo
            if (lp != null && lp.serverId == profile.id) {
                val idx = videos.indexOfFirst { it.path == lp.remotePath }
                if (idx >= 0) {
                    if (isListView) {
                        videoListState.scrollToItem(idx)
                    } else {
                        videoGridState.scrollToItem(idx)
                    }
                }
            }
        }
    }

    BackHandler {
        if (selectionMode) {
            selectionMode = false
            selectedIds = emptySet()
        } else if (isSearchActive) {
            isSearchActive = false
            searchQuery = ""
        } else if (selectedFolder != null) {
            selectedFolder = null
            storageManager.setActiveFolderPath(profile.id, null)
        } else {
            onBack()
        }
    }

    fun startDownload(item: RemoteMediaItem) {
        downloadingItem = item
        downloadBytesCopied = 0L
        downloadBytesTotal = item.sizeBytes
        downloadJob = scope.launch {
            val result = RemoteMediaDownloader.downloadMediaFile(
                context = context,
                item = item,
                storageManager = storageManager,
                onProgress = { copied, total ->
                    downloadBytesCopied = copied
                    downloadBytesTotal = total
                }
            )
            downloadingItem = null
            if (result.isSuccess) {
                Toast.makeText(context, "Downloaded ${item.name} to Downloads/FreedomPlayer", Toast.LENGTH_LONG).show()
            } else {
                val err = NetworkErrorSanitizer.sanitize(result.exceptionOrNull())
                Toast.makeText(context, "Download failed: $err", Toast.LENGTH_LONG).show()
            }
        }
    }

    val cachedServerVideos = remember(folders, isRefreshing) {
        storageManager.getCachedVideos(profile.id)
    }

    val searchMatchingVideos = remember(cachedServerVideos, searchQuery, selectedFolder) {
        val q = searchQuery.trim()
        if (q.isEmpty() || selectedFolder != null) {
            emptyList()
        } else {
            cachedServerVideos.filter { it.name.contains(q, ignoreCase = true) }
        }
    }

    val filteredFolders = remember(folders, searchQuery, folderSortMode, folderSortAscending, pinnedFolders) {
        val q = searchQuery.trim()
        val list = if (q.isEmpty()) folders else folders.filter { it.name.contains(q, ignoreCase = true) }
        val sorted = when (folderSortMode) {
            RemoteSortMode.NAME -> if (folderSortAscending) list.sortedBy { it.name.lowercase() } else list.sortedByDescending { it.name.lowercase() }
            RemoteSortMode.DATE -> if (folderSortAscending) list.sortedBy { it.dateModifiedMs } else list.sortedByDescending { it.dateModifiedMs }
            RemoteSortMode.SIZE, RemoteSortMode.DURATION -> if (folderSortAscending) list.sortedBy { it.videoCount } else list.sortedByDescending { it.videoCount }
        }
        sorted.sortedByDescending { pinnedFolders.contains(it.path) }
    }

    val filteredVideos = remember(videos, searchQuery, activeVideoSortMode, activeVideoSortAscending) {
        val q = searchQuery.trim()
        val list = if (q.isEmpty()) videos else videos.filter { it.name.contains(q, ignoreCase = true) }
        when (activeVideoSortMode) {
            RemoteSortMode.NAME -> if (activeVideoSortAscending) list.sortedBy { it.name.lowercase() } else list.sortedByDescending { it.name.lowercase() }
            RemoteSortMode.DATE -> if (activeVideoSortAscending) list.sortedBy { it.dateModifiedMs } else list.sortedByDescending { it.dateModifiedMs }
            RemoteSortMode.SIZE -> if (activeVideoSortAscending) list.sortedBy { it.sizeBytes } else list.sortedByDescending { it.sizeBytes }
            RemoteSortMode.DURATION -> if (activeVideoSortAscending) list.sortedBy { it.durationMs } else list.sortedByDescending { it.durationMs }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val totalCount = if (selectedFolder == null) (filteredFolders.size + searchMatchingVideos.size) else filteredVideos.size

            val onDownloadSelected: () -> Unit = {
                val toDownload = if (selectedFolder != null) {
                    filteredVideos.filter { selectedIds.contains(it.id) }
                } else emptyList()
                selectionMode = false
                selectedIds = emptySet()
                if (toDownload.isNotEmpty()) {
                    downloadJob?.cancel()
                    downloadJob = scope.launch {
                        var successCount = 0
                        toDownload.forEach { item ->
                            downloadingItem = item
                            downloadBytesCopied = 0L
                            downloadBytesTotal = item.sizeBytes
                            val result = RemoteMediaDownloader.downloadMediaFile(
                                context = context,
                                item = item,
                                storageManager = storageManager,
                                onProgress = { copied, total ->
                                    downloadBytesCopied = copied
                                    downloadBytesTotal = total
                                }
                            )
                            if (result.isSuccess) {
                                successCount++
                            } else if (toDownload.size == 1) {
                                val err = NetworkErrorSanitizer.sanitize(result.exceptionOrNull())
                                Toast.makeText(context, "Download failed: $err", Toast.LENGTH_LONG).show()
                            }
                        }
                        downloadingItem = null
                        if (successCount > 0) {
                            val msg = if (toDownload.size == 1) {
                                "Downloaded ${toDownload[0].name} to Downloads/FreedomPlayer"
                            } else {
                                "Downloaded $successCount of ${toDownload.size} videos to Downloads/FreedomPlayer"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }

            val onShareSelected: () -> Unit = {
                val first = filteredVideos.firstOrNull { selectedIds.contains(it.id) }
                if (first != null) {
                    scope.launch {
                        val uri = storageManager.resolveStreamUri(first).getOrNull()
                        if (uri != null) {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, first.name)
                                putExtra(Intent.EXTRA_TEXT, uri)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share stream link"))
                        }
                    }
                }
                selectionMode = false
                selectedIds = emptySet()
            }

            val onOpenWithSelected: () -> Unit = {
                val first = filteredVideos.firstOrNull { selectedIds.contains(it.id) }
                if (first != null) {
                    scope.launch {
                        val uri = storageManager.resolveStreamUri(first).getOrNull()
                        if (uri != null) {
                            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(Uri.parse(uri), "video/*")
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            try {
                                context.startActivity(Intent.createChooser(viewIntent, "Open video with"))
                            } catch (e: Exception) {
                                Toast.makeText(context, "No external video player found", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
                selectionMode = false
                selectedIds = emptySet()
            }

            val onCopyPathSelected: () -> Unit = {
                val targetPath = if (selectedFolder != null) {
                    filteredVideos.firstOrNull { selectedIds.contains(it.id) }?.path
                } else {
                    filteredFolders.firstOrNull { selectedIds.contains(it.id) }?.path
                }
                if (targetPath != null) {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cb?.setPrimaryClip(ClipData.newPlainText("Remote Path", targetPath))
                    Toast.makeText(context, "Path copied to clipboard", Toast.LENGTH_SHORT).show()
                }
                selectionMode = false
                selectedIds = emptySet()
            }

            val headerTitle = remember(selectedFolder, profile.name, profile.username, profile.type, profile.host) {
                if (selectedFolder != null) {
                    selectedFolder!!.name
                } else {
                    val raw = profile.name.trim()
                    val isDefaultOrRawAddress = raw.isBlank() ||
                            raw.contains(profile.host) ||
                            raw.equals(profile.type.name, ignoreCase = true) ||
                            raw.startsWith("${profile.type.name} (", ignoreCase = true) ||
                            raw.equals("${profile.type.name} Server", ignoreCase = true) ||
                            raw.equals("${profile.type.name} Storage", ignoreCase = true)
                    if (isDefaultOrRawAddress) {
                        if (profile.username.isNotBlank()) profile.username else profile.type.name
                    } else {
                        raw
                    }
                }
            }

            RemoteViewerHeader(
                title = headerTitle,
                isInsideFolder = (selectedFolder != null),
                selectionMode = selectionMode,
                selectedCount = selectedIds.size,
                totalCount = totalCount,
                isSearchActive = isSearchActive,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onSearchActiveChange = { isSearchActive = it },
                onClearSelection = {
                    selectionMode = false
                    selectedIds = emptySet()
                },
                onSelectAll = {
                    val all = if (selectedFolder == null) filteredFolders.map { it.id }.toSet() else filteredVideos.map { it.id }.toSet()
                    selectedIds = if (selectedIds.size == all.size) emptySet() else all
                },
                onDelete = { showDeleteDialog = true },
                onProperties = { showPropertiesDialog = true },
                onRename = { showRenameDialog = true },
                onDownload = onDownloadSelected,
                onShare = onShareSelected,
                onCopyPath = onCopyPathSelected,
                onOpenWith = onOpenWithSelected,
                onBackClicked = {
                    if (selectedFolder != null) {
                        selectedFolder = null
                        storageManager.setActiveFolderPath(profile.id, null)
                    } else {
                        onBack()
                    }
                },
                onOpenSort = { showSortDialog = true },
                onRefresh = {
                    if (selectedFolder != null) selectedFolder?.let { loadFolderVideos(it) } else loadServerFolders(forceRefresh = true)
                },
                onOpenViewType = { showViewTypeDialog = true },
                onOpenGroupBy = { showGroupByDialog = true },
                onOpenColumnCount = { showColumnCountDialog = true },
                onOpenFolderColor = { showFolderColorDialog = true },
                onOpenBadgeColor = { showBadgeColorDialog = true },
                onDisconnect = {
                    storageManager.setActiveFolderPath(profile.id, null)
                    onBack()
                },
                onMarkAs = { showMarkAsDialog = true },
                onTogglePin = if (selectedFolder == null && selectedIds.size == 1) {
                    {
                        val f = filteredFolders.firstOrNull { selectedIds.contains(it.id) }
                        if (f != null) {
                            storageManager.togglePinnedFolder(profile.id, f.path)
                            pinnedFolders = storageManager.getPinnedFolders(profile.id)
                        }
                        selectionMode = false
                        selectedIds = emptySet()
                    }
                } else null,
                isPinned = (selectedFolder == null && selectedIds.size == 1 && filteredFolders.any { selectedIds.contains(it.id) && pinnedFolders.contains(it.path) }),
                onToggleFavorite = if (selectedFolder != null && selectedIds.size == 1) {
                    {
                        val v = filteredVideos.firstOrNull { selectedIds.contains(it.id) }
                        if (v != null) {
                            storageManager.toggleFavoriteVideo(profile.id, v.path)
                            favoriteVideos = storageManager.getFavoriteVideos(profile.id)
                        }
                        selectionMode = false
                        selectedIds = emptySet()
                    }
                } else null,
                isFavorite = (selectedFolder != null && selectedIds.size == 1 && filteredVideos.any { selectedIds.contains(it.id) && favoriteVideos.contains(it.path) })
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        BasicText(
                            text = if (selectedFolder == null) "Scanning folders with videos..." else "Loading videos...",
                            style = TextStyle(color = colors.textSecondary, fontSize = 14.sp)
                        )
                    }
                } else if (errorMessage != null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                            BasicText(
                                text = errorMessage ?: "Unknown error",
                                style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 14.sp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.accent)
                                    .clickable {
                                        if (selectedFolder != null) selectedFolder?.let { loadFolderVideos(it) } else loadServerFolders(forceRefresh = true)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                BasicText(text = "Retry", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                } else if (selectedFolder == null) {
                    RemoteFolderGridContent(
                        folders = filteredFolders,
                        searchVideos = searchMatchingVideos,
                        pinnedFolders = pinnedFolders,
                        lastPlayedNetworkVideo = lastPlayedNetworkVideo,
                        cachedVideos = cachedServerVideos,
                        favoriteVideos = favoriteVideos,
                        watchStates = watchStates,
                        profileId = profile.id,
                        thumbnailLoader = thumbnailLoader,
                        storageManager = storageManager,
                        showUnplayedBadge = appSettings.showFolderUnplayedBadge,
                        showNewBadge = appSettings.newlyAddedTag,
                        showWatchedBadge = appSettings.alreadyPlayedTag,
                        isListView = isListView,
                        columnCount = folderColumnCount,
                        groupByOption = folderGroupByOption,
                        groupByAscending = folderGroupByAscending,
                        selectedIds = selectedIds,
                        selectionMode = selectionMode,
                        listState = folderListState,
                        gridState = folderGridState,
                        onFolderClick = { folder ->
                            if (selectionMode) {
                                selectedIds = if (selectedIds.contains(folder.id)) selectedIds - folder.id else selectedIds + folder.id
                            } else {
                                selectedFolder = folder
                            }
                        },
                        onFolderLongClick = { folder ->
                            triggerSelectionHaptic()
                            selectionMode = true
                            selectedIds = setOf(folder.id)
                        },
                        onVideoClick = { video ->
                            if (selectionMode) {
                                selectedIds = if (selectedIds.contains(video.id)) selectedIds - video.id else selectedIds + video.id
                            } else {
                                lastPlayedId = video.id
                                scope.launch {
                                    val uri = storageManager.resolveStreamUri(video).getOrNull()
                                    if (uri != null) {
                                        val subs = storageManager.resolveSubtitleUris(video)
                                        storageManager.registerStreamMapping(uri, profile.id, video.path, video.name)
                                        storageManager.registerStreamSubtitles(uri, subs)
                                        storageManager.recordPlaybackStarted(profile.id, video.path, video.name, video.durationMs)
                                        onPlayVideo(video.name, uri, video.sizeBytes)
                                    } else {
                                        Toast.makeText(context, "Failed to resolve stream link", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        onVideoLongClick = { video ->
                            triggerSelectionHaptic()
                            selectionMode = true
                            selectedIds = setOf(video.id)
                        }
                    )
                } else {
                    RemoteVideoGridContent(
                        videos = filteredVideos,
                        isListView = isListView,
                        columnCount = activeVideoColumnCount,
                        groupByOption = activeVideoGroupByOption,
                        groupByAscending = activeVideoGroupByAscending,
                        selectedIds = selectedIds,
                        selectionMode = selectionMode,
                        lastPlayedId = lastPlayedId,
                        watchStates = watchStates,
                        lastPlayedNetworkVideo = lastPlayedNetworkVideo,
                        favoriteVideos = favoriteVideos,
                        profileId = profile.id,
                        thumbnailLoader = thumbnailLoader,
                        storageManager = storageManager,
                        showNewBadge = appSettings.newlyAddedTag,
                        showWatchedBadge = appSettings.alreadyPlayedTag,
                        listState = videoListState,
                        gridState = videoGridState,
                        onVideoClick = { video ->
                            if (selectionMode) {
                                selectedIds = if (selectedIds.contains(video.id)) selectedIds - video.id else selectedIds + video.id
                            } else {
                                lastPlayedId = video.id
                                scope.launch {
                                    val uri = storageManager.resolveStreamUri(video).getOrNull()
                                    if (uri != null) {
                                        val subs = storageManager.resolveSubtitleUris(video)
                                        storageManager.registerStreamMapping(uri, profile.id, video.path, video.name)
                                        storageManager.registerStreamSubtitles(uri, subs)
                                        storageManager.recordPlaybackStarted(profile.id, video.path, video.name, video.durationMs)
                                        onPlayVideo(video.name, uri, video.sizeBytes)
                                    } else {
                                        Toast.makeText(context, "Failed to resolve stream link", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        onVideoLongClick = { video ->
                            triggerSelectionHaptic()
                            selectionMode = true
                            selectedIds = setOf(video.id)
                        }
                    )
                }
            }

            RemoteDownloadProgressBar(
                downloadingItem = downloadingItem,
                downloadBytesCopied = downloadBytesCopied,
                downloadBytesTotal = downloadBytesTotal
            )
        }

        if (!selectionMode && !isLoading) {
            RemotePlayFab(
                modifier = Modifier.align(Alignment.BottomEnd),
                isMiniPlayerVisible = isMiniPlayerVisible,
                onClick = {
                    if (selectedFolder != null) {
                        val toPlay = filteredVideos.firstOrNull { it.path == lastPlayedNetworkVideo?.remotePath && profile.id == lastPlayedNetworkVideo?.serverId }
                            ?: filteredVideos
                                .filter { (watchStates["${profile.id}:${it.path}"]?.lastPlayedAtMs ?: 0L) > 0L }
                                .maxByOrNull { watchStates["${profile.id}:${it.path}"]?.lastPlayedAtMs ?: 0L }
                            ?: filteredVideos.firstOrNull()

                        if (toPlay != null) {
                            scope.launch {
                                val uri = storageManager.resolveStreamUri(toPlay).getOrNull()
                                if (uri != null) {
                                    storageManager.registerStreamMapping(uri, profile.id, toPlay.path, toPlay.name)
                                    storageManager.recordPlaybackStarted(profile.id, toPlay.path, toPlay.name, toPlay.durationMs)
                                    onPlayVideo(toPlay.name, uri, toPlay.sizeBytes)
                                } else {
                                    Toast.makeText(context, "Failed to resolve stream link", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            Toast.makeText(context, "No videos in this folder", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val lp = lastPlayedNetworkVideo
                        if (lp != null && lp.serverId == profile.id) {
                            scope.launch {
                                val item = RemoteMediaItem(
                                    id = lp.remotePath,
                                    name = lp.title,
                                    path = lp.remotePath,
                                    sizeBytes = 0L,
                                    dateModifiedMs = 0L,
                                    serverId = profile.id,
                                    serverType = profile.type,
                                    durationMs = lp.durationMs
                                )
                                val uri = storageManager.resolveStreamUri(item).getOrNull()
                                if (uri != null) {
                                    storageManager.registerStreamMapping(uri, profile.id, lp.remotePath, lp.title)
                                    storageManager.recordPlaybackStarted(profile.id, lp.remotePath, lp.title, lp.durationMs)
                                    onPlayVideo(lp.title, uri, 0L)
                                } else {
                                    Toast.makeText(context, "Cannot resume last played video", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            Toast.makeText(context, "Select a folder to play", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
        }
    }

    if (showSortDialog) {
        val isFolderView = (selectedFolder == null)
        RemoteSortDialog(
            isFolderView = isFolderView,
            currentMode = if (isFolderView) folderSortMode else activeVideoSortMode,
            currentAscending = if (isFolderView) folderSortAscending else activeVideoSortAscending,
            initialApplyToAll = if (isFolderView) false else !isCurrentFolderCustomSort,
            onDismiss = { showSortDialog = false },
            onApply = { mode, asc, applyToAll ->
                if (isFolderView) {
                    folderSortMode = mode
                    folderSortAscending = asc
                    viewPrefs.saveFolderSort(profile.id, mode, asc)
                    if (applyToAll) {
                        globalVideoSortMode = mode
                        globalVideoSortAscending = asc
                        viewPrefs.saveGlobalVideoSort(profile.id, mode, asc)
                        viewPrefs.clearAllPerFolderSorts(profile.id)
                        perFolderSortMap = emptyMap()
                    }
                } else {
                    val fPath = selectedFolder?.path
                    if (!applyToAll && fPath != null) {
                        viewPrefs.savePerFolderSort(profile.id, fPath, mode, asc)
                        perFolderSortMap = viewPrefs.getPerFolderSortMap(profile.id)
                    } else {
                        globalVideoSortMode = mode
                        globalVideoSortAscending = asc
                        viewPrefs.saveGlobalVideoSort(profile.id, mode, asc)
                        if (fPath != null) {
                            viewPrefs.clearPerFolderSort(profile.id, fPath)
                        }
                        perFolderSortMap = viewPrefs.getPerFolderSortMap(profile.id)
                    }
                }
            }
        )
    }

    if (showViewTypeDialog) {
        val isFolderView = (selectedFolder == null)
        RemoteViewTypeDialog(
            isFolderView = isFolderView,
            currentIsList = isListView,
            initialFolderOnly = if (isFolderView) false else isCurrentFolderCustomViewType,
            onDismiss = { showViewTypeDialog = false },
            onApply = { isList, folderOnly ->
                if (isFolderView) {
                    folderIsListView = isList
                    viewPrefs.saveFolderIsListView(profile.id, isList)
                    if (folderOnly) {
                        globalVideoIsListView = isList
                        viewPrefs.saveGlobalVideoIsListView(profile.id, isList)
                        viewPrefs.clearAllPerFolderViewTypes(profile.id)
                        perFolderViewTypeMap = emptyMap()
                    }
                } else {
                    val fPath = selectedFolder?.path
                    if (folderOnly && fPath != null) {
                        viewPrefs.savePerFolderViewType(profile.id, fPath, isList)
                        perFolderViewTypeMap = viewPrefs.getPerFolderViewTypeMap(profile.id)
                    } else {
                        globalVideoIsListView = isList
                        viewPrefs.saveGlobalVideoIsListView(profile.id, isList)
                        if (fPath != null) {
                            viewPrefs.clearPerFolderViewType(profile.id, fPath)
                        }
                        perFolderViewTypeMap = viewPrefs.getPerFolderViewTypeMap(profile.id)
                    }
                }
            }
        )
    }

    if (showColumnCountDialog) {
        val isFolderView = (selectedFolder == null)
        val currentCols = if (isFolderView) folderColumnCount else activeVideoColumnCount
        val initFolderOnly = if (isFolderView) false else isCurrentFolderCustomColumnCount
        RemoteColumnCountDialog(
            isFolderView = isFolderView,
            currentCount = currentCols,
            initialFolderOnly = initFolderOnly,
            onDismiss = { showColumnCountDialog = false },
            onApply = { count, folderOnly ->
                if (isFolderView) {
                    folderColumnCount = count
                    viewPrefs.saveFolderColumnCount(profile.id, count)
                    if (folderOnly) {
                        globalVideoColumnCount = count
                        viewPrefs.saveGlobalVideoColumnCount(profile.id, count)
                        viewPrefs.clearAllPerFolderColumnCounts(profile.id)
                        perFolderColumnCountMap = emptyMap()
                    }
                } else {
                    val fPath = selectedFolder?.path
                    if (folderOnly && fPath != null) {
                        viewPrefs.savePerFolderColumnCount(profile.id, fPath, count)
                        perFolderColumnCountMap = viewPrefs.getPerFolderColumnCountMap(profile.id)
                    } else {
                        globalVideoColumnCount = count
                        viewPrefs.saveGlobalVideoColumnCount(profile.id, count)
                        if (fPath != null) {
                            viewPrefs.clearPerFolderColumnCount(profile.id, fPath)
                        }
                        perFolderColumnCountMap = viewPrefs.getPerFolderColumnCountMap(profile.id)
                    }
                }
            }
        )
    }

    if (showGroupByDialog) {
        val isFolderView = (selectedFolder == null)
        val currentGroup = if (isFolderView) folderGroupByOption else activeVideoGroupByOption
        val currentAsc = if (isFolderView) folderGroupByAscending else activeVideoGroupByAscending
        val initFolderOnly = if (isFolderView) false else isCurrentFolderCustomGroup
        RemoteGroupByDialog(
            isFolderView = isFolderView,
            currentGroup = currentGroup,
            currentAscending = currentAsc,
            initialFolderOnly = initFolderOnly,
            onDismiss = { showGroupByDialog = false },
            onConfirm = { opt, asc, folderOnly ->
                if (isFolderView) {
                    folderGroupByOption = opt
                    folderGroupByAscending = asc
                    viewPrefs.saveFolderGroupBy(profile.id, opt, asc)
                    if (folderOnly) {
                        globalVideoGroupByOption = opt
                        globalVideoGroupByAscending = asc
                        viewPrefs.saveGlobalVideoGroupBy(profile.id, opt, asc)
                        viewPrefs.clearAllPerFolderGroups(profile.id)
                        perFolderGroupMap = emptyMap()
                    }
                } else {
                    val fPath = selectedFolder?.path
                    if (folderOnly && fPath != null) {
                        viewPrefs.savePerFolderGroup(profile.id, fPath, opt, asc)
                        perFolderGroupMap = viewPrefs.getPerFolderGroupMap(profile.id)
                    } else {
                        globalVideoGroupByOption = opt
                        globalVideoGroupByAscending = asc
                        viewPrefs.saveGlobalVideoGroupBy(profile.id, opt, asc)
                        if (fPath != null) {
                            viewPrefs.clearPerFolderGroup(profile.id, fPath)
                        }
                        perFolderGroupMap = viewPrefs.getPerFolderGroupMap(profile.id)
                    }
                }
            }
        )
    }

    if (showDeleteDialog) {
        val count = selectedIds.size
        RemoteDeleteConfirmDialog(
            count = count,
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                val toDelete = if (selectedFolder != null) {
                    filteredVideos.filter { it.id in selectedIds }
                } else {
                    filteredFolders
                        .filter { it.id in selectedIds }
                        .map { folder ->
                            RemoteMediaItem(
                                id = folder.id,
                                serverId = profile.id,
                                serverType = profile.type,
                                name = folder.name,
                                path = folder.path,
                                isDirectory = true,
                                dateModifiedMs = folder.dateModifiedMs
                            )
                        }
                }

                scope.launch {
                    var successCount = 0
                    var lastError: String? = null
                    toDelete.forEach { item ->
                        val res = storageManager.deleteItem(profile, item)
                        if (res.isSuccess) {
                            successCount++
                        } else {
                            lastError = res.exceptionOrNull()?.message
                        }
                    }
                    selectionMode = false
                    selectedIds = emptySet()
                    if (successCount > 0) {
                        Toast.makeText(context, "Deleted $successCount item(s)", Toast.LENGTH_SHORT).show()
                        selectedFolder?.let { loadFolderVideos(it) } ?: loadServerFolders(true)
                    } else {
                        val msg = lastError ?: "Server may be read-only"
                        Toast.makeText(context, "Delete failed: $msg", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    if (showPropertiesDialog) {
        if (selectedFolder != null) {
            val sel = filteredVideos.filter { it.id in selectedIds }
            if (sel.size == 1) {
                val it = sel[0]
                val durStr = if (it.durationMs > 0) {
                    val s = it.durationMs / 1000
                    String.format(Locale.US, "%d:%02d", s / 60, s % 60)
                } else "Unknown"
                RemotePropertiesDialog(
                    title = "Video Properties",
                    name = it.name,
                    path = it.path,
                    sizeBytes = it.sizeBytes,
                    detailLabel = "Duration",
                    detailValue = durStr,
                    dateMs = it.dateModifiedMs,
                    onDismiss = { showPropertiesDialog = false }
                )
            } else if (sel.size > 1) {
                val totalBytes = sel.sumOf { it.sizeBytes }
                RemotePropertiesDialog(
                    title = "Video Properties (${sel.size} items)",
                    name = "${sel.size} videos selected",
                    path = selectedFolder?.path ?: "",
                    sizeBytes = totalBytes,
                    detailLabel = "Server",
                    detailValue = "${profile.name} (${profile.type.name})",
                    dateMs = 0L,
                    onDismiss = { showPropertiesDialog = false }
                )
            } else {
                showPropertiesDialog = false
            }
        } else {
            val sel = filteredFolders.filter { it.id in selectedIds }
            if (sel.size == 1) {
                val f = sel[0]
                RemotePropertiesDialog(
                    title = "Folder Properties",
                    name = f.name,
                    path = f.path,
                    sizeBytes = 0L,
                    detailLabel = "Contains",
                    detailValue = "${f.videoCount} videos",
                    dateMs = f.dateModifiedMs,
                    onDismiss = { showPropertiesDialog = false }
                )
            } else if (sel.size > 1) {
                val totalVideos = sel.sumOf { it.videoCount }
                RemotePropertiesDialog(
                    title = "Folder Properties (${sel.size} items)",
                    name = "${sel.size} folders selected",
                    path = profile.pathOrShare,
                    sizeBytes = 0L,
                    detailLabel = "Total videos",
                    detailValue = "$totalVideos videos",
                    dateMs = 0L,
                    onDismiss = { showPropertiesDialog = false }
                )
            } else {
                showPropertiesDialog = false
            }
        }
    }

    if (showRenameDialog) {
        val targetItem = if (selectedFolder != null) {
            filteredVideos.firstOrNull { it.id in selectedIds }
        } else {
            filteredFolders.firstOrNull { it.id in selectedIds }?.let { folder ->
                RemoteMediaItem(
                    id = folder.id,
                    serverId = profile.id,
                    serverType = profile.type,
                    name = folder.name,
                    path = folder.path,
                    isDirectory = true,
                    dateModifiedMs = folder.dateModifiedMs
                )
            }
        }

        if (targetItem != null) {
            RemoteRenameDialog(
                currentName = targetItem.name,
                onDismiss = { showRenameDialog = false },
                onRename = { newName ->
                    showRenameDialog = false
                    scope.launch {
                        val res = storageManager.renameItem(profile, targetItem, newName)
                        selectionMode = false
                        selectedIds = emptySet()
                        if (res.isSuccess) {
                            Toast.makeText(context, "Renamed to $newName", Toast.LENGTH_SHORT).show()
                            if (selectedFolder != null) {
                                selectedFolder?.let { loadFolderVideos(it) }
                            } else {
                                loadServerFolders(forceRefresh = true)
                            }
                        } else {
                            val msg = res.exceptionOrNull()?.message ?: "Not permitted"
                            Toast.makeText(context, "Rename failed: $msg", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
        } else {
            showRenameDialog = false
        }
    }

    if (showMarkAsDialog) {
        RemoteMarkAsDialog(
            onDismiss = { showMarkAsDialog = false },
            onApply = { option ->
                showMarkAsDialog = false
                if (selectedFolder == null) {
                    val toUpdate = filteredFolders.filter { selectedIds.contains(it.id) }
                    toUpdate.forEach { folder ->
                        storageManager.markFolderWatchState(profile.id, folder.path, option)
                    }
                } else {
                    val toUpdate = filteredVideos.filter { selectedIds.contains(it.id) }
                    storageManager.markVideosWatchState(profile.id, toUpdate, option)
                }
                selectionMode = false
                selectedIds = emptySet()
            }
        )
    }

    if (showFolderColorDialog) {
        MaterialColorPickerDialog(
            title = "Folder Color",
            subtitle = "Choose an eye-friendly, balanced tone for folders.",
            initialHex = appSettings.customFolderColorHex,
            defaultColor = colors.folderColor,
            previewMode = ColorPickerPreviewMode.FOLDER,
            onColorSelected = { hex ->
                showFolderColorDialog = false
                onSettingsUpdated?.invoke(appSettings.copy(customFolderColorHex = hex))
                scope.launch(Dispatchers.IO) {
                    MediaLibraryStore(context).saveCustomFolderColor(hex)
                }
            },
            onDismiss = { showFolderColorDialog = false }
        )
    }

    if (showBadgeColorDialog) {
        MaterialColorPickerDialog(
            title = "Badge Color",
            subtitle = "Choose a color for folder counts and NEW video badges.",
            initialHex = appSettings.customBadgeColorHex,
            defaultColor = colors.accent,
            previewMode = ColorPickerPreviewMode.ACCENT,
            onColorSelected = { hex ->
                showBadgeColorDialog = false
                onSettingsUpdated?.invoke(appSettings.copy(customBadgeColorHex = hex))
                scope.launch(Dispatchers.IO) {
                    MediaLibraryStore(context).saveCustomBadgeColor(hex)
                }
            },
            onDismiss = { showBadgeColorDialog = false }
        )
    }
}

// -------------------------------------------------------------
// Sub-Composable: Selection Action Bar (Matches Local SelectionHeaderV2 1:1)
// -------------------------------------------------------------
@Composable
private fun RemoteSelectionHeaderV2(
    selectedCount: Int,
    totalCount: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onDelete: () -> Unit,
    onProperties: () -> Unit,
    onRename: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onCopyPath: () -> Unit,
    onOpenWith: () -> Unit,
    isInsideFolder: Boolean = false,
    onMarkAs: () -> Unit = {},
    onTogglePin: (() -> Unit)? = null,
    isPinned: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    isFavorite: Boolean = false
) {
    val colors = LocalFreedomColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .height(50.dp)
                .shadow(4.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(colors.chromeSurface)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Back Arrow Button to cancel selection
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_back),
                        contentDescription = "Cancel selection",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // 2. Counter Pill: "$selectedCount / $totalCount"
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "$selectedCount / $totalCount",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = colors.accent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // 3. Delete Button
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_delete),
                        contentDescription = "Delete",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 4. Info / Properties Button
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onProperties),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_info),
                        contentDescription = "Properties",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 5. Rename Button (single selection only)
                if (selectedCount == 1) {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRename),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(CoreUiR.drawable.ic_m3_edit),
                            contentDescription = "Rename",
                            colorFilter = ColorFilter.tint(colors.text),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 6. Download Button (videos only)
                if (isInsideFolder) {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDownload),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(CoreUiR.drawable.ic_m3_download),
                            contentDescription = "Download",
                            colorFilter = ColorFilter.tint(colors.text),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 7. Three Dots Overflow Menu
                Box {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { menuExpanded = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(CoreUiR.drawable.ic_m3_overflow),
                            contentDescription = "More options",
                            colorFilter = ColorFilter.tint(colors.text),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                if (menuExpanded) {
                    Popup(
                        alignment = Alignment.TopEnd,
                        onDismissRequest = { menuExpanded = false },
                        properties = PopupProperties(focusable = true)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(top = 48.dp, end = 6.dp)
                                .width(220.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.surfaceContainerHigh)
                                .padding(vertical = 8.dp)
                        ) {
                            val isAllSelected = selectedCount == totalCount && totalCount > 0
                            RemoteMenuItem(if (isAllSelected) "Deselect all" else "Select all") {
                                menuExpanded = false
                                if (isAllSelected) onClose() else onSelectAll()
                            }

                            if (isInsideFolder) {
                                RemoteMenuItem("Download to device") {
                                    menuExpanded = false
                                    onDownload()
                                }

                                RemoteMenuItem("Share stream link") {
                                    menuExpanded = false
                                    onShare()
                                }
                            }

                            RemoteMenuItem("Mark as...") {
                                menuExpanded = false
                                onMarkAs()
                            }

                            if (!isInsideFolder && selectedCount == 1 && onTogglePin != null) {
                                RemoteMenuItem(if (isPinned) "Unpin folder" else "Pin folder") {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            }

                            if (isInsideFolder && onToggleFavorite != null) {
                                RemoteMenuItem(if (isFavorite) "Remove from Favorites" else "Add to Favorites") {
                                    menuExpanded = false
                                    onToggleFavorite()
                                }
                            }

                            if (selectedCount == 1) {
                                if (isInsideFolder) {
                                    RemoteMenuItem("Open with") {
                                        menuExpanded = false
                                        onOpenWith()
                                    }
                                }
                                RemoteMenuItem("Copy path to clipboard") {
                                    menuExpanded = false
                                    onCopyPath()
                                }
                            }

                            RemoteMenuItem("Properties") {
                                menuExpanded = false
                                onProperties()
                            }

                            RemoteMenuItem("Delete", isDestructive = true) {
                                menuExpanded = false
                                onDelete()
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

// -------------------------------------------------------------
// Sub-Composable: Header (Pill Search / Selection Switcher)
// -------------------------------------------------------------
@Composable
private fun RemoteViewerHeader(
    title: String,
    isInsideFolder: Boolean,
    selectionMode: Boolean,
    selectedCount: Int,
    totalCount: Int,
    isSearchActive: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchActiveChange: (Boolean) -> Unit,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onDelete: () -> Unit,
    onProperties: () -> Unit,
    onRename: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onCopyPath: () -> Unit,
    onOpenWith: () -> Unit,
    onBackClicked: () -> Unit,
    onOpenSort: () -> Unit,
    onRefresh: () -> Unit,
    onOpenViewType: () -> Unit,
    onOpenGroupBy: () -> Unit,
    onOpenColumnCount: () -> Unit,
    onOpenFolderColor: (() -> Unit)? = null,
    onOpenBadgeColor: (() -> Unit)? = null,
    onDisconnect: () -> Unit,
    onMarkAs: () -> Unit = {},
    onTogglePin: (() -> Unit)? = null,
    isPinned: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    isFavorite: Boolean = false
) {
    val colors = LocalFreedomColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    if (selectionMode) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .statusBarsPadding()
        ) {
            RemoteSelectionHeaderV2(
                selectedCount = selectedCount,
                totalCount = totalCount,
                onClose = onClearSelection,
                onSelectAll = onSelectAll,
                onDelete = onDelete,
                onProperties = onProperties,
                onRename = onRename,
                onDownload = onDownload,
                onShare = onShare,
                onCopyPath = onCopyPath,
                onOpenWith = onOpenWith,
                isInsideFolder = isInsideFolder,
                onMarkAs = onMarkAs,
                onTogglePin = onTogglePin,
                isPinned = isPinned,
                onToggleFavorite = onToggleFavorite,
                isFavorite = isFavorite
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .statusBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .height(50.dp)
                    .shadow(4.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(colors.chromeSurface)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isSearchActive) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .touchTarget()
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onSearchActiveChange(false)
                                    onSearchQueryChange("")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(CoreUiR.drawable.ic_m3_back),
                                contentDescription = "Back",
                                colorFilter = ColorFilter.tint(colors.text),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = TextStyle(color = colors.text, fontSize = 15.sp),
                            cursorBrush = SolidColor(colors.accent),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) {
                                    BasicText(
                                        text = if (isInsideFolder) "Search videos..." else "Search folders...",
                                        style = TextStyle(color = colors.textSecondary.copy(alpha = 0.65f), fontSize = 15.sp)
                                    )
                                }
                                inner()
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .touchTarget()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onSearchQueryChange("") },
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(CoreUiR.drawable.ic_m3_close),
                                    contentDescription = "Clear",
                                    colorFilter = ColorFilter.tint(colors.textSecondary),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .touchTarget()
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onBackClicked),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(CoreUiR.drawable.ic_m3_back),
                                contentDescription = "Back",
                                colorFilter = ColorFilter.tint(colors.text),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        BasicText(
                            text = cleanDisplayTitle(title),
                            style = TextStyle(
                                color = colors.text,
                                fontSize = 16.sp,
                                fontFamily = FontFamily.Default,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                                .clickable { onSearchActiveChange(true) }
                        )
                        Box(
                            modifier = Modifier
                                .touchTarget()
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { onSearchActiveChange(true) },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(CoreUiR.drawable.ic_m3_search),
                                contentDescription = "Search",
                                colorFilter = ColorFilter.tint(colors.textSecondary),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .touchTarget()
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenSort),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(CoreUiR.drawable.ic_m3_sort),
                                contentDescription = "Sort",
                                colorFilter = ColorFilter.tint(colors.text),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box {
                            Box(
                                modifier = Modifier
                                    .touchTarget()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { menuExpanded = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(CoreUiR.drawable.ic_m3_overflow),
                                    contentDescription = "More options",
                                    colorFilter = ColorFilter.tint(colors.text),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (menuExpanded) {
                                Popup(
                                    alignment = Alignment.TopEnd,
                                    onDismissRequest = { menuExpanded = false },
                                    properties = PopupProperties(focusable = true)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .padding(top = 44.dp, end = 4.dp)
                                            .width(210.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(colors.surfaceContainerHigh)
                                            .padding(vertical = 8.dp)
                                    ) {
                                        RemoteMenuItem("Refresh") { menuExpanded = false; onRefresh() }
                                        RemoteMenuItem("Change view type") { menuExpanded = false; onOpenViewType() }
                                        RemoteMenuItem("Group by") { menuExpanded = false; onOpenGroupBy() }
                                        RemoteMenuItem("Column count") { menuExpanded = false; onOpenColumnCount() }
                                        if (!isInsideFolder && onOpenFolderColor != null) {
                                            RemoteMenuItem("Folder color") { menuExpanded = false; onOpenFolderColor() }
                                        }
                                        if (onOpenBadgeColor != null) {
                                            RemoteMenuItem("Badge color") { menuExpanded = false; onOpenBadgeColor() }
                                        }
                                        RemoteMenuItem("Disconnect", isDestructive = true) { menuExpanded = false; onDisconnect() }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteMenuItem(text: String, isDestructive: Boolean = false, onClick: () -> Unit) {
    val colors = LocalFreedomColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        BasicText(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(color = if (isDestructive) FreedomPalette.DangerRed else colors.text, fontSize = 14.sp)
        )
    }
}

private fun formatRemoteDateDaily(ms: Long): String {
    if (ms <= 0L) return "Unknown date"
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ms))
}

private fun formatRemoteDateMonthly(ms: Long): String {
    if (ms <= 0L) return "Unknown date"
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(ms))
}

private fun <T> groupRemoteByDate(
    items: List<T>,
    groupByOption: String,
    ascending: Boolean,
    dateSelector: (T) -> Long
): Map<String, List<T>> {
    val formatter: (Long) -> String = when (groupByOption) {
        "Last modified (daily)" -> ::formatRemoteDateDaily
        "Last modified (monthly)" -> ::formatRemoteDateMonthly
        else -> return mapOf("" to items)
    }
    val grouped = items.groupBy { formatter(dateSelector(it)) }
    val sorted = grouped.entries.sortedBy { entry ->
        val time = entry.value.firstOrNull()?.let(dateSelector) ?: 0L
        if (ascending) time else -time
    }
    return sorted.associate { it.key to it.value }
}

// -------------------------------------------------------------
// Sub-Composable: Folders Grid & List Content
// -------------------------------------------------------------
@Composable
private fun RemoteFolderGridContent(
    folders: List<RemoteMediaFolder>,
    searchVideos: List<RemoteMediaItem> = emptyList(),
    pinnedFolders: Set<String> = emptySet(),
    lastPlayedNetworkVideo: LastPlayedNetworkVideo? = null,
    cachedVideos: List<RemoteMediaItem> = emptyList(),
    favoriteVideos: Set<String> = emptySet(),
    watchStates: Map<String, RemoteWatchState> = emptyMap(),
    profileId: String,
    thumbnailLoader: NetworkThumbnailLoader,
    storageManager: NetworkStorageManager,
    showUnplayedBadge: Boolean = true,
    showNewBadge: Boolean = true,
    showWatchedBadge: Boolean = true,
    isListView: Boolean,
    columnCount: Int,
    groupByOption: String = RemoteBrowserViewPrefs.DEFAULT_GROUP_BY,
    groupByAscending: Boolean = true,
    selectedIds: Set<String>,
    selectionMode: Boolean,
    listState: LazyListState,
    gridState: LazyGridState,
    onFolderClick: (RemoteMediaFolder) -> Unit,
    onFolderLongClick: (RemoteMediaFolder) -> Unit,
    onVideoClick: (RemoteMediaItem) -> Unit,
    onVideoLongClick: (RemoteMediaItem) -> Unit
) {
    val colors = LocalFreedomColors.current
    val groupedFolders = remember(folders, groupByOption, groupByAscending) {
        groupRemoteByDate(folders, groupByOption, groupByAscending) { it.dateModifiedMs }
    }

    if (folders.isEmpty() && searchVideos.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            BasicText(text = "No folders or videos found", style = TextStyle(color = colors.textSecondary, fontSize = 14.sp))
        }
    } else if (isListView) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (folders.isNotEmpty()) {
                    if (searchVideos.isNotEmpty()) {
                        item {
                            BasicText(
                                text = "Folders (${folders.size})",
                                style = TextStyle(color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 4.dp)
                            )
                        }
                    }
                    groupedFolders.forEach { (groupTitle, foldersInGroup) ->
                        if (groupTitle.isNotBlank()) {
                            item(key = "f_header_$groupTitle") {
                                BasicText(
                                    text = groupTitle,
                                    style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp)
                                )
                            }
                        }
                        items(foldersInGroup, key = { "f_${it.id}" }) { folder ->
                            val isLp = lastPlayedNetworkVideo?.let { lp ->
                                lp.serverId == profileId && (
                                    lp.remotePath.startsWith(folder.path) ||
                                    lp.remotePath.substringBeforeLast('/') == folder.path ||
                                    lp.remotePath.endsWith(folder.path) ||
                                    cachedVideos.any {
                                        (it.path == lp.remotePath || it.path.endsWith(lp.remotePath) || lp.remotePath.endsWith(it.path)) &&
                                        (it.path.startsWith(folder.path) || folder.path == it.path || folder.path == it.path.substringBeforeLast('/'))
                                    }
                                )
                            } ?: false
                            val unplayed = storageManager.getFolderUnplayedCount(profileId, folder.path, folder.videoCount)
                            val isPinned = pinnedFolders.contains(folder.path)
                            RemoteMediaFolderListRow(
                                folder = folder,
                                isSelected = selectedIds.contains(folder.id),
                                isLastPlayed = isLp,
                                unplayedCount = unplayed,
                                showUnplayedBadge = showUnplayedBadge,
                                isPinned = isPinned,
                                selectionMode = selectionMode,
                                onClick = { onFolderClick(folder) },
                                onLongClick = { onFolderLongClick(folder) }
                            )
                        }
                    }
                }

                if (searchVideos.isNotEmpty()) {
                    item {
                        BasicText(
                            text = "Videos (${searchVideos.size})",
                            style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(start = 6.dp, top = 14.dp, bottom = 4.dp)
                        )
                    }
                    items(searchVideos, key = { "v_${it.id}" }) { video ->
                        val ws = watchStates["$profileId:${video.path}"]
                        val isLp = lastPlayedNetworkVideo?.let { lp ->
                            lp.serverId == profileId && lp.remotePath == video.path
                        } ?: false
                        val isFav = favoriteVideos.contains(video.path)
                        RemoteVideoListRow(
                            item = video,
                            thumbnailLoader = thumbnailLoader,
                            storageManager = storageManager,
                            watchState = ws,
                            isLastPlayed = isLp,
                            isSelected = selectedIds.contains(video.id),
                            isFavorite = isFav,
                            selectionMode = selectionMode,
                            showNewBadge = showNewBadge,
                            showWatchedBadge = showWatchedBadge,
                            onClick = { onVideoClick(video) },
                            onLongClick = { onVideoLongClick(video) }
                        )
                    }
                }
            }
            LazyListFastScrollbar(listState = listState, modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight())
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columnCount),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, top = 8.dp, end = 14.dp, bottom = 80.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (folders.isNotEmpty()) {
                    if (searchVideos.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            BasicText(
                                text = "Folders (${folders.size})",
                                style = TextStyle(color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
                            )
                        }
                    }
                    groupedFolders.forEach { (groupTitle, foldersInGroup) ->
                        if (groupTitle.isNotBlank()) {
                            item(key = "fg_header_$groupTitle", span = { GridItemSpan(maxLineSpan) }) {
                                BasicText(
                                    text = groupTitle,
                                    style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp)
                                )
                            }
                        }
                        items(foldersInGroup, key = { "f_${it.id}" }) { folder ->
                            val isLp = lastPlayedNetworkVideo?.let { lp ->
                                lp.serverId == profileId && (
                                    lp.remotePath.startsWith(folder.path) ||
                                    lp.remotePath.substringBeforeLast('/') == folder.path ||
                                    lp.remotePath.endsWith(folder.path) ||
                                    cachedVideos.any {
                                        (it.path == lp.remotePath || it.path.endsWith(lp.remotePath) || lp.remotePath.endsWith(it.path)) &&
                                        (it.path.startsWith(folder.path) || folder.path == it.path || folder.path == it.path.substringBeforeLast('/'))
                                    }
                                )
                            } ?: false
                            val unplayed = storageManager.getFolderUnplayedCount(profileId, folder.path, folder.videoCount)
                            val isPinned = pinnedFolders.contains(folder.path)
                            RemoteMediaFolderCard(
                                folder = folder,
                                isSelected = selectedIds.contains(folder.id),
                                isLastPlayed = isLp,
                                unplayedCount = unplayed,
                                showUnplayedBadge = showUnplayedBadge,
                                isPinned = isPinned,
                                selectionMode = selectionMode,
                                onClick = { onFolderClick(folder) },
                                onLongClick = { onFolderLongClick(folder) }
                            )
                        }
                    }
                }

                if (searchVideos.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        BasicText(
                            text = "Videos (${searchVideos.size})",
                            style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 4.dp)
                        )
                    }
                    items(searchVideos, key = { "v_${it.id}" }) { video ->
                        val ws = watchStates["$profileId:${video.path}"]
                        val isLp = lastPlayedNetworkVideo?.let { lp ->
                            lp.serverId == profileId && lp.remotePath == video.path
                        } ?: false
                        val isFav = favoriteVideos.contains(video.path)
                        RemoteVideoCard(
                            item = video,
                            thumbnailLoader = thumbnailLoader,
                            storageManager = storageManager,
                            watchState = ws,
                            isLastPlayed = isLp,
                            isSelected = selectedIds.contains(video.id),
                            isFavorite = isFav,
                            selectionMode = selectionMode,
                            showNewBadge = showNewBadge,
                            showWatchedBadge = showWatchedBadge,
                            onClick = { onVideoClick(video) },
                            onLongClick = { onVideoLongClick(video) }
                        )
                    }
                }
            }
            LazyGridFastScrollbar(gridState = gridState, modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight())
        }
    }
}

// -------------------------------------------------------------
// Sub-Composable: Videos Grid & List Content
// -------------------------------------------------------------
@Composable
private fun RemoteVideoGridContent(
    videos: List<RemoteMediaItem>,
    isListView: Boolean,
    columnCount: Int,
    groupByOption: String = RemoteBrowserViewPrefs.DEFAULT_GROUP_BY,
    groupByAscending: Boolean = true,
    selectedIds: Set<String>,
    selectionMode: Boolean,
    lastPlayedId: String?,
    watchStates: Map<String, RemoteWatchState>,
    lastPlayedNetworkVideo: LastPlayedNetworkVideo?,
    favoriteVideos: Set<String> = emptySet(),
    profileId: String,
    thumbnailLoader: NetworkThumbnailLoader,
    storageManager: NetworkStorageManager,
    showNewBadge: Boolean = true,
    showWatchedBadge: Boolean = true,
    listState: LazyListState,
    gridState: LazyGridState,
    onVideoClick: (RemoteMediaItem) -> Unit,
    onVideoLongClick: (RemoteMediaItem) -> Unit
) {
    val colors = LocalFreedomColors.current
    val groupedVideos = remember(videos, groupByOption, groupByAscending) {
        groupRemoteByDate(videos, groupByOption, groupByAscending) { it.dateModifiedMs }
    }

    if (videos.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            BasicText(text = "No videos in this folder", style = TextStyle(color = colors.textSecondary, fontSize = 14.sp))
        }
    } else if (isListView) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                groupedVideos.forEach { (groupTitle, videosInGroup) ->
                    if (groupTitle.isNotBlank()) {
                        item(key = "vl_header_$groupTitle") {
                            BasicText(
                                text = groupTitle,
                                style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 4.dp)
                            )
                        }
                    }
                    items(videosInGroup, key = { it.id }) { video ->
                        val ws = watchStates["$profileId:${video.path}"]
                        val isLp = video.id == lastPlayedId || (lastPlayedNetworkVideo?.serverId == profileId && lastPlayedNetworkVideo?.remotePath == video.path)
                        val isFav = favoriteVideos.contains(video.path)
                        RemoteVideoListRow(
                            item = video,
                            thumbnailLoader = thumbnailLoader,
                            storageManager = storageManager,
                            watchState = ws,
                            isLastPlayed = isLp,
                            isSelected = selectedIds.contains(video.id),
                            isFavorite = isFav,
                            selectionMode = selectionMode,
                            showNewBadge = showNewBadge,
                            showWatchedBadge = showWatchedBadge,
                            onClick = { onVideoClick(video) },
                            onLongClick = { onVideoLongClick(video) }
                        )
                    }
                }
            }
            LazyListFastScrollbar(listState = listState, modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight())
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columnCount),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, top = 8.dp, end = 14.dp, bottom = 80.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                groupedVideos.forEach { (groupTitle, videosInGroup) ->
                    if (groupTitle.isNotBlank()) {
                        item(key = "vg_header_$groupTitle", span = { GridItemSpan(maxLineSpan) }) {
                            BasicText(
                                text = groupTitle,
                                style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp)
                            )
                        }
                    }
                    items(videosInGroup, key = { it.id }) { video ->
                        val ws = watchStates["$profileId:${video.path}"]
                        val isLp = video.id == lastPlayedId || (lastPlayedNetworkVideo?.serverId == profileId && lastPlayedNetworkVideo?.remotePath == video.path)
                        val isFav = favoriteVideos.contains(video.path)
                        RemoteVideoCard(
                            item = video,
                            thumbnailLoader = thumbnailLoader,
                            storageManager = storageManager,
                            watchState = ws,
                            isLastPlayed = isLp,
                            isSelected = selectedIds.contains(video.id),
                            isFavorite = isFav,
                            selectionMode = selectionMode,
                            showNewBadge = showNewBadge,
                            showWatchedBadge = showWatchedBadge,
                            onClick = { onVideoClick(video) },
                            onLongClick = { onVideoLongClick(video) }
                        )
                    }
                }
            }
            LazyGridFastScrollbar(gridState = gridState, modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight())
        }
    }
}

// -------------------------------------------------------------
// Sub-Composable: Download Progress & Play FAB
// -------------------------------------------------------------
@Composable
private fun RemoteDownloadProgressBar(
    downloadingItem: RemoteMediaItem?,
    downloadBytesCopied: Long,
    downloadBytesTotal: Long
) {
    if (downloadingItem == null) return
    val colors = LocalFreedomColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                text = "Downloading: ${downloadingItem.name}",
                style = TextStyle(color = colors.text, fontSize = 12.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            val pct = if (downloadBytesTotal > 0L) (downloadBytesCopied * 100 / downloadBytesTotal).toInt() else 0
            BasicText(text = "$pct%", style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun RemotePlayFab(
    modifier: Modifier = Modifier,
    isMiniPlayerVisible: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val miniPlayerClearance by animateDpAsState(
        targetValue = if (isMiniPlayerVisible) 68.dp else 0.dp,
        label = "remoteFabMiniPlayerClearance"
    )
    Box(
        modifier = modifier
            .padding(end = 20.dp, bottom = 16.dp + miniPlayerClearance)
            .size(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.accent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(CoreUiR.drawable.ic_m3_play),
            contentDescription = "Play",
            colorFilter = ColorFilter.tint(contrastTextOn(colors.accent)),
            modifier = Modifier.size(24.dp)
        )
    }
}
