package com.freedom.player.feature.player

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.components.*
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot


/**
 * Sandboxed player runtime overlay for Mode 5 (Custom Layout Studio).
 * Completely decoupled from LandscapeCenterControls and LandscapeBottomControls.
 */
@OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
fun CustomStudioChrome(
    state: PlayerState,
    config: StudioLayoutConfig,
    onBack: () -> Unit,
    latchedBars: PaddingValues,
    onSwitchToPortrait: () -> Unit,
    fullWidthDp: Float? = null,
    animMode: String = "fade",
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val isStaggered = (animMode == "staggered" || animMode == "glide") && animatedVisibilityScope != null
    val topGlideMod = if (isStaggered) {
        with(animatedVisibilityScope!!) {
            Modifier.animateEnterExit(
                enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { -it / 3 } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { -it / 3 } + fadeOut(tween(180))
            )
        }
    } else Modifier
    val bottomGlideMod = if (isStaggered) {
        with(animatedVisibilityScope!!) {
            Modifier.animateEnterExit(
                enter = slideInVertically(tween(250, delayMillis = 35, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(220, delayMillis = 35)),
                exit = slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(180))
            )
        }
    } else Modifier
    val leftGlideMod = if (isStaggered) {
        with(animatedVisibilityScope!!) {
            Modifier.animateEnterExit(
                enter = slideInHorizontally(tween(240, delayMillis = 20, easing = FastOutSlowInEasing)) { -it / 3 } + fadeIn(tween(220, delayMillis = 20)),
                exit = slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it / 3 } + fadeOut(tween(160))
            )
        }
    } else Modifier
    val rightGlideMod = if (isStaggered) {
        with(animatedVisibilityScope!!) {
            Modifier.animateEnterExit(
                enter = slideInHorizontally(tween(240, delayMillis = 20, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(220, delayMillis = 20)),
                exit = slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(160))
            )
        }
    } else Modifier
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val clearance = rememberLandscapeEdgeClearance(includeNavBar = state.showNavBarInPlayer)
    val isSqueezed = fullWidthDp != null

    val startMargin = when {
        clearance.hasNavOnStart -> with(density) { clearance.startPx.toDp() } + 8.dp
        clearance.hasCutoutOnStart -> with(density) { clearance.startPx.toDp() } + 4.dp
        clearance.hasCutoutOnEnd && !clearance.hasNavOnStart -> with(density) { clearance.endPx.toDp() } + 4.dp
        else -> 8.dp
    }

    val targetEndMargin = when {
        isSqueezed -> 8.dp
        clearance.hasNavOnEnd -> with(density) { clearance.endPx.toDp() } + 8.dp
        clearance.hasCutoutOnEnd -> with(density) { clearance.endPx.toDp() } + 4.dp
        clearance.hasCutoutOnStart && !clearance.hasNavOnEnd -> with(density) { clearance.startPx.toDp() } + 4.dp
        else -> 8.dp
    }

    val endMargin by animateDpAsState(
        targetValue = targetEndMargin,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "customStudioEndMargin"
    )

    // Dynamic top/bottom safe insets for tablet landscape camera cutouts (e.g. Tab S9 Ultra),
    // bottom taskbars (Android 12L-14 / DeX), and player status bar toggles.
    // Evaluates to 0.dp on standard phones with hidden bars and short-edge cutouts.
    // Static stable top safe inset: prevents asynchronous OS status bar dispatch jitter/sliding
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val topMargin = maxOf(cutoutTop, 10.dp)

    val navBarBottom = if (state.showNavBarInPlayer) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else 0.dp
    val cutoutBottom = WindowInsets.displayCutout.asPaddingValues().calculateBottomPadding()
    val bottomMargin = maxOf(cutoutBottom, navBarBottom)

    val activeConfig = remember(config) { config.ensureMigrated() }
    val isGlass = activeConfig.headerButtonStyle == "glass"
    val isMorphe = activeConfig.iconSet in setOf(StudioIconSet.YOUTUBE_CINEMA, StudioIconSet.MORPHE_YT, StudioIconSet.MORPHE)

    val textShadowStyle = if (activeConfig.enableTextShadow) PlayerShadowTokens.TextShadow else null
    val nonSeekbarAlpha by animateFloatAsState(
        targetValue = if (state.shouldFadeChromeForScrub) 0f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "studioNonSeekbarAlpha"
    )
    val scrubDimAlpha by animateFloatAsState(
        targetValue = if (state.shouldFadeChromeForScrub) 0.35f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "studioScrubDimAlpha"
    )

    CompositionLocalProvider(
        LocalStudioLayoutConfig provides activeConfig,
        LocalPlayerTextShadow provides textShadowStyle,
        LocalPlayerIconShadow provides activeConfig.enableIconShadow
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Parametric shadow paper scrims (Issue 13)
            val scrimsToRender = activeConfig.scrims
            scrimsToRender.forEach { scrim ->
                RenderStudioScrim(scrim, latchedBars)
            }

            // Scrubbing Focus Dim Scrim: softly dims background video when dragging seekbar per YouTube standard
            if (scrubDimAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = scrubDimAlpha))
                )
            }

            // Permanent navigation edge glass shade (obsidian frosted glass backdrop for navigation bar)
            if (!isSqueezed && clearance.hasNavOnRight) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(72.dp)
                        .background(
                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
                        )
                )
            } else if (!isSqueezed && clearance.hasNavOnLeft) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(72.dp)
                        .background(
                            Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent))
                        )
                )
            }


            // ================= ZONE 3: CENTER STAGE (True Physical Screen Center) =================
            val centerStageSection = activeConfig.sections.find { it.id == StudioZoneId.CENTER_STAGE }
            val centerStageTokens = centerStageSection?.tokens ?: activeConfig.centerStage
            if (centerStageTokens.isNotEmpty()) {
                val yBias = if (centerStageSection != null) (centerStageSection.yPercent * 2f - 1f) else 0f
                val centerOffset = (centerStageSection?.yOffsetDp ?: 0f).dp
                StudioCenterStage(
                    tokens = centerStageTokens,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    modifier = Modifier
                        .align(BiasAlignment(0f, yBias))
                        .offset(y = centerOffset)
                        .graphicsLayer { alpha = nonSeekbarAlpha }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = startMargin,
                        end = endMargin,
                        top = topMargin,
                        bottom = bottomMargin
                    )
            ) {
                var progressAndTransportHeightPx by remember { mutableStateOf(0) }
                val progressAndTransportHeightDp = with(density) { progressAndTransportHeightPx.toDp() }

                val topHeaderSection = activeConfig.sections.find { it.id == StudioZoneId.TOP_HEADER }
                val topHeaderTokens = topHeaderSection?.tokens ?: activeConfig.topHeader
                val topHeaderYBias = if (topHeaderSection != null) (topHeaderSection.yPercent * 2f - 1f) else -1f
                val topHeaderXBias = if (topHeaderSection != null) (topHeaderSection.xPercent * 2f - 1f).coerceIn(-1f, 1f) else 0f

                val topHeaderOffset = (topHeaderSection?.yOffsetDp ?: 0f).dp
                // ================= ZONE 1: TOP HEADER SLATE =================
                StudioHeaderSlate(
                    tokens = topHeaderTokens,
                    itemSpacingDp = topHeaderSection?.itemSpacingDp ?: 8f,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = onBack,
                    modifier = Modifier
                        .align(BiasAlignment(topHeaderXBias, topHeaderYBias))
                        .offset(y = topHeaderOffset)
                        .fillMaxWidth()
                        .then(topGlideMod)
                        .graphicsLayer { alpha = nonSeekbarAlpha }
                )

                // Determine the section that contains dropdown_chevron or quick_actions
                val chevronSection = activeConfig.sections.find { sec ->
                    sec.tokens.any { it.canonicalId == "dropdown_chevron" || it.canonicalId == "quick_actions" }
                } ?: activeConfig.sections.find { it.id == StudioZoneId.TOP_HEADER }

                val chevronToken = chevronSection?.tokens?.find { it.canonicalId == "dropdown_chevron" || it.canonicalId == "quick_actions" }
                    ?: activeConfig.topHeader.find { it.canonicalId == "dropdown_chevron" || it.canonicalId == "quick_actions" }
                    ?: activeConfig.toolShelf.find { it.canonicalId == "dropdown_chevron" || it.canonicalId == "quick_actions" }
                val screenHeightDp = LocalConfiguration.current.screenHeightDp.toFloat().coerceAtLeast(240f)
                val userYOffset = (chevronToken?.resolveDropdownYOffsetDp(screenHeightDp) ?: 0f).dp

                val isVerticalSection = chevronSection?.orientation == "vertical" ||
                        chevronSection?.id == StudioZoneId.LEFT_THUMB ||
                        chevronSection?.id == StudioZoneId.RIGHT_THUMB
                val isLeftSection = chevronSection?.id == StudioZoneId.LEFT_THUMB ||
                        (chevronSection != null && chevronSection.xPercent < 0.4f)
                val isRightSection = chevronSection?.id == StudioZoneId.RIGHT_THUMB ||
                        (chevronSection != null && chevronSection.xPercent > 0.6f)

                val (dropdownAlignment, dropdownOffsetMod, dropdownPadding) = when {
                    isVerticalSection -> {
                        val yBias = if (chevronSection != null) (chevronSection.yPercent * 2f - 1f) else 0f
                        val yOffset = (chevronSection?.yOffsetDp ?: 0f).dp
                        val paddingValues = when {
                            isLeftSection -> PaddingValues(start = 64.dp, end = 16.dp)
                            isRightSection -> PaddingValues(start = 16.dp, end = 64.dp)
                            else -> PaddingValues(horizontal = 16.dp)
                        }
                        Triple(
                            BiasAlignment(0f, yBias),
                            Modifier.offset(y = yOffset + userYOffset),
                            paddingValues
                        )
                    }
                    chevronSection?.id == StudioZoneId.TOP_HEADER || chevronSection == null -> {
                        val topOffset = (topHeaderSection?.yOffsetDp ?: 0f).dp
                        Triple(
                            Alignment.TopCenter,
                            Modifier.offset(y = topOffset + 50.dp + userYOffset),
                            PaddingValues(horizontal = 16.dp)
                        )
                    }
                    else -> {
                        val yBias = chevronSection.yPercent * 2f - 1f
                        val yOffset = chevronSection.yOffsetDp.dp
                        Triple(
                            BiasAlignment(0f, yBias),
                            Modifier.offset(y = yOffset + 48.dp + userYOffset),
                            PaddingValues(horizontal = 16.dp)
                        )
                    }
                }

                // Dropdown Quick Actions Row (NewPipe style: stepped downward directly below header, floating with zero glass box)
                AnimatedVisibility(
                    visible = state.quickHeaderPanelOpen,
                    enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140)),
                    modifier = Modifier
                        .align(dropdownAlignment)
                        .then(dropdownOffsetMod)
                        .padding(dropdownPadding)
                        .fillMaxWidth()
                ) {
                    StudioQuickActionsSteppedRow(
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onSwitchToPortrait = onSwitchToPortrait
                    )
                }

                val toolShelfSection = activeConfig.sections.find { it.id == StudioZoneId.TOOL_SHELF }
                val toolShelfTokens = toolShelfSection?.tokens ?: activeConfig.toolShelf

                // ================= ZONE 2: AUXILIARY TOOL SHELF =================
                if (toolShelfTokens.isNotEmpty()) {
                    val toolShelfYBias = if (toolShelfSection != null) (toolShelfSection.yPercent * 2f - 1f) else -0.68f
                    val toolShelfXBias = if (toolShelfSection != null) (toolShelfSection.xPercent * 2f - 1f).coerceIn(-1f, 1f) else 0f
                    val toolShelfOffset = (toolShelfSection?.yOffsetDp ?: 0f).dp
                    StudioToolShelf(
                        tokens = toolShelfTokens,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onSwitchToPortrait = onSwitchToPortrait,
                        modifier = Modifier
                            .align(BiasAlignment(toolShelfXBias, toolShelfYBias))
                            .offset(y = toolShelfOffset)
                            .fillMaxWidth()
                            .then(topGlideMod)
                            .graphicsLayer { alpha = nonSeekbarAlpha }
                    )
                }

                val leftThumbSection = activeConfig.sections.find { it.id == StudioZoneId.LEFT_THUMB }
                val leftThumbTokens = leftThumbSection?.tokens ?: activeConfig.leftThumb

                // ================= ZONE 5: LEFT THUMB STRIP =================
                if (leftThumbTokens.isNotEmpty()) {
                    val leftThumbYBias = if (leftThumbSection != null) (leftThumbSection.yPercent * 2f - 1f) else 0.40f
                    val leftThumbXBias = if (leftThumbSection != null) (leftThumbSection.xPercent * 2f - 1f).coerceIn(-1f, 1f) else -1f
                    val leftThumbOffset = (leftThumbSection?.yOffsetDp ?: 0f).dp
                    StudioVerticalStrip(
                        tokens = leftThumbTokens,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onSwitchToPortrait = onSwitchToPortrait,
                        modifier = Modifier
                            .align(BiasAlignment(leftThumbXBias, leftThumbYBias))
                            .offset(y = leftThumbOffset)
                            .padding(start = 8.dp)
                            .width(52.dp)
                            .then(leftGlideMod)
                            .graphicsLayer { alpha = nonSeekbarAlpha }
                    )
                }

                val rightThumbSection = activeConfig.sections.find { it.id == StudioZoneId.RIGHT_THUMB }
                val rightThumbTokens = rightThumbSection?.tokens ?: activeConfig.rightThumb

                // ================= ZONE 6: RIGHT THUMB STRIP =================
                if (rightThumbTokens.isNotEmpty()) {
                    val rightThumbYBias = if (rightThumbSection != null) (rightThumbSection.yPercent * 2f - 1f) else 0.40f
                    val rightThumbXBias = if (rightThumbSection != null) (rightThumbSection.xPercent * 2f - 1f).coerceIn(-1f, 1f) else 1f
                    val rightThumbOffset = (rightThumbSection?.yOffsetDp ?: 0f).dp
                    StudioVerticalStrip(
                        tokens = rightThumbTokens,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onSwitchToPortrait = onSwitchToPortrait,
                        modifier = Modifier
                            .align(BiasAlignment(rightThumbXBias, rightThumbYBias))
                            .offset(y = rightThumbOffset)
                            .padding(end = 8.dp)
                            .width(52.dp)
                            .then(rightGlideMod)
                            .graphicsLayer { alpha = nonSeekbarAlpha }
                    )
                }

                val aboveSection = activeConfig.sections.find { it.id == StudioZoneId.ABOVE_PROGRESS }
                val aboveTokens = aboveSection?.tokens ?: activeConfig.aboveProgress
                val progressSection = activeConfig.sections.find { it.id == StudioZoneId.PROGRESS_BAR }
                val progressTokens = progressSection?.tokens ?: activeConfig.progressBar
                val bottomTransportSection = activeConfig.sections.find { it.id == StudioZoneId.BOTTOM_TRANSPORT }
                val transportTokens = bottomTransportSection?.tokens ?: activeConfig.bottomTransport

                // ================= ZONE 4: ABOVE PROGRESS SHELF (DECOUPLED) =================
                if (aboveTokens.isNotEmpty()) {
                    val aboveYBias = if (aboveSection != null) (aboveSection.yPercent * 2f - 1f) else 0.56f
                    val aboveXBias = if (aboveSection != null) (aboveSection.xPercent * 2f - 1f).coerceIn(-1f, 1f) else 0f
                    val aboveOffset = (aboveSection?.yOffsetDp ?: 0f).dp

                    StudioAboveProgressShelf(
                        tokens = aboveTokens,
                        hasLeftThumb = leftThumbTokens.isNotEmpty(),
                        hasRightThumb = rightThumbTokens.isNotEmpty(),
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onSwitchToPortrait = onSwitchToPortrait,
                        modifier = Modifier
                            .align(BiasAlignment(aboveXBias, aboveYBias))
                            .offset(y = aboveOffset)
                            .fillMaxWidth()
                            .then(bottomGlideMod)
                            .graphicsLayer { alpha = nonSeekbarAlpha }
                    )
                }

                // ================= ZONE 7: DEDICATED PROGRESS BAR (DECOUPLED) =================
                if (progressTokens.isNotEmpty()) {
                    val progYBias = if (progressSection != null) (progressSection.yPercent * 2f - 1f) else 0.72f
                    val progXBias = if (progressSection != null) (progressSection.xPercent * 2f - 1f).coerceIn(-1f, 1f) else 0f
                    val progOffset = (progressSection?.yOffsetDp ?: 0f).dp

                    StudioProgressBarShelf(
                        tokens = progressTokens,
                        hasLeftThumb = leftThumbTokens.isNotEmpty(),
                        hasRightThumb = rightThumbTokens.isNotEmpty(),
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        modifier = Modifier
                            .align(BiasAlignment(progXBias, progYBias))
                            .offset(y = progOffset)
                            .fillMaxWidth()
                            .then(bottomGlideMod)
                            .onGloballyPositioned { coords ->
                                val rootH = coords.findRootCoordinates().size.height
                                val topY = coords.positionInRoot().y
                                val dist = (rootH - topY).toInt().coerceAtLeast(0)
                                if (dist > 0) {
                                    state.bottomControlsHeightPx = dist
                                }
                            }
                    )
                }

                // ================= ZONE 8: BOTTOM TRANSPORT (DECOUPLED) =================
                if (transportTokens.isNotEmpty()) {
                    val btmYBias = if (bottomTransportSection != null) (bottomTransportSection.yPercent * 2f - 1f) else 0.88f
                    val btmXBias = if (bottomTransportSection != null) (bottomTransportSection.xPercent * 2f - 1f).coerceIn(-1f, 1f) else 0f
                    val btmOffset = (bottomTransportSection?.yOffsetDp ?: 0f).dp

                    StudioTransportRow(
                        tokens = transportTokens,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onSwitchToPortrait = onSwitchToPortrait,
                        onProgressAndTransportHeight = { progressAndTransportHeightPx = it },
                        modifier = Modifier
                            .align(BiasAlignment(btmXBias, btmYBias))
                            .offset(y = btmOffset)
                            .fillMaxWidth()
                            .then(bottomGlideMod)
                            .graphicsLayer { alpha = nonSeekbarAlpha }
                            .onGloballyPositioned { coords ->
                                if (progressTokens.isEmpty()) {
                                    val rootH = coords.findRootCoordinates().size.height
                                    val topY = coords.positionInRoot().y
                                    val dist = (rootH - topY).toInt().coerceAtLeast(0)
                                    if (dist > 0) {
                                        state.bottomControlsHeightPx = dist
                                    }
                                }
                            }
                    )
                }

                // ================= DYNAMIC CUSTOM SECTIONS (Safe Insets) =================
                val safeCustomSections = activeConfig.sections.filter {
                    it.id !in StudioZoneId.ALL && it.boundsMode != StudioBoundsMode.EDGE_TO_EDGE
                }
                safeCustomSections.forEach { section ->
                    RenderCustomStudioSection(
                        section = section,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = onBack,
                        onSwitchToPortrait = onSwitchToPortrait,
                        fullWidthDp = fullWidthDp,
                        glideMod = if (section.yPercent < 0.5f) topGlideMod else bottomGlideMod
                    )
                }
            }

            // ================= DYNAMIC CUSTOM SECTIONS (Edge-to-Edge Full Canvas) =================
            val edgeCustomSections = activeConfig.sections.filter {
                it.id !in StudioZoneId.ALL && it.boundsMode == StudioBoundsMode.EDGE_TO_EDGE
            }
            edgeCustomSections.forEach { section ->
                RenderCustomStudioSection(
                    section = section,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = onBack,
                    onSwitchToPortrait = onSwitchToPortrait,
                    fullWidthDp = fullWidthDp,
                    glideMod = if (section.yPercent < 0.5f) topGlideMod else bottomGlideMod
                )
            }
        }
    }
}

/**
 * Cascade-clamps stopper offsets against physical minimum compartment spans
 * to guarantee no compartment is ever crushed below its required minimum touch size.
 */
private fun clampStopperOffsets(
    stoppers: List<StudioToken>,
    sectionTokens: List<StudioToken>,
    totalSpanDp: Float,
    fullSpanDp: Float?,
    itemSpacingDp: Float,
    isVertical: Boolean,
    isMasterGlass: Boolean
): List<Dp> = clampStopperOffsetsDp(
    stoppers = stoppers,
    sectionTokens = sectionTokens,
    totalSpanDp = totalSpanDp,
    fullSpanDp = fullSpanDp,
    itemSpacingDp = itemSpacingDp,
    isVertical = isVertical,
    isMasterGlass = isMasterGlass
).map { it.dp }

/**
 * Dedicated Custom Studio Section Renderer.
 * Supports both Safe Insets and unpadded Edge-to-Edge full canvas rendering.
 */
@Composable
private fun BoxScope.RenderCustomStudioSection(
    section: StudioSection,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onBack: () -> Unit,
    onSwitchToPortrait: () -> Unit,
    fullWidthDp: Float? = null,
    glideMod: Modifier = Modifier
) {
    if (section.tokens.isEmpty()) return
    val isVertical = section.orientation == "vertical"
    val stoppers = section.tokens.filter { it.type == StudioTokenType.STOPPER || it.type == StudioTokenType.RIGID_STOPPER }
    val hasSeekbar = section.tokens.any { it.canonicalId == "seek_bar" }
    val isFullWidthShelf = stoppers.isNotEmpty() || hasSeekbar
    val customBoxMod = if (isVertical) {
        Modifier
            .align(
                BiasAlignment(
                    horizontalBias = (section.xPercent * 2f - 1f).coerceIn(-1f, 1f),
                    verticalBias = section.yPercent * 2f - 1f
                )
            )
            .offset(y = section.yOffsetDp.dp)
            .zIndex(section.zIndex)
            .wrapContentWidth()
            .fillMaxHeight()
    } else if (isFullWidthShelf) {
        // Full-width compartment shelf: spans width (either safe insets or edge-to-edge)
        Modifier
            .align(
                BiasAlignment(
                    horizontalBias = 0f,
                    verticalBias = section.yPercent * 2f - 1f
                )
            )
            .offset(y = section.yOffsetDp.dp)
            .zIndex(section.zIndex)
            .fillMaxWidth()
            .wrapContentHeight()
    } else {
        // Free-floating section positioned at exact screen coordinates (xPercent, yPercent)
        Modifier
            .align(
                BiasAlignment(
                    horizontalBias = (section.xPercent * 2f - 1f).coerceIn(-1f, 1f),
                    verticalBias = section.yPercent * 2f - 1f
                )
            )
            .offset(y = section.yOffsetDp.dp)
            .zIndex(section.zIndex)
            .wrapContentSize()
    }

    val sectionScrubAlpha by animateFloatAsState(
        targetValue = if (state.shouldFadeChromeForScrub) 0f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "customSectionScrubAlpha"
    )
    val effectiveBoxMod = (if (!hasSeekbar) customBoxMod.graphicsLayer { alpha = sectionScrubAlpha } else customBoxMod).then(glideMod)

    Box(
        modifier = effectiveBoxMod,
        contentAlignment = when {
            isVertical -> Alignment.TopCenter
            isFullWidthShelf -> Alignment.CenterStart
            else -> Alignment.Center
        }
    ) {
        if (isVertical) {
            BoxWithConstraints(
                modifier = Modifier
                    .wrapContentWidth()
                    .fillMaxHeight()
            ) {
                val totalHeight = if (maxHeight.value.isFinite() && maxHeight.value > 0f) maxHeight else 400.dp
                val totalHeightDp = totalHeight.value

                if (stoppers.isNotEmpty()) {
                    val stopperIndices = stoppers.map { section.tokens.indexOf(it) }
                    val stopperOffsets = clampStopperOffsets(
                        stoppers = stoppers,
                        sectionTokens = section.tokens,
                        totalSpanDp = totalHeightDp,
                        fullSpanDp = null,
                        itemSpacingDp = section.itemSpacingDp,
                        isVertical = true,
                        isMasterGlass = isGlass
                    )

                    // Compartment 0: tokens before first stopper
                    val firstIdx = stopperIndices.first()
                    val topTokens = section.tokens.take(firstIdx)
                    RenderStudioVerticalCompartment(
                        tokens = topTokens,
                        startY = 0.dp,
                        endY = stopperOffsets.first(),
                        totalHeightDp = totalHeightDp,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = onBack,
                        onSwitchToPortrait = onSwitchToPortrait,
                        itemSpacingDp = section.itemSpacingDp
                    )

                    // Compartments between consecutive stoppers
                    for (i in 0 until stoppers.size - 1) {
                        val startIdx = stopperIndices[i] + 1
                        val endIdx = stopperIndices[i + 1]
                        val midTokens = section.tokens.subList(startIdx, endIdx)
                        RenderStudioVerticalCompartment(
                            tokens = midTokens,
                            startY = stopperOffsets[i],
                            endY = stopperOffsets[i + 1],
                            totalHeightDp = totalHeightDp,
                            state = state,
                            isGlass = isGlass,
                            isMorphe = isMorphe,
                            onBack = onBack,
                            onSwitchToPortrait = onSwitchToPortrait,
                            itemSpacingDp = section.itemSpacingDp
                        )
                    }

                    // Final compartment: tokens after last stopper
                    val lastIdx = stopperIndices.last()
                    val bottomTokens = section.tokens.drop(lastIdx + 1)
                    RenderStudioVerticalCompartment(
                        tokens = bottomTokens,
                        startY = stopperOffsets.last(),
                        endY = totalHeight,
                        totalHeightDp = totalHeightDp,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = onBack,
                        onSwitchToPortrait = onSwitchToPortrait,
                        itemSpacingDp = section.itemSpacingDp
                    )
                } else {
                    RenderStudioVerticalCompartment(
                        tokens = section.tokens,
                        startY = 0.dp,
                        endY = totalHeight,
                        totalHeightDp = totalHeightDp,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = onBack,
                        onSwitchToPortrait = onSwitchToPortrait,
                        itemSpacingDp = section.itemSpacingDp
                    )
                }
            }
        } else {
            BoxWithConstraints(
                modifier = if (isFullWidthShelf) Modifier.fillMaxWidth().wrapContentHeight() else Modifier.wrapContentSize()
            ) {
                val totalWidth = if (maxWidth.value.isFinite() && maxWidth.value > 0f) maxWidth else (fullWidthDp ?: 800f).dp
                val totalWidthDp = totalWidth.value

                if (stoppers.isNotEmpty()) {
                    val stopperIndices = stoppers.map { section.tokens.indexOf(it) }
                    val stopperOffsets = clampStopperOffsets(
                        stoppers = stoppers,
                        sectionTokens = section.tokens,
                        totalSpanDp = totalWidthDp,
                        fullSpanDp = fullWidthDp,
                        itemSpacingDp = section.itemSpacingDp,
                        isVertical = false,
                        isMasterGlass = isGlass
                    )

                    // Compartment 0: tokens before first stopper
                    val firstIdx = stopperIndices.first()
                    val leftTokens = section.tokens.take(firstIdx)
                    RenderStudioCompartment(
                        tokens = leftTokens,
                        startX = 0.dp,
                        endX = stopperOffsets.first(),
                        totalWidthDp = totalWidthDp,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = onBack,
                        onSwitchToPortrait = onSwitchToPortrait,
                        fullWidthDp = fullWidthDp,
                        itemSpacingDp = section.itemSpacingDp
                    )

                    // Compartments between consecutive stoppers (if 2 or more stoppers)
                    for (i in 0 until stoppers.size - 1) {
                        val startIdx = stopperIndices[i] + 1
                        val endIdx = stopperIndices[i + 1]
                        val midTokens = section.tokens.subList(startIdx, endIdx)
                        RenderStudioCompartment(
                            tokens = midTokens,
                            startX = stopperOffsets[i],
                            endX = stopperOffsets[i + 1],
                            totalWidthDp = totalWidthDp,
                            state = state,
                            isGlass = isGlass,
                            isMorphe = isMorphe,
                            onBack = onBack,
                            onSwitchToPortrait = onSwitchToPortrait,
                            fullWidthDp = fullWidthDp,
                            itemSpacingDp = section.itemSpacingDp
                        )
                    }

                    // Final compartment: tokens after last stopper
                    val lastIdx = stopperIndices.last()
                    val rightTokens = section.tokens.drop(lastIdx + 1)
                    RenderStudioCompartment(
                        tokens = rightTokens,
                        startX = stopperOffsets.last(),
                        endX = totalWidth,
                        totalWidthDp = totalWidthDp,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = onBack,
                        onSwitchToPortrait = onSwitchToPortrait,
                        fullWidthDp = fullWidthDp,
                        itemSpacingDp = section.itemSpacingDp
                    )
                } else {
                    // No stoppers: single unified compartment spanning section width
                    RenderStudioCompartment(
                        tokens = section.tokens,
                        startX = 0.dp,
                        endX = totalWidth,
                        totalWidthDp = totalWidthDp,
                        state = state,
                        isGlass = isGlass,
                        isMorphe = isMorphe,
                        onBack = onBack,
                        onSwitchToPortrait = onSwitchToPortrait,
                        fullWidthDp = fullWidthDp,
                        itemSpacingDp = section.itemSpacingDp
                    )
                }
            }
        }
    }
}

/**
 * Unified Compartment Renderer for Custom Studio Sections.
 * Resolves Anchored Spacer corridors and Elastic Expander springs identically
 * whether a compartment is defined by Stopper walls or the full section width.
 */
@Composable
private fun BoxScope.RenderStudioCompartment(
    tokens: List<StudioToken>,
    startX: Dp,
    endX: Dp,
    totalWidthDp: Float,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onBack: () -> Unit,
    onSwitchToPortrait: () -> Unit,
    fullWidthDp: Float? = null,
    itemSpacingDp: Float = 8f
) {
    val nonStopperTokens = tokens.filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }
    if (nonStopperTokens.isEmpty()) return

    val compWidth = (endX - startX).coerceAtLeast(0.dp)
    if (compWidth <= 0.dp) return

    val fixedAnchorSpacerIdx = nonStopperTokens.indexOfFirst {
        it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.FIXED && !it.isAnchorAuto
    }

    if (fixedAnchorSpacerIdx != -1) {
        val spacerToken = nonStopperTokens[fixedAnchorSpacerIdx]
        val leftTokens = nonStopperTokens.take(fixedAnchorSpacerIdx)
        val rightTokens = nonStopperTokens.drop(fixedAnchorSpacerIdx + 1)
        val minLeftSpan = calculateCompartmentMinSpanDp(
            tokens = leftTokens,
            itemSpacingDp = itemSpacingDp,
            isVertical = false,
            isMasterGlass = isGlass,
            totalSpanDp = totalWidthDp
        )
        val minRightSpan = calculateCompartmentMinSpanDp(
            tokens = rightTokens,
            itemSpacingDp = itemSpacingDp,
            isVertical = false,
            isMasterGlass = isGlass,
            totalSpanDp = totalWidthDp
        )
        val (startDpVal, endDpVal) = resolveSpacerCorridor(
            token = spacerToken,
            totalWidthDp = totalWidthDp,
            fullWidthDp = fullWidthDp,
            minStartDp = startX.value + minLeftSpan,
            maxEndDp = endX.value - minRightSpan
        )
        val corridorStart = startDpVal.dp.coerceIn(startX, endX)
        val corridorEnd = endDpVal.dp.coerceIn(corridorStart, endX)

        // Left sub-compartment: [startX .. corridorStart]
        if (corridorStart > startX && leftTokens.isNotEmpty()) {
            val leftWidth = corridorStart - startX
            Box(
                modifier = Modifier
                    .offset(x = startX)
                    .width(leftWidth)
                    .align(Alignment.CenterStart),
                contentAlignment = Alignment.CenterStart
            ) {
                RenderStudioSequentialRow(
                    tokens = leftTokens,
                    availableWidthDp = leftWidth.value,
                    totalWidthDp = totalWidthDp,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = onBack,
                    onSwitchToPortrait = onSwitchToPortrait,
                    itemSpacingDp = itemSpacingDp
                )
            }
        }

        // Right sub-compartment: [corridorEnd .. endX]
        if (endX > corridorEnd && rightTokens.isNotEmpty()) {
            val rightWidth = endX - corridorEnd
            Box(
                modifier = Modifier
                    .offset(x = corridorEnd)
                    .width(rightWidth)
                    .align(Alignment.CenterStart),
                contentAlignment = Alignment.CenterStart
            ) {
                RenderStudioSequentialRow(
                    tokens = rightTokens,
                    availableWidthDp = rightWidth.value,
                    totalWidthDp = totalWidthDp,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = onBack,
                    onSwitchToPortrait = onSwitchToPortrait,
                    itemSpacingDp = itemSpacingDp
                )
            }
        }
    } else {
        // Unified sequential compartment with multi-spacer chaining and elastic springs
        Box(
            modifier = Modifier
                .offset(x = startX)
                .width(compWidth)
                .align(Alignment.CenterStart),
            contentAlignment = Alignment.CenterStart
        ) {
            RenderStudioSequentialRow(
                tokens = nonStopperTokens,
                availableWidthDp = compWidth.value,
                totalWidthDp = totalWidthDp,
                state = state,
                isGlass = isGlass,
                isMorphe = isMorphe,
                onBack = onBack,
                onSwitchToPortrait = onSwitchToPortrait,
                itemSpacingDp = itemSpacingDp
            )
        }
    }
}

/**
 * Sequential Row Engine honoring Zero Phantom Margins, Seek Bar residual allocation,
 * and Two-Stage Dynamic Compression (gap collapse then compound scaling).
 */
@Composable
private fun RenderStudioSequentialRow(
    tokens: List<StudioToken>,
    availableWidthDp: Float,
    totalWidthDp: Float,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onBack: () -> Unit,
    onSwitchToPortrait: () -> Unit,
    modifier: Modifier = Modifier,
    itemSpacingDp: Float = 8f
) {
    val nonStopperTokens = tokens.filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }
    if (nonStopperTokens.isEmpty()) return

    val compression = resolveSequentialRowCompression(
        tokens = nonStopperTokens,
        availableWidthDp = availableWidthDp,
        totalWidthDp = totalWidthDp,
        itemSpacingDp = itemSpacingDp,
        isMasterGlass = isGlass
    )

    fun getInterTokenBaseGap(t1: StudioToken, t2: StudioToken): Float {
        val maxD = maxOf(t1.effectiveIconSizeDp(false), t2.effectiveIconSizeDp(false))
        val growth = (maxD - 22f).coerceAtLeast(0f)
        return (itemSpacingDp + growth * 0.15f).coerceAtLeast(itemSpacingDp) * compression.gapScale
    }

    // Buttons maintain full physical size per static player UX; fixed spacers compress first
    val scaleFactor = 1.0f

    CompositionLocalProvider(LocalStudioScaleFactor provides scaleFactor) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            nonStopperTokens.forEachIndexed { index, token ->
                StudioTransportTokenRenderer(
                    token = token,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = onBack,
                    onSwitchToPortrait = onSwitchToPortrait,
                    totalWidthDp = totalWidthDp,
                    fixedSpacerScale = compression.fixedSpacerScale
                )

                if (index < nonStopperTokens.size - 1) {
                    val nextToken = nonStopperTokens[index + 1]
                    if (token.type != StudioTokenType.SPACER && token.type != StudioTokenType.SEPARATOR && nextToken.type != StudioTokenType.SPACER && nextToken.type != StudioTokenType.SEPARATOR) {
                        val bGap = getInterTokenBaseGap(token, nextToken)
                        if (bGap > 0f) {
                            Spacer(Modifier.width(bGap.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Vertical Compartment Renderer for Left Toolbar and Right Shelf sections.
 */
@Composable
private fun BoxScope.RenderStudioVerticalCompartment(
    tokens: List<StudioToken>,
    startY: Dp,
    endY: Dp,
    totalHeightDp: Float,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onBack: () -> Unit,
    onSwitchToPortrait: () -> Unit,
    itemSpacingDp: Float = 8f
) {
    val nonStopperTokens = tokens.filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }
    if (nonStopperTokens.isEmpty()) return

    val compHeight = (endY - startY).coerceAtLeast(0.dp)
    if (compHeight <= 0.dp) return

    val fixedAnchorSpacerIdx = nonStopperTokens.indexOfFirst {
        it.type == StudioTokenType.SPACER && it.spacerMode == StudioSpacerMode.FIXED && !it.isAnchorAuto
    }

    if (fixedAnchorSpacerIdx != -1) {
        val spacerToken = nonStopperTokens[fixedAnchorSpacerIdx]
        val topTokens = nonStopperTokens.take(fixedAnchorSpacerIdx)
        val bottomTokens = nonStopperTokens.drop(fixedAnchorSpacerIdx + 1)
        val minTopSpan = calculateCompartmentMinSpanDp(
            tokens = topTokens,
            itemSpacingDp = itemSpacingDp,
            isVertical = true,
            isMasterGlass = isGlass,
            totalSpanDp = totalHeightDp
        )
        val minBottomSpan = calculateCompartmentMinSpanDp(
            tokens = bottomTokens,
            itemSpacingDp = itemSpacingDp,
            isVertical = true,
            isMasterGlass = isGlass,
            totalSpanDp = totalHeightDp
        )
        val (startDpVal, endDpVal) = resolveSpacerCorridor(
            token = spacerToken,
            totalWidthDp = totalHeightDp,
            minStartDp = startY.value + minTopSpan,
            maxEndDp = endY.value - minBottomSpan
        )
        val corridorStart = startDpVal.dp.coerceIn(startY, endY)
        val corridorEnd = endDpVal.dp.coerceIn(corridorStart, endY)

        // Top sub-compartment: [startY .. corridorStart]
        if (corridorStart > startY && topTokens.isNotEmpty()) {
            val topHeight = corridorStart - startY
            Box(
                modifier = Modifier
                    .offset(y = startY)
                    .height(topHeight)
                    .wrapContentWidth()
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.TopCenter
            ) {
                RenderStudioSequentialColumn(
                    tokens = topTokens,
                    availableHeightDp = topHeight.value,
                    totalHeightDp = totalHeightDp,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = onBack,
                    onSwitchToPortrait = onSwitchToPortrait,
                    itemSpacingDp = itemSpacingDp
                )
            }
        }

        // Bottom sub-compartment: [corridorEnd .. endY]
        if (endY > corridorEnd && bottomTokens.isNotEmpty()) {
            val bottomHeight = endY - corridorEnd
            Box(
                modifier = Modifier
                    .offset(y = corridorEnd)
                    .height(bottomHeight)
                    .wrapContentWidth()
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.TopCenter
            ) {
                RenderStudioSequentialColumn(
                    tokens = bottomTokens,
                    availableHeightDp = bottomHeight.value,
                    totalHeightDp = totalHeightDp,
                    state = state,
                    isGlass = isGlass,
                    isMorphe = isMorphe,
                    onBack = onBack,
                    onSwitchToPortrait = onSwitchToPortrait,
                    itemSpacingDp = itemSpacingDp
                )
            }
        }
    } else {
        // Unified vertical sequential compartment
        Box(
            modifier = Modifier
                .offset(y = startY)
                .height(compHeight)
                .wrapContentWidth()
                .align(Alignment.TopCenter),
            contentAlignment = Alignment.TopCenter
        ) {
            RenderStudioSequentialColumn(
                tokens = nonStopperTokens,
                availableHeightDp = compHeight.value,
                totalHeightDp = totalHeightDp,
                state = state,
                isGlass = isGlass,
                isMorphe = isMorphe,
                onBack = onBack,
                onSwitchToPortrait = onSwitchToPortrait,
                itemSpacingDp = itemSpacingDp
            )
        }
    }
}

/**
 * Sequential Column Engine for vertical sections.
 */
@Composable
private fun RenderStudioSequentialColumn(
    tokens: List<StudioToken>,
    availableHeightDp: Float,
    totalHeightDp: Float,
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onBack: () -> Unit,
    onSwitchToPortrait: () -> Unit,
    modifier: Modifier = Modifier,
    itemSpacingDp: Float = 8f
) {
    val nonStopperTokens = tokens.filter { it.type != StudioTokenType.STOPPER && it.type != StudioTokenType.RIGID_STOPPER }
    if (nonStopperTokens.isEmpty()) return

    fun getInterTokenBaseGapVertical(t1: StudioToken, t2: StudioToken): Float {
        val maxD = maxOf(t1.effectiveIconSizeDp(false), t2.effectiveIconSizeDp(false))
        val growth = (maxD - 22f).coerceAtLeast(0f)
        return (itemSpacingDp + growth * 0.15f).coerceAtLeast(itemSpacingDp)
    }

    // Buttons maintain full physical size per static player UX
    val scaleFactor = 1.0f

    CompositionLocalProvider(LocalStudioScaleFactor provides scaleFactor) {
        Column(
            modifier = modifier
                .fillMaxHeight()
                .wrapContentWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            nonStopperTokens.forEachIndexed { index, token ->
                when (token.type) {
                    StudioTokenType.SPACER -> {
                        if (token.spacerMode == StudioSpacerMode.ELASTIC) {
                            Spacer(Modifier.heightIn(min = token.minElasticWidthDp.dp).weight(1f, fill = false))
                        } else {
                            val resolvedH = resolveSpacerWidthDp(token, totalHeightDp)
                            Spacer(Modifier.height(resolvedH.dp))
                        }
                    }
                    else -> {
                        StudioTokenRenderer(
                            token = token,
                            state = state,
                            isGlass = isGlass,
                            isMorphe = isMorphe,
                            onBack = onBack,
                            onSwitchToPortrait = onSwitchToPortrait,
                            totalWidthDp = totalHeightDp
                        )
                    }
                }

                if (index < nonStopperTokens.size - 1) {
                    val nextToken = nonStopperTokens[index + 1]
                    if (token.type != StudioTokenType.SPACER && nextToken.type != StudioTokenType.SPACER) {
                        val bGap = getInterTokenBaseGapVertical(token, nextToken)
                        if (bGap > 0f) {
                            Spacer(Modifier.height(bGap.dp))
                        }
                    }
                }
            }
        }
    }
}


