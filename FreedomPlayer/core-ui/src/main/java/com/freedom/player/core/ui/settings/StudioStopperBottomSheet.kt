package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.StudioBarrierMode
import com.freedom.player.core.data.StudioBoundsMode
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.data.StudioSection
import com.freedom.player.core.data.computeStopperEditBoundsDp
import com.freedom.player.core.data.resolveStopperOffsetDp
import java.util.Locale

/**
 * Ergonomic Bottom Sheet for configuring a Stopper (Wall) token in Layout Studio.
 * 
 * Features:
 * - Anchored bottom sheet: keeps live device preview in the upper screen unobstructed.
 * - Dual Units: linked DP (2 dp steps) and % (0.25% steps) with fractional precision.
 * - Anchor Selector: Left [ |→ ] vs Right [ ←| ] with visual position preservation.
 * - Lock/Unlock protection: disables adjustment while locked.
 * - Interactive scrub slider with tactile haptics.
 * - Revertable [ ✕ Cancel ] and [ ✓ Save ] guarantees.
 */
@Composable
internal fun StudioStopperBottomSheet(
    token: StudioToken,
    section: StudioSection? = null,
    tokens: List<StudioToken> = emptyList(),
    config: StudioLayoutConfig? = null,
    onUpdate: (StudioToken) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val geometry = rememberStudioDeviceGeometry()
    val isVertical = section?.orientation == "vertical"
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
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)

    val initialToken = remember {
        if (token.barrierPercent == null) {
            val physicalX = resolveStopperOffsetDp(token, physicalLandscapeWidth)
            val computedPct = (physicalX / physicalLandscapeWidth * 100f).coerceIn(0f, 100f)
            token.copy(barrierPercent = computedPct)
        } else {
            token
        }
    }
    var currentToken by remember { mutableStateOf(initialToken) }

    var isPercentMode by remember { mutableStateOf(token.barrierMode == StudioBarrierMode.PERCENT) }
    var anchorMode by remember {
        mutableStateOf(if (token.barrierMode == StudioBarrierMode.DP_RIGHT) StudioBarrierMode.DP_RIGHT else StudioBarrierMode.DP_LEFT)
    }
    var isLocked by remember { mutableStateOf(token.isLocked) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val itemSpacing = section?.itemSpacingDp ?: 8f
    val (minLimitDp, maxLimitDp) = remember(tokens, token.id, itemSpacing, isVertical, isMasterGlass, physicalLandscapeWidth) {
        computeStopperEditBoundsDp(
            targetStopperId = token.id,
            sectionTokens = tokens,
            totalSpanDp = physicalLandscapeWidth,
            itemSpacingDp = itemSpacing,
            isVertical = isVertical,
            isMasterGlass = isMasterGlass
        )
    }

    // Helper: calculate live physical X offset from left in dp
    fun currentPhysicalXDp(): Float {
        return resolveStopperOffsetDp(currentToken, physicalLandscapeWidth)
    }

    // Helper: commit update to both internal state and live caller preview with automatic percentage backing
    fun applyTokenChange(updated: StudioToken) {
        val rawPhysicalX = if (updated.barrierMode == StudioBarrierMode.DP_RIGHT) {
            (physicalLandscapeWidth - updated.barrierValue).coerceAtLeast(0f)
        } else if (updated.barrierMode == StudioBarrierMode.PERCENT) {
            (physicalLandscapeWidth * (updated.barrierValue / 100f)).coerceIn(0f, physicalLandscapeWidth)
        } else {
            updated.barrierValue.coerceIn(0f, physicalLandscapeWidth)
        }
        val clampedPhysicalX = rawPhysicalX.coerceIn(minLimitDp, maxLimitDp)
        val effectiveBarrierValue = when (updated.barrierMode) {
            StudioBarrierMode.DP_RIGHT -> (physicalLandscapeWidth - clampedPhysicalX).coerceAtLeast(0f)
            StudioBarrierMode.PERCENT -> (clampedPhysicalX / physicalLandscapeWidth * 100f).coerceIn(0f, 100f)
            else -> clampedPhysicalX
        }
        val pct = (clampedPhysicalX / physicalLandscapeWidth * 100f).coerceIn(0f, 100f)
        val tokenWithPercent = updated.copy(
            barrierValue = effectiveBarrierValue,
            barrierPercent = pct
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

                // 2. Header Row: [ ❚ ] Redline Icon + Title + Overflow [ ⋮ ] + Close [ ✕ ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Visual Redline Badge matching StudioPreview & Item card
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(StudioDesignTokens.AccentDanger.copy(alpha = 0.18f))
                                .border(1.dp, StudioDesignTokens.AccentDanger.copy(alpha = 0.40f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(13.dp)
                                    .background(StudioDesignTokens.AccentDanger, RoundedCornerShape(1.dp))
                            )
                        }

                        BasicText(
                            "Stopper (Wall)",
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
                            "Reset barrier to center (50%)",
                            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.5.sp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(StudioDesignTokens.Surface4)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                .clickable {
                                    val resetToken = currentToken.copy(
                                        barrierMode = StudioBarrierMode.PERCENT,
                                        barrierValue = 50f
                                    )
                                    isPercentMode = true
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

                // 3. Compact Segmented Controls: Anchor [ |→ | ←| ] + Unit [ dp | % ] + Lock [ 🔒 / 🔓 ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Anchor Direction: Left [ |→ ] vs Right [ ←| ]
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isLeftActive = anchorMode == StudioBarrierMode.DP_LEFT
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isLeftActive) StudioDesignTokens.Surface4 else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (isLeftActive) StudioDesignTokens.AccentDanger.copy(alpha = 0.5f) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable(enabled = !isLocked) {
                                    if (!isLeftActive) {
                                        val physicalX = currentPhysicalXDp()
                                        anchorMode = StudioBarrierMode.DP_LEFT
                                        val newMode = if (isPercentMode) StudioBarrierMode.PERCENT else StudioBarrierMode.DP_LEFT
                                        val newVal = if (isPercentMode) currentToken.barrierValue else physicalX
                                        applyTokenChange(currentToken.copy(barrierMode = newMode, barrierValue = newVal))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "|→",
                                style = TextStyle(
                                    color = if (isLeftActive) StudioDesignTokens.AccentDanger else StudioDesignTokens.InkMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (!isLeftActive) StudioDesignTokens.Surface4 else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (!isLeftActive) StudioDesignTokens.AccentDanger.copy(alpha = 0.5f) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable(enabled = !isLocked) {
                                    if (isLeftActive) {
                                        val physicalX = currentPhysicalXDp()
                                        anchorMode = StudioBarrierMode.DP_RIGHT
                                        val rightDist = (physicalLandscapeWidth - physicalX).coerceAtLeast(0f)
                                        val newMode = if (isPercentMode) StudioBarrierMode.PERCENT else StudioBarrierMode.DP_RIGHT
                                        val newVal = if (isPercentMode) currentToken.barrierValue else rightDist
                                        applyTokenChange(currentToken.copy(barrierMode = newMode, barrierValue = newVal))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "←|",
                                style = TextStyle(
                                    color = if (!isLeftActive) StudioDesignTokens.AccentDanger else StudioDesignTokens.InkMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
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
                        // dp segment
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (!isPercentMode) StudioDesignTokens.Surface4 else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (!isPercentMode) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable(enabled = !isLocked) {
                                    if (isPercentMode) {
                                        val physicalX = currentPhysicalXDp()
                                        val dpVal = if (anchorMode == StudioBarrierMode.DP_RIGHT) {
                                            (physicalLandscapeWidth - physicalX).coerceAtLeast(0f)
                                        } else {
                                            physicalX
                                        }
                                        isPercentMode = false
                                        applyTokenChange(currentToken.copy(barrierMode = anchorMode, barrierValue = dpVal))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "dp",
                                style = TextStyle(
                                    color = if (!isPercentMode) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        // % segment
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isPercentMode) StudioDesignTokens.Surface4 else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (isPercentMode) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable(enabled = !isLocked) {
                                    if (!isPercentMode) {
                                        val physicalX = currentPhysicalXDp()
                                        val pct = (physicalX / physicalLandscapeWidth * 100f).coerceIn(0f, 100f)
                                        isPercentMode = true
                                        applyTokenChange(currentToken.copy(barrierMode = StudioBarrierMode.PERCENT, barrierValue = pct))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "%",
                                style = TextStyle(
                                    color = if (isPercentMode) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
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
                            BasicText(
                                if (isLocked) "🔒" else "🔓",
                                style = TextStyle(fontSize = 12.sp)
                            )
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

                // Scrollable Body Container
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 4. Stepper Card with Live Dual Readouts
                val physicalX = currentPhysicalXDp()
                val livePct = (physicalX / physicalLandscapeWidth * 100f).coerceIn(0f, 100f)
                val primaryText = if (isPercentMode) {
                    String.format(Locale.US, "%.1f %%", currentToken.barrierValue.coerceIn(0f, 100f))
                } else {
                    "${currentToken.barrierValue.toInt()} dp"
                }
                val companionText = if (isPercentMode) {
                    "( ≈ ${physicalX.toInt()} dp )"
                } else {
                    String.format(Locale.US, "( ≈ %.1f %% )", livePct)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioDesignTokens.Surface2)
                        .border(
                            1.dp,
                            if (isLocked) StudioDesignTokens.Hairline else StudioDesignTokens.AccentDanger.copy(alpha = 0.40f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Decrement Button [ − ]
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isLocked) StudioDesignTokens.Surface3.copy(alpha = 0.5f) else StudioDesignTokens.Surface3)
                                .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                .clickable(enabled = !isLocked) {
                                    if (isPercentMode) {
                                        val next = (currentToken.barrierValue - 0.25f).coerceIn(0f, 100f)
                                        applyTokenChange(currentToken.copy(barrierMode = StudioBarrierMode.PERCENT, barrierValue = next))
                                    } else {
                                        val next = (currentToken.barrierValue - 2f).coerceIn(0f, physicalLandscapeWidth)
                                        applyTokenChange(currentToken.copy(barrierMode = anchorMode, barrierValue = next))
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "−",
                                style = TextStyle(
                                    color = if (isLocked) StudioDesignTokens.InkMuted.copy(alpha = 0.5f) else StudioDesignTokens.InkPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        // Center Dual Indicator
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            BasicText(
                                primaryText,
                                style = TextStyle(
                                    color = if (isLocked) StudioDesignTokens.InkMuted else StudioDesignTokens.AccentDanger,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            BasicText(
                                companionText,
                                style = TextStyle(
                                    color = StudioDesignTokens.InkMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }

                        // Increment Button [ + ]
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isLocked) StudioDesignTokens.Surface3.copy(alpha = 0.5f) else StudioDesignTokens.Surface3)
                                .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                .clickable(enabled = !isLocked) {
                                    if (isPercentMode) {
                                        val next = (currentToken.barrierValue + 0.25f).coerceIn(0f, 100f)
                                        applyTokenChange(currentToken.copy(barrierMode = StudioBarrierMode.PERCENT, barrierValue = next))
                                    } else {
                                        val next = (currentToken.barrierValue + 2f).coerceIn(0f, physicalLandscapeWidth)
                                        applyTokenChange(currentToken.copy(barrierMode = anchorMode, barrierValue = next))
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "+",
                                style = TextStyle(
                                    color = if (isLocked) StudioDesignTokens.InkMuted.copy(alpha = 0.5f) else StudioDesignTokens.InkPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // 5. Tactile Interactive Horizontal Scrub Slider
                val sliderRange = if (isPercentMode) 0f..100f else 0f..physicalLandscapeWidth
                val currentSliderValue = (if (isPercentMode) currentToken.barrierValue else currentToken.barrierValue).coerceIn(sliderRange)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    StudioSliderTrack(
                        value = currentSliderValue,
                        range = sliderRange,
                        step = if (isPercentMode) 0.25f else 2f,
                        activeColor = StudioDesignTokens.AccentDanger,
                        enabled = !isLocked,
                        onValueChange = { stepped ->
                            if (isPercentMode) {
                                applyTokenChange(currentToken.copy(barrierMode = StudioBarrierMode.PERCENT, barrierValue = stepped))
                            } else {
                                applyTokenChange(currentToken.copy(barrierMode = anchorMode, barrierValue = stepped))
                            }
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BasicText(
                            if (isPercentMode) "0%" else "0 dp",
                            style = TextStyle(color = StudioDesignTokens.InkSubtle, fontSize = 10.sp)
                        )
                        BasicText(
                            if (isPercentMode) "100%" else "${physicalLandscapeWidth.toInt()} dp",
                            style = TextStyle(color = StudioDesignTokens.InkSubtle, fontSize = 10.sp)
                        )
                    }
                }

                // 6. Quick Presets Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isPercentMode) {
                        listOf(20f, 33.3f, 50f, 66.6f, 80f).forEach { presetPct ->
                            val isSelected = Math.abs(currentToken.barrierValue - presetPct) < 0.6f
                            val label = "${presetPct.toInt()}%"
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 56.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) StudioDesignTokens.AccentDanger.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                    .border(
                                        0.75.dp,
                                        if (isSelected) StudioDesignTokens.AccentDanger else StudioDesignTokens.Hairline,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable(enabled = !isLocked) {
                                        applyTokenChange(currentToken.copy(barrierMode = StudioBarrierMode.PERCENT, barrierValue = presetPct))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    label,
                                    style = TextStyle(
                                        color = if (isSelected) StudioDesignTokens.AccentDanger else StudioDesignTokens.InkSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                            }
                        }
                    } else {
                        listOf(160f, 320f, 480f, 640f, 800f).forEach { presetDp ->
                            val isSelected = currentToken.barrierValue.toInt() == presetDp.toInt()
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 56.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) StudioDesignTokens.AccentDanger.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                    .border(
                                        0.75.dp,
                                        if (isSelected) StudioDesignTokens.AccentDanger else StudioDesignTokens.Hairline,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable(enabled = !isLocked) {
                                        applyTokenChange(currentToken.copy(barrierMode = anchorMode, barrierValue = presetDp))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    "${presetDp.toInt()}",
                                    style = TextStyle(
                                        color = if (isSelected) StudioDesignTokens.AccentDanger else StudioDesignTokens.InkSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                            }
                        }
                    }
                }

                }

                // 7. Sticky Bottom Action Buttons: [ ✕ Cancel ] vs [ ✓ Save ]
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
                        BasicText(
                            "✕ Cancel",
                            style = TextStyle(
                                color = StudioDesignTokens.InkSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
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
                        BasicText(
                            "✓ Save",
                            style = TextStyle(
                                color = StudioDesignTokens.OnAccentPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}
