package com.freedom.player.feature.networkstorage.ui

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.network.youtube.YouTubeExtractorService
import com.freedom.player.core.network.youtube.YouTubeResolvedVideo
import com.freedom.player.core.network.youtube.YouTubeSearchItem
import com.freedom.player.core.network.youtube.YouTubeUrlParser
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.YouTubeAddToPlaylistDialog
import com.freedom.player.core.ui.components.YouTubeDownloadQualityDialog
import com.freedom.player.core.ui.components.YouTubeLinkActions
import com.freedom.player.core.ui.contrastTextOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private val ytThumbCache: LruCache<String, Bitmap> by lazy {
    object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }
}

private val ytThumbClient: OkHttpClient by lazy {
    com.freedom.player.core.network.NetworkPrivacyHttp.newClientBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun YouTubeHubScreen(
    isMiniPlayerVisible: Boolean = false,
    onBack: () -> Unit,
    onPlayResolvedVideo: (YouTubeResolvedVideo) -> Unit
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }

    val isPrivacyMode by NetworkPrivacyGate.isPrivacyMode.collectAsState()
    LaunchedEffect(isPrivacyMode) {
        if (isPrivacyMode) {
            onBack()
        }
    }

    BackHandler(onBack = onBack)

    var query by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var hasMoreResults by remember { mutableStateOf(false) }
    var activeSearchQuery by remember { mutableStateOf("") }
    var isResolvingVideoId by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<YouTubeSearchItem>>(emptyList()) }

    val libraryStore = remember { MediaLibraryStore(context) }
    var favoriteUrls by remember { mutableStateOf<Set<String>>(emptySet()) }
    var searchHistory by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(Unit) {
        favoriteUrls = libraryStore.getFavoriteFiles()
        searchHistory = libraryStore.getYouTubeSearchHistory()
    }
    var menuTargetItem by remember { mutableStateOf<YouTubeSearchItem?>(null) }
    var playlistTargetItem by remember { mutableStateOf<YouTubeSearchItem?>(null) }
    var downloadTargetVideo by remember { mutableStateOf<YouTubeResolvedVideo?>(null) }

    fun resolveAndPlay(urlOrId: String, itemId: String) {
        if (NetworkPrivacyGate.isPrivacyMode.value) {
            Toast.makeText(context, "Blocked: Privacy Mode is active", Toast.LENGTH_SHORT).show()
            return
        }
        if (isResolvingVideoId != null) return
        isResolvingVideoId = itemId
        errorMessage = null
        scope.launch {
            val ytSettings = com.freedom.player.core.data.MediaLibraryStore(context).getInitialAppSettings()
            val res = YouTubeExtractorService.resolveVideo(
                urlOrId = urlOrId,
                preferredMaxHeight = ytSettings.youtubeDefaultQualityHeight,
                preferredCodec = ytSettings.youtubePreferredCodec
            )
            isResolvingVideoId = null
            res.onSuccess { resolved ->
                onPlayResolvedVideo(resolved)
            }.onFailure { err ->
                val msg = err.message ?: "Failed to extract YouTube stream"
                errorMessage = msg
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun submitQuery(rawInput: String = query) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        keyboardController?.hide()
        if (YouTubeUrlParser.isYouTubeUrl(trimmed)) {
            resolveAndPlay(trimmed, trimmed)
            return
        }
        if (NetworkPrivacyGate.isPrivacyMode.value) {
            Toast.makeText(context, "Blocked: Privacy Mode is active", Toast.LENGTH_SHORT).show()
            return
        }
        isSearching = true
        hasMoreResults = false
        activeSearchQuery = trimmed
        errorMessage = null
        scope.launch {
            searchHistory = libraryStore.addYouTubeSearchHistory(trimmed)
            val res = YouTubeExtractorService.searchVideosPaged(trimmed)
            isSearching = false
            res.onSuccess { page ->
                results = page.items
                hasMoreResults = page.hasMore
                if (page.items.isEmpty()) {
                    errorMessage = "No videos found for \"$trimmed\""
                }
            }.onFailure { err ->
                errorMessage = err.message ?: "YouTube search failed"
            }
        }
    }

    fun loadMoreResults() {
        if (isLoadingMore || !hasMoreResults || activeSearchQuery.isBlank()) return
        if (NetworkPrivacyGate.isPrivacyMode.value) {
            Toast.makeText(context, "Blocked: Privacy Mode is active", Toast.LENGTH_SHORT).show()
            return
        }
        isLoadingMore = true
        scope.launch {
            val res = YouTubeExtractorService.loadMoreSearchVideos(activeSearchQuery)
            isLoadingMore = false
            res.onSuccess { page ->
                val seen = results.map { it.videoId }.toHashSet()
                val appended = page.items.filter { seen.add(it.videoId) }
                results = results + appended
                hasMoreResults = page.hasMore && appended.isNotEmpty()
            }.onFailure { err ->
                Toast.makeText(context, err.message ?: "Failed to load more results", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val isQueryYouTubeUrl = YouTubeUrlParser.isYouTubeUrl(query)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Unified Slim Single-Row YouTube Search & URL Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_back),
                    contentDescription = "Back",
                    colorFilter = ColorFilter.tint(colors.text),
                    modifier = Modifier.size(19.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainer)
                    .border(
                        width = 1.dp,
                        color = if (isQueryYouTubeUrl) FreedomPalette.DangerRed.copy(alpha = 0.55f)
                        else colors.outlineVariant.copy(alpha = 0.35f),
                        shape = CircleShape
                    )
                    .clickable { searchFocusRequester.requestFocus() }
                    .padding(start = 14.dp, end = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            BasicText(
                                text = "Search YouTube or paste link...",
                                style = TextStyle(color = colors.textSecondary, fontSize = 13.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.text, fontSize = 13.sp),
                            cursorBrush = SolidColor(colors.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { submitQuery() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                        )
                    }

                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { query = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = "✕",
                                style = TextStyle(color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clip = clipboard?.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                                    val extracted = YouTubeUrlParser.extractYouTubeUrlFromText(clip) ?: clip
                                    if (!extracted.isNullOrBlank()) {
                                        query = extracted
                                        if (YouTubeUrlParser.isYouTubeUrl(extracted)) {
                                            resolveAndPlay(extracted, extracted)
                                        } else {
                                            submitQuery(extracted)
                                        }
                                    } else {
                                        Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            ClipboardGlyph(color = colors.textSecondary, modifier = Modifier.size(15.dp))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isSearching && isResolvingVideoId == null) { submitQuery() },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(
                                if (isQueryYouTubeUrl) CoreUiR.drawable.ic_m3_play else CoreUiR.drawable.ic_m3_search
                            ),
                            contentDescription = if (isQueryYouTubeUrl) "Play link" else "Search",
                            colorFilter = ColorFilter.tint(
                                if (isQueryYouTubeUrl) FreedomPalette.DangerRed
                                else if (query.isNotBlank()) colors.text
                                else colors.textSecondary
                            ),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (isSearching || isResolvingVideoId != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accent.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                BasicText(
                    text = if (isResolvingVideoId != null) "Extracting video & audio streams..." else "Searching YouTube...",
                    style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(FreedomPalette.DangerRed.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                BasicText(
                    text = errorMessage!!,
                    style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (results.isEmpty() && !isSearching) {
            if (searchHistory.isNotEmpty() && errorMessage == null) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 4.dp,
                        bottom = if (isMiniPlayerVisible) 84.dp else 20.dp
                    )
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                text = "Recent searches",
                                style = TextStyle(color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1
                            )
                            BasicText(
                                text = "Clear all",
                                style = TextStyle(color = colors.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        scope.launch {
                                            libraryStore.clearYouTubeSearchHistory()
                                            searchHistory = emptyList()
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    items(searchHistory, key = { it }) { itemQuery ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    query = itemQuery
                                    submitQuery(itemQuery)
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(CoreUiR.drawable.ic_m3_history),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(colors.textSecondary),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            BasicText(
                                text = itemQuery,
                                style = TextStyle(color = colors.text, fontSize = 13.5.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        scope.launch {
                                            searchHistory = libraryStore.removeYouTubeSearchHistory(itemQuery)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = "✕",
                                    style = TextStyle(color = colors.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.surfaceContainer)
                            .padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(FreedomPalette.DangerRed.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(CoreUiR.drawable.ic_m3_play),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(FreedomPalette.DangerRed),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        BasicText(
                            text = "Search or Paste a YouTube Link",
                            style = TextStyle(color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        BasicText(
                            text = "Streams are extracted on-device and protected by Privacy Mode.",
                            style = TextStyle(color = colors.textSecondary, fontSize = 12.sp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 6.dp,
                    bottom = if (isMiniPlayerVisible) 84.dp else 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(results, key = { it.videoId }) { item ->
                    YouTubeSearchResultCard(
                        item = item,
                        isResolving = isResolvingVideoId == item.videoId,
                        isFavorite = favoriteUrls.contains(YouTubeUrlParser.canonicalWatchUrl(item.url)),
                        onMoreClick = { menuTargetItem = item },
                        onClick = { resolveAndPlay(item.url, item.videoId) }
                    )
                }
                if (hasMoreResults) {
                    item(key = "yt_load_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceContainer)
                                .border(1.dp, colors.outlineVariant.copy(alpha = 0.25f), CircleShape)
                                .clickable(enabled = !isLoadingMore) { loadMoreResults() }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = if (isLoadingMore) "Loading more..." else "Load More Results (${results.size} loaded)",
                                style = TextStyle(color = colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    val activeMenu = menuTargetItem
    if (activeMenu != null) {
        val canonicalUrl = YouTubeUrlParser.canonicalWatchUrl(activeMenu.url)
        val isFav = favoriteUrls.contains(canonicalUrl)
        YouTubeSearchItemMenuDialog(
            item = activeMenu,
            isFavorite = isFav,
            onDismiss = { menuTargetItem = null },
            onCopyLink = {
                menuTargetItem = null
                YouTubeLinkActions.copyLink(context, canonicalUrl)
            },
            onToggleFavorite = {
                menuTargetItem = null
                scope.launch {
                    val nowFav = YouTubeLinkActions.toggleFavoriteWithTitle(
                        store = libraryStore,
                        canonicalUrl = canonicalUrl,
                        title = activeMenu.title,
                        durationMs = activeMenu.durationMs
                    )
                    favoriteUrls = libraryStore.getFavoriteFiles()
                    Toast.makeText(
                        context,
                        if (nowFav) "Added to Favorites ★" else "Removed from Favorites",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onAddToPlaylist = {
                menuTargetItem = null
                playlistTargetItem = activeMenu
            },
            onDownload = {
                menuTargetItem = null
                if (isResolvingVideoId == null) {
                    isResolvingVideoId = activeMenu.videoId
                    scope.launch {
                        val res = YouTubeExtractorService.resolveVideo(activeMenu.url)
                        isResolvingVideoId = null
                        res.onSuccess { resolved ->
                            downloadTargetVideo = resolved
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "Failed to load streams", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        )
    }

    val plTarget = playlistTargetItem
    if (plTarget != null) {
        YouTubeAddToPlaylistDialog(
            libraryStore = libraryStore,
            videoTitle = plTarget.title,
            canonicalUrl = YouTubeUrlParser.canonicalWatchUrl(plTarget.url),
            durationMs = plTarget.durationMs,
            onDismiss = { playlistTargetItem = null }
        )
    }

    val dlTarget = downloadTargetVideo
    if (dlTarget != null) {
        YouTubeDownloadQualityDialog(
            resolved = dlTarget,
            onDismiss = { downloadTargetVideo = null }
        )
    }
}

@Composable
private fun YouTubeSearchResultCard(
    item: YouTubeSearchItem,
    isResolving: Boolean,
    isFavorite: Boolean,
    onMoreClick: () -> Unit,
    onClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val thumbBitmap = rememberYouTubeThumbnail(item.thumbnailUrl)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainer)
            .clickable(enabled = !isResolving, onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(138.dp)
                .height(78.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface),
            contentAlignment = Alignment.Center
        ) {
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap.asImageBitmap(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_play),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.textSecondary),
                    modifier = Modifier.size(22.dp)
                )
            }

            val badgeText = when {
                isResolving -> "..."
                item.isLive -> "LIVE"
                item.durationMs > 0 -> formatYtDuration(item.durationMs)
                else -> null
            }
            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (item.isLive) FreedomPalette.DangerRed else Color.Black.copy(alpha = 0.78f)
                        )
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    BasicText(
                        text = badgeText,
                        style = TextStyle(color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = item.title,
                style = TextStyle(color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            val meta = buildString {
                if (item.uploaderName.isNotBlank()) append(item.uploaderName)
                if (item.viewCount > 0) {
                    if (isNotEmpty()) append(" • ")
                    append(formatViewCount(item.viewCount))
                }
            }
            if (meta.isNotEmpty()) {
                BasicText(
                    text = meta,
                    style = TextStyle(color = colors.textSecondary, fontSize = 11.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (isFavorite) FreedomPalette.StarGold.copy(alpha = 0.14f)
                    else Color.Transparent
                )
                .clickable { onMoreClick() },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(CoreUiR.drawable.ic_m3_overflow),
                contentDescription = "More options",
                colorFilter = ColorFilter.tint(if (isFavorite) FreedomPalette.StarGold else colors.textSecondary),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun YouTubeSearchItemMenuDialog(
    item: YouTubeSearchItem,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onCopyLink: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDownload: () -> Unit
) {
    val colors = LocalFreedomColors.current
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BasicText(
                text = item.title,
                style = TextStyle(color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.uploaderName.isNotBlank()) {
                BasicText(
                    text = item.uploaderName,
                    style = TextStyle(color = colors.textSecondary, fontSize = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            YouTubeM3EOptionPill(
                iconRes = CoreUiR.drawable.ic_m3_content_copy,
                iconTint = colors.accent,
                label = "Copy Video Link",
                onClick = onCopyLink
            )
            YouTubeM3EOptionPill(
                iconRes = if (isFavorite) CoreUiR.drawable.ic_m3_star else CoreUiR.drawable.ic_m3_star_outline,
                iconTint = FreedomPalette.StarGold,
                label = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                onClick = onToggleFavorite
            )
            YouTubeM3EOptionPill(
                iconRes = CoreUiR.drawable.ic_m3_add,
                iconTint = Color(0xFF38BDF8),
                label = "Add to Playlist",
                onClick = onAddToPlaylist
            )
            YouTubeM3EOptionPill(
                iconRes = CoreUiR.drawable.ic_m3_download,
                iconTint = Color(0xFF10B981),
                label = "Download Video / Audio",
                onClick = onDownload
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surface)
                        .clickable { onDismiss() }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    BasicText(
                        text = "Close",
                        style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    )
                }
            }
        }
    }
}

@Composable
private fun YouTubeM3EOptionPill(
    iconRes: Int,
    iconTint: Color,
    label: String,
    onClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                colorFilter = ColorFilter.tint(iconTint),
                modifier = Modifier.size(18.dp)
            )
        }
        BasicText(
            text = label,
            style = TextStyle(color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun rememberYouTubeThumbnail(url: String?): Bitmap? {
    val isPrivacyMode by NetworkPrivacyGate.isPrivacyMode.collectAsState()
    var bitmap by remember(url) { mutableStateOf(url?.let { ytThumbCache.get(it) }) }

    LaunchedEffect(url, isPrivacyMode) {
        if (url.isNullOrBlank() || isPrivacyMode) {
            bitmap = null
            return@LaunchedEffect
        }
        val cached = ytThumbCache.get(url)
        if (cached != null) {
            bitmap = cached
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                NetworkPrivacyGate.assertAllowed("YouTube thumbnail")
                val req = Request.Builder().url(url).build()
                ytThumbClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val bytes = resp.body?.bytes() ?: return@use null
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            }.getOrNull()
        }
        if (loaded != null) {
            ytThumbCache.put(url, loaded)
            bitmap = loaded
        }
    }
    return bitmap
}

private fun formatYtDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) {
        String.format("%d:%02d:%02d", h, m, s)
    } else {
        String.format("%d:%02d", m, s)
    }
}

private fun formatViewCount(views: Long): String {
    return when {
        views >= 1_000_000_000L -> String.format("%.1fB views", views / 1_000_000_000.0)
        views >= 1_000_000L -> String.format("%.1fM views", views / 1_000_000.0)
        views >= 1_000L -> String.format("%.1fK views", views / 1_000.0)
        else -> "$views views"
    }
}

@Composable
private fun ClipboardGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokePx = 1.6.dp.toPx()
        val w = size.width
        val h = size.height
        val clipW = w * 0.42f
        val clipH = h * 0.18f
        // Board body
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.14f, h * 0.16f),
            size = Size(w * 0.72f, h * 0.76f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(width = strokePx)
        )
        // Top clip
        drawRoundRect(
            color = color,
            topLeft = Offset((w - clipW) / 2f, h * 0.06f),
            size = Size(clipW, clipH),
            cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx()),
            style = Stroke(width = strokePx)
        )
    }
}
