package com.freedom.player.feature.player

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.network.fcast.FCastController
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.components.MorpheSwitch
import com.freedom.player.core.ui.components.ThreeDotsIcon
import com.freedom.player.core.ui.components.YouTubeAddToPlaylistDialog
import com.freedom.player.core.ui.components.YouTubeDownloadQualityDialog
import com.freedom.player.core.ui.components.YouTubeLinkActions
import com.freedom.player.core.ui.components.touchTarget
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Authentic YouTube Portrait Mode Lower Content Feed & Docked Sheets.
 * Docked strictly below the video window (Zero Video Overlap).
 */
@Composable
fun YouTubePortraitBottomContent(
    state: PlayerState,
    maxHeight: Dp,
    standard16x9Height: Dp,
    onAddBookmark: (String, Long) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onUpdateBookmark: (String, Long, String) -> Unit,
    onAddChapter: (String, Long) -> Unit,
    onDeleteChapter: (String) -> Unit,
    onUpdateChapter: (String, Long, String) -> Unit,
    onClearCustomChapters: () -> Unit,
    onRestoreOriginalChapters: () -> Unit,
    onConvertBookmarksToChapters: () -> Unit,
    onExportChapters: () -> Unit,
    latchedBars: PaddingValues,
    onBrowseFolder: (() -> Unit)? = null,
    appSettings: AppSettings? = null,
    onUpdateSettings: ((AppSettings) -> Unit)? = null,
    onOpenSettings: ((openStudio: Boolean) -> Unit)? = null,
    fcastController: FCastController? = null,
    onDisconnectCast: (() -> Unit)? = null,
    onSelectFolderVideo: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current

    // Intercept back button when sub-sheets or menus are open
    BackHandler(enabled = state.threeDotMenuOpen || state.isYouTubeSettingsOpen || state.isYouTubeChaptersSheetOpen || state.isMetadataExpanded) {
        if (state.threeDotMenuOpen || state.isYouTubeSettingsOpen) {
            state.dismissDockedSettings()
        } else if (state.isYouTubeChaptersSheetOpen) {
            state.isYouTubeChaptersSheetOpen = false
        } else if (state.isMetadataExpanded) {
            state.isMetadataExpanded = false
        }
    }

    val animScale = appSettings?.animationScale ?: 1.0f
    val sheetEnterDuration = (280 * animScale).toInt().coerceAtLeast(0)
    val sheetExitDuration = (250 * animScale).toInt().coerceAtLeast(0)
    val sheetFadeDuration = (200 * animScale).toInt().coerceAtLeast(0)

    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val containerWidthDp = standard16x9Height.value * (16f / 9f)
    val (minH, maxH) = resolvePortraitVideoHeightsDp(
        containerWidthDp = containerWidthDp,
        containerHeightDp = maxHeight.value,
        videoAspectRatio = state.videoAspectRatio
    )
    val midH = (minH + maxH) / 2f
    val scrollState = rememberScrollState()
    var flingAnimJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(scrollState.value) {
        state.portraitFeedScrollOffset = scrollState.value
    }

    DisposableEffect(Unit) {
        state.portraitFeedScrollOffset = scrollState.value
        onDispose {
            state.portraitFeedScrollOffset = 0
        }
    }

    val nestedScrollConnection = remember(minH, maxH, midH) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                state.portraitFeedScrollOffset = scrollState.value
                flingAnimJob?.cancel()
                flingAnimJob = null
                val deltaDp = available.y / density.density
                val (nextHeight, consumeDp) = applyPortraitFeedPreScrollShrink(
                    currentHeightDp = state.portraitVideoHeightDp,
                    min16x9Dp = minH,
                    naturalTallDp = maxH,
                    deltaDp = deltaDp
                )
                if (consumeDp != 0f) {
                    state.portraitVideoHeightDp = nextHeight
                    return Offset(0f, consumeDp * density.density)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // When dragging DOWN (available.y > 0) and feed list is at top (scrollState.value == 0):
                // If video is shrunk, expand back toward natural tall height first.
                // Once already at full tall height (null / maxH), return Offset.Zero so the parent
                // YouTubePortraitMotionHost drags directly into State 1 without shrinking to 16:9 first!
                val unconsumedDp = available.y / density.density
                val (nextHeight, consumedDp) = applyPortraitFeedPostScrollExpand(
                    currentHeightDp = state.portraitVideoHeightDp,
                    min16x9Dp = minH,
                    naturalTallDp = maxH,
                    unconsumedDp = unconsumedDp
                )
                if (consumedDp > 0f) {
                    state.portraitVideoHeightDp = nextHeight
                    return Offset(0f, consumedDp * density.density)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val curH = (state.portraitVideoHeightDp ?: maxH).coerceIn(minH, maxH)
                // Only settle height spring when released strictly mid-resize between 16:9 and tall
                if (curH > minH + 1f && curH < maxH - 1f) {
                    val targetH = when {
                        available.y < -600f -> minH
                        available.y > 600f -> maxH
                        curH < midH -> minH
                        else -> maxH
                    }
                    flingAnimJob = coroutineScope.launch {
                        val anim = Animatable(curH)
                        anim.animateTo(
                            targetValue = targetH,
                            initialVelocity = available.y / density.density,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) {
                            state.portraitVideoHeightDp = when {
                                value >= maxH - 1f -> null
                                value <= minH + 1f -> minH
                                else -> value
                            }
                        }
                        state.portraitVideoHeightDp = if (targetH >= maxH - 1f) null else minH
                    }
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val curH = (state.portraitVideoHeightDp ?: maxH).coerceIn(minH, maxH)
                if (curH > minH + 1f && curH < maxH - 1f) {
                    val targetH = if (curH >= midH) maxH else minH
                    flingAnimJob = coroutineScope.launch {
                        val anim = Animatable(curH)
                        anim.animateTo(
                            targetValue = targetH,
                            initialVelocity = available.y / density.density,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) {
                            state.portraitVideoHeightDp = when {
                                value >= maxH - 1f -> null
                                value <= minH + 1f -> minH
                                else -> value
                            }
                        }
                        state.portraitVideoHeightDp = if (targetH >= maxH - 1f) null else minH
                    }
                }
                return Velocity.Zero
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
            .padding(bottom = latchedBars.calculateBottomPadding())
    ) {
        // Main content container hosting either the scrollable feed or docked sheets
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // Main Scrollable Feed with Rubber Band Nested Scrolling (0dp line, 0dp gap below video)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(nestedScrollConnection)
                    .verticalScroll(scrollState)
            ) {
                // Section 1: Video Title & Metadata with inline ...more expansion
                YouTubeTitleAndMetadataSection(state = state)

                // Section 2: Folder & Source Card (Authentic YouTube Channel Row equivalent)
                YouTubeFolderSourceCard(state = state, onBrowseFolder = onBrowseFolder)

                // Section 3: Horizontal Action Pill Carousel
                YouTubeActionCarousel(
                    state = state,
                    context = context,
                    onOpenBookmarks = {
                        state.activePanelTab = "bookmarks"
                        state.isYouTubeChaptersSheetOpen = true
                    },
                    onAddBookmarkClick = {
                        state.activePanelTab = "add_bookmark"
                        state.isYouTubeChaptersSheetOpen = true
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Section 4: "Up Next" Folder Video Feed (Full-width 16:9 cards)
                YouTubeUpNextVideoFeed(
                    state = state,
                    onSelectFolderVideo = onSelectFolderVideo
                )

                Spacer(modifier = Modifier.height(32.dp))
            }

            // Docked Sheet 1: State 1 Authentic Settings Menu (Zero Video Overlap, Solid Dark)
            androidx.compose.animation.AnimatedVisibility(
                visible = state.threeDotMenuOpen || state.isYouTubeSettingsOpen,
                enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(sheetEnterDuration, easing = FastOutSlowInEasing)) + fadeIn(animationSpec = tween(sheetFadeDuration)),
                exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(sheetExitDuration, easing = FastOutSlowInEasing)) + fadeOut(animationSpec = tween(sheetFadeDuration))
            ) {
                if (appSettings != null && onUpdateSettings != null) {
                    YouTubeDockedSettingsSheet(
                        state = state,
                        appSettings = appSettings,
                        onUpdateSettings = onUpdateSettings,
                        onOpenSettings = { openStudio -> onOpenSettings?.invoke(openStudio) },
                        fcastController = fcastController,
                        onDisconnectCast = onDisconnectCast,
                        onAddBookmark = onAddBookmark,
                        onDeleteBookmark = onDeleteBookmark,
                        onUpdateBookmark = onUpdateBookmark,
                        onDismiss = {
                            state.dismissDockedSettings()
                        }
                    )
                }
            }

            // Docked Sheet 2: Chapters & Bookmarks Bottom Sheet (Zero Video Overlap)
            androidx.compose.animation.AnimatedVisibility(
                visible = state.isYouTubeChaptersSheetOpen,
                enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(sheetEnterDuration, easing = FastOutSlowInEasing)) + fadeIn(animationSpec = tween(sheetFadeDuration)),
                exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(sheetExitDuration, easing = FastOutSlowInEasing)) + fadeOut(animationSpec = tween(sheetFadeDuration))
            ) {
                YouTubeDockedChaptersSheet(
                    state = state,
                    onClose = { state.isYouTubeChaptersSheetOpen = false },
                    onAddBookmark = onAddBookmark,
                    onDeleteBookmark = onDeleteBookmark,
                    onUpdateBookmark = onUpdateBookmark,
                    onAddChapter = onAddChapter,
                    onDeleteChapter = onDeleteChapter,
                    onUpdateChapter = onUpdateChapter,
                    onClearCustomChapters = onClearCustomChapters,
                    onRestoreOriginalChapters = onRestoreOriginalChapters,
                    onConvertBookmarksToChapters = onConvertBookmarksToChapters,
                    onExportChapters = onExportChapters
                )
            }
        }
    }
}

/**
 * Section 1: Video Title (max 2 lines bold white) and Metadata line with expandable tech specs.
 */
@Composable
private fun YouTubeTitleAndMetadataSection(state: PlayerState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp)
    ) {
        // Video Title (YouTube typography: 18sp SemiBold, 24sp lineHeight)
        BasicText(
            text = state.videoTitle,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 24.sp
            )
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Metadata line: File size • Resolution • Duration • ...more
        val videoFile = state.videoPath?.let { File(it) }
        val sizeFormatted = videoFile?.let { formatFileSize(it.length()) } ?: ""
        val durationFormatted = formatClockYouTube(state.durationMs)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            val metaSegments = listOfNotNull(
                if (sizeFormatted.isNotBlank()) sizeFormatted else null,
                state.videoAspectRatio?.let { if (it >= 1.7f) "16:9" else "4:3" },
                durationFormatted
            )
            BasicText(
                text = metaSegments.joinToString(" • "),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = Color.White.copy(alpha = 0.65f), fontSize = 12.5.sp, fontWeight = FontWeight.Normal),
                modifier = Modifier.weight(1f, fill = false)
            )

            Spacer(modifier = Modifier.width(6.dp))

            BasicText(
                text = if (state.isMetadataExpanded) "...less" else "...more",
                style = TextStyle(color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { state.isMetadataExpanded = !state.isMetadataExpanded }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        // Inline Tech Specs Expansion Card (YouTube-style description box)
        AnimatedVisibility(
            visible = state.isMetadataExpanded,
            enter = expandVertically(tween(250)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(250)) + fadeOut(tween(200))
        ) {
            val info = remember(state.videoPath, state.durationMs, state.videoAspectRatio) { state.getMediaInfo() }
            val clipboardManager = LocalClipboardManager.current

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .background(Color(0xFF1E1E1E), RoundedCornerShape(12.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        text = "Technical Specifications",
                        style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                    BasicText(
                        text = "Show less",
                        style = TextStyle(color = Color(0xFF3EA6FF), fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier
                            .clickable { state.isMetadataExpanded = false }
                            .padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2-Column Specs Grid
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        TechSpecItem(label = "RESOLUTION", value = info.resolution.ifBlank { "N/A" })
                        Spacer(modifier = Modifier.height(8.dp))
                        TechSpecItem(label = "DYNAMIC RANGE", value = info.hdrType)
                        Spacer(modifier = Modifier.height(8.dp))
                        TechSpecItem(label = "VIDEO CODEC", value = info.videoCodec.ifBlank { "N/A" })
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        TechSpecItem(label = "FRAME RATE", value = info.fps.ifBlank { "N/A" })
                        Spacer(modifier = Modifier.height(8.dp))
                        TechSpecItem(label = "BITRATE", value = info.videoBitrate.ifBlank { "N/A" })
                        Spacer(modifier = Modifier.height(8.dp))
                        TechSpecItem(label = "AUDIO CODEC", value = info.audioCodec.ifBlank { "N/A" })
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // File Path box with Middle Truncation and Copy Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF141414), RoundedCornerShape(8.dp))
                        .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BasicText(
                        text = info.filePath.ifBlank { state.videoPath ?: "N/A" },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(color = Color.White.copy(alpha = 0.75f), fontSize = 11.5.sp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF2A2A2A))
                            .clickable {
                                val p = info.filePath.ifBlank { state.videoPath ?: "" }
                                if (p.isNotBlank()) {
                                    clipboardManager.setText(AnnotatedString(p))
                                    state.showToast("Path copied to clipboard")
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Copy",
                            style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TechSpecItem(label: String, value: String) {
    Column {
        BasicText(
            text = label,
            style = TextStyle(color = Color.White.copy(alpha = 0.45f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(2.dp))
        BasicText(
            text = value,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        )
    }
}

/**
 * Section 2: Folder & Source Card (Authentic Channel Row Equivalent).
 */
@Composable
private fun YouTubeFolderSourceCard(state: PlayerState, onBrowseFolder: (() -> Unit)? = null) {
    val folderName = remember(state.videoPath) {
        state.videoPath?.let { path ->
            val parent = File(path).parentFile
            val pName = parent?.name ?: ""
            if (pName == "0" || (path.startsWith("/storage/emulated/0") && parent?.absolutePath == "/storage/emulated/0")) {
                "Internal Storage"
            } else if (pName.isBlank()) {
                "Local Media"
            } else {
                pName
            }
        } ?: "Local Media"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            // Folder Avatar circle (36dp)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Color(0xFF272727), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_sharp_chapters),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                BasicText(
                    text = folderName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                )
                BasicText(
                    text = "Folder Playlist",
                    style = TextStyle(color = Color.White.copy(alpha = 0.60f), fontSize = 12.sp, fontWeight = FontWeight.Normal)
                )
            }
        }

        // [ Browse ] pill button on right
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF272727))
                .clickable { onBrowseFolder?.invoke() }
                .padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "Browse",
                style = TextStyle(color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

/**
 * Section 3: Horizontal Action Pill Carousel.
 * - Segmented pill: [ 🔖 Bookmarks (N) | ➕ Add ]
 * - Flat pills: Subtitles, Audio, Speed, Repeat, Details, Share, Delete
 */
@Composable
private fun YouTubeActionCarousel(
    state: PlayerState,
    context: Context,
    onOpenBookmarks: () -> Unit,
    onAddBookmarkClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Segmented Bookmark Pill: [ 🔖 Bookmarks (N) | ➕ Add ] (mimicking YouTube [ 👍 | 👎 ])
        Row(
            modifier = Modifier
                .height(36.dp)
                .background(Color(0xFF272727), RoundedCornerShape(18.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Half: View Bookmarks
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                    .clickable { onOpenBookmarks() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_sharp_bookmark),
                    contentDescription = "Bookmarks",
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(16.dp)
                )
                BasicText(
                    text = "${state.bookmarks.size}",
                    style = TextStyle(color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                )
            }

            // Subtle vertical divider between segments
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(Color.White.copy(alpha = 0.15f))
            )

            // Right Half: Add Bookmark
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp))
                    .clickable { onAddBookmarkClick() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "+ Add",
                    style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                )
            }
        }

        // Subtitles Pill
        ActionPill(
            iconRes = R.drawable.yt_ic_closed_caption,
            label = if (state.subtitlesEnabled) "Subtitles: On" else "Subtitles: Off",
            onClick = {
                state.subtitlesEnabled = !state.subtitlesEnabled
                MPVLib.command(arrayOf("cycle", "sub"))
                state.showToast(if (state.subtitlesEnabled) "Subtitles On" else "Subtitles Off")
            }
        )

        // Audio Track Pill
        ActionPill(
            iconRes = R.drawable.ic_sharp_audio_track,
            label = "Audio",
            onClick = {
                MPVLib.command(arrayOf("cycle", "audio"))
                state.showToast("Cycled Audio Track")
            }
        )

        // Playback Speed Pill
        ActionPill(
            iconRes = R.drawable.ic_sharp_overflow,
            label = "${state.playbackSpeed}x",
            onClick = { state.cycleSpeed() }
        )

        // Background Play Pill (Adjacent to Speed & Loop)
        ActionPill(
            iconRes = R.drawable.ic_sharp_background_play,
            label = if (state.backgroundPlay) "Bg Play: On" else "Bg Play: Off",
            isActive = state.backgroundPlay,
            onClick = { state.toggleBackgroundPlay() }
        )

        // Repeat / Loop Pill
        ActionPill(
            iconRes = R.drawable.ic_sharp_loop,
            label = state.loopState.name,
            onClick = { state.cycleLoop() }
        )

        // Details / Specs Pill
        ActionPill(
            iconRes = R.drawable.ic_sharp_chapters,
            label = "Specs",
            onClick = { state.isMetadataExpanded = !state.isMetadataExpanded }
        )

        // Share Pill
        val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(state.videoPath)
        val libraryStore = remember { com.freedom.player.core.data.MediaLibraryStore(context) }
        val coroutineScope = rememberCoroutineScope()
        var isYtFav by remember(ytSession?.resolved?.canonicalUrl) { mutableStateOf(false) }
        var showYtPlaylistDialog by remember { mutableStateOf(false) }
        var showYtDownloadDialog by remember { mutableStateOf(false) }

        LaunchedEffect(ytSession?.resolved?.canonicalUrl) {
            val canonical = ytSession?.resolved?.canonicalUrl
            if (canonical != null) {
                isYtFav = libraryStore.getFavoriteFiles().contains(canonical)
            }
        }

        if (ytSession != null) {
            // Favorite Pill
            ActionPill(
                iconRes = if (isYtFav) R.drawable.ic_m3_star else R.drawable.ic_m3_star_outline,
                label = if (isYtFav) "Favorited" else "Favorite",
                isActive = isYtFav,
                onClick = {
                    coroutineScope.launch {
                        val nowFav = YouTubeLinkActions.toggleFavoriteWithTitle(
                            store = libraryStore,
                            canonicalUrl = ytSession.resolved.canonicalUrl,
                            title = ytSession.resolved.title,
                            durationMs = ytSession.resolved.durationMs
                        )
                        isYtFav = nowFav
                        state.showToast(if (nowFav) "Added to Favorites ★" else "Removed from Favorites")
                    }
                }
            )

            // Add to Playlist Pill
            ActionPill(
                iconRes = R.drawable.ic_m3_add,
                label = "Playlist",
                onClick = { showYtPlaylistDialog = true }
            )

            // Copy Link Pill
            ActionPill(
                iconRes = R.drawable.ic_m3_content_copy,
                label = "Copy Link",
                onClick = {
                    YouTubeLinkActions.copyLink(context, ytSession.resolved.canonicalUrl)
                }
            )

            // Download Pill
            ActionPill(
                iconRes = R.drawable.ic_m3_download,
                label = "Download",
                onClick = { showYtDownloadDialog = true }
            )
        }

        ActionPill(
            iconRes = R.drawable.ic_sharp_share,
            label = "Share",
            onClick = {
                if (ytSession != null) {
                    YouTubeLinkActions.shareLink(context, ytSession.resolved.title, ytSession.resolved.canonicalUrl)
                    return@ActionPill
                }
                state.videoPath?.let { path ->
                    try {
                        val file = File(path)
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "video/*"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Video"))
                    } catch (e: Exception) {
                        state.showToast("Cannot share file")
                    }
                }
            }
        )

        if (showYtPlaylistDialog && ytSession != null) {
            YouTubeAddToPlaylistDialog(
                libraryStore = libraryStore,
                videoTitle = ytSession.resolved.title,
                canonicalUrl = ytSession.resolved.canonicalUrl,
                durationMs = ytSession.resolved.durationMs,
                onDismiss = { showYtPlaylistDialog = false }
            )
        }

        if (showYtDownloadDialog && ytSession != null) {
            YouTubeDownloadQualityDialog(
                resolved = ytSession.resolved,
                onDismiss = { showYtDownloadDialog = false }
            )
        }
    }
}

@Composable
private fun ActionPill(
    iconRes: Int,
    label: String,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isActive) colors.accent.copy(alpha = 0.25f) else Color(0xFF272727))
            .then(
                if (isActive) Modifier.border(1.dp, colors.accent.copy(alpha = 0.60f), RoundedCornerShape(18.dp))
                else Modifier
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = label,
            colorFilter = ColorFilter.tint(if (isActive) colors.accent else Color.White),
            modifier = Modifier.size(16.dp)
        )
        BasicText(
            text = label,
            style = TextStyle(
                color = if (isActive) colors.accent else Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

/**
 * Section 4: Key Moments (Chapters) Horizontal Carousel.
 */
@Composable
private fun YouTubeKeyMomentsCarousel(
    state: PlayerState,
    onOpenChaptersSheet: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(Color(0xFF1E1E1E), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        // Header: Chapters • N ›
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenChaptersSheet() },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                BasicText(
                    text = "Chapters",
                    style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                )
                BasicText(
                    text = "• ${state.chapters.size}",
                    style = TextStyle(color = Color.White.copy(alpha = 0.60f), fontSize = 13.sp, fontWeight = FontWeight.Normal)
                )
            }
            Image(
                painter = painterResource(R.drawable.yt_ic_chevron_right),
                contentDescription = "Open Chapters",
                colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.70f)),
                modifier = Modifier.size(14.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (state.chapters.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.chapters, key = { it.timeMs }) { chapter ->
                    val isActive = chapter.title == state.currentChapterTitle
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val initialThumb = remember(state.videoPath, chapter.timeMs) {
                        FrameThumbnailer.getCachedBitmap(null, state.videoPath, chapter.timeMs)
                    }
                    val thumbBitmap by produceState<Bitmap?>(initialValue = initialThumb, key1 = state.videoPath, key2 = chapter.timeMs) {
                        val cached = FrameThumbnailer.getCachedBitmap(null, state.videoPath, chapter.timeMs)
                        if (cached != null) {
                            value = cached
                            return@produceState
                        }
                        if (value == null) {
                            value = state.videoPath?.let { FrameThumbnailer.frameAt(it, chapter.timeMs, context) }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .width(120.dp)
                            .clickable {
                                state.positionMs = chapter.timeMs
                                MPVLib.command(arrayOf("seek", (chapter.timeMs / 1000.0).toString(), "absolute+exact"))
                            }
                    ) {
                        // 16:9 Thumbnail container
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black)
                                .border(
                                    width = if (isActive) 2.dp else 0.dp,
                                    color = if (isActive) Color(0xFFFF0000) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                        ) {
                            if (thumbBitmap != null) {
                                Image(
                                    bitmap = thumbBitmap!!.asImageBitmap(),
                                    contentDescription = chapter.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFF2B2B2B)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.yt_ic_play),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.35f)),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Timestamp badge on bottom right
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .background(Color.Black.copy(alpha = 0.80f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                BasicText(
                                    text = formatClockYouTube(chapter.timeMs),
                                    style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        BasicText(
                            text = chapter.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                color = if (isActive) Color(0xFFFF0000) else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
        } else {
            BasicText(
                text = "No embedded chapters found in this video.",
                style = TextStyle(color = Color.White.copy(alpha = 0.50f), fontSize = 12.sp)
            )
        }
    }
}

/**
 * Section 5: "Up Next" / Folder Video Feed.
 * Full-width 16:9 cards matching YouTube feed styling:
 * Edge-to-edge flush thumbnail (0dp side padding, 0dp corner radius),
 * with 12dp side padding on the metadata info row below.
 * Uses MediaPlaybackService.playlistBridge for 100% unified folder ordering and
 * FrameThumbnailer.thumbnailFor for instant cache reuse from ThumbnailEngine.
 */
private val relatedYtThumbCache: android.util.LruCache<String, Bitmap> by lazy {
    object : android.util.LruCache<String, Bitmap>(12 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }
}

@Composable
private fun rememberRelatedYouTubeThumbnail(url: String?): Bitmap? {
    val isPrivacyMode by com.freedom.player.core.network.NetworkPrivacyGate.isPrivacyMode.collectAsState()
    var bitmap by remember(url) { mutableStateOf(url?.let { relatedYtThumbCache.get(it) }) }
    LaunchedEffect(url, isPrivacyMode) {
        if (url.isNullOrBlank() || isPrivacyMode) {
            bitmap = null
            return@LaunchedEffect
        }
        relatedYtThumbCache.get(url)?.let {
            bitmap = it
            return@LaunchedEffect
        }
        val bytes = com.freedom.player.core.network.youtube.YouTubeExtractorService.fetchThumbnailBytes(url)
        val decoded = if (bytes != null) {
            withContext(Dispatchers.Default) {
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        } else null
        if (decoded != null) {
            relatedYtThumbCache.put(url, decoded)
            bitmap = decoded
        }
    }
    return bitmap
}

@Composable
private fun YouTubeUpNextVideoFeed(
    state: PlayerState,
    onSelectFolderVideo: (String) -> Unit
) {
    val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(state.videoPath)
    if (ytSession != null) {
        val related = ytSession.resolved.relatedVideos
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BasicText(
                text = "Related Videos",
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            )
            if (related.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .background(Color(0xFF1E1E1E), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicText(
                        text = "No related videos available",
                        style = TextStyle(color = Color.White.copy(alpha = 0.70f), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    )
                }
            } else {
                for (item in related) {
                    val thumbBitmap = rememberRelatedYouTubeThumbnail(item.thumbnailUrl)
                    val isResolving = state.resolvingRelatedVideoId == item.videoId
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = state.resolvingRelatedVideoId == null) {
                                state.onSelectYouTubeRelatedVideo?.invoke(item)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(Color(0xFF141414))
                        ) {
                            if (thumbBitmap != null) {
                                Image(
                                    bitmap = thumbBitmap.asImageBitmap(),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.yt_ic_play),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.25f)),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            if (isResolving) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                        .background(Color(0xFFFF0000), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    BasicText(
                                        text = "Loading...",
                                        style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                BasicText(
                                    text = if (item.isLive) "LIVE" else FrameThumbnailer.formatDurationBadge(item.durationMs),
                                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 18.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(0xFF272727), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.yt_ic_play),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(Color.White),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = item.title,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 18.sp
                                    )
                                )
                                if (item.uploaderName.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    BasicText(
                                        text = item.uploaderName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(color = Color.White.copy(alpha = 0.60f), fontSize = 12.sp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val playlistBridge = remember { MediaPlaybackService.playlistBridge }
    val folderVideos by produceState<List<MediaPlaylistItem>>(initialValue = emptyList(), key1 = state.videoPath) {
        val currentPath = state.videoPath ?: return@produceState
        val items = withContext(Dispatchers.IO) {
            val bridged = playlistBridge?.getFolderVideos(currentPath)
            if (!bridged.isNullOrEmpty()) {
                bridged
            } else {
                val dir = File(currentPath).parentFile
                dir?.listFiles { f ->
                    val ext = f.extension.lowercase()
                    f.isFile && ext in setOf("mp4", "mkv", "webm", "avi", "mov", "flv", "ts")
                }?.sortedBy { it.name }?.map { f ->
                    MediaPlaylistItem(
                        title = f.nameWithoutExtension,
                        path = f.absolutePath,
                        durationMs = 0L,
                        sizeBytes = f.length(),
                        mediaId = 0L,
                        dateModifiedMs = f.lastModified()
                    )
                } ?: emptyList()
            }
        }
        value = items
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BasicText(
            text = "Up Next in Folder",
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        )

        if (folderVideos.size <= 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(Color(0xFF1E1E1E), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color(0xFFFF0000), CircleShape)
                )
                BasicText(
                    text = "End of folder (1 video)",
                    style = TextStyle(color = Color.White.copy(alpha = 0.70f), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                )
            }
        } else {
            for (item in folderVideos) {
                val isCurrent = item.path == state.videoPath
                val thumbBitmap by produceState<Bitmap?>(initialValue = null, key1 = item.path) {
                    value = FrameThumbnailer.thumbnailFor(context, item.mediaId, item.dateModifiedMs, item.path)
                }
                val durationMs by produceState<Long>(initialValue = item.durationMs, key1 = item.path) {
                    value = if (isCurrent && state.durationMs > 0) state.durationMs
                            else if (item.durationMs > 0) item.durationMs
                            else FrameThumbnailer.durationOf(item.path)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!isCurrent) {
                                onSelectFolderVideo(item.path)
                            }
                        }
                ) {
                    // 16:9 Full Width Thumbnail - 100% Edge-to-Edge Flush (0dp side padding, 0dp corner radius)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color(0xFF141414))
                    ) {
                        if (thumbBitmap != null) {
                            Image(
                                bitmap = thumbBitmap!!.asImageBitmap(),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.yt_ic_play),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.25f)),
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        // Duration badge on bottom-right (MM:SS or H:MM:SS)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            BasicText(
                                text = FrameThumbnailer.formatDurationBadge(durationMs),
                                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        // Authentic [▶ NOW PLAYING] pill on top-left if active
                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                                    .background(Color(0xFFFF0000), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                BasicText(
                                    text = "▶ NOW PLAYING",
                                    style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    // Card Info Row below thumbnail - 12dp side padding matching YouTube
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 18.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Folder Avatar Circle (36dp)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(0xFF272727), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_sharp_chapters),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(Color.White),
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = item.title,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        color = if (isCurrent) Color(0xFFFF0000) else Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 18.sp
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                BasicText(
                                    text = "${File(item.path).parentFile?.name ?: "Folder"} • ${formatFileSize(item.sizeBytes)}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(color = Color.White.copy(alpha = 0.60f), fontSize = 12.sp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .touchTarget()
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { state.showToast(item.title) },
                            contentAlignment = Alignment.Center
                        ) {
                            ThreeDotsIcon(color = Color.White, size = 18.dp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Docked Chapters & Bookmarks Bottom Sheet (Zero Video Overlap).
 */
@Composable
private fun YouTubeDockedChaptersSheet(
    state: PlayerState,
    onClose: () -> Unit,
    onAddBookmark: (String, Long) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onUpdateBookmark: (String, Long, String) -> Unit,
    onAddChapter: (String, Long) -> Unit,
    onDeleteChapter: (String) -> Unit,
    onUpdateChapter: (String, Long, String) -> Unit,
    onClearCustomChapters: () -> Unit,
    onRestoreOriginalChapters: () -> Unit,
    onConvertBookmarksToChapters: () -> Unit,
    onExportChapters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E1E1E))
    ) {
        if (state.activePanelTab == "add_bookmark") {
            AddBookmarkPanel(
                state = state,
                modifier = Modifier.weight(1f),
                onSave = { note, posMs ->
                    onAddBookmark(note, posMs)
                    state.activePanelTab = "bookmarks"
                },
                onClose = {
                    state.activePanelTab = "bookmarks"
                }
            )
        } else if (state.activePanelTab == "add_chapter") {
            AddChapterPanel(
                state = state,
                modifier = Modifier.weight(1f),
                onSave = { title, posMs ->
                    onAddChapter(title, posMs)
                    state.activePanelTab = "chapters"
                },
                onClose = {
                    state.activePanelTab = "chapters"
                }
            )
        } else {
            // Header with Tabs and Close [ ✕ ]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    BasicText(
                        text = "Chapters (${state.chapters.size})",
                        style = TextStyle(
                            color = if (state.activePanelTab == "chapters") Color.White else Color.White.copy(alpha = 0.50f),
                            fontSize = 15.sp,
                            fontWeight = if (state.activePanelTab == "chapters") FontWeight.Bold else FontWeight.Medium
                        ),
                        modifier = Modifier.clickable { state.activePanelTab = "chapters" }
                    )
                    BasicText(
                        text = "Bookmarks (${state.bookmarks.size})",
                        style = TextStyle(
                            color = if (state.activePanelTab == "bookmarks") Color.White else Color.White.copy(alpha = 0.50f),
                            fontSize = 15.sp,
                            fontWeight = if (state.activePanelTab == "bookmarks") FontWeight.Bold else FontWeight.Medium
                        ),
                        modifier = Modifier.clickable { state.activePanelTab = "bookmarks" }
                    )
                }

                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("✕", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                }
            }

            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.10f)))

            // Content: Original list of chapters / bookmarks
            PanelCardList(
                state = state,
                modifier = Modifier.weight(1f),
                onAddBookmarkClick = { state.activePanelTab = "add_bookmark" },
                onDeleteBookmark = onDeleteBookmark,
                onUpdateBookmark = onUpdateBookmark,
                onAddChapterClick = { state.activePanelTab = "add_chapter" },
                onDeleteChapter = onDeleteChapter,
                onUpdateChapter = onUpdateChapter,
                onConvertBookmarksToChapters = onConvertBookmarksToChapters
            )
        }
    }
}

/**
 * Authentic Solid Dark YouTube Docked Settings Sheet (Zero Video Overlap).
 * Docks flush directly below the video window, spanning down to the navigation bar.
 */
@Composable
private fun YouTubeDockedSettingsSheet(
    state: PlayerState,
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onOpenSettings: (Boolean) -> Unit,
    fcastController: FCastController?,
    onDisconnectCast: (() -> Unit)?,
    onAddBookmark: ((String, Long) -> Unit)?,
    onDeleteBookmark: ((String) -> Unit)?,
    onUpdateBookmark: ((String, Long, String) -> Unit)?,
    onDismiss: () -> Unit
) {
    var pageHistory by remember(state.activeMenuPage) { mutableStateOf(listOf(state.activeMenuPage)) }
    val currentPage = pageHistory.lastOrNull() ?: PlaybackMenuPage.ROOT

    fun navigateTo(page: PlaybackMenuPage) {
        pageHistory = pageHistory + page
    }

    fun navigateBack() {
        if (pageHistory.size > 1) {
            pageHistory = pageHistory.dropLast(1)
        } else if (pageHistory.firstOrNull() != PlaybackMenuPage.ROOT) {
            pageHistory = listOf(PlaybackMenuPage.ROOT)
        } else {
            onDismiss()
        }
    }

    BackHandler(enabled = true) {
        navigateBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1F1F1F))
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                if (currentPage != PlaybackMenuPage.ROOT) {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { navigateBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_m3_back),
                            contentDescription = "Back",
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                BasicText(
                    text = if (currentPage == PlaybackMenuPage.ROOT) "Playback Settings" else currentPage.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                )
            }

            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    "✕",
                    style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.10f))
        )

        // Scrollable Settings Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            PageContent(
                currentPage = currentPage,
                onNavigate = { navigateTo(it) },
                state = state,
                isPortrait = true,
                fcastController = fcastController,
                onDisconnectCast = onDisconnectCast,
                appSettings = appSettings,
                onUpdateSettings = onUpdateSettings,
                onOpenSettings = onOpenSettings,
                onAddBookmark = onAddBookmark,
                onDeleteBookmark = onDeleteBookmark,
                onUpdateBookmark = onUpdateBookmark,
                onDismiss = onDismiss
            )
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}
