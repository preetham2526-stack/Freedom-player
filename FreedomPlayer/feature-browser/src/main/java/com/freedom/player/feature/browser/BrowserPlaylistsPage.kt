package com.freedom.player.feature.browser

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.model.CustomPlaylist
import com.freedom.player.core.data.model.PlayQueue
import com.freedom.player.core.data.model.PlayQueueSource
import com.freedom.player.core.data.model.PlaylistItem
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.network.youtube.YouTubeUrlParser
import com.freedom.player.feature.networkstorage.NetworkStorageManager
import com.freedom.player.feature.networkstorage.model.RemoteMediaItem
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.DeleteIcon
import com.freedom.player.core.ui.components.StarIcon
import com.freedom.player.core.ui.components.touchTarget
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Dedicated Playlists & Favorites screen for BrowserScreenV2.
 * Shows auto-managed Favorites collection + user-created custom playlists.
 */
@Composable
internal fun BrowserPlaylistsPage(
    libraryStore: MediaLibraryStore,
    repo: MediaStoreRepository,
    thumbEngine: ThumbnailEngine,
    networkStorageManager: NetworkStorageManager? = null,
    favoriteFilePaths: Set<String>,
    onToggleFavoriteVideo: (String) -> Unit = {},
    onShowVideoInFolder: (MediaFile) -> Unit = {},
    onPlayVideo: (title: String, path: String, mediaId: Long, dateModifiedMs: Long, isPortrait: Boolean) -> Unit,
    onPlayBookmark: (title: String, path: String, positionMs: Long, mediaId: Long, dateModifiedMs: Long, isPortrait: Boolean) -> Unit = { title, path, _, mediaId, dateModifiedMs, isPortrait ->
        onPlayVideo(title, path, mediaId, dateModifiedMs, isPortrait)
    },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val scope = rememberCoroutineScope()

    val isPrivacyMode by NetworkPrivacyGate.isPrivacyMode.collectAsState()
    var favVideos by remember { mutableStateOf<List<MediaFile>>(emptyList()) }
    var networkFavItems by remember { mutableStateOf<List<Pair<String, RemoteMediaItem>>>(emptyList()) }
    var ytFavItems by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) } // url to title
    var userPlaylists by remember { mutableStateOf<List<CustomPlaylist>>(emptyList()) }
    var selectedPlaylist by remember { mutableStateOf<CustomPlaylist?>(null) }
    var viewingFavoritesList by remember { mutableStateOf(false) }
    var activeSubTab by remember { mutableStateOf("playlists") }

    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<CustomPlaylist?>(null) }
    var playlistToDelete by remember { mutableStateOf<CustomPlaylist?>(null) }

    fun refreshNetworkFavorites() {
        val mgr = networkStorageManager ?: return
        val collected = mutableListOf<Pair<String, RemoteMediaItem>>()
        for (profile in mgr.profiles.value) {
            val favPaths = mgr.getFavoriteVideos(profile.id)
            if (favPaths.isEmpty()) continue
            val cachedByPath = mgr.getCachedVideos(profile.id).associateBy { it.path }
            for (rPath in favPaths) {
                val item = cachedByPath[rPath] ?: RemoteMediaItem(
                    id = "${profile.id}:$rPath",
                    serverId = profile.id,
                    serverType = profile.type,
                    name = rPath.substringAfterLast('/').ifBlank { rPath },
                    path = rPath
                )
                collected.add(profile.name to item)
            }
        }
        networkFavItems = collected
    }

    fun refreshPlaylists() {
        scope.launch {
            userPlaylists = libraryStore.getUserPlaylists()
            selectedPlaylist?.let { cur ->
                selectedPlaylist = userPlaylists.find { it.id == cur.id }
            }
        }
    }

    LaunchedEffect(favoriteFilePaths) {
        val latestFavs = libraryStore.getFavoriteFiles()
        val combined = (favoriteFilePaths + latestFavs).toSet()
        if (combined.isEmpty()) {
            favVideos = emptyList()
            ytFavItems = emptyList()
        } else {
            val byPath = repo.getVideosForPaths(combined)
            favVideos = combined.mapNotNull { byPath[it] }
            val favTitles = libraryStore.getFavoriteTitles()
            ytFavItems = combined
                .filter { YouTubeUrlParser.isYouTubeUrl(it) }
                .map { url ->
                    val title = favTitles[url]?.takeIf { it.isNotBlank() }
                        ?: "YouTube (${YouTubeUrlParser.extractVideoId(url) ?: "Video"})"
                    url to title
                }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, networkStorageManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshNetworkFavorites()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        refreshPlaylists()
        refreshNetworkFavorites()
    }

    if (viewingFavoritesList) {
        // Detailed Favorites View
        Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { viewingFavoritesList = false },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_back),
                        contentDescription = "Back",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                StarIcon(color = FreedomPalette.StarGold, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))

                val totalFavCount = favVideos.size + networkFavItems.size + ytFavItems.size
                BasicText(
                    text = "Favorites ($totalFavCount)",
                    style = TextStyle(
                        color = colors.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.weight(1f)
                )

                if (favVideos.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accent)
                            .clickable {
                                val favQueueItems = favVideos.map {
                                    PlaylistItem(
                                        title = it.name,
                                        path = it.path,
                                        mediaId = it.id,
                                        durationMs = it.durationMillis,
                                        sizeBytes = it.sizeBytes,
                                        dateModifiedMs = it.dateModifiedMs,
                                        isPortrait = it.isPortrait
                                    )
                                }
                                libraryStore.activePlayQueue = PlayQueue(
                                    source = PlayQueueSource.FAVORITES,
                                    sourceTitle = "Favorites",
                                    items = favQueueItems,
                                    currentIndex = 0
                                )
                                val first = favVideos.first()
                                onPlayVideo(first.name, first.path, first.id, first.dateModifiedMs, first.isPortrait)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        BasicText(
                            text = "Play All",
                            style = TextStyle(
                                color = contrastTextOn(colors.accent),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            if (favVideos.isEmpty() && networkFavItems.isEmpty() && ytFavItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    BasicText(
                        text = "No favorite videos yet.\nTap the star icon on any video to add it here.",
                        style = TextStyle(
                            color = colors.textSecondary,
                            fontSize = 14.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(favVideos, key = { it.id }) { video ->
                        var favMenuExpanded by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                VideoListRowV2(
                                    video = video,
                                    thumbEngine = thumbEngine,
                                    isUnwatched = false,
                                    isAlreadyPlayed = true,
                                    isLastPlayed = false,
                                    isHighlighted = false,
                                    isFavorite = true,
                                    isSelected = false,
                                    selectionMode = false,
                                    onClick = {
                                        val favQueueItems = favVideos.map {
                                            PlaylistItem(
                                                title = it.name,
                                                path = it.path,
                                                mediaId = it.id,
                                                durationMs = it.durationMillis,
                                                sizeBytes = it.sizeBytes,
                                                dateModifiedMs = it.dateModifiedMs,
                                                isPortrait = it.isPortrait
                                            )
                                        }
                                        val idx = favVideos.indexOfFirst { it.path == video.path }.coerceAtLeast(0)
                                        libraryStore.activePlayQueue = PlayQueue(
                                            source = PlayQueueSource.FAVORITES,
                                            sourceTitle = "Favorites",
                                            items = favQueueItems,
                                            currentIndex = idx
                                        )
                                        onPlayVideo(video.name, video.path, video.id, video.dateModifiedMs, video.isPortrait)
                                    },
                                    onLongClick = { favMenuExpanded = true }
                                )
                            }

                            Box {
                                Box(
                                    modifier = Modifier
                                        .touchTarget()
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable { favMenuExpanded = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        text = "⋮",
                                        style = TextStyle(
                                            color = colors.textSecondary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }

                                if (favMenuExpanded) {
                                    FavoriteItemActionPopup(
                                        items = listOf(
                                            "Show in folder" to {
                                                favMenuExpanded = false
                                                viewingFavoritesList = false
                                                onShowVideoInFolder(video)
                                            },
                                            "Remove from Favorites" to {
                                                favMenuExpanded = false
                                                onToggleFavoriteVideo(video.path)
                                            }
                                        ),
                                        onDismiss = { favMenuExpanded = false }
                                    )
                                }
                            }
                        }
                    }

                    if (networkFavItems.isNotEmpty()) {
                        items(networkFavItems, key = { (srv, item) -> "$srv:${item.serverId}:${item.path}" }) { (serverName, item) ->
                            var netMenuExpanded by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(18.dp))
                                    .clickable {
                                        if (isPrivacyMode) {
                                            Toast.makeText(context, "Blocked: Privacy Mode is active 🔒", Toast.LENGTH_SHORT).show()
                                            return@clickable
                                        }
                                        val mgr = networkStorageManager ?: return@clickable
                                        scope.launch {
                                            val result = mgr.resolveStreamUri(item)
                                            result.onSuccess { streamUri ->
                                                mgr.registerStreamMapping(streamUri, item.serverId, item.path, item.name)
                                                onPlayVideo(item.name, streamUri, 0L, 0L, false)
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    err.message ?: "Server unreachable",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FreedomPalette.StarGold.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StarIcon(color = FreedomPalette.StarGold, modifier = Modifier.size(20.dp))
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    BasicText(
                                        text = item.name,
                                        style = TextStyle(
                                            color = colors.text,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(colors.accent.copy(alpha = 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            BasicText(
                                                text = "Network",
                                                style = TextStyle(
                                                    color = colors.accent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                maxLines = 1
                                            )
                                        }
                                        BasicText(
                                            text = serverName,
                                            style = TextStyle(
                                                color = colors.textSecondary,
                                                fontSize = 11.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Box {
                                    Box(
                                        modifier = Modifier
                                            .touchTarget()
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable { netMenuExpanded = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            text = "⋮",
                                            style = TextStyle(
                                                color = colors.textSecondary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }

                                    if (netMenuExpanded) {
                                        FavoriteItemActionPopup(
                                            items = listOf(
                                                "Remove from Favorites" to {
                                                    netMenuExpanded = false
                                                    networkStorageManager?.toggleFavoriteVideo(item.serverId, item.path)
                                                    refreshNetworkFavorites()
                                                }
                                            ),
                                            onDismiss = { netMenuExpanded = false }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (ytFavItems.isNotEmpty()) {
                        items(ytFavItems, key = { (url, _) -> "yt_fav:$url" }) { (ytUrl, ytTitle) ->
                            var ytMenuExpanded by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(20.dp))
                                    .clickable {
                                        if (isPrivacyMode) {
                                            Toast.makeText(context, "Blocked: Privacy Mode is active 🔒", Toast.LENGTH_SHORT).show()
                                        } else {
                                            onPlayVideo(ytTitle, ytUrl, -1L, 0L, true)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(FreedomPalette.DangerRed.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        text = "YT",
                                        style = TextStyle(
                                            color = FreedomPalette.DangerRed,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    BasicText(
                                        text = ytTitle,
                                        style = TextStyle(
                                            color = if (isPrivacyMode) colors.textSecondary else colors.text,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(FreedomPalette.DangerRed.copy(alpha = 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            BasicText(
                                                text = "YouTube",
                                                style = TextStyle(
                                                    color = FreedomPalette.DangerRed,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                maxLines = 1
                                            )
                                        }
                                        if (isPrivacyMode) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(colors.surfaceContainerHigh)
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                BasicText(
                                                    text = "🔒 Locked",
                                                    style = TextStyle(
                                                        color = colors.textSecondary,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                Box {
                                    Box(
                                        modifier = Modifier
                                            .touchTarget()
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable { ytMenuExpanded = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            text = "⋮",
                                            style = TextStyle(
                                                color = colors.textSecondary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }

                                    if (ytMenuExpanded) {
                                        FavoriteItemActionPopup(
                                            items = listOf(
                                                "Copy Video Link" to {
                                                    ytMenuExpanded = false
                                                    val cb = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                    cb?.setPrimaryClip(android.content.ClipData.newPlainText("YouTube Link", ytUrl))
                                                    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                                                },
                                                "Remove from Favorites" to {
                                                    ytMenuExpanded = false
                                                    onToggleFavoriteVideo(ytUrl)
                                                }
                                            ),
                                            onDismiss = { ytMenuExpanded = false }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else if (selectedPlaylist != null) {
        // Detailed Custom Playlist View
        val playlist = selectedPlaylist!!
        Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { selectedPlaylist = null },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_back),
                        contentDescription = "Back",
                        colorFilter = ColorFilter.tint(colors.text),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                BasicText(
                    text = "${playlist.name} (${playlist.items.size})",
                    style = TextStyle(
                        color = colors.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (playlist.items.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accent)
                            .clickable {
                                val first = playlist.items.first()
                                libraryStore.activePlayQueue = PlayQueue(
                                    source = PlayQueueSource.PLAYLIST,
                                    sourceId = playlist.id,
                                    sourceTitle = playlist.name,
                                    items = playlist.items,
                                    currentIndex = 0
                                )
                                onPlayVideo(first.title, first.path, first.mediaId, first.dateModifiedMs, first.isPortrait)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        BasicText(
                            text = "Play All",
                            style = TextStyle(
                                color = contrastTextOn(colors.accent),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            if (playlist.items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    BasicText(
                        text = "Playlist is empty.\nSelect videos from your library and choose 'Add to playlist'.",
                        style = TextStyle(
                            color = colors.textSecondary,
                            fontSize = 14.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 72.dp)
                ) {
                    items(playlist.items, key = { it.path }) { item ->
                        val isRemote = NetworkPrivacyGate.isRemoteUri(item.path)
                        val isYt = YouTubeUrlParser.isYouTubeUrl(item.path)
                        val isLocked = isRemote && isPrivacyMode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceContainerHigh)
                                .clickable {
                                    if (isLocked) {
                                        Toast.makeText(context, "Blocked: Privacy Mode is active 🔒", Toast.LENGTH_SHORT).show()
                                        return@clickable
                                    }
                                    val idx = playlist.items.indexOfFirst { it.path == item.path }.coerceAtLeast(0)
                                    libraryStore.activePlayQueue = PlayQueue(
                                        source = PlayQueueSource.PLAYLIST,
                                        sourceId = playlist.id,
                                        sourceTitle = playlist.name,
                                        items = playlist.items,
                                        currentIndex = idx
                                    )
                                    onPlayVideo(item.title, item.path, item.mediaId, item.dateModifiedMs, item.isPortrait)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isYt) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(FreedomPalette.DangerRed.copy(alpha = 0.14f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            BasicText(
                                                text = "YT",
                                                style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    BasicText(
                                        text = item.title,
                                        style = TextStyle(
                                            color = if (isLocked) colors.textSecondary else colors.text,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isLocked) {
                                        BasicText(
                                            text = "🔒",
                                            style = TextStyle(fontSize = 11.sp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                BasicText(
                                    text = item.path,
                                    style = TextStyle(
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Box(
                                modifier = Modifier
                                    .touchTarget()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        scope.launch {
                                            libraryStore.removeVideoFromPlaylist(playlist.id, item.path)
                                            refreshPlaylists()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                DeleteIcon(color = colors.textSecondary.copy(alpha = 0.7f), thickness = 2.0f)
                            }
                        }
                    }
                }
            }
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            // Material 3 Expressive Connected Pill Switcher: [ Playlists | Bookmarks ]
            PlaylistsBookmarksSegmentedBar(
                activeSubTab = activeSubTab,
                onSelect = { activeSubTab = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            if (activeSubTab == "bookmarks") {
                BrowserBookmarksSection(
                    libraryStore = libraryStore,
                    repo = repo,
                    thumbEngine = thumbEngine,
                    onPlayVideo = onPlayVideo,
                    onPlayBookmark = onPlayBookmark,
                    modifier = Modifier.weight(1f)
                )
            } else {
                // Main Overview: Playlists & Collections
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        text = "Playlists & Collections",
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accent.copy(alpha = 0.15f))
                            .clickable { showCreateDialog = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        BasicText(
                            text = "+ New Playlist",
                            style = TextStyle(
                                color = colors.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // Card 1: Favorites Auto-Playlist
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.surface)
                        .clickable { viewingFavoritesList = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(FreedomPalette.StarGold.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        StarIcon(color = FreedomPalette.StarGold, modifier = Modifier.size(24.dp))
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = "Favorites",
                            style = TextStyle(
                                color = colors.text,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val totalFavCount = favVideos.size + networkFavItems.size + ytFavItems.size
                        BasicText(
                            text = if (totalFavCount == 0) "0 videos" else if (totalFavCount == 1) "1 video" else "$totalFavCount videos",
                            style = TextStyle(
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        )
                    }

                    Image(
                        painter = painterResource(CoreUiR.drawable.morphe_settings_toolbar_arrow_left),
                        contentDescription = "Open",
                        colorFilter = ColorFilter.tint(colors.textSecondary.copy(alpha = 0.5f)),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Section 2: Custom Playlists
            if (userPlaylists.isNotEmpty()) {
                item {
                    BasicText(
                        text = "My Playlists (${userPlaylists.size})",
                        style = TextStyle(
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(userPlaylists, key = { it.id }) { pl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(colors.surface)
                            .clickable { selectedPlaylist = pl }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(CoreUiR.drawable.ic_m3_play),
                                contentDescription = "Playlist",
                                colorFilter = ColorFilter.tint(colors.accent),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                text = pl.name,
                                style = TextStyle(
                                    color = colors.text,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            BasicText(
                                text = "${pl.items.size} videos",
                                style = TextStyle(
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            )
                        }

                        // Play All Quick Button
                        if (pl.items.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .touchTarget()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val first = pl.items.first()
                                        libraryStore.activePlayQueue = PlayQueue(
                                            source = PlayQueueSource.PLAYLIST,
                                            sourceId = pl.id,
                                            sourceTitle = pl.name,
                                            items = pl.items,
                                            currentIndex = 0
                                        )
                                        onPlayVideo(first.title, first.path, first.mediaId, first.dateModifiedMs, first.isPortrait)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(CoreUiR.drawable.ic_m3_play),
                                    contentDescription = "Play Playlist",
                                    colorFilter = ColorFilter.tint(colors.accent),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Delete Playlist Button
                        Box(
                            modifier = Modifier
                                .touchTarget()
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { playlistToDelete = pl },
                            contentAlignment = Alignment.Center
                        ) {
                            DeleteIcon(color = colors.textSecondary.copy(alpha = 0.6f), thickness = 2.0f)
                        }
                    }
                }
            }
        }
        }
    }

    // Create New Playlist Modal
    if (showCreateDialog) {
        var playlistName by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showCreateDialog = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(22.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BasicText(
                        text = "Create Playlist",
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    BasicTextField(
                        value = playlistName,
                        onValueChange = { playlistName = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(colors.accent),
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceContainer)
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (playlistName.isEmpty()) {
                                    BasicText(
                                        text = "Playlist name",
                                        style = TextStyle(
                                            color = colors.textSecondary.copy(alpha = 0.6f),
                                            fontSize = 15.sp
                                        )
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surfaceContainer)
                                .clickable { showCreateDialog = false }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            BasicText(
                                text = "Cancel",
                                style = TextStyle(color = colors.textSecondary, fontSize = 14.sp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        val canCreate = playlistName.trim().isNotBlank()
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (canCreate) colors.accent else colors.accent.copy(alpha = 0.35f))
                                .clickable(enabled = canCreate) {
                                    val trimmed = playlistName.trim()
                                    scope.launch {
                                        val newPl = CustomPlaylist(
                                            id = UUID.randomUUID().toString(),
                                            name = trimmed,
                                            items = emptyList()
                                        )
                                        libraryStore.saveUserPlaylist(newPl)
                                        refreshPlaylists()
                                        showCreateDialog = false
                                        Toast.makeText(context, "Created playlist \"$trimmed\"", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            BasicText(
                                text = "Create",
                                style = TextStyle(
                                    color = contrastTextOn(colors.accent),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    // Delete Playlist Confirmation Modal
    if (playlistToDelete != null) {
        val target = playlistToDelete!!
        Dialog(onDismissRequest = { playlistToDelete = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surfaceContainerHigh)
                    .padding(22.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BasicText(
                        text = "Delete Playlist",
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BasicText(
                        text = "Are you sure you want to delete \"${target.name}\"? Videos will remain on your device.",
                        style = TextStyle(
                            color = colors.textSecondary,
                            fontSize = 14.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { playlistToDelete = null }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            BasicText(
                                text = "Cancel",
                                style = TextStyle(color = colors.textSecondary, fontSize = 14.sp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.badgeRed)
                                .clickable {
                                    scope.launch {
                                        libraryStore.deleteUserPlaylist(target.id)
                                        refreshPlaylists()
                                        playlistToDelete = null
                                        Toast.makeText(context, "Deleted playlist \"${target.name}\"", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            BasicText(
                                text = "Delete",
                                style = TextStyle(
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun PlaylistsBookmarksSegmentedBar(
    activeSubTab: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFreedomColors.current
    val items = remember {
        listOf(
            "playlists" to "Playlists",
            "bookmarks" to "Bookmarks"
        )
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(colors.surface)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(50))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { (id, label) ->
            val isSelected = activeSubTab == id
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) colors.accent else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "subtab_bg_$id"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) contrastTextOn(colors.accent) else colors.textSecondary,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "subtab_fg_$id"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(bgColor)
                    .clickable { onSelect(id) }
                    .padding(vertical = 9.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = label,
                    style = TextStyle(
                        color = textColor,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FavoriteItemActionPopup(
    items: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    Popup(
        alignment = Alignment.TopEnd,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 180.dp, max = 230.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(18.dp))
                .padding(vertical = 6.dp)
        ) {
            items.forEach { (label, onClick) ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onClick)
                        .padding(horizontal = 16.dp, vertical = 11.dp)
                ) {
                    BasicText(
                        text = label,
                        style = TextStyle(
                            color = if (label.contains("Remove", ignoreCase = true)) {
                                FreedomPalette.DangerRed
                            } else {
                                colors.text
                            },
                            fontSize = 14.sp,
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
