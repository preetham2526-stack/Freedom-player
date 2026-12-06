package com.freedom.player.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.components.StudioPillSizing
import com.freedom.player.core.ui.settings.StudioIconVariants

/**
 * Shared action tool renderer for both Quick Actions stepped row and expandable bubble capsule.
 * Delegates to [RenderStudioActionButton] so every inner tool supports independent icon variants,
 * sizing, pill specs, active state indicators, and custom tap/long-press gestures.
 */
@Composable
private fun StudioActionToolItem(
    token: StudioToken,
    isGlass: Boolean,
    isMorphe: Boolean,
    state: PlayerState,
    onSwitchToPortrait: () -> Unit
) {
    RenderStudioActionButton(
        token = token,
        state = state,
        isGlass = isGlass,
        isMorphe = isMorphe,
        onBack = {},
        onSwitchToPortrait = onSwitchToPortrait
    )
}

/**
 * Quick Actions Stepped Row (NewPipe style): Drops down directly below the header
 * as clean, floating action icons across 3 independent horizontal islands.
 */
@Composable
internal fun StudioQuickActionsSteppedRow(
    state: PlayerState,
    isGlass: Boolean,
    isMorphe: Boolean,
    onSwitchToPortrait: () -> Unit
) {
    val config = LocalStudioLayoutConfig.current

    // Inherit pill setting and custom fill from dropdown chevron or quick actions token or global layout glass
    val quickTriggerToken = config.sections.flatMap { it.tokens }.find { it.canonicalId == "dropdown_chevron" || it.canonicalId == "quick_actions" }
        ?: config.topHeader.find { it.canonicalId == "dropdown_chevron" || it.canonicalId == "quick_actions" }
        ?: config.toolShelf.find { it.canonicalId == "dropdown_chevron" || it.canonicalId == "quick_actions" }
    val companionShelfDp = quickTriggerToken?.companionSizeDp
    val companionShelfMode = quickTriggerToken?.companionPillMode ?: StudioPillContainerMode.INHERIT
    val companionShelfSpec = quickTriggerToken?.companionPillSpec
    val shelfHasPill = when (companionShelfMode) {
        StudioPillContainerMode.FRAMELESS -> false
        StudioPillContainerMode.CUSTOM -> true
        else -> StudioPillSizing.isTokenPillVisible(
            quickTriggerToken ?: StudioToken("dropdown_chevron"),
            isGlass
        )
    }
    val rowCustomFill = quickTriggerToken?.customPillFillHex

    fun resolveInnerToken(base: StudioToken): StudioToken {
        val resolvedPillMode = if (base.pillContainerMode != StudioPillContainerMode.INHERIT) {
            base.pillContainerMode
        } else if (companionShelfMode != StudioPillContainerMode.INHERIT) {
            companionShelfMode
        } else {
            quickTriggerToken?.pillContainerMode ?: StudioPillContainerMode.INHERIT
        }
        val resolvedPillSpec = base.customPillSpec ?: companionShelfSpec ?: quickTriggerToken?.customPillSpec
        val resolvedHasPill = when (resolvedPillMode) {
            StudioPillContainerMode.FRAMELESS -> false
            StudioPillContainerMode.CUSTOM -> true
            else -> if (!base.hasPill) false else shelfHasPill
        }
        return base.copy(
            hasPill = resolvedHasPill,
            pillContainerMode = resolvedPillMode,
            customPillSpec = resolvedPillSpec,
            pillGlowOverride = if (base.pillGlowOverride != StudioPillGlowOverride.INHERIT) base.pillGlowOverride else (quickTriggerToken?.pillGlowOverride ?: StudioPillGlowOverride.INHERIT),
            pillActiveColorMode = base.pillActiveColorMode ?: quickTriggerToken?.pillActiveColorMode,
            pillActiveColorHex = base.pillActiveColorHex ?: quickTriggerToken?.pillActiveColorHex,
            sizeDp = base.sizeDp ?: companionShelfDp ?: quickTriggerToken?.sizeDp,
            customPillFillHex = base.customPillFillHex ?: rowCustomFill
        )
    }

    val (leftTokens, centerTokens, rightTokens) = remember(
        quickTriggerToken?.dropdownLeftTokenIds,
        quickTriggerToken?.dropdownCenterTokenIds,
        quickTriggerToken?.dropdownRightTokenIds,
        quickTriggerToken?.dropdownLeftTokens,
        quickTriggerToken?.dropdownCenterTokens,
        quickTriggerToken?.dropdownRightTokens,
        quickTriggerToken?.nestedTokenIds
    ) {
        quickTriggerToken?.resolveDropdownIslandTokenModels() ?: Triple(
            StudioNestedToolsCatalog.DEFAULT_DROPDOWN_LEFT_TOOLS.map { StudioToken(it, baseId = it) },
            StudioNestedToolsCatalog.DEFAULT_DROPDOWN_CENTER_TOOLS.map { StudioToken(it, baseId = it) },
            StudioNestedToolsCatalog.DEFAULT_DROPDOWN_RIGHT_TOOLS.map { StudioToken(it, baseId = it) }
        )
    }

    // 3 Distinct Horizontal Islands (Left, Center, Right) across full width with 10dp spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Left Island (docked to left edge)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.CenterStart
        ) {
            if (leftTokens.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    leftTokens.forEach { toolToken ->
                        val resolved = resolveInnerToken(toolToken)
                        StudioActionToolItem(
                            token = resolved,
                            isGlass = resolved.isPillVisible,
                            isMorphe = isMorphe,
                            state = state,
                            onSwitchToPortrait = onSwitchToPortrait
                        )
                    }
                }
            }
        }

        // 2. Center Island (centered in middle of screen)
        Box(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (centerTokens.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    centerTokens.forEach { toolToken ->
                        val resolved = resolveInnerToken(toolToken)
                        StudioActionToolItem(
                            token = resolved,
                            isGlass = resolved.isPillVisible,
                            isMorphe = isMorphe,
                            state = state,
                            onSwitchToPortrait = onSwitchToPortrait
                        )
                    }
                }
            }
        }

        // 3. Right Island (docked to right edge)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (rightTokens.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rightTokens.forEach { toolToken ->
                        val resolved = resolveInnerToken(toolToken)
                        StudioActionToolItem(
                            token = resolved,
                            isGlass = resolved.isPillVisible,
                            isMorphe = isMorphe,
                            state = state,
                            onSwitchToPortrait = onSwitchToPortrait
                        )
                    }
                }
            }
        }
    }
}

/**
 * Space-Aware Inline Expandable Quick Actions Capsule (Dev104):
 * Renders inline directly within whichever section the quick_actions token was placed in.
 * Collapsed state: [Lead Tool] + [Arrow]
 * Expanded state: Slides open sideways exposing configured nested tools and collapse chevron.
 */
@Composable
internal fun StudioQuickActionsInlineCapsule(
    token: StudioToken,
    isGlass: Boolean,
    isMorphe: Boolean,
    state: PlayerState,
    onSwitchToPortrait: () -> Unit
) {
    val config = LocalStudioLayoutConfig.current

    // Determine horizontal alignment based on parent section or zone
    val parentSection = config.sections.find { sec -> sec.tokens.any { it.id == token.id } }
    val isRightAligned = (parentSection?.xPercent ?: 0f) > 0.55f || parentSection?.id == StudioZoneId.RIGHT_THUMB

    val isExpanded = state.bubbleGroupExpanded

    // Auto-collapse when controls vanish due to inactivity timeout
    LaunchedEffect(state.controlsVisible) {
        if (!state.controlsVisible) {
            state.bubbleGroupExpanded = false
        }
    }

    fun subToken(subId: String, label: String): StudioToken {
        val companionDp = token.effectiveCompanionSizeDp()
        val companionPillMode = token.companionPillMode
        val companionSpec = token.companionPillSpec
        val companionHasPill = when (companionPillMode) {
            StudioPillContainerMode.FRAMELESS -> false
            StudioPillContainerMode.CUSTOM -> true
            else -> StudioPillSizing.isTokenPillVisible(token, isGlass)
        }
        return token.copy(
            id = subId,
            label = label,
            sizeDp = companionDp,
            pillContainerMode = companionPillMode,
            customPillSpec = companionSpec,
            hasPill = companionHasPill,
            iconVariant = token.companionIconVariant,
            iconWeight = token.companionIconWeight,
            iconScalePercent = token.companionIconScalePercent
        )
    }

    fun resolveInnerToken(base: StudioToken): StudioToken {
        val resolvedPillMode = if (base.pillContainerMode != StudioPillContainerMode.INHERIT) {
            base.pillContainerMode
        } else {
            token.pillContainerMode
        }
        val resolvedPillSpec = base.customPillSpec ?: token.customPillSpec
        val resolvedHasPill = when (resolvedPillMode) {
            StudioPillContainerMode.FRAMELESS -> false
            StudioPillContainerMode.CUSTOM -> true
            else -> if (!base.hasPill) false else StudioPillSizing.isTokenPillVisible(token, isGlass)
        }
        return base.copy(
            hasPill = resolvedHasPill,
            pillContainerMode = resolvedPillMode,
            customPillSpec = resolvedPillSpec,
            pillGlowOverride = if (base.pillGlowOverride != StudioPillGlowOverride.INHERIT) base.pillGlowOverride else token.pillGlowOverride,
            pillActiveColorMode = base.pillActiveColorMode ?: token.pillActiveColorMode,
            pillActiveColorHex = base.pillActiveColorHex ?: token.pillActiveColorHex,
            sizeDp = base.sizeDp ?: token.sizeDp,
            customPillFillHex = base.customPillFillHex ?: token.customPillFillHex
        )
    }

    val leadToken = resolveInnerToken(token.resolveQuickLeadToken())
    val leadItem: @Composable () -> Unit = {
        StudioActionToolItem(
            token = leadToken,
            isGlass = leadToken.isPillVisible,
            isMorphe = isMorphe,
            state = state,
            onSwitchToPortrait = onSwitchToPortrait
        )
    }

    val companionArrowToken = remember(
        token.companionIconVariant,
        token.companionIconWeight,
        token.companionIconScalePercent,
        token.size,
        token.companionSizeDp
    ) {
        token.resolveCompanionArrowToken()
    }

    val arrowItem: @Composable () -> Unit = {
        StudioActionDisc(
            token = subToken("expand_arrow", "Expand Quick Actions"),
            isGlass = isGlass,
            onClick = {
                when (token.tapActionId) {
                    "open_tools" -> {
                        state.activeMenuPage = PlaybackMenuPage.ROOT
                        state.threeDotMenuOpen = true
                    }
                    "open_interface" -> {
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> {}
                    else -> {
                        state.bubbleGroupExpanded = true
                    }
                }
                state.resetControlsTimeout()
            },
            onLongClick = {
                when (token.longPressActionId) {
                    "toggle_bubbles" -> {
                        state.bubbleGroupExpanded = !state.bubbleGroupExpanded
                    }
                    "open_interface" -> {
                        state.activeMenuPage = PlaybackMenuPage.INTERFACE_ICONS
                        state.threeDotMenuOpen = true
                    }
                    "disabled" -> {}
                    else -> {
                        state.activeMenuPage = PlaybackMenuPage.ROOT
                        state.threeDotMenuOpen = true
                    }
                }
            }
        ) { iconSize, tint ->
            val rotAngle = if (isRightAligned) 90f else -90f
            val chevronRes = StudioIconVariants.resolveDrawable(
                companionArrowToken,
                config.iconSet,
                R.drawable.ic_m3_dropdown_chevron
            )
            Image(
                painter = painterResource(chevronRes),
                contentDescription = "Expand",
                colorFilter = ColorFilter.tint(tint),
                modifier = Modifier.size(iconSize).rotate(rotAngle)
            )
        }
    }

    val collapseItem: @Composable () -> Unit = {
        StudioActionDisc(
            token = subToken("collapse_chevron", "Collapse"),
            isGlass = isGlass,
            onClick = {
                state.bubbleGroupExpanded = false
                state.resetControlsTimeout()
            }
        ) { iconSize, tint ->
            val rotAngle = if (isRightAligned) -90f else 90f
            val chevronRes = StudioIconVariants.resolveDrawable(
                companionArrowToken,
                config.iconSet,
                R.drawable.ic_m3_dropdown_chevron
            )
            Image(
                painter = painterResource(chevronRes),
                contentDescription = "Collapse",
                colorFilter = ColorFilter.tint(tint),
                modifier = Modifier.size(iconSize).rotate(rotAngle)
            )
        }
    }

    val activeBubbleTokens = remember(
        token.nestedTokenIds,
        token.nestedTokens,
        token.size,
        token.sizeDp,
        token.hasPill
    ) {
        token.resolveQuickBubbleTokens()
    }
    val toolsToDisplay = if (isRightAligned) activeBubbleTokens.reversed() else activeBubbleTokens
    val boxAlignment = if (isRightAligned) Alignment.CenterEnd else Alignment.CenterStart

    Box(contentAlignment = boxAlignment) {
        AnimatedVisibility(
            visible = !isExpanded,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(100))
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRightAligned) {
                    arrowItem()
                    leadItem()
                } else {
                    leadItem()
                    arrowItem()
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandHorizontally(
                expandFrom = if (isRightAligned) Alignment.End else Alignment.Start,
                animationSpec = tween(220, easing = FastOutSlowInEasing)
            ) + fadeIn(tween(180)),
            exit = shrinkHorizontally(
                shrinkTowards = if (isRightAligned) Alignment.End else Alignment.Start,
                animationSpec = tween(180, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(140))
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRightAligned) {
                    collapseItem()
                    toolsToDisplay.forEach { innerToken ->
                        val resolved = resolveInnerToken(innerToken)
                        StudioActionToolItem(
                            token = resolved,
                            isGlass = resolved.isPillVisible,
                            isMorphe = isMorphe,
                            state = state,
                            onSwitchToPortrait = onSwitchToPortrait
                        )
                    }
                } else {
                    toolsToDisplay.forEach { innerToken ->
                        val resolved = resolveInnerToken(innerToken)
                        StudioActionToolItem(
                            token = resolved,
                            isGlass = resolved.isPillVisible,
                            isMorphe = isMorphe,
                            state = state,
                            onSwitchToPortrait = onSwitchToPortrait
                        )
                    }
                    collapseItem()
                }
            }
        }
    }
}
