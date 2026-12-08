package com.freedom.player.feature.player

import android.app.Activity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*
import `is`.xyz.mpv.MPVLib
import com.freedom.player.core.ui.R

/**
 * Dropdown trigger button placed immediately next to the video title in the top bar.
 * Renders an elegant translucent glass pill with an animated rotating chevron (⌄ ↔ ⌃).
 */
@Composable
fun QuickPanelTriggerButton(
    isOpen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (isOpen) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "quickPanelChevronRotation"
    )
    val accent = LocalFreedomColors.current.accent

    Box(
        modifier = modifier
            .size(width = 30.dp, height = 28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isOpen) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f)
            )
            .border(
                1.dp,
                if (isOpen) accent.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.25f),
                RoundedCornerShape(8.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.rotate(rotation),
            contentAlignment = Alignment.Center
        ) {
            ChevronDownIcon(
                color = if (isOpen) accent else Color.White,
                thickness = 2.4f
            )
        }
    }
}

/**
 * Complete Glass Panel alternative to the floating bubble stack.
 * Runs directly underneath the top bar as a horizontally-scrollable strip with
 * 13 dedicated actions in exact specified order:
 * Group 1: Rotate, Lock, Repeat, Shuffle, Playback Speed, Mute/Audio, Audio EQ, PiP, Background Play
 * --- Vertical Glass Divider ---
 * Group 2: Cast, Subtitles, HW Decoder, Bookmarks
 */
@Composable
fun HeaderQuickActionsStrip(
    state: PlayerState,
    onRotate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activity = LocalContext.current as? Activity
    val accent = LocalFreedomColors.current.accent
    val scrollState = rememberScrollState()

    // Complete Crystal Glass surface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.38f))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.05f)
                    )
                )
            )
            .border(
                BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ==================== GROUP 1: QUICK CONTROLS ====================

            // 1. Rotate
            GlassActionChip(
                active = false,
                onClick = {
                    onRotate()
                    state.resetControlsTimeout()
                },
                onLongClick = {
                    state.activeMenuPage = PlaybackMenuPage.VIDEO_ROTATION
                    state.threeDotMenuOpen = true
                }
            ) {
                RotateIcon(size = 19.dp, color = Color.White)
            }

            // 2. Lock
            GlassActionChip(
                active = state.isLocked,
                onClick = {
                    state.triggerHaptic()
                    state.isLocked = true
                }
            ) {
                val lockRes = if (state.isLocked) R.drawable.ic_m3_lock else R.drawable.ic_m3_lock_open
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(lockRes),
                    contentDescription = "Lock",
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White),
                    modifier = Modifier.size(19.dp)
                )
            }

            // 3. Repeat Mode
            val loopActive = state.loopState != LoopState.OFF
            GlassActionChip(
                active = loopActive,
                activeColor = Color.White,
                onClick = {
                    state.cycleLoop()
                    state.showToast("Loop: ${state.loopState}")
                    state.resetControlsTimeout()
                },
                onLongClick = {
                    state.activeMenuPage = PlaybackMenuPage.REPEAT
                    state.threeDotMenuOpen = true
                }
            ) {
                LoopIcon(
                    state = state.loopState,
                    size = 19.dp,
                    color = Color.White
                )
            }

            // 4. Shuffle Mode
            GlassActionChip(
                active = state.isShuffleOn,
                activeColor = Color.White,
                onClick = {
                    state.toggleShuffle()
                    state.resetControlsTimeout()
                },
                onLongClick = {
                    state.activeMenuPage = PlaybackMenuPage.CAT_PLAYBACK
                    state.threeDotMenuOpen = true
                }
            ) {
                ShuffleIcon(
                    color = Color.White,
                    size = 19.dp
                )
            }

            // 5. Playback Speed
            val speedActive = state.playbackSpeed != 1f
            val speedAlpha = if (speedActive) 1.0f else 0.55f
            GlassActionChip(
                active = speedActive,
                activeColor = Color.White,
                onClick = {
                    state.cycleSpeed()
                    state.showToast("Speed: ${state.playbackSpeed}x")
                    state.resetControlsTimeout()
                },
                onLongClick = {
                    state.activeMenuPage = PlaybackMenuPage.SPEED
                    state.threeDotMenuOpen = true
                }
            ) {
                BasicText(
                    "${state.playbackSpeed}x",
                    style = TextStyle(
                        color = Color.White.copy(alpha = speedAlpha),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            // 6. Mute / Audio
            GlassActionChip(
                active = state.isMuted,
                activeColor = Color.White,
                onClick = {
                    state.toggleMute()
                    state.showToast(if (state.isMuted) "Muted" else "Unmuted")
                    state.resetControlsTimeout()
                },
                onLongClick = {
                    state.activeMenuPage = PlaybackMenuPage.AUDIO_TRACKS
                    state.threeDotMenuOpen = true
                }
            ) {
                MuteSpeakerIcon(
                    isMuted = state.isMuted,
                    size = 19.dp,
                    color = Color.White
                )
            }

            // 7. Audio EQ
            val eqActive = state.equalizerPreset != "Flat"
            val eqAlpha = if (eqActive) 1.0f else 0.45f
            GlassActionChip(
                active = eqActive,
                activeColor = Color.White,
                onClick = {
                    state.cycleEqualizer()
                    state.resetControlsTimeout()
                },
                onLongClick = {
                    state.activeMenuPage = PlaybackMenuPage.AUDIO_EQUALIZER
                    state.threeDotMenuOpen = true
                }
            ) {
                EqualizerIcon(
                    size = 19.dp,
                    color = Color.White.copy(alpha = eqAlpha)
                )
            }

            // 8. PiP (Picture in Picture)
            GlassActionChip(
                active = false,
                onClick = {
                    PipHelper.enterPip(activity, state.isPlaying, state.videoAspectRatio)
                }
            ) {
                PiPIcon(size = 19.dp, color = Color.White)
            }

            // 9. Background Audio Play
            val bgActive = state.backgroundPlay
            GlassActionChip(
                active = bgActive,
                activeColor = Color.White,
                onClick = {
                    state.toggleBackgroundPlay()
                    state.resetControlsTimeout()
                },
                onLongClick = {
                    state.activeMenuPage = PlaybackMenuPage.CAT_AUDIO_SUBTITLES
                    state.threeDotMenuOpen = true
                }
            ) {
                BackgroundPlayIcon(
                    active = bgActive,
                    size = 19.dp,
                    color = Color.White
                )
            }

            // ==================== VERTICAL GLASS DIVIDER ====================
            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .width(1.dp)
                    .height(24.dp)
                    .background(Color.White.copy(alpha = 0.28f))
            )

            // ==================== GROUP 2: MEDIA EXTENSIONS ====================

            // 10. Cast
            GlassActionChip(
                active = state.isCasting,
                activeColor = Color.White,
                onClick = {
                    state.activeMenuPage = PlaybackMenuPage.CAST
                    state.threeDotMenuOpen = true
                },
                onLongClick = {
                    state.activeMenuPage = PlaybackMenuPage.CAST
                    state.threeDotMenuOpen = true
                }
            ) {
                CastButton(state = state, size = 19.dp)
            }

            // 11. Subtitles (CC)
            GlassActionChip(
                active = state.subtitlesEnabled,
                activeColor = Color.White,
                onClick = {
                    state.subtitlesEnabled = !state.subtitlesEnabled
                    MPVLib.command(arrayOf("cycle", "sub"))
                    state.showToast(if (state.subtitlesEnabled) "Subtitles On" else "Subtitles Off")
                    state.resetControlsTimeout()
                },
                onLongClick = {
                    state.activeMenuPage = PlaybackMenuPage.SUBTITLES
                    state.threeDotMenuOpen = true
                }
            ) {
                CCIcon(
                    enabled = state.subtitlesEnabled,
                    size = 19.dp,
                    onClick = {
                        state.subtitlesEnabled = !state.subtitlesEnabled
                        MPVLib.command(arrayOf("cycle", "sub"))
                        state.showToast(if (state.subtitlesEnabled) "Subtitles On" else "Subtitles Off")
                        state.resetControlsTimeout()
                    },
                    onLongClick = {
                        state.activeMenuPage = PlaybackMenuPage.SUBTITLES
                        state.threeDotMenuOpen = true
                    }
                )
            }

            // 12. HW Decoder
            GlassActionChip(
                active = false,
                onClick = {
                    state.cycleDecoderMode()
                    state.resetControlsTimeout()
                },
                onLongClick = {
                    state.activeMenuPage = PlaybackMenuPage.DECODER
                    state.threeDotMenuOpen = true
                }
            ) {
                BasicText(
                    state.effectiveDecoderBadge,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            // 13. Bookmarks & Chapters
            val hasBookmarks = state.bookmarks.isNotEmpty()
            GlassActionChip(
                active = hasBookmarks,
                activeColor = Color.White,
                onClick = {
                    state.panelOpen = false
                    state.quickHeaderPanelOpen = false
                    state.pauseForOverlay()
                    state.activeMenuPage = PlaybackMenuPage.ADD_BOOKMARK
                    state.threeDotMenuOpen = true
                },
                onLongClick = {
                    state.activeMenuPage = PlaybackMenuPage.BOOKMARKS
                    state.threeDotMenuOpen = true
                }
            ) {
                BookmarkIcon(
                    active = hasBookmarks,
                    color = Color.White,
                    iconSize = 19.dp
                )
            }
        }
    }
}

/**
 * Individual action chip within the complete glass panel.
 * Translucent pill with crisp border and clean touch boundary.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassActionChip(
    active: Boolean,
    activeColor: Color = Color.White,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .widthIn(min = 36.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (active) activeColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f)
            )
            .border(
                1.dp,
                if (active) activeColor.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.16f),
                RoundedCornerShape(9.dp)
            )
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                }
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
