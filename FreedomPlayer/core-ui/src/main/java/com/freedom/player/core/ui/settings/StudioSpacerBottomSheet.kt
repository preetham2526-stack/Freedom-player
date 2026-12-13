package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.*
import java.util.Locale

/**
 * Ergonomic Bottom Sheet for configuring an Anchored Spacer in Layout Studio.
 * 
 * Implements Model B (The Anchored Spatial Corridor):
 * - Anchored Bottom Sheet: Keeps live preview visible above in upper half of screen.
 * - Header Badge: Cyan [ ◀━▶ ] expansion glyph.
 * - Mode Selector: Fixed Width vs Elastic (Spring).
 * - Fixed Mode Dual Tab:
 *     1. [ 📍 Anchor Position (X) ]: Edge origin (|→ Left / Right ←|), position stepper (2 dp), slider, presets.
 *     2. [ ◀━▶ Gap Width (W) ]: Direction (|→ Right / ←|→ Center / ←| Left), width stepper (2 dp), slider, presets.
 * - Elastic Mode: Anti-Collision Minimum Squeeze Floor (2 dp to 1000 dp with 2 dp stepper & slider).
 * - Revertable [ ✕ Cancel ] and [ ✓ Save ] guarantees.
 */
@Composable
internal fun StudioSpacerBottomSheet(
    token: StudioToken,
    section: StudioSection? = null,
    tokens: List<StudioToken> = emptyList(),
    config: StudioLayoutConfig? = null,
    autoAnchorDp: Float = 0f,
    onUpdate: (StudioToken) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isVertical = section?.orientation == "vertical"
    val axisLabel = if (isVertical) "Y" else "X"
    val dimLabel = if (isVertical) "Height (H)" else "Width (W)"

    val configuration = LocalConfiguration.current
    val geometry = rememberStudioDeviceGeometry()
    val isMasterGlass = config?.headerButtonStyle == "glass"
    val hasSideNav = (config?.showNavBarInPlayer ?: false) && geometry.navBarMarginDp > 0f
    val effectiveCutoutMarginDp = if (geometry.cutoutMarginDp > 0f) geometry.cutoutMarginDp + 4f else 8f
    val effectiveEndMarginDp = if (hasSideNav) {
        geometry.navBarMarginDp + 8f
    } else if (geometry.cutoutMarginDp > 0f) {
        effectiveCutoutMarginDp
    } else {
        8f
    }
    val physicalLandscapeWidth = when {
        isVertical -> geometry.physicalHeightDp.coerceAtLeast(240f)
        section?.boundsMode == StudioBoundsMode.EDGE_TO_EDGE -> geometry.physicalWidthDp.coerceAtLeast(320f)
        else -> (geometry.physicalWidthDp - effectiveCutoutMarginDp - effectiveEndMarginDp).coerceAtLeast(160f)
    }
    val totalDimension = physicalLandscapeWidth
    val itemSpacing = section?.itemSpacingDp ?: 8f
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)

    val initialToken = remember {
        var tok = token
        if (tok.barrierPercent == null) {
            val physicalX = resolveStopperOffsetDp(tok, totalDimension)
            val computedPct = (physicalX / totalDimension * 100f).coerceIn(0f, 100f)
            tok = tok.copy(barrierPercent = computedPct)
        }
        if (tok.spacerPercent == null) {
            val physicalW = resolveSpacerWidthDp(tok, totalDimension)
            val computedWidthPct = (physicalW / totalDimension * 100f).coerceIn(0f, 100f)
            tok = tok.copy(spacerPercent = computedWidthPct)
        }
        tok
    }
    var currentToken by remember { mutableStateOf(initialToken) }

    var isElastic by remember { mutableStateOf(token.spacerMode == StudioSpacerMode.ELASTIC) }
    var activeSubTab by remember { mutableStateOf("position") } // "position" or "width"

    var isPositionPercent by remember { mutableStateOf(token.barrierMode == StudioBarrierMode.PERCENT) }
    var isWidthPercent by remember { mutableStateOf(token.spacerWidthMode == "percent") }

    var anchorEdge by remember {
        mutableStateOf(
            if (isVertical) {
                if (token.barrierMode == StudioBarrierMode.DP_BOTTOM) StudioBarrierMode.DP_BOTTOM else StudioBarrierMode.DP_TOP
            } else {
                if (token.barrierMode == StudioBarrierMode.DP_RIGHT) StudioBarrierMode.DP_RIGHT else StudioBarrierMode.DP_LEFT
            }
        )
    }
    var expandDirection by remember {
        mutableStateOf(
            if (isVertical && token.spacerExpandDirection == StudioSpacerExpand.EXPAND_RIGHT) {
                StudioSpacerExpand.EXPAND_DOWN
            } else {
                token.spacerExpandDirection
            }
        )
    }
    var isLocked by remember { mutableStateOf(token.isLocked) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    // Helper: calculate live physical Anchor offset in dp
    fun currentPhysicalXDp(): Float {
        return if (currentToken.isAnchorAuto && autoAnchorDp > 0f) {
            autoAnchorDp
        } else {
            resolveStopperOffsetDp(currentToken, totalDimension)
        }
    }

    // Helper: calculate live physical Width / Height in dp
    fun currentPhysicalWDp(): Float {
        return resolveSpacerWidthDp(currentToken, totalDimension)
    }

    // Helper: commit update to both internal state and live caller preview with automatic percentage backing
    fun applyTokenChange(updated: StudioToken) {
        val rawPhysicalX = if (updated.isAnchorAuto && autoAnchorDp > 0f) {
            autoAnchorDp
        } else if (updated.barrierMode == StudioBarrierMode.DP_RIGHT || updated.barrierMode == StudioBarrierMode.DP_BOTTOM) {
            (totalDimension - updated.barrierValue).coerceAtLeast(0f)
        } else if (updated.barrierMode == StudioBarrierMode.PERCENT) {
            (totalDimension * (updated.barrierValue / 100f)).coerceIn(0f, totalDimension)
        } else {
            updated.barrierValue.coerceIn(0f, totalDimension)
        }

        val previewTokensWithAnchor = if (tokens.isNotEmpty()) {
            val prePosPct = (rawPhysicalX / totalDimension * 100f).coerceIn(0f, 100f)
            val preTok = updated.copy(barrierPercent = prePosPct)
            tokens.map { if (it.id == updated.id) preTok else it }
        } else emptyList()

        val initialBounds = if (previewTokensWithAnchor.isNotEmpty()) {
            computeSpacerEditBoundsDp(
                targetSpacerId = updated.id,
                sectionTokens = previewTokensWithAnchor,
                totalSpanDp = totalDimension,
                itemSpacingDp = itemSpacing,
                isVertical = isVertical,
                isMasterGlass = isMasterGlass
            )
        } else {
            SpacerEditBounds(0f, totalDimension, 2f, totalDimension.coerceAtLeast(2f))
        }

        val physicalX = if (updated.isAnchorAuto) {
            rawPhysicalX.coerceIn(0f, totalDimension)
        } else {
            rawPhysicalX.coerceIn(initialBounds.minAnchorDp, initialBounds.maxAnchorDp)
        }
        val effectiveBarrierValue = if (updated.isAnchorAuto) {
            updated.barrierValue
        } else when (updated.barrierMode) {
            StudioBarrierMode.DP_RIGHT, StudioBarrierMode.DP_BOTTOM -> (totalDimension - physicalX).coerceAtLeast(0f)
            StudioBarrierMode.PERCENT -> (physicalX / totalDimension * 100f).coerceIn(0f, 100f)
            else -> physicalX
        }
        val posPct = (physicalX / totalDimension * 100f).coerceIn(0f, 100f)

        val rawPhysicalW = if (updated.spacerWidthMode == "percent" || updated.spacerWidthMode == StudioBarrierMode.PERCENT) {
            (totalDimension * (updated.spacerDp / 100f)).coerceIn(2f, totalDimension)
        } else {
            updated.spacerDp.coerceIn(2f, 1000f)
        }

        val finalBounds = if (tokens.isNotEmpty()) {
            val anchoredTok = updated.copy(barrierValue = effectiveBarrierValue, barrierPercent = posPct)
            computeSpacerEditBoundsDp(
                targetSpacerId = updated.id,
                sectionTokens = tokens.map { if (it.id == updated.id) anchoredTok else it },
                totalSpanDp = totalDimension,
                itemSpacingDp = itemSpacing,
                isVertical = isVertical,
                isMasterGlass = isMasterGlass
            )
        } else initialBounds

        val physicalW = rawPhysicalW.coerceIn(finalBounds.minWidthDp, finalBounds.maxWidthDp)
        val effectiveSpacerDp = if (updated.spacerWidthMode == "percent" || updated.spacerWidthMode == StudioBarrierMode.PERCENT) {
            (physicalW / totalDimension * 100f).coerceIn(0.1f, 100f)
        } else {
            physicalW
        }
        val widthPct = (physicalW / totalDimension * 100f).coerceIn(0f, 100f)

        val tokenWithPercent = updated.copy(
            barrierValue = effectiveBarrierValue,
            barrierPercent = posPct,
            spacerDp = effectiveSpacerDp,
            spacerPercent = widthPct
        )
        currentToken = tokenWithPercent
        onUpdate(tokenWithPercent)
    }

    Dialog(
        onDismissRequest = {
            onUpdate(initialToken)
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioDesignTokens.ScrimModalDim)
                .clickable {
                    onUpdate(initialToken)
                    onDismiss()
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(StudioDesignTokens.Surface1)
                    .border(
                        StudioDesignTokens.HairlineStroke,
                        StudioDesignTokens.BorderHairline,
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    )
                    .clickable(enabled = false) {}
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Drag Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .background(StudioDesignTokens.HairlineStrong, CircleShape)
                )

                // 2. Header Row: [ ◀━▶ ] Badge + Title + Overflow [ ⋮ ] + Close [ ✕ ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Expansion Badge in Cyan (AccentPrimary)
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.18f))
                                .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "◀━▶",
                                style = TextStyle(
                                    color = StudioDesignTokens.AccentPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        BasicText(
                            "Spacer",
                            style = TextStyle(
                                color = StudioDesignTokens.InkPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 3-dot overflow menu for secondary actions
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                .clickable {
                                    showOverflowMenu = !showOverflowMenu
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "⋮",
                                style = TextStyle(
                                    color = StudioDesignTokens.InkSecondary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        // Close button [ ✕ ] (Reverts and dismisses)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                .clickable {
                                    onUpdate(initialToken)
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "✕",
                                style = TextStyle(
                                    color = StudioDesignTokens.InkMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // Inline Overflow Actions if opened
                if (showOverflowMenu) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioDesignTokens.Surface3)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            "Reset spacer to 2 dp",
                            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.5.sp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(StudioDesignTokens.Surface4)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                .clickable {
                                    val resetToken = currentToken.copy(
                                        spacerMode = StudioSpacerMode.FIXED,
                                        spacerDp = 2f,
                                        spacerWidthMode = "dp",
                                        barrierValue = 2f,
                                        minElasticWidthDp = 2f
                                    )
                                    isElastic = false
                                    isWidthPercent = false
                                    applyTokenChange(resetToken)
                                    showOverflowMenu = false
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "Reset",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                // 3. Mode Selector: [ Fixed Width | Elastic (Spring) ] + Lock [ 🔒 / 🔓 ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Fixed Segment
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (!isElastic) StudioDesignTokens.Surface4 else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (!isElastic) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable(enabled = !isLocked) {
                                    if (isElastic) {
                                        isElastic = false
                                        applyTokenChange(currentToken.copy(spacerMode = StudioSpacerMode.FIXED))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "Fixed Width",
                                style = TextStyle(
                                    color = if (!isElastic) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        // Elastic Segment
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isElastic) StudioDesignTokens.Surface4 else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (isElastic) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable(enabled = !isLocked) {
                                    if (!isElastic) {
                                        isElastic = true
                                        applyTokenChange(currentToken.copy(spacerMode = StudioSpacerMode.ELASTIC))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "Elastic (Spring)",
                                style = TextStyle(
                                    color = if (isElastic) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    // Lock / Unlock Toggle
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isLocked) StudioDesignTokens.AccentAmber.copy(alpha = 0.18f) else StudioDesignTokens.Surface2)
                            .border(
                                1.dp,
                                if (isLocked) StudioDesignTokens.AccentAmber.copy(alpha = 0.6f) else StudioDesignTokens.Hairline,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                isLocked = !isLocked
                                applyTokenChange(currentToken.copy(isLocked = isLocked))
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Lock indicator
                            BasicText(
                                if (isLocked) "Locked" else "Unlocked",
                                style = TextStyle(
                                    color = if (isLocked) StudioDesignTokens.AccentAmber else StudioDesignTokens.InkMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // 4. Scrollable Content Area: Fixed Mode Dual-Tab vs Elastic Mode Squeeze Floor
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!isElastic) {
                    // Option 1 Sub-Tab Switcher: [ 📍 Anchor Position (X) | ◀━▶ Gap Width (W) ]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isPos = activeSubTab == "position"
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isPos) StudioDesignTokens.Surface4 else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (isPos) StudioDesignTokens.AccentPrimary.copy(alpha = 0.4f) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    activeSubTab = "position"
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .padding(vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "Anchor Position ($axisLabel)",
                                style = TextStyle(
                                    color = if (isPos) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isPos) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (!isPos) StudioDesignTokens.Surface4 else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (!isPos) StudioDesignTokens.AccentPrimary.copy(alpha = 0.4f) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    activeSubTab = "width"
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .padding(vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "◀━▶ Gap $dimLabel",
                                style = TextStyle(
                                    color = if (!isPos) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (!isPos) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }

                    if (activeSubTab == "position") {
                        // --- SUB-TAB 1: ANCHOR POSITION (X) ---
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Edge Origin: Start vs End
                            val isStartEdge = if (isVertical) anchorEdge == StudioBarrierMode.DP_TOP else anchorEdge == StudioBarrierMode.DP_LEFT
                            val startEdgeLabel = if (isVertical) "|↓ Top" else "|→ Left"
                            val endEdgeLabel = if (isVertical) "Bottom ↑|" else "Right ←|"
                            val startEdgeMode = if (isVertical) StudioBarrierMode.DP_TOP else StudioBarrierMode.DP_LEFT
                            val endEdgeMode = if (isVertical) StudioBarrierMode.DP_BOTTOM else StudioBarrierMode.DP_RIGHT

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isStartEdge) StudioDesignTokens.Surface4 else Color.Transparent)
                                        .border(1.dp, if (isStartEdge) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(6.dp))
                                    .clickable(enabled = !isLocked) {
                                        if (!isStartEdge) {
                                            val physicalX = currentPhysicalXDp()
                                            anchorEdge = startEdgeMode
                                            val newMode = if (isPositionPercent) StudioBarrierMode.PERCENT else startEdgeMode
                                            val newVal = if (isPositionPercent) currentToken.barrierValue else physicalX
                                            applyTokenChange(currentToken.copy(barrierMode = newMode, barrierValue = newVal, isAnchorAuto = false))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(startEdgeLabel, style = TextStyle(color = if (isStartEdge) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (!isStartEdge) StudioDesignTokens.Surface4 else Color.Transparent)
                                        .border(1.dp, if (!isStartEdge) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(6.dp))
                                    .clickable(enabled = !isLocked) {
                                        if (isStartEdge) {
                                            val physicalX = currentPhysicalXDp()
                                            anchorEdge = endEdgeMode
                                            val endDist = (totalDimension - physicalX).coerceAtLeast(0f)
                                            val newMode = if (isPositionPercent) StudioBarrierMode.PERCENT else endEdgeMode
                                            val newVal = if (isPositionPercent) currentToken.barrierValue else endDist
                                            applyTokenChange(currentToken.copy(barrierMode = newMode, barrierValue = newVal, isAnchorAuto = false))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(endEdgeLabel, style = TextStyle(color = if (!isStartEdge) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                }
                            }

                            // Unit Selector: [ dp | % ]
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (!isPositionPercent) StudioDesignTokens.Surface4 else Color.Transparent)
                                        .border(1.dp, if (!isPositionPercent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(6.dp))
                                    .clickable(enabled = !isLocked) {
                                        if (isPositionPercent) {
                                            val physicalX = currentPhysicalXDp()
                                            val dpVal = if (anchorEdge == StudioBarrierMode.DP_RIGHT) (physicalLandscapeWidth - physicalX).coerceAtLeast(0f) else physicalX
                                            isPositionPercent = false
                                            applyTokenChange(currentToken.copy(barrierMode = anchorEdge, barrierValue = dpVal))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("dp", style = TextStyle(color = if (!isPositionPercent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isPositionPercent) StudioDesignTokens.Surface4 else Color.Transparent)
                                        .border(1.dp, if (isPositionPercent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(6.dp))
                                    .clickable(enabled = !isLocked) {
                                        if (!isPositionPercent) {
                                            val physicalX = currentPhysicalXDp()
                                            val pct = (physicalX / physicalLandscapeWidth * 100f).coerceIn(0f, 100f)
                                            isPositionPercent = true
                                            applyTokenChange(currentToken.copy(barrierMode = StudioBarrierMode.PERCENT, barrierValue = pct))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("%", style = TextStyle(color = if (isPositionPercent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        // Position Stepper Card
                        val physicalX = currentPhysicalXDp()
                        val livePct = (physicalX / totalDimension * 100f).coerceIn(0f, 100f)
                        val primaryText = if (currentToken.isAnchorAuto) {
                            "${physicalX.toInt()} dp"
                        } else if (isPositionPercent) {
                            String.format(Locale.US, "%.1f %%", currentToken.barrierValue.coerceIn(0f, 100f))
                        } else {
                            "${currentToken.barrierValue.toInt()} dp"
                        }
                        val companionText = if (currentToken.isAnchorAuto) {
                            "( Auto · follows preceding items )"
                        } else if (isPositionPercent) {
                            "( ≈ ${physicalX.toInt()} dp )"
                        } else {
                            String.format(Locale.US, "( ≈ %.1f %% )", livePct)
                        }

                        // Auto Status & Reset Affordance
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentToken.isAnchorAuto) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f))
                                        .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        "✓ Auto-Anchor Active",
                                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StudioDesignTokens.AccentAmber.copy(alpha = 0.16f))
                                        .border(1.dp, StudioDesignTokens.AccentAmber.copy(alpha = 0.50f), RoundedCornerShape(6.dp))
                                        .clickable(enabled = !isLocked) {
                                            val defaultStartMode = if (isVertical) StudioBarrierMode.DP_TOP else StudioBarrierMode.DP_LEFT
                                            anchorEdge = defaultStartMode
                                            isPositionPercent = false
                                            applyTokenChange(
                                                currentToken.copy(
                                                    isAnchorAuto = true,
                                                    barrierValue = autoAnchorDp,
                                                    barrierMode = defaultStartMode
                                                )
                                            )
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        "↺ Reset to Auto (${autoAnchorDp.toInt()} dp)",
                                        style = TextStyle(color = StudioDesignTokens.AccentAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, if (isLocked) StudioDesignTokens.Hairline else StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Decrement [-2 dp]
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(StudioDesignTokens.Surface3)
                                        .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                        .clickable(enabled = !isLocked) {
                                            if (isPositionPercent) {
                                                val next = (currentToken.barrierValue - 0.25f).coerceIn(0f, 100f)
                                                applyTokenChange(currentToken.copy(barrierMode = StudioBarrierMode.PERCENT, barrierValue = next, isAnchorAuto = false))
                                            } else {
                                                val next = (currentToken.barrierValue - 2f).coerceIn(0f, totalDimension)
                                                applyTokenChange(currentToken.copy(barrierMode = anchorEdge, barrierValue = next, isAnchorAuto = false))
                                            }
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("−", style = TextStyle(color = if (isLocked) StudioDesignTokens.InkMuted.copy(alpha = 0.5f) else StudioDesignTokens.InkPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    BasicText(primaryText, style = TextStyle(color = if (isLocked) StudioDesignTokens.InkMuted else StudioDesignTokens.AccentPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold))
                                    BasicText(companionText, style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                                }

                                // Increment [+2 dp]
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(StudioDesignTokens.Surface3)
                                        .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                        .clickable(enabled = !isLocked) {
                                            if (isPositionPercent) {
                                                val next = (currentToken.barrierValue + 0.25f).coerceIn(0f, 100f)
                                                applyTokenChange(currentToken.copy(barrierMode = StudioBarrierMode.PERCENT, barrierValue = next, isAnchorAuto = false))
                                            } else {
                                                val next = (currentToken.barrierValue + 2f).coerceIn(0f, totalDimension)
                                                applyTokenChange(currentToken.copy(barrierMode = anchorEdge, barrierValue = next, isAnchorAuto = false))
                                            }
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("+", style = TextStyle(color = if (isLocked) StudioDesignTokens.InkMuted.copy(alpha = 0.5f) else StudioDesignTokens.InkPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        // Position Slider Track
                        val sliderRange = if (isPositionPercent) 0f..100f else 0f..totalDimension
                        val currentSliderValue = (if (isPositionPercent) currentToken.barrierValue else currentToken.barrierValue).coerceIn(sliderRange)

                        StudioSliderTrack(
                            value = currentSliderValue,
                            range = sliderRange,
                            step = if (isPositionPercent) 0.25f else 2f,
                            activeColor = StudioDesignTokens.AccentPrimary,
                            enabled = !isLocked,
                            onValueChange = { stepped ->
                                if (isPositionPercent) {
                                    applyTokenChange(currentToken.copy(barrierMode = StudioBarrierMode.PERCENT, barrierValue = stepped, isAnchorAuto = false))
                                } else {
                                    applyTokenChange(currentToken.copy(barrierMode = anchorEdge, barrierValue = stepped, isAnchorAuto = false))
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                        )

                        // Scrollable Position Presets Row
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isPositionPercent) {
                                listOf(0f, 10f, 20f, 33.3f, 50f, 66.6f, 80f, 100f).forEach { presetPct ->
                                    val isSelected = Math.abs(currentToken.barrierValue - presetPct) < 0.6f
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                            .border(0.75.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                            .clickable(enabled = !isLocked) {
                                                applyTokenChange(currentToken.copy(barrierMode = StudioBarrierMode.PERCENT, barrierValue = presetPct))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText("${presetPct.toInt()}%", style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal))
                                    }
                                }
                            } else {
                                listOf(0f, 50f, 100f, 160f, 240f, 320f, 400f, 500f, 600f, 700f, 800f).forEach { presetDp ->
                                    val isSelected = currentToken.barrierValue.toInt() == presetDp.toInt()
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                            .border(0.75.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                            .clickable(enabled = !isLocked) {
                                                applyTokenChange(currentToken.copy(barrierMode = anchorEdge, barrierValue = presetDp))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText("${presetDp.toInt()}", style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal))
                                    }
                                }
                            }
                        }

                    } else {
                        // --- SUB-TAB 2: GAP WIDTH (W) ---
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Expansion Direction: [ |→ Right | ←|→ Center | ←| Left ]
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val directionItems = if (isVertical) {
                                    listOf(
                                        Triple(StudioSpacerExpand.EXPAND_DOWN, "|↓", "Down"),
                                        Triple(StudioSpacerExpand.EXPAND_CENTER, "↑|↓", "Center"),
                                        Triple(StudioSpacerExpand.EXPAND_UP, "↑|", "Up")
                                    )
                                } else {
                                    listOf(
                                        Triple(StudioSpacerExpand.EXPAND_RIGHT, "|→", "Right"),
                                        Triple(StudioSpacerExpand.EXPAND_CENTER, "←|→", "Center"),
                                        Triple(StudioSpacerExpand.EXPAND_LEFT, "←|", "Left")
                                    )
                                }
                                directionItems.forEach { (dir, symbol, _) ->
                                    val isCurrent = expandDirection == dir
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isCurrent) StudioDesignTokens.Surface4 else Color.Transparent)
                                            .border(1.dp, if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(6.dp))
                                            .clickable(enabled = !isLocked) {
                                                expandDirection = dir
                                                applyTokenChange(currentToken.copy(spacerExpandDirection = dir))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(symbol, style = TextStyle(color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                    }
                                }
                            }

                            // Width Unit: [ dp | % ]
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (!isWidthPercent) StudioDesignTokens.Surface4 else Color.Transparent)
                                        .border(1.dp, if (!isWidthPercent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(6.dp))
                                        .clickable(enabled = !isLocked) {
                                            if (isWidthPercent) {
                                                isWidthPercent = false
                                                val dpVal = resolveSpacerWidthDp(currentToken, physicalLandscapeWidth)
                                                applyTokenChange(currentToken.copy(spacerWidthMode = "dp", spacerDp = dpVal))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("dp", style = TextStyle(color = if (!isWidthPercent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isWidthPercent) StudioDesignTokens.Surface4 else Color.Transparent)
                                        .border(1.dp, if (isWidthPercent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(6.dp))
                                        .clickable(enabled = !isLocked) {
                                            if (!isWidthPercent) {
                                                isWidthPercent = true
                                                val pct = (currentToken.spacerDp / physicalLandscapeWidth * 100f).coerceIn(0.2f, 100f)
                                                applyTokenChange(currentToken.copy(spacerWidthMode = "percent", spacerDp = pct))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("%", style = TextStyle(color = if (isWidthPercent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        // Width Stepper Card
                        val physicalW = currentPhysicalWDp()
                        val livePctW = (physicalW / physicalLandscapeWidth * 100f).coerceIn(0.1f, 100f)
                        val primaryTextW = if (isWidthPercent) {
                            String.format(Locale.US, "%.1f %%", currentToken.spacerDp.coerceIn(0.1f, 100f))
                        } else {
                            "${currentToken.spacerDp.toInt()} dp"
                        }
                        val companionTextW = if (isWidthPercent) {
                            "( ≈ ${physicalW.toInt()} dp )"
                        } else {
                            String.format(Locale.US, "( ≈ %.1f %% )", livePctW)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, if (isLocked) StudioDesignTokens.Hairline else StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Decrement [-2 dp]
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(StudioDesignTokens.Surface3)
                                        .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                        .clickable(enabled = !isLocked) {
                                            if (isWidthPercent) {
                                                val next = (currentToken.spacerDp - 0.25f).coerceIn(0.25f, 100f)
                                                applyTokenChange(currentToken.copy(spacerDp = next))
                                            } else {
                                                val next = (currentToken.spacerDp - 2f).coerceIn(2f, 1000f)
                                                applyTokenChange(currentToken.copy(spacerDp = next))
                                            }
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("−", style = TextStyle(color = if (isLocked) StudioDesignTokens.InkMuted.copy(alpha = 0.5f) else StudioDesignTokens.InkPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    BasicText(primaryTextW, style = TextStyle(color = if (isLocked) StudioDesignTokens.InkMuted else StudioDesignTokens.AccentPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold))
                                    BasicText(companionTextW, style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                                }

                                // Increment [+2 dp]
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(StudioDesignTokens.Surface3)
                                        .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                        .clickable(enabled = !isLocked) {
                                            if (isWidthPercent) {
                                                val next = (currentToken.spacerDp + 0.25f).coerceIn(0.25f, 100f)
                                                applyTokenChange(currentToken.copy(spacerDp = next))
                                            } else {
                                                val next = (currentToken.spacerDp + 2f).coerceIn(2f, 1000f)
                                                applyTokenChange(currentToken.copy(spacerDp = next))
                                            }
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("+", style = TextStyle(color = if (isLocked) StudioDesignTokens.InkMuted.copy(alpha = 0.5f) else StudioDesignTokens.InkPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        // Width Slider Track (2 to 1000 dp or 0 to 100%)
                        val widthSliderRange = if (isWidthPercent) 0.25f..100f else 2f..1000f
                        val currentWidthSliderVal = currentToken.spacerDp.coerceIn(widthSliderRange)

                        StudioSliderTrack(
                            value = currentWidthSliderVal,
                            range = widthSliderRange,
                            step = if (isWidthPercent) 0.25f else 2f,
                            activeColor = StudioDesignTokens.AccentPrimary,
                            enabled = !isLocked,
                            onValueChange = { stepped ->
                                applyTokenChange(currentToken.copy(spacerDp = stepped))
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                        )

                        // Scrollable Width Presets Row (2 to 1000 dp or 1 to 50%)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isWidthPercent) {
                                listOf(1f, 2.5f, 5f, 10f, 15f, 20f, 25f, 33.3f, 50f).forEach { presetPct ->
                                    val isSelected = Math.abs(currentToken.spacerDp - presetPct) < 0.6f
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                            .border(0.75.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                            .clickable(enabled = !isLocked) {
                                                applyTokenChange(currentToken.copy(spacerWidthMode = "percent", spacerDp = presetPct))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val label = if (presetPct == 33.3f) "33%" else "${presetPct.toInt()}%"
                                        BasicText(label, style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal))
                                    }
                                }
                            } else {
                                listOf(2f, 4f, 8f, 16f, 24f, 32f, 48f, 64f, 96f, 128f, 200f, 350f, 500f, 750f, 1000f).forEach { presetVal ->
                                    val isSelected = currentToken.spacerDp.toInt() == presetVal.toInt()
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                            .border(0.75.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                            .clickable(enabled = !isLocked) {
                                                applyTokenChange(currentToken.copy(spacerWidthMode = "dp", spacerDp = presetVal))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText("${presetVal.toInt()}", style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal))
                                    }
                                }
                            }
                        }
                    }

                } else {
                    // --- ELASTIC (SPRING) MODE: MINIMUM SQUEEZE FLOOR ---
                    BasicText(
                        "Minimum Squeeze Floor (Anti-Collision)",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    )

                    // Stepper Card for Minimum Squeeze Floor
                    val floorVal = currentToken.minElasticWidthDp.coerceIn(2f, 1000f)
                    val floorPct = (floorVal / physicalLandscapeWidth * 100f).coerceIn(0.1f, 100f)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, if (isLocked) StudioDesignTokens.Hairline else StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Decrement [-2 dp]
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(StudioDesignTokens.Surface3)
                                    .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                    .clickable(enabled = !isLocked) {
                                        val next = (floorVal - 2f).coerceIn(2f, 1000f)
                                        applyTokenChange(currentToken.copy(minElasticWidthDp = next))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("−", style = TextStyle(color = if (isLocked) StudioDesignTokens.InkMuted.copy(alpha = 0.5f) else StudioDesignTokens.InkPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                BasicText("${floorVal.toInt()} dp", style = TextStyle(color = if (isLocked) StudioDesignTokens.InkMuted else StudioDesignTokens.AccentPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold))
                                BasicText(String.format(Locale.US, "( ≈ %.1f %% )", floorPct), style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                            }

                            // Increment [+2 dp]
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(StudioDesignTokens.Surface3)
                                    .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                    .clickable(enabled = !isLocked) {
                                        val next = (floorVal + 2f).coerceIn(2f, 1000f)
                                        applyTokenChange(currentToken.copy(minElasticWidthDp = next))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("+", style = TextStyle(color = if (isLocked) StudioDesignTokens.InkMuted.copy(alpha = 0.5f) else StudioDesignTokens.InkPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }

                    // Squeeze Floor Slider (2 to 1000 dp)
                    StudioSliderTrack(
                        value = floorVal,
                        range = 2f..1000f,
                        step = 2f,
                        activeColor = StudioDesignTokens.AccentPrimary,
                        enabled = !isLocked,
                        onValueChange = { stepped ->
                            applyTokenChange(currentToken.copy(minElasticWidthDp = stepped))
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    )

                    // Scrollable Presets for Minimum Floor
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(2f, 4f, 8f, 16f, 24f, 32f, 48f, 64f, 96f, 128f, 200f).forEach { presetVal ->
                            val isSelected = floorVal.toInt() == presetVal.toInt()
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                    .border(0.75.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                    .clickable(enabled = !isLocked) {
                                        applyTokenChange(currentToken.copy(minElasticWidthDp = presetVal))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("${presetVal.toInt()}", style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal))
                            }
                        }
                    }

                    BasicText(
                        "Buttons dynamically push apart, but will never compress closer than this floor.",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                }

                // 5. Sticky Bottom Action Buttons: [ ✕ Cancel ] vs [ ✓ Save ]
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Revert / Cancel Button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface3)
                            .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                            .clickable {
                                onUpdate(initialToken)
                                onDismiss()
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✕ Cancel", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                    }

                    // Save / Apply Button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.AccentPrimary)
                            .clickable {
                                onUpdate(currentToken)
                                onDismiss()
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✓ Save", style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}
