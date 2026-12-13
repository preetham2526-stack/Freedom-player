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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.onGloballyPositioned
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.components.*


/**
 * Top Header Slate rendering tokens sequentially with elastic expander splitting and auto-scroll support.
 */
@Composable
internal fun StudioHeaderSlate(
    tokens: List<StudioToken>,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onBack: () -> Unit,
    itemSpacingDp: Float = 8f,
    modifier: Modifier = Modifier
) {
    val titleToken = tokens.find { it.canonicalId == "video_title" }
    val elasticToken = tokens.find { it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.ELASTIC }
    val splitToken = titleToken ?: elasticToken

    if (splitToken != null) {
        val splitIdx = tokens.indexOf(splitToken)
        val leftTokens = tokens.take(splitIdx).filter { it.canonicalId != "video_title" && it != elasticToken }
        val rightTokens = tokens.drop(splitIdx + 1).filter { it.canonicalId != "video_title" && it != elasticToken }
        val titleAlignment = titleToken?.alignment ?: StudioAlignment.LEFT

        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compartment 1: Left actions (e.g. Back button), max width ~28%
            Row(
                modifier = Modifier
                    .widthIn(max = 240.dp)
                    .wrapContentWidth(Alignment.Start),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(itemSpacingDp.dp)
            ) {
                leftTokens.forEach { token ->
                    StudioTokenRenderer(
                        token = token,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = onBack,
                        onSwitchToPortrait = {}
                    )
                }
            }

            // Compartment 2: Video Title taking full remaining weighted width
            if (titleToken != null) {
                val titleSizeSp = (titleToken.fontSizeSp ?: 13.5f).sp
                val titleWeight = when (titleToken.fontWeightTier) {
                    "light" -> FontWeight.Light
                    "medium" -> FontWeight.Medium
                    "bold" -> FontWeight.Bold
                    else -> FontWeight.Normal
                }
                val titleLines = titleToken.maxLines.coerceIn(1, 2)
                val nudgeMod = if (titleToken.horizontalOffsetDp != 0f) Modifier.offset(x = titleToken.horizontalOffsetDp.dp) else Modifier
                val titleCustomPill = titleToken.customPillSpec
                val customSpec = if (titleToken.pillContainerMode == StudioPillContainerMode.CUSTOM && titleCustomPill != null) {
                    titleCustomPill.toUiPillSpec()
                } else null
                val baseSpec = customSpec ?: LocalStudioLayoutConfig.current.resolveMasterPillSpec().toUiPillSpec()
                val lockedHeightDp = if (titleLines == 1) baseSpec.heightDp else null
                val effectiveSpec = baseSpec.copy(
                    paddingHDp = 10f,
                    paddingVDp = if (lockedHeightDp != null) 0f else 4f,
                    heightDp = lockedHeightDp
                )
                val titleHasPill = StudioPillSizing.isTokenPillVisible(titleToken, isGlass)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    contentAlignment = when (titleAlignment) {
                        StudioAlignment.CENTER -> Alignment.Center
                        StudioAlignment.RIGHT -> Alignment.CenterEnd
                        else -> Alignment.CenterStart
                    }
                ) {
                    FreedomPill(
                        spec = effectiveSpec,
                        hasPill = titleHasPill,
                        modifier = Modifier.then(nudgeMod)
                    ) {
                        val textShadow = LocalPlayerTextShadow.current
                        BasicText(
                            state.videoTitle,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = titleSizeSp,
                                fontWeight = titleWeight,
                                shadow = textShadow,
                                textAlign = when (titleAlignment) {
                                    StudioAlignment.CENTER -> TextAlign.Center
                                    StudioAlignment.RIGHT -> TextAlign.End
                                    else -> TextAlign.Start
                                }
                            ),
                            maxLines = titleLines,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clickable {
                                    state.activeMenuPage = PlaybackMenuPage.MEDIA_INFO
                                    state.threeDotMenuOpen = true
                                }
                                .padding(horizontal = 4.dp)
                        )
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }

            // Compartment 3: Right utility tools (Cast, HW, CC, Bookmark, ⋮, etc.)
            // Hard barrier with internal horizontal scrolling so adding many tools never pushes the title!
            Row(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .wrapContentWidth(Alignment.End)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(itemSpacingDp.dp)
            ) {
                rightTokens.forEach { token ->
                    StudioTokenRenderer(
                        token = token,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = onBack,
                        onSwitchToPortrait = {}
                    )
                }
            }
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tokens.forEach { token ->
                StudioTokenRenderer(
                    token = token,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = onBack,
                    onSwitchToPortrait = {}
                )
            }
        }
    }
}


/**
 * Auxiliary Tool Shelf floating beneath the header bar.
 */
@Composable
internal fun StudioToolShelf(
    tokens: List<StudioToken>,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onSwitchToPortrait: () -> Unit,
    modifier: Modifier = Modifier
) {
    val leftTokens = tokens.filter { it.alignment == StudioAlignment.LEFT || (it.alignment.isBlank() && it == tokens.firstOrNull()) }
    val centerTokens = tokens.filter { it.alignment == StudioAlignment.CENTER }
    val rightTokens = tokens.filter { it.alignment == StudioAlignment.RIGHT }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left-aligned group
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            leftTokens.forEach { token ->
                StudioTokenRenderer(
                    token = token,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = {},
                    onSwitchToPortrait = onSwitchToPortrait
                )
            }
        }

        Spacer(Modifier.weight(1f))

        // Center-aligned group
        if (centerTokens.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                centerTokens.forEach { token ->
                    StudioTokenRenderer(
                        token = token,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = {},
                        onSwitchToPortrait = onSwitchToPortrait
                    )
                }
            }
            Spacer(Modifier.weight(1f))
        }

        // Right-aligned group
        if (rightTokens.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rightTokens.forEach { token ->
                    StudioTokenRenderer(
                        token = token,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = {},
                        onSwitchToPortrait = onSwitchToPortrait
                    )
                }
            }
        }
    }
}


/**
 * Center Stage playback controls.
 */
@Composable
internal fun StudioCenterStage(
    tokens: List<StudioToken>,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        CompositionLocalProvider(LocalStudioIsHero provides true) {
            tokens.forEach { token ->
                StudioTokenRenderer(
                    token = token,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = {},
                    onSwitchToPortrait = {}
                )
            }
        }
    }
}


/**
 * Vertical Thumb Strip for left or right screen edge reach.
 */
@Composable
internal fun StudioVerticalStrip(
    tokens: List<StudioToken>,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onSwitchToPortrait: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tokens.forEach { token ->
            StudioTokenRenderer(
                token = token,
                state = state,
                isGlass = isGlass,
                isMorphe = isMorphe,
                onBack = {},
                onSwitchToPortrait = onSwitchToPortrait
            )
        }
    }
}


/**
 * Bottom Transport Area rendering above-progress shelf, progress bar, and transport controls.
 */
@Composable
internal fun StudioAboveProgressShelf(
    tokens: List<StudioToken>,
    hasLeftThumb: Boolean,
    hasRightThumb: Boolean,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onSwitchToPortrait: () -> Unit,
    modifier: Modifier = Modifier
) {
    val startClearance = if (hasLeftThumb) 56.dp else 0.dp
    val endClearance = if (hasRightThumb) 56.dp else 0.dp
    val rigidStopper = tokens.find { it.type == StudioTokenType.RIGID_STOPPER }

    if (rigidStopper != null) {
        val stopperIdx = tokens.indexOf(rigidStopper)
        val leftTokens = tokens.take(stopperIdx).filter { it.type != StudioTokenType.RIGID_STOPPER }
        val rightTokens = tokens.drop(stopperIdx + 1).filter { it.type != StudioTokenType.RIGID_STOPPER }

        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .padding(start = startClearance, end = endClearance)
        ) {
            val totalW = maxWidth
            val barrierX = (clampStopperOffsetsDp(
                stoppers = listOf(rigidStopper),
                sectionTokens = tokens,
                totalSpanDp = totalW.value,
                isVertical = false,
                isMasterGlass = isGlass
            ).firstOrNull() ?: resolveStopperOffsetDp(rigidStopper, totalW.value)).dp

            Box(
                modifier = Modifier
                    .width(barrierX)
                    .align(Alignment.CenterStart)
                    .padding(end = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    leftTokens.forEach { token ->
                        StudioTokenRenderer(
                            token = token,
                            state = state,
                            isGlass = isGlass,
                            isMorphe = isMorphe,
                            onBack = {},
                            onSwitchToPortrait = onSwitchToPortrait
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(totalW - barrierX)
                    .align(Alignment.CenterEnd)
                    .padding(start = 4.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rightTokens.forEach { token ->
                        StudioTokenRenderer(
                            token = token,
                            state = state,
                            isGlass = isGlass,
                            isMorphe = isMorphe,
                            onBack = {},
                            onSwitchToPortrait = onSwitchToPortrait
                        )
                    }
                }
            }
        }
    } else {
        val anchoredSpacerIdx = tokens.indexOfFirst { it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.FIXED }
        val hasElastic = tokens.any { it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.ELASTIC }

        if (anchoredSpacerIdx != -1) {
            val spacerToken = tokens[anchoredSpacerIdx]
            val leftTokens = tokens.take(anchoredSpacerIdx).filter { it.type != StudioTokenType.SPACER }
            val rightTokens = tokens.drop(anchoredSpacerIdx + 1).filter { it.type != StudioTokenType.SPACER }

            BoxWithConstraints(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(start = startClearance, end = endClearance)
            ) {
                val totalW = maxWidth
                val minLeftSpan = calculateCompartmentMinSpanDp(
                    tokens = leftTokens,
                    itemSpacingDp = 6f,
                    isVertical = false,
                    isMasterGlass = isGlass,
                    totalSpanDp = totalW.value
                )
                val minRightSpan = calculateCompartmentMinSpanDp(
                    tokens = rightTokens,
                    itemSpacingDp = 6f,
                    isVertical = false,
                    isMasterGlass = isGlass,
                    totalSpanDp = totalW.value
                )
                val (startDpVal, endDpVal) = resolveSpacerCorridor(
                    token = spacerToken,
                    totalWidthDp = totalW.value,
                    minStartDp = minLeftSpan,
                    maxEndDp = totalW.value - minRightSpan
                )
                val startX = startDpVal.dp
                val endX = endDpVal.dp

                Box(
                    modifier = Modifier
                        .width(startX)
                        .align(Alignment.CenterStart),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        leftTokens.forEach { token ->
                            StudioTokenRenderer(
                                token = token,
                                state = state,
                                isGlass = isGlass,
                                isMorphe = isMorphe,
                                onBack = {},
                                onSwitchToPortrait = onSwitchToPortrait,
                                totalWidthDp = totalW.value
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .offset(x = endX)
                        .width((totalW - endX).coerceAtLeast(0.dp))
                        .align(Alignment.CenterStart),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rightTokens.forEach { token ->
                            StudioTokenRenderer(
                                token = token,
                                state = state,
                                isGlass = isGlass,
                                isMorphe = isMorphe,
                                onBack = {},
                                onSwitchToPortrait = onSwitchToPortrait,
                                totalWidthDp = totalW.value
                            )
                        }
                    }
                }
            }
        } else {
            val leftTokens = if (hasElastic) {
                val elasticIdx = tokens.indexOfFirst { it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.ELASTIC }
                tokens.take(elasticIdx).filter { it.type != StudioTokenType.SPACER || it.spacerMode != StudioSpacerMode.ELASTIC }
            } else {
                tokens.filter { it.alignment == StudioAlignment.LEFT || (it.alignment.isBlank() && it == tokens.firstOrNull()) }
            }

            val rightTokens = if (hasElastic) {
                val elasticIdx = tokens.indexOfFirst { it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.ELASTIC }
                tokens.drop(elasticIdx + 1).filter { it.type != StudioTokenType.SPACER || it.spacerMode != StudioSpacerMode.ELASTIC }
            } else {
                tokens.filter { it.alignment == StudioAlignment.RIGHT }
            }

            val centerTokens = if (hasElastic) emptyList() else tokens.filter { it.alignment == StudioAlignment.CENTER }

            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(start = startClearance, end = endClearance),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    leftTokens.forEach { token ->
                        StudioTokenRenderer(
                            token = token,
                            state = state,
                            isGlass = isGlass,
                            isMorphe = isMorphe,
                            onBack = {},
                            onSwitchToPortrait = onSwitchToPortrait
                        )
                    }
                }

                val elasticToken = tokens.find { it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.ELASTIC }
                val minFloor = (elasticToken?.minElasticWidthDp ?: 2f).dp
                Spacer(Modifier.widthIn(min = minFloor).weight(1f, fill = false))

                if (centerTokens.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        centerTokens.forEach { token ->
                            StudioTokenRenderer(
                                token = token,
                                state = state,
                                isGlass = isGlass,
                                isMorphe = isMorphe,
                                onBack = {},
                                onSwitchToPortrait = onSwitchToPortrait
                            )
                        }
                    }
                    Spacer(Modifier.widthIn(min = minFloor).weight(1f, fill = false))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rightTokens.forEach { token ->
                        StudioTokenRenderer(
                            token = token,
                            state = state,
                            isGlass = isGlass,
                            isMorphe = isMorphe,
                            onBack = {},
                            onSwitchToPortrait = onSwitchToPortrait
                        )
                    }
                }
            }
        }
    }
}


@Composable
internal fun StudioProgressBarShelf(
    tokens: List<StudioToken>,
    hasLeftThumb: Boolean,
    hasRightThumb: Boolean,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tokens.forEach { token ->
            StudioTransportTokenRenderer(
                token = token,
                state = state,
                isGlass = isGlass,
                isMorphe = isMorphe,
                onSwitchToPortrait = {}
            )
        }
    }
}


@Composable
internal fun StudioTransportRow(
    tokens: List<StudioToken>,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onSwitchToPortrait: () -> Unit,
    onProgressAndTransportHeight: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { onProgressAndTransportHeight(it.size.height) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tokens.forEach { token ->
            StudioTransportTokenRenderer(
                token = token,
                state = state,
                isGlass = isGlass,
                isMorphe = isMorphe,
                onSwitchToPortrait = onSwitchToPortrait
            )
        }
    }
}

