package com.freedom.player.feature.player

import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.ui.FreedomPalette

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Path
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.freedom.player.core.ui.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.rememberLazyListState
import com.freedom.player.core.data.Bookmark
import com.freedom.player.core.data.CustomChapter
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.ClapperboardIcon
import com.freedom.player.core.ui.components.DeleteIcon
import com.freedom.player.core.ui.components.RenameIcon
import com.freedom.player.core.ui.components.ThreeDotsIcon

/** "Chapters" | "Bookmarks" segmented control — matches portrait.html's .panel-tabs / mockup.html's .card-tabs. */
@Composable
fun PanelTabs(state: PlayerState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
            .padding(2.dp)
    ) {
        listOf("chapters" to "Chapters", "bookmarks" to "Bookmarks").forEach { (key, label) ->
            val active = state.activePanelTab == key
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (active) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { state.activePanelTab = key }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    label,
                    style = TextStyle(
                        color = if (active) Color.White else Color.Gray,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                )
            }
        }
    }
}

private fun formatChapterDuration(durationMs: Long): String {
    if (durationMs <= 0L) return ""
    val totalSeconds = (durationMs + 500L) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return when {
        minutes == 0L -> "$seconds ${if (seconds == 1L) "second" else "seconds"}"
        seconds == 0L -> "$minutes ${if (minutes == 1L) "minute" else "minutes"}"
        else -> "$minutes min $seconds s"
    }
}

/**
 * Scrollable chapter/bookmark card list — clicking a card seeks to timestamp.
 * Bookmarks have a 3-dots button with "Edit bookmark" and "Delete bookmark" options.
 */
@Composable
fun PanelCardList(
    state: PlayerState,
    modifier: Modifier = Modifier,
    onAddBookmarkClick: (() -> Unit)? = null,
    onDeleteBookmark: (String) -> Unit = {},
    onUpdateBookmark: (String, Long, String) -> Unit = { _, _, _ -> },
    @Suppress("UNUSED_PARAMETER") onAddChapterClick: (() -> Unit)? = null,
    onDeleteChapter: (String) -> Unit = {},
    onUpdateChapter: (String, Long, String) -> Unit = { _, _, _ -> },
    onConvertBookmarksToChapters: (() -> Unit)? = null
) {
    val colors = LocalFreedomColors.current
    val showChapters = state.activePanelTab == "chapters"
    val videoPath = state.videoPath

    var bookmarkToEdit by remember { mutableStateOf<Bookmark?>(null) }
    var bookmarkToDelete by remember { mutableStateOf<Bookmark?>(null) }
    var chapterToEdit by remember { mutableStateOf<CustomChapter?>(null) }
    var chapterToDelete by remember { mutableStateOf<CustomChapter?>(null) }
    var showOverrideConfirmDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    // Smoothly vertically center active chapter card on open/tab switch; stay on top for bookmarks
    LaunchedEffect(state.activePanelTab, state.panelOpen, state.isLandscapeSidebarOpen) {
        if (state.panelOpen || state.isLandscapeSidebarOpen) {
            if (state.activePanelTab == "chapters" && state.chapters.isNotEmpty()) {
                val activeIdx = state.currentChapterIndex.coerceIn(0, state.chapters.lastIndex)
                val visibleHeight = listState.layoutInfo.viewportSize.height
                val approxCardHeightPx = 280
                val centerOffset = ((visibleHeight - approxCardHeightPx) / 2).coerceAtLeast(0)
                listState.scrollToItem(activeIdx, scrollOffset = -centerOffset)
            } else if (state.activePanelTab == "bookmarks") {
                listState.scrollToItem(0)
            }
        }
    }

    // Edit Bookmark Dialog
    bookmarkToEdit?.let { bm ->
        EditBookmarkDialog(
            bookmark = bm,
            state = state,
            onSave = { newPosMs, newNote ->
                onUpdateBookmark(bm.id, newPosMs, newNote)
                bookmarkToEdit = null
            },
            onDismiss = { bookmarkToEdit = null }
        )
    }

    // Delete Bookmark Confirmation Dialog
    bookmarkToDelete?.let { bm ->
        DeleteBookmarkConfirmDialog(
            bookmark = bm,
            onConfirm = {
                if (state.loopingBookmarkId == bm.id) {
                    state.loopingBookmarkId = null
                }
                onDeleteBookmark(bm.id)
                bookmarkToDelete = null
            },
            onDismiss = { bookmarkToDelete = null }
        )
    }

    // Edit Chapter Dialog
    chapterToEdit?.let { ch ->
        EditChapterDialog(
            chapter = ch,
            state = state,
            onSave = { newPosMs, newTitle ->
                onUpdateChapter(ch.id, newPosMs, newTitle)
                chapterToEdit = null
            },
            onDismiss = { chapterToEdit = null }
        )
    }

    // Delete Chapter Confirmation Dialog
    chapterToDelete?.let { ch ->
        DeleteChapterConfirmDialog(
            chapter = ch,
            onConfirm = {
                if (state.loopingChapterIndex != -1) {
                    state.loopingChapterIndex = -1
                }
                onDeleteChapter(ch.id)
                chapterToDelete = null
            },
            onDismiss = { chapterToDelete = null }
        )
    }

    // Override Embedded Chapters Alert
    if (showOverrideConfirmDialog) {
        OverrideEmbeddedChaptersAlert(
            embeddedCount = state.embeddedChapters.size,
            onConfirm = {
                showOverrideConfirmDialog = false
                onConvertBookmarksToChapters?.invoke()
            },
            onDismiss = { showOverrideConfirmDialog = false }
        )
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
    ) {
        if (showChapters) {
            if (state.chapters.isEmpty()) {
                item { EmptyPanelMessage("No chapters in this video") }
            } else {
                itemsIndexed(
                    items = state.chapters,
                    key = { index, chapter -> "ch_${index}_${chapter.timeMs}" }
                ) { index, chapter ->
                    val nextTimeMs = state.chapters.getOrNull(index + 1)?.timeMs ?: state.durationMs
                    val chapterDurationMs = (nextTimeMs - chapter.timeMs).coerceAtLeast(0L)
                    val isActive = index == state.currentChapterIndex
                    val progressFractionProvider: (() -> Float)? = if (isActive && chapterDurationMs > 0) {
                        { ((state.positionMs - chapter.timeMs).toFloat() / chapterDurationMs.toFloat()).coerceIn(0f, 1f) }
                    } else null

                    val matchingCustom = state.customChapters.firstOrNull { it.timeMs == chapter.timeMs }
                    val onEditCustom: (() -> Unit)? = matchingCustom?.let { c -> { chapterToEdit = c } }
                    val onDeleteCustom: (() -> Unit)? = matchingCustom?.let { c -> { chapterToDelete = c } }
                    val isLooping = state.loopingChapterIndex == index

                    PanelCard(
                        title = chapter.title,
                        timeMs = chapter.timeMs,
                        durationText = formatChapterDuration(chapterDurationMs),
                        videoPath = videoPath,
                        active = isActive,
                        progressFractionProvider = progressFractionProvider,
                        onClick = {
                            if (state.loopingChapterIndex != -1 && state.loopingChapterIndex != index) {
                                state.loopingChapterIndex = -1
                            }
                            state.positionMs = chapter.timeMs
                            `is`.xyz.mpv.MPVLib.command(arrayOf("seek", (chapter.timeMs / 1000.0).toString(), "absolute+exact"))
                            state.showToast("Chapter: ${chapter.title}")
                        },
                        isLooping = isLooping,
                        onToggleLoop = { state.toggleLoopChapter(index) },
                        onEditBookmark = onEditCustom,
                        onDeleteBookmark = onDeleteCustom,
                        editLabel = "Edit chapter",
                        deleteLabel = "Delete chapter"
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable {
                            if (onAddBookmarkClick != null) onAddBookmarkClick() else state.activePanelTab = "add_bookmark"
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    BasicText(
                        "+ Add Bookmark",
                        style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
            if (state.bookmarks.isNotEmpty() && onConvertBookmarksToChapters != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.playerAccent.copy(alpha = 0.15f))
                            .border(1.dp, colors.playerAccent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .clickable {
                                if (state.embeddedChapters.isNotEmpty() && !state.overrideEmbeddedChapters) {
                                    showOverrideConfirmDialog = true
                                } else {
                                    onConvertBookmarksToChapters()
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        BasicText(
                            "⚡ Convert Bookmarks to Chapters (${state.bookmarks.size})",
                            style = TextStyle(color = colors.playerAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
            if (state.bookmarks.isEmpty()) {
                item { EmptyPanelMessage("No bookmarks yet") }
            } else {
                items(state.bookmarks, key = { it.id }) { bookmark ->
                    val isLooping = state.loopingBookmarkId == bookmark.id
                    PanelCard(
                        title = bookmark.note.ifBlank { "Bookmark" },
                        timeMs = bookmark.positionMs,
                        durationText = "",
                        videoPath = videoPath,
                        active = false,
                        progressFractionProvider = null,
                        onClick = {
                            if (state.loopingBookmarkId != null && state.loopingBookmarkId != bookmark.id) {
                                state.loopingBookmarkId = null
                            }
                            state.positionMs = bookmark.positionMs
                            `is`.xyz.mpv.MPVLib.command(arrayOf("seek", (bookmark.positionMs / 1000.0).toString(), "absolute+exact"))
                            state.showToast("Bookmark: ${bookmark.note.ifBlank { "Bookmark" }}")
                        },
                        isLooping = isLooping,
                        onToggleLoop = { state.toggleLoopBookmark(bookmark.id) },
                        onEditBookmark = { bookmarkToEdit = bookmark },
                        onDeleteBookmark = { bookmarkToDelete = bookmark },
                        editLabel = "Edit bookmark",
                        deleteLabel = "Delete bookmark",
                        loopLabel = if (isLooping) "Stop looping" else "Loop bookmark",
                        bookmarkId = bookmark.id
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyPanelMessage(text: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        BasicText(text, style = TextStyle(color = Color.Gray, fontSize = 14.sp))
    }
}

/**
 * YouTube-style chapter/bookmark card:
 * - Rounded card container with subtle/accent border
 * - 16:9 thumbnail on the left with mini chapter progress bar when active
 * - Right column:
 *   - Top: Play circle indicator + Timestamp
 *   - Middle: Bold title
 *   - Bottom: Chapter duration subtitle
 * - Bookmark card: 3-dots button on the right with anchored popup menu ("Edit bookmark", "Delete bookmark")
 */
@Composable
private fun PanelCard(
    title: String,
    timeMs: Long,
    durationText: String,
    videoPath: String?,
    active: Boolean,
    progressFractionProvider: (() -> Float)? = null,
    onClick: () -> Unit,
    isLooping: Boolean = false,
    onToggleLoop: (() -> Unit)? = null,
    onEditBookmark: (() -> Unit)? = null,
    onDeleteBookmark: (() -> Unit)? = null,
    editLabel: String = "Edit bookmark",
    deleteLabel: String = "Delete bookmark",
    loopLabel: String = if (isLooping) "Stop looping" else "Loop chapter",
    bookmarkId: String? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = LocalFreedomColors.current
    val initialThumb = remember(videoPath, timeMs, bookmarkId) {
        FrameThumbnailer.getCachedBitmap(bookmarkId, videoPath, timeMs)
    }
    var thumb by remember(videoPath, timeMs, bookmarkId) { mutableStateOf(initialThumb) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(videoPath, timeMs, bookmarkId) {
        val cached = FrameThumbnailer.getCachedBitmap(bookmarkId, videoPath, timeMs)
        if (cached != null) {
            thumb = cached
            return@LaunchedEffect
        }
        if (thumb == null) {
            val loaded = if (bookmarkId != null) {
                FrameThumbnailer.getBookmarkThumbnail(context, bookmarkId, videoPath, timeMs)
            } else {
                videoPath?.let { FrameThumbnailer.frameAt(it, timeMs, context) }
            }
            if (loaded != null) {
                thumb = loaded
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) Color(0xFF1A1A1A) else Color(0xFF141414))
            .then(
                if (active || isLooping) {
                    Modifier.border(1.5.dp, colors.playerAccent, RoundedCornerShape(16.dp))
                } else {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                }
            )
            .clickable { onClick() }
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail container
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
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    ClapperboardIcon(color = Color(0xFF666666), modifier = Modifier.size(28.dp))
                }

                // Looping badge anchored on the thumbnail (Option 1)
                if (isLooping) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.75f))
                            .border(0.75.dp, colors.playerAccent, RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_m3_loop_one),
                            contentDescription = "Looping",
                            colorFilter = ColorFilter.tint(colors.playerAccent),
                            modifier = Modifier.size(11.dp)
                        )
                        BasicText(
                            "Loop",
                            style = TextStyle(
                                color = colors.playerAccent,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                // Mini progress bar along bottom edge for active chapter (YouTube parity)
                // Rendered strictly in draw phase: zero recompositions and zero layout invalidations on ticker ticks
                if (active && progressFractionProvider != null) {
                    val accentColor = colors.playerAccent
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.5.dp)
                            .align(Alignment.BottomStart)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .drawWithContent {
                                drawContent()
                                val fraction = progressFractionProvider()
                                if (fraction > 0f) {
                                    drawRect(
                                        color = accentColor,
                                        size = androidx.compose.ui.geometry.Size(
                                            width = this.size.width * fraction,
                                            height = this.size.height
                                        )
                                    )
                                }
                            }
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            // Right column: Play icon + Timestamp, Title, Duration
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Top row: Play indicator + Timestamp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (active) {
                        val playTrianglePath = remember { Path() }
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(colors.playerAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(7.dp)) {
                                playTrianglePath.reset()
                                playTrianglePath.moveTo(0f, 0f)
                                playTrianglePath.lineTo(size.width, size.height / 2f)
                                playTrianglePath.lineTo(0f, size.height)
                                playTrianglePath.close()
                                drawPath(playTrianglePath, Color.White)
                            }
                        }
                    }

                    BasicText(
                        formatClockShort(timeMs),
                        style = TextStyle(
                            color = if (active) colors.playerAccent else Color.LightGray,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }

                // Chapter / Bookmark Title
                BasicText(
                    title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                // Subtitle (if present)
                if (durationText.isNotBlank()) {
                    BasicText(
                        durationText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = Color.Gray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal
                        )
                    )
                }
            }

            // 3-dots button with anchored popup menu for actions (loop, edit, delete)
            if (onToggleLoop != null || onEditBookmark != null || onDeleteBookmark != null) {
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { menuExpanded = !menuExpanded }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        ThreeDotsIcon(
                            color = if (isLooping) colors.playerAccent else Color(0xFFAAAAAA),
                            size = 18.dp,
                            onClick = null
                        )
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
                                    .width(170.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF222222))
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                    .padding(vertical = 4.dp)
                            ) {
                                // Loop chapter action
                                if (onToggleLoop != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .touchTarget(minHeight = 44.dp)
                                            .clickable {
                                                menuExpanded = false
                                                onToggleLoop()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(if (isLooping) R.drawable.ic_m3_loop_one else R.drawable.ic_m3_loop),
                                            contentDescription = null,
                                            colorFilter = ColorFilter.tint(if (isLooping) colors.playerAccent else Color.White),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        BasicText(
                                            loopLabel,
                                            style = TextStyle(
                                                color = if (isLooping) colors.playerAccent else Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        )
                                    }
                                }

                                // Edit action
                                if (onEditBookmark != null) {
                                    if (onToggleLoop != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(Color.White.copy(alpha = 0.08f))
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .touchTarget(minHeight = 44.dp)
                                            .clickable {
                                                menuExpanded = false
                                                onEditBookmark.invoke()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        RenameIcon(color = Color.White, thickness = 2.4f)
                                        BasicText(
                                            editLabel,
                                            style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        )
                                    }
                                }

                                // Delete action
                                if (onDeleteBookmark != null) {
                                    if (onToggleLoop != null || onEditBookmark != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(Color.White.copy(alpha = 0.08f))
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .touchTarget(minHeight = 44.dp)
                                            .clickable {
                                                menuExpanded = false
                                                onDeleteBookmark.invoke()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        DeleteIcon(color = FreedomPalette.DangerRed, thickness = 2.2f)
                                        BasicText(
                                            deleteLabel,
                                            style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
}

/**
 * Edit Bookmark Dialog:
 * - Shows live 16:9 thumbnail preview that refreshes on timestamp adjustments
 * - Editable title/note input field
 * - Formatted timestamp with "⏱ Use Current Time" playhead sync shortcut
 * - Stepper adjustment chips: [-10s] [-1s] [+1s] [+10s]
 * - Safe from keyboard overlap via imePadding and vertical scrolling
 */
@Composable
private fun EditBookmarkDialog(
    bookmark: Bookmark,
    state: PlayerState,
    onSave: (Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var currentMs by remember { mutableStateOf(bookmark.positionMs) }
    var noteText by remember { mutableStateOf(bookmark.note) }
    var thumb by remember(state.videoPath, currentMs) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(state.videoPath, currentMs) {
        val liveBmp = if (Math.abs(currentMs - state.positionMs) < 1500L) {
            runCatching { `is`.xyz.mpv.MPVLib.grabThumbnail(384) }.getOrNull()
        } else null
        thumb = liveBmp ?: if (currentMs == bookmark.positionMs) {
            FrameThumbnailer.getBookmarkThumbnail(context, bookmark.id, state.videoPath, currentMs)
        } else {
            state.videoPath?.let { FrameThumbnailer.frameAt(it, currentMs) }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(320.dp)
                    .heightIn(max = maxHeight * 0.90f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BasicText(
                    "Edit Bookmark",
                    style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                )

                // Compact 16:9 Thumbnail Preview (148dp x 84dp centered)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(148.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF222530)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb!!.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            ClapperboardIcon(color = Color(0xFF666666), modifier = Modifier.size(32.dp))
                        }
                    }
                }

                // Bookmark title / note input
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText("Bookmark Name", style = TextStyle(color = Color.Gray, fontSize = 11.sp))
                    BasicTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            onSave(currentMs, noteText.ifBlank { "Bookmark" })
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1F1F1F))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }

                // Timestamp adjustment section
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            "Time: ${formatClockShort(currentMs)}",
                            style = TextStyle(color = Color.LightGray, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        )

                        // "Use Current Time" playhead sync button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable {
                                    currentMs = state.positionMs.coerceIn(0L, state.durationMs.coerceAtLeast(0L))
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            BasicText(
                                "⏱ Use Current Time",
                                style = TextStyle(color = colors.playerAccent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            )
                        }
                    }

                    // Stepper chips row: [-10s] [-1s] [+1s] [+10s]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "-10s" to -10000L,
                            "-1s" to -1000L,
                            "+1s" to 1000L,
                            "+10s" to 10000L
                        ).forEach { (label, deltaMs) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF222222))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                                    .clickable {
                                        currentMs = (currentMs + deltaMs).coerceIn(0L, state.durationMs.coerceAtLeast(0L))
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(label, style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        BasicText("Cancel", style = TextStyle(color = Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }

                    Spacer(Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.playerAccent)
                            .clickable {
                                onSave(currentMs, noteText.ifBlank { "Bookmark" })
                            }
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        BasicText("Save", style = TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

/**
 * Delete Bookmark Confirmation Dialog:
 * Explicit confirmation preventing accidental deletion from accidental taps.
 */
@Composable
private fun DeleteBookmarkConfirmDialog(
    bookmark: Bookmark,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(320.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0D111A).copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BasicText(
                    "Delete Bookmark?",
                    style = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                )

                BasicText(
                    "Are you sure you want to delete bookmark \"${bookmark.note.ifBlank { "Bookmark" }}\" at ${formatClockShort(bookmark.positionMs)}?",
                    style = TextStyle(color = Color(0xFFCCCCCC), fontSize = 13.5.sp, lineHeight = 19.sp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        BasicText("Cancel", style = TextStyle(color = Color.Gray, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold))
                    }

                    Spacer(Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .clip(RoundedCornerShape(8.dp))
                            .background(FreedomPalette.DangerRed)
                            .clickable(onClick = onConfirm)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        BasicText("Delete", style = TextStyle(color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

/**
 * Dedicated "Add Bookmark" view rendered directly inside the side panel.
 * Contains 16:9 thumbnail preview, "Use Current Time" snap button,
 * bookmark note input, [-10s][-1s][time][+1s][+10s] steppers, and Save button.
 */
@Composable
fun AddBookmarkPanel(
    state: PlayerState,
    modifier: Modifier = Modifier,
    onSave: (String, Long) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalFreedomColors.current
    var newBookmarkNote by remember { mutableStateOf("") }
    var currentSeekMs by remember { mutableStateOf(state.positionMs) }
    var thumbBitmap by remember(state.videoPath, currentSeekMs) {
        mutableStateOf<Bitmap?>(null)
    }

    LaunchedEffect(state.videoPath, currentSeekMs) {
        val liveBmp = if (Math.abs(currentSeekMs - state.positionMs) < 1500L) {
            runCatching { `is`.xyz.mpv.MPVLib.grabThumbnail(384) }.getOrNull()
        } else null
        thumbBitmap = liveBmp ?: state.videoPath?.let { FrameThumbnailer.frameAt(it, currentSeekMs) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Thumbnail Header + "Use Current Time"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Captured Frame",
                style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { currentSeekMs = state.positionMs }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                BasicText(
                    "⏱ Use Current Time",
                    style = TextStyle(color = colors.playerAccent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                )
            }
        }

        // 16:9 Thumbnail Preview (Centered, 180dp x 101dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(192.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF222530))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap!!.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    ClapperboardIcon(color = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(28.dp))
                }
            }
        }

        // Bookmark name (optional) input field
        BasicTextField(
            value = newBookmarkNote,
            onValueChange = { newBookmarkNote = it },
            textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
            singleLine = true,
            cursorBrush = SolidColor(colors.playerAccent),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (newBookmarkNote.isEmpty()) {
                        BasicText("Bookmark name (optional)", style = TextStyle(color = Color.White.copy(alpha = 0.35f), fontSize = 13.5.sp))
                    }
                    innerTextField()
                }
            }
        )

        // Steppers row: [-10s] [-1s] [Time] [+1s] [+10s]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("-10s" to -10000L, "-1s" to -1000L).forEach { (lbl, delta) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { currentSeekMs = (currentSeekMs + delta).coerceIn(0L, state.durationMs.coerceAtLeast(0L)) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    BasicText(lbl, style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
            }

            BasicText(
                formatClockShort(currentSeekMs),
                style = TextStyle(color = colors.playerAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            )

            listOf("+1s" to 1000L, "+10s" to 10000L).forEach { (lbl, delta) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { currentSeekMs = (currentSeekMs + delta).coerceIn(0L, state.durationMs.coerceAtLeast(0L)) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    BasicText(lbl, style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Action buttons: Cancel and Save Bookmark
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { onClose() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("Cancel", style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold))
            }

            Box(
                modifier = Modifier
                    .weight(1.5f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.playerAccent)
                    .clickable {
                        onSave(newBookmarkNote.ifBlank { "Bookmark at ${formatClockShort(currentSeekMs)}" }, currentSeekMs)
                    }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("Save Bookmark", style = TextStyle(color = Color.Black, fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

/**
 * Edit Chapter Dialog:
 * Allows renaming a custom chapter and adjusting its start timestamp with stepper chips.
 */
@Composable
private fun EditChapterDialog(
    chapter: CustomChapter,
    state: PlayerState,
    onSave: (Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    var currentMs by remember { mutableStateOf(chapter.timeMs) }
    var titleText by remember { mutableStateOf(chapter.title) }
    var thumb by remember(state.videoPath, currentMs) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(state.videoPath, currentMs) {
        thumb = state.videoPath?.let { FrameThumbnailer.frameAt(it, currentMs) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(320.dp)
                    .heightIn(max = maxHeight * 0.90f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BasicText(
                    "Edit Chapter",
                    style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                )

                // Compact 16:9 Thumbnail Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(148.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF222530)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb!!.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            ClapperboardIcon(color = Color(0xFF666666), modifier = Modifier.size(32.dp))
                        }
                    }
                }

                // Chapter title input
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText("Chapter Title", style = TextStyle(color = Color.Gray, fontSize = 11.sp))
                    BasicTextField(
                        value = titleText,
                        onValueChange = { titleText = it },
                        textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            onSave(currentMs, titleText.ifBlank { "Chapter" })
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1F1F1F))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }

                // Timestamp adjustment section
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            "Time: ${formatClockShort(currentMs)}",
                            style = TextStyle(color = Color.LightGray, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable {
                                    currentMs = state.positionMs.coerceIn(0L, state.durationMs.coerceAtLeast(0L))
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            BasicText(
                                "⏱ Use Current Time",
                                style = TextStyle(color = colors.playerAccent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            )
                        }
                    }

                    // Stepper chips row: [-10s] [-1s] [+1s] [+10s]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "-10s" to -10000L,
                            "-1s" to -1000L,
                            "+1s" to 1000L,
                            "+10s" to 10000L
                        ).forEach { (label, deltaMs) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF222222))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                                    .clickable {
                                        currentMs = (currentMs + deltaMs).coerceIn(0L, state.durationMs.coerceAtLeast(0L))
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(label, style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        BasicText("Cancel", style = TextStyle(color = Color.Gray, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }

                    Spacer(Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.playerAccent)
                            .clickable {
                                onSave(currentMs, titleText.ifBlank { "Chapter" })
                            }
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        BasicText("Save", style = TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

/**
 * Delete Chapter Confirmation Dialog:
 * Explicit confirmation preventing accidental deletion of custom chapters.
 */
@Composable
private fun DeleteChapterConfirmDialog(
    chapter: CustomChapter,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(320.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0D111A).copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BasicText(
                    "Delete Chapter?",
                    style = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                )

                BasicText(
                    "Are you sure you want to delete chapter \"${chapter.title.ifBlank { "Chapter" }}\" at ${formatClockShort(chapter.timeMs)}?",
                    style = TextStyle(color = Color(0xFFCCCCCC), fontSize = 13.5.sp, lineHeight = 19.sp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        BasicText("Cancel", style = TextStyle(color = Color.Gray, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold))
                    }

                    Spacer(Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .clip(RoundedCornerShape(8.dp))
                            .background(FreedomPalette.DangerRed)
                            .clickable(onClick = onConfirm)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        BasicText("Delete", style = TextStyle(color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

/**
 * Dedicated "Add Chapter" view rendered directly inside the side panel / bottom sheet.
 * Contains 16:9 thumbnail preview, "Use Current Time" snap button,
 * chapter title input, [-10s][-1s][time][+1s][+10s] steppers, and Save button.
 */
@Composable
fun AddChapterPanel(
    state: PlayerState,
    modifier: Modifier = Modifier,
    onSave: (String, Long) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalFreedomColors.current
    var newChapterTitle by remember { mutableStateOf("") }
    var currentSeekMs by remember { mutableStateOf(state.positionMs) }
    var thumbBitmap by remember(state.videoPath, currentSeekMs) {
        mutableStateOf<Bitmap?>(null)
    }

    LaunchedEffect(state.videoPath, currentSeekMs) {
        val liveBmp = if (Math.abs(currentSeekMs - state.positionMs) < 1500L) {
            runCatching { `is`.xyz.mpv.MPVLib.grabThumbnail(384) }.getOrNull()
        } else null
        thumbBitmap = liveBmp ?: state.videoPath?.let { FrameThumbnailer.frameAt(it, currentSeekMs) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Thumbnail Header + "Use Current Time"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Captured Frame",
                style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { currentSeekMs = state.positionMs }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                BasicText(
                    "⏱ Use Current Time",
                    style = TextStyle(color = colors.playerAccent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                )
            }
        }

        // 16:9 Thumbnail Preview (Centered, 192dp x 108dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(192.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF222530))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap!!.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    ClapperboardIcon(color = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(28.dp))
                }
            }
        }

        // Chapter title input field
        BasicTextField(
            value = newChapterTitle,
            onValueChange = { newChapterTitle = it },
            textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
            singleLine = true,
            cursorBrush = SolidColor(colors.playerAccent),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (newChapterTitle.isEmpty()) {
                        BasicText("Chapter title (optional)", style = TextStyle(color = Color.White.copy(alpha = 0.35f), fontSize = 13.5.sp))
                    }
                    innerTextField()
                }
            }
        )

        // Steppers row: [-10s] [-1s] [Time] [+1s] [+10s]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("-10s" to -10000L, "-1s" to -1000L).forEach { (lbl, delta) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { currentSeekMs = (currentSeekMs + delta).coerceIn(0L, state.durationMs.coerceAtLeast(0L)) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    BasicText(lbl, style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
            }

            BasicText(
                formatClockShort(currentSeekMs),
                style = TextStyle(color = colors.playerAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            )

            listOf("+1s" to 1000L, "+10s" to 10000L).forEach { (lbl, delta) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { currentSeekMs = (currentSeekMs + delta).coerceIn(0L, state.durationMs.coerceAtLeast(0L)) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    BasicText(lbl, style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Action buttons: Cancel and Save Chapter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { onClose() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("Cancel", style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold))
            }

            Box(
                modifier = Modifier
                    .weight(1.5f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.playerAccent)
                    .clickable {
                        onSave(newChapterTitle.ifBlank { "Chapter at ${formatClockShort(currentSeekMs)}" }, currentSeekMs)
                    }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("Save Chapter", style = TextStyle(color = Color.Black, fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

/**
 * Override Embedded Chapters Confirmation Dialog
 */
@Composable
fun OverrideEmbeddedChaptersAlert(
    embeddedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(320.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0D111A).copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BasicText(
                    "Override Video Chapters?",
                    style = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                )

                BasicText(
                    "This video already has $embeddedCount embedded chapters. Would you like to override them with your custom chapters? (You can restore original chapters at any time from the menu).",
                    style = TextStyle(color = Color(0xFFCCCCCC), fontSize = 13.5.sp, lineHeight = 19.sp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        BasicText("Cancel", style = TextStyle(color = Color.Gray, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold))
                    }

                    Spacer(Modifier.width(8.dp))

                    val colors = LocalFreedomColors.current
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.playerAccent)
                            .clickable(onClick = onConfirm)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        BasicText("Override", style = TextStyle(color = Color.Black, fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}


