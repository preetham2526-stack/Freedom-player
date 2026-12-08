package com.freedom.player.feature.player

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.model.CustomPlaylist
import com.freedom.player.core.data.model.PlayQueue
import com.freedom.player.core.data.model.PlayQueueSource
import com.freedom.player.core.data.model.PlaylistItem
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.CloseIcon
import com.freedom.player.core.ui.components.LoopState
import com.freedom.player.core.ui.components.ThreeDotsIcon
import com.freedom.player.core.ui.components.touchTarget
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val QUEUE_VIDEO_EXTENSIONS = setOf(
    "mp4", "mkv", "avi", "mov", "webm", "flv", "wmv", "m4v", "ts", "mts", "m2ts", "3gp", "mpg", "mpeg"
)

/**
 * Native Landscape Squeeze Side Panel for Playlist & Folder queues.
 * Matches ChaptersSidebar background/border, header clearance, symmetric 12.dp card list margins,
 * and PanelCard 116.dp 16:9 thumbnail + 3-dot menu styling.
 */
@Composable
fun LandscapeQueueSidebar(
    state: PlayerState,
    onClose: () -> Unit,
    onSelectVideo: (path: String, title: String) -> Unit,
    latchedBars: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val store = remember { MediaLibraryStore(context) }
    val scope = rememberCoroutineScope()

    val panelBackground = Color(0xFF0D111A).copy(alpha = 0.75f)
    val panelBorder = Color.White.copy(alpha = 0.15f)
    val endNavPadding = latchedBars.calculateEndPadding(LocalLayoutDirection.current)
    val topPadding = minOf(latchedBars.calculateTopPadding(), 14.dp)

    var activeQueue by remember { mutableStateOf(store.activePlayQueue) }
    var userPlaylists by remember { mutableStateOf<List<CustomPlaylist>>(emptyList()) }
    var favoritePaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showPlaylistPicker by remember(state.isLandscapeSidebarOpen) {
        mutableStateOf(store.activePlayQueue == null)
    }

    var folderVideos by remember { mutableStateOf<List<File>>(emptyList()) }
    var folderName by remember { mutableStateOf("") }
    val currentPath = state.videoPath
    val isNetworkStream = remember(currentPath) {
        currentPath != null && isNetworkStreamPath(currentPath)
    }

    LaunchedEffect(state.isLandscapeSidebarOpen, state.activePanelTab) {
        if (state.isLandscapeSidebarOpen) {
            activeQueue = store.activePlayQueue
            userPlaylists = store.getUserPlaylists()
            favoritePaths = store.getFavoriteFiles()
            if (activeQueue == null) {
                showPlaylistPicker = true
            }
        }
    }

    LaunchedEffect(currentPath, state.activePanelTab, state.isLandscapeSidebarOpen) {
        if (state.isLandscapeSidebarOpen && state.activePanelTab == "folder" && !currentPath.isNullOrBlank() && !isNetworkStream) {
            val loaded = withContext(Dispatchers.IO) {
                val file = File(currentPath)
                val parent = file.parentFile
                val dirName = parent?.name ?: "Folder"
                val siblings = parent?.listFiles()
                    ?.filter { it.isFile && it.extension.lowercase(Locale.US) in QUEUE_VIDEO_EXTENSIONS }
                    ?.sortedBy { it.name.lowercase(Locale.US) }
                    ?: emptyList()
                dirName to siblings
            }
            folderName = loaded.first
            folderVideos = loaded.second
        }
    }

    fun persistAndSyncQueue(newItems: List<PlaylistItem>) {
        val queue = activeQueue ?: return
        val curPath = state.videoPath
        val newCurIdx = if (!curPath.isNullOrBlank()) {
            newItems.indexOfFirst { it.path == curPath }.coerceAtLeast(0)
        } else {
            queue.currentIndex.coerceIn(0, (newItems.size - 1).coerceAtLeast(0))
        }
        val updatedQueue = queue.copy(items = newItems, currentIndex = newCurIdx)
        activeQueue = updatedQueue
        val liveQueue = store.activePlayQueue
        if (liveQueue != null && liveQueue.source == queue.source && liveQueue.sourceId == queue.sourceId) {
            store.activePlayQueue = updatedQueue
        }

        if (queue.source == PlayQueueSource.PLAYLIST && !queue.sourceId.isNullOrBlank()) {
            scope.launch {
                val existing = userPlaylists.find { it.id == queue.sourceId }
                if (existing != null) {
                    val updatedPlaylist = existing.copy(items = newItems)
                    store.saveUserPlaylist(updatedPlaylist)
                    userPlaylists = store.getUserPlaylists()
                }
            }
        }
    }

    fun handleRemoveFromQueue(item: PlaylistItem) {
        val queue = activeQueue ?: return
        val remaining = queue.items.filterNot { it.path == item.path }
        if (queue.source == PlayQueueSource.FAVORITES) {
            scope.launch {
                store.toggleFavoriteFile(item.path)
                favoritePaths = store.getFavoriteFiles()
            }
        }
        if (remaining.isEmpty()) {
            activeQueue = null
            val liveQueue = store.activePlayQueue
            if (liveQueue != null && liveQueue.source == queue.source && liveQueue.sourceId == queue.sourceId) {
                store.activePlayQueue = null
            }
            showPlaylistPicker = true
            if (queue.source == PlayQueueSource.PLAYLIST && !queue.sourceId.isNullOrBlank()) {
                scope.launch {
                    val existing = userPlaylists.find { it.id == queue.sourceId }
                    if (existing != null) {
                        store.saveUserPlaylist(existing.copy(items = emptyList()))
                        userPlaylists = store.getUserPlaylists()
                    }
                }
            }
        } else {
            persistAndSyncQueue(remaining)
        }
        state.showToast("Removed from queue")
    }

    fun handleLoopVideo(targetPath: String, targetTitle: String) {
        val isCurrentlyPlaying = currentPath != null && currentPath == targetPath
        if (isCurrentlyPlaying) {
            val nextLoop = if (state.loopState == LoopState.SINGLE) LoopState.OFF else LoopState.SINGLE
            state.loopState = nextLoop
            MPVLib.setPropertyString("loop-file", if (nextLoop == LoopState.SINGLE) "inf" else "no")
            MediaPlaybackService.currentLoopState = nextLoop
            state.showToast(if (nextLoop == LoopState.SINGLE) "Looping: $targetTitle" else "Loop: Off")
        } else {
            state.loopState = LoopState.SINGLE
            MPVLib.setPropertyString("loop-file", "inf")
            MediaPlaybackService.currentLoopState = LoopState.SINGLE
            onSelectVideo(targetPath, targetTitle)
            state.showToast("Looping: $targetTitle")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(panelBackground)
            .border(1.dp, panelBorder)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { /* consume */ }
    ) {
        if (topPadding > 0.dp) {
            Spacer(Modifier.height(topPadding))
        }

        // Native ChaptersSidebar Header: Title + Close button inset away from nav bar
        val isFolderTab = state.activePanelTab == "folder"
        val headerTitle = if (isFolderTab) {
            folderName.ifBlank { "Folder" }
        } else {
            activeQueue?.sourceTitle?.ifBlank { "Playlist" } ?: "Playlists"
        }
        val headerSubtitle = if (isFolderTab) "Folder" else "Playlist"

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 10.dp + endNavPadding, top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = headerTitle,
                    style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BasicText(
                    text = headerSubtitle,
                    style = TextStyle(color = Color.Gray, fontSize = 12.5.sp),
                    maxLines = 1
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isFolderTab && activeQueue != null && !showPlaylistPicker) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable { showPlaylistPicker = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        BasicText(
                            text = "Switch",
                            style = TextStyle(color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }

                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(44.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClose
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    CloseIcon(color = Color.White, size = 20.dp, onClick = onClose)
                }
            }
        }

        // Native Tabs matching PanelTabs (Playlist | Folder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val playlistSelected = !isFolderTab
            Column(
                modifier = Modifier
                    .clickable { state.activePanelTab = "playlist" }
                    .padding(end = 20.dp, top = 4.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BasicText(
                    text = "Playlist",
                    style = TextStyle(
                        color = if (playlistSelected) Color.White else Color.White.copy(alpha = 0.50f),
                        fontSize = 14.sp,
                        fontWeight = if (playlistSelected) FontWeight.Bold else FontWeight.Medium
                    )
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(2.dp)
                        .background(if (playlistSelected) colors.playerAccent else Color.Transparent)
                )
            }

            Column(
                modifier = Modifier
                    .clickable { state.activePanelTab = "folder" }
                    .padding(end = 20.dp, top = 4.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BasicText(
                    text = "Folder",
                    style = TextStyle(
                        color = if (isFolderTab) Color.White else Color.White.copy(alpha = 0.50f),
                        fontSize = 14.sp,
                        fontWeight = if (isFolderTab) FontWeight.Bold else FontWeight.Medium
                    )
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(2.dp)
                        .background(if (isFolderTab) colors.playerAccent else Color.Transparent)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        if (isFolderTab) {
            FolderQueueContent(
                state = state,
                videos = folderVideos,
                currentPath = currentPath,
                isNetworkStream = isNetworkStream,
                onSelectVideo = { file ->
                    onSelectVideo(file.absolutePath, file.nameWithoutExtension)
                },
                onLoopVideo = { file ->
                    handleLoopVideo(file.absolutePath, file.nameWithoutExtension)
                },
                modifier = Modifier.weight(1f).padding(bottom = 8.dp)
            )
        } else {
            PlaylistQueueContent(
                state = state,
                activeQueue = activeQueue,
                userPlaylists = userPlaylists,
                favoritePaths = favoritePaths,
                showPicker = showPlaylistPicker,
                currentPath = currentPath,
                onShowPicker = { showPlaylistPicker = it },
                onShuffle = {
                    val items = activeQueue?.items ?: return@PlaylistQueueContent
                    if (items.size > 1) {
                        val shuffled = items.shuffled()
                        persistAndSyncQueue(shuffled)
                        state.showToast("Playlist shuffled")
                    }
                },
                onCycleLoop = {
                    val nextLoop = when (state.loopState) {
                        LoopState.OFF -> LoopState.PLAYLIST
                        LoopState.PLAYLIST -> LoopState.SINGLE
                        LoopState.SINGLE -> LoopState.OFF
                    }
                    state.loopState = nextLoop
                    MPVLib.setPropertyString("loop-file", if (nextLoop == LoopState.SINGLE) "inf" else "no")
                    MediaPlaybackService.currentLoopState = nextLoop
                    val msg = when (nextLoop) {
                        LoopState.OFF -> "Loop: Off"
                        LoopState.SINGLE -> "Loop: 1 Video"
                        LoopState.PLAYLIST -> "Loop: List"
                    }
                    state.showToast(msg)
                },
                onReorderItems = { newItems ->
                    persistAndSyncQueue(newItems)
                },
                onPlayItem = { index, item ->
                    val queue = activeQueue
                    if (queue != null) {
                        val updated = queue.copy(currentIndex = index)
                        activeQueue = updated
                        store.activePlayQueue = updated
                    }
                    onSelectVideo(item.path, item.title)
                },
                onLoopItem = { item ->
                    val queue = activeQueue
                    if (queue != null) {
                        val idx = queue.items.indexOfFirst { it.path == item.path }.coerceAtLeast(0)
                        val updated = queue.copy(currentIndex = idx)
                        activeQueue = updated
                        store.activePlayQueue = updated
                    }
                    handleLoopVideo(item.path, item.title)
                },
                onRemoveItem = { item ->
                    handleRemoveFromQueue(item)
                },
                onPickPlaylist = { playlist ->
                    if (playlist.items.isEmpty()) {
                        state.showToast("Playlist is empty")
                    } else {
                        val curIdx = if (!currentPath.isNullOrBlank()) {
                            playlist.items.indexOfFirst { it.path == currentPath }.coerceAtLeast(0)
                        } else 0
                        activeQueue = PlayQueue(
                            source = PlayQueueSource.PLAYLIST,
                            sourceId = playlist.id,
                            sourceTitle = playlist.name,
                            items = playlist.items,
                            currentIndex = curIdx
                        )
                        showPlaylistPicker = false
                    }
                },
                onPickFavorites = {
                    if (favoritePaths.isEmpty()) {
                        state.showToast("No favorite videos")
                    } else {
                        val favItems = favoritePaths.map { path ->
                            val f = File(path)
                            PlaylistItem(
                                title = f.nameWithoutExtension.ifBlank { path.substringAfterLast('/') },
                                path = path
                            )
                        }
                        val curIdx = if (!currentPath.isNullOrBlank()) {
                            favItems.indexOfFirst { it.path == currentPath }.coerceAtLeast(0)
                        } else 0
                        activeQueue = PlayQueue(
                            source = PlayQueueSource.FAVORITES,
                            sourceTitle = "Favorites",
                            items = favItems,
                            currentIndex = curIdx
                        )
                        showPlaylistPicker = false
                    }
                },
                modifier = Modifier.weight(1f).padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun PlaylistQueueContent(
    state: PlayerState,
    activeQueue: PlayQueue?,
    userPlaylists: List<CustomPlaylist>,
    favoritePaths: Set<String>,
    showPicker: Boolean,
    currentPath: String?,
    onShowPicker: (Boolean) -> Unit,
    onShuffle: () -> Unit,
    onCycleLoop: () -> Unit,
    onReorderItems: (List<PlaylistItem>) -> Unit,
    onPlayItem: (Int, PlaylistItem) -> Unit,
    onLoopItem: (PlaylistItem) -> Unit,
    onRemoveItem: (PlaylistItem) -> Unit,
    onPickPlaylist: (CustomPlaylist) -> Unit,
    onPickFavorites: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFreedomColors.current

    if (showPicker || activeQueue == null) {
        LazyColumn(
            modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
        ) {
            if (activeQueue != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onShowPicker(false) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        BasicText(
                            text = "← Back to ${activeQueue.sourceTitle.ifBlank { "Queue" }}",
                            style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            if (favoritePaths.isNotEmpty()) {
                item(key = "fav_collection") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF141414))
                            .border(1.dp, Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                            .clickable(onClick = onPickFavorites)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = "★",
                            style = TextStyle(color = FreedomPalette.StarGold, fontSize = 16.sp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        BasicText(
                            text = "Favorites",
                            style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        BasicText(
                            text = "${favoritePaths.size} videos",
                            style = TextStyle(color = Color.Gray, fontSize = 12.sp)
                        )
                    }
                }
            }

            if (userPlaylists.isEmpty() && favoritePaths.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "No saved playlists yet.\nCreate one in the Playlists tab.",
                            style = TextStyle(color = Color.Gray, fontSize = 13.sp, textAlign = TextAlign.Center)
                        )
                    }
                }
            } else {
                items(userPlaylists, key = { it.id }) { pl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF141414))
                            .border(1.dp, Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                            .clickable { onPickPlaylist(pl) }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(CoreUiR.drawable.ic_phosphor_list_bullets_regular),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.playerAccent),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        BasicText(
                            text = pl.name,
                            style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        BasicText(
                            text = "${pl.items.size} videos",
                            style = TextStyle(color = Color.Gray, fontSize = 12.sp)
                        )
                    }
                }
            }
        }
        return
    }

    val density = LocalDensity.current
    val rowStepPx = with(density) { 86.dp.toPx() }
    var workingItems by remember(activeQueue.items) { mutableStateOf(activeQueue.items) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Column(modifier = modifier.fillMaxWidth()) {
        // Shuffle & Loop Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(onClick = onShuffle)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_shuffle),
                    contentDescription = "Shuffle",
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                BasicText(
                    text = "Shuffle",
                    style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1
                )
            }

            val loopActive = state.loopState != LoopState.OFF
            val loopIcon = when (state.loopState) {
                LoopState.SINGLE -> CoreUiR.drawable.ic_loop_one
                LoopState.PLAYLIST -> CoreUiR.drawable.ic_loop_all
                LoopState.OFF -> CoreUiR.drawable.ic_loop_off
            }
            val loopLabel = when (state.loopState) {
                LoopState.SINGLE -> "Loop 1"
                LoopState.PLAYLIST -> "Loop List"
                LoopState.OFF -> "Loop Off"
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (loopActive) colors.playerAccent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f))
                    .then(
                        if (loopActive) Modifier.border(1.dp, colors.playerAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        else Modifier
                    )
                    .clickable(onClick = onCycleLoop)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(loopIcon),
                    contentDescription = loopLabel,
                    colorFilter = ColorFilter.tint(if (loopActive) colors.playerAccent else Color.White),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                BasicText(
                    text = loopLabel,
                    style = TextStyle(
                        color = if (loopActive) colors.playerAccent else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1
                )
            }
        }

        // Native PanelCardList-style symmetric 12.dp horizontal padding
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
        ) {
            itemsIndexed(workingItems, key = { idx, item -> "${item.path}_$idx" }) { index, item ->
                val isPlaying = currentPath != null && item.path == currentPath
                val isLoopingThis = isPlaying && state.loopState == LoopState.SINGLE
                val isDragging = draggingIndex == index

                QueueNativeCard(
                    title = item.title,
                    subtitle = if (isLoopingThis) "Looping" else if (isPlaying) "Playing" else "#${index + 1}",
                    videoPath = item.path,
                    active = isPlaying,
                    isLooping = isLoopingThis,
                    showDragHandle = true,
                    isDragging = isDragging,
                    dragOffsetY = dragOffsetY,
                    onDragStart = {
                        draggingIndex = index
                        dragOffsetY = 0f
                    },
                    onDragDelta = { dragAmount ->
                        val curIdx = draggingIndex ?: return@QueueNativeCard
                        dragOffsetY += dragAmount
                        if (dragOffsetY > rowStepPx && curIdx < workingItems.lastIndex) {
                            val mutable = workingItems.toMutableList()
                            val moved = mutable.removeAt(curIdx)
                            mutable.add(curIdx + 1, moved)
                            workingItems = mutable
                            draggingIndex = curIdx + 1
                            dragOffsetY -= rowStepPx
                        } else if (dragOffsetY < -rowStepPx && curIdx > 0) {
                            val mutable = workingItems.toMutableList()
                            val moved = mutable.removeAt(curIdx)
                            mutable.add(curIdx - 1, moved)
                            workingItems = mutable
                            draggingIndex = curIdx - 1
                            dragOffsetY += rowStepPx
                        }
                    },
                    onDragEnd = {
                        draggingIndex = null
                        dragOffsetY = 0f
                        onReorderItems(workingItems)
                    },
                    onDragCancel = {
                        draggingIndex = null
                        dragOffsetY = 0f
                    },
                    onClick = { onPlayItem(index, item) },
                    menuItems = listOf(
                        "Play" to { onPlayItem(index, item) },
                        (if (isLoopingThis) "Stop looping" else "Loop") to { onLoopItem(item) },
                        "Remove" to { onRemoveItem(item) }
                    )
                )
            }
        }
    }
}

@Composable
private fun FolderQueueContent(
    state: PlayerState,
    videos: List<File>,
    currentPath: String?,
    isNetworkStream: Boolean,
    onSelectVideo: (File) -> Unit,
    onLoopVideo: (File) -> Unit,
    modifier: Modifier = Modifier
) {
    if (isNetworkStream) {
        Box(
            modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "Folder view is available for local videos.",
                style = TextStyle(color = Color.Gray, fontSize = 13.sp, textAlign = TextAlign.Center)
            )
        }
        return
    }

    if (videos.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "No videos found in this folder.",
                style = TextStyle(color = Color.Gray, fontSize = 13.sp, textAlign = TextAlign.Center)
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
    ) {
        itemsIndexed(videos, key = { _, f -> f.absolutePath }) { index, file ->
            val isPlaying = currentPath != null && file.absolutePath == currentPath
            val isLoopingThis = isPlaying && state.loopState == LoopState.SINGLE

            QueueNativeCard(
                title = file.nameWithoutExtension,
                subtitle = if (isLoopingThis) "Looping" else if (isPlaying) "Playing" else "#${index + 1}",
                videoPath = file.absolutePath,
                active = isPlaying,
                isLooping = isLoopingThis,
                showDragHandle = false,
                onClick = { onSelectVideo(file) },
                menuItems = listOf(
                    "Play" to { onSelectVideo(file) },
                    (if (isLoopingThis) "Stop looping" else "Loop") to { onLoopVideo(file) }
                )
            )
        }
    }
}

@Composable
private fun QueueNativeCard(
    title: String,
    subtitle: String,
    videoPath: String?,
    active: Boolean,
    isLooping: Boolean,
    showDragHandle: Boolean,
    isDragging: Boolean = false,
    dragOffsetY: Float = 0f,
    onDragStart: () -> Unit = {},
    onDragDelta: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    onClick: () -> Unit,
    menuItems: List<Pair<String, () -> Unit>>
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    val initialThumb = remember(videoPath) {
        FrameThumbnailer.getCachedBitmap(null, videoPath, 1500L)
    }
    var thumb by remember(videoPath) { mutableStateOf(initialThumb) }

    LaunchedEffect(videoPath) {
        val cached = FrameThumbnailer.getCachedBitmap(null, videoPath, 1500L)
        if (cached != null) {
            thumb = cached
            return@LaunchedEffect
        }
        if (thumb == null && videoPath != null) {
            val loaded = FrameThumbnailer.frameAt(videoPath, 1500L, context)
            if (loaded != null) {
                thumb = loaded
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                if (isDragging) {
                    translationY = dragOffsetY
                    scaleX = 1.02f
                    scaleY = 1.02f
                }
            }
            .clip(RoundedCornerShape(16.dp))
            .background(if (active || isDragging) Color(0xFF1A1A1A) else Color(0xFF141414))
            .then(
                if (active || isLooping || isDragging) {
                    Modifier.border(1.5.dp, colors.playerAccent, RoundedCornerShape(16.dp))
                } else {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                }
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Drag handle on LEFT of thumbnail (Playlist cards only)
            if (showDragHandle) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { onDragStart() },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(dragAmount)
                                },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragCancel() }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "≡",
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            // 116.dp 16:9 Thumbnail matching PanelCard
            Box(
                modifier = Modifier
                    .width(116.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF222222)),
                contentAlignment = Alignment.Center
            ) {
                val imageBitmap = remember(thumb) { thumb?.asImageBitmap() }
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_play),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = title,
                    style = TextStyle(
                        color = if (active) colors.playerAccent else Color.White,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = subtitle,
                    style = TextStyle(
                        color = if (isLooping) colors.playerAccent else Color.Gray,
                        fontSize = 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 3-dot button on RIGHT end
            Box {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { menuExpanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    ThreeDotsIcon(color = Color.White.copy(alpha = 0.7f), size = 16.dp)
                }

                if (menuExpanded) {
                    Popup(
                        alignment = Alignment.TopEnd,
                        offset = IntOffset(0, 36),
                        onDismissRequest = { menuExpanded = false },
                        properties = PopupProperties(focusable = true)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(150.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF222222))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                .padding(vertical = 4.dp)
                        ) {
                            menuItems.forEach { (label, action) ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            menuExpanded = false
                                            action()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    BasicText(
                                        text = label,
                                        style = TextStyle(
                                            color = if (label == "Remove") Color(0xFFFF6B6B) else Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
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
        }
    }
}

private fun isNetworkStreamPath(path: String): Boolean {
    val lower = path.lowercase(Locale.US)
    return lower.startsWith("http://") ||
        lower.startsWith("https://") ||
        lower.startsWith("smb://") ||
        lower.startsWith("ftp://") ||
        lower.startsWith("sftp://") ||
        lower.startsWith("webdav://") ||
        lower.startsWith("webdavs://")
}
