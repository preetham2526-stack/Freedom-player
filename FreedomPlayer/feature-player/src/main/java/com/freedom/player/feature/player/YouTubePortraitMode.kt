package com.freedom.player.feature.player

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.freedom.player.core.playback.FreedomVideoSurface
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.components.*
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 100% Authentic YouTube Portrait Mode UI (State 2).
 * Completely isolated from Layout Studio and legacy portrait code.
 *
 * Architecture:
 * 1. [YouTubePortraitVideoOverlay]: Rendered directly on top of the video surface.
 *    - Dynamic aspect ratio container with ZERO letterbox voids.
 *    - Top Bar: Minimise chevron [ ∨ ], Cast, CC, Settings [ ⋮ ].
 *    - Center Controls: Prev [ |◀◀ ] (44dp), big Play/Pause disc (64dp), Next [ ▶▶| ] (44dp).
 *    - Bottom Overlay: Timestamps (1:00 / 17:57) + Chapter pill (• Intro ›) on left, Fullscreen [ ⛶ ] on right.
 *    - The ONE and ONLY Authentic YouTube Red Scrubber Bar permanently flushed to the bottom edge of the video.
 *    - Controls auto-hide: Active strictly while playing (never hides when paused!).
 * 2. [YouTubePortraitBottomContent]: Rendered below the video surface.
 *    - Drag handle at top (swipe down to collapse).
 *    - Video title in bold white (max 2 lines, ellipsis) with chapter/bookmark actions [ ⋮ ].
 *    - Original Chapter & Bookmark Card (RoundedCornerShape(12.dp), FreedomPalette.DialogSurface).
 *    - Zero redundant progress bars, zero redundant info rows.
 */

@Composable
fun YouTubePortraitVideoOverlay(
    state: PlayerState,
    onCollapse: () -> Unit,
    onSwitchToLandscape: () -> Unit,
    latchedBars: PaddingValues = PaddingValues(),
    onOpenSettings: () -> Unit = {},
    onMinimizeToMiniPlayer: (() -> Unit)? = null
) {
    // Auto-hide controls timer: ACTIVE ONLY WHEN PLAYING!
    // When paused, controls remain visible indefinitely (exact YouTube behavior).
    LaunchedEffect(state.controlsVisible, state.isPlaying, state.threeDotMenuOpen, state.userInteractionToken, state.isScrubbing, state.isFilmstripGalleryOpen) {
        if (state.controlsVisible && state.isPlaying && !state.threeDotMenuOpen && !state.isScrubbing && !state.isFilmstripGalleryOpen) {
            delay(3000L)
            state.controlsVisible = false
        }
    }

    // Intercept back button to collapse State 2 back to State 1
    BackHandler(enabled = state.panelOpen) {
        onCollapse()
    }

    var doubleTapDirection by remember { mutableStateOf(0) } // -1 = backward, 1 = forward
    var doubleTapToken by remember { mutableStateOf(0) }
    var accumulatedSeekSeconds by remember { mutableStateOf(0) }

    LaunchedEffect(doubleTapToken) {
        if (doubleTapDirection != 0) {
            delay(700)
            doubleTapDirection = 0
            accumulatedSeekSeconds = 0
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val (min16x9Dp, naturalTallDp) = resolvePortraitVideoHeightsDp(
        containerWidthDp = configuration.screenWidthDp.toFloat(),
        containerHeightDp = configuration.screenHeightDp.toFloat(),
        videoAspectRatio = state.videoAspectRatio
    )
    var expandAnimJob by remember { mutableStateOf<Job?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(min16x9Dp, naturalTallDp) {
                detectTapGestures(
                    onTap = {
                        state.controlsVisible = !state.controlsVisible
                        state.resetControlsTimeout()
                        // YouTube behavior: tapping inside a shrunk 16:9 tall video shows/hides
                        // controls AND smoothly re-expands back to its natural tall height.
                        val curCustom = state.portraitVideoHeightDp
                        if (naturalTallDp > min16x9Dp + 1f && curCustom != null && curCustom < naturalTallDp - 1f) {
                            expandAnimJob?.cancel()
                            expandAnimJob = coroutineScope.launch {
                                val anim = Animatable(curCustom)
                                anim.animateTo(
                                    targetValue = naturalTallDp,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) {
                                    state.portraitVideoHeightDp = if (value >= naturalTallDp - 1f) null else value
                                }
                                state.portraitVideoHeightDp = null
                            }
                        }
                    },
                    onDoubleTap = { offset ->
                        val step = state.doubleTapSeekSeconds
                        state.triggerSeekHaptic()
                        if (offset.x > size.width * 0.65f) {
                            if (doubleTapDirection == 1) accumulatedSeekSeconds += step else accumulatedSeekSeconds = step
                            doubleTapDirection = 1
                            doubleTapToken++
                            state.seekBy(step * 1000L)
                        } else if (offset.x < size.width * 0.35f) {
                            if (doubleTapDirection == -1) accumulatedSeekSeconds += step else accumulatedSeekSeconds = step
                            doubleTapDirection = -1
                            doubleTapToken++
                            state.seekBy(-step * 1000L)
                        } else {
                            if (state.doubleTapCenterPlayPause) {
                                state.togglePlay()
                            } else if (naturalTallDp > min16x9Dp + 1f) {
                                expandAnimJob?.cancel()
                                val isShrunk = (state.portraitVideoHeightDp ?: naturalTallDp) < naturalTallDp - 1f
                                state.portraitVideoHeightDp = if (isShrunk) null else min16x9Dp
                            }
                        }
                    },
                    onPress = {
                        var is2x = false
                        val job = coroutineScope.launch {
                            delay(400L)
                            is2x = true
                            state.start2xSpeed()
                        }
                        tryAwaitRelease()
                        job.cancel()
                        if (is2x) {
                            state.stop2xSpeed()
                        }
                    }
                )
            }
    ) {
        // Ambient Mode: Subtle diffused frame-reactive / theme color glow behind video
        if (state.isAmbientModeEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Translucent dark scrim over video:
        // Dulls the video window by 30% on pause (matching YouTube) or 40% when controls are visible
        val shouldShowScrim = state.controlsVisible || !state.isPlaying
        val scrimAlpha = if (state.controlsVisible) 0.40f else 0.30f
        androidx.compose.animation.AnimatedVisibility(
            visible = shouldShowScrim,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
            )
        }

        // Large Center Play Icon on Pause when controls are auto-hidden (matching YouTube ground truth)
        if (!state.isPlaying && !state.controlsVisible && doubleTapDirection == 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(Color.Black.copy(alpha = 0.50f), CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { state.togglePlay() },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.yt_ic_play),
                        contentDescription = "Play",
                        colorFilter = ColorFilter.tint(Color.White),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        // YouTube double-tap seek ripple overlay (Option A: Inward half-moon arc & chevrons)
        if (state.doubleTapSeekAnimation) {
            DoubleTapSeekOverlay(
                visible = doubleTapDirection != 0,
                direction = doubleTapDirection,
                seekSeconds = if (accumulatedSeekSeconds > 0) accumulatedSeekSeconds else state.doubleTapSeekSeconds
            )
        }

        // Top Controls: Minimise chevron [ ∨ ], Autoplay [ ▶/|| ], Cast, CC, Settings [ ⚙️ ]
        androidx.compose.animation.AnimatedVisibility(
            visible = (state.controlsVisible || !state.isPlaying) && !state.isFilmstripGalleryOpen,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200))
        ) {
            YouTubePortraitTopBar(
                state = state,
                onMinimize = onMinimizeToMiniPlayer ?: onCollapse
            )
        }

        // 2x Speed Pill Banner indicator at top center (authentic YouTube style)
        if (state.is2xSpeedActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
                    .background(Color.Black.copy(alpha = 0.70f), RoundedCornerShape(16.dp))
                    .border(0.5.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicText(
                        text = "Playing at 2x speed",
                        style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                    Image(
                        painter = painterResource(R.drawable.yt_ic_play),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Color.White),
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }

        // Center Controls: Prev [ |◀◀ ], Big Play/Pause disc (56dp), Next [ ▶▶| ]
        androidx.compose.animation.AnimatedVisibility(
            visible = (state.controlsVisible || !state.isPlaying) && !state.isFilmstripGalleryOpen,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200))
        ) {
            YouTubePortraitCenterControls(state = state)
        }

        // Bottom Controls: Time badge + chapter on left, fullscreen [ ⛶ ] on right
        androidx.compose.animation.AnimatedVisibility(
            visible = (state.controlsVisible || !state.isPlaying) && !state.isFilmstripGalleryOpen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp), // Positioned directly above the bottom-latched scrubber
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200))
        ) {
            YouTubePortraitBottomOverlay(
                state = state,
                onSwitchToLandscape = onSwitchToLandscape
            )
        }

        // The ONE and ONLY Authentic YouTube Red Scrubber Bar permanently flushed to the bottom edge of the video
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            YouTubeScrubber(
                state = state,
                controlsVisible = state.controlsVisible
            )
        }
    }
}

/**
 * Authentic YouTube Top Bar:
 * - Left: Minimise button [ ∨ ] flushed to top-left (48dp target, 24dp glyph)
 * - Right: Autoplay switch [ ▶ / || ], Cast, Subtitles [ CC ] badge, Settings Gear [ ⚙️ ] flushed to edge
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun YouTubePortraitTopBar(
    state: PlayerState,
    onMinimize: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Minimise button [ ∨ ]
        Box(
            modifier = Modifier
                .touchTarget()
                .size(48.dp)
                .clip(CircleShape)
                .clickable { onMinimize() },
            contentAlignment = Alignment.Center
        ) {
            ChevronDownIcon(color = Color.White, iconSize = 24.dp, thickness = 2.4f)
        }

        // Action icons on right: Autoplay, Cast, CC, Gear (Settings)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Authentic YouTube Autoplay Switch [ ▶ / || ]
            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        val newState = !state.isAutoplayNext
                        state.isAutoplayNext = newState
                        state.onAutoplayNextChanged?.invoke(newState)
                        state.showToast(if (newState) "Autoplay is on" else "Autoplay is off")
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(18.dp)
                        .background(
                            if (state.isAutoplayNext) Color.White else Color.White.copy(alpha = 0.35f),
                            CircleShape
                        ),
                    contentAlignment = if (state.isAutoplayNext) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .size(14.dp)
                            .background(
                                if (state.isAutoplayNext) Color.Black else Color.White,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isAutoplayNext) {
                            Image(
                                painter = painterResource(R.drawable.yt_ic_play),
                                contentDescription = "Autoplay On",
                                colorFilter = ColorFilter.tint(Color.White),
                                modifier = Modifier.size(7.dp)
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.yt_ic_pause),
                                contentDescription = "Autoplay Off",
                                colorFilter = ColorFilter.tint(Color.Black),
                                modifier = Modifier.size(7.dp)
                            )
                        }
                    }
                }
            }

            CastButton(state = state)

            // Authentic YouTube [CC] badge button (50% alpha when off, 100% when on)
            val ccAlpha = if (state.subtitlesEnabled) 1.0f else 0.50f
            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = {
                            if (state.getSubtitleTracks().isEmpty()) {
                                state.showToast("No subtitle tracks available")
                            } else {
                                state.toggleSubtitlesVisibility(notifyUser = true)
                                state.trackListVersion++
                            }
                        },
                        onLongClick = {
                            state.isYouTubeSettingsOpen = true
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.yt_ic_closed_caption),
                    contentDescription = if (state.subtitlesEnabled) "Subtitles On" else "Subtitles Off",
                    colorFilter = ColorFilter.tint(Color.White.copy(alpha = ccAlpha)),
                    modifier = Modifier.size(24.dp)
                )
            }

            // Authentic YouTube Settings Gear button (opens authentic FreedomPlayer settings docked below video)
            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        state.returnToState1OnDockedSettingsDismiss = false
                        state.isYouTubeChaptersSheetOpen = false
                        state.activeMenuPage = PlaybackMenuPage.ROOT
                        state.threeDotMenuOpen = !state.threeDotMenuOpen
                        state.isYouTubeSettingsOpen = state.threeDotMenuOpen
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.yt_ic_gear),
                    contentDescription = "Settings",
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Authentic YouTube Center Controls:
 * - Previous video: bare white icon with 48dp target (NO circular background disc)
 * - Play / Pause: 56dp circular disc (Color.Black.copy(alpha = 0.40f)) with authentic 32dp YouTube vector
 * - Next video: bare white icon with 48dp target (NO circular background disc)
 */
@Composable
private fun YouTubePortraitCenterControls(state: PlayerState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Previous video - minimalist 16dp white YouTube vector in 44dp hit container
        Box(
            modifier = Modifier
                .touchTarget()
                .size(44.dp)
                .clip(CircleShape)
                .clickable { state.skipToPreviousVideo() },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.yt_ic_skip_previous),
                contentDescription = "Previous video",
                colorFilter = ColorFilter.tint(Color.White),
                modifier = Modifier.size(16.dp)
            )
        }

        // Center Play/Pause - 56dp translucent charcoal circle (40% black)
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(Color.Black.copy(alpha = 0.40f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            SpringPlayPauseButton(
                isPlaying = state.isPlaying,
                onToggle = { state.togglePlay() },
                circleSize = 56.dp,
                iconSize = 32.dp,
                circleBackgroundColor = Color.Transparent,
                useCircleContainer = false,
                playDrawableRes = R.drawable.yt_ic_play,
                pauseDrawableRes = R.drawable.yt_ic_pause
            )
        }

        // Next video - minimalist 16dp white YouTube vector in 44dp hit container
        Box(
            modifier = Modifier
                .touchTarget()
                .size(44.dp)
                .clip(CircleShape)
                .clickable { state.skipToNextVideo() },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.yt_ic_skip_next),
                contentDescription = "Next video",
                colorFilter = ColorFilter.tint(Color.White),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Authentic YouTube Bottom Overlaid Row:
 * - Left: Clean free-floating time badge + optional Chapter Title
 * - Right: Fullscreen Enter button [ ⛶ ]
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun YouTubePortraitBottomOverlay(
    state: PlayerState,
    onSwitchToLandscape: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Clean Time stamp (elapsed 100% white bold, total 70% white) + optional Chapter Title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(end = 8.dp)
        ) {
            BasicText(
                text = formatClockYouTube(state.positionMs),
                style = TextStyle(
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            BasicText(
                text = " / ${formatClockYouTube(state.durationMs)}",
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.70f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Normal
                )
            )

            val chapterTitle = state.currentChapterTitle.trim()
            if (chapterTitle.isNotBlank() && !chapterTitle.equals("No chapters", ignoreCase = true)) {
                BasicText(
                    text = " • ",
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable {
                            state.activePanelTab = "chapters"
                            state.isYouTubeChaptersSheetOpen = true
                        }
                ) {
                    BasicText(
                        text = chapterTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Image(
                        painter = painterResource(R.drawable.yt_ic_chevron_right),
                        contentDescription = "Chapters",
                        colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.85f)),
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }

        // Right: YouTube-only Quality Pill + Fullscreen Toggle button [ ⛶ ]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(state.videoPath)
            if (ytSession != null) {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                        .combinedClickable(
                            onClick = {
                                state.returnToState1OnDockedSettingsDismiss = false
                                state.isYouTubeChaptersSheetOpen = false
                                state.activeMenuPage = PlaybackMenuPage.YOUTUBE_QUALITY
                                state.threeDotMenuOpen = true
                                state.isYouTubeSettingsOpen = true
                            },
                            onLongClick = {
                                val targetIdx = ytSession.resolved.qualities.indexOfFirst { it.height <= 360 }
                                    .takeIf { it >= 0 } ?: (ytSession.resolved.qualities.size - 1)
                                state.onSelectYouTubeQuality?.invoke(targetIdx)
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = ytSession.activeQuality?.label ?: "HD",
                        maxLines = 1,
                        style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onSwitchToLandscape() },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.yt_ic_fullscreen_enter),
                    contentDescription = "Enter full screen",
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * The ONE and ONLY Authentic YouTube Red Scrubber Bar:
 * - Idle / Controls hidden: 2.5dp thin line at the bottom edge.
 * - Active / Dragging / Controls shown: 3.5dp track with a 12dp bright red circle thumb.
 * - Pointing dot is vertically centered directly on top of the red progress line.
 * - Smooth scale/alpha animation when controls appear/collapse.
 * - Interactive horizontal dragging with instant scrubbing and haptics on chapter crossing.
 */
@Composable
private fun YouTubeScrubber(
    state: PlayerState,
    controlsVisible: Boolean
) {
    val duration = state.durationMs
    val currentPos = state.positionMs
    val fraction = if (duration > 0) (currentPos.toFloat() / duration).coerceIn(0f, 1f) else 0f

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(fraction) }
    var lastChapterIdx by remember { mutableIntStateOf(-1) }

    val effectiveFraction = if (isDragging) dragFraction else fraction

    val thumbScale by animateFloatAsState(
        targetValue = if (controlsVisible || isDragging) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "thumbScale"
    )

    val trackHeight = if (controlsVisible || isDragging) 3.dp else 1.5.dp
    var startDragY by remember { mutableStateOf(0f) }

    // 24dp touch and visual container latched flush to the bottom of the video window
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(duration) {
                if (duration <= 0) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width).coerceIn(0f, 1f)
                    state.triggerSeekbarHaptic()
                    state.seekTo(frac, exact = true)
                }
            }
            .pointerInput(duration) {
                if (duration <= 0) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        startDragY = offset.y
                        state.onSeekStarted()
                        dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                        lastChapterIdx = state.chapters.indexOfLast { it.timeMs <= (dragFraction * duration) }
                    },
                    onDragEnd = {
                        isDragging = false
                        state.seekTo(dragFraction, exact = true)
                        state.onSeekEnded(dragFraction)
                    },
                    onDragCancel = {
                        isDragging = false
                        state.onSeekEnded(fraction)
                    }
                ) { change, dragAmount ->
                    change.consume()
                    if (state.enableSeekbarFilmstripGallery && controlsVisible) {
                        val pullUpPx = (startDragY - change.position.y).coerceAtLeast(0f)
                        val pullUpDp = pullUpPx.toDp().value
                        if (pullUpDp > 48f) {
                            isDragging = false
                            state.openFilmstripGallery()
                            return@detectDragGestures
                        }
                    }
                    val newFrac = (dragFraction + dragAmount.x / size.width).coerceIn(0f, 1f)
                    dragFraction = newFrac
                    state.seekTo(newFrac, exact = false)

                    // Chapter boundary crossing haptic tick
                    if (state.chapters.isNotEmpty()) {
                        val currentChapterIdx = state.chapters.indexOfLast { it.timeMs <= (newFrac * duration) }
                        if (currentChapterIdx != lastChapterIdx && lastChapterIdx != -1) {
                            state.triggerSeekbarHaptic()
                        }
                        lastChapterIdx = currentChapterIdx
                    }
                }
            },
        contentAlignment = Alignment.BottomStart
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val density = androidx.compose.ui.platform.LocalDensity.current

        // Background track (translucent white 30%) - latched flush to the bottom edge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .align(Alignment.BottomStart)
                .background(Color.White.copy(alpha = 0.30f))
        )

        // Played track (YouTube Red) - latched flush to the bottom edge
        Box(
            modifier = Modifier
                .fillMaxWidth(effectiveFraction)
                .height(trackHeight)
                .align(Alignment.BottomStart)
                .background(Color(0xFFFF0000))
        )

        // Chapter 2dp transparent segmentation tick gaps
        if (state.chapters.isNotEmpty() && duration > 0) {
            for (chapter in state.chapters) {
                if (chapter.timeMs > 0 && chapter.timeMs < duration) {
                    val chFrac = (chapter.timeMs.toFloat() / duration).coerceIn(0f, 1f)
                    val chOffsetXDp = with(density) { ((widthPx * chFrac) - 1.dp.toPx()).toDp() }
                    Box(
                        modifier = Modifier
                            .offset(x = chOffsetXDp)
                            .align(Alignment.BottomStart)
                            .width(2.dp)
                            .height(trackHeight)
                            .background(Color.Black)
                    )
                }
            }
        }

        // Red circular scrubber thumb — centered vertically on track line, clamped horizontally so dot is NEVER clipped
        if (thumbScale > 0.01f) {
            val thumbRadiusDp = 5.5.dp
            val thumbDiameterDp = thumbRadiusDp * 2 * thumbScale
            // Centering thumb vertically on the bottom track line (Option A)
            val thumbYOffsetDp = ((thumbDiameterDp - trackHeight) / 2f)

            val rawOffsetXPx = widthPx * effectiveFraction
            val thumbRadiusPx = with(density) { (thumbRadiusDp * thumbScale).toPx() }
            val thumbDiameterPx = with(density) { thumbDiameterDp.toPx() }
            // Horizontal clamp ensures the dot NEVER gets clipped off the left edge (at 0:00) or right edge (at end)
            val clampedOffsetXPx = (rawOffsetXPx - thumbRadiusPx).coerceIn(0f, (widthPx - thumbDiameterPx).coerceAtLeast(0f))
            val thumbOffsetXDp = with(density) { clampedOffsetXPx.toDp() }

            Box(
                modifier = Modifier
                    .offset(x = thumbOffsetXDp, y = thumbYOffsetDp)
                    .align(Alignment.BottomStart)
                    .size(thumbDiameterDp)
                    .background(Color(0xFFFF0000), CircleShape)
            )
        }

        // Floating Target Time Badge or 16:9 Thumbnail Preview directly above thumb while dragging
        if (isDragging && duration > 0) {
            val rawOffsetXPx = widthPx * effectiveFraction
            if (state.enableSeekbarThumbnailPreview && controlsVisible) {
                FloatingSeekbarThumbnailPreview(
                    videoPath = state.videoPath,
                    durationMs = state.durationMs,
                    scrubFraction = effectiveFraction,
                    thumbXPx = rawOffsetXPx,
                    containerWidthPx = widthPx,
                    chapters = state.chapters
                )
            } else {
                val targetTimeMs = (effectiveFraction * duration).toLong()
                val activeChapter = state.chapters.lastOrNull { it.timeMs <= targetTimeMs }?.title?.takeIf {
                    it.isNotBlank() && !it.equals("No chapters", ignoreCase = true)
                }
                val badgeText = if (activeChapter != null) "${formatClockYouTube(targetTimeMs)} • $activeChapter" else formatClockYouTube(targetTimeMs)
                val badgeOffsetXDp = with(density) {
                    ((rawOffsetXPx - 50.dp.toPx()).coerceIn(8.dp.toPx(), (widthPx - 140.dp.toPx()).coerceAtLeast(8.dp.toPx()))).toDp()
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = badgeOffsetXDp, y = (-20).dp)
                        .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        .border(0.5.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    BasicText(
                        text = badgeText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}


/**
 * Composite full-page YouTube Portrait Player (if used standalone).
 */
@Composable
fun YouTubePortraitPlayer(
    state: PlayerState,
    onBack: () -> Unit,
    onSwitchToLandscape: () -> Unit,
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
    onOpenSettings: () -> Unit = {}
) {
    val totalWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
    val totalHeight = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val standard16x9Height = totalWidth * 9f / 16f
    val videoRatio = state.videoAspectRatio ?: (16f / 9f)
    val videoHeight = if (videoRatio >= 16f / 9f) {
        standard16x9Height
    } else {
        val minH = minOf(standard16x9Height, totalHeight * 0.65f)
        val maxH = maxOf(standard16x9Height, totalHeight * 0.65f)
        (totalWidth / videoRatio).coerceIn(minH, maxH)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Status bar solid black backing
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBarTop)
                .background(Color.Black)
        )

        // 1. Video Player Window
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(videoHeight)
                .background(Color.Black)
        ) {
            FreedomVideoSurface(
                modifier = Modifier.fillMaxSize(),
                videoPath = state.videoPath ?: "",
                hwdecProfile = "mediacodec",
                mpvLogLevel = "warn",
                isPrivacyMode = com.freedom.player.core.network.NetworkPrivacyGate.isPrivacyMode.collectAsState().value,
                getResumePositionMs = { state.positionMs }
            )

            YouTubePortraitVideoOverlay(
                state = state,
                onCollapse = { state.panelOpen = false },
                onSwitchToLandscape = onSwitchToLandscape,
                latchedBars = latchedBars,
                onOpenSettings = onOpenSettings
            )
        }

        // 2. Lower Content Section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            YouTubePortraitBottomContent(
                state = state,
                maxHeight = totalHeight,
                standard16x9Height = standard16x9Height,
                onAddBookmark = onAddBookmark,
                onDeleteBookmark = onDeleteBookmark,
                onUpdateBookmark = onUpdateBookmark,
                onAddChapter = onAddChapter,
                onDeleteChapter = onDeleteChapter,
                onUpdateChapter = onUpdateChapter,
                onClearCustomChapters = onClearCustomChapters,
                onRestoreOriginalChapters = onRestoreOriginalChapters,
                onConvertBookmarksToChapters = onConvertBookmarksToChapters,
                onExportChapters = onExportChapters,
                latchedBars = latchedBars
            )
        }
    }
}
