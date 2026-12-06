package com.freedom.player.feature.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.DoubleTapSeekOverlay
import com.freedom.player.core.ui.components.*
import com.freedom.player.core.data.StudioPillTheme
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Chrome overlaid on the shared video surface for portrait mode. State 1 (panel closed):
 * status/top bar, rotate + loop/speed/mute bubbles, chapter text, segmented progress bar,
 * 5-button transport row. State 2 (panel open, matches portrait.html exactly): video
 * shrinks to the top, 3 circle controls (prev/play/next) overlaid on it, a fullscreen
 * button, and a drag handle to collapse. The bottom sheet itself is PortraitBottomPanel,
 * rendered by PlayerScreen as a sibling region below the shrunk video.
 */
/**
 * Isolated leaf composable for elapsed time rendering in Portrait mode.
 * Scopes state.positionMs reads to this single text node to avoid recomposing parent rows/controls.
 */
// Position badges extracted into PortraitBottomControls.kt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PortraitVideoChrome(
    state: PlayerState,
    onBack: () -> Unit,
    onSwitchToLandscape: () -> Unit,
    latchedBars: PaddingValues,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    val colors = LocalFreedomColors.current

    var volumeLevel by remember { mutableStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    // Lives on PlayerState (not local remember) — shared across landscape/portrait and
    // persisted by PlayerScreen.kt so the next video remembers it. See PlayerState.kt.
    var volumeVisible by remember { mutableStateOf(false) }
    var brightnessVisible by remember { mutableStateOf(false) }
    var speedSwipeVisible by remember { mutableStateOf(false) }
    var speedSwipeValue by remember { mutableStateOf(state.playbackSpeed) }
    var seekOverlayVisible by remember { mutableStateOf(false) }
    var seekDeltaText by remember { mutableStateOf("") }
    var isSpeedHeld by remember { mutableStateOf(false) }
    // Actual measured header/bottom-controls heights, same reasoning as landscape's
    // matching fields — a fixed guessed dp value risks being wrong for the actual
    // screen (landscape's own fixed-guess attempt ate nearly the whole screen height
    // and broke tap-to-toggle almost entirely before being switched to real
    // measurement; applying that lesson here too rather than waiting to hit it).
    var headerHeightPx by remember { mutableStateOf(0) }
    var bottomControlsHeightPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current

    var doubleTapDirection by remember { mutableStateOf(0) } // -1 = backward, 1 = forward
    var doubleTapToken by remember { mutableStateOf(0) }
    var accumulatedSeekSeconds by remember { mutableStateOf(0) }

    LaunchedEffect(state.controlsVisible, state.isPlaying, state.threeDotMenuOpen, state.quickHeaderPanelOpen, state.bubbleGroupExpanded, state.userInteractionToken, state.controlsTimeoutSeconds, state.isScrubbing, state.isFilmstripGalleryOpen) {
        if (state.controlsVisible && state.isPlaying && !state.threeDotMenuOpen && !state.quickHeaderPanelOpen && !state.bubbleGroupExpanded && !state.isScrubbing && !state.isFilmstripGalleryOpen && state.controlsTimeoutSeconds > 0) {
            delay(state.controlsTimeoutSeconds * 1000L)
            if (!state.isScrubbing) {
                state.controlsVisible = false
            }
        }
    }
    LaunchedEffect(doubleTapToken) {
        if (doubleTapDirection != 0) {
            delay(700)
            doubleTapDirection = 0
            accumulatedSeekSeconds = 0
        }
    }
    LaunchedEffect(state.toastToken) {
        if (state.toastMessage != null) { delay(2000); state.toastMessage = null }
    }
    LaunchedEffect(state.controlsVisible) {
        if (!state.controlsVisible) {
            state.bubbleGroupExpanded = false
            state.quickHeaderPanelOpen = false
        }
    }

    // portrait.html has no lock feature of its own, but isLocked is shared PlayerState —
    // without this check, locking in landscape then rotating to portrait would silently
    // stop being honored (gestures/controls would work again despite isLocked staying true).
    if (state.isLocked) {
        // [PATCH-UI-COLOR-AUDIT] Wrapped UnlockIcon in translucent circular scrim for contrast over video
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.60f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                UnlockIcon(color = Color.White) {
                    state.triggerLockHaptic()
                    state.isLocked = false
                }
            }
        }
        return
    }

    val textShadowStyle = PlayerShadowTokens.TextShadow

    val portraitAnimMode = state.controlsAnimation.ifBlank { "fade" }
    val (portraitEnter, portraitExit) = when (portraitAnimMode) {
        "instant" -> Pair(EnterTransition.None, ExitTransition.None)
        "youtube_fade", "pop" -> Pair(
            fadeIn(tween(140, easing = androidx.compose.animation.core.CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f))),
            fadeOut(tween(300, easing = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0.0f, 1.0f, 1.0f)))
        )
        "dissolve" -> Pair(
            fadeIn(tween(400, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f))),
            fadeOut(tween(400, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)))
        )
        else -> Pair(
            fadeIn(tween(durationMillis = 260, easing = FastOutSlowInEasing)),
            fadeOut(tween(durationMillis = 260, easing = FastOutSlowInEasing))
        )
    }

    CompositionLocalProvider(LocalPlayerTextShadow provides textShadowStyle) {
        Box(modifier = Modifier.fillMaxSize()) {
        // Same design-choices.md rule as landscape (see PlayerScreenLandscape.kt's
        // matching comment): no touch gestures on the header/bottom-controls panels in
        // State 1 — only excluded while they're actually visible, and only in State 1
        // (State 2's drag pointerInput already fully disables itself via the
        // panelOpen return below, and its layout — circle controls + on-video progress
        // bar — isn't the same header/footer panel structure).
        val topExclusion = if (state.controlsVisible && headerHeightPx > 0) {
            with(density) { headerHeightPx.toDp() } + 40.dp // FloatingBubbles sits just below the header
        } else 0.dp
        val bottomExclusion = if (state.controlsVisible && bottomControlsHeightPx > 0) {
            with(density) { bottomControlsHeightPx.toDp() }
        } else 0.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topExclusion, bottom = bottomExclusion)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { state.controlsVisible = !state.controlsVisible },
                        onDoubleTap = { offset ->
                            val stepSec = state.doubleTapSeekSeconds
                            val seekMs = stepSec * 1000L
                            val newDirection = if (offset.x > size.width * 0.65f) {
                                1
                            } else if (offset.x < size.width * 0.35f) {
                                -1
                            } else {
                                if (state.doubleTapCenterPlayPause) {
                                    state.triggerSeekHaptic()
                                    state.togglePlay()
                                }
                                return@detectTapGestures
                            }

                            state.triggerSeekHaptic()
                            if (doubleTapDirection == newDirection) {
                                accumulatedSeekSeconds += stepSec
                            } else {
                                accumulatedSeekSeconds = stepSec
                            }
                            doubleTapDirection = newDirection
                            state.seekBy(if (newDirection > 0) seekMs else -seekMs)
                            doubleTapToken++
                        },
                        onPress = {
                            try {
                                tryAwaitRelease()
                            } finally {
                                if (isSpeedHeld) {
                                    isSpeedHeld = false
                                    MPVLib.setPropertyDouble("speed", state.playbackSpeed.toDouble())
                                }
                            }
                        },
                        onLongPress = { offset ->
                            if (offset.x > size.width * 0.5f) {
                                if (state.pressHold2x) {
                                    isSpeedHeld = true
                                    MPVLib.setPropertyDouble("speed", state.pressHoldSpeed.toDouble())
                                }
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    var dragMode = 0
                    var totalDx = 0f
                    var totalDy = 0f
                    var startPositionAtDragStart = 0L
                    var pendingSeekTargetMs = 0L
                    var volumeStartLevel = 0
                    var brightnessStartLevel = 0
                    var speedStartLevel = 1.0f
                    var wasPlayingBeforeSeek = false
                    var lastLiveSeekAtMs = 0L
                    val velocityTracker = VelocityTracker()
                    detectDragGestures(
                        onDragStart = {
                            if (isSpeedHeld) return@detectDragGestures
                            totalDx = 0f; totalDy = 0f; dragMode = 0
                            velocityTracker.resetTracking()
                            startPositionAtDragStart = state.positionMs
                            val baseVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            volumeLevel = if (baseVol >= maxVolume && state.enableVolumeBoost && state.softwareBoostVolume > 0) {
                                maxVolume + state.softwareBoostVolume
                            } else {
                                baseVol
                            }
                            volumeStartLevel = if (state.isCasting) state.tvVolumePercent else volumeLevel
                            brightnessStartLevel = Math.round((state.brightnessLevel / 100f) * 15).toInt().coerceIn(0, 15)
                            speedStartLevel = state.playbackSpeed
                        },
                        onDragEnd = {
                            if (isSpeedHeld) {
                                isSpeedHeld = false
                                MPVLib.setPropertyDouble("speed", state.playbackSpeed.toDouble())
                            }
                            if (dragMode == 1) {
                                state.seekToTimestamp(pendingSeekTargetMs, exact = true)
                                state.isScrubbing = false
                                if (wasPlayingBeforeSeek) {
                                    state.resumeFromScrub()
                                    wasPlayingBeforeSeek = false
                                }
                            } else if (dragMode == 5) {
                                val curFraction = state.portraitDragFraction ?: 0f
                                state.portraitDragFraction = null
                                val velocityY = velocityTracker.calculateVelocity().y
                                val flingThresholdPx = with(density) { 500.dp.toPx() }
                                val target = if (curFraction > 0.5f || velocityY < -flingThresholdPx) 1f else 0f
                                state.panelOpen = (target == 1f)
                            }
                            seekOverlayVisible = false; volumeVisible = false; brightnessVisible = false; speedSwipeVisible = false; dragMode = 0
                        },
                        onDragCancel = {
                            if (isSpeedHeld) {
                                isSpeedHeld = false
                                MPVLib.setPropertyDouble("speed", state.playbackSpeed.toDouble())
                            }
                            if (dragMode == 1) {
                                state.isScrubbing = false
                                if (wasPlayingBeforeSeek) {
                                    state.resumeFromScrub()
                                    wasPlayingBeforeSeek = false
                                }
                            } else if (dragMode == 5) {
                                state.portraitDragFraction = null
                                state.panelOpen = false
                            }
                            seekOverlayVisible = false; volumeVisible = false; brightnessVisible = false; speedSwipeVisible = false; dragMode = 0
                        }
                    ) { change, dragAmount ->
                        if (isSpeedHeld) return@detectDragGestures
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        totalDx += dragAmount.x
                        totalDy += dragAmount.y
                        // Zones: Brightness/Volume moved strictly to outer 14% screen edges so upward
                        // State 2 swipe across the center 72% never triggers brightness/volume by mistake.
                        if (dragMode == 0 && (abs(totalDx) > 12 || abs(totalDy) > 12)) {
                            val newMode = resolvePortraitDragMode(
                                xPx = change.position.x,
                                yPx = change.position.y,
                                widthPx = size.width.toFloat(),
                                heightPx = size.height.toFloat(),
                                totalDx = totalDx,
                                totalDy = totalDy,
                                enableSpeedSwipe = state.enableSpeedSwipe,
                                enableSeekSwipe = state.enableSeekSwipe,
                                enableVolumeSwipe = state.enableVolumeSwipe,
                                enableBrightnessSwipe = !state.isCasting && state.enableBrightnessSwipe
                            )
                            if (newMode == 1) {
                                state.isScrubbing = true
                                wasPlayingBeforeSeek = state.isPlaying
                                if (wasPlayingBeforeSeek) state.pauseForScrub()
                                lastLiveSeekAtMs = System.currentTimeMillis()
                            } else if (newMode == 5) {
                                state.portraitDragFraction = 0f
                            }
                            dragMode = newMode
                        }
                        when (dragMode) {
                            1 -> {
                                seekOverlayVisible = true
                                val durationSec = (state.durationMs / 1000.0).coerceAtLeast(1.0)
                                val fullSwipeSec = when {
                                    durationSec <= 30.0 -> durationSec
                                    durationSec <= 120.0 -> 30.0 + (durationSec - 30.0) * 0.33
                                    durationSec <= 600.0 -> 60.0 + (durationSec - 120.0) * 0.15
                                    durationSec <= 3600.0 -> 132.0 + (durationSec - 600.0) * 0.04
                                    else -> 252.0 + (durationSec - 3600.0) * 0.02
                                }
                                val screenWidth = size.width.coerceAtLeast(1).toFloat()
                                val deltaSec = ((totalDx / screenWidth) * fullSwipeSec).toLong()
                                val target = (startPositionAtDragStart + deltaSec * 1000L).coerceIn(0L, state.durationMs)
                                pendingSeekTargetMs = target
                                state.positionMs = target
                                seekDeltaText = (if (deltaSec >= 0) "+" else "") + "${deltaSec}s"
                                val now = System.currentTimeMillis()
                                val throttleMs = if (state.scrubbingEngine == "mpv" && state.mpvSeekPrecision == "fast") 45L else 90L
                                if (now - lastLiveSeekAtMs >= throttleMs) {
                                    lastLiveSeekAtMs = now
                                    state.seekToTimestamp(target, exact = false)
                                }
                            }
                            2 -> {
                                volumeVisible = true
                                // YouTube Morphe standard: 10dp per volume step (15 steps = 150dp travel, matching the exact 150dp slider height)
                                val volumeStepPx = with(density) { 10.dp.toPx() }
                                val deltaSteps = (-totalDy / volumeStepPx).toInt()
                                if (state.isCasting) {
                                    val deltaPercent = (-totalDy / with(density) { 1.5.dp.toPx() }).toInt()
                                    val tvVol = (volumeStartLevel + deltaPercent).coerceIn(0, 100)
                                    if (tvVol != state.tvVolumePercent) {
                                        state.triggerTickHaptic()
                                    }
                                    state.tvVolumePercent = tvVol
                                    state.onCastVolume?.invoke(tvVol / 100f)
                                } else {
                                    val totalSteps = if (state.enableVolumeBoost) maxVolume * 2 else maxVolume
                                    val newStep = (volumeStartLevel + deltaSteps).coerceIn(0, totalSteps)
                                    if (newStep != volumeLevel) {
                                        state.triggerTickHaptic()
                                    }
                                    volumeLevel = newStep
                                    if (newStep <= maxVolume) {
                                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newStep, 0)
                                        state.softwareBoostVolume = 0
                                        MPVLib.setPropertyDouble("volume", 100.0)
                                    } else {
                                        // Hardware volume pinned to maximum, software volume amplified from 100% to 200%
                                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVolume, 0)
                                        val boostStep = newStep - maxVolume
                                        state.softwareBoostVolume = boostStep
                                        val boostPercent = 100.0 + (boostStep.toDouble() / maxVolume.toDouble()) * 100.0
                                        MPVLib.setPropertyDouble("volume", boostPercent)
                                    }
                                }
                            }
                            3 -> {
                                brightnessVisible = true
                                // Approach A1 (MX Player & Morphe standard): 10dp per brightness step (15 steps = 150dp travel, exact 1:1 match with volume)
                                val brightnessStepPx = with(density) { 10.dp.toPx() }
                                val deltaSteps = (-totalDy / brightnessStepPx).toInt()
                                val newStep = (brightnessStartLevel + deltaSteps).coerceIn(0, 15)
                                val currentStep = Math.round((state.brightnessLevel / 100f) * 15).toInt().coerceIn(0, 15)
                                if (newStep != currentStep) {
                                    state.triggerTickHaptic()
                                    val newLevel = Math.round((newStep / 15f) * 100).toInt()
                                    state.brightnessLevel = newLevel
                                    activity?.window?.attributes = activity?.window?.attributes?.apply {
                                        screenBrightness = if (newStep == 0) {
                                            0.01f // Absolute low hardware brightness, never auto mode
                                        } else {
                                            (newStep / 15f).coerceIn(0.01f, 1f)
                                        }
                                    }
                                }
                            }
                            4 -> {
                                speedSwipeVisible = true
                                val speedSensitivity = size.width * 0.5f
                                val fraction = (totalDx / speedSensitivity).coerceIn(-1f, 1f)
                                val target = (speedStartLevel + fraction * 2.0f).coerceIn(0.25f, 3.0f)
                                val steppedSpeed = (Math.round(target * 4f) / 4f).coerceIn(0.25f, 3.0f)
                                if (steppedSpeed != state.playbackSpeed) {
                                    state.playbackSpeed = steppedSpeed
                                    MPVLib.setPropertyDouble("speed", steppedSpeed.toDouble())
                                }
                                speedSwipeValue = steppedSpeed
                            }
                            5 -> {
                                // 1:1 tracking swipe up from State 1 towards State 2
                                val travel = if (state.portraitVideoTravelPx > 50f) state.portraitVideoTravelPx else (size.height * 0.35f)
                                val curFraction = state.portraitDragFraction ?: 0f
                                val deltaFraction = -dragAmount.y / travel
                                state.portraitDragFraction = (curFraction + deltaFraction).coerceIn(0f, 1f)
                            }
                        }
                    }
                }
        )

        val currentBrightnessStep = Math.round((state.brightnessLevel / 100f) * 15).toInt().coerceIn(0, 15)
        val effectiveBrightnessFraction = (currentBrightnessStep / 15f).coerceIn(0f, 1f)
        val effectiveBrightnessDisplay = "$currentBrightnessStep"

        val effectiveVolFraction = if (state.isCasting) {
            state.tvVolumePercent / 100f
        } else {
            val totalSteps = if (state.enableVolumeBoost) maxVolume * 2 else maxVolume
            (volumeLevel.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
        }
        val compactVolDisplay = if (state.isCasting) {
            "TV"
        } else if (volumeLevel > maxVolume) {
            val boostPercent = Math.round(100f + ((volumeLevel - maxVolume).toFloat() / maxVolume.toFloat()) * 100f).toInt()
            "$boostPercent%"
        } else {
            "$volumeLevel"
        }

        // Dedicated State 1 Edge Swipe HUDs (decoupled from Landscape swipeOverlayStyle):
        // Swiping Right edge (Volume) renders Slim Cinema Glass capsule on the Left screen edge;
        // Swiping Left edge (Brightness) renders Slim Cinema Glass capsule on the Right screen edge.
        PortraitEdgeSwipeHud(
            isVisible = volumeVisible,
            type = SwipeHudType.VOLUME,
            fraction = effectiveVolFraction,
            displayValue = compactVolDisplay,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp)
        )
        PortraitEdgeSwipeHud(
            isVisible = brightnessVisible,
            type = SwipeHudType.BRIGHTNESS,
            fraction = effectiveBrightnessFraction,
            displayValue = effectiveBrightnessDisplay,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp)
        )

        // Speed swipe pill stays cleanly in the upper dark letterbox band above center video
        if (speedSwipeVisible) {
            val speedFraction = (speedSwipeValue - 0.25f) / (3.0f - 0.25f)
            PortraitEdgeSpeedHud(
                isVisible = true,
                fraction = speedFraction,
                displayValue = "${speedSwipeValue}x",
                modifier = Modifier.align(BiasAlignment(0f, -0.60f))
            )
        }

        // YouTube/MX-style pill: soft dark rounded scrim behind every center OSD message.
        // Lifted higher vertically (-0.60f / ~20% from top) to keep center canvas unobstructed.
        // YouTube double-tap seek ripple overlay (Option A: Inward half-moon arc & chevrons)
        if (state.doubleTapSeekAnimation) {
            DoubleTapSeekOverlay(
                visible = doubleTapDirection != 0,
                direction = doubleTapDirection,
                seekSeconds = if (accumulatedSeekSeconds > 0) accumulatedSeekSeconds else state.doubleTapSeekSeconds
            )
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = BiasAlignment(0f, -0.60f)) {
            when {
                state.toastMessage != null -> OsdPill { BasicText(state.toastMessage!!, style = TextStyle(color = Color.White, fontSize = 14.sp)) }
                seekOverlayVisible -> OsdPill { BasicText("[$seekDeltaText]", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)) }
                isSpeedHeld -> OsdPill { BasicText("▶▶ 2x", style = TextStyle(color = Color.White, fontSize = 12.sp)) }
                doubleTapDirection != 0 && !state.doubleTapSeekAnimation -> OsdPill {
                    val sec = if (accumulatedSeekSeconds > 0) accumulatedSeekSeconds else state.doubleTapSeekSeconds
                    BasicText(
                        if (doubleTapDirection < 0) "◀◀ -${sec}s" else "+${sec}s ▶▶",
                        style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }

        // Bottom seekbar displayed during a horizontal swipe-seek scrubbing gesture (flush to very bottom of screen)
        AnimatedVisibility(
            visible = seekOverlayVisible && !state.controlsVisible,
            enter = fadeIn(animationSpec = tween(150)),
            exit = fadeOut(animationSpec = tween(300)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val seekFrac = if (state.durationMs > 0) state.positionMs.toFloat() / state.durationMs else 0f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PortraitPositionText(
                    state,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        shadow = LocalPlayerTextShadow.current
                    )
                )
                PortraitCapsuleScrubber(
                    progress = seekFrac.coerceIn(0f, 1f),
                    onSeek = {},
                    chapterBoundaries = if (state.enableChaptersInSeekbar) state.chapterBoundaryFractions else emptyList(),
                    bookmarkFractions = state.bookmarkFractions,
                    interactive = false,
                    barContainerHeight = 14.dp,
                    modifier = Modifier.weight(1f)
                )
                BasicText(
                    text = formatClockShort(state.durationMs),
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        shadow = LocalPlayerTextShadow.current
                    )
                )
            }
        }

        // ---- State 1: full chrome ---- YouTube-style plain opacity cross-fade, no
        // movement/spring — see PlayerScreenLandscape.kt's matching change for why.
        AnimatedVisibility(
                visible = state.controlsVisible && !state.isFilmstripGalleryOpen,
                modifier = Modifier.align(Alignment.TopCenter).onGloballyPositioned { headerHeightPx = it.size.height },
                enter = portraitEnter,
                exit = portraitExit
            ) {
                PortraitTopBar(
                    state = state,
                    onBack = onBack,
                    latchedBars = latchedBars,
                    onOpenSettings = onOpenSettings,
                    onRotate = onSwitchToLandscape
                )
            }
            // Cinema Glass Quick Actions Pill Bar (active when quickActionsStyle == "bubbles")
            AnimatedVisibility(
                visible = state.controlsVisible && !state.isFilmstripGalleryOpen && (state.quickActionsStyle == "bubbles"),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = latchedBars.calculateTopPadding())
                    .padding(top = 56.dp, start = 14.dp, end = 14.dp),
                enter = portraitEnter,
                exit = portraitExit
            ) {
                val speedActive = state.playbackSpeed != 1f
                Row(
                    modifier = Modifier
                        .cinemaGlassCapsule()
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (speedActive) colors.playerAccent.copy(alpha = 0.26f)
                                else Color.White.copy(alpha = 0.10f)
                            )
                            .combinedClickable(
                                onClick = { state.cycleSpeed(); state.showToast("Speed: ${state.playbackSpeed}x") },
                                onLongClick = { state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.SPEED) }
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "${state.playbackSpeed}x",
                            style = TextStyle(
                                color = if (speedActive) colors.playerAccent else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    AnimatedVisibility(visible = state.bubbleGroupExpanded) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val loopActive = state.loopState != LoopState.OFF
                            LoopIcon(
                                state = state.loopState,
                                size = 17.dp,
                                color = if (loopActive) colors.playerAccent else Color.White.copy(alpha = 0.85f),
                                onClick = { state.cycleLoop(); state.showToast("Loop: ${state.loopState}") },
                                onLongClick = { state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.REPEAT) }
                            )
                            MuteSpeakerIcon(
                                isMuted = state.isMuted,
                                size = 17.dp,
                                color = if (state.isMuted) colors.playerAccent else Color.White.copy(alpha = 0.85f),
                                onClick = { state.toggleMute(); state.showToast(if (state.isMuted) "Muted" else "Unmuted") },
                                onLongClick = { state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.AUDIO_TRACKS) }
                            )
                            val eqActive = state.equalizerPreset != "Flat"
                            EqualizerIcon(
                                size = 17.dp,
                                color = if (eqActive) colors.playerAccent else Color.White.copy(alpha = 0.85f),
                                onClick = { state.cycleEqualizer() },
                                onLongClick = { state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.AUDIO_EQUALIZER) }
                            )
                            val bgActive = state.backgroundPlay
                            BackgroundPlayIcon(
                                active = bgActive,
                                size = 17.dp,
                                color = if (bgActive) colors.playerAccent else Color.White.copy(alpha = 0.85f),
                                onClick = { state.toggleBackgroundPlay() },
                                onLongClick = { state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.CAT_AUDIO_SUBTITLES) }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable { state.bubbleGroupExpanded = !state.bubbleGroupExpanded },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = if (state.bubbleGroupExpanded) "‹" else "›",
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = state.controlsVisible && !state.isFilmstripGalleryOpen,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onGloballyPositioned {
                        bottomControlsHeightPx = it.size.height
                        state.bottomControlsHeightPx = it.size.height
                    },
                enter = portraitEnter,
                exit = portraitExit
            ) {
                PortraitBottomControls(state = state, onSwitchToLandscape = onSwitchToLandscape, latchedBars = latchedBars)
            }

        // Header icon selectors pause the video and appear as a centered card, same as
        // landscape — placed here at the top level (not inside PortraitTopBar) so the
        // scrim's fillMaxSize actually resolves against the whole screen instead of just
        // the top bar's own wrap-content bounds.
        if (state.showHwDecodeMenu) {
            CenteredOverlayCard(onDismiss = { state.showHwDecodeMenu = false; state.resumeFromOverlay() }) {
                HwDecodeSelector(state = state)
            }
        }


        }
    }
}

private const val PORTRAIT_EDGE_GESTURE_FRACTION = 0.14f

/**
 * Resolves State 1 portrait drag mode:
 * - Brightness & Volume are confined to the outer 14% side edges so upward drags across
 *   the center 72% cleanly trigger State 2 without accidental brightness/volume activation.
 */
internal fun resolvePortraitDragMode(
    xPx: Float,
    yPx: Float,
    widthPx: Float,
    heightPx: Float,
    totalDx: Float,
    totalDy: Float,
    enableSpeedSwipe: Boolean,
    enableSeekSwipe: Boolean,
    enableVolumeSwipe: Boolean,
    enableBrightnessSwipe: Boolean
): Int {
    val isTopZone = yPx < heightPx * 0.28f
    val isBottomZone = yPx > heightPx * 0.60f
    return when {
        enableSpeedSwipe && isTopZone && abs(totalDx) > abs(totalDy) -> 4
        abs(totalDx) > abs(totalDy) * 1.5f -> if (enableSeekSwipe) 1 else 0
        xPx > widthPx * (1f - PORTRAIT_EDGE_GESTURE_FRACTION) -> if (enableVolumeSwipe) 2 else 0
        xPx < widthPx * PORTRAIT_EDGE_GESTURE_FRACTION -> if (enableBrightnessSwipe) 3 else 0
        isBottomZone && totalDy < -14f && abs(totalDy) > abs(totalDx) -> 5
        else -> 0
    }
}

// PortraitTopBar extracted into PortraitTopBar.kt

// Deconstructed into modular units:
// - PortraitTopBar.kt (Header bar, quick actions strip, aspect ratio, overflow menu)
// - PortraitBottomControls.kt (Seekbar, transport controls, position badges, permanent progress bar)
// - PortraitBottomPanel.kt (Chapters, bookmarks, tabs, sheet drag handle)
