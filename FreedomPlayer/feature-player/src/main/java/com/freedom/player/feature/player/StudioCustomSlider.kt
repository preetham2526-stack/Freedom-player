package com.freedom.player.feature.player

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.FreedomPill
import com.freedom.player.core.ui.components.toUiPillSpec
import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.ui.settings.StudioIconVariants
import `is`.xyz.mpv.MPVLib
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive Custom Control Slider token for Layout Studio.
 * Reads & writes shared PlayerState properties so separate +, -, and Slider tokens stay 100% synced.
 * Supports Fixed (2dp..1000dp) or Flex length, Horizontal/Vertical orientation, 2dp..8dp thickness,
 * custom accent color, Master/Custom/Frameless capsule pill, companion icon with tap bonus,
 * live value readout, gesture isolation, and auto-hide timer lock.
 */
@Composable
internal fun StudioCustomSliderToken(
    token: StudioToken,
    state: PlayerState,
    config: StudioLayoutConfig,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val colors = LocalFreedomColors.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }

    LaunchedEffect(audioManager) {
        if (state.mediaVolumeStep < 0) {
            state.mediaVolumeStep = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVolume)
        }
        try {
            val z = MPVLib.getPropertyDouble("video-zoom")
            if (z != null) state.videoZoom = z
        } catch (_: Throwable) {}
    }

    val isVertical = token.sliderOrientation == "vertical"
    val isFlex = token.sliderLengthMode == "flex" && !isVertical && modifier != Modifier
    val sliderLenDp = token.sliderLengthDp.coerceIn(2f, 1000f)
    val sliderThickDp = token.sliderThicknessDp.coerceIn(2f, 8f)
    val defaultLenPx = with(density) { sliderLenDp.dp.toPx().coerceAtLeast(1f) }
    var measuredLenPx by remember(defaultLenPx) { mutableFloatStateOf(defaultLenPx) }

    val accentColor = remember(token.sliderColorHex, colors.playerAccent) {
        try {
            val hex = token.sliderColorHex
            if (!hex.isNullOrBlank()) Color(android.graphics.Color.parseColor(hex))
            else colors.playerAccent
        } catch (_: IllegalArgumentException) {
            colors.playerAccent
        }
    }

    val trackBgColor = remember(token.sliderTrackColorHex) {
        try {
            val hex = token.sliderTrackColorHex
            if (!hex.isNullOrBlank()) Color(android.graphics.Color.parseColor(hex))
            else Color.White.copy(alpha = 0.28f)
        } catch (_: IllegalArgumentException) {
            Color.White.copy(alpha = 0.28f)
        }
    }

    var isDragging by remember { mutableStateOf(false) }

    val effectiveVolStep = if (state.mediaVolumeStep >= 0) state.mediaVolumeStep
    else audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVolume)
    val volumeFraction = if (state.isMuted) 0f else (effectiveVolStep.toFloat() / maxVolume).coerceIn(0f, 1f)

    val currentFraction: Float = when (token.sliderFunction) {
        StudioSliderFunction.VOLUME -> volumeFraction
        StudioSliderFunction.BRIGHTNESS -> (state.brightnessLevel / 100f).coerceIn(0f, 1f)
        StudioSliderFunction.SPEED -> ((state.playbackSpeed - 0.25f) / 2.75f).coerceIn(0f, 1f)
        StudioSliderFunction.SEEK -> state.progress.coerceIn(0f, 1f)
        StudioSliderFunction.AUDIO_SYNC -> ((state.audioDelaySec + 5.0) / 10.0).toFloat().coerceIn(0f, 1f)
        StudioSliderFunction.SUB_SYNC -> ((state.subDelaySec + 5.0) / 10.0).toFloat().coerceIn(0f, 1f)
        StudioSliderFunction.VIDEO_ZOOM -> ((state.videoZoom + 0.5) / 2.5).toFloat().coerceIn(0f, 1f)
        else -> volumeFraction
    }

    fun applyFraction(rawFrac: Float) {
        val frac = rawFrac.coerceIn(0f, 1f)
        state.resetControlsTimeout()
        when (token.sliderFunction) {
            StudioSliderFunction.VOLUME -> {
                val targetStep = (frac * maxVolume).roundToInt().coerceIn(0, maxVolume)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                state.mediaVolumeStep = targetStep
                if (targetStep > 0 && state.isMuted) {
                    state.toggleMute()
                }
            }
            StudioSliderFunction.BRIGHTNESS -> {
                state.brightnessLevel = (frac * 100f).roundToInt().coerceIn(0, 100)
            }
            StudioSliderFunction.SPEED -> {
                val rawSpeed = 0.25f + frac * 2.75f
                val snapped = if (kotlin.math.abs(rawSpeed - 1.0f) < 0.04f) 1.0f
                else ((rawSpeed * 20f).roundToInt() / 20f).coerceIn(0.25f, 3.0f)
                state.playbackSpeed = snapped
                try { MPVLib.setPropertyDouble("speed", snapped.toDouble()) } catch (_: Throwable) {}
            }
            StudioSliderFunction.SEEK -> {
                state.seekTo(frac, exact = false)
            }
            StudioSliderFunction.AUDIO_SYNC -> {
                val sec = (((-5.0 + frac * 10.0) * 10.0).roundToInt() / 10.0).coerceIn(-5.0, 5.0)
                state.audioDelaySec = sec
                try { MPVLib.setPropertyDouble("audio-delay", sec) } catch (_: Throwable) {}
            }
            StudioSliderFunction.SUB_SYNC -> {
                val sec = (((-5.0 + frac * 10.0) * 10.0).roundToInt() / 10.0).coerceIn(-5.0, 5.0)
                state.subDelaySec = sec
                try { MPVLib.setPropertyDouble("sub-delay", sec) } catch (_: Throwable) {}
            }
            StudioSliderFunction.VIDEO_ZOOM -> {
                val z = (((-0.5 + frac * 2.5) * 20.0).roundToInt() / 20.0).coerceIn(-0.5, 2.0)
                state.videoZoom = z
                try { MPVLib.setPropertyDouble("video-zoom", z) } catch (_: Throwable) {}
            }
        }
    }

    fun triggerBonusTap() {
        if (!token.sliderIconTapBonus) return
        state.triggerHaptic()
        state.resetControlsTimeout()
        when (token.sliderFunction) {
            StudioSliderFunction.VOLUME -> {
                state.toggleMute()
                if (!state.isMuted) {
                    state.mediaVolumeStep = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVolume)
                }
                state.showToast(if (state.isMuted) "Muted" else "Unmuted")
            }
            StudioSliderFunction.BRIGHTNESS -> {
                state.brightnessLevel = 50
                state.showToast("Brightness: 50%")
            }
            StudioSliderFunction.SPEED -> {
                state.playbackSpeed = 1.0f
                try { MPVLib.setPropertyDouble("speed", 1.0) } catch (_: Throwable) {}
                state.showToast("Speed: 1.0x")
            }
            StudioSliderFunction.SEEK -> {
                state.togglePlay()
            }
            StudioSliderFunction.AUDIO_SYNC -> {
                state.resetAudioDelay()
                state.showToast("Audio Sync: 0.0s")
            }
            StudioSliderFunction.SUB_SYNC -> {
                state.resetSubDelay()
                state.showToast("Subtitle Sync: 0.0s")
            }
            StudioSliderFunction.VIDEO_ZOOM -> {
                state.videoZoom = 0.0
                try { MPVLib.setPropertyDouble("video-zoom", 0.0) } catch (_: Throwable) {}
                state.showToast("Zoom: 100%")
            }
        }
    }

    val isMasterGlass = config.headerButtonStyle == "glass"
    val hasPill = com.freedom.player.core.ui.components.StudioPillSizing.isTokenPillVisible(token, isMasterGlass)
    val customSpec = if (token.pillContainerMode == StudioPillContainerMode.CUSTOM && token.customPillSpec != null) {
        token.customPillSpec!!.toUiPillSpec()
    } else null
    val baseSpec = customSpec ?: config.resolveMasterPillSpec().toUiPillSpec()
    val effectiveSpec = baseSpec.copy(
        heightDp = baseSpec.heightDp,
        widthDp = null,
        paddingHDp = if (hasPill) 10f else 4f,
        paddingVDp = if (baseSpec.heightDp != null) 0f else (if (hasPill) 6f else 4f)
    )

    val iconRes = if (token.sliderIconMode == "custom" && !token.iconVariant.isNullOrBlank()) {
        StudioIconVariants.resolveDrawable(token, config.iconSet)
    } else {
        val mappedId = when (token.sliderFunction) {
            StudioSliderFunction.VOLUME -> "mute"
            StudioSliderFunction.SPEED -> "speed"
            StudioSliderFunction.SEEK -> "play_pause"
            StudioSliderFunction.AUDIO_SYNC -> "audio_track"
            StudioSliderFunction.SUB_SYNC -> "subtitles"
            StudioSliderFunction.VIDEO_ZOOM -> "aspect_ratio"
            else -> "equalizer"
        }
        StudioIconVariants.resolveDrawable(token.copy(id = mappedId, baseId = mappedId), config.iconSet)
    }

    val valueText = when (token.sliderFunction) {
        StudioSliderFunction.VOLUME -> if (state.isMuted) "0%" else "${(currentFraction * 100).roundToInt()}%"
        StudioSliderFunction.BRIGHTNESS -> "${state.brightnessLevel}%"
        StudioSliderFunction.SPEED -> "${String.format(Locale.US, "%.2f", state.playbackSpeed).trimEnd('0').trimEnd('.')}x"
        StudioSliderFunction.SEEK -> "${(currentFraction * 100).roundToInt()}%"
        StudioSliderFunction.AUDIO_SYNC -> String.format(Locale.US, "%+.1fs", state.audioDelaySec)
        StudioSliderFunction.SUB_SYNC -> String.format(Locale.US, "%+.1fs", state.subDelaySec)
        StudioSliderFunction.VIDEO_ZOOM -> "${((1.0 + state.videoZoom) * 100).roundToInt()}%"
        else -> ""
    }

    FreedomPill(spec = effectiveSpec, hasPill = hasPill, clipContent = false, modifier = modifier) {
        val iconView: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .touchTarget()
                    .clip(CircleShape)
                    .then(
                        if (token.sliderIconTapBonus) Modifier.clickable { triggerBonusTap() }
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                val sliderIconOptical = StudioIconVariants.getOpticalMassScale(token)
                val sliderIconSize = (16f * sliderIconOptical).coerceIn(12f, 22f).dp
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = StudioSliderFunction.displayName(token.sliderFunction),
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(sliderIconSize)
                )
            }
        }

        val trackTouchBreadth = (sliderThickDp * 2.8f).coerceAtLeast(24f).dp
        val thumbSize = (sliderThickDp * 2.2f).coerceAtLeast(10f).dp

        val trackBaseMod = if (isVertical) {
            Modifier.width(trackTouchBreadth).height(sliderLenDp.dp)
        } else if (isFlex) {
            Modifier.fillMaxWidth().height(trackTouchBreadth)
        } else {
            Modifier.width(sliderLenDp.dp).height(trackTouchBreadth)
        }

        val trackModifier = trackBaseMod
            .onSizeChanged { sz ->
                val axisPx = (if (isVertical) sz.height else sz.width).toFloat()
                if (axisPx > 1f) measuredLenPx = axisPx
            }
            .pointerInput(isVertical, token.sliderFunction, measuredLenPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isDragging = true
                    state.isSeekbarScrubbing = true
                    if (token.sliderFunction == StudioSliderFunction.SEEK) {
                        state.onSeekStarted()
                    }

                    fun positionToFraction(pos: androidx.compose.ui.geometry.Offset): Float {
                        val len = measuredLenPx.coerceAtLeast(1f)
                        return if (isVertical) {
                            1f - (pos.y / len).coerceIn(0f, 1f)
                        } else {
                            (pos.x / len).coerceIn(0f, 1f)
                        }
                    }

                    try {
                        applyFraction(positionToFraction(down.position))

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            applyFraction(positionToFraction(change.position))
                        }
                    } finally {
                        isDragging = false
                        state.isSeekbarScrubbing = false
                        if (token.sliderFunction == StudioSliderFunction.SEEK) {
                            state.onSeekEnded(state.progress)
                        }
                        state.resetControlsTimeout()
                    }
                }
            }

        val tooltipOffsetPx = with(density) { 34.dp.roundToPx() }
        val trackView: @Composable (Modifier) -> Unit = { extraMod ->
            if (isVertical) {
                Box(modifier = trackModifier.then(extraMod), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        modifier = Modifier
                            .width(sliderThickDp.dp)
                            .fillMaxHeight()
                            .background(trackBgColor, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .width(sliderThickDp.dp)
                            .fillMaxHeight(currentFraction.coerceAtLeast(0.01f))
                            .background(accentColor, CircleShape)
                    )
                    Box(
                        modifier = Modifier.fillMaxHeight(currentFraction.coerceIn(0.02f, 1f)),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .size(thumbSize)
                                .background(accentColor, CircleShape)
                        )
                        if (token.sliderShowTooltip && isDragging) {
                            Popup(
                                alignment = Alignment.CenterStart,
                                offset = IntOffset(-tooltipOffsetPx - 18, 0)
                            ) {
                                SliderTooltipPill(valueText, accentColor)
                            }
                        }
                    }
                }
            } else {
                Box(modifier = trackModifier.then(extraMod), contentAlignment = Alignment.CenterStart) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(sliderThickDp.dp)
                            .background(trackBgColor, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(currentFraction.coerceAtLeast(0.01f))
                            .height(sliderThickDp.dp)
                            .background(accentColor, CircleShape)
                    )
                    Box(
                        modifier = Modifier.fillMaxWidth(currentFraction.coerceIn(0.02f, 1f)),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .size(thumbSize)
                                .background(accentColor, CircleShape)
                        )
                        if (token.sliderShowTooltip && isDragging) {
                            Popup(
                                alignment = Alignment.TopCenter,
                                offset = IntOffset(0, -tooltipOffsetPx)
                            ) {
                                SliderTooltipPill(valueText, accentColor)
                            }
                        }
                    }
                }
            }
        }

        if (isVertical) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (token.sliderIconPlacement == StudioSliderIconPlacement.START) iconView()
                trackView(Modifier)
                if (token.sliderShowValue) {
                    BasicText(valueText, style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold))
                }
                if (token.sliderIconPlacement == StudioSliderIconPlacement.END) iconView()
            }
        } else {
            Row(
                modifier = if (isFlex) Modifier.fillMaxWidth() else Modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (token.sliderIconPlacement == StudioSliderIconPlacement.START) iconView()
                trackView(if (isFlex) Modifier.weight(1f) else Modifier)
                if (token.sliderShowValue) {
                    BasicText(valueText, style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                }
                if (token.sliderIconPlacement == StudioSliderIconPlacement.END) iconView()
            }
        }
    }
}

@Composable
private fun SliderTooltipPill(text: String, accentColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xE614171A))
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = text,
            style = TextStyle(color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        )
    }
}
