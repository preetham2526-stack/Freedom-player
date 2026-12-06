package com.freedom.player.feature.player

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*
import `is`.xyz.mpv.MPVLib


/**
 * Universal Action and Furniture Token Renderer.
 * Preserves the exact thin icons, adaptive stroke, and frosted glass disc styling of dev53–dev56.
 */
@Composable
internal fun RenderActionToken(
    token: CustomLayoutToken,
    state: PlayerState,
    isGlass: Boolean,
    onBack: () -> Unit,
    onRotate: () -> Unit,
    isEditMode: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalFreedomColors.current

    when (token.type) {
        LayoutTokenType.SPACER -> {
            if (isEditMode) {
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .touchTarget()
                        .background(colors.playerAccent.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                        .border(1.dp, colors.playerAccent, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp)
                        .clickable { onClick() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("↔ ${token.value.toInt()}dp", style = TextStyle(color = colors.playerAccent, fontSize = 10.sp))
                }
            } else {
                Spacer(Modifier.width(token.value.dp))
            }
        }
        LayoutTokenType.STOPPER -> {
            // Functional boundary wall: invisible in normal playback
            Spacer(Modifier.width(0.dp))
        }
        LayoutTokenType.DIVIDER, LayoutTokenType.SEPARATOR -> {
            val dividerHeight = when (token.size) {
                TokenSize.S -> 16.dp
                TokenSize.L -> 32.dp
                else -> 24.dp
            }
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .height(dividerHeight)
                    .background(Color.White.copy(alpha = 0.35f))
                    .then(if (isEditMode) Modifier.touchTarget().clickable { onClick() } else Modifier)
            )
        }
        LayoutTokenType.ACTION -> {
            val buttonSize = when (token.size) {
                TokenSize.S -> 32.dp
                TokenSize.M -> 42.dp
                TokenSize.L -> 56.dp
                TokenSize.XL -> 72.dp
                else -> 42.dp
            }

            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .touchTarget()
                    .then(
                        if (isEditMode) Modifier.border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                when (token.id) {
                    LayoutTokenId.BACK -> {
                        HeaderIconButton(onClick = { if (isEditMode) onClick() else onBack() }, isGlassStyle = isGlass) { stroke, iconSize ->
                            BackIcon(color = Color.White, thickness = stroke, size = iconSize)
                        }
                    }
                    LayoutTokenId.LOCK -> {
                        HeaderIconButton(onClick = { if (isEditMode) onClick() else { state.triggerHaptic(); state.isLocked = true } }, isGlassStyle = isGlass) { stroke, iconSize ->
                            LockIcon(color = Color.White, thickness = stroke, size = iconSize)
                        }
                    }
                    LayoutTokenId.ASPECT_RATIO -> {
                        HeaderIconButton(onClick = { if (isEditMode) onClick() else { state.showAspectDialog = true } }, isGlassStyle = isGlass) { _, iconSize ->
                            AspectIcon(color = Color.White, size = iconSize)
                        }
                    }
                    LayoutTokenId.CAST -> {
                        if (isEditMode) {
                            HeaderIconButton(onClick = onClick, isGlassStyle = isGlass) { stroke, iconSize ->
                                FCastIcon(color = Color.White, thickness = stroke, size = iconSize)
                            }
                        } else {
                            CastButton(state = state, size = if (isGlass) 20.dp else 22.dp, thickness = if (isGlass) 2.0f else 2.8f, isGlassStyle = isGlass, buttonSize = buttonSize)
                        }
                    }
                    LayoutTokenId.HW_DECODER -> {
                        Box(
                            modifier = Modifier
                                .size(buttonSize)
                                .clip(CircleShape)
                                .clickable {
                                    if (isEditMode) onClick()
                                    else {
                                        state.activeMenuPage = PlaybackMenuPage.DECODER
                                        state.threeDotMenuOpen = true
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isGlass) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.09f))
                                        .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(state.effectiveDecoderBadge, style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                                }
                            } else {
                                BasicText(state.effectiveDecoderBadge, style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                    LayoutTokenId.SUBTITLES -> {
                        HeaderIconButton(
                            onClick = {
                                if (isEditMode) onClick()
                                else {
                                    state.subtitlesEnabled = !state.subtitlesEnabled
                                    MPVLib.command(arrayOf("cycle", "sub"))
                                    state.showToast(if (state.subtitlesEnabled) "Subtitles On" else "Subtitles Off")
                                }
                            },
                            onLongClick = {
                                state.activeMenuPage = PlaybackMenuPage.SUBTITLES
                                state.threeDotMenuOpen = true
                            },
                            active = state.subtitlesEnabled,
                            isGlassStyle = isGlass
                        ) { stroke, iconSize ->
                            CCIcon(enabled = state.subtitlesEnabled, thickness = stroke, size = iconSize)
                        }
                    }
                    LayoutTokenId.BOOKMARK -> {
                        HeaderIconButton(
                            onClick = {
                                if (isEditMode) onClick()
                                else {
                                    state.closePanels()
                                    state.quickHeaderPanelOpen = false
                                    state.pauseForOverlay()
                                    state.activeMenuPage = PlaybackMenuPage.ADD_BOOKMARK
                                    state.threeDotMenuOpen = true
                                }
                            },
                            isGlassStyle = isGlass
                        ) { stroke, iconSize ->
                            BookmarkIcon(color = Color.White, thickness = stroke, iconSize = iconSize)
                        }
                    }
                    LayoutTokenId.PLAYLIST -> {
                        HeaderIconButton(
                            onClick = {
                                if (isEditMode) onClick()
                                else {
                                    state.threeDotMenuOpen = false
                                    state.quickHeaderPanelOpen = false
                                    state.togglePanel("playlist")
                                }
                            },
                            isGlassStyle = isGlass
                        ) { _, iconSize ->
                            Image(
                                painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_phosphor_list_bullets_regular),
                                contentDescription = "Playlist & Folder",
                                colorFilter = ColorFilter.tint(Color.White),
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    }
                    LayoutTokenId.OVERFLOW_MENU -> {
                        HeaderIconButton(
                            onClick = {
                                if (isEditMode) onClick()
                                else {
                                    state.closePanels()
                                    state.activeMenuPage = PlaybackMenuPage.ROOT
                                    state.threeDotMenuOpen = !state.threeDotMenuOpen
                                }
                            },
                            isGlassStyle = isGlass
                        ) { stroke, iconSize ->
                            ThreeDotsIcon(color = Color.White, thickness = stroke, size = iconSize)
                        }
                    }
                    LayoutTokenId.PREV -> {
                        Box(
                            modifier = Modifier
                                .size(buttonSize)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.15f))
                                .clickable { if (isEditMode) onClick() else state.jumpChapter(forward = false) },
                            contentAlignment = Alignment.Center
                        ) {
                            PrevIcon(color = Color.White)
                        }
                    }
                    LayoutTokenId.PLAY_PAUSE -> {
                        val isXL = token.size == TokenSize.XL
                        Box(
                            modifier = Modifier
                                .size(buttonSize)
                                .clip(CircleShape)
                                .background(if (isXL) colors.playerAccent else Color.White.copy(alpha = 0.20f))
                                .clickable { if (isEditMode) onClick() else state.togglePlay() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.isPlaying) PauseIcon(color = if (isXL) Color.Black else Color.White)
                            else PlayIcon(color = if (isXL) Color.Black else Color.White)
                        }
                    }
                    LayoutTokenId.NEXT -> {
                        Box(
                            modifier = Modifier
                                .size(buttonSize)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.15f))
                                .clickable { if (isEditMode) onClick() else state.jumpChapter(forward = true) },
                            contentAlignment = Alignment.Center
                        ) {
                            NextIcon(color = Color.White)
                        }
                    }
                    LayoutTokenId.ROTATE -> {
                        LayoutBubble(active = false) {
                            RotateIcon(size = 18.dp, color = Color.White, onClick = { if (isEditMode) onClick() else onRotate() })
                        }
                    }
                    LayoutTokenId.LOOP -> {
                        LayoutBubble(active = state.loopState != LoopState.OFF) {
                            LoopIcon(state = state.loopState, size = 18.dp, color = Color.White) {
                                if (isEditMode) onClick()
                                else { state.cycleLoop(); state.showToast("Loop: ${state.loopState}") }
                            }
                        }
                    }
                    LayoutTokenId.SPEED -> {
                        LayoutBubble(active = state.playbackSpeed != 1f) {
                            BasicText(
                                "${state.playbackSpeed}x",
                                modifier = Modifier.clickable {
                                    if (isEditMode) onClick()
                                    else { state.cycleSpeed(); state.showToast("Speed: ${state.playbackSpeed}x") }
                                },
                                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    LayoutTokenId.MUTE -> {
                        LayoutBubble(active = state.isMuted) {
                            MuteSpeakerIcon(isMuted = state.isMuted, size = 18.dp, color = Color.White, onClick = {
                                if (isEditMode) onClick()
                                else { state.toggleMute(); state.showToast(if (state.isMuted) "Muted" else "Unmuted") }
                            })
                        }
                    }
                    LayoutTokenId.EQUALIZER -> {
                        LayoutBubble(active = state.equalizerPreset != "Flat", activeColor = Color(0xFFE65100)) {
                            EqualizerIcon(size = 18.dp, color = Color.White, onClick = {
                                if (isEditMode) onClick()
                                else state.cycleEqualizer()
                            })
                        }
                    }
                    LayoutTokenId.PIP -> {
                        val activity = LocalContext.current as? Activity
                        LayoutBubble(active = false) {
                            PiPIcon(size = 18.dp, color = Color.White, onClick = {
                                if (isEditMode) onClick()
                                else PipHelper.enterPip(activity, state.isPlaying, state.videoAspectRatio)
                            })
                        }
                    }
                    LayoutTokenId.BACKGROUND_PLAY -> {
                        LayoutBubble(active = state.backgroundPlay, activeColor = Color(0xFFE65100)) {
                            BackgroundPlayIcon(size = 18.dp, color = Color.White, onClick = {
                                if (isEditMode) onClick()
                                else state.toggleBackgroundPlay()
                            })
                        }
                    }
                    LayoutTokenId.SEEK_BACKWARD_10 -> {
                        Box(
                            modifier = Modifier
                                .size(buttonSize)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.15f))
                                .clickable {
                                    if (isEditMode) onClick()
                                    else {
                                        state.seekBy(-10_000)
                                        state.showToast("-10s")
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            SeekBack10Icon(color = Color.White, iconSize = 22.dp)
                        }
                    }
                    LayoutTokenId.SEEK_FORWARD_10 -> {
                        Box(
                            modifier = Modifier
                                .size(buttonSize)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.15f))
                                .clickable {
                                    if (isEditMode) onClick()
                                    else {
                                        state.seekBy(10_000)
                                        state.showToast("+10s")
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            SeekForward10Icon(color = Color.White, iconSize = 22.dp)
                        }
                    }
                    LayoutTokenId.AUDIO_TRACK -> {
                        LayoutBubble(active = false) {
                            HeadphonesIcon(color = Color.White, thickness = if (isGlass) 2.0f else 2.8f) {
                                if (isEditMode) onClick()
                                else {
                                    state.activeMenuPage = PlaybackMenuPage.AUDIO_TRACKS
                                    state.threeDotMenuOpen = true
                                }
                            }
                        }
                    }
                    LayoutTokenId.SCREENSHOT -> {
                        LayoutBubble(active = false) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .touchTarget()
                                    .clickable {
                                        if (isEditMode) onClick()
                                        else state.showToast("Frame captured")
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("📷", style = TextStyle(fontSize = 13.sp))
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
internal fun LayoutBubble(
    active: Boolean = false,
    activeColor: Color = Color.Transparent,
    content: @Composable () -> Unit
) {
    val colors = LocalFreedomColors.current
    val effectiveActiveColor = if (activeColor != Color.Transparent) activeColor else colors.playerAccent
    Box(
        modifier = Modifier
            .touchTarget()
            .size(34.dp)
            .clip(CircleShape)
            .background(if (active) effectiveActiveColor else Color.Black.copy(alpha = 0.50f))
            .border(0.75.dp, if (active) Color.Transparent else Color.White.copy(alpha = 0.20f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

