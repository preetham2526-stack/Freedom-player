package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.StudioActionRegistry
import com.freedom.player.core.data.StudioActiveColorMode
import com.freedom.player.core.data.StudioActiveIndicator
import com.freedom.player.core.data.StudioPillGlowOverride
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.ColorPickerPreviewMode
import com.freedom.player.core.ui.components.MaterialColorPickerDialog
import com.freedom.player.core.ui.components.PillSpec
import com.freedom.player.core.ui.components.StudioActiveStateResolver

/**
 * Shared Active State Indicator & Pill Glow configuration block used across
 * [StudioActionTokenBottomSheet] and [StudioIslandBottomSheet].
 */
@Composable
fun StudioActiveStateControlsCard(
    token: StudioToken,
    hasEffectivePill: Boolean,
    effectivePillSpec: PillSpec,
    showSimulateToggle: Boolean = true,
    onUpdateToken: (StudioToken) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val colors = LocalFreedomColors.current
    var showIndicatorDropdown by remember { mutableStateOf(false) }
    var showPillColorPicker by remember { mutableStateOf(false) }
    var showIconColorPicker by remember { mutableStateOf(false) }

    val resolvedPillColor = StudioActiveStateResolver.resolvePillActiveColor(
        spec = effectivePillSpec,
        token = token,
        themeAccent = colors.playerAccent
    )
    val masterPillColor = StudioActiveStateResolver.resolvePillActiveColor(
        spec = effectivePillSpec,
        token = null,
        themeAccent = colors.playerAccent
    )
    val resolvedGlowEnabled = hasEffectivePill && StudioActiveStateResolver.resolvePillGlowEnabled(
        spec = effectivePillSpec,
        token = token
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioDesignTokens.Surface2)
            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Optional Live Simulation Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = "ACTIVE STATE",
                style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (showSimulateToggle) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicText(
                        text = "Simulate Active:",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp),
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (token.isSimulatingActive) StudioDesignTokens.AccentAmber.copy(alpha = 0.22f) else StudioDesignTokens.Surface3)
                            .border(1.dp, if (token.isSimulatingActive) StudioDesignTokens.AccentAmber else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                            .clickable {
                                onUpdateToken(token.copy(isSimulatingActive = !token.isSimulatingActive))
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = if (token.isSimulatingActive) "ON" else "OFF",
                            style = TextStyle(
                                color = if (token.isSimulatingActive) StudioDesignTokens.AccentAmber else StudioDesignTokens.InkSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 1. Pill Container Illumination Override (only when button has a pill container)
        if (hasEffectivePill) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val followLabel = if (effectivePillSpec.activeGlowEnabled) "Follow Pill (ON)" else "Follow Pill (OFF)"
                BasicText(
                    text = "PILL ILLUMINATION",
                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        StudioPillGlowOverride.INHERIT to followLabel,
                        StudioPillGlowOverride.ON to "Glow ON",
                        StudioPillGlowOverride.OFF to "Glow OFF"
                    ).forEach { (overrideKey, label) ->
                        val isSelected = token.pillGlowOverride == overrideKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                .clickable {
                                    onUpdateToken(token.copy(pillGlowOverride = overrideKey))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = label,
                                style = TextStyle(
                                    color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (resolvedGlowEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText(
                        text = "PILL GLOW COLOR",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    val pillColorChoices = listOf(
                        null to ("Follow Pill" to masterPillColor),
                        StudioActiveColorMode.THEME_ACCENT to ("Theme Accent" to colors.playerAccent),
                        StudioActiveColorMode.ICE_BLUE to ("Ice Blue" to StudioActiveStateResolver.ICE_BLUE),
                        StudioActiveColorMode.WHITE to ("White" to Color.White),
                        StudioActiveColorMode.AMBER to ("Amber" to StudioActiveStateResolver.AMBER),
                        StudioActiveColorMode.RED to ("Signal Red" to StudioActiveStateResolver.SIGNAL_RED),
                        StudioActiveColorMode.CUSTOM to (
                            "Custom..." to StudioActiveStateResolver.parseHexColor(token.pillActiveColorHex, resolvedPillColor)
                        )
                    )
                    ActiveColorSwatchStrip(
                        choices = pillColorChoices,
                        selectedKey = token.pillActiveColorMode,
                        onSelect = { key ->
                            if (key == StudioActiveColorMode.CUSTOM) {
                                showPillColorPicker = true
                            } else {
                                onUpdateToken(token.copy(pillActiveColorMode = key))
                            }
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }
            }
        }

        // 2. Icon Active Indicator Style (always available, inside pills or frameless)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicText(
                text = if (hasEffectivePill) "ICON STYLE INSIDE PILL" else "ICON ACTIVE STYLE",
                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )

            val supportsMorph = StudioActionRegistry.supportsMorphFill(token.canonicalId)
            val indicatorOptions = buildList {
                add(StudioActiveIndicator.NONE to "None (Keep Icon Neutral)")
                if (supportsMorph) {
                    add(StudioActiveIndicator.MORPH_FILL to "Geometric Morph (Fill)")
                }
                add(StudioActiveIndicator.ACCENT_TINT to "Laser Accent Tint")
                add(StudioActiveIndicator.BASE_DASH to "Base Dash (Underline)")
                add(StudioActiveIndicator.CORNER_DOT to "Corner Accent Dot")
                add(StudioActiveIndicator.HALO_RING to if (hasEffectivePill) "Halo Ring (Pill Rim)" else "Halo Ring (Orbit)")
                add(StudioActiveIndicator.INVERT to "High-Contrast Inversion")
            }

            val currentLabel = indicatorOptions.firstOrNull { it.first == token.activeIndicatorStyle }?.second
                ?: if (supportsMorph) "Geometric Morph (Fill)" else "Laser Accent Tint"

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioDesignTokens.Surface3)
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                    .clickable {
                        showIndicatorDropdown = !showIndicatorDropdown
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
                        text = currentLabel,
                        style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    BasicText(
                        text = if (showIndicatorDropdown) "▲" else "▼",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp),
                        maxLines = 1
                    )
                }
            }

            if (showIndicatorDropdown) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioDesignTokens.Surface3)
                        .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    indicatorOptions.forEach { (styleKey, styleTitle) ->
                        val isSelected = token.activeIndicatorStyle == styleKey
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f) else Color.Transparent)
                                .clickable {
                                    onUpdateToken(token.copy(activeIndicatorStyle = styleKey))
                                    showIndicatorDropdown = false
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            BasicText(
                                text = styleTitle,
                                style = TextStyle(
                                    color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                    fontSize = 11.5.sp,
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

        // 3. Icon Active Indicator Color (shown whenever an icon indicator is selected)
        if (token.activeIndicatorStyle != StudioActiveIndicator.NONE) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicText(
                    text = "ICON INDICATOR COLOR",
                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                val iconColorChoices = buildList {
                    if (hasEffectivePill) {
                        add(StudioActiveColorMode.FOLLOW_PILL to ("Follow Pill" to resolvedPillColor))
                    }
                    add("accent" to ("Theme Accent" to colors.playerAccent))
                    add("white" to ("White" to Color.White))
                    add("amber" to ("Amber" to StudioActiveStateResolver.AMBER))
                    add("red" to ("Signal Red" to StudioActiveStateResolver.SIGNAL_RED))
                    add(
                        StudioActiveColorMode.CUSTOM to (
                            "Custom..." to StudioActiveStateResolver.parseHexColor(token.activeIndicatorColorHex, colors.playerAccent)
                        )
                    )
                }
                val normalizedSelected = if (token.activeIndicatorColor == StudioActiveColorMode.THEME_ACCENT) {
                    "accent"
                } else {
                    token.activeIndicatorColor
                }
                ActiveColorSwatchStrip(
                    choices = iconColorChoices,
                    selectedKey = normalizedSelected,
                    onSelect = { key ->
                        if (key == StudioActiveColorMode.CUSTOM) {
                            showIconColorPicker = true
                        } else {
                            onUpdateToken(token.copy(activeIndicatorColor = key))
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )
            }
        }
    }

    if (showPillColorPicker) {
        val currentHex = token.pillActiveColorHex?.takeIf { it.isNotBlank() }
            ?: String.format("#%06X", (0xFFFFFF and resolvedPillColor.toArgb()))
        MaterialColorPickerDialog(
            title = "Button Pill Glow Color",
            subtitle = "Override active pill illumination color for this button.",
            initialHex = currentHex,
            defaultColor = masterPillColor,
            previewMode = ColorPickerPreviewMode.ACCENT,
            onColorSelected = { hexStr ->
                onUpdateToken(
                    token.copy(
                        pillActiveColorMode = StudioActiveColorMode.CUSTOM,
                        pillActiveColorHex = hexStr
                    )
                )
                showPillColorPicker = false
            },
            onDismiss = { showPillColorPicker = false }
        )
    }

    if (showIconColorPicker) {
        val currentIconColor = StudioActiveStateResolver.resolveColor(
            mode = token.activeIndicatorColor,
            customHex = token.activeIndicatorColorHex,
            themeAccent = colors.playerAccent,
            pillColor = resolvedPillColor
        )
        val currentHex = token.activeIndicatorColorHex?.takeIf { it.isNotBlank() }
            ?: String.format("#%06X", (0xFFFFFF and currentIconColor.toArgb()))
        MaterialColorPickerDialog(
            title = "Icon Indicator Color",
            subtitle = "Choose custom active color for this icon indicator.",
            initialHex = currentHex,
            defaultColor = colors.playerAccent,
            previewMode = ColorPickerPreviewMode.ACCENT,
            onColorSelected = { hexStr ->
                onUpdateToken(
                    token.copy(
                        activeIndicatorColor = StudioActiveColorMode.CUSTOM,
                        activeIndicatorColorHex = hexStr
                    )
                )
                showIconColorPicker = false
            },
            onDismiss = { showIconColorPicker = false }
        )
    }
}

@Composable
private fun <T> ActiveColorSwatchStrip(
    choices: List<Pair<T, Pair<String, Color>>>,
    selectedKey: T,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        choices.forEach { (key, labelAndColor) ->
            val (label, swatchColor) = labelAndColor
            val isSelected = selectedKey == key
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.18f) else StudioDesignTokens.Surface3)
                    .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                    .clickable { onSelect(key) }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(0.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    )
                    BasicText(
                        text = label,
                        style = TextStyle(
                            color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                            fontSize = 10.sp,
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

