package com.freedom.player.core.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.components.CustomIconDesignerDialog
import com.freedom.player.core.ui.components.StudioPillSizing
import com.freedom.player.core.ui.components.toUiPillSpec
import kotlin.math.roundToInt

/**
 * Ergonomic Modular Bottom Sheet for configuring an Island / Capsule Container Box in Layout Studio.
 *
 * Unified WYSIWYG Architecture:
 * 1. Live Interactive Capsule Stage: Displays the actual capsule with authentic icons, [ ◀ ], [ ▶ ], and [ ✕ ] reordering.
 * 2. Inline Expandable Sub-Card: Tap any tool to edit its gestures, variant, phosphor weight, mini-pill, and active indicator.
 * 3. ➕ Add Tools: Catalog grid supporting Actions, Transport, and Furniture (Video Title, Time, Chapter Pill).
 * 4. 🎨 Capsule Style: Theme Mode (Inherit vs Custom), Frosted Glass Sheen, 1dp Corner Radius (0dp-32dp), 1dp Padding & Gap, 1% Opacity.
 * 5. Permanent Sticky Action Bar: [ ✕ Cancel ] and [ ✓ Save & Apply ].
 */
@Composable
internal fun StudioIslandBottomSheet(
    token: StudioToken,
    config: StudioLayoutConfig = StudioLayoutConfig(),
    iconSet: String = config.iconSet,
    onUpdate: (StudioToken) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)
    val initialToken = remember { token }
    var currentToken by remember { mutableStateOf(token) }

    // Active sub-tab below stage: "add_tools" or "capsule_style"
    var activeSubTab by remember { mutableStateOf("capsule_style") }

    // Index of the tool currently selected for detailed editing in the inline sub-card
    var selectedToolIndex by remember { mutableStateOf<Int?>(null) }
    var showInnerIconDesigner by remember { mutableStateOf(false) }

    val innerTokens = remember(currentToken.nestedTokens, currentToken.nestedTokenIds) {
        currentToken.resolveInnerTokens()
    }

    fun applyTokenChange(updated: StudioToken) {
        currentToken = updated
    }

    fun updateInnerTokens(newList: List<StudioToken>) {
        val updated = currentToken.copy(
            nestedTokens = newList,
            nestedTokenIds = newList.map { it.canonicalId }
        )
        applyTokenChange(updated)
    }

    Dialog(
        onDismissRequest = {
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioDesignTokens.ScrimModalDim)
                .clickable { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(StudioDesignTokens.Surface1)
                    .border(
                        StudioDesignTokens.HairlineStroke,
                        StudioDesignTokens.BorderHairline,
                        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    )
                    .clickable(enabled = false) {}
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Drag Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(StudioDesignTokens.Hairline)
                )

                // Sticky Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface3)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "⬭",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            BasicText(
                                "Island Capsule",
                                style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            BasicText(
                                "${innerTokens.size} Tools • ${currentToken.resolveIslandCornerRadiusDp().toInt()}dp Radius",
                                style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.5.sp)
                            )
                        }
                    }

                    // Close [ ✕ ]
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface2)
                            .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✕", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // =========================================================================
                    // 1. LIVE CAPSULE STAGE (WYSIWYG Interactive Preview + Arrangement Stage)
                    // =========================================================================
                    val radiusDp = currentToken.resolveIslandCornerRadiusDp()
                    val padH = currentToken.resolveIslandPaddingHDp()
                    val padV = currentToken.resolveIslandPaddingVDp()
                    val gap = currentToken.resolveIslandSpacingDp()
                    val bgAlpha = currentToken.resolveIslandBgAlpha()
                    val borderAlpha = currentToken.resolveIslandBorderAlpha()
                    val borderWidth = currentToken.resolveIslandBorderWidthDp()

                    // Resolve Capsule Background and Border Colors (Theme vs Custom)
                    val (capsuleBg, capsuleBorder) = if (currentToken.islandThemeMode == "inherit") {
                        when (config.pillTheme) {
                            StudioPillTheme.FROSTED_WHITE -> Pair(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.28f))
                            StudioPillTheme.HIGH_CONTRAST -> Pair(Color.Black.copy(alpha = 0.85f), Color.White.copy(alpha = 0.40f))
                            StudioPillTheme.CUSTOM -> {
                                val c = runCatching { Color(android.graphics.Color.parseColor(config.customPillColorHex)) }.getOrDefault(Color.Black)
                                Pair(c.copy(alpha = config.customPillOpacity.coerceIn(0f, 1f)), Color.White.copy(alpha = 0.25f))
                            }
                            else -> Pair(Color.Black.copy(alpha = bgAlpha), Color.White.copy(alpha = borderAlpha))
                        }
                    } else {
                        val c = if (currentToken.customPillFillHex != null) {
                            runCatching { Color(android.graphics.Color.parseColor(currentToken.customPillFillHex)) }.getOrDefault(Color.Black)
                        } else Color.Black
                        Pair(c.copy(alpha = bgAlpha), Color.White.copy(alpha = borderAlpha))
                    }

                    val shape = RoundedCornerShape(radiusDp.dp)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                "LIVE CAPSULE STAGE",
                                style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                            BasicText(
                                "Tap icon to customize • Use ◀ ▶ to reorder",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp)
                            )
                        }

                        // The Actual Live Capsule Surface
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(capsuleBg)
                                .then(
                                    if (currentToken.islandFrostedGlass) {
                                        Modifier.background(Color.White.copy(alpha = 0.08f))
                                    } else Modifier
                                )
                                .border(borderWidth.dp, capsuleBorder, shape)
                                .padding(horizontal = padH.dp, vertical = padV.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (innerTokens.isEmpty()) {
                                BasicText(
                                    "Capsule is empty. Add tools below.",
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(gap.dp)
                                ) {
                                    innerTokens.forEachIndexed { idx, toolToken ->
                                        val isSelected = selectedToolIndex == idx
                                        val toolId = toolToken.canonicalId
                                        val isTitle = toolId == "video_title"
                                        val isTime = toolId in setOf("time_elapsed", "time_duration", "time_combined")
                                        val childRes = StudioIconVariants.resolveDrawable(toolToken, iconSet)

                                        // Item Capsule Chunk: [ ◀ ] ( Icon / Label ) [ ▶ ] [ ✕ ]
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f)
                                                    else if (toolToken.hasPill) Color.White.copy(alpha = 0.12f)
                                                    else Color.Transparent
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSelected) StudioDesignTokens.AccentPrimary
                                                    else if (toolToken.hasPill) Color.White.copy(alpha = 0.20f)
                                                    else Color.Transparent,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .padding(horizontal = 4.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            // Move Left [ ◀ ]
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (idx > 0) StudioDesignTokens.Surface4 else Color.Transparent)
                                                    .clickable(enabled = idx > 0) {
                                                        val mutable = innerTokens.toMutableList()
                                                        val temp = mutable[idx - 1]
                                                        mutable[idx - 1] = mutable[idx]
                                                        mutable[idx] = temp
                                                        updateInnerTokens(mutable)
                                                        if (selectedToolIndex == idx) selectedToolIndex = idx - 1
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BasicText(
                                                    "◀",
                                                    style = TextStyle(
                                                        color = if (idx > 0) StudioDesignTokens.InkPrimary else StudioDesignTokens.InkMuted.copy(alpha = 0.3f),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }

                                            // Center Icon / Content (Click to Select & Open Sub-Card)
                                            Box(
                                                modifier = Modifier
                                                    .clickable {
                                                        selectedToolIndex = if (selectedToolIndex == idx) null else idx
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isTitle) {
                                                    BasicText(
                                                        "📝 Title",
                                                        style = TextStyle(color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                                    )
                                                } else if (isTime) {
                                                    BasicText(
                                                        "0:00",
                                                        style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    )
                                                } else if (childRes != 0) {
                                                    val opticalScale = StudioIconVariants.getOpticalMassScale(toolId)
                                                    val iconDp = (20f * opticalScale).dp
                                                    androidx.compose.foundation.Image(
                                                        painter = painterResource(childRes),
                                                        contentDescription = toolId,
                                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                                            if (isSelected) StudioDesignTokens.AccentPrimary else Color.White
                                                        ),
                                                        modifier = Modifier.size(iconDp)
                                                    )
                                                } else {
                                                    BasicText(
                                                        toolId.take(2).uppercase(),
                                                        style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                            }

                                            // Move Right [ ▶ ]
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (idx < innerTokens.size - 1) StudioDesignTokens.Surface4 else Color.Transparent)
                                                    .clickable(enabled = idx < innerTokens.size - 1) {
                                                        val mutable = innerTokens.toMutableList()
                                                        val temp = mutable[idx + 1]
                                                        mutable[idx + 1] = mutable[idx]
                                                        mutable[idx] = temp
                                                        updateInnerTokens(mutable)
                                                        if (selectedToolIndex == idx) selectedToolIndex = idx + 1
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BasicText(
                                                    "▶",
                                                    style = TextStyle(
                                                        color = if (idx < innerTokens.size - 1) StudioDesignTokens.InkPrimary else StudioDesignTokens.InkMuted.copy(alpha = 0.3f),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }

                                            // Remove [ ✕ ]
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Red.copy(alpha = 0.18f))
                                                    .clickable {
                                                        val updated = innerTokens.filterIndexed { i, _ -> i != idx }
                                                        updateInnerTokens(updated)
                                                        if (selectedToolIndex == idx) selectedToolIndex = null
                                                        else if (selectedToolIndex != null && selectedToolIndex!! > idx) selectedToolIndex = selectedToolIndex!! - 1
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BasicText(
                                                    "✕",
                                                    style = TextStyle(color = Color.Red, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // 2. INLINE EXPANDABLE SUB-CARD (When an inner tool is clicked on the stage)
                    // =========================================================================
                    if (selectedToolIndex != null && selectedToolIndex!! in innerTokens.indices) {
                        val selectedIdx = selectedToolIndex!!
                        val selectedTool = innerTokens[selectedIdx]
                        val toolId = selectedTool.canonicalId
                        val toolName = StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS.find { it.first == toolId }?.second ?: toolId

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.70f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Sub-Card Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BasicText("⚙️", style = TextStyle(fontSize = 13.sp))
                                    BasicText(
                                        "CUSTOMIZE: $toolName",
                                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StudioDesignTokens.Surface4)
                                        .clickable { selectedToolIndex = null }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("▲ Done", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                                }
                            }

                            // A. Mini-Pill Toggle (Bare Icon vs Mini-Disc Pill)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText("INNER CONTAINER", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(false to "Bare Icon", true to "Mini-Disc Pill").forEach { (hasPillVal, label) ->
                                        val isSelected = selectedTool.hasPill == hasPillVal
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface4)
                                                .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                                .clickable {
                                                    val nextIndicator = if (!hasPillVal && selectedTool.activeIndicatorStyle == StudioActiveIndicator.NONE) {
                                                        StudioActionRegistry.defaultActiveIndicatorStyle(toolId, false)
                                                    } else {
                                                        selectedTool.activeIndicatorStyle
                                                    }
                                                    val mutable = innerTokens.toMutableList()
                                                    mutable[selectedIdx] = selectedTool.copy(
                                                        hasPill = hasPillVal,
                                                        activeIndicatorStyle = nextIndicator
                                                    )
                                                    updateInnerTokens(mutable)
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(label, style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                                        }
                                    }
                                }
                            }

                            // B. Unified Icon Style & Family Launcher (Full 7-Pack Catalog + Optical Scale + Weights)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioDesignTokens.Surface4)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showInnerIconDesigner = true
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Image(
                                        painter = painterResource(StudioIconVariants.resolveDrawable(selectedTool, iconSet)),
                                        contentDescription = "Icon Style",
                                        colorFilter = ColorFilter.tint(StudioDesignTokens.AccentPrimary),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        BasicText(
                                            "Icon Style & Family",
                                            style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val iconLabel = StudioIconRegistry.resolveEntryLabel(selectedTool.iconVariant)
                                            ?: "Master (${StudioIconSet.displayName(iconSet)})"
                                        BasicText(
                                            iconLabel,
                                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                BasicText(
                                    "Customize ›",
                                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }

                            // D. Active State Indicator & Pill Glow (for stateful actions)
                            if (StudioActionRegistry.isStatefulAction(toolId)) {
                                val isMasterGlass = config.headerButtonStyle == "glass"
                                val childHasPill = StudioPillSizing.isTokenPillVisible(selectedTool, isMasterGlass)
                                val childPillSpec = (
                                    if (selectedTool.pillContainerMode == StudioPillContainerMode.CUSTOM) selectedTool.customPillSpec else null
                                )?.toUiPillSpec() ?: config.resolveMasterPillSpec().toUiPillSpec()
                                StudioActiveStateControlsCard(
                                    token = selectedTool,
                                    hasEffectivePill = childHasPill,
                                    effectivePillSpec = childPillSpec,
                                    showSimulateToggle = true,
                                    onUpdateToken = { updatedTool ->
                                        val mutable = innerTokens.toMutableList()
                                        mutable[selectedIdx] = updatedTool
                                        updateInnerTokens(mutable)
                                    }
                                )
                            }

                            // E. Touch Gestures: Single Tap Action
                            val availableTapActions = StudioActionRegistry.getTapActions(toolId)
                            if (availableTapActions.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    BasicText("SINGLE TAP ACTION", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        availableTapActions.forEach { opt ->
                                            val isSelected = (selectedTool.tapActionId ?: "default") == opt.id
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface4)
                                                    .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        val mutable = innerTokens.toMutableList()
                                                        mutable[selectedIdx] = selectedTool.copy(tapActionId = opt.id)
                                                        updateInnerTokens(mutable)
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BasicText(opt.label, style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                                            }
                                        }
                                    }
                                }
                            }

                            // F. Touch Gestures: Long Press Action
                            val availableLongActions = StudioActionRegistry.getLongPressActions(toolId)
                            if (availableLongActions.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    BasicText("LONG PRESS ACTION", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        availableLongActions.forEach { opt ->
                                            val isSelected = (selectedTool.longPressActionId ?: "default") == opt.id
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface4)
                                                    .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        val mutable = innerTokens.toMutableList()
                                                        mutable[selectedIdx] = selectedTool.copy(longPressActionId = opt.id)
                                                        updateInnerTokens(mutable)
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BasicText(opt.label, style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // 3. SUB-TAB SELECTOR (Add Tools vs Capsule Style)
                    // =========================================================================
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "capsule_style" to "🎨 Capsule Style & Finish",
                            "add_tools" to "➕ Add Tools to Capsule"
                        ).forEach { (tabId, label) ->
                            val isSelected = activeSubTab == tabId
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary else Color.Transparent)
                                    .clickable {
                                        activeSubTab = tabId
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    label,
                                    style = TextStyle(
                                        color = if (isSelected) Color.Black else StudioDesignTokens.InkSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    // =========================================================================
                    // 4. SUB-TAB CONTENT
                    // =========================================================================
                    when (activeSubTab) {
                        "add_tools" -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BasicText(
                                    "CATALOG (ACTIONS, TRANSPORT & FURNITURE)",
                                    style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS.chunked(2).forEach { rowPair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowPair.forEach { (toolId, toolLabel) ->
                                                val count = innerTokens.count { it.canonicalId == toolId }
                                                val childRes = StudioIconVariants.resolveDrawable(StudioToken(toolId), iconSet)

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (count > 0) StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f) else StudioDesignTokens.Surface3)
                                                        .border(1.dp, if (count > 0) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            // Add new instance of this tool to the capsule
                                                            val updated = innerTokens + StudioToken(
                                                                id = toolId,
                                                                type = StudioTokenType.ACTION,
                                                                size = currentToken.size,
                                                                hasPill = false,
                                                                activeIndicatorStyle = StudioActionRegistry.defaultActiveIndicatorStyle(toolId, false)
                                                            )
                                                            updateInnerTokens(updated)
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.weight(1f, fill = false),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            if (childRes != 0) {
                                                                androidx.compose.foundation.Image(
                                                                    painter = painterResource(childRes),
                                                                    contentDescription = null,
                                                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                                                        if (count > 0) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary
                                                                    ),
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                            BasicText(
                                                                toolLabel,
                                                                style = TextStyle(
                                                                    color = if (count > 0) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                                                                    fontSize = 12.sp,
                                                                    fontWeight = if (count > 0) FontWeight.SemiBold else FontWeight.Normal
                                                                ),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        BasicText(
                                                            if (count > 0) "+ ($count)" else "+",
                                                            style = TextStyle(
                                                                color = if (count > 0) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "capsule_style" -> {
                            val currentRadius = currentToken.resolveIslandCornerRadiusDp()
                            val currentPadH = currentToken.resolveIslandPaddingHDp()
                            val currentPadV = currentToken.resolveIslandPaddingVDp()
                            val currentGap = currentToken.resolveIslandSpacingDp()
                            val currentBgAlpha = currentToken.resolveIslandBgAlpha()
                            val currentBorderAlpha = currentToken.resolveIslandBorderAlpha()
                            val currentBorderWidth = currentToken.resolveIslandBorderWidthDp()

                            // A. GLOBAL THEME MODE (Inherit Layout Theme vs Custom Override)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BasicText("PILL THEME CONNECTION", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("inherit" to "Theme (Global)", "custom" to "Custom Override").forEach { (mode, label) ->
                                        val isSelected = currentToken.islandThemeMode == mode
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                                .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    applyTokenChange(currentToken.copy(islandThemeMode = mode))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(label, style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                                        }
                                    }
                                }
                            }

                            // B. FROSTED GLASS SHEEN TOGGLE
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        BasicText("FROSTED GLASS ACRYLIC", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                        BasicText("Translucent glass sheen with specular highlight", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(false to "OFF", true to "FROSTED").forEach { (frostVal, label) ->
                                            val isSelected = currentToken.islandFrostedGlass == frostVal
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface4)
                                                    .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        applyTokenChange(currentToken.copy(islandFrostedGlass = frostVal))
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BasicText(label, style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                                            }
                                        }
                                    }
                                }
                            }

                            // C. QUICK SHAPE PRESETS (Pill vs Squircle vs Sharp)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BasicText("SHAPE PRESETS", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        24f to "Pill (50%)",
                                        16f to "Squircle (16dp)",
                                        8f to "Soft (8dp)",
                                        0f to "Sharp (0dp)"
                                    ).forEach { (presetRadius, label) ->
                                        val isSelected = Math.abs(currentRadius - presetRadius) < 1.0f
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                                .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    applyTokenChange(currentToken.copy(islandCornerRadiusDp = presetRadius))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(label, style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }

                            // D. CORNER RADIUS 1DP STEPPER & SLIDER (0dp to 32dp)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        BasicText("CORNER ROUNDNESS", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                        BasicText(
                                            when {
                                                currentRadius == 0f -> "Sharp 90° Rectangular Box"
                                                currentRadius >= 24f -> "Continuous Full Capsule Pill"
                                                else -> "Rounded Squircle (${currentRadius.toInt()} dp)"
                                            },
                                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp)
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BasicText("${currentRadius.toInt()} dp", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            applyTokenChange(currentToken.copy(islandCornerRadiusDp = (currentRadius - 1f).coerceIn(0f, 32f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("-", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            applyTokenChange(currentToken.copy(islandCornerRadiusDp = (currentRadius + 1f).coerceIn(0f, 32f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                    }
                                }

                                StudioSliderTrack(
                                    value = currentRadius.coerceIn(0f, 32f),
                                    range = 0f..32f,
                                    step = 1f,
                                    activeColor = StudioDesignTokens.AccentPrimary,
                                    onValueChange = { next ->
                                        applyTokenChange(currentToken.copy(islandCornerRadiusDp = next.roundToInt().toFloat()))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                )
                            }

                            // E. HORIZONTAL & VERTICAL EDGE PADDING
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText("HORIZONTAL EDGE PADDING", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BasicText("${currentPadH.toInt()} dp", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            applyTokenChange(currentToken.copy(islandPaddingHDp = (currentPadH - 1f).coerceIn(2f, 24f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("-", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            applyTokenChange(currentToken.copy(islandPaddingHDp = (currentPadH + 1f).coerceIn(2f, 24f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                    }
                                }

                                StudioSliderTrack(
                                    value = currentPadH.coerceIn(2f, 24f),
                                    range = 2f..24f,
                                    step = 1f,
                                    onValueChange = { next ->
                                        applyTokenChange(currentToken.copy(islandPaddingHDp = next.roundToInt().toFloat()))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                )

                                Spacer(Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText("VERTICAL EDGE PADDING", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BasicText("${currentPadV.toInt()} dp", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            applyTokenChange(currentToken.copy(islandPaddingVDp = (currentPadV - 1f).coerceIn(0f, 14f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("-", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            applyTokenChange(currentToken.copy(islandPaddingVDp = (currentPadV + 1f).coerceIn(0f, 14f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                    }
                                }

                                StudioSliderTrack(
                                    value = currentPadV.coerceIn(0f, 14f),
                                    range = 0f..14f,
                                    step = 1f,
                                    onValueChange = { next ->
                                        applyTokenChange(currentToken.copy(islandPaddingVDp = next.roundToInt().toFloat()))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                )
                            }

                            // F. INNER GAP SPACING
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText("INNER TOOL GAP SPACING", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BasicText("${currentGap.toInt()} dp", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            applyTokenChange(currentToken.copy(islandSpacingDp = (currentGap - 1f).coerceIn(0f, 16f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("-", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            applyTokenChange(currentToken.copy(islandSpacingDp = (currentGap + 1f).coerceIn(0f, 16f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                    }
                                }

                                StudioSliderTrack(
                                    value = currentGap.coerceIn(0f, 16f),
                                    range = 0f..16f,
                                    step = 1f,
                                    onValueChange = { next ->
                                        applyTokenChange(currentToken.copy(islandSpacingDp = next.roundToInt().toFloat()))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                )
                            }

                            // G. BACKGROUND OPACITY (1% STEPS)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText("BACKGROUND OPACITY", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BasicText("${(currentBgAlpha * 100).roundToInt()}%", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            val next = ((currentBgAlpha - 0.01f) * 100).roundToInt() / 100f
                                            applyTokenChange(currentToken.copy(islandBgAlpha = next.coerceIn(0f, 1f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("-", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            val next = ((currentBgAlpha + 0.01f) * 100).roundToInt() / 100f
                                            applyTokenChange(currentToken.copy(islandBgAlpha = next.coerceIn(0f, 1f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                    }
                                }

                                StudioSliderTrack(
                                    value = currentBgAlpha.coerceIn(0f, 1f),
                                    range = 0f..1f,
                                    step = 0.01f,
                                    onValueChange = { next ->
                                        val rounded = (next * 100).roundToInt() / 100f
                                        applyTokenChange(currentToken.copy(islandBgAlpha = rounded))
                                    }
                                )
                            }

                            // H. BORDER STROKE & OPACITY
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText("BORDER OPACITY", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BasicText("${(currentBorderAlpha * 100).roundToInt()}%", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            val next = ((currentBorderAlpha - 0.01f) * 100).roundToInt() / 100f
                                            applyTokenChange(currentToken.copy(islandBorderAlpha = next.coerceIn(0f, 1f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("-", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                        Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).background(StudioDesignTokens.Surface4).border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp)).clickable {
                                            val next = ((currentBorderAlpha + 0.01f) * 100).roundToInt() / 100f
                                            applyTokenChange(currentToken.copy(islandBorderAlpha = next.coerceIn(0f, 1f)))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }, contentAlignment = Alignment.Center) { BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
                                    }
                                }

                                StudioSliderTrack(
                                    value = currentBorderAlpha.coerceIn(0f, 1f),
                                    range = 0f..1f,
                                    step = 0.01f,
                                    onValueChange = { next ->
                                        val rounded = (next * 100).roundToInt() / 100f
                                        applyTokenChange(currentToken.copy(islandBorderAlpha = rounded))
                                    }
                                )

                                Spacer(Modifier.height(4.dp))

                                BasicText("BORDER STROKE THICKNESS", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(0.5f to "0.5 dp", 0.75f to "0.75 dp", 1.0f to "1.0 dp", 1.5f to "1.5 dp", 2.0f to "2.0 dp").forEach { (widthVal, label) ->
                                        val isSelected = Math.abs(currentBorderWidth - widthVal) < 0.1f
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                                .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    applyTokenChange(currentToken.copy(islandBorderWidthDp = widthVal))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(label, style = TextStyle(color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // =========================================================================
                // 5. PERMANENT STICKY BOTTOM ACTION BAR ([ ✕ Cancel ] and [ ✓ Save & Apply ])
                // =========================================================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Cancel / Revert
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface3)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                            .clickable {
                                onUpdate(initialToken)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "✕ Cancel",
                            style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        )
                    }

                    // Save & Apply
                    Box(
                        modifier = Modifier
                            .weight(1.5f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.AccentPrimary)
                            .clickable {
                                onUpdate(currentToken)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "✓ Save & Apply",
                            style = TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }

    val activeIdx = selectedToolIndex
    if (showInnerIconDesigner && activeIdx != null && activeIdx in innerTokens.indices) {
        val targetInner = innerTokens[activeIdx]
        CustomIconDesignerDialog(
            initialToken = targetInner,
            iconSet = iconSet,
            targetTokenLabel = targetInner.label.ifBlank { targetInner.canonicalId.replace('_', ' ').replaceFirstChar { it.uppercase() } },
            onApply = { updatedInner ->
                val mutable = innerTokens.toMutableList()
                mutable[activeIdx] = updatedInner
                updateInnerTokens(mutable)
                showInnerIconDesigner = false
            },
            onResetToMaster = {
                val mutable = innerTokens.toMutableList()
                mutable[activeIdx] = targetInner.copy(iconVariant = null, iconWeight = null, iconScalePercent = null)
                updateInnerTokens(mutable)
                showInnerIconDesigner = false
            },
            onDismiss = { showInnerIconDesigner = false }
        )
    }
}
