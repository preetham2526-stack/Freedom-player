package com.freedom.player.feature.player

import com.freedom.player.core.ui.R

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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import com.freedom.player.core.ui.components.DoubleTapSeekOverlay
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Chrome overlaid on top of the shared video surface for landscape mode — faithful
 * recreation of mockup.html's top bar, floating bubble group (loop/speed/mute/
 * background/PiP), volume/brightness swipe sliders, segmented chapter progress bar with
 * bookmark pins, bottom transport controls, bookmark-creation dialog, and the Cast
 * button (now wired to real FCast discovery/casting instead of being hidden). Edit Mode
 * (drag-to-rearrange) is a later phase.
 */
// Cached static gradients to eliminate per-frame Shader object allocations during OSD rendering
private val TopShadeBrush = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent))
private val BottomShadeBrush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)))
private val RightNavShadeBrush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
private val LeftNavShadeBrush = Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent))
// PlayerPositionText extracted into LandscapeBottomSection.kt

@Composable
fun LandscapeVideoChrome(
    state: PlayerState,
    onBack: () -> Unit,
    onSwitchToPortrait: () -> Unit,
    onAddBookmark: (String) -> Unit,
    latchedBars: PaddingValues,
    fullWidthDp: Float? = null,
    onOpenSettings: () -> Unit = {},
    onSaveCustomLayout: (com.freedom.player.core.data.CustomGridLayout) -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    val colors = LocalFreedomColors.current

    var volumeLevel by remember { mutableStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    // Lives on PlayerState (not local remember) — shared across landscape/portrait and
    // persisted by PlayerScreen.kt so the next video remembers it. See PlayerState.kt.
    // Actual measured header/footer heights (via onGloballyPositioned below), used to
    // exclude those regions from the gesture-detecting Box. A first attempt used fixed
    // guessed dp values (130/200) which, on this device's ~360dp landscape height, ate
    // nearly the ENTIRE screen and broke tap-to-toggle almost completely — measuring
    // the real rendered size avoids ever guessing wrong regardless of screen size.
    var headerHeightPx by remember { mutableStateOf(0) }
    var footerHeightPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    var volumeVisible by remember { mutableStateOf(false) }
    var brightnessVisible by remember { mutableStateOf(false) }
    var speedSwipeVisible by remember { mutableStateOf(false) }
    var speedSwipeValue by remember { mutableStateOf(state.playbackSpeed) }
    var seekOverlayVisible by remember { mutableStateOf(false) }
    var seekDeltaText by remember { mutableStateOf("") }
    var seekFraction by remember { mutableStateOf(0f) }
    var isSpeedHeld by remember { mutableStateOf(false) }
    var isReverseHeld by remember { mutableStateOf(false) }
    var isHoldActiveThisTouch by remember { mutableStateOf(false) }
    var wasPlayingBeforeReverse by remember { mutableStateOf(true) }
    var doubleTapDirection by remember { mutableStateOf(0) } // -1 = backward, 1 = forward
    var doubleTapToken by remember { mutableStateOf(0) }
    var accumulatedSeekSeconds by remember { mutableStateOf(0) }

    val isSidePanelOpen = state.threeDotMenuOpen || state.isLandscapeSidebarOpen
    LaunchedEffect(state.threeDotMenuOpen, state.isLandscapeSidebarOpen) {
        if (state.threeDotMenuOpen || state.isLandscapeSidebarOpen) {
            state.controlsVisible = false
        }
    }
    LaunchedEffect(
        state.controlsVisible,
        state.isPlaying,
        state.isLocked,
        state.threeDotMenuOpen,
        state.isLandscapeSidebarOpen,
        state.showAspectDialog,
        state.quickHeaderPanelOpen,
        state.bubbleGroupExpanded,
        state.userInteractionToken,
        state.controlsTimeoutSeconds,
        state.isEditMode,
        state.isScrubbing,
        state.isFilmstripGalleryOpen
    ) {
        val effectiveTimeout = if (state.controlsTimeoutSeconds > 0) state.controlsTimeoutSeconds else if (isSidePanelOpen) 3 else 0
        val canTimeout = state.controlsVisible &&
            !state.isLocked &&
            !state.showAspectDialog &&
            !state.quickHeaderPanelOpen &&
            !state.bubbleGroupExpanded &&
            !state.isEditMode &&
            !state.isScrubbing &&
            !state.isFilmstripGalleryOpen &&
            effectiveTimeout > 0 &&
            (state.isPlaying || isSidePanelOpen)

        if (canTimeout) {
            delay(effectiveTimeout * 1000L)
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
    var hasEverReversed by remember { mutableStateOf(false) }
    var previousHwdecBeforeReverse by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(isReverseHeld) {
        if (isReverseHeld) {
            hasEverReversed = true
            wasPlayingBeforeReverse = state.isPlaying
            // Dynamically switch hwdec: MediaCodec (hardware) cannot decode backwards and crashes.
            // Switch to software decoding ("no") so libmpv can safely decode frames in reverse.
            val currentHwdec = MPVLib.getPropertyString("hwdec") ?: "auto"
            previousHwdecBeforeReverse = currentHwdec
            if (currentHwdec != "no") {
                MPVLib.setPropertyString("hwdec", "no")
            }
            MPVLib.setPropertyString("play-direction", "backward")
            MPVLib.setPropertyString("play-dir", "backward")
            if (!state.isPlaying) MPVLib.setPropertyString("pause", "no")
        } else if (hasEverReversed) {
            val rawPos = MPVLib.getPropertyDouble("time-pos")
            val currentPosSec = if (rawPos != null && !rawPos.isNaN() && !rawPos.isInfinite()) {
                rawPos.coerceAtLeast(0.0)
            } else {
                (state.positionMs / 1000.0).coerceAtLeast(0.0)
            }
            val currentPosMs = (currentPosSec * 1000.0).toLong()

            MPVLib.setPropertyString("play-direction", "forward")
            MPVLib.setPropertyString("play-dir", "forward")

            // Restore original hardware decoding profile (Option B)
            previousHwdecBeforeReverse?.let { prevHwdec ->
                if (prevHwdec != "no") {
                    MPVLib.setPropertyString("hwdec", prevHwdec)
                }
            }
            // Explicitly seek to the reverse release position so hardware decoder re-syncs here instead of offset 0
            MPVLib.command(arrayOf("seek", currentPosSec.toString(), "absolute+exact"))
            state.positionMs = currentPosMs
            MPVLib.setPropertyString("pause", if (wasPlayingBeforeReverse) "no" else "yes")
        }
    }
    LaunchedEffect(isReverseHeld, state.positionMs) {
        if (isReverseHeld && state.positionMs <= 150L) {
            // Stop reverse when reaching start of stream to prevent native decoder underrun
            MPVLib.setPropertyString("pause", "yes")
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (isSpeedHeld) {
                MPVLib.setPropertyDouble("speed", state.playbackSpeed.toDouble())
            }
            if (hasEverReversed) {
                MPVLib.setPropertyString("play-direction", "forward")
                MPVLib.setPropertyString("play-dir", "forward")
                previousHwdecBeforeReverse?.let { MPVLib.setPropertyString("hwdec", it) }
            }
        }
    }
    // Floating bubble group (loop/speed/mute/etc.) didn't collapse itself when the rest
    // of the chrome auto-hid — it just sat there expanded, the only thing still visible.
    LaunchedEffect(state.controlsVisible) {
        if (!state.controlsVisible) {
            state.bubbleGroupExpanded = false
            state.quickHeaderPanelOpen = false
        }
    }
    LaunchedEffect(state.toastToken) {
        if (state.toastMessage != null) {
            delay(2000)
            state.toastMessage = null
        }
    }

    if (state.isLocked) {
        // "Unlock icon in left corner when locked, all other controls hidden" per
        // design-choices.md — not centered, despite both the prior build and the
        // Compose UI prototype agreeing on centered (the doc's text wins).
        // [PATCH-UI-COLOR-AUDIT] Wrapped UnlockIcon in translucent circular scrim for contrast over video
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.BottomStart) {
            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(44.dp)
                    .background(Color.Black.copy(alpha = 0.60f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                    .clip(CircleShape)
                    .clickable {
                        state.triggerLockHaptic()
                        state.isLocked = false
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_m3_lock_open),
                    contentDescription = "Unlock",
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        return
    }

    val studioConfig = state.customStudioLayout ?: com.freedom.player.core.data.StudioTemplates.starterForPreset(state.activePresetName)
    val textShadowStyle = if (studioConfig.enableTextShadow) PlayerShadowTokens.TextShadow else null
    val effectiveProgressBarStyle = studioConfig.progressBarStyle.takeIf { it.isNotBlank() } ?: state.progressBarStyle
    val effectiveProgressBarThickness = studioConfig.progressBarThickness.takeIf { it.isNotBlank() } ?: state.progressBarThickness
    val effectiveProgressBarColor = studioConfig.progressBarColorHex.takeIf { it.isNotBlank() } ?: state.progressBarColor
    val effectiveProgressBarPinStyle = studioConfig.progressBarPinStyle.takeIf { it.isNotBlank() } ?: state.progressBarPinStyle
    val effectiveProgressBarPinSize = studioConfig.progressBarPinSize.takeIf { it.isNotBlank() } ?: state.progressBarPinSize
    val effectiveProgressBarPinExcitedSize = studioConfig.progressBarPinExcitedSize.takeIf { it.isNotBlank() } ?: state.progressBarPinExcitedSize
    val effectiveProgressBarPinColor = studioConfig.progressBarPinColorHex.takeIf { it.isNotBlank() } ?: state.progressBarPinColor
    val effectiveProgressBarCapsuleHousing = studioConfig.progressBarCapsuleHousing.takeIf { it.isNotBlank() } ?: state.progressBarCapsuleHousing

    CompositionLocalProvider(
        LocalPlayerTextShadow provides textShadowStyle,
        LocalPlayerIconShadow provides studioConfig.enableIconShadow
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        // Ambient Glow (Landscape-only static Bias Light, bounded to black bars)
        RenderStudioAmbientGlowIfEnabled(
            config = studioConfig,
            controlsVisible = state.controlsVisible,
            aspectMode = state.aspectMode,
            videoAspectRatio = state.videoAspectRatio,
            videoZoom = state.videoZoom,
            mpvOsdWidthPx = state.mpvOsdWidthPx,
            mpvOsdHeightPx = state.mpvOsdHeightPx,
            mpvMarginLeftPx = state.mpvMarginLeftPx,
            mpvMarginRightPx = state.mpvMarginRightPx,
            mpvMarginTopPx = state.mpvMarginTopPx,
            mpvMarginBottomPx = state.mpvMarginBottomPx,
            fullWidthDp = fullWidthDp
        )

        // ---- Gesture layer: tap to show/hide, drag to seek/volume/brightness, long-press-right-half for 2x speed ----
        // design-choices.md: no touch gestures on the header/footer panels (the
        // progress bar is the one exception, but it already has its own separate
        // onSeek drag handling in FreedomProgressBar, unaffected by this) — this Box
        // used to be full-screen underneath the header/footer regardless of whether
        // they were showing, so a swipe starting on/across a header icon or the
        // footer's button row got claimed as a seek/volume/brightness gesture instead
        // of just being chrome. Insetting it away from those regions while they're
        // actually visible (nothing to exclude while the chrome is auto-hidden) fixes
        // that without touching the header/footer composables themselves. Approximate
        // fixed heights rather than exact measurement — both are static-content rows
        // with no user-resizable text, so this doesn't drift.
        // +8dp buffer on top for FloatingBubbles, which sits just below the header and
        // isn't part of the measured header height itself (see its own AnimatedVisibility
        // further down) — small on purpose, most of its width is only over the header's
        // own left portion anyway, this just softens the exact boundary a little.
        val topExclusion = if (state.controlsVisible && headerHeightPx > 0) {
            with(density) { headerHeightPx.toDp() } + 48.dp
        } else 0.dp
        val bottomExclusion = if (state.controlsVisible && footerHeightPx > 0) {
            with(density) { footerHeightPx.toDp() }
        } else 0.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                // WindowInsets.systemGestures was tried here to exclude the real
                // OS gesture-reveal region from this Box's bounds, but on this device
                // (Samsung One UI) it reports a far larger region than expected —
                // likely tied to its own edge-panel gesture handling — which shrank
                // this Box down to almost nothing and broke plain tap-to-hide entirely
                // (only the timeout-based hide still worked, nothing driven by this
                // pointerInput did). Reverted to a small fixed horizontal margin
                // instead — less semantically precise than the real inset, but
                // predictable across devices instead of trusting an OEM-dependent
                // value that can be wildly oversized.
                .padding(horizontal = 24.dp)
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
                            isHoldActiveThisTouch = false
                            try {
                                tryAwaitRelease()
                            } finally {
                                if (isSpeedHeld) {
                                    isSpeedHeld = false
                                    MPVLib.setPropertyDouble("speed", state.playbackSpeed.toDouble())
                                }
                                isReverseHeld = false
                                isHoldActiveThisTouch = false
                            }
                        },
                        onLongPress = { offset ->
                            isHoldActiveThisTouch = true
                            if (offset.x > size.width * 0.5f) {
                                if (state.pressHold2x) {
                                    isSpeedHeld = true
                                    MPVLib.setPropertyDouble("speed", state.pressHoldSpeed.toDouble())
                                }
                            } else {
                                isReverseHeld = true
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    var dragMode = 0 // 1=seek, 2=volume, 3=brightness, 4=speed
                    var totalDx = 0f
                    var totalDy = 0f
                    var startPositionAtDragStart = 0L
                    var volumeStartLevel = 0
                    var brightnessStartLevel = 0
                    var speedStartLevel = 1.0f
                    var pendingSeekTargetMs = 0L
                    var wasPlayingBeforeSeek = false
                    var lastLiveSeekAtMs = 0L
                    // In landscape the hidden nav bar lives as a vertical strip on one
                    // edge, revealed by swiping in from that edge — but our own volume
                    // zone (right 30% of the whole screen) reached all the way to the
                    // true edge too, so that reveal swipe got claimed as a volume
                    // adjustment instead almost every time. Leaving this outer strip
                    // unassigned to any zone (dragMode stays 0 there) gives the OS
                    // gesture room to actually be recognized.
                    val edgeMarginPx = 28.dp.toPx()
                    detectDragGestures(
                        onDragStart = {
                            if (isSpeedHeld || isReverseHeld || isHoldActiveThisTouch) return@detectDragGestures
                            totalDx = 0f; totalDy = 0f; dragMode = 0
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
                            isReverseHeld = false
                            if (dragMode == 1 && !isHoldActiveThisTouch) {
                                // Final seek lands exactly on release even if the last
                                // live-scrub tick was throttled short of the true release
                                // point, then hand playback back to wherever it was before
                                // the gesture started — "video shall stop playing and
                                // scroll along with me, release starts play" per live
                                // feedback (this used to keep playing underneath the whole
                                // drag and only jump once, which read as scrolling not
                                // actually tracking the finger).
                                state.seekToTimestamp(pendingSeekTargetMs, exact = true)
                                state.isScrubbing = false
                                if (wasPlayingBeforeSeek) {
                                    state.resumeFromScrub()
                                    wasPlayingBeforeSeek = false
                                }
                                // GUI should stay exactly as it was before the swipe —
                                // only a single tap toggles it. Was forcing it visible on
                                // every swipe-seek release, which showed the full chrome
                                // even when the user deliberately had it hidden.
                            }
                            seekOverlayVisible = false
                            volumeVisible = false
                            brightnessVisible = false
                            speedSwipeVisible = false
                            dragMode = 0
                        },
                        onDragCancel = {
                            if (isSpeedHeld) {
                                isSpeedHeld = false
                                MPVLib.setPropertyDouble("speed", state.playbackSpeed.toDouble())
                            }
                            isReverseHeld = false
                            if (dragMode == 1 && !isHoldActiveThisTouch) {
                                state.isScrubbing = false
                                if (wasPlayingBeforeSeek) {
                                    state.resumeFromScrub()
                                    wasPlayingBeforeSeek = false
                                }
                            }
                            seekOverlayVisible = false
                            volumeVisible = false
                            brightnessVisible = false
                            speedSwipeVisible = false
                            dragMode = 0
                        }
                    ) { change, dragAmount ->
                        if (isSpeedHeld || isReverseHeld || isHoldActiveThisTouch) {
                            return@detectDragGestures
                        }
                        change.consume()
                        totalDx += dragAmount.x
                        totalDy += dragAmount.y
                        // Zones per design-choices.md: volume = right 30%, brightness = left 25%
                        // (opposite of an earlier build of this file — resolved in the doc's favor).
                        if (dragMode == 0 && (abs(totalDx) > 12 || abs(totalDy) > 12)) {
                            val isTopZone = change.position.y < size.height * 0.28f
                            val newMode = if (state.enableSpeedSwipe && isTopZone && abs(totalDx) > abs(totalDy)) {
                                4 // speed swipe in top zone
                            } else if (abs(totalDx) > abs(totalDy) * 1.5f) {
                                if (state.enableSeekSwipe) 1 else 0 // seek
                            } else if (change.position.x > size.width - edgeMarginPx || change.position.x < edgeMarginPx) {
                                0 // leave room for the OS's own edge swipe (reveal nav bar)
                            } else if (change.position.x > size.width * 0.70f) {
                                if (state.enableVolumeSwipe) 2 else 0 // volume, right 30%
                            } else if (change.position.x < size.width * 0.25f) {
                                if (state.isCasting || !state.enableBrightnessSwipe) 0 else 3 // brightness disabled while casting or if toggled off
                            } else {
                                0
                            }
                            if (newMode == 1) {
                                state.isScrubbing = true
                                wasPlayingBeforeSeek = state.isPlaying
                                if (wasPlayingBeforeSeek) state.pauseForScrub()
                                lastLiveSeekAtMs = System.currentTimeMillis()
                            }
                            dragMode = newMode
                        }
                        when (dragMode) {
                            1 -> {
                                // "video shall stop playing and scroll along with me" —
                                // pausing happens once above when the gesture is first
                                // recognized as a seek; here we live-seek (throttled,
                                // "exact") on every meaningful tick so the frame actually
                                // tracks the finger instead of just a preview number, per
                                // explicit live correction overriding last session's
                                // "commit once on release, no scrubbing" doc reading.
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
                                seekFraction = if (state.durationMs > 0) target.toFloat() / state.durationMs else 0f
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
        val effectiveVolDisplay = if (state.isCasting) {
            "TV: ${state.tvVolumePercent}%"
        } else if (volumeLevel > maxVolume) {
            val boostPercent = Math.round(100f + ((volumeLevel - maxVolume).toFloat() / maxVolume.toFloat()) * 100f).toInt()
            "$boostPercent% (Boost)"
        } else {
            "$volumeLevel"
        }

        // Gesture HUD rendering across all active styles
        val studioHudPillSpec = LocalStudioLayoutConfig.current.resolveMasterPillSpec().toUiPillSpec()
        val hudContainerMode = state.swipeOverlayContainerMode
        if (state.swipeOverlayStyle == SwipeOverlayStyles.VERTICAL_DEFAULT) {
            if (volumeVisible) {
                VerticalSliderBar(
                    fraction = effectiveVolFraction,
                    fillColor = colors.volumeColor,
                    borderWidth = 0.5.dp,
                    borderColor = Color.White.copy(alpha = 0.15f),
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp).width(10.dp).height(120.dp)
                )
            }
            if (brightnessVisible) {
                VerticalSliderBar(
                    fraction = effectiveBrightnessFraction,
                    fillColor = colors.brightnessColor,
                    borderWidth = 0.5.dp,
                    borderColor = Color.White.copy(alpha = 0.15f),
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 24.dp).width(10.dp).height(120.dp)
                )
            }
        } else if (state.swipeOverlayStyle == SwipeOverlayStyles.VERTICAL_MINIMAL ||
                   state.swipeOverlayStyle == "morphe_vertical_minimal" ||
                   state.swipeOverlayStyle == SwipeOverlayStyles.MORPHE_VERTICAL ||
                   state.swipeOverlayStyle == SwipeOverlayStyles.VERTICAL_MONOCHROME ||
                   state.swipeOverlayStyle == SwipeOverlayStyles.IOS_PILL ||
                   state.swipeOverlayStyle == SwipeOverlayStyles.M3_WAVY) {
            val edgePadding = if (state.swipeOverlayStyle == SwipeOverlayStyles.MORPHE_VERTICAL ||
                                  state.swipeOverlayStyle == "morphe_vertical_minimal" ||
                                  state.swipeOverlayStyle == SwipeOverlayStyles.IOS_PILL) 40.dp else 24.dp
            SwipeGestureHud(
                isVisible = volumeVisible,
                type = SwipeHudType.VOLUME,
                fraction = effectiveVolFraction,
                displayValue = effectiveVolDisplay,
                style = state.swipeOverlayStyle,
                containerMode = hudContainerMode,
                pillSpec = studioHudPillSpec,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = edgePadding)
            )
            SwipeGestureHud(
                isVisible = brightnessVisible,
                type = SwipeHudType.BRIGHTNESS,
                fraction = effectiveBrightnessFraction,
                displayValue = effectiveBrightnessDisplay,
                style = state.swipeOverlayStyle,
                containerMode = hudContainerMode,
                pillSpec = studioHudPillSpec,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = edgePadding)
            )
        } else {
            // Center style: CIRCULAR
            SwipeGestureHud(
                isVisible = volumeVisible,
                type = SwipeHudType.VOLUME,
                fraction = effectiveVolFraction,
                displayValue = effectiveVolDisplay,
                style = state.swipeOverlayStyle,
                containerMode = hudContainerMode,
                pillSpec = studioHudPillSpec,
                modifier = Modifier.align(Alignment.Center)
            )
            SwipeGestureHud(
                isVisible = brightnessVisible,
                type = SwipeHudType.BRIGHTNESS,
                fraction = effectiveBrightnessFraction,
                displayValue = effectiveBrightnessDisplay,
                style = state.swipeOverlayStyle,
                containerMode = hudContainerMode,
                pillSpec = studioHudPillSpec,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Speed swipe HUD overlay
        if (speedSwipeVisible) {
            val speedFraction = (speedSwipeValue - 0.25f) / (3.0f - 0.25f)
            val speedDisplay = "${speedSwipeValue}x"
            val speedStyle = if (state.swipeOverlayStyle == SwipeOverlayStyles.VERTICAL_DEFAULT) {
                SwipeOverlayStyles.CIRCULAR
            } else {
                state.swipeOverlayStyle
            }
            SwipeGestureHud(
                isVisible = true,
                type = SwipeHudType.SPEED,
                fraction = speedFraction,
                displayValue = speedDisplay,
                style = speedStyle,
                containerMode = hudContainerMode,
                pillSpec = studioHudPillSpec,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Google-style thin white streak at the very bottom during a horizontal swipe-
        // seek — the doc's dedicated swipe-gesture sketch draws this alongside (not
        // instead of) the center time+offset readout above, with timestamps at both ends
        // Bottom seekbar displayed during a horizontal swipe-seek scrubbing gesture (flushed to bottom of screen edge-to-edge)
        AnimatedVisibility(
            visible = seekOverlayVisible && !state.controlsVisible,
            enter = fadeIn(animationSpec = tween(150)),
            exit = fadeOut(animationSpec = tween(300)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val trackVisualHeight = if (effectiveProgressBarStyle.equals("capsule_groove", ignoreCase = true)) {
                val baseDp = when (effectiveProgressBarThickness.lowercase()) {
                    "thin" -> 1.8f
                    "thick" -> 7f
                    "medium" -> 4f
                    else -> effectiveProgressBarThickness.removePrefix("custom_").toFloatOrNull()?.coerceIn(1f, 16f) ?: 4f
                }
                val slotDp = (baseDp * 1.35f).coerceIn(3f, 18f)
                val dotRDp = (slotDp * 0.95f).coerceAtLeast(4.5f)
                (maxOf(26f, slotDp + 22f, dotRDp * 2f + 12f) + 6f).dp
            } else {
                when (effectiveProgressBarThickness.lowercase()) {
                    "thin" -> 4.dp
                    "thick" -> 10.dp
                    else -> 6.dp
                }
            }

            val clearance = rememberLandscapeEdgeClearance(includeNavBar = state.showNavBarInPlayer)
            val startMargin = when {
                clearance.hasNavOnStart -> with(density) { clearance.startPx.toDp() } + 8.dp
                clearance.hasCutoutOnStart -> with(density) { clearance.startPx.toDp() } + 4.dp
                else -> 12.dp
            }
            val endMargin = when {
                clearance.hasNavOnEnd -> with(density) { clearance.endPx.toDp() } + 8.dp
                clearance.hasCutoutOnEnd -> with(density) { clearance.endPx.toDp() } + 4.dp
                else -> 12.dp
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = startMargin, end = endMargin, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = formatClockShort(state.positionMs),
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        shadow = LocalPlayerTextShadow.current
                    )
                )
                FreedomProgressBar(
                    progress = seekFraction.coerceIn(0f, 1f),
                    onSeek = {},
                    chapterBoundaries = if (state.enableChaptersInSeekbar) state.chapterBoundaryFractions else emptyList(),
                    bookmarkFractions = state.bookmarkFractions,
                    style = effectiveProgressBarStyle,
                    thicknessMode = effectiveProgressBarThickness,
                    activeColor = FreedomPalette.resolveProgressBarColor(effectiveProgressBarColor, colors.playerAccent),
                    pinStyle = effectiveProgressBarPinStyle,
                    pinSizeMode = effectiveProgressBarPinSize,
                    pinExcitedSizeMode = effectiveProgressBarPinExcitedSize,
                    pinColorMode = effectiveProgressBarPinColor,
                    capsuleHousingStyle = effectiveProgressBarCapsuleHousing,
                    themeAccentColor = colors.playerAccent,
                    tapToSeek = false,
                    barContainerHeight = 48.dp,
                    modifier = Modifier
                        .weight(1f)
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val desiredHeightPx = trackVisualHeight.roundToPx()
                            layout(placeable.width, desiredHeightPx) {
                                val yOffset = (desiredHeightPx - placeable.height) / 2
                                placeable.placeRelative(0, yOffset)
                            }
                        }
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

        // YouTube double-tap seek ripple overlay (Option A: Inward half-moon arc & chevrons)
        if (state.doubleTapSeekAnimation) {
            DoubleTapSeekOverlay(
                visible = doubleTapDirection != 0,
                direction = doubleTapDirection,
                seekSeconds = if (accumulatedSeekSeconds > 0) accumulatedSeekSeconds else state.doubleTapSeekSeconds
            )
        }

        // YouTube/MX-style pill: soft dark rounded scrim behind every center OSD message.
        // Lifted higher vertically (-0.60f / ~20% from top) to keep center canvas unobstructed.
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = BiasAlignment(0f, -0.60f)) {
            when {
                state.toastMessage != null -> OsdPill { BasicText(state.toastMessage!!, style = TextStyle(color = Color.White, fontSize = 14.sp)) }
                seekOverlayVisible -> OsdPill { BasicText("[$seekDeltaText]", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)) }
                isSpeedHeld -> OsdPill {
                    val speedDisplay = if (state.pressHoldSpeed % 1f == 0f) "${state.pressHoldSpeed.toInt()}x" else "${state.pressHoldSpeed}x"
                    BasicText("▶▶ $speedDisplay Speed", style = TextStyle(color = Color.White, fontSize = 12.sp))
                }
                isReverseHeld -> OsdPill { BasicText("◀◀ Reverse", style = TextStyle(color = Color.White, fontSize = 12.sp)) }
                doubleTapDirection != 0 && !state.doubleTapSeekAnimation -> OsdPill {
                    val sec = if (accumulatedSeekSeconds > 0) accumulatedSeekSeconds else state.doubleTapSeekSeconds
                    BasicText(
                        if (doubleTapDirection < 0) "◀◀ -${sec}s" else "+${sec}s ▶▶",
                        style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    )
                }
                volumeVisible && state.swipeOverlayStyle == SwipeOverlayStyles.VERTICAL_DEFAULT -> OsdPill {
                    if (state.isCasting) {
                        CastIcon(color = Color.White, size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        BasicText("TV: ${state.tvVolumePercent}%", style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                    } else {
                        VolumeIcon(color = Color.White, size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        BasicText("$volumeLevel", style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                    }
                }
                brightnessVisible && state.swipeOverlayStyle == SwipeOverlayStyles.VERTICAL_DEFAULT -> OsdPill {
                    BrightnessIcon(color = Color.White, size = 18.dp)
                    Spacer(Modifier.width(8.dp))
                    BasicText(effectiveBrightnessDisplay, style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                }
            }
        }

                // Per-preset dynamic controls animation transitions:
        // - "fade": Pure simultaneous alpha crossfade (260ms, MX Player Pro classic)
        // Controls overlay visibility choreography:
        // - "fade": Pure simultaneous 240ms alpha crossfade (Classic)
        // - "youtube_fade" (and legacy "pop"): Asymmetric snappy 140ms ease-out appear + 300ms lingering fade-out
        // - "staggered" (and legacy "glide"): Per-zone directional glide (top down, bottom up with 35ms stagger, center crossfades)
        // - "dissolve": Unhurried 400ms theatrical cubic dissolve
        // - "instant": 0ms immediate snap (mpv performance)
        val animMode = studioConfig.controlsAnimation.ifBlank { state.controlsAnimation.ifBlank { "fade" } }
        val (controlsEnter, controlsExit) = when (animMode) {
            "youtube_fade", "pop" -> Pair(
                fadeIn(tween(140, easing = androidx.compose.animation.core.CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f))),
                fadeOut(tween(300, easing = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0.0f, 1.0f, 1.0f)))
            )
            "staggered", "glide" -> Pair(
                fadeIn(tween(220, easing = FastOutSlowInEasing)),
                fadeOut(tween(200, easing = FastOutSlowInEasing))
            )
            "dissolve" -> Pair(
                fadeIn(tween(400, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f))),
                fadeOut(tween(400, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)))
            )
            "instant" -> Pair(
                EnterTransition.None,
                ExitTransition.None
            )
            else -> Pair(
                fadeIn(tween(260, easing = FastOutSlowInEasing)),
                fadeOut(tween(260, easing = FastOutSlowInEasing))
            )
        }

        AnimatedVisibility(
            visible = state.controlsVisible && !state.isFilmstripGalleryOpen,
            modifier = Modifier.fillMaxSize(),
            enter = controlsEnter,
            exit = controlsExit
        ) {
            CustomStudioChrome(
                state = state,
                config = studioConfig,
                onBack = onBack,
                latchedBars = latchedBars,
                onSwitchToPortrait = onSwitchToPortrait,
                fullWidthDp = fullWidthDp,
                animMode = animMode,
                animatedVisibilityScope = this
            )
        }

        // Header icon selectors pause the video and appear as a centered card — see
        // CenteredOverlayCard's doc comment for the exact wording this follows.
        if (state.showHwDecodeMenu) {
            CenteredOverlayCard(onDismiss = { state.showHwDecodeMenu = false; state.resumeFromOverlay() }) {
                HwDecodeSelector(state = state)
            }
        }



        // Bookmark creation — a centered "card" per design-choices.md, not inline in the
        // bottom row, so it stays reachable even while controls are auto-hidden mid-tap.
        if (state.showBookmarkDialog) {
            BookmarkDialogOverlay(
                state = state,
                onSave = { note -> onAddBookmark(note); state.showBookmarkDialog = false; state.resumeFromOverlay() },
                onCancel = { state.showBookmarkDialog = false; state.resumeFromOverlay() }
            )
        }

        }
    }
}

// Deconstructed into modular units:
// - LandscapeTopBar.kt (TopBar, Quick Actions Header, Aspect Ratio, Video Info)
// - LandscapeBottomSection.kt (Timeline, PositionText, Chapter Markers, Bottom Pills)
// - LandscapeQuickActions.kt (CenterControls, FloatingBubbles, PIP)
// - LandscapeOverlays.kt (CenteredOverlayCard, HwDecodeSelector, BookmarkDialogOverlay, ChaptersSidebar)
