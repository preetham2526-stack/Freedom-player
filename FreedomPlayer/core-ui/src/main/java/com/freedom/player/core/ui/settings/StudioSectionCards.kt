package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.freedom.player.core.ui.components.touchTarget
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.IntOffset
import com.freedom.player.core.ui.components.SuperButtonReticleIcon
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.R


/**
 * Active Section Container Card with vertical item rows, inline controls, and [+ Add Button].
 */
@Composable
internal fun StudioActiveSectionCard(
    zoneId: String,
    tokens: List<StudioToken>,
    config: StudioLayoutConfig = StudioLayoutConfig(),
    onReorder: (Int, Int) -> Unit,
    onDelete: (Int) -> Unit,
    onUpdate: (Int, StudioToken) -> Unit,
    onUpdateConfig: (StudioLayoutConfig) -> Unit = {},
    onResetSection: () -> Unit,
    onOpenAddCatalog: () -> Unit,
    appSettings: AppSettings = AppSettings(),
    onUpdateSettings: ((AppSettings) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var draggingTokenId by remember { mutableStateOf<String?>(null) }
    var dragVisualOffset by remember { mutableStateOf(0f) }
    var measuredItemHeightPx by remember { mutableStateOf(0f) }

    val fallbackStepPx = with(density) { 56.dp.toPx() }
    val stepPx = if (measuredItemHeightPx > 0f) measuredItemHeightPx else fallbackStepPx
    val threshold = stepPx * 0.48f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(StudioDesignTokens.Surface1)
            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Space budget calculation (Landscape ~580dp safe boundary, No Horizontal Scroll)
        val activeSection = config.sections.find { it.id == zoneId }
        val sectionItemSpacing = activeSection?.itemSpacingDp ?: 8f
        val isHorizontalSection = zoneId !in listOf(StudioZoneId.LEFT_THUMB, StudioZoneId.RIGHT_THUMB)
        var usedSpaceDp = 0f
        tokens.forEachIndexed { i, t ->
            val w = when (t.type) {
                StudioTokenType.SEPARATOR -> 12f
                StudioTokenType.SPACER -> if (t.spacerMode == StudioSpacerMode.ELASTIC) 32f else t.spacerDp
                StudioTokenType.STOPPER, StudioTokenType.RIGID_STOPPER -> 4f
                StudioTokenType.FURNITURE -> if (t.id == "video_title") 140f else 64f
                else -> when (t.size) {
                    StudioTokenSize.S -> 32f
                    StudioTokenSize.M -> 40f
                    StudioTokenSize.L -> 48f
                    StudioTokenSize.XL -> 64f
                    else -> 40f
                }
            }
            usedSpaceDp += w
            if (i > 0) usedSpaceDp += sectionItemSpacing
        }
        val isSectionFull = isHorizontalSection && (usedSpaceDp >= 540f)

        val sectionTitle = config.sections.find { it.id == zoneId }?.title ?: StudioZoneId.displayName(zoneId)
        var showCardMenu by remember { mutableStateOf(false) }

        // Section Header Row: Title + Item Count, and Symbol-Only Actions: [ + ] [ ⋮ ] (1 Surface Action Rule)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BasicText(
                    sectionTitle,
                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (isSectionFull) {
                    BasicText(
                        "${tokens.size} · Full",
                        style = TextStyle(color = StudioDesignTokens.AccentAmber, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    )
                } else {
                    BasicText(
                        "${tokens.size} items",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Clear [+ Add Item] M3E pill button so users know how to add buttons/tokens
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSectionFull) StudioDesignTokens.Surface3 else StudioDesignTokens.AccentPrimary)
                        .border(1.dp, if (isSectionFull) StudioDesignTokens.Hairline else Color.Transparent, RoundedCornerShape(50))
                        .clickable(enabled = !isSectionFull) { onOpenAddCatalog() }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = if (isSectionFull) "Full" else "+ Add Item",
                        maxLines = 1,
                        style = TextStyle(
                            color = if (isSectionFull) StudioDesignTokens.InkMuted else StudioDesignTokens.OnAccentPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                // Per-Section 3-dotted Options [ ⋮ ] containing ↺ Reset
                Box {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .touchTarget()
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                            .clickable { showCardMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "⋮",
                            style = TextStyle(
                                color = StudioDesignTokens.InkSecondary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    if (showCardMenu) {
                        Popup(
                            alignment = Alignment.TopEnd,
                            offset = IntOffset(0, 40),
                            onDismissRequest = { showCardMenu = false },
                            properties = PopupProperties(focusable = true)
                        ) {
                            val currentBoundsMode = activeSection?.boundsMode ?: StudioBoundsMode.SAFE_INSETS
                            val isSafe = currentBoundsMode == StudioBoundsMode.SAFE_INSETS
                            val isEdge = currentBoundsMode == StudioBoundsMode.EDGE_TO_EDGE

                            Column(
                                modifier = Modifier
                                    .width(230.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                                    .padding(vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    BasicText(
                                        "Bounds Mode",
                                        style = TextStyle(
                                            color = StudioDesignTokens.InkMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }

                                StudioMenuItem(
                                    label = if (isSafe) "● Safe Insets (Cutout/Nav)" else "○ Safe Insets (Cutout/Nav)",
                                    labelColor = if (isSafe) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                    isBold = isSafe,
                                    onClick = {
                                        showCardMenu = false
                                        onUpdateConfig(config.withSectionBoundsMode(zoneId, StudioBoundsMode.SAFE_INSETS))
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                )

                                StudioMenuItem(
                                    label = if (isEdge) "● Edge-to-Edge (Full Canvas)" else "○ Edge-to-Edge (Full Canvas)",
                                    labelColor = if (isEdge) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                    isBold = isEdge,
                                    onClick = {
                                        showCardMenu = false
                                        onUpdateConfig(config.withSectionBoundsMode(zoneId, StudioBoundsMode.EDGE_TO_EDGE))
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(StudioDesignTokens.Hairline)
                                )

                                StudioMenuItem(
                                    label = "↺ Reset Section",
                                    labelColor = StudioDesignTokens.AccentAmber,
                                    onClick = {
                                        showCardMenu = false
                                        onResetSection()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Per-Section Icon Distance Presets [ 4dp | 8dp | 12dp | 16dp ]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(StudioDesignTokens.Surface2)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BasicText(
                "Icon Spacing",
                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val presets = listOf(4f to "4dp", 8f to "8dp", 12f to "12dp", 16f to "16dp")
                presets.forEach { (dpVal, label) ->
                    val isSelected = sectionItemSpacing == dpVal
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) StudioDesignTokens.AccentPrimary else Color.Transparent)
                            .border(
                                1.dp,
                                if (isSelected) Color.Transparent else StudioDesignTokens.Hairline,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable {
                                onUpdateConfig(config.withSectionItemSpacing(zoneId, dpVal))
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            label,
                            style = TextStyle(
                                color = if (isSelected) Color.Black else StudioDesignTokens.InkSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                    }
                }
            }
        }

        var configTargetTokenIndex by remember { mutableStateOf<Int?>(null) }

        if (tokens.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    "No items in this section yet. Tap '+ Add' above to insert controls.",
                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
                )
            }
        } else {
            // Bounded scrollable token container to keep 16:9 preview anchored in view (Specification 2)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState(), enabled = draggingTokenId == null),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tokens.forEachIndexed { idx, token ->
                    key(token.id) {
                        val isDragging = draggingTokenId == token.id
                        StudioItemRowCard(
                            token = token,
                            iconSet = config.iconSet,
                            isMasterGlass = config.headerButtonStyle == "glass",
                            isDragging = isDragging,
                            dragVisualOffset = if (isDragging) dragVisualOffset else 0f,
                            canNudgeUp = idx > 0,
                            canNudgeDown = idx < tokens.size - 1,
                            onNudgeUp = {
                                if (idx > 0) {
                                    onReorder(idx, idx - 1)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onNudgeDown = {
                                if (idx < tokens.size - 1) {
                                    onReorder(idx, idx + 1)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragStart = {
                                draggingTokenId = token.id
                                dragVisualOffset = 0f
                            },
                            onDragEnd = {
                                draggingTokenId = null
                                dragVisualOffset = 0f
                            },
                            onDrag = { delta ->
                                dragVisualOffset += delta
                                val currentIdx = tokens.indexOfFirst { it.id == token.id }
                                if (currentIdx != -1) {
                                    if (dragVisualOffset > threshold && currentIdx < tokens.size - 1) {
                                        onReorder(currentIdx, currentIdx + 1)
                                        dragVisualOffset -= stepPx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else if (dragVisualOffset < -threshold && currentIdx > 0) {
                                        onReorder(currentIdx, currentIdx - 1)
                                        dragVisualOffset += stepPx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            },
                            onMeasuredHeight = { heightWithSpacing ->
                                if (measuredItemHeightPx == 0f || Math.abs(measuredItemHeightPx - heightWithSpacing) > 4f) {
                                    measuredItemHeightPx = heightWithSpacing
                                }
                            },
                            onDelete = { onDelete(idx) },
                            onOpenOptions = { configTargetTokenIndex = idx },
                            onUpdate = { updated -> onUpdate(idx, updated) }
                        )
                    }
                }
            }

            if (configTargetTokenIndex != null && configTargetTokenIndex!! in tokens.indices) {
                val targetIdx = configTargetTokenIndex!!
                val targetToken = tokens[targetIdx]
                if (targetToken.type == StudioTokenType.STOPPER || targetToken.type == StudioTokenType.RIGID_STOPPER) {
                    StudioStopperBottomSheet(
                        section = activeSection,
                        tokens = tokens,
                        token = targetToken,
                        config = config,
                        onUpdate = { updated -> onUpdate(targetIdx, updated) },
                        onDismiss = { configTargetTokenIndex = null }
                    )
                } else if (targetToken.type == StudioTokenType.SPACER) {
                    val sec = config.sections.find { it.id == zoneId }
                    val autoAnchor = calculateAutoAnchorDp(tokens, targetIdx, 800f)
                    StudioSpacerBottomSheet(
                        token = targetToken,
                        section = sec,
                        tokens = tokens,
                        config = config,
                        autoAnchorDp = autoAnchor,
                        onUpdate = { updated -> onUpdate(targetIdx, updated) },
                        onDismiss = { configTargetTokenIndex = null }
                    )
                } else if (targetToken.type == StudioTokenType.SEPARATOR) {
                    StudioSeparatorBottomSheet(
                        token = targetToken,
                        onUpdate = { updated -> onUpdate(targetIdx, updated) },
                        onDismiss = { configTargetTokenIndex = null }
                    )
                } else if (targetToken.canonicalId == "island_container") {
                    StudioIslandBottomSheet(
                        token = targetToken,
                        config = config,
                        iconSet = config.iconSet,
                        onUpdate = { updated -> onUpdate(targetIdx, updated) },
                        onDismiss = { configTargetTokenIndex = null }
                    )
                } else if (targetToken.canonicalId in setOf(
                    "subtitles", "mute", "speed", "cast", "lock", "hw_decoder", "aspect_ratio",
                    "loop", "audio_track", "quality", "bookmark", "background_play", "pip", "equalizer",
                    "screenshot", "chapters", "chapter_pill", "rotate", "video_rotation_flip",
                    "overflow_menu", "back", "media_info", "share", "dropdown_chevron",
                    "quick_actions", "floating_pin", "super_button", "interface_layout",
                    "play_pause", "prev", "next", "seek_back_10", "seek_fwd_10", "shuffle"
                )) {
                    StudioActionTokenBottomSheet(
                        token = targetToken,
                        tokens = tokens,
                        tokenIndex = targetIdx,
                        iconSet = config.iconSet,
                        isMasterGlass = config.headerButtonStyle == "glass",
                        masterPillSpec = config.resolveMasterPillSpec(),
                        onUpdate = { updated -> onUpdate(targetIdx, updated) },
                        onDismiss = { configTargetTokenIndex = null }
                    )
                } else if (targetToken.canonicalId == "custom_slider") {
                    StudioSliderBottomSheet(
                        token = targetToken,
                        iconSet = config.iconSet,
                        onUpdate = { updated -> onUpdate(targetIdx, updated) },
                        onDismiss = { configTargetTokenIndex = null }
                    )
                } else if (targetToken.canonicalId == "custom_stepper") {
                    StudioStepperBottomSheet(
                        token = targetToken,
                        onUpdate = { updated -> onUpdate(targetIdx, updated) },
                        onDismiss = { configTargetTokenIndex = null }
                    )
                } else if (targetToken.canonicalId == "seek_bar") {
                    StudioSeekbarBottomSheet(
                        token = targetToken,
                        config = config,
                        appSettings = appSettings,
                        onUpdateConfig = onUpdateConfig,
                        onUpdateSettings = onUpdateSettings,
                        onUpdate = { updated -> onUpdate(targetIdx, updated) },
                        onDismiss = { configTargetTokenIndex = null }
                    )
                } else if (targetToken.canonicalId in setOf("video_title", "time_elapsed", "time_duration", "time_combined")) {
                    StudioTextTokenBottomSheet(
                        token = targetToken,
                        zoneId = zoneId,
                        onUpdate = { updated -> onUpdate(targetIdx, updated) },
                        onDismiss = { configTargetTokenIndex = null }
                    )
                } else {
                    StudioTokenOptionsModal(
                        token = targetToken,
                        zoneId = zoneId,
                        config = config,
                        onUpdate = { updated -> onUpdate(targetIdx, updated) },
                        onUpdateConfig = onUpdateConfig,
                        appSettings = appSettings,
                        onUpdateSettings = onUpdateSettings,
                        onReset = {
                            if (targetToken.id == "seek_bar") {
                                onUpdateConfig(
                                    config.copy(
                                        progressBarStyle = "youtube",
                                        progressBarThickness = "medium",
                                        progressBarColorHex = "default",
                                        progressBarPinStyle = "auto",
                                        progressBarPinSize = "auto",
                                        progressBarPinExcitedSize = "auto",
                                        progressBarPinColorHex = "auto"
                                    )
                                )
                                onUpdateSettings?.invoke(
                                    appSettings.copy(
                                        progressBarStyle = "youtube",
                                        progressBarThickness = "medium",
                                        progressBarColor = "default",
                                        progressBarPinStyle = "auto",
                                        progressBarPinSize = "auto",
                                        progressBarPinExcitedSize = "auto",
                                        progressBarPinColor = "auto"
                                    )
                                )
                            }
                            val defaultToken = when (targetToken.type) {
                                StudioTokenType.SPACER -> targetToken.copy(spacerDp = 16f, spacerMode = StudioSpacerMode.FIXED)
                                StudioTokenType.RIGID_STOPPER, StudioTokenType.STOPPER -> targetToken.copy(barrierMode = StudioBarrierMode.PERCENT, barrierValue = 50f)
                                else -> targetToken.copy(size = StudioTokenSize.M, alignment = StudioAlignment.LEFT, hasPill = true, dropdownYOffsetDp = 0f)
                            }
                            onUpdate(targetIdx, defaultToken)
                        },
                        onDismiss = { configTargetTokenIndex = null }
                    )
                }
            }
        }
    }
}


/**
 * Individual token card matching DESIGN.md:
 * [ Grip (::) | Nudge (▲▼) | Mini Icon | Name | (S)(M)(L)(XL) or Spacer [◀ gauge ▶] | ✕ Delete (shielded if overflow) ]
 */
@Composable
internal fun StudioItemRowCard(
    token: StudioToken,
    iconSet: String = StudioIconSet.FREEDOM,
    isMasterGlass: Boolean = true,
    isDragging: Boolean,
    dragVisualOffset: Float,
    canNudgeUp: Boolean,
    canNudgeDown: Boolean,
    onNudgeUp: () -> Unit,
    onNudgeDown: () -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDrag: (Float) -> Unit,
    onMeasuredHeight: (Float) -> Unit,
    onDelete: () -> Unit,
    onOpenOptions: () -> Unit,
    onUpdate: (StudioToken) -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isIndestructible = false

    // Safe updated-state hooks preventing stale closure cancellation
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDrag by rememberUpdatedState(onDrag)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 100f else 1f)
            .graphicsLayer {
                translationY = dragVisualOffset
                scaleX = if (isDragging) 1.03f else 1f
                scaleY = if (isDragging) 1.03f else 1f
                shadowElevation = if (isDragging) 16f else 0f
            }
            .clip(RoundedCornerShape(12.dp))
            .background(if (isDragging) StudioDesignTokens.Surface3.copy(alpha = 0.95f) else StudioDesignTokens.Surface2)
            .border(
                if (isDragging) 1.5.dp else 1.dp,
                if (isDragging) Color.White.copy(alpha = 0.35f) else StudioDesignTokens.Hairline,
                RoundedCornerShape(12.dp)
            )
            .onGloballyPositioned { coordinates ->
                val spacingPx = with(density) { 8.dp.toPx() }
                val totalH = coordinates.size.height.toFloat() + spacingPx
                if (totalH > 0f) {
                    onMeasuredHeight(totalH)
                }
            }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Libadwaita Grip Handle (≡) + Card Movement Buttons + Icon Preview + Label
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Libadwaita 3-bar horizontal drag grip (≡) with gesture isolation (Locked when token.isLocked)
            val dragModifier = if (!token.isLocked) {
                Modifier.pointerInput(token.id) {
                    detectVerticalDragGestures(
                        onDragStart = { currentOnDragStart() },
                        onDragEnd = { currentOnDragEnd() },
                        onDragCancel = { currentOnDragEnd() },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            currentOnDrag(dragAmount)
                        }
                    )
                }
            } else Modifier

            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (token.isLocked) StudioDesignTokens.AccentAmber.copy(alpha = 0.14f) else if (isDragging) StudioDesignTokens.Surface4 else StudioDesignTokens.Surface3)
                    .border(
                        1.dp,
                        if (token.isLocked) StudioDesignTokens.AccentAmber.copy(alpha = 0.50f) else if (isDragging) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                        RoundedCornerShape(8.dp)
                    )
                    .then(dragModifier),
                contentAlignment = Alignment.Center
            ) {
                if (token.isLocked) {
                    BasicText("🔒", style = TextStyle(fontSize = 13.sp))
                } else {
                    // 3 horizontal bars (≡)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val barColor = if (isDragging) StudioDesignTokens.AccentPrimary else Color.White.copy(alpha = 0.45f)
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(barColor)
                            )
                        }
                    }
                }
            }


            // Always visible card movement buttons: Up (▲) / Down (▼) with comfortable hitboxes
            val effectiveCanNudgeUp = canNudgeUp && !token.isLocked
            val effectiveCanNudgeDown = canNudgeDown && !token.isLocked
            Column(
                modifier = Modifier.height(44.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 24.dp, height = 20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (effectiveCanNudgeUp) StudioDesignTokens.Surface3 else Color.Transparent)
                        .border(0.75.dp, if (effectiveCanNudgeUp) StudioDesignTokens.Hairline else Color.Transparent, RoundedCornerShape(4.dp))
                        .clickable(enabled = effectiveCanNudgeUp) {
                            onNudgeUp()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "▲",
                        style = TextStyle(
                            color = if (effectiveCanNudgeUp) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSubtle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 24.dp, height = 20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (effectiveCanNudgeDown) StudioDesignTokens.Surface3 else Color.Transparent)
                        .border(0.75.dp, if (effectiveCanNudgeDown) StudioDesignTokens.Hairline else Color.Transparent, RoundedCornerShape(4.dp))
                        .clickable(enabled = effectiveCanNudgeDown) {
                            onNudgeDown()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "▼",
                        style = TextStyle(
                            color = if (effectiveCanNudgeDown) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSubtle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // Morphing icon preview matching user-selected size and pill styling
            if (token.type == StudioTokenType.STOPPER || token.type == StudioTokenType.RIGID_STOPPER) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioDesignTokens.AccentDanger.copy(alpha = 0.18f))
                        .border(1.dp, StudioDesignTokens.AccentDanger.copy(alpha = 0.40f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(14.dp)
                            .background(StudioDesignTokens.AccentDanger, RoundedCornerShape(1.dp))
                    )
                }
            } else if (token.type == StudioTokenType.SPACER) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.18f))
                        .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "◀━▶",
                        style = TextStyle(
                            color = StudioDesignTokens.AccentPrimary,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            } else if (token.type != StudioTokenType.SEPARATOR && token.canonicalId != "video_title") {
                val effectiveDp = token.effectiveIconSizeDp(false)
                val opticalScale = StudioIconVariants.getOpticalMassScale(token)
                val rowHasPill = com.freedom.player.core.ui.components.StudioPillSizing.isTokenPillVisible(token, isMasterGlass)
                val cardBoxSize = (effectiveDp + (if (rowHasPill) 8f else 4f)).coerceIn(22f, 40f).dp
                val cardIconSize = (effectiveDp * 0.65f * opticalScale).coerceIn(12f, 24f).dp
                val cardTextSp = (effectiveDp * 0.45f).coerceIn(8.5f, 15f).sp
                val pillModifier = if (rowHasPill) {
                    Modifier
                        .background(StudioDesignTokens.Surface3)
                        .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                } else Modifier

                Box(
                    modifier = Modifier
                        .size(cardBoxSize)
                        .clip(CircleShape)
                        .then(pillModifier),
                    contentAlignment = Alignment.Center
                ) {
                    val hasCustomIcon = !token.iconVariant.isNullOrBlank() && token.iconVariant != "default"
                    val activeDrawable = if (token.canonicalId == "play_pause") {
                        val (playRes, _) = StudioIconVariants.resolvePlayPauseDrawables(token, iconSet)
                        playRes
                    } else if (token.canonicalId in setOf("hw_decoder", "speed") && !hasCustomIcon) {
                        null
                    } else if (token.canonicalId in setOf("time_elapsed", "time_duration", "time_combined")) {
                        null
                    } else {
                        StudioIconVariants.resolveDrawable(token, iconSet)
                    }
                    val fallbackText = when (token.canonicalId) {
                        "seek_back_10" -> "-10"
                        "seek_fwd_10" -> "+10"
                        "overflow_menu" -> "⋮"
                        "cast" -> "📡"
                        "bookmark" -> "🔖"
                        "hw_decoder" -> "HW"
                        "speed" -> "1x"
                        "chapters", "chapter_pill" -> "≡"
                        "dropdown_chevron" -> "⌄"
                        "island_container" -> "⬭"
                        "time_elapsed", "time_duration", "time_combined" -> "0:00"
                        else -> token.label.take(2).uppercase()
                    }
                    if (token.canonicalId == "super_button") {
                        val isHandDrawn = token.iconVariant == "reticle" || token.iconVariant == "canvas"
                        if (isHandDrawn) {
                            val stroke = when (token.iconWeight?.lowercase()) {
                                "thin" -> 1.4f
                                "light" -> 1.8f
                                "bold" -> 3.2f
                                "fill" -> 3.8f
                                else -> 2.4f
                            }
                            SuperButtonReticleIcon(color = StudioDesignTokens.InkPrimary, thickness = stroke, iconSize = cardIconSize)
                        } else {
                            val res = StudioIconVariants.resolveDrawable(token, iconSet)
                            androidx.compose.foundation.Image(
                                painter = painterResource(res),
                                contentDescription = "Super Button",
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(StudioDesignTokens.InkPrimary),
                                modifier = Modifier.size(cardIconSize)
                            )
                        }
                    } else if (token.canonicalId == "quick_actions") {
                        val leadToken = token.resolveQuickLeadToken()
                        val leadRes = StudioIconVariants.resolveDrawable(leadToken, iconSet)
                        val chevronRes = StudioIconVariants.resolveDrawable(
                            token.resolveCompanionArrowToken(),
                            iconSet,
                            R.drawable.ic_m3_dropdown_chevron
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            androidx.compose.foundation.Image(
                                painter = painterResource(leadRes),
                                contentDescription = null,
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(StudioDesignTokens.InkPrimary),
                                modifier = Modifier.size((cardIconSize.value * 0.72f).dp)
                            )
                            androidx.compose.foundation.Image(
                                painter = painterResource(chevronRes),
                                contentDescription = null,
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(StudioDesignTokens.InkPrimary.copy(alpha = 0.85f)),
                                modifier = Modifier
                                    .size((cardIconSize.value * 0.60f).dp)
                                    .rotate(-90f)
                            )
                        }
                    } else if (activeDrawable != null) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(activeDrawable),
                            contentDescription = null,
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(StudioDesignTokens.InkPrimary),
                            modifier = Modifier.size(cardIconSize)
                        )
                    } else {
                        BasicText(
                            fallbackText,
                            style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = cardTextSp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            // Name / Label
            Column(modifier = Modifier.widthIn(min = 80.dp, max = 135.dp)) {
                BasicText(
                    when (token.canonicalId) {
                        "video_title" -> "Video Title"
                        "overflow_menu" -> "3 dotted menu"
                        "bookmark" -> "Bookmark"
                        "hw_decoder" -> "HW button"
                        "subtitles" -> "Subtitles"
                        "quality" -> "Quality"
                        "audio_track" -> "Audio Track"
                        "super_button" -> "Super Button"
                        "play_pause" -> "Play/Pause"
                        "prev" -> "Previous"
                        "next" -> "Next"
                        "seek_back_10" -> "Seek -10s"
                        "seek_fwd_10" -> "Seek +10s"
                        "cast" -> "Cast"
                        "back" -> "Back"
                        "lock" -> "Lock"
                        "rotate" -> "Rotate"
                        "loop" -> "Loop"
                        "speed" -> "Speed"
                        "mute" -> "Mute"
                        "pip" -> "PiP"
                        "aspect_ratio" -> "Aspect"
                        "screenshot" -> "Screenshot"
                        "equalizer" -> "Equalizer"
                        "background_play" -> "Background"
                        "chapters" -> "Chapters"
                        "chapter_pill" -> "Chapter Pill"
                        "island_container" -> "Island Capsule"
                        "shuffle" -> "Shuffle"
                        "video_rotation_flip" -> "Rotate & Flip"
                        "interface_layout" -> "Layout"
                        "media_info" -> "Media Info"
                        "share" -> "Share"
                        "seek_bar" -> "Seek Bar"
                        "custom_slider" -> "${StudioSliderFunction.displayName(token.sliderFunction)} Slider"
                        "custom_stepper" -> {
                            val suffix = when (token.stepperButtonMode) {
                                "minus_only" -> " (−)"
                                "plus_only" -> " (+)"
                                else -> ""
                            }
                            "${StudioStepperFunction.displayName(token.stepperFunction)}$suffix"
                        }
                        "time_elapsed" -> "Elapsed Time"
                        "time_duration" -> "Duration"
                        "time_combined" -> "Timestamp (00:00 / 00:00)"
                        else -> if (token.type == StudioTokenType.STOPPER || token.type == StudioTokenType.RIGID_STOPPER) "Stopper (Wall)" else if (token.type == StudioTokenType.SEPARATOR) "Hairline Separator" else token.label.ifBlank { token.canonicalId }
                    },
                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Center: Compact Status Badge (Tapping opens options dialog)
        Box(
            modifier = Modifier.padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                token.type == StudioTokenType.SPACER -> {
                    val label = if (token.spacerMode == StudioSpacerMode.ELASTIC) "Elastic" else "${token.spacerDp.toInt()} dp"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioDesignTokens.Surface3)
                            .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.50f), RoundedCornerShape(6.dp))
                            .clickable { onOpenOptions() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(label, style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                    }
                }
                token.type == StudioTokenType.STOPPER || token.type == StudioTokenType.RIGID_STOPPER -> {
                    val currentX = (token.stopperOffsetDp ?: token.barrierValue).toInt()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(StudioDesignTokens.AccentDanger.copy(alpha = 0.16f))
                                .border(1.dp, StudioDesignTokens.AccentDanger.copy(alpha = 0.50f), RoundedCornerShape(6.dp))
                                .clickable { onOpenOptions() }
                                .padding(horizontal = 7.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("X: ${currentX}dp", style = TextStyle(color = StudioDesignTokens.AccentDanger, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        }

                        // Interactive Lock / Unlock toggle
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .touchTarget()
                                .clip(CircleShape)
                                .background(if (token.isLocked) StudioDesignTokens.AccentAmber.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                .border(1.dp, if (token.isLocked) StudioDesignTokens.AccentAmber else StudioDesignTokens.Hairline, CircleShape)
                                .clickable {
                                    onUpdate(token.copy(isLocked = !token.isLocked))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                if (token.isLocked) "🔒" else "🔓",
                                style = TextStyle(fontSize = 11.sp, color = if (token.isLocked) StudioDesignTokens.AccentAmber else StudioDesignTokens.InkMuted)
                            )
                        }
                    }
                }
                token.canonicalId == "video_title" -> {
                    val label = token.alignment.ifBlank { StudioAlignment.LEFT }.replaceFirstChar { it.uppercase() }
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioDesignTokens.Surface3)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                            .clickable { onOpenOptions() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(label, style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                    }
                }
                token.type == StudioTokenType.SEPARATOR -> {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioDesignTokens.Surface3)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                            .clickable { onOpenOptions() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("H: ${token.separatorHeightDp.toInt()}dp", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                    }
                }
                else -> {
                    // Regular Action: Size Pill [ M ], [ 28 ], or [ HR ] - Tapping cycles directly S (18) -> M (22) -> L (28) -> XL (36) -> Hero (54)
                    val currentDp = token.effectiveIconSizeDp(false)
                    val sizeLabel = when {
                        token.sizeDp != null && token.sizeDp!! >= 50f -> "HR"
                        token.sizeDp != null -> "${token.sizeDp?.toInt()}"
                        token.size == StudioTokenSize.XL -> "XL"
                        token.size == StudioTokenSize.L -> "L"
                        token.size == StudioTokenSize.S -> "S"
                        else -> "M"
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .touchTarget()
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface3)
                            .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.50f), CircleShape)
                            .clickable {
                                val (nextTier, nextDp) = when {
                                    currentDp < 20f -> Pair(StudioTokenSize.M, 22f)
                                    currentDp < 25f -> Pair(StudioTokenSize.L, 28f)
                                    currentDp < 32f -> Pair(StudioTokenSize.XL, 36f)
                                    currentDp < 45f -> Pair(StudioTokenSize.XL, 54f) // Hero milestone
                                    else -> Pair(StudioTokenSize.S, 18f)
                                }
                                val isHeroMilestone = nextDp >= 50f
                                onUpdate(token.copy(
                                    size = nextTier,
                                    sizeDp = if (isHeroMilestone) 54f else (if (token.sizeDp != null) nextDp else null)
                                ))
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(sizeLabel, style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = if (sizeLabel.length > 2) 9.5.sp else 11.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Right: 3-dotted Options button [ ⋮ ] + Delete [ ✕ ] (or Protected [ ⊘ ])
        Row(
            modifier = Modifier.padding(start = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 3-dotted menu button [ ⋮ ] opening Options dialogue
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .touchTarget()
                    .clip(CircleShape)
                    .background(StudioDesignTokens.Surface3)
                    .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                    .clickable { onOpenOptions() },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    "⋮",
                    style = TextStyle(
                        color = StudioDesignTokens.InkSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            // Close / Delete ✕ or Protected ⊘ on the right end
            if (isIndestructible) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(StudioDesignTokens.Surface3.copy(alpha = 0.35f))
                        .border(1.dp, StudioDesignTokens.Hairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("⊘", style = TextStyle(color = StudioDesignTokens.InkSubtle, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .touchTarget()
                        .clip(CircleShape)
                        .background(StudioDesignTokens.AccentDanger.copy(alpha = 0.16f))
                        .border(1.dp, StudioDesignTokens.AccentDanger.copy(alpha = 0.50f), CircleShape)
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("✕", style = TextStyle(color = StudioDesignTokens.AccentDanger, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}


/**
 * Interactive touch and drag slider track with live luminous thumb.
 */
@Composable
internal fun StudioSliderTrack(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float = 2f,
    activeColor: Color = StudioDesignTokens.AccentPrimary,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(range, step) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width).coerceIn(0f, 1f)
                                val rawVal = range.start + frac * (range.endInclusive - range.start)
                                val stepped = Math.round(rawVal / step) * step
                                onValueChange(stepped.coerceIn(range.start, range.endInclusive))
                            }
                        }
                        .pointerInput(range, step) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                                val rawVal = range.start + frac * (range.endInclusive - range.start)
                                val stepped = Math.round(rawVal / step) * step
                                onValueChange(stepped.coerceIn(range.start, range.endInclusive))
                            }
                        }
                } else Modifier
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        val totalSpan = (range.endInclusive - range.start).coerceAtLeast(1f)
        val frac = ((value - range.start) / totalSpan).coerceIn(0f, 1f)
        val effectiveColor = if (enabled) activeColor else StudioDesignTokens.InkMuted

        // Inactive background track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(StudioDesignTokens.Surface3)
        )
        // Active filled progress
        Box(
            modifier = Modifier
                .fillMaxWidth(frac.coerceAtLeast(0.01f))
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(effectiveColor)
        )
        // Luminous draggable thumb
        val thumbOffset = ((maxWidth - 16.dp) * frac).coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(16.dp)
                .clip(CircleShape)
                .background(effectiveColor)
                .border(2.dp, StudioDesignTokens.Surface1, CircleShape)
        )
    }
}

