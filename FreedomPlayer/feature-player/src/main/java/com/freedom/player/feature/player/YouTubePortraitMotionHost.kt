package com.freedom.player.feature.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val STATE2_COLLAPSE_THRESHOLD = 0.50f
private const val STATE2_FLING_MIN_TRAVEL_FRACTION = 0.90f
private const val STATE2_FLING_VELOCITY_DP = 800f
private const val STATE2_TENSION_DRAG_FACTOR = 0.58f
private const val STATE2_SPRING_BASE_STIFFNESS = 620f
private const val STATE2_SPRING_DAMPING_RATIO = 0.86f

/**
 * Applies loaded-spring resistance while pulling down from State 2 (1f) in the tension zone
 * (> [STATE2_COLLAPSE_THRESHOLD]), switching to unresisted 1:1 tracking once past the detent.
 */
internal fun applyLoadedState2DragDelta(
    currentFraction: Float,
    deltaY: Float,
    videoTravelPx: Float
): Float {
    val safeTravel = videoTravelPx.coerceAtLeast(1f)
    val resistance = if (currentFraction > STATE2_COLLAPSE_THRESHOLD) STATE2_TENSION_DRAG_FACTOR else 1f
    val deltaFraction = (deltaY * resistance) / safeTravel
    return (currentFraction - deltaFraction).coerceIn(0f, 1f)
}

/**
 * Determines whether a State 2 -> State 1 release should collapse to State 1 (0f)
 * or snap crisply back to State 2 (1f).
 */
internal fun shouldCollapseState2ToState1(
    currentFraction: Float,
    velocityY: Float,
    flingThresholdPx: Float
): Boolean {
    return currentFraction < STATE2_COLLAPSE_THRESHOLD ||
        (velocityY > flingThresholdPx && currentFraction < STATE2_FLING_MIN_TRAVEL_FRACTION)
}

private fun state2SpringStiffness(animationScale: Float): Float =
    (STATE2_SPRING_BASE_STIFFNESS / animationScale.coerceAtLeast(0.1f)).coerceIn(150f, 1400f)

/**
 * Single source of truth computing `(min16x9HeightDp, naturalTallHeightDp)` for Portrait mode.
 * For 16:9 or wider videos, both values equal standard 16:9 height.
 * For taller videos (< 16:9, e.g. 4:3, 1:1, 9:16), naturalTallHeightDp fills native ratio up to 55% of screen.
 */
internal fun resolvePortraitVideoHeightsDp(
    containerWidthDp: Float,
    containerHeightDp: Float,
    videoAspectRatio: Float?
): Pair<Float, Float> {
    val min16x9 = (containerWidthDp * 9f / 16f).coerceAtLeast(1f)
    val ratio = videoAspectRatio ?: (16f / 9f)
    val isTallerThan16x9 = ratio > 0.05f && ratio < (16f / 9f) - 0.05f
    val maxAllowed = maxOf(min16x9, containerHeightDp * 0.55f)
    val naturalTall = if (isTallerThan16x9) {
        (containerWidthDp / ratio).coerceIn(min16x9, maxAllowed)
    } else {
        min16x9
    }
    return min16x9 to naturalTall
}

/**
 * Nested pre-scroll handler for State 2 lower feed:
 * When [deltaDp] < 0 (swiping UP) and video is taller than 16:9, consumes scroll to shrink
 * smoothly toward [min16x9Dp] first before letting the feed scroll. Stores explicit [min16x9Dp]
 * when shrunk so `null` unambiguously represents full natural tall height ([naturalTallDp]).
 */
internal fun applyPortraitFeedPreScrollShrink(
    currentHeightDp: Float?,
    min16x9Dp: Float,
    naturalTallDp: Float,
    deltaDp: Float
): Pair<Float?, Float> {
    val curH = (currentHeightDp ?: naturalTallDp).coerceIn(min16x9Dp, naturalTallDp)
    if (deltaDp < 0f && curH > min16x9Dp + 0.5f) {
        val consumeDp = deltaDp.coerceAtLeast(min16x9Dp - curH)
        val newH = (curH + consumeDp).coerceIn(min16x9Dp, naturalTallDp)
        val nextStored: Float? = if (newH <= min16x9Dp + 1f) min16x9Dp else newH
        return nextStored to consumeDp
    }
    return currentHeightDp to 0f
}

/**
 * Nested post-scroll handler for State 2 lower feed at scroll offset 0:
 * When pulling DOWN ([unconsumedDp] > 0) while video is shrunk below [naturalTallDp], expands
 * back to [naturalTallDp] (returning `null` once full). When already at [naturalTallDp],
 * consumes 0dp so the downward pull immediately drives State 2 -> State 1 morphing.
 */
internal fun applyPortraitFeedPostScrollExpand(
    currentHeightDp: Float?,
    min16x9Dp: Float,
    naturalTallDp: Float,
    unconsumedDp: Float
): Pair<Float?, Float> {
    val curH = (currentHeightDp ?: naturalTallDp).coerceIn(min16x9Dp, naturalTallDp)
    if (unconsumedDp > 0f && curH < naturalTallDp - 0.5f) {
        val newH = (curH + unconsumedDp).coerceIn(min16x9Dp, naturalTallDp)
        val consumedDp = newH - curH
        val nextStored: Float? = if (newH >= naturalTallDp - 1f) null else newH
        return nextStored to consumedDp
    }
    return currentHeightDp to 0f
}

/**
 * High-Performance GPU-Accelerated Motion Host for YouTube Portrait Mode.
 *
 * Architecture Invariants:
 * 1. Zero SurfaceView Buffer Thrashing: The underlying video surface dimensions remain fixed;
 *    all interactive gestural motion and transitions run purely on the GPU RenderNode via
 *    [Modifier.graphicsLayer] translation, scale, and alpha.
 * 2. 1:1 Interactive Finger Tracking: Finger drags seamlessly interpolate progress without
 *    lag or canned tweens.
 * 3. Physics Springs: Releases settle with natural mass-spring physics (DampingRatioNoBouncy,
 *    StiffnessLow) taking finger release velocity into account.
 * 4. Dedicated Controls Preservation: State 1 maintains 100% of user shortcuts and controls
 *    via [state1Controls] (PortraitVideoChrome), while State 2 renders YouTube split controls
 *    via [state2Controls] (YouTubePortraitVideoOverlay).
 * 5. Aspect-Ratio-Aware Video Window Collapsing: For taller videos (4:3, 1:1, vertical), swiping up
 *    in the content feed collapses the video window down to 16:9 before feed scrolls. Touching
 *    inside the video window smoothly expands it back to native aspect height.
 */
@Composable
fun YouTubePortraitMotionHost(
    playerState: PlayerState,
    maxHeight: Dp,
    maxWidth: Dp,
    statusBarTop: Dp,
    staticPortraitVideoHeight: Dp,
    animationScale: Float,
    swipeDownAction: String,
    slidingPlayerState: com.freedom.player.feature.player.miniplayer.SlidingPlayerState? = null,
    onMinimizeToMiniPlayer: (() -> Unit)?,
    onSwitchToLandscape: () -> Unit = {},
    videoSurface: @Composable (modifier: Modifier) -> Unit = {},
    state1Controls: @Composable () -> Unit,
    state2Controls: @Composable () -> Unit,
    bottomContent: @Composable (modifier: Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    // 0f = State 1 (Fullscreen Portrait), 1f = State 2 (YouTube Split Portrait)
    val progress = remember { Animatable(if (playerState.panelOpen) 1f else 0f) }

    // Sync external state changes (e.g. back button or programmatic open)
    LaunchedEffect(playerState.panelOpen) {
        val target = if (playerState.panelOpen) 1f else 0f
        if (playerState.portraitDragFraction == null && (progress.value != target || progress.targetValue != target)) {
            progress.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = STATE2_SPRING_DAMPING_RATIO,
                    stiffness = state2SpringStiffness(animationScale)
                )
            )
        }
    }

    // Continuously align internal Animatable with live 1:1 gesture tracking
    LaunchedEffect(playerState.portraitDragFraction) {
        playerState.portraitDragFraction?.let { fraction ->
            progress.snapTo(fraction)
        }
    }

    // Sync motion progress to playerState across every 60/120Hz animation frame
    LaunchedEffect(Unit) {
        snapshotFlow { progress.value }.collect { value ->
            playerState.portraitMotionProgress = value
        }
    }

    // Geometry calculations in pixels for zero-allocation graphicsLayer updates
    val maxHeightPx = with(density) { maxHeight.toPx() }
    val statusBarTopPx = with(density) { statusBarTop.toPx() }

    val activeVideoHeightDp = staticPortraitVideoHeight
    val tallVideoHeightPx = with(density) { activeVideoHeightDp.toPx() }.coerceAtLeast(1f)
    val minVideoHeightPx = minOf(with(density) { (maxWidth * 9f / 16f).toPx() }, tallVideoHeightPx).coerceAtLeast(1f)
    val minVideoHeightDp = with(density) { minVideoHeightPx.toDp() }
    val liveVideoHeightDp = if (playerState.panelOpen) {
        (playerState.portraitVideoHeightDp ?: activeVideoHeightDp.value)
            .coerceIn(minVideoHeightDp.value, activeVideoHeightDp.value).dp
    } else activeVideoHeightDp

    // In State 1 (Fullscreen), video is centered vertically on screen
    val state1VideoTopPx = ((maxHeightPx - tallVideoHeightPx) / 2f).coerceAtLeast(0f)
    // In State 2 (YouTube mode), video sits directly beneath the status bar
    val state2VideoTopPx = statusBarTopPx

    // Total vertical travel distance of the video between State 1 and State 2
    val videoTravelPx = (state1VideoTopPx - state2VideoTopPx).coerceAtLeast(100f)

    LaunchedEffect(videoTravelPx) {
        playerState.portraitVideoTravelPx = videoTravelPx
    }

    // Bottom feed container uses static 16:9-docked max height so tall <-> 16:9 runs purely via graphicsLayer
    val feedHeightPx = (maxHeightPx - (state2VideoTopPx + minVideoHeightPx)).coerceAtLeast(0f)
    val feedHeightDp = with(density) { feedHeightPx.toDp() }

    val flingThresholdPx = with(density) { STATE2_FLING_VELOCITY_DP.dp.toPx() }

    fun launchState2Settle(curFraction: Float, velocityY: Float) {
        val isSwipeDown = shouldCollapseState2ToState1(curFraction, velocityY, flingThresholdPx)
        val target = if (isSwipeDown) 0f else 1f
        val stiffness = state2SpringStiffness(animationScale)
        scope.launch {
            progress.snapTo(curFraction)
            progress.animateTo(
                targetValue = target,
                initialVelocity = -velocityY / videoTravelPx,
                animationSpec = spring(
                    dampingRatio = STATE2_SPRING_DAMPING_RATIO,
                    stiffness = stiffness
                )
            )
            playerState.panelOpen = (target == 1f)
        }
    }

    // NestedScrollConnection coordinating 1:1 finger tracking between State 2 and State 1 / Miniplayer
    val feedNestedScrollConnection = remember(videoTravelPx, animationScale, flingThresholdPx, swipeDownAction, slidingPlayerState) {
        object : NestedScrollConnection {
            private var isDragActive = false
            private var isDragFromTop = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (playerState.isYouTubeChaptersSheetOpen || playerState.isYouTubeSettingsOpen) return Offset.Zero

                if (source == NestedScrollSource.Drag) {
                    if (!isDragActive) {
                        if (available.y > 0f && playerState.portraitFeedScrollOffset == 0) {
                            isDragActive = true
                            isDragFromTop = true
                            if (swipeDownAction == "minimize_miniplayer" && slidingPlayerState != null) {
                                slidingPlayerState.onDragStart()
                            }
                        } else if (available.y < 0f || playerState.portraitFeedScrollOffset > 0) {
                            isDragActive = true
                            isDragFromTop = false
                        }
                    }
                } else {
                    isDragActive = false
                    isDragFromTop = false
                }

                if (swipeDownAction == "minimize_miniplayer") {
                    if (isDragFromTop && available.y < 0f && slidingPlayerState != null && slidingPlayerState.isDragging) {
                        slidingPlayerState.onDragDelta(available.y)
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                val curFraction = playerState.portraitDragFraction
                // When already in a dragged state (partially collapsed towards State 1):
                // Swiping UP (available.y < 0) pulls State 2 back up towards 1f first!
                if (curFraction != null && available.y < 0f && curFraction < 1f) {
                    val resistance = if (curFraction > STATE2_COLLAPSE_THRESHOLD) STATE2_TENSION_DRAG_FACTOR else 1f
                    val newFraction = applyLoadedState2DragDelta(curFraction, available.y, videoTravelPx)
                    val consumedFraction = newFraction - curFraction
                    val consumedY = (-(consumedFraction * videoTravelPx) / resistance).coerceIn(available.y, 0f)
                    playerState.portraitDragFraction = if (newFraction >= 1f) null else newFraction
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (playerState.isYouTubeChaptersSheetOpen || playerState.isYouTubeSettingsOpen) return Offset.Zero

                if (available.y > 0f && isDragFromTop && source == NestedScrollSource.Drag) {
                    if (swipeDownAction == "minimize_miniplayer") {
                        if (slidingPlayerState != null) {
                            slidingPlayerState.onDragDelta(available.y)
                            return Offset(0f, available.y)
                        }
                        return Offset.Zero
                    }

                    val curFraction = playerState.portraitDragFraction ?: progress.value
                    val resistance = if (curFraction > STATE2_COLLAPSE_THRESHOLD) STATE2_TENSION_DRAG_FACTOR else 1f
                    val newFraction = applyLoadedState2DragDelta(curFraction, available.y, videoTravelPx)
                    val consumedFraction = curFraction - newFraction
                    val consumedY = ((consumedFraction * videoTravelPx) / resistance).coerceIn(0f, available.y)
                    playerState.portraitDragFraction = newFraction
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                isDragActive = false
                isDragFromTop = false

                if (swipeDownAction == "minimize_miniplayer") {
                    if (slidingPlayerState != null && slidingPlayerState.isDragging) {
                        val velocityY = available.y
                        val finalDragP = slidingPlayerState.progress
                        val shouldCollapse = velocityY > 300f || finalDragP >= 0.15f
                        val target = if (shouldCollapse) 1f else 0f
                        slidingPlayerState.finishDrag(target, velocityY) {
                            if (target == 1f) {
                                playerState.isMinimizingToMiniPlayer = true
                                playerState.orientationMode = PlayerOrientationMode.PORTRAIT
                                playerState.panelOpen = true
                                onMinimizeToMiniPlayer?.invoke()
                            }
                        }
                        return available
                    }
                    return Velocity.Zero
                }

                val curFraction = playerState.portraitDragFraction
                if (curFraction != null) {
                    playerState.portraitDragFraction = null
                    launchState2Settle(curFraction, available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                return onPreFling(available)
            }
        }
    }

    val velocityTracker = remember { VelocityTracker() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        // Hardware Video Container (Overlays, Gestures, and Controls)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = statusBarTop)
                .fillMaxWidth()
                .height(liveVideoHeightDp)
                .zIndex(if (playerState.panelOpen) 3f else 1f)
                .graphicsLayer {
                    // Smoothly translate between centered (State 1) and docked top (State 2)
                    val p = playerState.portraitDragFraction ?: progress.value
                    translationY = (1f - p) * videoTravelPx
                }
                .then(
                    if (playerState.panelOpen) {
                        Modifier.pointerInput(swipeDownAction) {
                            val touchSlop = viewConfiguration.touchSlop
                            val upwardFlingPx = with(density) { 50.dp.toPx() }
                            awaitEachGesture {
                                val down = awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
                                velocityTracker.resetTracking()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)
                                var isDraggingUp = false
                                var isDraggingDown = false
                                var totalDx = 0f
                                var totalDy = 0f

                                while (true) {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        if (isDraggingUp) {
                                            val velocityY = velocityTracker.calculateVelocity().y
                                            if (velocityY < -300f || totalDy < -upwardFlingPx) {
                                                onSwitchToLandscape()
                                            }
                                        } else if (isDraggingDown) {
                                            val velocityY = velocityTracker.calculateVelocity().y
                                            if (swipeDownAction == "minimize_miniplayer") {
                                                if (slidingPlayerState != null) {
                                                    val finalDragP = slidingPlayerState.progress
                                                    val shouldCollapse = when {
                                                        velocityY > 300f -> true
                                                        velocityY < -300f -> false
                                                        else -> finalDragP >= 0.15f || totalDy > 100f
                                                    }
                                                    val target = if (shouldCollapse) 1f else 0f
                                                    slidingPlayerState.finishDrag(target, velocityY) {
                                                        if (target == 1f) {
                                                            playerState.isMinimizingToMiniPlayer = true
                                                            playerState.orientationMode = PlayerOrientationMode.PORTRAIT
                                                            playerState.panelOpen = true
                                                            onMinimizeToMiniPlayer?.invoke()
                                                        }
                                                    }
                                                } else if (totalDy > 40f || velocityY > 300f) {
                                                    onMinimizeToMiniPlayer?.invoke()
                                                }
                                            } else {
                                                // Swipe down action is collapse to State 1 with loaded-spring detent
                                                val curFraction = playerState.portraitDragFraction ?: progress.value
                                                playerState.portraitDragFraction = null
                                                launchState2Settle(curFraction, velocityY)
                                            }
                                        }
                                        break
                                    }

                                    val dragAmount = change.position - change.previousPosition
                                    totalDx += dragAmount.x
                                    totalDy += dragAmount.y

                                    if (!isDraggingUp && !isDraggingDown) {
                                        if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx) * 0.8f) {
                                            if (totalDy < 0f) {
                                                // Strictly upward drag: Enter Landscape Fullscreen
                                                isDraggingUp = true
                                            } else if (totalDy > 0f) {
                                                // Strictly downward drag
                                                isDraggingDown = true
                                                if (swipeDownAction == "minimize_miniplayer" && slidingPlayerState != null) {
                                                    slidingPlayerState.onDragStart()
                                                }
                                            }
                                        }
                                    }

                                    if (isDraggingUp) {
                                        change.consume()
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    } else if (isDraggingDown) {
                                        change.consume()
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        if (swipeDownAction == "minimize_miniplayer") {
                                            if (slidingPlayerState != null) {
                                                slidingPlayerState.onDragDelta(dragAmount.y)
                                            }
                                        } else {
                                            val curFraction = playerState.portraitDragFraction ?: progress.value
                                            playerState.portraitDragFraction = applyLoadedState2DragDelta(curFraction, dragAmount.y, videoTravelPx)
                                        }
                                    }
                                }
                            }
                        }
                    } else Modifier
                )
        ) {
            videoSurface(Modifier.fillMaxSize())

            // State 2 YouTube Controls Overlay (fades in as p -> 1f)
            val p = playerState.portraitDragFraction ?: progress.value
            if (p > 0.05f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val liveP = playerState.portraitDragFraction ?: progress.value
                            alpha = ((liveP - 0.2f) / 0.8f).coerceIn(0f, 1f)
                        }
                ) {
                    state2Controls()
                }
            }
        }

        // 3. State 1 Morphe Fullscreen Controls (fades in as p -> 0f)
        // Fully restores the user's custom shortcuts, gesture controls, and Morphe chrome
        val pState1 = playerState.portraitDragFraction ?: progress.value
        if (pState1 < 0.95f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(if (playerState.panelOpen) 0.5f else 1.5f)
                    .graphicsLayer {
                        val liveP = playerState.portraitDragFraction ?: progress.value
                        alpha = ((0.8f - liveP) / 0.8f).coerceIn(0f, 1f)
                    }
            ) {
                state1Controls()
            }
        }

        // 4. State 2 Bottom Content (Feed, Action Carousel, Splitter Handle, Docked Sheets)
        // Laid out at the bottom of the video, translated off-screen based purely via GPU
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(feedHeightDp)
                .zIndex(2f)
                .graphicsLayer {
                    val p = playerState.portraitDragFraction ?: progress.value
                    val curHeightPx = (playerState.portraitVideoHeightDp?.let { with(density) { it.dp.toPx() } } ?: tallVideoHeightPx)
                        .coerceIn(minVideoHeightPx, tallVideoHeightPx)
                    val dockedTopOffsetPx = (curHeightPx - minVideoHeightPx).coerceAtLeast(0f)
                    val travelFromCollapsed = (feedHeightPx - dockedTopOffsetPx).coerceAtLeast(0f)
                    translationY = dockedTopOffsetPx + (1f - p) * travelFromCollapsed
                    alpha = ((p - 0.05f) / 0.95f).coerceIn(0f, 1f)
                }
                .nestedScroll(feedNestedScrollConnection)
        ) {
            bottomContent(Modifier.fillMaxSize())
        }
    }
}
