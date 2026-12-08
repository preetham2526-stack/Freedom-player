package com.freedom.player.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Carousel Card Filmstrip Gallery Stage (Visual Scene Picker).
 *
 * - Horizontal continuous carousel of 16:9 frame cards with per-card timestamp pills.
 * - Padded strictly by startMargin and endMargin to span where the seekbar spans,
 *   guaranteeing zero overlap with hardware navigation bars or display cutouts.
 * - Scrolling the carousel browses scenes freely without scrubbing or interrupting playback.
 * - Highlights the currently playing scene card and auto-scrolls it into view on open.
 * - Tapping any card seeks to that frame's timestamp and keeps the carousel open.
 * - Tapping anywhere on the upper video viewport or swiping down dismisses the carousel.
 */
@Composable
fun SeekbarFilmstripGalleryShelf(
    state: PlayerState,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = state.isFilmstripGalleryOpen) {
        state.closeFilmstripGallery()
    }

    val density = LocalDensity.current
    val clearance = rememberLandscapeEdgeClearance(includeNavBar = state.showNavBarInPlayer)

    // Exact horizontal safe margins matching seekbar clearance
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
    val stepMs = remember(durationMs) {
        when {
            durationMs <= 60_000L -> 2_000L          // <= 1 min: 2s frames
            durationMs <= 300_000L -> 5_000L         // <= 5 min: 5s frames
            durationMs <= 1800_000L -> 10_000L       // <= 30 min: 10s frames
            durationMs <= 3600_000L -> 20_000L       // <= 1 hr: 20s frames
            durationMs <= 7200_000L -> 30_000L       // <= 2 hr: 30s frames
            else -> (durationMs / 240L).coerceAtLeast(30_000L) // > 2 hr: scale frames ~240
        }
    }
    val totalFrames = remember(durationMs, stepMs) {
        ((durationMs / stepMs) + 1).toInt().coerceAtLeast(1)
    }

    val cardHeightDp = 64.dp
    val cardWidthDp = 114.dp
    val cardSpacingDp = 6.dp
    val itemPitchDp = cardWidthDp + cardSpacingDp
    val itemPitchPx = with(density) { itemPitchDp.toPx() }

    val listState = rememberLazyListState()

    AnimatedVisibility(
        visible = state.isFilmstripGalleryOpen,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Seamless dimming background scrim (Tap video viewport to dismiss & resume)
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
                val activeCardIndex = remember(state.positionMs, stepMs, totalFrames) {
                    ((state.positionMs + stepMs / 2L) / stepMs).toInt().coerceIn(0, totalFrames - 1)
                }

                // Auto-scroll the currently playing scene card into view when the carousel opens
                LaunchedEffect(state.isFilmstripGalleryOpen) {
                    if (state.isFilmstripGalleryOpen) {
                        val leadItems = if (itemPitchPx > 0f) {
                            ((availableWidthPx / 2f) / itemPitchPx).toInt().coerceAtLeast(0)
                        } else 0
                        val scrollTargetIdx = (activeCardIndex - leadItems).coerceAtLeast(0)
                        listState.scrollToItem(scrollTargetIdx, 0)
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Edge-to-edge Carousel of Scene Cards (scrolling does NOT scrub video)
                    LazyRow(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardHeightDp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(cardSpacingDp)
                    ) {
                        items(totalFrames) { index ->
                            val frameTimeMs = (index * stepMs).coerceAtMost(durationMs)
                            val isActive = index == activeCardIndex
                            FilmstripThumbCard(
                                videoPath = state.videoPath,
                                timeMs = frameTimeMs,
                                isActive = isActive,
                                cardWidthDp = cardWidthDp,
                                cardHeightDp = cardHeightDp,
                                onClick = {
                                    // Seek to selected frame and keep carousel open
                                    state.seekToTimestamp(frameTimeMs, exact = true)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    BasicText(
                        text = "Tap a frame to jump • Swipe down or tap video to resume",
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
 * Individual 16:9 Thumbnail Frame in the Carousel Scene Picker.
 */
@Composable
private fun FilmstripThumbCard(
    videoPath: String?,
    timeMs: Long,
    isActive: Boolean,
    cardWidthDp: Dp,
    cardHeightDp: Dp,
    onClick: () -> Unit,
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

    val borderWidth = if (isActive) 2.dp else 0.5.dp
    val borderColor = if (isActive) Color.White else Color.White.copy(alpha = 0.22f)

    Box(
        modifier = modifier
            .width(cardWidthDp)
            .height(cardHeightDp)
            .border(borderWidth, borderColor, RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF14161E))
            .clickable(onClick = onClick)
    ) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Placeholder canvas glyph
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF20242E), Color(0xFF12141A))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    val playPath = Path().apply {
                        moveTo(size.width * 0.28f, size.height * 0.20f)
                        lineTo(size.width * 0.82f, size.height * 0.50f)
                        lineTo(size.width * 0.28f, size.height * 0.80f)
                        close()
                    }
                    drawPath(playPath, color = Color.White.copy(alpha = 0.25f))
                }
            }
        }

        // Per-card timestamp pill in bottom-right corner
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                .padding(horizontal = 5.dp, vertical = 1.5.dp)
        ) {
            BasicText(
                text = FrameThumbnailer.formatDurationBadge(timeMs),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    shadow = Shadow(color = Color.Black, blurRadius = 2f)
                )
            )
        }
    }
}
