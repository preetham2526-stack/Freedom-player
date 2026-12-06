package com.freedom.player.feature.player.miniplayer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.components.PauseIcon
import com.freedom.player.core.ui.components.PlayIcon
import com.freedom.player.core.ui.components.cleanDisplayTitle
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Clean NewPipe-Style 1D Vertical Sliding Sheet Player Host.
 *
 * Architecture Invariants:
 * 1. 1-Axis Translation: The entire player panel translates vertically along Y (translationY).
 *    Zero 2D matrix scaling, zero layout recreation, zero tearing.
 * 2. Dynamic Bottom Docking:
 *    - If bottom ribbon bar (tabs: Local Media, Network Storage, Recent, Settings) is visible:
 *      docks directly above the bottom ribbon bar.
 *    - If bottom ribbon bar is not visible:
 *      docks directly above the system navigation bar.
 * 3. 100% Touch Passthrough when Collapsed:
 *    When collapsed (p >= 0.95f), the container height is clamped to 64dp at the bottom,
 *    so 100% of the screen above the miniplayer is physically empty and interactive.
 * 4. Tap & Swipe Gestures:
 *    - Tap anywhere on docked miniplayer -> expands to full player.
 *    - Swipe UP on docked miniplayer -> expands to full player.
 *    - Swipe HORIZONTAL on docked miniplayer -> slides off-screen and stops playback.
 * 5. Dimming Scrim:
 *    Smoothly dims the underlying browse feed as the player expands, fading out completely
 *    as it collapses into the miniplayer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewPipeSlidingPlayerHost(
    state: SlidingPlayerState,
    videoTitle: String,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlay: () -> Unit,
    onDismiss: () -> Unit,
    onExpand: () -> Unit = {},
    isBottomNavVisible: Boolean = true,
    bottomNavHeightDp: Dp = 56.dp,
    miniThumbnailContent: @Composable () -> Unit,
    baseContent: @Composable () -> Unit,
    playerContent: @Composable (slideProgress: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWidthPx = constraints.maxWidth.toFloat()
        val screenHeightPx = constraints.maxHeight.toFloat()
        val isLandscape = screenWidthPx > screenHeightPx

        val navBarBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
        val bottomRibbonHeightPx = if (isBottomNavVisible) with(density) { bottomNavHeightDp.toPx() } else 0f
        val totalBottomOffsetPx = navBarBottomPx + bottomRibbonHeightPx

        val miniPlayerHeightDp = 64.dp
        val miniPlayerHeightPx = with(density) { miniPlayerHeightDp.toPx() }
        val miniVideoWidthPx = miniPlayerHeightPx * 16f / 9f
        val miniVideoWidthDp = with(density) { miniVideoWidthPx.toDp() }

        // Docking coordinate:
        // When bottom ribbon bar is present: docks directly above the ribbon bar!
        // When bottom ribbon bar is absent: docks directly above the system navbar!
        val yCollapsed = (screenHeightPx - totalBottomOffsetPx - miniPlayerHeightPx).coerceAtLeast(0f)

        SideEffect {
            state.updateDimensions(yCollapsed, screenWidthPx)
        }

        // Layer 0: Underlying Browse Feed (BrowserScreenV2)
        // Permanently mounted and interactive
        Box(modifier = Modifier.fillMaxSize()) {
            baseContent()
        }

        // Layer 1: Sliding Player Sheet (active when video is loaded / playing)
        if (state.stage != SlidingPlayerStage.HIDDEN) {
            val velocityTracker = remember { VelocityTracker() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(10f)
            ) {
                // Backing Dimming Scrim & Touch Shield:
                // Solid black when expanded (p = 0.0), fades out as p -> 1.0.
                // Consumes clicks when expanded to shield Layer 0 (underlying browser feed & bottom nav) completely.
                if (state.progress < 0.98f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = if (isLandscape) 1f else (1f - state.progress * 1.5f).coerceIn(0f, 1f)
                            }
                            .background(Color.Black)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    )
                }

                // The Sliding Player Container:
                // Positioned in layout coordinates via placement-phase offset BEFORE height & clipToBounds,
                // so the 64dp clip rect sits at yCollapsed (directly above the bottom ribbon) instead of
                // clipping the translated miniplayer at y = 0.
                // When collapsed and idle, height is clamped to 64dp at yCollapsed, so both the browse
                // feed above and the bottom ribbon below remain 100% interactive.
                // During dragging or when expanded, container has full height so playerContent slides smoothly.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            val yPx = if (isLandscape) 0 else (state.progress * yCollapsed).roundToInt()
                            val xPx = if (!isLandscape && state.progress >= 0.95f) state.currentDismissX.roundToInt() else 0
                            IntOffset(xPx, yPx)
                        }
                        .fillMaxWidth()
                        .height(
                            if (isLandscape) with(density) { screenHeightPx.toDp() }
                            else if (state.isCollapsed && !state.isDragging) miniPlayerHeightDp
                            else with(density) { screenHeightPx.toDp() }
                        )
                        .clipToBounds()
                ) {
                    // Full Video Player View: ALWAYS mounted with invariant screen height to prevent
                    // SurfaceView buffer resizing / layout thrashing when docked into miniplayer.
                    // When collapsed and idle (alpha == 0f), shift off-screen in placement phase so
                    // its invariant requiredHeight(screenHeight) bounds cannot intercept touches on
                    // Layer 0 (browse feed above or bottom ribbon below).
                    Box(
                        modifier = Modifier
                            .offset {
                                val offscreenX = if (!isLandscape && state.isCollapsed && !state.isDragging) {
                                    (screenWidthPx * 2f).roundToInt()
                                } else 0
                                IntOffset(offscreenX, 0)
                            }
                            .fillMaxWidth()
                            .requiredHeight(with(density) { screenHeightPx.toDp() })
                            .graphicsLayer {
                                // Fade out full player controls during collapse
                                alpha = if (isLandscape) 1f else (1f - (state.progress - 0.40f) / 0.50f).coerceIn(0f, 1f)
                            }
                    ) {
                        playerContent(state.progress)
                    }

                    // Docked Miniplayer Bar (Top 64dp of sheet):
                    // Fades into view as sheet collapses (progress > 0.40f).
                    // Must stay mounted during drags so pointerInput is never cancelled mid-gesture!
                    if (!isLandscape && (state.progress > 0.05f || state.isDragging)) {
                        val miniAlpha = ((state.progress - 0.50f) / 0.40f).coerceIn(0f, 1f)
                        val viewConfiguration = LocalViewConfiguration.current

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(miniPlayerHeightDp)
                                .graphicsLayer {
                                    alpha = miniAlpha
                                }
                                .background(Color(0xFF212121))
                                .border(0.5.dp, Color.White.copy(alpha = 0.12f))
                                .pointerInput(Unit) {
                                    val touchSlop = viewConfiguration.touchSlop
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        if (state.progress <= 0.05f && !state.isDragging) {
                                            return@awaitEachGesture
                                        }

                                        velocityTracker.resetTracking()
                                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                                        var isDragging = false
                                        var isHorizontal = false
                                        var totalDx = 0f
                                        var totalDy = 0f

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }

                                            if (change == null || !change.pressed) {
                                                if (isDragging) {
                                                    if (isHorizontal) {
                                                        val velocityX = velocityTracker.calculateVelocity().x
                                                        state.onHorizontalDragEnd(velocityX)
                                                    } else {
                                                        val velocityY = velocityTracker.calculateVelocity().y
                                                        if (velocityY < -200f || state.progress < 0.70f) {
                                                            onExpand()
                                                            state.expand(initialVelocity = velocityY / yCollapsed.coerceAtLeast(100f))
                                                        } else {
                                                            state.collapse()
                                                        }
                                                    }
                                                } else if (change != null && !change.isConsumed) {
                                                    change.consume()
                                                    onExpand()
                                                    state.expand()
                                                }
                                                break
                                            }

                                            val dragAmount = change.position - change.previousPosition
                                            totalDx += dragAmount.x
                                            totalDy += dragAmount.y

                                            if (!isDragging) {
                                                if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                                                    isDragging = true
                                                    isHorizontal = abs(totalDx) > abs(totalDy)
                                                    if (isHorizontal) {
                                                        state.onHorizontalDragStart()
                                                    } else {
                                                        onExpand()
                                                        state.onDragStart()
                                                    }
                                                }
                                            }

                                            if (isDragging) {
                                                change.consume()
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)

                                                if (isHorizontal) {
                                                    state.onHorizontalDragDelta(dragAmount.x)
                                                } else {
                                                    state.onDragDelta(dragAmount.y)
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 16:9 Mini Video Thumbnail / Preview on left
                                Box(
                                    modifier = Modifier
                                        .width(miniVideoWidthDp)
                                        .fillMaxHeight()
                                        .background(Color.Black),
                                    contentAlignment = Alignment.Center
                                ) {
                                    miniThumbnailContent()
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                // Video Title
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    BasicText(
                                        text = cleanDisplayTitle(videoTitle),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }

                                // Action Controls: Play/Pause and Close [ ✕ ]
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Play / Pause Toggle
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                if (state.progress >= 0.80f) {
                                                    onTogglePlay()
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isPlaying) {
                                            PauseIcon(color = Color.White, size = 18.dp)
                                        } else {
                                            PlayIcon(color = Color.White, size = 18.dp)
                                        }
                                    }

                                    // Close Button [ ✕ ]
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                if (state.progress >= 0.80f) {
                                                    state.dismiss()
                                                    onDismiss()
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.ic_m3_close),
                                            contentDescription = "Close",
                                            colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.85f)),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }

                            // Hairline Red Progress Bar at the very bottom edge of miniplayer ribbon
                            val progressFraction = if (durationMs > 0) {
                                (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            } else 0f

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(Color.White.copy(alpha = 0.15f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fraction = progressFraction)
                                        .background(Color(0xFFFF0000))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
