package com.freedom.player.feature.player

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*
import `is`.xyz.mpv.MPVLib
import kotlin.math.abs

internal val CinemaGlassBg = Color(0xB818181C)
internal val CinemaGlassBorder = Color.White.copy(alpha = 0.14f)

internal fun Modifier.cinemaGlassCapsule(
    shape: Shape = RoundedCornerShape(50),
    bg: Color = CinemaGlassBg,
    borderColor: Color = CinemaGlassBorder
): Modifier = this
    .clip(shape)
    .background(bg)
    .border(0.75.dp, borderColor, shape)

private fun formatPortraitAspectLabel(ratio: Float?): String {
    if (ratio == null || ratio <= 0f) return ""
    return when {
        abs(ratio - 16f / 9f) < 0.08f -> "16:9"
        abs(ratio - 4f / 3f) < 0.08f -> "4:3"
        abs(ratio - 21f / 9f) < 0.12f -> "21:9"
        abs(ratio - 9f / 16f) < 0.08f -> "9:16"
        abs(ratio - 1f) < 0.06f -> "1:1"
        else -> String.format(java.util.Locale.US, "%.2f:1", ratio)
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Suppress("UNUSED_PARAMETER")
@Composable
internal fun PortraitTopBar(
    state: PlayerState,
    onBack: () -> Unit,
    latchedBars: PaddingValues,
    onOpenSettings: () -> Unit = {},
    onRotate: () -> Unit = {}
) {
    // In State 1 (fullscreen), add status bar clearance and a soft top cinema gradient scrim.
    // In State 2 (YouTube mode), the video surface container is already positioned below the status bar,
    // so topPadding is 0.dp to keep the top bar flush with the video top edge (YouTube style).
    val topPad = if (state.panelOpen) 0.dp else latchedBars.calculateTopPadding()
    val colors = LocalFreedomColors.current
    val showTitle = true

    val containerMod = if (!state.panelOpen) {
        Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.80f), Color.Transparent)
                )
            )
            .padding(top = topPad)
    } else {
        Modifier.padding(top = topPad)
    }

    Column(modifier = containerMod) {
        if (!state.panelOpen) {
            // State 1 Cinema Glass Unified Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(36.dp)
                        .cinemaGlassCapsule(CircleShape)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    BackIcon(color = Color.White, size = 19.dp)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.MEDIA_INFO)
                        },
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (showTitle) {
                        BasicText(
                            text = cleanDisplayTitle(state.videoTitle),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                shadow = LocalPlayerTextShadow.current
                            )
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable {
                                    state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.DECODER)
                                }
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            BasicText(
                                text = state.effectiveDecoderBadge,
                                style = TextStyle(
                                    color = Color.White.copy(alpha = 0.90f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        val aspectLabel = formatPortraitAspectLabel(state.videoAspectRatio)
                        if (aspectLabel.isNotEmpty()) {
                            BasicText(
                                text = aspectLabel,
                                style = TextStyle(
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }

                        if (state.isHdrVideo) {
                            val isSdr = state.hdrMode == "sdr"
                            val badgeBorderColor = if (isSdr) Color.Gray.copy(alpha = 0.5f) else Color(0xFFE5A00D).copy(alpha = 0.7f)
                            val badgeBgColor = if (isSdr) Color.White.copy(alpha = 0.05f) else Color(0xFFE5A00D).copy(alpha = 0.2f)
                            val badgeTextColor = if (isSdr) Color(0xFFAAAAAA) else Color(0xFFFFC107)
                            val displayText = when (state.hdrMode) {
                                "hdr" -> "${state.videoHdrType} • HDR"
                                "sdr" -> "${state.videoHdrType} • SDR"
                                else -> state.videoHdrType
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(badgeBgColor)
                                    .border(0.75.dp, badgeBorderColor, RoundedCornerShape(4.dp))
                                    .clickable {
                                        val nextMode = when (state.hdrMode) {
                                            "auto" -> "hdr"
                                            "hdr" -> "sdr"
                                            else -> "auto"
                                        }
                                        state.hdrMode = nextMode
                                        val label = when (nextMode) {
                                            "hdr" -> "HDR: Always ON (10-bit)"
                                            "sdr" -> "HDR: OFF (Tone-mapped to SDR)"
                                            else -> "HDR: Auto Dynamic"
                                        }
                                        state.showToast(label)
                                    }
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                BasicText(
                                    displayText,
                                    style = TextStyle(
                                        color = badgeTextColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                // Right unified frosted action capsule
                Row(
                    modifier = Modifier
                        .cinemaGlassCapsule()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val showDropdown = (state.quickActionsStyle == "header_dropdown")
                    if (showDropdown) {
                        QuickPanelTriggerButton(
                            isOpen = state.quickHeaderPanelOpen,
                            onClick = {
                                state.quickHeaderPanelOpen = !state.quickHeaderPanelOpen
                                state.resetControlsTimeout()
                            }
                        )
                    }
                    CastButton(state = state, size = 18.dp, buttonSize = 32.dp)
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .then(
                                if (state.subtitlesEnabled) {
                                    Modifier.background(colors.playerAccent.copy(alpha = 0.24f))
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        CCIcon(
                            enabled = state.subtitlesEnabled,
                            size = 18.dp,
                            color = if (state.subtitlesEnabled) colors.playerAccent else Color.White.copy(alpha = 0.85f),
                            onClick = {
                                state.subtitlesEnabled = !state.subtitlesEnabled
                                MPVLib.command(arrayOf("cycle", "sub"))
                                state.showToast(if (state.subtitlesEnabled) "Subtitles On" else "Subtitles Off")
                            },
                            onLongClick = {
                                state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.SUBTITLES)
                            }
                        )
                    }
                    Box(
                        modifier = Modifier.size(30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ThreeDotsIcon(color = Color.White, size = 19.dp) {
                            state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.ROOT)
                        }
                    }
                }
            }
        } else {
            // State 2 YouTube Portrait Header (preserved untouched)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChevronDownIcon(color = Color.White, iconSize = 22.dp) { onBack() }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    CastButton(state = state)
                    CCIcon(
                        enabled = state.subtitlesEnabled,
                        size = 20.dp,
                        onClick = {
                            state.subtitlesEnabled = !state.subtitlesEnabled
                            MPVLib.command(arrayOf("cycle", "sub"))
                            state.showToast(if (state.subtitlesEnabled) "Subtitles On" else "Subtitles Off")
                        },
                        onLongClick = {
                            state.activeMenuPage = PlaybackMenuPage.SUBTITLES
                            state.threeDotMenuOpen = true
                        }
                    )
                    ThreeDotsIcon(color = Color.White) {
                        state.activeMenuPage = PlaybackMenuPage.ROOT
                        state.threeDotMenuOpen = !state.threeDotMenuOpen
                    }
                }
            }
        }

        // Complete Glass Header Quick Actions Panel (header_dropdown mode)
        AnimatedVisibility(
            visible = !state.panelOpen && state.quickActionsStyle == "header_dropdown" && state.quickHeaderPanelOpen,
            enter = expandVertically(tween(250, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(150)),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            HeaderQuickActionsStrip(
                state = state,
                onRotate = onRotate
            )
        }
    }
}

