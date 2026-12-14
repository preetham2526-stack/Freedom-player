package com.freedom.player.feature.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.components.*
import androidx.compose.ui.layout.onGloballyPositioned

@Composable
internal fun PortraitPositionText(
    state: PlayerState,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle(
        color = Color.White.copy(alpha = 0.85f),
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
        shadow = LocalPlayerTextShadow.current
    )
) {
    BasicText(
        text = formatClockShort(state.positionMs),
        modifier = modifier,
        style = style
    )
}

@Composable
internal fun PortraitCombinedTimeBadge(
    state: PlayerState,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle(
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
        shadow = LocalPlayerTextShadow.current
    )
) {
    BasicText(
        text = "${formatClockShort(state.positionMs)} / ${formatClockShort(state.durationMs)}",
        modifier = modifier,
        style = style
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PortraitBottomControls(state: PlayerState, onSwitchToLandscape: () -> Unit, latchedBars: PaddingValues) {
    val scrubAlpha by animateFloatAsState(
        targetValue = if (state.shouldFadeChromeForScrub) 0f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "portraitScrubAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned {
                state.bottomControlsHeightPx = it.size.height
            }
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(bottom = latchedBars.calculateBottomPadding())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(state.videoPath)
        if (state.chapters.isNotEmpty() || ytSession != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = scrubAlpha },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.chapters.isNotEmpty()) {
                    val activeChapter = state.currentChapterTitle.trim()
                        .takeIf { it.isNotBlank() && !it.equals("No chapters", ignoreCase = true) }
                        ?: "Chapters (${state.chapters.size})"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .cinemaGlassCapsule()
                            .clickable {
                                state.threeDotMenuOpen = false
                                state.activePanelTab = "chapters"
                                state.isYouTubeChaptersSheetOpen = true
                                state.panelOpen = true
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        ChapterListIcon(color = Color.White.copy(alpha = 0.90f), iconSize = 14.dp) {
                            state.threeDotMenuOpen = false
                            state.activePanelTab = "chapters"
                            state.isYouTubeChaptersSheetOpen = true
                            state.panelOpen = true
                        }
                        BasicText(
                            text = activeChapter,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.widthIn(max = 200.dp)
                        )
                        BasicText(
                            text = "›",
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                if (ytSession != null) {
                    Box(
                        modifier = Modifier
                            .cinemaGlassCapsule()
                            .combinedClickable(
                                onClick = {
                                    state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.YOUTUBE_QUALITY)
                                },
                                onLongClick = {
                                    val targetIdx = ytSession.resolved.qualities.indexOfFirst { it.height <= 360 }
                                        .takeIf { it >= 0 } ?: (ytSession.resolved.qualities.size - 1)
                                    state.onSelectYouTubeQuality?.invoke(targetIdx)
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = ytSession.activeQuality?.label ?: "HD",
                            maxLines = 1,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PortraitCapsuleScrubber(
                progress = state.progress,
                onSeek = { state.seekTo(it, exact = false) },
                onTapSeek = { state.seekTo(it, exact = true) },
                onSeekStarted = { state.onSeekStarted() },
                onSeekEnded = { state.onSeekEnded(it) },
                chapterBoundaries = if (state.enableChaptersInSeekbar) state.chapterBoundaryFractions else emptyList(),
                bookmarkFractions = state.bookmarkFractions,
                tapToSeek = state.tapToSeek,
                enableFineScrubbing = state.enableFineScrubbing,
                scrubbingEngine = state.scrubbingEngine,
                mpvSeekPrecision = state.mpvSeekPrecision,
                onFineScrubHaptic = { state.triggerSeekbarHaptic() },
                barContainerHeight = 28.dp,
                thumbnailPreview = if (state.enableSeekbarThumbnailPreview && state.controlsVisible) { frac, thumbX, width ->
                    FloatingSeekbarThumbnailPreview(
                        videoPath = state.videoPath,
                        durationMs = state.durationMs,
                        scrubFraction = frac,
                        thumbXPx = thumbX,
                        containerWidthPx = width,
                        chapters = state.chapters
                    )
                } else null,
                onPullUpFilmstrip = if (state.enableSeekbarFilmstripGallery && state.controlsVisible) {
                    { state.openFilmstripGallery() }
                } else null,
                modifier = Modifier.fillMaxWidth()
            )
            // Timestamps aligned 1:1 with Cinema Capsule Scrubber track edges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = scrubAlpha },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PortraitPositionText(
                    state,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                        shadow = LocalPlayerTextShadow.current
                    )
                )
                BasicText(
                    formatClockShort(state.durationMs),
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                        shadow = LocalPlayerTextShadow.current
                    )
                )
            }
        }

        // Cinema Glass Transport Deck: Lock (glass), Prev, Play/Pause (46dp hero), Next, Rotate (glass)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 6.dp)
                .graphicsLayer { alpha = scrubAlpha },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(40.dp)
                    .cinemaGlassCapsule(CircleShape)
                    .clickable {
                        state.triggerLockHaptic()
                        state.isLocked = true
                    },
                contentAlignment = Alignment.Center
            ) {
                SolidLockIcon(color = Color.White.copy(alpha = 0.90f), size = 19.dp)
            }

            PrevIcon(color = Color.White) { state.jumpChapter(forward = false) }

            com.freedom.player.core.ui.components.SpringPlayPauseButton(
                isPlaying = state.isPlaying,
                onToggle = { state.togglePlay() },
                circleSize = 46.dp,
                iconSize = 24.dp,
                iconColor = Color.Black,
                circleBackgroundColor = Color.White
            )

            NextIcon(color = Color.White) { state.jumpChapter(forward = true) }

            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(40.dp)
                    .cinemaGlassCapsule(CircleShape)
                    .combinedClickable(
                        onClick = onSwitchToLandscape,
                        onLongClick = {
                            state.openDockedSettingsFromPortraitState1(PlaybackMenuPage.VIDEO_ROTATION)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                RotateIcon(color = Color.White.copy(alpha = 0.90f), size = 19.dp)
            }
        }
    }
}
