package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.StudioActionRegistry
import com.freedom.player.core.data.StudioIconSet
import com.freedom.player.core.data.StudioNestedToolsCatalog
import com.freedom.player.core.data.StudioPillContainerMode
import com.freedom.player.core.data.StudioPillSpec
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.data.resolveDropdownYOffsetDp
import com.freedom.player.core.ui.components.StudioPillSizing

/**
 * Modular 3-Island Dropdown Configuration component for Layout Studio.
 * Supports independent per-tool full customization (icon, size, pill, active indicator, gestures).
 */
@Composable
internal fun StudioDropdownIslandsPicker(
    token: StudioToken,
    iconSet: String = StudioIconSet.MATERIAL_3,
    isMasterGlass: Boolean = true,
    masterPillSpec: StudioPillSpec = StudioPillSpec(),
    onUpdate: (StudioToken) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var activeDropdownIsland by remember { mutableStateOf("left") } // "left", "center", "right"
    var editingInnerTool by remember { mutableStateOf<Pair<String, StudioToken>?>(null) } // islandId to token

    val (leftTokens, centerTokens, rightTokens) = remember(
        token.dropdownLeftTokenIds,
        token.dropdownCenterTokenIds,
        token.dropdownRightTokenIds,
        token.dropdownLeftTokens,
        token.dropdownCenterTokens,
        token.dropdownRightTokens,
        token.nestedTokenIds
    ) {
        token.resolveDropdownIslandTokenModels()
    }

    val currentIslandTokens = when (activeDropdownIsland) {
        "left" -> leftTokens
        "center" -> centerTokens
        else -> rightTokens
    }
    val currentIslandIds = remember(currentIslandTokens) { currentIslandTokens.map { it.canonicalId } }
    val leftIds = remember(leftTokens) { leftTokens.map { it.canonicalId } }
    val centerIds = remember(centerTokens) { centerTokens.map { it.canonicalId } }
    val rightIds = remember(rightTokens) { rightTokens.map { it.canonicalId } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioDesignTokens.Surface2)
            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header: Title + Island counts + Clear / Defaults
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    "3-ISLAND DROPDOWN SHELF",
                    style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                val totalCount = leftTokens.size + centerTokens.size + rightTokens.size
                BasicText(
                    "$totalCount Tools Total (${currentIslandTokens.size} in Active Island)",
                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (currentIslandTokens.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioDesignTokens.Surface3)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                            .clickable {
                                when (activeDropdownIsland) {
                                    "left" -> onUpdate(token.withDropdownIslands(emptyList(), centerTokens, rightTokens))
                                    "center" -> onUpdate(token.withDropdownIslands(leftTokens, emptyList(), rightTokens))
                                    else -> onUpdate(token.withDropdownIslands(leftTokens, centerTokens, emptyList()))
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Clear",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioDesignTokens.Surface4)
                        .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                        .clickable {
                            onUpdate(
                                token.withDropdownIslands(
                                    left = StudioNestedToolsCatalog.DEFAULT_DROPDOWN_LEFT_TOOLS.map { StudioToken(it, baseId = it) },
                                    center = StudioNestedToolsCatalog.DEFAULT_DROPDOWN_CENTER_TOOLS.map { StudioToken(it, baseId = it) },
                                    right = StudioNestedToolsCatalog.DEFAULT_DROPDOWN_RIGHT_TOOLS.map { StudioToken(it, baseId = it) }
                                )
                            )
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "Defaults",
                        style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // 3-Island Segmented Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(StudioDesignTokens.Surface3)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "left" to "⯇ Left (${leftTokens.size})",
                "center" to "⯀ Center (${centerTokens.size})",
                "right" to "⯈ Right (${rightTokens.size})"
            ).forEach { (islandId, islandLabel) ->
                val isSelected = activeDropdownIsland == islandId
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) StudioDesignTokens.Surface1 else Color.Transparent)
                        .border(
                            if (isSelected) 1.dp else 0.dp,
                            if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f) else Color.Transparent,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable {
                            activeDropdownIsland = islandId
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        islandLabel,
                        style = TextStyle(
                            color = if (isSelected) StudioDesignTokens.InkPrimary else StudioDesignTokens.InkMuted,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                }
            }
        }

        val islandHint = when (activeDropdownIsland) {
            "left" -> "Left Island: Docked to left edge (Screen, Orientation & Framing tools)."
            "center" -> "Center Island: Centered on screen (Playback dynamics & Audio modes)."
            else -> "Right Island: Docked to right edge (Streams, Tracks, Bookmarks & Meta)."
        }
        BasicText(
            islandHint,
            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp)
        )

        // Interactive tools list for active island:
        // 1. Selected items in this island first, in exact display order with ▲/▼ reorder buttons
        // 2. Remaining catalog items below
        val catalogMap = remember { StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS.toMap() }
        val selectedEntries = currentIslandTokens.map { toolToken ->
            toolToken to (catalogMap[toolToken.canonicalId] ?: toolToken.canonicalId.replace('_', ' ').replaceFirstChar { it.uppercase() })
        }
        val unselectedEntries = StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS.filter { (id, _) -> id !in currentIslandIds }

        fun commitIslandOrder(newThisIsland: List<StudioToken>) {
            val newLeft = if (activeDropdownIsland == "left") newThisIsland else leftTokens
            val newCenter = if (activeDropdownIsland == "center") newThisIsland else centerTokens
            val newRight = if (activeDropdownIsland == "right") newThisIsland else rightTokens
            onUpdate(token.withDropdownIslands(newLeft, newCenter, newRight))
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selectedEntries.isNotEmpty()) {
                BasicText(
                    "ACTIVE ORDER (${selectedEntries.size}) · Tap ⚙ to customize icon & gestures",
                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                selectedEntries.forEachIndexed { idx, (toolToken, toolName) ->
                    val toolId = toolToken.canonicalId
                    val toolIconRes = StudioIconVariants.resolveDrawable(toolToken, iconSet)
                    val canMoveUp = idx > 0
                    val canMoveDown = idx < selectedEntries.lastIndex
                    val hasCustomization = toolToken.hasCustomIconOverride() ||
                        toolToken.tapActionId != null ||
                        toolToken.longPressActionId != null ||
                        toolToken.sizeDp != null ||
                        toolToken.pillContainerMode != com.freedom.player.core.data.StudioPillContainerMode.INHERIT

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioDesignTokens.Surface3)
                            .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable {
                                val newThisIsland = currentIslandTokens.filterNot { it.canonicalId == toolId }
                                commitIslandOrder(newThisIsland)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                // Up / Down Reorder Buttons
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (canMoveUp) StudioDesignTokens.Surface4 else Color.Transparent)
                                            .border(0.75.dp, if (canMoveUp) StudioDesignTokens.Hairline else Color.Transparent, RoundedCornerShape(5.dp))
                                            .clickable(enabled = canMoveUp) {
                                                val mutable = currentIslandTokens.toMutableList()
                                                val item = mutable.removeAt(idx)
                                                mutable.add(idx - 1, item)
                                                commitIslandOrder(mutable)
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            "▲",
                                            style = TextStyle(
                                                color = if (canMoveUp) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSubtle,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (canMoveDown) StudioDesignTokens.Surface4 else Color.Transparent)
                                            .border(0.75.dp, if (canMoveDown) StudioDesignTokens.Hairline else Color.Transparent, RoundedCornerShape(5.dp))
                                            .clickable(enabled = canMoveDown) {
                                                val mutable = currentIslandTokens.toMutableList()
                                                val item = mutable.removeAt(idx)
                                                mutable.add(idx + 1, item)
                                                commitIslandOrder(mutable)
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            "▼",
                                            style = TextStyle(
                                                color = if (canMoveDown) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSubtle,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }

                                Image(
                                    painter = painterResource(toolIconRes),
                                    contentDescription = toolName,
                                    colorFilter = ColorFilter.tint(StudioDesignTokens.AccentPrimary),
                                    modifier = Modifier.size(16.dp)
                                )
                                BasicText(
                                    toolName,
                                    style = TextStyle(
                                        color = StudioDesignTokens.InkPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (hasCustomization) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(StudioDesignTokens.AccentAmber.copy(alpha = 0.16f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        BasicText(
                                            "Custom",
                                            style = TextStyle(
                                                color = StudioDesignTokens.AccentAmber,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StudioDesignTokens.Surface4)
                                        .border(0.75.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            editingInnerTool = activeDropdownIsland to toolToken
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        "⚙",
                                        style = TextStyle(
                                            color = StudioDesignTokens.AccentPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.18f))
                                        .border(0.75.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        "In Island",
                                        style = TextStyle(
                                            color = StudioDesignTokens.AccentPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (unselectedEntries.isNotEmpty()) {
                if (selectedEntries.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    BasicText(
                        "AVAILABLE TO ADD",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                }
                unselectedEntries.forEach { (toolId, toolName) ->
                    val inOtherIsland = when {
                        activeDropdownIsland != "left" && toolId in leftIds -> "Left"
                        activeDropdownIsland != "center" && toolId in centerIds -> "Center"
                        activeDropdownIsland != "right" && toolId in rightIds -> "Right"
                        else -> null
                    }
                    val shelfEffectiveGlass = when (token.companionPillMode) {
                        StudioPillContainerMode.FRAMELESS -> false
                        StudioPillContainerMode.CUSTOM -> true
                        else -> StudioPillSizing.isTokenPillVisible(token, isMasterGlass)
                    }
                    val existingToken = (leftTokens + centerTokens + rightTokens).firstOrNull { it.canonicalId == toolId }
                        ?: StudioToken(
                            id = toolId,
                            baseId = toolId,
                            hasPill = shelfEffectiveGlass,
                            activeIndicatorStyle = StudioActionRegistry.defaultActiveIndicatorStyle(toolId, shelfEffectiveGlass)
                        )
                    val toolIconRes = StudioIconVariants.resolveDrawable(existingToken, iconSet)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioDesignTokens.Surface1.copy(alpha = 0.5f))
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                            .clickable {
                                val newThisIsland = currentIslandTokens + existingToken
                                val newLeft = if (activeDropdownIsland == "left") newThisIsland else leftTokens.filterNot { it.canonicalId == toolId }
                                val newCenter = if (activeDropdownIsland == "center") newThisIsland else centerTokens.filterNot { it.canonicalId == toolId }
                                val newRight = if (activeDropdownIsland == "right") newThisIsland else rightTokens.filterNot { it.canonicalId == toolId }

                                onUpdate(token.withDropdownIslands(newLeft, newCenter, newRight))
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Image(
                                    painter = painterResource(toolIconRes),
                                    contentDescription = toolName,
                                    colorFilter = ColorFilter.tint(StudioDesignTokens.InkMuted),
                                    modifier = Modifier.size(16.dp)
                                )
                                BasicText(
                                    toolName,
                                    style = TextStyle(
                                        color = StudioDesignTokens.InkMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val statusText = if (inOtherIsland != null) "In $inOtherIsland" else "+ Add"
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioDesignTokens.Surface4)
                                    .border(0.75.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    statusText,
                                    style = TextStyle(
                                        color = StudioDesignTokens.InkMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val editingPair = editingInnerTool
    if (editingPair != null) {
        val (islandId, innerToken) = editingPair
        val shelfEffectiveGlass = when (token.companionPillMode) {
            StudioPillContainerMode.FRAMELESS -> false
            StudioPillContainerMode.CUSTOM -> true
            else -> StudioPillSizing.isTokenPillVisible(token, isMasterGlass)
        }
        val shelfEffectiveSpec = token.companionPillSpec
            ?: (if (token.pillContainerMode == StudioPillContainerMode.CUSTOM) token.customPillSpec else null)
            ?: masterPillSpec
        StudioActionTokenBottomSheet(
            token = innerToken,
            iconSet = iconSet,
            isMasterGlass = shelfEffectiveGlass,
            masterPillSpec = shelfEffectiveSpec,
            onUpdate = { updatedInner ->
                val cleanUpdated = updatedInner.copy(baseId = innerToken.canonicalId)
                val newLeft = if (islandId == "left") leftTokens.map { if (it.canonicalId == cleanUpdated.canonicalId) cleanUpdated else it } else leftTokens
                val newCenter = if (islandId == "center") centerTokens.map { if (it.canonicalId == cleanUpdated.canonicalId) cleanUpdated else it } else centerTokens
                val newRight = if (islandId == "right") rightTokens.map { if (it.canonicalId == cleanUpdated.canonicalId) cleanUpdated else it } else rightTokens
                onUpdate(token.withDropdownIslands(newLeft, newCenter, newRight))
                editingInnerTool = islandId to cleanUpdated
            },
            onDismiss = { editingInnerTool = null }
        )
    }
}

/**
 * Modular Dropdown Shelf Vertical Offset Slider for dropdown_chevron (-220dp to 500dp).
 */
@Composable
internal fun StudioDropdownOffsetSection(
    token: StudioToken,
    onUpdate: (StudioToken) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val geometry = rememberStudioDeviceGeometry()
    val physicalLandscapeHeight = geometry.physicalHeightDp.coerceAtLeast(320f)

    val currentPercent = token.dropdownYOffsetPercent ?: ((token.dropdownYOffsetDp / physicalLandscapeHeight) * 100f).coerceIn(-40f, 80f)
    val offsetVal = token.resolveDropdownYOffsetDp(physicalLandscapeHeight).toInt()

    fun updateOffsetDp(newDp: Float) {
        val clampedDp = newDp.coerceIn(-220f, 500f)
        val newPct = (clampedDp / physicalLandscapeHeight * 100f).coerceIn(-40f, 80f)
        onUpdate(token.copy(dropdownYOffsetDp = clampedDp, dropdownYOffsetPercent = newPct))
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioDesignTokens.Surface2)
            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val pctRounded = currentPercent.toInt()
        val offsetDisplay = when {
            pctRounded > 0 -> "+$pctRounded% (~+$offsetVal dp)"
            pctRounded < 0 -> "$pctRounded% (~$offsetVal dp)"
            else -> "0% (0 dp Default)"
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "DROPDOWN SHELF VERTICAL OFFSET",
                style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BasicText(
                    offsetDisplay,
                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                )
                if (offsetVal != 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(StudioDesignTokens.Surface3)
                            .clickable {
                                onUpdate(token.copy(dropdownYOffsetDp = 0f, dropdownYOffsetPercent = 0f))
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText(
                            "Reset",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }
        }

        // 1dp Stepper Controls: [-10] [-1] Slider [+1] [+10]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // -10 dp
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioDesignTokens.Surface3)
                    .clickable {
                        updateOffsetDp(offsetVal - 10f)
                    }
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("-10", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium))
            }
            // -1 dp
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioDesignTokens.Surface3)
                    .clickable {
                        updateOffsetDp(offsetVal - 1f)
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("-1", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold))
            }

            // Interactive slider track from -220dp to 500dp with 1dp step
            Box(modifier = Modifier.weight(1f)) {
                StudioSliderTrack(
                    value = offsetVal.toFloat().coerceIn(-220f, 500f),
                    range = -220f..500f,
                    step = 1f,
                    activeColor = StudioDesignTokens.AccentPrimary,
                    enabled = true,
                    onValueChange = { stepped ->
                        updateOffsetDp(stepped)
                    }
                )
            }

            // +1 dp
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioDesignTokens.Surface3)
                    .clickable {
                        updateOffsetDp(offsetVal + 1f)
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("+1", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold))
            }
            // +10 dp
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioDesignTokens.Surface3)
                    .clickable {
                        updateOffsetDp(offsetVal + 10f)
                    }
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("+10", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium))
            }
        }

        // Quick preset chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(-100f to "-100", -50f to "-50", 0f to "0", 24f to "+24", 48f to "+48", 100f to "+100").forEach { (presetVal, chipLabel) ->
                val isCurrent = Math.abs(offsetVal - presetVal.toInt()) < 2
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.22f) else StudioDesignTokens.Surface3)
                        .border(0.75.dp, if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                    .clickable {
                        updateOffsetDp(presetVal)
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        chipLabel,
                        style = TextStyle(
                            color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                            fontSize = 10.5.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }
        }
    }
}

