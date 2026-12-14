package com.freedom.player.core.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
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
import androidx.compose.ui.draw.alpha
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
import com.freedom.player.core.data.StudioActionRegistry
import com.freedom.player.core.data.StudioActionOption
import com.freedom.player.core.data.StudioTextOverflow
import com.freedom.player.core.data.StudioActiveColorMode
import com.freedom.player.core.data.StudioActiveIndicator
import com.freedom.player.core.data.StudioInactiveIconVariant
import com.freedom.player.core.data.StudioNestedToolsCatalog
import com.freedom.player.core.data.StudioIconSet
import com.freedom.player.core.data.StudioPillGlowOverride
import com.freedom.player.core.data.StudioPillSpec
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.data.StudioTokenSize
import com.freedom.player.core.data.resolveMaxTextWidthDp
import com.freedom.player.core.data.StudioPillContainerMode
import com.freedom.player.core.ui.components.CustomPillDesignerDialog
import com.freedom.player.core.ui.components.CustomIconDesignerDialog
import com.freedom.player.core.ui.components.FreedomPill
import com.freedom.player.core.ui.components.PillRecipe
import com.freedom.player.core.ui.components.PillSpec
import com.freedom.player.core.ui.components.LocalPlayerTextShadow
import com.freedom.player.core.ui.components.StudioActiveOverlayIndicators
import com.freedom.player.core.ui.components.StudioActiveStateResolver
import com.freedom.player.core.ui.components.StudioPillSizing
import com.freedom.player.core.ui.components.toUiPillSpec
import com.freedom.player.core.ui.components.toDataPillSpec
import com.freedom.player.core.ui.components.SuperButtonReticleIcon
import com.freedom.player.core.ui.LocalFreedomColors

/**
 * Ergonomic Anchored Bottom Sheet for Action & Tool tokens in Layout Studio.
 *
 * Architecture:
 * - Anchored bottom sheet: keeps live upper 16:9 video preview canvas completely unobstructed.
 * - Live update dispatch: every change reflects immediately on the live preview canvas.
 * - Tab 1: Appearance (Size slider & compound presets, Pill ON/OFF, Active Indicator dropdown, live simulation toggle).
 * - Tab 2: Gestures (Custom Single Tap and Long Press routing from Action Registry).
 * - Overflow menu [ ⋮ ]: Reset to token defaults.
 * - Revertable [ ✕ Cancel ] and [ ✓ Save ] guarantees.
 */
@Composable
internal fun StudioActionTokenBottomSheet(
    token: StudioToken,
    tokens: List<StudioToken> = emptyList(),
    tokenIndex: Int = -1,
    iconSet: String = StudioIconSet.MATERIAL_3,
    isMasterGlass: Boolean = true,
    masterPillSpec: StudioPillSpec = StudioPillSpec(),
    onUpdate: (StudioToken) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)
    val colors = LocalFreedomColors.current
    val geometry = rememberStudioDeviceGeometry()
    val physicalLandscapeWidth = geometry.physicalWidthDp.coerceAtLeast(320f)
    val initialToken = remember {
        if (!StudioActionRegistry.supportsMorphFill(token.canonicalId) && token.activeIndicatorStyle == StudioActiveIndicator.MORPH_FILL) {
            token.copy(
                activeIndicatorStyle = StudioActiveIndicator.ACCENT_TINT,
                activeIndicatorColor = "amber"
            )
        } else {
            token
        }
    }
    var currentToken by remember { mutableStateOf(initialToken) }

    var activeTab by remember { mutableStateOf("appearance") } // "appearance" vs "gestures"
    var showLeadToolDropdown by remember { mutableStateOf(false) }

    val isStateful = remember(token.canonicalId) {
        StudioActionRegistry.isStatefulAction(token.canonicalId)
    }

    val tapOptions = remember(token.canonicalId) {
        StudioActionRegistry.getTapActions(token.canonicalId)
    }

    val longPressOptions = remember(token.canonicalId) {
        StudioActionRegistry.getLongPressActions(token.canonicalId)
    }

    fun applyTokenChange(updated: StudioToken) {
        currentToken = updated
        onUpdate(updated)
    }

    val displayName = remember(token.canonicalId, token.label) {
        when (token.canonicalId) {
            "subtitles" -> "Subtitles"
            "quality" -> "Video Quality"
            "mute" -> "Mute / Volume"
            "speed" -> "Playback Speed"
            "lock" -> "Screen Lock"
            "loop" -> "Repeat / Loop"
            "audio_track" -> "Audio Track"
            "aspect_ratio" -> "Aspect Ratio"
            "hw_decoder" -> "HW Decoder"
            "cast" -> "Cast Screen"
            "background_play" -> "Background Play"
            "equalizer" -> "Audio Equalizer"
            "pip" -> "Picture-in-Picture"
            "bookmark" -> "Bookmark"
            "chapters" -> "Chapters"
            "screenshot" -> "Screenshot"
            "rotate" -> "Screen Orientation"
            "video_rotation_flip" -> "Video Rotation & Flip"
            "overflow_menu" -> "More Options Menu"
            "back" -> "Back Navigation"
            "media_info" -> "Media Information"
            "share" -> "Share Video"
            "dropdown_chevron" -> "Dropdown Chevron"
            "quick_actions" -> "Quick Actions Bubble"
            "play_pause" -> "Play / Pause"
            "prev" -> "Previous Video"
            "next" -> "Next Video"
            "seek_back_10" -> "Seek Backward 10s"
            "seek_fwd_10" -> "Seek Forward 10s"
            "shuffle" -> "Shuffle Playlist"
            "super_button" -> "Super Button (Aspect / Speed)"
            "floating_pin" -> "Floating Pin"
            "interface_layout" -> "Controls Layout & Interface"
            else -> token.label.ifBlank { token.canonicalId.replace('_', ' ').replaceFirstChar { it.uppercase() } }
        }
    }

    var showCustomPillDesigner by remember { mutableStateOf(false) }
    var showCustomIconDesigner by remember { mutableStateOf(false) }
    var targetScope by remember(currentToken.id) { mutableStateOf("primary") } // "primary" vs "companion"

    Dialog(
        onDismissRequest = {
            onUpdate(initialToken.copy(isSimulatingActive = false))
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioDesignTokens.ScrimModalDim)
                .clickable {
                    onUpdate(initialToken.copy(isSimulatingActive = false))
                    onDismiss()
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(StudioDesignTokens.Surface2)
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

                // 2. Header Row: 34dp Badge + Title + Circular [ ↺ ] & [ ✕ ] Actions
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
                        // Circular badge in theme accent tint
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.18f))
                                .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (currentToken.canonicalId == "quality") {
                                BasicText(
                                    text = if (currentToken.qualityDisplayMode == "tier") "FHD" else "1080",
                                    style = TextStyle(
                                        color = StudioDesignTokens.AccentPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    maxLines = 1
                                )
                            } else if (currentToken.canonicalId == "super_button" && (currentToken.iconVariant == "reticle" || currentToken.iconVariant == "canvas")) {
                                val stroke = when (currentToken.iconWeight?.lowercase()) {
                                    "thin" -> 1.4f
                                    "light" -> 1.8f
                                    "bold" -> 3.2f
                                    "fill" -> 3.8f
                                    else -> 2.4f
                                }
                                SuperButtonReticleIcon(
                                    color = StudioDesignTokens.AccentPrimary,
                                    thickness = stroke,
                                    iconSize = 16.dp
                                )
                            } else {
                                val headerBadgeRes = if (currentToken.canonicalId == "play_pause") {
                                    val (playRes, _) = StudioIconVariants.resolvePlayPauseDrawables(currentToken, iconSet)
                                    playRes
                                } else {
                                    StudioIconVariants.resolveDrawable(currentToken, iconSet)
                                }
                                Image(
                                    painter = painterResource(headerBadgeRes),
                                    contentDescription = displayName,
                                    colorFilter = ColorFilter.tint(StudioDesignTokens.AccentPrimary),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(
                                "$displayName Action",
                                style = TextStyle(
                                    color = StudioDesignTokens.InkPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            BasicText(
                                "Configure layout, styling & gestures",
                                style = TextStyle(
                                    color = StudioDesignTokens.InkMuted,
                                    fontSize = 11.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Reset to Token Defaults Button [ ↺ ]
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .clickable {
                                    val resetToken = currentToken.copy(
                                        size = StudioTokenSize.M,
                                        sizeDp = 22f,
                                        maxTextWidthDp = null,
                                        maxTextWidthPercent = null,
                                        textOverflowStyle = StudioTextOverflow.ELLIPSIS,
                                        hasPill = true,
                                        pillContainerMode = StudioPillContainerMode.INHERIT,
                                        customPillSpec = null,
                                        pillGlowOverride = StudioPillGlowOverride.INHERIT,
                                        pillActiveColorMode = null,
                                        pillActiveColorHex = null,
                                        activeIndicatorStyle = StudioActionRegistry.defaultActiveIndicatorStyle(currentToken.canonicalId, isMasterGlass),
                                        activeIndicatorColor = if (isMasterGlass) StudioActiveColorMode.FOLLOW_PILL else if (currentToken.canonicalId in setOf("speed", "hw_decoder")) "amber" else "accent",
                                        activeIndicatorColorHex = null,
                                        inactiveIconVariant = StudioInactiveIconVariant.CLEAN,
                                        tapActionId = null,
                                        longPressActionId = null,
                                        iconVariant = null,
                                        iconWeight = null,
                                        iconScalePercent = null,
                                        companionIconVariant = null,
                                        companionIconWeight = null,
                                        companionIconScalePercent = null,
                                        swipeHorizontalActionId = null,
                                        swipeUpActionId = null,
                                        swipeDownActionId = null,
                                        isSimulatingActive = false
                                    )
                                    applyTokenChange(resetToken)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "↺",
                                style = TextStyle(
                                    color = StudioDesignTokens.InkSecondary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        // Close Button [ ✕ ] (Reverts and dismisses)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .clickable {
                                    onUpdate(initialToken.copy(isSimulatingActive = false))
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "✕",
                                style = TextStyle(
                                    color = StudioDesignTokens.InkPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // 3. Segmented Tab Switcher: [ 🎨 Appearance ] vs [ ⚡ Gestures ]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioDesignTokens.Surface2)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isContainer = currentToken.canonicalId in setOf("dropdown_chevron", "quick_actions")
                    val tabs = if (isContainer) {
                        listOf(
                            "appearance" to "Appearance",
                            "nested_tools" to "Inner Tools",
                            "gestures" to "Gestures"
                        )
                    } else {
                        listOf(
                            "appearance" to "Appearance",
                            "gestures" to "Gestures"
                        )
                    }
                    tabs.forEach { (tabId, label) ->
                        val isSelected = activeTab == tabId
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (isSelected) StudioDesignTokens.AccentPrimary else Color.Transparent)
                                .clickable {
                                    activeTab = tabId
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                label,
                                style = TextStyle(
                                    color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }

                // 4. Scrollable Tab Content Container
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeTab == "appearance") {
                        // TAB 1: APPEARANCE

                        // SECTION 1A: 1:1 TRUE LIVE PREVIEW (OPTION A - DIRECT ON CANVAS)
                        val isComposite = currentToken.canonicalId in setOf("quick_actions", "dropdown_chevron")
                        val editingCompanion = isComposite && targetScope == "companion"
                        val editingQuickArrow = currentToken.canonicalId == "quick_actions" && editingCompanion
                        val previewTargetToken = if (editingQuickArrow) currentToken.resolveCompanionArrowToken() else currentToken
                        val previewHasPill = StudioPillSizing.isTokenPillVisible(previewTargetToken, isMasterGlass)
                        val previewPillSpec = (
                            if (previewTargetToken.pillContainerMode == StudioPillContainerMode.CUSTOM) previewTargetToken.customPillSpec else null
                        )?.toUiPillSpec() ?: masterPillSpec.toUiPillSpec()
                        StudioLivePreviewHeaderRow(
                            currentToken = previewTargetToken,
                            iconSet = iconSet,
                            displayName = if (editingQuickArrow) "Expand / Collapse Arrow" else displayName,
                            accentColor = colors.playerAccent,
                            hasEffectivePill = previewHasPill,
                            effectivePillSpec = previewPillSpec,
                            isStateful = isStateful,
                            onSimulateActiveToggle = {
                                applyTokenChange(currentToken.copy(isSimulatingActive = !currentToken.isSimulatingActive))
                            }
                        )

                        // QUALITY DISPLAY STYLE SELECTOR (Numbers vs Tier Badges + Text Size + Thickness)
                        if (currentToken.canonicalId == "quality") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BasicText(
                                    "Quality Badge Style",
                                    style = TextStyle(
                                        color = StudioDesignTokens.InkPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "numbers" to "1080 / 720 / 480 / 360",
                                        "tier" to "4K / FHD / HD / SD"
                                    ).forEach { (modeKey, modeLabel) ->
                                        val selected = currentToken.qualityDisplayMode == modeKey
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (selected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.22f)
                                                    else StudioDesignTokens.Surface3
                                                )
                                                .border(
                                                    1.dp,
                                                    if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    applyTokenChange(currentToken.copy(qualityDisplayMode = modeKey))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(vertical = 8.dp, horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(
                                                text = modeLabel,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = TextStyle(
                                                    color = if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        }
                                    }
                                }

                                // Text Size (fontSizeSp)
                                val currentFontSp = currentToken.fontSizeSp ?: 11f
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText(
                                        "Text Size",
                                        style = TextStyle(
                                            color = StudioDesignTokens.InkSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        maxLines = 1
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(StudioDesignTokens.Surface3)
                                                .clickable {
                                                    val next = (currentFontSp - 1f).coerceIn(8f, 22f)
                                                    applyTokenChange(currentToken.copy(fontSizeSp = next))
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText("−", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                        }
                                        BasicText(
                                            if (currentToken.fontSizeSp != null) "${currentFontSp.toInt()}sp" else "Auto",
                                            style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                                            maxLines = 1
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(StudioDesignTokens.Surface3)
                                                .clickable {
                                                    val next = (currentFontSp + 1f).coerceIn(8f, 22f)
                                                    applyTokenChange(currentToken.copy(fontSizeSp = next))
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }

                                // Text Thickness (fontWeightTier)
                                BasicText(
                                    "Thickness",
                                    style = TextStyle(
                                        color = StudioDesignTokens.InkSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        "light" to "Light",
                                        "normal" to "Reg",
                                        "semibold" to "Semi",
                                        "bold" to "Bold",
                                        "extrabold" to "Heavy"
                                    ).forEach { (wKey, wLabel) ->
                                        val wSelected = currentToken.fontWeightTier == wKey
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (wSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.22f)
                                                    else StudioDesignTokens.Surface3
                                                )
                                                .border(
                                                    1.dp,
                                                    if (wSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable {
                                                    applyTokenChange(currentToken.copy(fontWeightTier = wKey))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(
                                                text = wLabel,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = TextStyle(
                                                    color = if (wSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                    fontSize = 10.sp,
                                                    fontWeight = if (wSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // COMPOSITE TOKEN TARGET SCOPE SWITCHER
                        if (isComposite) {
                            val (primaryLabel, companionLabel) = if (currentToken.canonicalId == "quick_actions") {
                                val leadName = (currentToken.leadTokenId ?: "rotate").replace('_', ' ').replaceFirstChar { it.uppercase() }
                                "✦ $leadName" to "› Arrow"
                            } else {
                                "⌄ Chevron" to "⬭ Shelf Tools"
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText(
                                        "TARGET ELEMENT",
                                        style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        BasicText(
                                            if (targetScope == "primary") "Editing: $primaryLabel" else "Editing: $companionLabel",
                                            style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("primary" to primaryLabel, "companion" to companionLabel).forEach { (scope, label) ->
                                        val isSelected = targetScope == scope
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                                .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, CircleShape)
                                                .clickable {
                                                    targetScope = scope
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(
                                                label,
                                                style = TextStyle(
                                                    color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val currentDp = if (editingCompanion) currentToken.effectiveCompanionSizeDp() else currentToken.effectiveIconSizeDp()

                        // SECTION 1A: SIZE & COMPOUND SCALING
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
                                val sizeSectionLabel = if (editingCompanion) {
                                    if (currentToken.canonicalId == "quick_actions") "ARROW SIZE" else "SHELF TOOLS SIZE"
                                } else "SIZE & COMPOUND SCALING"
                                BasicText(
                                    sizeSectionLabel,
                                    style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BasicText(
                                        "${currentDp.toInt()} dp",
                                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    )

                                    // Micro Stepper [-1]
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(StudioDesignTokens.Surface4)
                                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                                            .clickable {
                                                if (editingCompanion) {
                                                    val next = (currentDp - 1f).coerceIn(10f, 60f)
                                                    applyTokenChange(currentToken.copy(companionSizeDp = next))
                                                } else {
                                                    val next = (currentDp - 1f).coerceIn(12f, 60f)
                                                    val tier = when {
                                                        next < 21f -> StudioTokenSize.S
                                                        next < 28f -> StudioTokenSize.M
                                                        next < 37f -> StudioTokenSize.L
                                                        else -> StudioTokenSize.XL
                                                    }
                                                    applyTokenChange(currentToken.copy(sizeDp = next, size = tier))
                                                }
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText("-", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                                    }

                                    // Micro Stepper [+1]
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(StudioDesignTokens.Surface4)
                                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                                            .clickable {
                                                if (editingCompanion) {
                                                    val next = (currentDp + 1f).coerceIn(10f, 60f)
                                                    applyTokenChange(currentToken.copy(companionSizeDp = next))
                                                } else {
                                                    val next = (currentDp + 1f).coerceIn(12f, 60f)
                                                    val tier = when {
                                                        next < 21f -> StudioTokenSize.S
                                                        next < 28f -> StudioTokenSize.M
                                                        next < 37f -> StudioTokenSize.L
                                                        else -> StudioTokenSize.XL
                                                    }
                                                    applyTokenChange(currentToken.copy(sizeDp = next, size = tier))
                                                }
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                                    }
                                }
                            }

                            // Size Slider (Fluid range 10dp..60dp supporting full Hero scale)
                            StudioSliderTrack(
                                value = currentDp.coerceIn(10f, 60f),
                                range = 10f..60f,
                                step = 1f,
                                activeColor = StudioDesignTokens.AccentPrimary,
                                enabled = true,
                                onValueChange = { stepped ->
                                    if (editingCompanion) {
                                        applyTokenChange(currentToken.copy(companionSizeDp = stepped))
                                    } else {
                                        val tier = when {
                                            stepped < 21f -> StudioTokenSize.S
                                            stepped < 28f -> StudioTokenSize.M
                                            stepped < 37f -> StudioTokenSize.L
                                            else -> StudioTokenSize.XL
                                        }
                                        applyTokenChange(currentToken.copy(sizeDp = stepped, size = tier))
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                            )

                            // Preset Chips: S (18dp), M (22dp), L (28dp), XL (36dp), Hero (54dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    Triple(StudioTokenSize.S, 18f, "S (18)"),
                                    Triple(StudioTokenSize.M, 22f, "M (22)"),
                                    Triple(StudioTokenSize.L, 28f, "L (28)"),
                                    Triple(StudioTokenSize.XL, 36f, "XL (36)"),
                                    Triple(StudioTokenSize.XL, 54f, "Hero (54)")
                                ).forEach { (tier, targetDp, chipLabel) ->
                                    val isHeroChip = targetDp == 54f
                                    val isSelected = if (editingCompanion) {
                                        currentToken.companionSizeDp != null && Math.abs(currentDp - targetDp) < 1.0f
                                    } else if (isHeroChip) {
                                        currentToken.sizeDp == 54f || (currentToken.size == StudioTokenSize.XL && currentToken.sizeDp == null)
                                    } else {
                                        currentToken.size == tier && (currentToken.sizeDp == null || Math.abs(currentToken.effectiveIconSizeDp() - targetDp) < 1.0f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .widthIn(min = 60.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                            .border(0.75.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                            .clickable {
                                                if (editingCompanion) {
                                                    applyTokenChange(currentToken.copy(companionSizeDp = targetDp))
                                                } else if (isHeroChip) {
                                                    applyTokenChange(currentToken.copy(size = StudioTokenSize.XL, sizeDp = 54f))
                                                } else {
                                                    applyTokenChange(currentToken.copy(size = tier, sizeDp = null))
                                                }
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            chipLabel,
                                            style = TextStyle(
                                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // SECTION 1B: CONTAINER STYLE (PILL ON / OFF)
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
                                val containerTitle = if (editingCompanion) {
                                    if (currentToken.canonicalId == "quick_actions") "ARROW CONTAINER" else "SHELF TOOLS CONTAINER"
                                } else "CONTAINER STYLE"
                                BasicText(
                                    containerTitle,
                                    style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                                val hasCustomPill = if (editingCompanion) {
                                    currentToken.companionPillMode == StudioPillContainerMode.CUSTOM
                                } else {
                                    currentToken.pillContainerMode == StudioPillContainerMode.CUSTOM
                                }
                                if (hasCustomPill) {
                                    val activeRecipe = if (editingCompanion) {
                                        currentToken.companionPillSpec?.recipe ?: "custom"
                                    } else {
                                        currentToken.customPillSpec?.recipe ?: "custom"
                                    }
                                    val badgeLabel = PillRecipe.getRecipeDisplayName(activeRecipe)
                                    val isLockedPreset = PillRecipe.isLocked(activeRecipe)
                                    val badgeColor = if (isLockedPreset) Color(0xFFF59E0B) else StudioDesignTokens.AccentPrimary
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(badgeColor.copy(alpha = 0.18f))
                                            .border(1.dp, badgeColor.copy(alpha = 0.40f), CircleShape)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        BasicText(
                                            text = if (isLockedPreset) "🔒 $badgeLabel" else badgeLabel,
                                            style = TextStyle(color = badgeColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }

                            val currentMode = if (editingCompanion) {
                                when {
                                    currentToken.companionPillMode == StudioPillContainerMode.CUSTOM -> StudioPillContainerMode.CUSTOM
                                    currentToken.companionPillMode == StudioPillContainerMode.FRAMELESS -> StudioPillContainerMode.FRAMELESS
                                    else -> StudioPillContainerMode.INHERIT
                                }
                            } else {
                                when {
                                    currentToken.pillContainerMode == StudioPillContainerMode.CUSTOM -> StudioPillContainerMode.CUSTOM
                                    !currentToken.hasPill || currentToken.pillContainerMode == StudioPillContainerMode.FRAMELESS -> StudioPillContainerMode.FRAMELESS
                                    else -> StudioPillContainerMode.INHERIT
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    StudioPillContainerMode.INHERIT to "✦ Master",
                                    StudioPillContainerMode.FRAMELESS to "◯ Frameless",
                                    StudioPillContainerMode.CUSTOM to "⚙ Custom..."
                                ).forEach { (mode, label) ->
                                    val isSelected = currentMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                            .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                when (mode) {
                                                    StudioPillContainerMode.INHERIT -> {
                                                        if (editingCompanion) {
                                                            applyTokenChange(
                                                                currentToken.copy(
                                                                    companionPillMode = StudioPillContainerMode.INHERIT,
                                                                    companionPillSpec = null
                                                                )
                                                            )
                                                        } else {
                                                            applyTokenChange(
                                                                currentToken.copy(
                                                                    pillContainerMode = StudioPillContainerMode.INHERIT,
                                                                    hasPill = true
                                                                )
                                                            )
                                                        }
                                                    }
                                                    StudioPillContainerMode.FRAMELESS -> {
                                                        if (editingCompanion) {
                                                            applyTokenChange(
                                                                currentToken.copy(
                                                                    companionPillMode = StudioPillContainerMode.FRAMELESS,
                                                                    companionPillSpec = null
                                                                )
                                                            )
                                                        } else {
                                                            val nextIndicator = if (currentToken.activeIndicatorStyle == StudioActiveIndicator.NONE) {
                                                                StudioActionRegistry.defaultActiveIndicatorStyle(currentToken.canonicalId, false)
                                                            } else {
                                                                currentToken.activeIndicatorStyle
                                                            }
                                                            applyTokenChange(
                                                                currentToken.copy(
                                                                    pillContainerMode = StudioPillContainerMode.FRAMELESS,
                                                                    hasPill = false,
                                                                    activeIndicatorStyle = nextIndicator
                                                                )
                                                            )
                                                        }
                                                    }
                                                    StudioPillContainerMode.CUSTOM -> {
                                                        showCustomPillDesigner = true
                                                    }
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            label,
                                            style = TextStyle(
                                                color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    }
                                }
                            }

                            val activeCustomRecipe = if (editingCompanion) {
                                currentToken.companionPillSpec?.recipe ?: "custom"
                            } else {
                                currentToken.customPillSpec?.recipe ?: "custom"
                            }
                            val isCurrentCustom = if (editingCompanion) {
                                currentToken.companionPillMode == StudioPillContainerMode.CUSTOM
                            } else {
                                currentToken.pillContainerMode == StudioPillContainerMode.CUSTOM
                            }
                            val friendlyRecipeName = when (activeCustomRecipe) {
                                "ios_avplayer" -> "Apple iOS Glass"
                                "infuse_cinema" -> "Infuse Cinema"
                                "frosted_white" -> "Frosted White Glass"
                                "pitch_black_oled" -> "Pitch Black OLED"
                                "midnight_slate" -> "Midnight Slate"
                                "hairline_wireframe" -> "Hairline Wireframe"
                                "youtube_hud" -> "YouTube Fast HUD"
                                "mx_compact_badge" -> "MX Compact"
                                "samsung_one_ui" -> "Samsung One UI"
                                "custom" -> "Custom"
                                else -> activeCustomRecipe.replace('_', ' ').replaceFirstChar { it.uppercase() }
                            }

                            if (isCurrentCustom) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(StudioDesignTokens.Surface3)
                                        .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showCustomPillDesigner = true
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText(
                                            text = "Active: $friendlyRecipeName",
                                            style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                        )
                                        BasicText(
                                            text = "Edit Pill ›",
                                            style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }

                        // SECTION 1B.1 (CHAPTER PILL ONLY): MAX TEXT WALL LENGTH
                        if (currentToken.canonicalId == "chapter_pill") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val currentVal = currentToken.resolveMaxTextWidthDp(physicalLandscapeWidth)
                                val currentPct = currentToken.maxTextWidthPercent ?: if (currentToken.maxTextWidthDp != null) ((currentToken.maxTextWidthDp!! / physicalLandscapeWidth) * 100f).coerceIn(10f, 85f) else null

                                fun updateTextWidthDp(newDp: Float?) {
                                    if (newDp == null) {
                                        applyTokenChange(currentToken.copy(maxTextWidthDp = null, maxTextWidthPercent = null))
                                    } else {
                                        val clampedDp = newDp.coerceIn(60f, 600f)
                                        val newPct = (clampedDp / physicalLandscapeWidth * 100f).coerceIn(10f, 85f)
                                        applyTokenChange(currentToken.copy(maxTextWidthDp = clampedDp, maxTextWidthPercent = newPct))
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        BasicText(
                                            "MAX TEXT WALL LENGTH",
                                            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        )
                                        val subtitleText = if (currentVal != null && currentPct != null) {
                                            "Capped at ${currentPct.toInt()}% (~${currentVal.toInt()} dp)"
                                        } else {
                                            "Auto (Fill Compartment)"
                                        }
                                        BasicText(
                                            subtitleText,
                                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp)
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val badgeText = if (currentVal != null && currentPct != null) {
                                            "${currentPct.toInt()}% (~${currentVal.toInt()} dp)"
                                        } else {
                                            "Auto"
                                        }
                                        BasicText(
                                            badgeText,
                                            style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        )

                                        if (currentVal != null) {
                                            // Micro Stepper [-10]
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(StudioDesignTokens.Surface4)
                                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                                                .clickable {
                                                    updateTextWidthDp(currentVal - 10f)
                                                },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BasicText("-", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                                            }

                                            // Micro Stepper [+10]
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(StudioDesignTokens.Surface4)
                                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                                                .clickable {
                                                    updateTextWidthDp(currentVal + 10f)
                                                },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                                            }
                                        }
                                    }
                                }

                                if (currentVal != null) {
                                    StudioSliderTrack(
                                        value = currentVal.coerceIn(60f, 500f),
                                        range = 60f..500f,
                                        step = 10f,
                                        activeColor = StudioDesignTokens.AccentPrimary,
                                        enabled = true,
                                        onValueChange = { stepped ->
                                            updateTextWidthDp(stepped)
                                        },
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        null to "Auto",
                                        100f to "12% (100 dp)",
                                        140f to "17% (140 dp)",
                                        180f to "22% (180 dp)",
                                        240f to "30% (240 dp)",
                                        320f to "40% (320 dp)"
                                    ).forEach { (presetVal, chipLabel) ->
                                        val isSelected = if (presetVal == null) {
                                            currentToken.maxTextWidthDp == null
                                        } else {
                                            currentVal != null && Math.abs(currentVal - presetVal) < 2.0f
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                                .border(0.75.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                                .clickable {
                                                    updateTextWidthDp(presetVal)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(
                                                chipLabel,
                                                style = TextStyle(
                                                    color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // SECTION 1B.2 (CHAPTER PILL ONLY): OVERFLOW STYLE
                        if (currentToken.canonicalId == "chapter_pill") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BasicText(
                                    "OVERFLOW STYLE",
                                    style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        StudioTextOverflow.FADE to "Fade (YT)",
                                        StudioTextOverflow.ELLIPSIS to "Ellipsis (...)",
                                        StudioTextOverflow.MARQUEE to "Marquee",
                                        StudioTextOverflow.CLIP to "Clip"
                                    ).forEach { (style, label) ->
                                        val isSelected = currentToken.textOverflowStyle == style
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                                .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                                .clickable {
                                                    applyTokenChange(currentToken.copy(textOverflowStyle = style))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(
                                                label,
                                                style = TextStyle(
                                                    color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkPrimary,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // SECTION 1B.2 (SUPER BUTTON ONLY): PHOSPHOR RETICLE GLYPH & STROKE WEIGHT
                        if (currentToken.canonicalId == "super_button") {
                            StudioSuperButtonGlyphSection(
                                currentToken = currentToken,
                                iconSet = iconSet,
                                onTokenChange = ::applyTokenChange
                            )
                        }

                        // SECTION 1B.2: DEDICATED ICON DESIGNER LAUNCH ROW (LIBADWAITA CARD)
                        if (!editingCompanion || editingQuickArrow) {
                            val iconTargetToken = if (editingQuickArrow) currentToken.resolveCompanionArrowToken() else currentToken
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showCustomIconDesigner = true
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(StudioDesignTokens.Surface3)
                                            .border(1.dp, StudioDesignTokens.Hairline, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val rowIconRes = if (iconTargetToken.canonicalId == "play_pause") {
                                            val (playRes, _) = StudioIconVariants.resolvePlayPauseDrawables(iconTargetToken, iconSet)
                                            playRes
                                        } else {
                                            StudioIconVariants.resolveDrawable(iconTargetToken, iconSet)
                                        }
                                        Image(
                                            painter = painterResource(rowIconRes),
                                            contentDescription = "Icon Style",
                                            colorFilter = ColorFilter.tint(StudioDesignTokens.AccentPrimary),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        BasicText(
                                            if (editingQuickArrow) "Arrow Icon Style & Family" else "Icon Style & Family",
                                            style = TextStyle(
                                                color = StudioDesignTokens.InkPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val iconSummary = when {
                                            iconTargetToken.iconVariant.isNullOrBlank() || iconTargetToken.iconVariant == "default" ->
                                                "Default (${StudioIconSet.displayName(iconSet)})"
                                            iconTargetToken.iconVariant?.startsWith("ph_") == true || iconTargetToken.iconVariant == "phosphor" ->
                                                "Phosphor (${iconTargetToken.iconWeight ?: "regular"})"
                                            else -> StudioIconRegistry.resolveEntryLabel(iconTargetToken.iconVariant)
                                                ?: when {
                                                    iconTargetToken.iconVariant?.startsWith("sharp_") == true || iconTargetToken.iconVariant == "sharp" || iconTargetToken.iconVariant == "youtube" ->
                                                        "YouTube Cinema"
                                                    iconTargetToken.iconVariant?.startsWith("yt_") == true || iconTargetToken.iconVariant?.startsWith("morphe_") == true ->
                                                        "Morphe / YT"
                                                    iconTargetToken.iconVariant?.startsWith("classic_") == true || iconTargetToken.iconVariant == "classic" ->
                                                        "Classic / MX"
                                                    iconTargetToken.iconVariant?.startsWith("ms_") == true ->
                                                        "Material Symbols"
                                                    iconTargetToken.iconVariant?.startsWith("freedom_") == true ->
                                                        "Freedom Canvas"
                                                    else -> iconTargetToken.iconVariant ?: "Custom"
                                                }
                                        }
                                        BasicText(
                                            iconSummary,
                                            style = TextStyle(
                                                color = StudioDesignTokens.InkMuted,
                                                fontSize = 11.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BasicText(
                                        "Customize",
                                        style = TextStyle(
                                            color = StudioDesignTokens.AccentPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    BasicText(
                                        "›",
                                        style = TextStyle(
                                            color = StudioDesignTokens.AccentPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }

                        // SECTION 1C: ACTIVE STATE INDICATOR & PILL GLOW (Only for stateful actions)
                        if (isStateful) {
                            val activeTargetToken = if (editingCompanion) currentToken.resolveCompanionArrowToken() else currentToken
                            val activeTargetHasPill = StudioPillSizing.isTokenPillVisible(activeTargetToken, isMasterGlass)
                            val activeTargetPillSpec = (
                                if (activeTargetToken.pillContainerMode == StudioPillContainerMode.CUSTOM) activeTargetToken.customPillSpec else null
                            )?.toUiPillSpec() ?: masterPillSpec.toUiPillSpec()
                            StudioActiveStateControlsCard(
                                token = currentToken,
                                hasEffectivePill = activeTargetHasPill,
                                effectivePillSpec = activeTargetPillSpec,
                                showSimulateToggle = true,
                                onUpdateToken = { updated -> applyTokenChange(updated) }
                            )
                        }

                        // SECTION 1D: INACTIVE ICON STYLE (for toggleable tokens with dedicated inactive/off variants)
                        if (StudioActionRegistry.supportsInactiveIconVariant(currentToken.canonicalId)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BasicText(
                                    "INACTIVE ICON STYLE",
                                    style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        StudioInactiveIconVariant.CLEAN to "Clean Neutral",
                                        StudioInactiveIconVariant.SLASHED to "⊘ Slashed Off"
                                    ).forEach { (variant, label) ->
                                        val isSelected = currentToken.inactiveIconVariant == variant
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                                .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, CircleShape)
                                                .clickable {
                                                    applyTokenChange(currentToken.copy(inactiveIconVariant = variant))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(
                                                label,
                                                style = TextStyle(
                                                    color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkSecondary,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // SECTION 1E: DROPDOWN SHELF VERTICAL OFFSET (For dropdown_chevron)
                        if (currentToken.canonicalId == "dropdown_chevron") {
                            StudioDropdownOffsetSection(
                                token = currentToken,
                                onUpdate = { updated -> applyTokenChange(updated) }
                            )
                        }

                        // SECTION 1F: LEAD COLLAPSED TOOL (For quick_actions bubble)
                        if (currentToken.canonicalId == "quick_actions") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText(
                                        "LEAD COLLAPSED TOOL",
                                        style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    )
                                    val currentLead = currentToken.leadTokenId ?: "rotate"
                                    val leadName = StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS.find { it.first == currentLead }?.second ?: "Screen Orientation"
                                    BasicText(
                                        leadName,
                                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    )
                                }

                                BasicText(
                                    "Select which tool appears on the face of the collapsed quick actions capsule.",
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp)
                                )

                                val currentLead = currentToken.leadTokenId ?: "rotate"
                                val leadName = StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS.find { it.first == currentLead }?.second ?: "Screen Orientation"
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(StudioDesignTokens.Surface3)
                                        .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            showLeadToolDropdown = !showLeadToolDropdown
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText(
                                            leadName,
                                            style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        )
                                        BasicText(
                                            if (showLeadToolDropdown) "▲" else "▼",
                                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp)
                                        )
                                    }
                                }

                                if (showLeadToolDropdown) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(StudioDesignTokens.Surface3)
                                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                            .padding(vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS.forEach { (toolId, toolName) ->
                                            val isSelected = currentLead == toolId
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f) else Color.Transparent)
                                                    .clickable {
                                                        applyTokenChange(currentToken.copy(leadTokenId = toolId))
                                                        showLeadToolDropdown = false
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                BasicText(
                                                    toolName,
                                                    style = TextStyle(
                                                        color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (activeTab == "nested_tools") {
                        StudioNestedToolsTabContent(
                            currentToken = currentToken,
                            iconSet = iconSet,
                            isMasterGlass = isMasterGlass,
                            masterPillSpec = masterPillSpec,
                            applyTokenChange = ::applyTokenChange
                        )
                    } else {
                        // TAB 2: GESTURES (NOVA LAUNCHER MODEL)
                        StudioGesturesTabContent(
                            currentToken = currentToken,
                            tapOptions = tapOptions,
                            longPressOptions = longPressOptions,
                            applyTokenChange = ::applyTokenChange
                        )
                    }
                }

                // 5. Bottom Action Buttons: [ Cancel ] vs [ Apply Changes ]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Cancel Button (Ghost / Subtle)
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                onUpdate(initialToken.copy(isSimulatingActive = false))
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        BasicText(
                            text = "Cancel",
                            style = TextStyle(
                                color = StudioDesignTokens.InkSecondary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    // Apply Changes Button (Solid Pill)
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.AccentPrimary)
                            .clickable {
                                onUpdate(currentToken.copy(isSimulatingActive = false))
                                onDismiss()
                            }
                            .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Apply Changes",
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

    if (showCustomPillDesigner) {
        val isComposite = currentToken.canonicalId in setOf("quick_actions", "dropdown_chevron")
        val editingCompanion = isComposite && targetScope == "companion"
        val activeInitialSpec = if (editingCompanion) {
            currentToken.companionPillSpec?.toUiPillSpec()
        } else {
            currentToken.customPillSpec?.toUiPillSpec()
        }
        val targetLabel = if (editingCompanion) {
            "$displayName (${if (currentToken.canonicalId == "quick_actions") "Arrow" else "Shelf Tools"})"
        } else {
            displayName
        }
        CustomPillDesignerDialog(
            initialSpec = activeInitialSpec,
            targetTokenLabel = targetLabel,
            onApply = { newUiSpec ->
                if (editingCompanion) {
                    applyTokenChange(
                        currentToken.copy(
                            companionPillMode = StudioPillContainerMode.CUSTOM,
                            companionPillSpec = newUiSpec.toDataPillSpec()
                        )
                    )
                } else {
                    applyTokenChange(
                        currentToken.copy(
                            pillContainerMode = StudioPillContainerMode.CUSTOM,
                            hasPill = true,
                            customPillSpec = newUiSpec.toDataPillSpec()
                        )
                    )
                }
                showCustomPillDesigner = false
            },
            onResetToMaster = {
                if (editingCompanion) {
                    applyTokenChange(
                        currentToken.copy(
                            companionPillMode = StudioPillContainerMode.INHERIT,
                            companionPillSpec = null
                        )
                    )
                } else {
                    applyTokenChange(
                        currentToken.copy(
                            pillContainerMode = StudioPillContainerMode.INHERIT,
                            hasPill = true,
                            customPillSpec = null
                        )
                    )
                }
                showCustomPillDesigner = false
            },
            onDismiss = { showCustomPillDesigner = false }
        )
    }

    if (showCustomIconDesigner) {
        val isQuickArrow = currentToken.canonicalId == "quick_actions" && targetScope == "companion"
        val designerInitial = if (isQuickArrow) currentToken.resolveCompanionArrowToken() else currentToken
        val designerLabel = if (isQuickArrow) "Expand / Collapse Arrow" else displayName
        CustomIconDesignerDialog(
            initialToken = designerInitial,
            iconSet = iconSet,
            targetTokenLabel = designerLabel,
            onApply = { updated ->
                if (isQuickArrow) {
                    applyTokenChange(
                        currentToken.copy(
                            companionIconVariant = updated.iconVariant,
                            companionIconWeight = updated.iconWeight,
                            companionIconScalePercent = updated.iconScalePercent
                        )
                    )
                } else {
                    applyTokenChange(updated)
                }
                showCustomIconDesigner = false
            },
            onResetToMaster = {
                if (isQuickArrow) {
                    applyTokenChange(
                        currentToken.copy(
                            companionIconVariant = null,
                            companionIconWeight = null,
                            companionIconScalePercent = null
                        )
                    )
                } else {
                    applyTokenChange(
                        currentToken.copy(
                            iconVariant = null,
                            iconWeight = null,
                            iconScalePercent = null
                        )
                    )
                }
                showCustomIconDesigner = false
            },
            onDismiss = { showCustomIconDesigner = false }
        )
    }
}

@Composable
private fun StudioLivePreviewHeaderRow(
    currentToken: StudioToken,
    iconSet: String,
    displayName: String,
    accentColor: Color,
    hasEffectivePill: Boolean,
    effectivePillSpec: PillSpec,
    isStateful: Boolean,
    onSimulateActiveToggle: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val visuals = StudioActiveStateResolver.resolveActiveVisuals(
        token = currentToken,
        spec = effectivePillSpec,
        hasPill = hasEffectivePill,
        isActive = false,
        isToggleable = isStateful,
        isAvailable = true,
        themeAccent = accentColor
    )
    val previewDrawable = remember(
        currentToken.canonicalId,
        currentToken.iconVariant,
        currentToken.iconWeight,
        visuals.isEffectiveActive,
        visuals.isMorphFillActive,
        iconSet
    ) {
        val useMorph = visuals.isMorphFillActive || (currentToken.canonicalId in setOf("mute", "loop", "play_pause") && visuals.isEffectiveActive)
        if (useMorph) {
            StudioIconVariants.resolveStateDrawable(
                token = currentToken,
                iconSet = iconSet,
                isActive = visuals.isEffectiveActive,
                isPlaying = visuals.isEffectiveActive,
                isLocked = visuals.isEffectiveActive,
                isMuted = visuals.isEffectiveActive,
                loopState = if (visuals.isEffectiveActive) "one" else "off",
                isCastConnected = visuals.isEffectiveActive,
                isSubtitleActive = visuals.isEffectiveActive,
                isBookmarkSaved = visuals.isEffectiveActive
            )
        } else {
            StudioIconVariants.resolveDrawable(currentToken, iconSet)
        }
    }

    val autoScale = remember(currentToken.iconVariant, currentToken.canonicalId) {
        StudioIconRegistry.getNormalizedScale(currentToken.iconVariant ?: currentToken.canonicalId)
    }
    val effectiveScale = (autoScale * (currentToken.iconScalePercent ?: 100f) / 100f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0B0D0F))
            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                // True Live Token Disc (rendered with real FreedomPill + active state resolver)
                val previewDiscDp = 46f
                val previewCornerDp = when (effectivePillSpec.shape) {
                    com.freedom.player.core.ui.components.PillShape.SQUIRCLE -> (previewDiscDp * 0.35f)
                    com.freedom.player.core.ui.components.PillShape.ROUNDED_RECT -> effectivePillSpec.cornerRadiusDp.coerceIn(0f, previewDiscDp / 2f)
                    else -> previewDiscDp / 2f
                }
                val previewShape = when (effectivePillSpec.shape) {
                    com.freedom.player.core.ui.components.PillShape.SQUIRCLE -> com.freedom.player.core.ui.components.PillShape.SQUIRCLE
                    com.freedom.player.core.ui.components.PillShape.ROUNDED_RECT -> com.freedom.player.core.ui.components.PillShape.ROUNDED_RECT
                    else -> com.freedom.player.core.ui.components.PillShape.CIRCLE
                }
                val discSpec = effectivePillSpec.copy(
                    heightDp = previewDiscDp,
                    widthDp = previewDiscDp,
                    paddingHDp = 0f,
                    paddingVDp = 0f,
                    shape = previewShape,
                    cornerRadiusDp = previewCornerDp
                )
                val iconTint = visuals.resolveContentTint(1.0f)
                val framelessBgMod = if (!hasEffectivePill && visuals.isInvertActive) {
                    Modifier.background(visuals.indicatorColor, CircleShape)
                } else Modifier
                val framelessRingMod = if (!hasEffectivePill && visuals.isHaloRingActive) {
                    Modifier.border(1.5.dp, visuals.indicatorColor, CircleShape)
                } else Modifier

                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FreedomPill(
                        spec = discSpec,
                        hasPill = hasEffectivePill,
                        isActive = visuals.isEffectiveActive,
                        activeColor = visuals.pillActiveColor,
                        glowEnabled = visuals.pillGlowEnabled,
                        isInvertActive = visuals.isInvertActive,
                        isHaloRingActive = visuals.isHaloRingActive,
                        indicatorColor = visuals.indicatorColor
                    ) {
                        Box(
                            modifier = Modifier
                                .size(previewDiscDp.dp)
                                .then(framelessBgMod)
                                .then(framelessRingMod),
                            contentAlignment = Alignment.Center
                        ) {
                            if (currentToken.canonicalId == "quality") {
                                val previewBadgeText = if (currentToken.qualityDisplayMode == "tier") "FHD" else "1080"
                                val previewFontSp = (currentToken.fontSizeSp ?: 11f).coerceIn(8f, 22f).sp
                                val previewWeight = when (currentToken.fontWeightTier) {
                                    "thin" -> FontWeight.Thin
                                    "light" -> FontWeight.Light
                                    "normal" -> FontWeight.Normal
                                    "medium" -> FontWeight.Medium
                                    "semibold" -> FontWeight.SemiBold
                                    "extrabold" -> FontWeight.ExtraBold
                                    else -> FontWeight.Bold
                                }
                                BasicText(
                                    text = previewBadgeText,
                                    style = TextStyle(
                                        color = iconTint,
                                        fontSize = previewFontSp,
                                        fontWeight = previewWeight,
                                        shadow = if (!hasEffectivePill && !visuals.isInvertActive) LocalPlayerTextShadow.current else null
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            } else {
                                Image(
                                    painter = painterResource(previewDrawable),
                                    contentDescription = displayName,
                                    colorFilter = ColorFilter.tint(iconTint),
                                    modifier = Modifier.size((24f * effectiveScale).coerceIn(14f, 34f).dp)
                                )
                            }
                            StudioActiveOverlayIndicators(
                                visuals = visuals,
                                pillShape = previewShape,
                                containerSizeDp = previewDiscDp,
                                scaleFactor = 1.0f
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val styleDesc = when {
                        currentToken.iconVariant.isNullOrBlank() || currentToken.iconVariant == "default" ->
                            "Master (${StudioIconSet.displayName(iconSet)})"
                        currentToken.iconVariant?.startsWith("ph_") == true || currentToken.iconVariant == "phosphor" ->
                            "Phosphor (${currentToken.iconWeight ?: "regular"})"
                        else -> StudioIconRegistry.resolveEntryLabel(currentToken.iconVariant)
                            ?: when {
                                currentToken.iconVariant?.startsWith("sharp_") == true || currentToken.iconVariant == "sharp" || currentToken.iconVariant == "youtube" ->
                                    "YouTube Cinema"
                                currentToken.iconVariant?.startsWith("yt_") == true || currentToken.iconVariant?.startsWith("morphe_") == true ->
                                    "Morphe / YT"
                                currentToken.iconVariant?.startsWith("classic_") == true || currentToken.iconVariant == "classic" ->
                                    "Classic / MX"
                                currentToken.iconVariant?.startsWith("ms_") == true ->
                                    "Material Symbols"
                                currentToken.iconVariant?.startsWith("freedom_") == true ->
                                    "Freedom Canvas"
                                currentToken.iconVariant?.startsWith("m3_") == true || currentToken.iconVariant == "m3" || currentToken.iconVariant == "rounded" ->
                                    "Material 3"
                                else -> currentToken.iconVariant ?: "Custom"
                            }
                    }
                    BasicText(
                        text = "$displayName Preview",
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    BasicText(
                        text = "$styleDesc · ${(effectiveScale * 100).toInt()}% keyline · ${if (hasEffectivePill) "Pill ON" else "Bare"}",
                        style = TextStyle(
                            color = StudioDesignTokens.InkMuted,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Interactive State Simulation Pill
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSimulateActiveToggle()
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (currentToken.isSimulatingActive) accentColor else Color(0xFF64748B))
                    )
                    BasicText(
                        text = if (currentToken.isSimulatingActive) "● Active" else "◯ Idle",
                        style = TextStyle(
                            color = if (currentToken.isSimulatingActive) accentColor else Color(0xFFCBD5E1),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioNestedToolsTabContent(
    currentToken: StudioToken,
    iconSet: String,
    isMasterGlass: Boolean,
    masterPillSpec: StudioPillSpec,
    applyTokenChange: (StudioToken) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    if (currentToken.canonicalId == "dropdown_chevron") {
        StudioDropdownIslandsPicker(
            token = currentToken,
            iconSet = iconSet,
            isMasterGlass = isMasterGlass,
            masterPillSpec = masterPillSpec,
            onUpdate = { updated -> applyTokenChange(updated) }
        )
    } else {
        // TAB 2: INNER TOOLS (FOR QUICK_ACTIONS BUBBLE)
        var editingInnerBubbleTool by remember { mutableStateOf<StudioToken?>(null) }
        var showArrowIconDesigner by remember { mutableStateOf(false) }

        val activeBubbleTokens = remember(
            currentToken.nestedTokenIds,
            currentToken.nestedTokens,
            currentToken.size,
            currentToken.sizeDp,
            currentToken.hasPill
        ) {
            currentToken.resolveQuickBubbleTokens()
        }
        val activeIds = remember(activeBubbleTokens) { activeBubbleTokens.map { it.canonicalId } }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioDesignTokens.Surface2)
                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Quick-access Expand / Collapse Arrow icon customization card
            val companionArrow = remember(
                currentToken.companionIconVariant,
                currentToken.companionIconWeight,
                currentToken.companionIconScalePercent,
                currentToken.size,
                currentToken.companionSizeDp
            ) {
                currentToken.resolveCompanionArrowToken()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioDesignTokens.Surface3)
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showArrowIconDesigner = true
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Image(
                        painter = painterResource(
                            StudioIconVariants.resolveDrawable(
                                companionArrow,
                                iconSet,
                                com.freedom.player.core.ui.R.drawable.ic_m3_dropdown_chevron
                            )
                        ),
                        contentDescription = "Expand / Collapse Arrow",
                        colorFilter = ColorFilter.tint(StudioDesignTokens.AccentPrimary),
                        modifier = Modifier.size(16.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        BasicText(
                            "Expand / Collapse Arrow",
                            style = TextStyle(
                                color = StudioDesignTokens.InkPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            StudioIconRegistry.resolveEntryLabel(companionArrow.iconVariant)
                                ?: "Master (${StudioIconSet.displayName(iconSet)})",
                            style = TextStyle(
                                color = StudioDesignTokens.InkMuted,
                                fontSize = 10.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f))
                        .border(0.75.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    BasicText(
                        "⚙ Icon",
                        style = TextStyle(
                            color = StudioDesignTokens.AccentPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    BasicText(
                        "NESTED TOOLS CATALOG",
                        style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    BasicText(
                        "${activeBubbleTokens.size} Tools Visible in Bubble",
                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Reset to defaults button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioDesignTokens.Surface4)
                        .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                        .clickable {
                            applyTokenChange(
                                currentToken.withQuickBubbleTokens(
                                    StudioNestedToolsCatalog.DEFAULT_QUICK_BUBBLE_TOOLS.map {
                                        StudioToken(it, baseId = it, size = currentToken.size, sizeDp = currentToken.sizeDp, hasPill = currentToken.hasPill)
                                    }
                                )
                            )
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "↺ Defaults",
                        style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            BasicText(
                "Tap row to show/hide, ▲/▼ to reorder, and ⚙ to customize each tool's icon, size, pill, and gestures.",
                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp)
            )

            // Interactive tools list:
            // 1. Active tools sorted at top in exact display order with ▲/▼ reorder + ⚙ Edit buttons
            // 2. Hidden / available tools below
            val catalogMap = remember { StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS.toMap() }
            val activeEntries = activeBubbleTokens.map { toolToken ->
                toolToken to (catalogMap[toolToken.canonicalId] ?: toolToken.canonicalId.replace('_', ' ').replaceFirstChar { it.uppercase() })
            }
            val hiddenEntries = StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS.filter { (id, _) -> id !in activeIds }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (activeEntries.isNotEmpty()) {
                    BasicText(
                        "ACTIVE ORDER (${activeEntries.size})",
                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                    activeEntries.forEachIndexed { idx, (toolToken, toolName) ->
                        val toolId = toolToken.canonicalId
                        val toolIconRes = StudioIconVariants.resolveDrawable(toolToken, iconSet)
                        val canMoveUp = idx > 0
                        val canMoveDown = idx < activeEntries.lastIndex
                        val hasCustomization = toolToken.hasCustomIconOverride() ||
                            toolToken.tapActionId != null ||
                            toolToken.longPressActionId != null ||
                            toolToken.sizeDp != null ||
                            toolToken.pillContainerMode != StudioPillContainerMode.INHERIT

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface3)
                                .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable {
                                    if (activeBubbleTokens.size > 1) {
                                        applyTokenChange(
                                            currentToken.withQuickBubbleTokens(
                                                activeBubbleTokens.filterNot { it.canonicalId == toolId }
                                            )
                                        )
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(if (canMoveUp) StudioDesignTokens.Surface4 else Color.Transparent)
                                                .border(0.75.dp, if (canMoveUp) StudioDesignTokens.Hairline else Color.Transparent, RoundedCornerShape(5.dp))
                                                .clickable(enabled = canMoveUp) {
                                                    val mutable = activeBubbleTokens.toMutableList()
                                                    val item = mutable.removeAt(idx)
                                                    mutable.add(idx - 1, item)
                                                    applyTokenChange(currentToken.withQuickBubbleTokens(mutable))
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
                                                    val mutable = activeBubbleTokens.toMutableList()
                                                    val item = mutable.removeAt(idx)
                                                    mutable.add(idx + 1, item)
                                                    applyTokenChange(currentToken.withQuickBubbleTokens(mutable))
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
                                                editingInnerBubbleTool = toolToken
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
                                            "✓ Visible",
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

                if (hiddenEntries.isNotEmpty()) {
                    if (activeEntries.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        BasicText(
                            "AVAILABLE TO ADD",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    hiddenEntries.forEach { (toolId, toolName) ->
                        val toolToken = StudioToken(toolId, baseId = toolId, size = currentToken.size, sizeDp = currentToken.sizeDp, hasPill = currentToken.hasPill)
                        val toolIconRes = StudioIconVariants.resolveDrawable(toolToken, iconSet)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface1.copy(alpha = 0.5f))
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                .clickable {
                                    applyTokenChange(currentToken.withQuickBubbleTokens(activeBubbleTokens + toolToken))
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

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StudioDesignTokens.Surface4)
                                        .border(0.75.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        "+ Hidden",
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

        val editingTool = editingInnerBubbleTool
        if (editingTool != null) {
            val bubbleParentPill = StudioPillSizing.isTokenPillVisible(currentToken, isMasterGlass)
            val bubbleParentSpec = (
                if (currentToken.pillContainerMode == StudioPillContainerMode.CUSTOM) currentToken.customPillSpec else null
            ) ?: masterPillSpec
            StudioActionTokenBottomSheet(
                token = editingTool,
                iconSet = iconSet,
                isMasterGlass = bubbleParentPill,
                masterPillSpec = bubbleParentSpec,
                onUpdate = { updatedInner ->
                    val cleanUpdated = updatedInner.copy(baseId = editingTool.canonicalId)
                    val updatedList = activeBubbleTokens.map {
                        if (it.canonicalId == cleanUpdated.canonicalId) cleanUpdated else it
                    }
                    applyTokenChange(currentToken.withQuickBubbleTokens(updatedList))
                    editingInnerBubbleTool = cleanUpdated
                },
                onDismiss = { editingInnerBubbleTool = null }
            )
        }

        if (showArrowIconDesigner) {
            CustomIconDesignerDialog(
                initialToken = currentToken.resolveCompanionArrowToken(),
                iconSet = iconSet,
                targetTokenLabel = "Expand / Collapse Arrow",
                onApply = { updatedArrow ->
                    applyTokenChange(
                        currentToken.copy(
                            companionIconVariant = updatedArrow.iconVariant,
                            companionIconWeight = updatedArrow.iconWeight,
                            companionIconScalePercent = updatedArrow.iconScalePercent
                        )
                    )
                    showArrowIconDesigner = false
                },
                onResetToMaster = {
                    applyTokenChange(
                        currentToken.copy(
                            companionIconVariant = null,
                            companionIconWeight = null,
                            companionIconScalePercent = null
                        )
                    )
                    showArrowIconDesigner = false
                },
                onDismiss = { showArrowIconDesigner = false }
            )
        }
    }
}

@Composable
private fun StudioGesturesTabContent(
    currentToken: StudioToken,
    tapOptions: List<StudioActionOption>,
    longPressOptions: List<StudioActionOption>,
    applyTokenChange: (StudioToken) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showTapActionDropdown by remember { mutableStateOf(false) }
    var showLongPressActionDropdown by remember { mutableStateOf(false) }

    // SECTION 2A: SINGLE TAP ACTION
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioDesignTokens.Surface2)
            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BasicText(
            "SINGLE TAP ACTION",
            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        )

        val selectedTapOption = tapOptions.find { it.id == currentToken.tapActionId } ?: tapOptions.firstOrNull()
        val tapDisplayLabel = selectedTapOption?.label ?: "Default Action"

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(StudioDesignTokens.Surface3)
                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                .clickable {
                    showTapActionDropdown = !showTapActionDropdown
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    tapDisplayLabel,
                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                )
                BasicText(
                    if (showTapActionDropdown) "▲" else "▼",
                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp)
                )
            }
        }

        if (showTapActionDropdown) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioDesignTokens.Surface3)
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                tapOptions.forEach { opt ->
                    val isSelected = (currentToken.tapActionId == null && opt.id == "default") || currentToken.tapActionId == opt.id
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable {
                                applyTokenChange(currentToken.copy(tapActionId = if (opt.id == "default") null else opt.id))
                                showTapActionDropdown = false
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(
                                opt.label,
                                style = TextStyle(
                                    color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                            if (opt.description.isNotBlank()) {
                                BasicText(
                                    opt.description,
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // SECTION 2B: LONG PRESS ACTION
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioDesignTokens.Surface2)
            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BasicText(
            "LONG PRESS ACTION",
            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        )

        val selectedLongOption = longPressOptions.find { it.id == currentToken.longPressActionId } ?: longPressOptions.firstOrNull()
        val longDisplayLabel = selectedLongOption?.label ?: "Default Action"

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(StudioDesignTokens.Surface3)
                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                .clickable {
                    showLongPressActionDropdown = !showLongPressActionDropdown
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    longDisplayLabel,
                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                )
                BasicText(
                    if (showLongPressActionDropdown) "▲" else "▼",
                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp)
                )
            }
        }

        if (showLongPressActionDropdown) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioDesignTokens.Surface3)
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                longPressOptions.forEach { opt ->
                    val isSelected = (currentToken.longPressActionId == null && opt.id == "default") || currentToken.longPressActionId == opt.id
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable {
                                applyTokenChange(currentToken.copy(longPressActionId = if (opt.id == "default") null else opt.id))
                                showLongPressActionDropdown = false
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(
                                opt.label,
                                style = TextStyle(
                                    color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                            if (opt.description.isNotBlank()) {
                                BasicText(
                                    opt.description,
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // SECTION 2C..2E (SUPER BUTTON ONLY): CUSTOM SWIPE ACTIONS
    if (currentToken.canonicalId == "super_button") {
        StudioSuperButtonSwipeGesturesSection(
            currentToken = currentToken,
            onTokenChange = applyTokenChange
        )
    }
}

