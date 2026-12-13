package com.freedom.player.feature.browser

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.WatchState
import com.freedom.player.core.ui.FreedomColors
import com.freedom.player.core.ui.components.LazyListFastScrollbar
import com.freedom.player.core.ui.components.LazyGridFastScrollbar

/**
 * Main Content Area for BrowserScreenV2:
 * 1. Pull-to-refresh nested scroll wrapper
 * 2. AnimatedContent transition between Folders/Search view and Inside-Folder video view
 * 3. LazyColumn / LazyVerticalGrid renders with grouping and sorting
 * 4. Pull-to-refresh animated indicator badge
 */
@Composable
internal fun BrowserContentArea(
    modifier: Modifier = Modifier,
    currentFolderId: String?,
    displayFolders: List<MediaFolder>,
    folderVideos: List<MediaFile>,
    searchGlobalVideos: List<MediaFile>,
    searchQuery: String,
    isSearchingVideos: Boolean,
    isLoadingVideos: Boolean,
    isListView: Boolean,
    folderColumnCount: Int,
    activeVideoColumnCount: Int,
    folderSortMode: SortMode,
    folderSortAscending: Boolean,
    activeVideoSortMode: SortMode,
    activeVideoSortAscending: Boolean,
    folderGroupByOption: String,
    folderGroupByAscending: Boolean,
    activeVideoGroupByOption: String,
    activeVideoGroupByAscending: Boolean,
    unplayedCounts: Map<String, Int>,
    watchStates: Map<String, WatchState>,
    lastPlayedFolderId: String?,
    lastPlayedPath: String?,
    favoriteFolderIds: Set<String>,
    favoriteFilePaths: Set<String>,
    selectionMode: Boolean,
    selectedFolderIds: Set<String>,
    selectedVideoIds: Set<Long>,
    appSettings: AppSettings,
    colors: FreedomColors,
    thumbEngine: ThumbnailEngine,
    nestedScrollConnection: NestedScrollConnection,
    pullRefreshOffset: Animatable<Float, *>,
    globalSearchListState: LazyListState,
    globalSearchGridState: LazyGridState,
    folderListState: LazyListState,
    folderGridState: LazyGridState,
    videoListState: LazyListState,
    videoGridState: LazyGridState,
    isFreshFolderEntry: Boolean = false,
    onConsumedFreshFolderEntry: () -> Unit = {},
    explicitHighlightVideoPath: String? = null,
    onConsumedHighlightVideoPath: () -> Unit = {},
    onOpenFolder: (MediaFolder) -> Unit,
    onToggleFolderSelection: (String) -> Unit,
    onStartFolderSelection: (String) -> Unit,
    onToggleVideoSelection: (Long) -> Unit,
    onStartVideoSelection: (Long) -> Unit,
    onPlayVideo: (title: String, path: String?, mediaId: Long, dateModifiedMs: Long, isPortrait: Boolean) -> Unit,
    onNavigateToFolderForVideo: (MediaFile) -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .nestedScroll(nestedScrollConnection)
    ) {
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val listBottomClearance = navBarBottom + 88.dp
        val animDuration = (220 * appSettings.animationScale).toInt()
        AnimatedContent(
            targetState = (currentFolderId != null),
            transitionSpec = {
                if (animDuration <= 0) {
                    fadeIn(animationSpec = tween(0)) togetherWith fadeOut(animationSpec = tween(0))
                } else if (targetState) {
                    (slideInHorizontally(initialOffsetX = { (it * 0.15f).toInt() }, animationSpec = tween(animDuration)) +
                            fadeIn(animationSpec = tween(animDuration)))
                        .togetherWith(
                            slideOutHorizontally(targetOffsetX = { -(it * 0.15f).toInt() }, animationSpec = tween(animDuration)) +
                                    fadeOut(animationSpec = tween(animDuration))
                        )
                } else {
                    (slideInHorizontally(initialOffsetX = { -(it * 0.15f).toInt() }, animationSpec = tween(animDuration)) +
                            fadeIn(animationSpec = tween(animDuration)))
                        .togetherWith(
                            slideOutHorizontally(targetOffsetX = { (it * 0.15f).toInt() }, animationSpec = tween(animDuration)) +
                                    fadeOut(animationSpec = tween(animDuration))
                        )
                }
            },
            label = "FolderVideoTransition",
            modifier = Modifier.fillMaxSize()
        ) { isInsideFolder ->
            if (!isInsideFolder) {
                // Folder View / Root Search Results
                val filteredFolders = remember(displayFolders, searchQuery, folderSortMode, folderSortAscending) {
                    val list = if (searchQuery.isBlank()) displayFolders
                    else displayFolders.filter { it.name.contains(searchQuery, ignoreCase = true) }

                    val sorted = when (folderSortMode) {
                        SortMode.Title -> list.sortedBy { it.name.lowercase() }
                        SortMode.Date -> list.sortedBy { it.dateModifiedMs }
                        SortMode.Size -> list.sortedBy { it.videoCount }
                        SortMode.Duration -> list.sortedBy { it.videoCount }
                    }
                    if (folderSortAscending) sorted else sorted.reversed()
                }

                if (searchQuery.isNotBlank()) {
                    // Global Search Mode View
                    if (filteredFolders.isEmpty() && searchGlobalVideos.isEmpty() && !isSearchingVideos) {
                        EmptyStateV2(message = "No matching folders or videos found")
                    } else if (isListView) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = globalSearchListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = listBottomClearance),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (filteredFolders.isNotEmpty()) {
                                    item {
                                        BasicText(
                                            text = "Folders (${filteredFolders.size})",
                                            style = TextStyle(color = colors.playerAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
                                        )
                                    }
                                    items(filteredFolders, key = { "f_${it.id}" }) { folder ->
                                        val isSelected = selectedFolderIds.contains(folder.id)
                                        val unplayed = unplayedCounts[folder.id] ?: 0
                                        val isLastPlayed = folder.id == lastPlayedFolderId

                                        FolderListRowV2(
                                            folder = folder,
                                            unplayedCount = if (appSettings.showFolderUnplayedBadge) unplayed else 0,
                                            isLastPlayed = isLastPlayed,
                                            isFavorite = favoriteFolderIds.contains(folder.id),
                                            isSelected = isSelected,
                                            selectionMode = selectionMode,
                                            onClick = {
                                                if (selectionMode) {
                                                    onToggleFolderSelection(folder.id)
                                                } else {
                                                    onOpenFolder(folder)
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    onStartFolderSelection(folder.id)
                                                }
                                            }
                                        )
                                    }
                                }

                                if (searchGlobalVideos.isNotEmpty()) {
                                    item {
                                        BasicText(
                                            text = "Videos (${searchGlobalVideos.size})",
                                            style = TextStyle(color = colors.playerAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp)
                                        )
                                    }
                                    items(searchGlobalVideos, key = { "v_${it.id}" }) { video ->
                                        val watchState = watchStates[video.path]
                                        val isUnwatched = appSettings.newlyAddedTag && (watchState == null || (!watchState.isFinished && watchState.lastPlayedAtMs == 0L))
                                        val isAlreadyPlayed = appSettings.alreadyPlayedTag && (watchState?.isFinished == true)
                                        val isLastPlayed = video.path == lastPlayedPath
                                        VideoListRowV2(
                                            video = video,
                                            thumbEngine = thumbEngine,
                                            isUnwatched = isUnwatched,
                                            isAlreadyPlayed = isAlreadyPlayed,
                                            isLastPlayed = isLastPlayed,
                                            isFavorite = favoriteFilePaths.contains(video.path),
                                            isSelected = false,
                                            selectionMode = false,
                                            framePositionPercent = appSettings.thumbnailFramePosition,
                                            onClick = { onPlayVideo(video.name, video.path, video.id, video.dateModifiedMs, video.isPortrait) },
                                            onLongClick = { onNavigateToFolderForVideo(video) }
                                        )
                                    }
                                }
                            }
                            LazyListFastScrollbar(
                                listState = globalSearchListState,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(bottom = navBarBottom),
                                thumbColor = colors.playerAccent
                            )
                        }
                    } else {
                        // Global Search Grid: Folders in folderColumnCount, Videos in 2 columns
                        val fCols = folderColumnCount.coerceAtLeast(1)
                        val vCols = 2
                        val baseSpan = when {
                            fCols == 3 -> 6
                            fCols == 4 -> 4
                            fCols == 5 -> 10
                            fCols == 1 -> 2
                            else -> 2 // fCols == 2
                        }
                        val folderSpan = baseSpan / fCols
                        val videoSpan = baseSpan / vCols

                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(baseSpan),
                                state = globalSearchGridState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 14.dp, top = 8.dp, end = 14.dp, bottom = listBottomClearance),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (filteredFolders.isNotEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        BasicText(
                                            text = "Folders (${filteredFolders.size})",
                                            style = TextStyle(color = colors.playerAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
                                        )
                                    }
                                    items(filteredFolders, key = { "f_${it.id}" }, span = { GridItemSpan(folderSpan) }) { folder ->
                                        val isSelected = selectedFolderIds.contains(folder.id)
                                        val unplayed = unplayedCounts[folder.id] ?: 0
                                        val isLastPlayed = folder.id == lastPlayedFolderId

                                        FolderCardV2(
                                            folder = folder,
                                            unplayedCount = if (appSettings.showFolderUnplayedBadge) unplayed else 0,
                                            isLastPlayed = isLastPlayed,
                                            isFavorite = favoriteFolderIds.contains(folder.id),
                                            isSelected = isSelected,
                                            selectionMode = selectionMode,
                                            onClick = {
                                                if (selectionMode) {
                                                    onToggleFolderSelection(folder.id)
                                                } else {
                                                    onOpenFolder(folder)
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    onStartFolderSelection(folder.id)
                                                }
                                            }
                                        )
                                    }
                                }

                                if (searchGlobalVideos.isNotEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        BasicText(
                                            text = "Videos (${searchGlobalVideos.size})",
                                            style = TextStyle(color = colors.playerAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp)
                                        )
                                    }
                                    items(searchGlobalVideos, key = { "v_${it.id}" }, span = { GridItemSpan(videoSpan) }) { video ->
                                        val watchState = watchStates[video.path]
                                        val isUnwatched = appSettings.newlyAddedTag && (watchState == null || (!watchState.isFinished && watchState.lastPlayedAtMs == 0L))
                                        val isAlreadyPlayed = appSettings.alreadyPlayedTag && (watchState?.isFinished == true)
                                        val isLastPlayed = video.path == lastPlayedPath
                                        VideoCardV2(
                                            video = video,
                                            thumbEngine = thumbEngine,
                                            isUnwatched = isUnwatched,
                                            isAlreadyPlayed = isAlreadyPlayed,
                                            isLastPlayed = isLastPlayed,
                                            isFavorite = favoriteFilePaths.contains(video.path),
                                            isSelected = false,
                                            selectionMode = false,
                                            framePositionPercent = appSettings.thumbnailFramePosition,
                                            onClick = { onPlayVideo(video.name, video.path, video.id, video.dateModifiedMs, video.isPortrait) },
                                            onLongClick = { onNavigateToFolderForVideo(video) }
                                        )
                                    }
                                }
                            }
                            LazyGridFastScrollbar(
                                gridState = globalSearchGridState,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(bottom = navBarBottom),
                                thumbColor = colors.playerAccent
                            )
                        }
                    }
                } else if (filteredFolders.isEmpty()) {
                    EmptyStateV2(message = "No video folders found")
                } else {
                    // Normal Folder Browsing: Group By applied to folders
                    val groupedFolders = remember(filteredFolders, folderGroupByOption, folderGroupByAscending) {
                        when (folderGroupByOption) {
                            "Last modified (daily)" -> {
                                val grouped = filteredFolders.groupBy { formatDateDaily(it.dateModifiedMs) }
                                val sorted = grouped.entries.sortedBy { entry ->
                                    val time = entry.value.firstOrNull()?.dateModifiedMs ?: 0L
                                    if (folderGroupByAscending) time else -time
                                }
                                sorted.associate { it.key to it.value }
                            }
                            "Last modified (monthly)" -> {
                                val grouped = filteredFolders.groupBy { formatDateMonthly(it.dateModifiedMs) }
                                val sorted = grouped.entries.sortedBy { entry ->
                                    val time = entry.value.firstOrNull()?.dateModifiedMs ?: 0L
                                    if (folderGroupByAscending) time else -time
                                }
                                sorted.associate { it.key to it.value }
                            }
                            else -> mapOf("" to filteredFolders)
                        }
                    }

                    if (isListView) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = folderListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = listBottomClearance),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                groupedFolders.forEach { (groupTitle, foldersInGroup) ->
                                    if (groupTitle.isNotBlank()) {
                                        item(key = "header_$groupTitle") {
                                            BasicText(
                                                text = groupTitle,
                                                style = TextStyle(color = colors.playerAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                                modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 4.dp)
                                            )
                                        }
                                    }
                                    items(foldersInGroup, key = { "f_${it.id}" }) { folder ->
                                        val isSelected = selectedFolderIds.contains(folder.id)
                                        val unplayed = unplayedCounts[folder.id] ?: 0
                                        val isLastPlayed = folder.id == lastPlayedFolderId

                                        FolderListRowV2(
                                            folder = folder,
                                            unplayedCount = if (appSettings.showFolderUnplayedBadge) unplayed else 0,
                                            isLastPlayed = isLastPlayed,
                                            isFavorite = favoriteFolderIds.contains(folder.id),
                                            isSelected = isSelected,
                                            selectionMode = selectionMode,
                                            onClick = {
                                                if (selectionMode) {
                                                    onToggleFolderSelection(folder.id)
                                                } else {
                                                    onOpenFolder(folder)
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    onStartFolderSelection(folder.id)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                            LazyListFastScrollbar(
                                listState = folderListState,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(bottom = navBarBottom),
                                thumbColor = colors.playerAccent
                            )
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(folderColumnCount),
                                state = folderGridState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 14.dp, top = 8.dp, end = 14.dp, bottom = listBottomClearance),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                groupedFolders.forEach { (groupTitle, foldersInGroup) ->
                                    if (groupTitle.isNotBlank()) {
                                        item(key = "header_$groupTitle", span = { GridItemSpan(maxLineSpan) }) {
                                            BasicText(
                                                text = groupTitle,
                                                style = TextStyle(color = colors.playerAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                                modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 4.dp)
                                            )
                                        }
                                    }
                                    items(foldersInGroup, key = { "f_${it.id}" }) { folder ->
                                        val isSelected = selectedFolderIds.contains(folder.id)
                                        val unplayed = unplayedCounts[folder.id] ?: 0
                                        val isLastPlayed = folder.id == lastPlayedFolderId

                                        FolderCardV2(
                                            folder = folder,
                                            unplayedCount = if (appSettings.showFolderUnplayedBadge) unplayed else 0,
                                            isLastPlayed = isLastPlayed,
                                            isFavorite = favoriteFolderIds.contains(folder.id),
                                            isSelected = isSelected,
                                            selectionMode = selectionMode,
                                            onClick = {
                                                if (selectionMode) {
                                                    onToggleFolderSelection(folder.id)
                                                } else {
                                                    onOpenFolder(folder)
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    onStartFolderSelection(folder.id)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                            LazyGridFastScrollbar(
                                gridState = folderGridState,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(bottom = navBarBottom),
                                thumbColor = colors.playerAccent
                            )
                        }
                    }
                }
            } else {
                // Video View (Inside a Folder)
                val filteredVideos = remember(folderVideos, searchQuery, activeVideoSortMode, activeVideoSortAscending) {
                    val list = if (searchQuery.isBlank()) folderVideos
                    else folderVideos.filter { it.name.contains(searchQuery, ignoreCase = true) }

                    val sorted = when (activeVideoSortMode) {
                        SortMode.Title -> list.sortedBy { it.name.lowercase() }
                        SortMode.Date -> list.sortedBy { it.dateModifiedMs }
                        SortMode.Size -> list.sortedBy { it.sizeBytes }
                        SortMode.Duration -> list.sortedBy { it.durationMillis }
                    }
                    if (activeVideoSortAscending) sorted else sorted.reversed()
                }

                if (filteredVideos.isEmpty() && !isLoadingVideos) {
                    EmptyStateV2(
                        message = if (searchQuery.isBlank()) "No videos in this folder" else "No matching videos"
                    )
                } else {
                    // Handle Group By
                    val groupedVideos = remember(filteredVideos, activeVideoGroupByOption, activeVideoGroupByAscending) {
                        when (activeVideoGroupByOption) {
                            "Last modified (daily)" -> {
                                val grouped = filteredVideos.groupBy { formatDateDaily(it.dateModifiedMs) }
                                val sorted = grouped.entries.sortedBy { entry ->
                                    val time = entry.value.firstOrNull()?.dateModifiedMs ?: 0L
                                    if (activeVideoGroupByAscending) time else -time
                                }
                                sorted.associate { entry ->
                                    val list = if (activeVideoGroupByAscending) entry.value.sortedBy { it.dateModifiedMs }
                                    else entry.value.sortedByDescending { it.dateModifiedMs }
                                    entry.key to list
                                }
                            }
                            "Last modified (monthly)" -> {
                                val grouped = filteredVideos.groupBy { formatDateMonthly(it.dateModifiedMs) }
                                val sorted = grouped.entries.sortedBy { entry ->
                                    val time = entry.value.firstOrNull()?.dateModifiedMs ?: 0L
                                    if (activeVideoGroupByAscending) time else -time
                                }
                                sorted.associate { entry ->
                                    val list = if (activeVideoGroupByAscending) entry.value.sortedBy { it.dateModifiedMs }
                                    else entry.value.sortedByDescending { it.dateModifiedMs }
                                    entry.key to list
                                }
                            }
                            "Date taken (daily)" -> {
                                val grouped = filteredVideos.groupBy {
                                    formatDateDaily(if (it.dateTakenMs > 0) it.dateTakenMs else it.dateModifiedMs)
                                }
                                val sorted = grouped.entries.sortedBy { entry ->
                                    val time = entry.value.firstOrNull()?.let { if (it.dateTakenMs > 0) it.dateTakenMs else it.dateModifiedMs } ?: 0L
                                    if (activeVideoGroupByAscending) time else -time
                                }
                                sorted.associate { entry ->
                                    val list = if (activeVideoGroupByAscending) entry.value.sortedBy { if (it.dateTakenMs > 0) it.dateTakenMs else it.dateModifiedMs }
                                    else entry.value.sortedByDescending { if (it.dateTakenMs > 0) it.dateTakenMs else it.dateModifiedMs }
                                    entry.key to list
                                }
                            }
                            "Date taken (monthly)" -> {
                                val grouped = filteredVideos.groupBy {
                                    formatDateMonthly(if (it.dateTakenMs > 0) it.dateTakenMs else it.dateModifiedMs)
                                }
                                val sorted = grouped.entries.sortedBy { entry ->
                                    val time = entry.value.firstOrNull()?.let { if (it.dateTakenMs > 0) it.dateTakenMs else it.dateModifiedMs } ?: 0L
                                    if (activeVideoGroupByAscending) time else -time
                                }
                                sorted.associate { entry ->
                                    val list = if (activeVideoGroupByAscending) entry.value.sortedBy { if (it.dateTakenMs > 0) it.dateTakenMs else it.dateModifiedMs }
                                    else entry.value.sortedByDescending { if (it.dateTakenMs > 0) it.dateTakenMs else it.dateModifiedMs }
                                    entry.key to list
                                }
                            }
                            else -> mapOf("" to filteredVideos)
                        }
                    }

                    val density = LocalDensity.current
                    var highlightedVideoId by remember { mutableStateOf<Long?>(null) }
                    var lastHandledScrollKey by remember { mutableStateOf("") }

                    // Determine target video in this folder (explicit highlight jump takes priority over last played)
                    val targetVideo = remember(filteredVideos, explicitHighlightVideoPath, lastPlayedPath, watchStates) {
                        val explicitMatch = if (!explicitHighlightVideoPath.isNullOrEmpty()) {
                            filteredVideos.firstOrNull { it.path == explicitHighlightVideoPath }
                        } else null

                        val directMatch = explicitMatch ?: if (!lastPlayedPath.isNullOrEmpty()) {
                            filteredVideos.firstOrNull { it.path == lastPlayedPath }
                        } else null

                        directMatch ?: filteredVideos
                            .mapNotNull { v -> watchStates[v.path]?.takeIf { it.lastPlayedAtMs > 0L }?.let { v to it.lastPlayedAtMs } }
                            .maxByOrNull { it.second }?.first
                    }

                    // Reset highlight and key when navigating away from folder
                    LaunchedEffect(currentFolderId) {
                        if (currentFolderId == null) {
                            lastHandledScrollKey = ""
                            highlightedVideoId = null
                        }
                    }

                    val scrollTriggerKey = "$currentFolderId-${targetVideo?.id}-$explicitHighlightVideoPath-$lastPlayedPath-${appSettings.scrollFolderToLastPlayed}-$isFreshFolderEntry"
                    LaunchedEffect(scrollTriggerKey, groupedVideos.size) {
                        if (currentFolderId != null && groupedVideos.values.any { it.isNotEmpty() } && lastHandledScrollKey != scrollTriggerKey) {
                            lastHandledScrollKey = scrollTriggerKey
                            val shouldScrollAndHighlight = explicitHighlightVideoPath != null || appSettings.scrollFolderToLastPlayed
                            if (shouldScrollAndHighlight && targetVideo != null) {
                                var targetIndex = -1
                                var runningIndex = 0
                                for ((header, vids) in groupedVideos) {
                                    if (header.isNotEmpty()) {
                                        runningIndex++
                                    }
                                    for (v in vids) {
                                        if (v.id == targetVideo.id) {
                                            targetIndex = runningIndex
                                            break
                                        }
                                        runningIndex++
                                    }
                                    if (targetIndex >= 0) break
                                }

                                if (targetIndex >= 0) {
                                    if (isListView) {
                                        val approxRowHeightPx = with(density) { 82.dp.toPx() }
                                        val viewportHeightPx = if (videoListState.layoutInfo.viewportSize.height > 0) {
                                            videoListState.layoutInfo.viewportSize.height.toFloat()
                                        } else {
                                            with(density) { 600.dp.toPx() }
                                        }
                                        val targetPixelOffset = (targetIndex * approxRowHeightPx) - ((viewportHeightPx - approxRowHeightPx) / 2f)
                                        if (targetPixelOffset <= 0f) {
                                            videoListState.scrollToItem(0, 0)
                                        } else {
                                            val startRow = (targetPixelOffset / approxRowHeightPx).toInt()
                                            val startOffset = (targetPixelOffset % approxRowHeightPx).toInt().coerceAtLeast(0)
                                            videoListState.scrollToItem(startRow.coerceAtLeast(0), startOffset)
                                        }
                                    } else {
                                        val cols = activeVideoColumnCount.coerceAtLeast(1)
                                        val approxRowHeightPx = with(density) { 180.dp.toPx() }
                                        val viewportHeightPx = if (videoGridState.layoutInfo.viewportSize.height > 0) {
                                            videoGridState.layoutInfo.viewportSize.height.toFloat()
                                        } else {
                                            with(density) { 600.dp.toPx() }
                                        }
                                        val targetRow = targetIndex / cols
                                        val targetPixelOffset = (targetRow * approxRowHeightPx) - ((viewportHeightPx - approxRowHeightPx) / 2f)
                                        if (targetPixelOffset <= 0f) {
                                            videoGridState.scrollToItem(0, 0)
                                        } else {
                                            val startRow = (targetPixelOffset / approxRowHeightPx).toInt()
                                            val startOffset = (targetPixelOffset % approxRowHeightPx).toInt().coerceAtLeast(0)
                                            val startIndex = (startRow * cols).coerceAtLeast(0)
                                            videoGridState.scrollToItem(startIndex, startOffset)
                                        }
                                    }
                                    highlightedVideoId = targetVideo.id
                                    onConsumedFreshFolderEntry()
                                    if (explicitHighlightVideoPath != null) {
                                        onConsumedHighlightVideoPath()
                                    }
                                    kotlinx.coroutines.delay(1500)
                                    highlightedVideoId = null
                                }
                            } else if (isFreshFolderEntry) {
                                highlightedVideoId = null
                                onConsumedFreshFolderEntry()
                                if (isListView) {
                                    videoListState.scrollToItem(0, 0)
                                } else {
                                    videoGridState.scrollToItem(0, 0)
                                }
                            } else {
                                highlightedVideoId = null
                            }
                        }
                    }

                    if (isListView) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = videoListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = listBottomClearance),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                groupedVideos.forEach { (header, vids) ->
                                    if (header.isNotEmpty()) {
                                        item(key = "h_$header") {
                                            BasicText(
                                                text = header,
                                                style = TextStyle(
                                                    color = colors.playerAccent,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 4.dp)
                                            )
                                        }
                                    }
                                    items(vids, key = { "v_${it.id}" }) { video ->
                                        val isSelected = selectedVideoIds.contains(video.id)
                                        val watchState = watchStates[video.path]
                                        val isUnwatched = appSettings.newlyAddedTag && (watchState == null || (!watchState.isFinished && watchState.lastPlayedAtMs == 0L))
                                        val isAlreadyPlayed = appSettings.alreadyPlayedTag && (watchState?.isFinished == true)
                                        val isLastPlayed = targetVideo?.let { it.id == video.id } ?: (video.path == lastPlayedPath)
                                        val isHighlighted = video.id == highlightedVideoId

                                        VideoListRowV2(
                                            video = video,
                                            thumbEngine = thumbEngine,
                                            isUnwatched = isUnwatched,
                                            isAlreadyPlayed = isAlreadyPlayed,
                                            isLastPlayed = isLastPlayed,
                                            isHighlighted = isHighlighted,
                                            isFavorite = favoriteFilePaths.contains(video.path),
                                            isSelected = isSelected,
                                            selectionMode = selectionMode,
                                            framePositionPercent = appSettings.thumbnailFramePosition,
                                            onClick = {
                                                if (selectionMode) {
                                                    onToggleVideoSelection(video.id)
                                                } else {
                                                    onPlayVideo(video.name, video.path, video.id, video.dateModifiedMs, video.isPortrait)
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    onStartVideoSelection(video.id)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                            LazyListFastScrollbar(
                                listState = videoListState,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(bottom = navBarBottom),
                                thumbColor = colors.playerAccent
                            )
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(activeVideoColumnCount),
                                state = videoGridState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 14.dp, top = 8.dp, end = 14.dp, bottom = listBottomClearance),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                groupedVideos.forEach { (header, vids) ->
                                    if (header.isNotEmpty()) {
                                        item(key = "h_$header", span = { GridItemSpan(maxLineSpan) }) {
                                            BasicText(
                                                text = header,
                                                style = TextStyle(
                                                    color = colors.playerAccent,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 4.dp)
                                            )
                                        }
                                    }
                                    items(vids, key = { "v_${it.id}" }) { video ->
                                        val isSelected = selectedVideoIds.contains(video.id)
                                        val watchState = watchStates[video.path]
                                        val isUnwatched = appSettings.newlyAddedTag && (watchState == null || (!watchState.isFinished && watchState.lastPlayedAtMs == 0L))
                                        val isAlreadyPlayed = appSettings.alreadyPlayedTag && (watchState?.isFinished == true)
                                        val isLastPlayed = targetVideo?.let { it.id == video.id } ?: (video.path == lastPlayedPath)
                                        val isHighlighted = video.id == highlightedVideoId

                                        VideoCardV2(
                                            video = video,
                                            thumbEngine = thumbEngine,
                                            isUnwatched = isUnwatched,
                                            isAlreadyPlayed = isAlreadyPlayed,
                                            isLastPlayed = isLastPlayed,
                                            isHighlighted = isHighlighted,
                                            isFavorite = favoriteFilePaths.contains(video.path),
                                            isSelected = isSelected,
                                            selectionMode = selectionMode,
                                            framePositionPercent = appSettings.thumbnailFramePosition,
                                            onClick = {
                                                if (selectionMode) {
                                                    onToggleVideoSelection(video.id)
                                                } else {
                                                    onPlayVideo(video.name, video.path, video.id, video.dateModifiedMs, video.isPortrait)
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    onStartVideoSelection(video.id)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                            LazyGridFastScrollbar(
                                gridState = videoGridState,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(bottom = navBarBottom),
                                thumbColor = colors.playerAccent
                            )
                        }
                    }
                }
            }
        }

        // Pull Refresh Indicator
        if (pullRefreshOffset.value > 10f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = (pullRefreshOffset.value * 0.30f).dp.coerceAtMost(32.dp)),
                contentAlignment = Alignment.TopCenter
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHigh)
                        .border(1.dp, colors.outlineVariant, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val stroke = 2.dp.toPx()
                        drawArc(
                            color = colors.playerAccent,
                            startAngle = pullRefreshOffset.value * 2.5f,
                            sweepAngle = 270f,
                            useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicText(
                        text = if (pullRefreshOffset.value >= 100f) "Release to refresh" else "Pull to refresh",
                        style = TextStyle(color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    )
                }
            }
        }
    }
}
