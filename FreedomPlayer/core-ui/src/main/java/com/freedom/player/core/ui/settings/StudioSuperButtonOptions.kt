package com.freedom.player.core.ui.settings

import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.StudioActionOption
import com.freedom.player.core.data.StudioActionRegistry
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.ui.components.SuperButtonReticleIcon

/**
 * Super Button Appearance Settings:
 * Allows configuring the Phosphor reticle icon glyph (Crosshair, Target, Cardinal)
 * and stroke weight density (Thin, Light, Regular, Bold, Fill).
 */
@Composable
fun StudioSuperButtonGlyphSection(
    currentToken: StudioToken,
    iconSet: String = com.freedom.player.core.data.StudioIconSet.MATERIAL_3,
    onTokenChange: (StudioToken) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(StudioDesignTokens.Surface2)
            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BasicText(
            "RETICLE ICON GLYPH",
            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        )

        // 1. Icon Glyphs: Auto (Master), Reticle (Hand-drawn Canvas), Crosshair, Target, Cardinal
        val glyphOptions = listOf(
            Triple("default", "Auto", "Follows Master Icon Style"),
            Triple("reticle", "Reticle", "Hand-drawn tactical diamond & chevrons"),
            Triple("crosshair", "Crosshair", "Phosphor crosshair sight"),
            Triple("target", "Target", "Concentric bullseye target"),
            Triple("arrows_cardinal", "Cardinal", "Four-way directional arrows")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            glyphOptions.forEach { (glyphId, label, _) ->
                val isAuto = currentToken.iconVariant.isNullOrBlank() || currentToken.iconVariant == "default"
                val isReticle = currentToken.iconVariant == "reticle" || currentToken.iconVariant == "canvas"
                val isSelected = when (glyphId) {
                    "default" -> isAuto
                    "reticle" -> isReticle
                    else -> currentToken.iconVariant == glyphId
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f) else StudioDesignTokens.Surface3)
                        .border(
                            if (isSelected) 1.5.dp else 0.75.dp,
                            if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            onTokenChange(currentToken.copy(iconVariant = if (glyphId == "default") null else glyphId))
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (glyphId == "reticle") {
                            val stroke = when (currentToken.iconWeight?.lowercase()) {
                                "thin" -> 1.4f
                                "light" -> 1.8f
                                "bold" -> 3.2f
                                "fill" -> 3.8f
                                else -> 2.4f
                            }
                            SuperButtonReticleIcon(
                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                                thickness = stroke,
                                iconSize = 24.dp
                            )
                        } else {
                            val previewRes = if (glyphId == "default") {
                                StudioIconVariants.resolveDrawable(
                                    StudioToken(id = "super_button", iconWeight = currentToken.iconWeight),
                                    iconSet
                                )
                            } else {
                                StudioIconVariants.resolveSuperButtonDrawable(glyphId, currentToken.iconWeight)
                            }
                            Image(
                                painter = painterResource(previewRes),
                                contentDescription = label,
                                colorFilter = ColorFilter.tint(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        BasicText(
                            label,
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

        // 2. Stroke Weight Selector: Thin, Light, Regular, Bold, Fill
        BasicText(
            "STROKE WEIGHT / DENSITY",
            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        )

        val weightOptions = listOf(
            "thin" to "Thin",
            "light" to "Light",
            "regular" to "Regular",
            "bold" to "Bold",
            "fill" to "Fill"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isHandDrawn = currentToken.iconVariant == "reticle" || currentToken.iconVariant == "canvas"
            weightOptions.forEach { (weightKey, weightLabel) ->
                val isSelected = (currentToken.iconWeight.isNullOrBlank() && weightKey == "regular") || currentToken.iconWeight == weightKey

                Box(
                    modifier = Modifier
                        .widthIn(min = 60.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                        .border(
                            if (isSelected) 1.25.dp else 0.75.dp,
                            if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable {
                            onTokenChange(currentToken.copy(iconWeight = weightKey))
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isHandDrawn) {
                            val stroke = when (weightKey) {
                                "thin" -> 1.4f
                                "light" -> 1.8f
                                "bold" -> 3.2f
                                "fill" -> 3.8f
                                else -> 2.4f
                            }
                            SuperButtonReticleIcon(
                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                thickness = stroke,
                                iconSize = 14.dp
                            )
                        } else {
                            val previewRes = StudioIconVariants.resolveSuperButtonDrawable(currentToken.iconVariant, weightKey)
                            Image(
                                painter = painterResource(previewRes),
                                contentDescription = weightLabel,
                                colorFilter = ColorFilter.tint(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        BasicText(
                            weightLabel,
                            style = TextStyle(
                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Super Button Gesture Settings:
 * Configures custom actions for Horizontal Swipe (Left/Right),
 * Vertical Swipe Up, and Vertical Swipe Down.
 */
@Composable
fun StudioSuperButtonSwipeGesturesSection(
    currentToken: StudioToken,
    onTokenChange: (StudioToken) -> Unit
) {
    val swipeHorizontalOptions = remember {
        StudioActionRegistry.getSwipeHorizontalActions("super_button")
    }
    val swipeUpOptions = remember {
        StudioActionRegistry.getSwipeUpActions("super_button")
    }
    val swipeDownOptions = remember {
        StudioActionRegistry.getSwipeDownActions("super_button")
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (swipeHorizontalOptions.isNotEmpty()) {
            SuperButtonActionDropdown(
                title = "HORIZONTAL SWIPE (LEFT / RIGHT)",
                options = swipeHorizontalOptions,
                selectedId = currentToken.swipeHorizontalActionId,
                onSelect = { newId -> onTokenChange(currentToken.copy(swipeHorizontalActionId = newId)) }
            )
        }

        if (swipeUpOptions.isNotEmpty()) {
            SuperButtonActionDropdown(
                title = "SWIPE UP ACTION (VERTICAL UP)",
                options = swipeUpOptions,
                selectedId = currentToken.swipeUpActionId,
                onSelect = { newId -> onTokenChange(currentToken.copy(swipeUpActionId = newId)) }
            )
        }

        if (swipeDownOptions.isNotEmpty()) {
            SuperButtonActionDropdown(
                title = "SWIPE DOWN ACTION (VERTICAL DOWN)",
                options = swipeDownOptions,
                selectedId = currentToken.swipeDownActionId,
                onSelect = { newId -> onTokenChange(currentToken.copy(swipeDownActionId = newId)) }
            )
        }
    }
}

@Composable
private fun SuperButtonActionDropdown(
    title: String,
    options: List<StudioActionOption>,
    selectedId: String?,
    onSelect: (String?) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var isExpanded by remember { mutableStateOf(false) }

    val selectedOption = options.find { it.id == selectedId } ?: options.firstOrNull()
    val displayLabel = selectedOption?.label ?: "Default Action"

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
            title,
            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioDesignTokens.Surface3)
                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(12.dp))
                .clickable {
                    isExpanded = !isExpanded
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
                    displayLabel,
                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BasicText(
                    if (isExpanded) "▲" else "▼",
                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp)
                )
            }
        }

        if (isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioDesignTokens.Surface3)
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                options.forEach { opt ->
                    val isSelected = (selectedId == null && opt.id == "default") || selectedId == opt.id
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f) else Color.Transparent)
                            .clickable {
                                onSelect(if (opt.id == "default") null else opt.id)
                                isExpanded = false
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
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (opt.description.isNotBlank()) {
                                BasicText(
                                    opt.description,
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
