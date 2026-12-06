package com.freedom.player.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Proportional Filmstrip Ribbon Shelf (Editor Style).
 *
 * Implements a continuous, edge-to-edge stitched filmstrip across the entire player width:
 * - Full-length proportional timeline: frames divide the full video duration evenly into seamless slices.
 * - Zero inter-card spacing: frames touch flush with 0px gap to create an uninterrupted photographic reel.
 * - Draggable Vertical Playhead Needle: a crisp white line representing the exact playback timestamp.
 *   Frames to the left are past; frames to the right are future; needle point is the exact current scene.
 * - Direct tactile dragging across the strip with live timestamp feedback and exact seek on release.
 * - Bounded strictly by startMargin and endMargin matching seekbar clearance (zero cutout/nav overlap).
 */
@Composable
fun ProportionalFilmstripRibbon(
    state: PlayerState,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = state.isFilmstripGalleryOpen) {
        state.closeFilmstripGallery()
    }

    val density = LocalDensity.current
    val clearance = rememberLandscapeEdgeClearance(includeNavBar = state.showNavBarInPlayer)

    // Safe horizontal margins strictly matching seekbar track clearance
    val startMargin = when {
        clearance.hasNavOnStart -> with(density) { clearance.startPx.toDp() } + 8.dp
        clearance.hasCutoutOnStart -> with(density) { clearance.startPx.toDp() } + 4.dp
        clearance.hasCutoutOnEnd && !clearance.hasNavOnStart -> with(density) { clearance.endPx.toDp() } + 4.dp
        else -> 8.dp
    }

    val endMargin = when {
        clearance.hasNavOnEnd -> with(density) { clearance.endPx.toDp() } + 8.dp
        clearance.hasCutoutOnEnd -> with(density) { clearance.endPx.toDp() } + 4.dp
        clearance.hasCutoutOnStart && !clearance.hasNavOnEnd -> with(density) { clearance.startPx.toDp() } + 4.dp
        else -> 8.dp
    }

    val navBarBottom = if (state.showNavBarInPlayer) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else 0.dp
    val cutoutBottom = WindowInsets.displayCutout.asPaddingValues().calculateBottomPadding()
    val bottomMargin = maxOf(cutoutBottom, navBarBottom) + 12.dp

    val durationMs = state.durationMs.coerceAtLeast(1000L)
    val cardHeightDp = 64.dp

    AnimatedVisibility(
        visible = state.isFilmstripGalleryOpen,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Semi-transparent dimming background scrim (tap to dismiss & resume playback)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.40f),
                                Color.Black.copy(alpha = 0.82f)
                            )
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        state.closeFilmstripGallery()
                    }
            )

            // 2. Filmstrip Stage: Constrained strictly to seekbar span margins
            BoxWithConstraints(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = startMargin, end = endMargin, bottom = bottomMargin)
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount > 20f) {
                                state.closeFilmstripGallery()
                            }
                        }
                    }
            ) {
                val availableWidthPx = constraints.maxWidth.toFloat()
                val availableWidthDp = with(density) { availableWidthPx.toDp() }

                // Determine slice density based on available viewport width (10 in portrait up to 18 in landscape)
                val numSlices = remember(availableWidthDp) {
                    (availableWidthDp / 44.dp).toInt().coerceIn(10, 18)
                }

                // Drag state for interactive needle scrubbing
                var dragFraction by remember { mutableStateOf<Float?>(null) }
                val playbackFraction = (state.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val effectiveFraction = dragFraction ?: playbackFraction
                val currentDisplayMs = (effectiveFraction * durationMs).toLong()

                // Chapter match for active timestamp
                val currentChapterTitle = remember(state.chapters, currentDisplayMs) {
                    state.chapters.lastOrNull { it.timeMs <= currentDisplayMs }?.title?.takeIf {
                        it.isNotBlank() && !it.equals("No chapters", ignoreCase = true)
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 1. Sleek Floating Header: Exact timestamp badge + Chapter name
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp))
                            .background(Color(0xFF14161E).copy(alpha = 0.90f), RoundedCornerShape(16.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        BasicText(
                            text = FrameThumbnailer.formatDurationBadge(currentDisplayMs),
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                shadow = Shadow(color = Color.Black.copy(alpha = 0.85f), blurRadius = 4f)
                            )
                        )

                        if (!currentChapterTitle.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(3.dp)
                                    .background(Color.White.copy(alpha = 0.5f), RoundedCornerShape(1.5.dp))
                            )
                            BasicText(
                                text = currentChapterTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.widthIn(max = 180.dp)
                            )
                        }
                    }

                    // 2. Full-length Stitched Proportional Filmstrip Ribbon
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardHeightDp)
                            .shadow(elevation = 12.dp, shape = RoundedCornerShape(8.dp), spotColor = Color.Black.copy(alpha = 0.85f))
                            .background(Color(0xFF14161E), RoundedCornerShape(8.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .pointerInput(durationMs, availableWidthPx) {
                                detectTapGestures { offset ->
                                    val frac = (offset.x / size.width).coerceIn(0f, 1f)
                                    val targetMs = (frac * durationMs).toLong()
                                    state.seekToTimestamp(targetMs, exact = true)
                                }
                            }
                            .pointerInput(durationMs, availableWidthPx) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                                    },
                                    onDragEnd = {
                                        val frac = dragFraction
                                        dragFraction = null
                                        if (frac != null) {
                                            val targetMs = (frac * durationMs).toLong()
                                            state.seekToTimestamp(targetMs, exact = true)
                                        }
                                    },
                                    onDragCancel = {
                                        dragFraction = null
                                    }
                                )
                            }
                    ) {
                        // Continuous stitched slices (0px gap between adjacent frames)
                        Row(modifier = Modifier.fillMaxSize()) {
                            for (i in 0 until numSlices) {
                                val sliceTimeMs = (i.toLong() * durationMs) / numSlices.coerceAtLeast(1)
                                ProportionalRibbonSlice(
                                    videoPath = state.videoPath,
                                    timeMs = sliceTimeMs,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }

                        // Movable Vertical White Needle (Razor cut: Left = Past, Right = Future)
                        val needleXPx = (effectiveFraction * availableWidthPx).coerceIn(0f, availableWidthPx)
                        val halfNeedleWidthPx = with(density) { 1.5.dp.toPx() }

                        Box(
                            modifier = Modifier
                                .offset { IntOffset((needleXPx - halfNeedleWidthPx).roundToInt(), 0) }
                                .width(3.dp)
                                .fillMaxHeight()
                                .shadow(elevation = 6.dp, shape = RoundedCornerShape(1.5.dp), spotColor = Color.Black)
                                .background(Color.White, RoundedCornerShape(1.5.dp))
                        )
                    }

                    // 3. Subtle dismiss gesture hint
                    Spacer(modifier = Modifier.height(6.dp))
                    BasicText(
                        text = "Swipe down or tap video to resume",
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal
                        )
                    )
                }
            }
        }
    }
}

/**
 * Individual edge-to-edge frame slice within the continuous photographic ribbon.
 */
@Composable
private fun ProportionalRibbonSlice(
    videoPath: String?,
    timeMs: Long,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bucketedSec = timeMs / 1000L
    val bucketedMs = bucketedSec * 1000L

    var bitmap by remember(videoPath, bucketedSec) {
        mutableStateOf(FrameThumbnailer.getScrubberThumbnail(videoPath, bucketedMs))
    }

    LaunchedEffect(videoPath, bucketedSec) {
        val cached = FrameThumbnailer.getScrubberThumbnail(videoPath, bucketedMs)
        if (cached != null) {
            bitmap = cached
        } else if (!videoPath.isNullOrBlank()) {
            val loaded = FrameThumbnailer.loadScrubberThumbnail(context, videoPath, bucketedMs)
            if (loaded != null && !loaded.isRecycled) {
                bitmap = loaded
            }
        }
    }

    Box(
        modifier = modifier
            .background(Color(0xFF14161E))
    ) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
