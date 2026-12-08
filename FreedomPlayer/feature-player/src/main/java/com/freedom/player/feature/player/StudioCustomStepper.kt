package com.freedom.player.feature.player

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.FreedomPill
import com.freedom.player.core.ui.components.toUiPillSpec
import com.freedom.player.core.ui.components.touchTarget
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive Stepper / Nudge Pill token ([ − | value | + ] or standalone − / +) for Layout Studio.
 * Reads & writes shared PlayerState properties so separate +, -, and Slider tokens stay 100% synced.
 */
@Composable
internal fun StudioCustomStepperToken(
    token: StudioToken,
    state: PlayerState,
    config: StudioLayoutConfig
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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
    }

    val isVertical = token.stepperOrientation == "vertical"
    val buttonMode = token.stepperButtonMode
    val step = token.stepperStepSize ?: StudioStepperFunction.defaultStep(token.stepperFunction)

    val accentColor = remember(token.stepperColorHex, colors.playerAccent) {
        try {
            val hex = token.stepperColorHex
            if (!hex.isNullOrBlank()) Color(android.graphics.Color.parseColor(hex))
            else colors.playerAccent
        } catch (_: IllegalArgumentException) {
            colors.playerAccent
        }
    }

    fun performStep(direction: Int) {
        state.triggerHaptic()
        state.resetControlsTimeout()
        when (token.stepperFunction) {
            StudioStepperFunction.SEEK -> {
                val deltaMs = (direction * step * 1000f).toLong()
                state.seekBy(deltaMs)
                val secLabel = if (step % 1f == 0f) "${step.toInt()}s" else "${step}s"
                state.showToast(if (direction > 0) "+$secLabel" else "-$secLabel")
            }
            StudioStepperFunction.SUB_SYNC -> {
                state.adjustSubDelay(direction * step.toDouble())
                state.showToast(String.format(Locale.US, "Sub Sync: %+.2fs", state.subDelaySec))
            }
            StudioStepperFunction.AUDIO_SYNC -> {
                state.adjustAudioDelay(direction * step.toDouble())
                state.showToast(String.format(Locale.US, "Audio Sync: %+.2fs", state.audioDelaySec))
            }
            StudioStepperFunction.SPEED -> {
                val next = ((state.playbackSpeed + direction * step) * 20f).roundToInt() / 20f
                val clamped = next.coerceIn(0.25f, 3.0f)
                state.playbackSpeed = clamped
                try { MPVLib.setPropertyDouble("speed", clamped.toDouble()) } catch (_: Throwable) {}
                state.showToast(String.format(Locale.US, "Speed: %.2fx", clamped))
            }
            StudioStepperFunction.VOLUME -> {
                val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                val next = (current + direction * step.toInt().coerceAtLeast(1)).coerceIn(0, maxVolume)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                state.mediaVolumeStep = next
                if (next > 0 && state.isMuted) state.toggleMute()
                val pct = ((next.toFloat() / maxVolume) * 100f).roundToInt()
                state.showToast("Volume: $pct%")
            }
            StudioStepperFunction.BRIGHTNESS -> {
                val next = (state.brightnessLevel + direction * step.toInt().coerceAtLeast(1)).coerceIn(0, 100)
                state.brightnessLevel = next
                state.showToast("Brightness: $next%")
            }
            StudioStepperFunction.FRAME_STEP -> {
                try {
                    if (direction > 0) MPVLib.command(arrayOf("frame-step"))
                    else MPVLib.command(arrayOf("frame-back-step"))
                } catch (_: Throwable) {}
                state.showToast(if (direction > 0) "+1 Frame" else "-1 Frame")
            }
            StudioStepperFunction.CHAPTER -> {
                state.jumpChapter(forward = direction > 0)
            }
        }
    }

    fun triggerCenterBonus() {
        if (!token.stepperCenterTapBonus) return
        state.triggerHaptic()
        state.resetControlsTimeout()
        when (token.stepperFunction) {
            StudioStepperFunction.SEEK, StudioStepperFunction.FRAME_STEP -> state.togglePlay()
            StudioStepperFunction.SUB_SYNC -> {
                state.resetSubDelay()
                state.showToast("Sub Sync: 0.0s")
            }
            StudioStepperFunction.AUDIO_SYNC -> {
                state.resetAudioDelay()
                state.showToast("Audio Sync: 0.0s")
            }
            StudioStepperFunction.SPEED -> {
                state.playbackSpeed = 1.0f
                try { MPVLib.setPropertyDouble("speed", 1.0) } catch (_: Throwable) {}
                state.showToast("Speed: 1.0x")
            }
            StudioStepperFunction.VOLUME -> {
                state.toggleMute()
                state.mediaVolumeStep = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVolume)
                state.showToast(if (state.isMuted) "Muted" else "Unmuted")
            }
            StudioStepperFunction.BRIGHTNESS -> {
                state.brightnessLevel = 50
                state.showToast("Brightness: 50%")
            }
            StudioStepperFunction.CHAPTER -> {
                state.closePanels()
                state.activeMenuPage = PlaybackMenuPage.BOOKMARKS
                state.threeDotMenuOpen = true
            }
        }
    }

    val effectiveVolStep = if (state.mediaVolumeStep >= 0) state.mediaVolumeStep
    else audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVolume)

    val centerLabel = when (token.stepperFunction) {
        StudioStepperFunction.SEEK -> if (step % 1f == 0f) "${step.toInt()}s" else "${step}s"
        StudioStepperFunction.SUB_SYNC -> String.format(Locale.US, "%+.2fs", state.subDelaySec).trimEnd('0').let { if (it.endsWith(".")) "${it}0s" else if (it.endsWith("s")) it else "${it}s" }
        StudioStepperFunction.AUDIO_SYNC -> String.format(Locale.US, "%+.2fs", state.audioDelaySec).trimEnd('0').let { if (it.endsWith(".")) "${it}0s" else if (it.endsWith("s")) it else "${it}s" }
        StudioStepperFunction.SPEED -> "${String.format(Locale.US, "%.2f", state.playbackSpeed).trimEnd('0').trimEnd('.')}x"
        StudioStepperFunction.VOLUME -> if (state.isMuted) "Mute" else "${((effectiveVolStep.toFloat() / maxVolume) * 100f).roundToInt()}%"
        StudioStepperFunction.BRIGHTNESS -> "${state.brightnessLevel}%"
        StudioStepperFunction.FRAME_STEP -> "1f"
        StudioStepperFunction.CHAPTER -> "Ch"
        else -> ""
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
        paddingHDp = if (hasPill) (if (buttonMode == "both") 8f else 4f) else 2f,
        paddingVDp = if (baseSpec.heightDp != null) 0f else (if (hasPill) 4f else 2f)
    )

    @Composable
    fun StepButton(symbol: String, direction: Int) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .touchTarget()
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.20f))
                .pointerInput(token.stepperFunction, step, token.stepperHoldToRepeat) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        performStep(direction)
                        val repeatJob = if (token.stepperHoldToRepeat) {
                            scope.launch {
                                delay(360L)
                                while (true) {
                                    performStep(direction)
                                    delay(115L)
                                }
                            }
                        } else null
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                            }
                        } finally {
                            repeatJob?.cancel()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                symbol,
                style = TextStyle(color = accentColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            )
        }
    }

    FreedomPill(spec = effectiveSpec, hasPill = hasPill, clipContent = false) {
        val centerView: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .then(
                        if (token.stepperCenterTapBonus) Modifier.clickable { triggerCenterBonus() }
                        else Modifier
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    centerLabel,
                    style = TextStyle(color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                )
            }
        }

        when (buttonMode) {
            "minus_only" -> StepButton("−", -1)
            "plus_only" -> StepButton("+", +1)
            else -> if (isVertical) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StepButton("+", +1)
                    if (token.stepperShowCenterLabel) centerView()
                    StepButton("−", -1)
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StepButton("−", -1)
                    if (token.stepperShowCenterLabel) centerView()
                    StepButton("+", +1)
                }
            }
        }
    }
}
