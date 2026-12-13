package com.freedom.player.feature.browser

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.freedom.player.core.data.Bookmark
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.components.touchTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
internal data class VideoBookmarkContainer(
    val mediaPath: String,
    val title: String,
    val isNetwork: Boolean,
    val mediaFile: MediaFile?,
    val bookmarks: List<Bookmark>,
    val latestBookmarkAtMs: Long
)

private data class DeletedBookmarkUndo(
    val mediaPath: String,
    val bookmark: Bookmark
)

/**
 * Material 3 Expressive Video Bookmarks browser.
 *
 * Level 1: Per-video folder-style containers sorted by most recently bookmarked.
 * Level 2: Bookmark cards inside the selected video sorted by timestamp (00:00 -> end).
 */
@Composable
internal fun BrowserBookmarksSection(
    libraryStore: MediaLibraryStore,
    repo: MediaStoreRepository,
    thumbEngine: ThumbnailEngine,
    onPlayVideo: (title: String, path: String, mediaId: Long, dateModifiedMs: Long, isPortrait: Boolean) -> Unit,
    onPlayBookmark: (title: String, path: String, positionMs: Long, mediaId: Long, dateModifiedMs: Long, isPortrait: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var containers by remember { mutableStateOf<List<VideoBookmarkContainer>>(emptyList()) }
    var selectedMediaPath by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    var bookmarkToRename by remember { mutableStateOf<Pair<String, Bookmark>?>(null) }
    var containerToClear by remember { mutableStateOf<VideoBookmarkContainer?>(null) }
    var undoBanner by remember { mutableStateOf<DeletedBookmarkUndo?>(null) }

    val selectedContainer = remember(containers, selectedMediaPath) {
        selectedMediaPath?.let { path -> containers.find { it.mediaPath == path } }
    }

    suspend fun reloadBookmarks() {
        val loaded = withContext(Dispatchers.IO) {
            val allBookmarks = libraryStore.getAllBookmarks()
            if (allBookmarks.isEmpty()) return@withContext emptyList()

            val localVideosByPath = repo.getVideosForPaths(allBookmarks.keys)

            allBookmarks.mapNotNull { (path, rawList) ->
                if (rawList.isEmpty()) return@mapNotNull null
                val isNetwork = isNetworkUri(path)
                val matchedLocal = localVideosByPath[path]

                // Automatically hide local files that no longer exist on disk
                if (!isNetwork && matchedLocal == null && !File(path).exists()) {
                    return@mapNotNull null
                }

                val sortedBookmarks = rawList.sortedBy { it.positionMs }
                val latestAt = sortedBookmarks.maxOfOrNull { it.createdAtMs } ?: 0L
                val title = matchedLocal?.name ?: extractDisplayTitle(path)

                VideoBookmarkContainer(
                    mediaPath = path,
                    title = title,
                    isNetwork = isNetwork,
                    mediaFile = matchedLocal,
                    bookmarks = sortedBookmarks,
                    latestBookmarkAtMs = latestAt
                )
            }.sortedByDescending { it.latestBookmarkAtMs }
        }
        containers = loaded
        if (selectedMediaPath != null && loaded.none { it.mediaPath == selectedMediaPath }) {
            selectedMediaPath = null
        }
        isLoading = false
    }

    LaunchedEffect(Unit) {
        reloadBookmarks()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { reloadBookmarks() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Auto-dismiss Undo snackbar after 4 seconds
    LaunchedEffect(undoBanner) {
        if (undoBanner != null) {
            kotlinx.coroutines.delay(4000)
            undoBanner = null
        }
    }

    BackHandler(enabled = selectedContainer != null) {
        selectedMediaPath = null
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedContainer,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "bookmarks_drilldown"
        ) { activeContainer ->
            if (activeContainer != null) {
                // Level 2: Bookmark Cards inside the selected Video Container
                BookmarkContainerDetailView(
                    container = activeContainer,
                    onBack = { selectedMediaPath = null },
                    onPlayBookmark = { bookmark ->
                        val mf = activeContainer.mediaFile
                        onPlayBookmark(
                            activeContainer.title,
                            activeContainer.mediaPath,
                            bookmark.positionMs,
                            mf?.id ?: -1L,
                            mf?.dateModifiedMs ?: 0L,
                            mf?.isPortrait ?: false
                        )
                    },
                    onRenameBookmark = { bookmark ->
                        bookmarkToRename = activeContainer.mediaPath to bookmark
                    },
                    onDeleteBookmark = { bookmark ->
                        scope.launch {
                            libraryStore.removeBookmark(activeContainer.mediaPath, bookmark.id)
                            undoBanner = DeletedBookmarkUndo(activeContainer.mediaPath, bookmark)
                            reloadBookmarks()
                        }
                    },
                    onClearAll = { containerToClear = activeContainer }
                )
            } else {
                // Level 1: Per-Video Containers
                BookmarkContainersListView(
                    containers = containers,
                    isLoading = isLoading,
                    thumbEngine = thumbEngine,
                    onOpenContainer = { selectedMediaPath = it.mediaPath },
                    onOpenVideo = { container ->
                        val mf = container.mediaFile
                        onPlayVideo(
                            container.title,
                            container.mediaPath,
                            mf?.id ?: -1L,
                            mf?.dateModifiedMs ?: 0L,
                            mf?.isPortrait ?: false
                        )
                    },
                    onClearAll = { containerToClear = it }
                )
            }
        }

        // Undo Snackbar
        val activeUndo = undoBanner
        if (activeUndo != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "Bookmark deleted",
                    style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent.copy(alpha = 0.16f))
                        .clickable {
                            val restoreTarget = activeUndo
                            undoBanner = null
                            scope.launch {
                                libraryStore.addBookmark(
                                    restoreTarget.mediaPath,
                                    restoreTarget.bookmark.positionMs,
                                    restoreTarget.bookmark.note
                                )
                                reloadBookmarks()
                                Toast.makeText(context, "Bookmark restored", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    BasicText(
                        text = "Undo",
                        style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    // Rename Bookmark Note Dialog
    val renamePair = bookmarkToRename
    if (renamePair != null) {
        RenameBookmarkNoteDialog(
            initialNote = renamePair.second.note,
            positionLabel = formatBookmarkTimestamp(renamePair.second.positionMs),
            onDismiss = { bookmarkToRename = null },
            onSave = { newNote ->
                val (path, bm) = renamePair
                bookmarkToRename = null
                scope.launch {
                    libraryStore.updateBookmark(path, bm.id, bm.positionMs, newNote.trim())
                    reloadBookmarks()
                }
            }
        )
    }

    // Clear All Bookmarks Confirmation Dialog
    val clearTarget = containerToClear
    if (clearTarget != null) {
        ConfirmClearBookmarksDialog(
            videoTitle = clearTarget.title,
            count = clearTarget.bookmarks.size,
            onDismiss = { containerToClear = null },
            onConfirm = {
                val path = clearTarget.mediaPath
                containerToClear = null
                scope.launch {
                    clearTarget.bookmarks.forEach { bm ->
                        libraryStore.removeBookmark(path, bm.id)
                    }
                    if (selectedMediaPath == path) {
                        selectedMediaPath = null
                    }
                    reloadBookmarks()
                    Toast.makeText(context, "Bookmarks cleared", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@Composable
private fun BookmarkContainersListView(
    containers: List<VideoBookmarkContainer>,
    isLoading: Boolean,
    thumbEngine: ThumbnailEngine,
    onOpenContainer: (VideoBookmarkContainer) -> Unit,
    onOpenVideo: (VideoBookmarkContainer) -> Unit,
    onClearAll: (VideoBookmarkContainer) -> Unit
) {
    val colors = LocalFreedomColors.current

    if (!isLoading && containers.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(CoreUiR.drawable.ic_m3_bookmark),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.accent),
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                BasicText(
                    text = "No saved bookmarks yet",
                    style = TextStyle(color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                BasicText(
                    text = "Tap the bookmark icon while watching any video to save moments here.",
                    style = TextStyle(
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(containers, key = { it.mediaPath }) { container ->
            VideoBookmarkContainerCard(
                container = container,
                thumbEngine = thumbEngine,
                onClick = { onOpenContainer(container) },
                onOpenVideo = { onOpenVideo(container) },
                onClearAll = { onClearAll(container) }
            )
        }
    }
}

@Composable
private fun VideoBookmarkContainerCard(
    container: VideoBookmarkContainer,
    thumbEngine: ThumbnailEngine,
    onClick: () -> Unit,
    onOpenVideo: () -> Unit,
    onClearAll: () -> Unit
) {
    val colors = LocalFreedomColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    var thumbBitmap by remember(container.mediaPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(container.mediaPath, container.mediaFile) {
        val mf = container.mediaFile
        if (mf != null) {
            thumbBitmap = withContext(Dispatchers.IO) {
                thumbEngine.loadThumbnail(mf.id, mf.uri, mf.dateModifiedMs, mf.path, thumbEngine.framePositionPercent)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surface)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Video Thumbnail
        Box(
            modifier = Modifier
                .width(88.dp)
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_bookmark),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.accent.copy(alpha = 0.7f)),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = container.title,
                style = TextStyle(
                    color = colors.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Bookmark count pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    val countLabel = if (container.bookmarks.size == 1) "1 bookmark" else "${container.bookmarks.size} bookmarks"
                    BasicText(
                        text = countLabel,
                        style = TextStyle(
                            color = colors.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (container.isNetwork) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.surfaceContainerHigh)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        BasicText(
                            text = "Network",
                            style = TextStyle(
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        Box {
            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { menuExpanded = true },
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

            if (menuExpanded) {
                BookmarkActionPopup(
                    items = listOf(
                        "Open video" to { menuExpanded = false; onOpenVideo() },
                        "Clear all bookmarks" to { menuExpanded = false; onClearAll() }
                    ),
                    onDismiss = { menuExpanded = false }
                )
            }
        }
    }
}

@Composable
private fun BookmarkContainerDetailView(
    container: VideoBookmarkContainer,
    onBack: () -> Unit,
    onPlayBookmark: (Bookmark) -> Unit,
    onRenameBookmark: (Bookmark) -> Unit,
    onDeleteBookmark: (Bookmark) -> Unit,
    onClearAll: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Detail Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_back),
                    contentDescription = "Back",
                    colorFilter = ColorFilter.tint(colors.text),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = container.title,
                    style = TextStyle(
                        color = colors.text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val countText = if (container.bookmarks.size == 1) "1 bookmark" else "${container.bookmarks.size} bookmarks"
                BasicText(
                    text = countText,
                    style = TextStyle(color = colors.textSecondary, fontSize = 12.sp),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(FreedomPalette.DangerRed.copy(alpha = 0.14f))
                    .clickable(onClick = onClearAll)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                BasicText(
                    text = "Clear all",
                    style = TextStyle(
                        color = FreedomPalette.DangerRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(container.bookmarks, key = { it.id }) { bookmark ->
                BookmarkItemCard(
                    bookmark = bookmark,
                    onPlay = { onPlayBookmark(bookmark) },
                    onRename = { onRenameBookmark(bookmark) },
                    onDelete = { onDeleteBookmark(bookmark) }
                )
            }
        }
    }
}

@Composable
private fun BookmarkItemCard(
    bookmark: Bookmark,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalFreedomColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    val timeLabel = remember(bookmark.positionMs) { formatBookmarkTimestamp(bookmark.positionMs) }
    val displayNote = bookmark.note.trim().ifBlank { "Bookmark @ $timeLabel" }
    val dateLabel = remember(bookmark.createdAtMs) {
        if (bookmark.createdAtMs > 0L) {
            SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(bookmark.createdAtMs))
        } else {
            ""
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onPlay)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // High-contrast M3 Expressive Timestamp Pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.accent.copy(alpha = 0.16f))
                .padding(horizontal = 11.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = timeLabel,
                style = TextStyle(
                    color = colors.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = displayNote,
                style = TextStyle(
                    color = colors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (dateLabel.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                BasicText(
                    text = dateLabel,
                    style = TextStyle(
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        Box {
            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { menuExpanded = true },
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

            if (menuExpanded) {
                BookmarkActionPopup(
                    items = listOf(
                        "Rename" to { menuExpanded = false; onRename() },
                        "Delete" to { menuExpanded = false; onDelete() }
                    ),
                    onDismiss = { menuExpanded = false }
                )
            }
        }
    }
}

@Composable
private fun RenameBookmarkNoteDialog(
    initialNote: String,
    positionLabel: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = LocalFreedomColors.current
    var text by remember { mutableStateOf(initialNote) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = "Rename Bookmark",
                    style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    BasicText(
                        text = positionLabel,
                        style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(14.dp))
                    .clickable { focusRequester.requestFocus() }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (text.isEmpty()) {
                    BasicText(
                        text = "Bookmark @ $positionLabel",
                        style = TextStyle(color = colors.textSecondary.copy(alpha = 0.6f), fontSize = 14.sp),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.text, fontSize = 14.sp),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSave(text) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    BasicText(
                        text = "Cancel",
                        style = TextStyle(color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .clickable { onSave(text) }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    BasicText(
                        text = "Save",
                        style = TextStyle(color = contrastTextOn(colors.accent), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmClearBookmarksDialog(
    videoTitle: String,
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            BasicText(
                text = "Clear all bookmarks?",
                style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            BasicText(
                text = "Remove $count saved bookmark${if (count == 1) "" else "s"} for \"$videoTitle\"?",
                style = TextStyle(color = colors.textSecondary, fontSize = 13.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    BasicText(
                        text = "Cancel",
                        style = TextStyle(color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(FreedomPalette.DangerRed)
                        .clickable(onClick = onConfirm)
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    BasicText(
                        text = "Clear all",
                        style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

internal fun formatBookmarkTimestamp(positionMs: Long): String {
    val totalSeconds = (positionMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private fun isNetworkUri(path: String): Boolean {
    val lower = path.lowercase(Locale.US)
    return lower.startsWith("http://") ||
        lower.startsWith("https://") ||
        lower.startsWith("smb://") ||
        lower.startsWith("ftp://") ||
        lower.startsWith("sftp://") ||
        lower.startsWith("webdav://") ||
        lower.startsWith("webdavs://") ||
        lower.startsWith("content://")
}

private fun extractDisplayTitle(path: String): String {
    val decoded = runCatching { Uri.decode(path) }.getOrDefault(path)
    val trimmed = decoded.substringBefore('?').trimEnd('/')
    val segment = trimmed.substringAfterLast('/')
    return segment.ifBlank { path }
}

@Composable
private fun BookmarkActionPopup(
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
                .widthIn(min = 170.dp, max = 220.dp)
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
                            color = if (label.contains("Delete", ignoreCase = true) || label.contains("Clear", ignoreCase = true)) {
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
