package com.freedom.player.feature.browser

import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.WatchState
import com.freedom.player.core.data.isNetworkPath
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.network.youtube.YouTubeUrlParser
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.LazyListFastScrollbar
import com.freedom.player.core.ui.components.MorpheConfirmationDialog
import com.freedom.player.core.ui.components.ThreeDotsIcon
import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.feature.networkstorage.NetworkStorageManager
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import com.freedom.player.feature.networkstorage.model.RemoteWatchState
import com.freedom.player.feature.networkstorage.thumbnail.NetworkThumbnailLoader
import com.freedom.player.feature.networkstorage.thumbnail.rememberRemoteThumbnail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Unified representation of a recently watched video (Local Media or Network Storage).
 */
sealed class RecentVideoModel(
    open val uniqueId: String,
    open val title: String,
    open val path: String,
    open val durationMs: Long,
    open val positionMs: Long,
    open val isFinished: Boolean,
    open val lastPlayedAtMs: Long,
    open val sourceLabel: String
) {
    data class Local(
        val mediaId: Long,
        val uri: Uri,
        val dateModifiedMs: Long,
        val isPortrait: Boolean = false,
        override val uniqueId: String,
        override val title: String,
        override val path: String,
        override val durationMs: Long,
        override val positionMs: Long,
        override val isFinished: Boolean,
        override val lastPlayedAtMs: Long
    ) : RecentVideoModel(
        uniqueId = uniqueId,
        title = title,
        path = path,
        durationMs = durationMs,
        positionMs = positionMs,
        isFinished = isFinished,
        lastPlayedAtMs = lastPlayedAtMs,
        sourceLabel = "Local"
    )

    data class Network(
        val remoteItem: RemoteMediaItem,
        val watchState: RemoteWatchState,
        override val uniqueId: String,
        override val title: String,
        override val path: String,
        override val durationMs: Long,
        override val positionMs: Long,
        override val isFinished: Boolean,
        override val lastPlayedAtMs: Long,
        val serverName: String,
        val isYouTube: Boolean = remoteItem.serverId == "youtube" || YouTubeUrlParser.isYouTubeUrl(path)
    ) : RecentVideoModel(
        uniqueId = uniqueId,
        title = title,
        path = path,
        durationMs = durationMs,
        positionMs = positionMs,
        isFinished = isFinished,
        lastPlayedAtMs = lastPlayedAtMs,
        sourceLabel = if (isYouTube) "YouTube" else "Network • ${remoteItem.serverType.name}"
    )
}

@Composable
fun RecentVideosScreen(
    libraryStore: MediaLibraryStore,
    storageManager: NetworkStorageManager,
    repo: MediaStoreRepository,
    thumbEngine: ThumbnailEngine,
    thumbnailFramePosition: Float = 0.15f,
    onPlayLocalVideo: (title: String, path: String, mediaId: Long, dateModifiedMs: Long, isPortrait: Boolean) -> Unit,
    onPlayNetworkVideo: (title: String, streamUri: String, sizeBytes: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val networkThumbnailLoader = remember {
        NetworkThumbnailLoader(context).apply {
            framePositionPercent = thumbnailFramePosition
        }
    }

    var recentVideos by remember { mutableStateOf<List<RecentVideoModel>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    var selectedItemForMenu by remember { mutableStateOf<RecentVideoModel?>(null) }
    var propertiesItem by remember { mutableStateOf<RecentVideoModel?>(null) }

    val isPrivacyMode by NetworkPrivacyGate.isPrivacyMode.collectAsState()
    val localWatchStates by libraryStore.watchStatesFlow.collectAsState()
    val networkWatchStates by storageManager.watchStates.collectAsState()

    // Reload aggregated recents whenever watch states change or on screen entry
    fun loadRecents() {
        scope.launch(Dispatchers.IO) {
            val localStates = libraryStore.getAllWatchStates()
                .filter { !isNetworkPath(it.key) && !it.key.startsWith("yt:") && it.value.lastPlayedAtMs > 0L }

            val localPaths = localStates.keys
            val mediaFilesByPath = repo.getVideosForPaths(localPaths)

            val localRecents = localStates.mapNotNull { (path, ws) ->
                val matchingFile = mediaFilesByPath[path]
                val file = java.io.File(path)
                val title = matchingFile?.name ?: file.name
                val modTime = matchingFile?.dateModifiedMs ?: runCatching { file.lastModified() }.getOrDefault(0L)
                RecentVideoModel.Local(
                    mediaId = matchingFile?.id ?: 0L,
                    uri = matchingFile?.uri ?: Uri.fromFile(file),
                    dateModifiedMs = modTime,
                    isPortrait = matchingFile?.isPortrait ?: false,
                    uniqueId = "local_$path",
                    title = title,
                    path = path,
                    durationMs = if (ws.durationMs > 0L) ws.durationMs else (matchingFile?.durationMillis ?: 0L),
                    positionMs = ws.positionMs,
                    isFinished = ws.isFinished,
                    lastPlayedAtMs = ws.lastPlayedAtMs
                )
            }

            val networkPairs = storageManager.getRecentNetworkVideos(limit = 100)
            val networkRecents = networkPairs.map { (item, ws) ->
                val profile = storageManager.getProfile(item.serverId)
                val serverName = profile?.name ?: item.serverType.name
                RecentVideoModel.Network(
                    remoteItem = item,
                    watchState = ws,
                    uniqueId = "net_${item.serverId}_${item.path}",
                    title = item.name,
                    path = item.path,
                    durationMs = if (ws.durationMs > 0L) ws.durationMs else item.durationMs,
                    positionMs = ws.positionMs,
                    isFinished = ws.isFinished,
                    lastPlayedAtMs = ws.lastPlayedAtMs,
                    serverName = serverName
                )
            }

            val combined = (localRecents + networkRecents)
                .sortedByDescending { it.lastPlayedAtMs }

            withContext(Dispatchers.Main) {
                recentVideos = combined
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit, localWatchStates, networkWatchStates) {
        loadRecents()
    }

    fun playItem(item: RecentVideoModel) {
        when (item) {
            is RecentVideoModel.Local -> {
                onPlayLocalVideo(item.title, item.path, item.mediaId, item.dateModifiedMs, item.isPortrait)
            }
            is RecentVideoModel.Network -> {
                if (isPrivacyMode) {
                    Toast.makeText(context, "Blocked: Privacy Mode is active 🔒", Toast.LENGTH_SHORT).show()
                    return
                }
                if (item.isYouTube) {
                    onPlayNetworkVideo(item.title, item.path, 0L)
                    return
                }
                scope.launch {
                    val uri = storageManager.resolveStreamUri(item.remoteItem).getOrNull()
                    if (uri != null) {
                        storageManager.registerStreamMapping(uri, item.remoteItem.serverId, item.remoteItem.path, item.remoteItem.name)
                        storageManager.recordPlaybackStarted(item.remoteItem.serverId, item.remoteItem.path, item.remoteItem.name, item.remoteItem.durationMs)
                        onPlayNetworkVideo(item.remoteItem.name, uri, item.remoteItem.sizeBytes)
                    } else {
                        Toast.makeText(context, "Failed to resolve stream link", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    fun removeItem(item: RecentVideoModel) {
        scope.launch(Dispatchers.IO) {
            when (item) {
                is RecentVideoModel.Local -> {
                    libraryStore.removeVideoFromRecents(item.path)
                }
                is RecentVideoModel.Network -> {
                    storageManager.removeVideoFromRecents(item.remoteItem.serverId, item.remoteItem.path)
                }
            }
            loadRecents()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_history),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.accent),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                BasicText(
                    text = "Recent Videos",
                    style = TextStyle(
                        color = colors.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (recentVideos.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(colors.accent.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        BasicText(
                            text = "${recentVideos.size}",
                            style = TextStyle(
                                color = colors.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            if (recentVideos.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showClearConfirmDialog = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    BasicText(
                        text = "Clear All",
                        style = TextStyle(
                            color = FreedomPalette.DangerRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        // Content Area
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                BasicText(
                    text = "Loading history...",
                    style = TextStyle(color = colors.textSecondary, fontSize = 14.sp)
                )
            }
        } else if (recentVideos.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_history),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.textSecondary.copy(alpha = 0.35f)),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    BasicText(
                        text = "No Recent Videos",
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    BasicText(
                        text = "Videos played from local media or network storage will appear here for fast access",
                        style = TextStyle(
                            color = colors.textSecondary.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(recentVideos, key = { it.uniqueId }) { item ->
                        RecentVideoRow(
                            item = item,
                            thumbEngine = thumbEngine,
                            networkThumbnailLoader = networkThumbnailLoader,
                            storageManager = storageManager,
                            thumbnailFramePosition = thumbnailFramePosition,
                            onClick = { playItem(item) },
                            onMoreClick = { selectedItemForMenu = item }
                        )
                    }
                }
                LazyListFastScrollbar(
                    listState = listState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                )
            }
        }
    }

    // Confirmation Dialog for Clear All
    if (showClearConfirmDialog) {
        MorpheConfirmationDialog(
            title = "Clear Recent Videos?",
            message = "This will remove all recent watch records from your history. Video files on your device and network servers will not be touched.",
            confirmButtonText = "CLEAR ALL",
            isDestructive = true,
            onConfirm = {
                scope.launch(Dispatchers.IO) {
                    libraryStore.resetAllRecentHistory()
                    storageManager.resetAllRecentHistory()
                    withContext(Dispatchers.Main) {
                        showClearConfirmDialog = false
                        loadRecents()
                        Toast.makeText(context, "Recent history cleared", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { showClearConfirmDialog = false }
        )
    }

    // 3-Dots Context Menu
    selectedItemForMenu?.let { item ->
        Popup(
            alignment = Alignment.Center,
            onDismissRequest = { selectedItemForMenu = null },
            properties = PopupProperties(focusable = true)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { selectedItemForMenu = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 260.dp, max = 340.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceContainerHigh)
                        .padding(vertical = 8.dp)
                ) {
                    // Header with title
                    BasicText(
                        text = cleanDisplayTitle(item.title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.5.dp)
                            .background(colors.outlineVariant.copy(alpha = 0.2f))
                    )

                    // Resume / Play
                    RecentMenuItem(
                        iconRes = CoreUiR.drawable.ic_m3_play,
                        text = if (item.positionMs > 0L && !item.isFinished) "Resume Playback" else "Play",
                        onClick = {
                            selectedItemForMenu = null
                            playItem(item)
                        }
                    )

                    // Remove from Recents
                    RecentMenuItem(
                        iconRes = CoreUiR.drawable.ic_m3_delete,
                        text = "Remove from Recents",
                        isDestructive = true,
                        onClick = {
                            selectedItemForMenu = null
                            removeItem(item)
                        }
                    )

                    // Properties
                    RecentMenuItem(
                        iconRes = CoreUiR.drawable.ic_m3_info,
                        text = "Properties",
                        onClick = {
                            propertiesItem = item
                            selectedItemForMenu = null
                        }
                    )
                }
            }
        }
    }

    // Properties Dialog
    propertiesItem?.let { item ->
        Dialog(onDismissRequest = { propertiesItem = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(22.dp)
            ) {
                BasicText(
                    text = "Video Properties",
                    style = TextStyle(color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(14.dp))

                PropertyRow(label = "Title", value = item.title)
                PropertyRow(label = "Source", value = item.sourceLabel)
                PropertyRow(label = "Location", value = item.path)
                if (item.durationMs > 0L) {
                    PropertyRow(label = "Duration", value = FileScannerHelper.formatDuration(item.durationMs))
                }
                if (item.positionMs > 0L) {
                    PropertyRow(label = "Progress", value = "${FileScannerHelper.formatDuration(item.positionMs)} / ${FileScannerHelper.formatDuration(item.durationMs)}")
                }
                if (item.lastPlayedAtMs > 0L) {
                    val relativeTime = DateUtils.getRelativeTimeSpanString(item.lastPlayedAtMs, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
                    PropertyRow(label = "Last Played", value = relativeTime)
                }

                Spacer(modifier = Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.14f))
                        .clickable { propertiesItem = null }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    BasicText(
                        text = "CLOSE",
                        style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun PropertyRow(label: String, value: String) {
    val colors = LocalFreedomColors.current
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        BasicText(
            text = label,
            style = TextStyle(color = colors.textSecondary.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
        )
        Spacer(modifier = Modifier.height(2.dp))
        BasicText(
            text = value,
            style = TextStyle(color = colors.text, fontSize = 13.sp)
        )
    }
}

@Composable
private fun RecentMenuItem(
    iconRes: Int,
    text: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            colorFilter = ColorFilter.tint(if (isDestructive) FreedomPalette.DangerRed else colors.text),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        BasicText(
            text = text,
            style = TextStyle(
                color = if (isDestructive) FreedomPalette.DangerRed else colors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

@Composable
private fun RecentVideoRow(
    item: RecentVideoModel,
    thumbEngine: ThumbnailEngine,
    networkThumbnailLoader: NetworkThumbnailLoader,
    storageManager: NetworkStorageManager,
    thumbnailFramePosition: Float,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 16:9 Thumbnail (116dp x 65dp)
        Box(
            modifier = Modifier
                .width(116.dp)
                .height(65.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            when (item) {
                is RecentVideoModel.Local -> {
                    var localBitmap by remember(item.uniqueId) {
                        mutableStateOf(thumbEngine.getCached(item.mediaId, item.dateModifiedMs, thumbnailFramePosition, item.path))
                    }
                    LaunchedEffect(item.uniqueId, thumbnailFramePosition) {
                        localBitmap = thumbEngine.loadThumbnail(
                            item.mediaId,
                            item.uri,
                            item.dateModifiedMs,
                            item.path,
                            thumbnailFramePosition
                        )
                    }
                    val bmp = localBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(CoreUiR.drawable.ic_m3_play),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.8f)),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                is RecentVideoModel.Network -> {
                    val isPrivacyMode by NetworkPrivacyGate.isPrivacyMode.collectAsState()
                    if (item.isYouTube) {
                        val videoId = remember(item.path) { YouTubeUrlParser.extractVideoId(item.path) }
                        val ytThumbUrl = remember(videoId) { videoId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" } }
                        var ytBmp by remember(ytThumbUrl, isPrivacyMode) { mutableStateOf<android.graphics.Bitmap?>(null) }
                        LaunchedEffect(ytThumbUrl, isPrivacyMode) {
                            ytBmp = if (!isPrivacyMode && ytThumbUrl != null) {
                                networkThumbnailLoader.loadDirectImageUrl(ytThumbUrl)
                            } else null
                        }
                        if (ytBmp != null) {
                            Image(
                                bitmap = ytBmp!!.asImageBitmap(),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(FreedomPalette.DangerRed.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = if (isPrivacyMode) "🔒" else "YT",
                                    style = TextStyle(
                                        color = FreedomPalette.DangerRed,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                            }
                        }
                    } else {
                        val remoteBmp by rememberRemoteThumbnail(item.remoteItem, networkThumbnailLoader, storageManager)
                        val bmp = remoteBmp
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(CoreUiR.drawable.ic_m3_play),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.8f)),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Duration Pill at bottom-right
            if (item.durationMs > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    BasicText(
                        text = FileScannerHelper.formatDuration(item.durationMs),
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            // Progress bar at very bottom of thumbnail
            if (item.positionMs > 0L && item.durationMs > 0L && !item.isFinished) {
                val progressFraction = (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .background(colors.accent)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Info Column
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center
        ) {
            // Video Title
            BasicText(
                text = cleanDisplayTitle(item.title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    color = colors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Subtitle Row: Source Pill + Relative Time
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Source Pill
                val isLocal = item is RecentVideoModel.Local
                val isYt = (item as? RecentVideoModel.Network)?.isYouTube == true
                val isPrivacyMode by NetworkPrivacyGate.isPrivacyMode.collectAsState()
                Box(
                    modifier = Modifier
                        .background(
                            when {
                                isLocal -> colors.accent.copy(alpha = 0.12f)
                                isYt -> FreedomPalette.DangerRed.copy(alpha = 0.14f)
                                else -> colors.surfaceContainerHigh
                            },
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    BasicText(
                        text = when {
                            isLocal -> "📁 Local"
                            isYt && isPrivacyMode -> "▶ YouTube 🔒"
                            isYt -> "▶ YouTube"
                            isPrivacyMode -> "☁️ ${item.sourceLabel} 🔒"
                            else -> "☁️ ${item.sourceLabel}"
                        },
                        maxLines = 1,
                        style = TextStyle(
                            color = when {
                                isLocal -> colors.accent
                                isYt -> FreedomPalette.DangerRed
                                else -> colors.textSecondary
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }

                if (item.lastPlayedAtMs > 0L) {
                    val relativeTime = DateUtils.getRelativeTimeSpanString(
                        item.lastPlayedAtMs,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS
                    ).toString()
                    BasicText(
                        text = "•  $relativeTime",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = colors.textSecondary.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Progress text
            if (item.isFinished) {
                BasicText(
                    text = "Watched",
                    style = TextStyle(
                        color = colors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            } else if (item.positionMs > 0L && item.durationMs > 0L) {
                val posStr = FileScannerHelper.formatDuration(item.positionMs)
                val durStr = FileScannerHelper.formatDuration(item.durationMs)
                BasicText(
                    text = "$posStr / $durStr",
                    style = TextStyle(
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                )
            }
        }

        // 3-Dots Menu Button
        Box(
            modifier = Modifier
                .touchTarget(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onMoreClick),
            contentAlignment = Alignment.Center
        ) {
            ThreeDotsIcon(
                color = colors.textSecondary,
                size = 20.dp
            )
        }
    }
}
