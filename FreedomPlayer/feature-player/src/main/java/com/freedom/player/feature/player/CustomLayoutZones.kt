package com.freedom.player.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*


/**
 * Visual bounding box container shown around zones during Edit Mode.
 */
@Composable
internal fun ZoneContainer(
    name: String,
    @Suppress("UNUSED_PARAMETER") zoneKey: String,
    isEditMode: Boolean,
    @Suppress("UNUSED_PARAMETER") isSelected: Boolean = false,
    isEmpty: Boolean = false,
    onSelect: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onAddClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (isEditMode) {
        Box(
            modifier = modifier
                .clickable { onSelect?.invoke() }
                .then(
                    if (isEmpty) {
                        Modifier
                            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(6.dp))
                            .padding(4.dp)
                    } else Modifier
                )
        ) {
            if (isEmpty) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "+ $name (Tap to Edit)",
                        style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                    )
                }
            } else {
                content()
            }
        }
    } else {
        Box(modifier = modifier) {
            content()
        }
    }
}


/**
 * Header Zone with Option B Elastic Title Compression:
 * [Back] [Spacer 1] ┆ [Title] [Elastic Spacer 2] ┆ [Actions]
 */
@Composable
internal fun CustomHeaderZone(
    tokens: List<CustomLayoutToken>,
    isGlass: Boolean,
    state: PlayerState,
    onBack: () -> Unit,
    isEditMode: Boolean,
    onTokenClick: (Int) -> Unit
) {
    val titleTokenIdx = tokens.indexOfFirst { it.type == LayoutTokenType.FURNITURE && it.id == LayoutTokenId.VIDEO_TITLE }

    // Check for elastic spacer right after the title
    val hasElasticTitleSpacer = titleTokenIdx >= 0 && titleTokenIdx + 1 < tokens.size &&
        tokens[titleTokenIdx + 1].type == LayoutTokenType.SPACER &&
        (tokens[titleTokenIdx + 1].spacerMode == SpacerMode.ELASTIC_TITLE_COMPRESS || tokens[titleTokenIdx + 1].spacerMode == SpacerMode.ELASTIC)

    val leftTokensWithIdx = tokens.mapIndexed { idx, t -> idx to t }
        .filter { (idx, t) -> (titleTokenIdx < 0 || idx < titleTokenIdx) && t.type != LayoutTokenType.STOPPER }

    val rightStartIndex = if (hasElasticTitleSpacer) titleTokenIdx + 2 else if (titleTokenIdx >= 0) titleTokenIdx + 1 else 0
    val rightTokensWithIdx = tokens.mapIndexed { idx, t -> idx to t }
        .filter { (idx, t) -> (titleTokenIdx < 0 || idx >= rightStartIndex) && t.type != LayoutTokenType.STOPPER }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left portion: up to title (supports horizontal scrolling when extra buttons added)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .horizontalScroll(rememberScrollState())
        ) {
            leftTokensWithIdx.forEach { (origIdx, token) ->
                RenderActionToken(
                    token = token,
                    state = state,
                    isGlass = isGlass,
                    onBack = onBack,
                    onRotate = {},
                    isEditMode = isEditMode,
                    onClick = { onTokenClick(origIdx) }
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Center portion: title + squeezable elastic spacer
        if (titleTokenIdx >= 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                BasicText(
                    state.videoTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable {
                            if (isEditMode) onTokenClick(titleTokenIdx)
                            else {
                                state.activeMenuPage = PlaybackMenuPage.MEDIA_INFO
                                state.threeDotMenuOpen = true
                            }
                        },
                    style = TextStyle(color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Normal)
                )

                if (hasElasticTitleSpacer) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        // Right portion: actions after title (supports horizontal scrolling bounded by Stoppers)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .horizontalScroll(rememberScrollState())
        ) {
            rightTokensWithIdx.forEach { (origIdx, token) ->
                RenderActionToken(
                    token = token,
                    state = state,
                    isGlass = isGlass,
                    onBack = onBack,
                    onRotate = {},
                    isEditMode = isEditMode,
                    onClick = { onTokenClick(origIdx) }
                )
            }
        }
    }
}


/**
 * Bottom Transport Zone rendering Seekbar, Timestamps, and optional transport actions.
 */
@Composable
internal fun CustomBottomTransportZone(
    tokens: List<CustomLayoutToken>,
    state: PlayerState,
    isGlass: Boolean,
    onBack: () -> Unit,
    onRotate: () -> Unit,
    isEditMode: Boolean,
    onTokenClick: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Timeline Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            tokens.forEachIndexed { idx, token ->
                when (token.id) {
                    LayoutTokenId.TIME_ELAPSED -> {
                        BasicText(
                            formatClockShort(state.positionMs),
                            style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                            modifier = Modifier.clickable(enabled = isEditMode) { onTokenClick(idx) }
                        )
                    }
                    LayoutTokenId.TIME_DURATION -> {
                        BasicText(
                            formatClockShort(state.durationMs),
                            style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                            modifier = Modifier.clickable(enabled = isEditMode) { onTokenClick(idx) }
                        )
                    }
                    LayoutTokenId.TIME_COMBINED -> {
                        BasicText(
                            "${formatClockShort(state.positionMs)} / ${formatClockShort(state.durationMs)}",
                            style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                            modifier = Modifier.clickable(enabled = isEditMode) { onTokenClick(idx) }
                        )
                    }
                    LayoutTokenId.SEEK_BAR -> {
                        Box(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            FreedomProgressBar(
                                progress = state.progress,
                                onSeek = { state.seekTo(it, exact = false) },
                                onTapSeek = { state.seekTo(it, exact = true) },
                                onSeekStarted = { state.onSeekStarted() },
                                onSeekEnded = { state.onSeekEnded(it) },
                                chapterBoundaries = if (state.enableChaptersInSeekbar) state.chapterBoundaryFractions else emptyList(),
                                bookmarkFractions = state.bookmarkFractions,
                                style = state.progressBarStyle,
                                thicknessMode = state.progressBarThickness,
                                activeColor = FreedomPalette.resolveProgressBarColor(state.progressBarColor, LocalFreedomColors.current.playerAccent),
                                tapToSeek = state.tapToSeek,
                                enableFineScrubbing = state.enableFineScrubbing,
                                scrubbingEngine = state.scrubbingEngine,
                                mpvSeekPrecision = state.mpvSeekPrecision,
                                onFineScrubHaptic = { state.triggerSeekbarHaptic() },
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
                        }
                    }
                    else -> {
                        if (token.type == LayoutTokenType.ACTION) {
                            RenderActionToken(
                                token = token,
                                state = state,
                                isGlass = isGlass,
                                onBack = onBack,
                                onRotate = onRotate,
                                isEditMode = isEditMode,
                                onClick = { onTokenClick(idx) }
                            )
                        }
                    }
                }
            }
        }
    }
}

