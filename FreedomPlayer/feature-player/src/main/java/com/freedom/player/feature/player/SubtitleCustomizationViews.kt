package com.freedom.player.feature.player

import com.freedom.player.core.ui.components.touchTarget

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.ui.LocalFreedomColors
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.launch
import kotlin.math.roundToInt


/**
 * Subtitles Customization Sub-Page (Screenshots 5, 6, 7 Parity).
 */
@Composable
internal fun SubtitleCustomizationMenu(
    onBack: () -> Unit,
    fontSize: Float,
    onFontSizeChange: (Float) -> Unit,
    scale: Int,
    onScaleChange: (Int) -> Unit,
    subPosition: Int,
    onSubPositionChange: (Int) -> Unit,
    bottomMargin: Int,
    onBottomMarginChange: (Int) -> Unit,
    isBold: Boolean,
    onBoldChange: (Boolean) -> Unit,
    colorHex: String,
    onColorHexChange: (String) -> Unit,
    borderEnabled: Boolean,
    onBorderEnabledChange: (Boolean) -> Unit,
    borderSize: Int,
    onBorderSizeChange: (Int) -> Unit,
    backgroundOpacity: Int = 0,
    onBackgroundOpacityChange: (Int) -> Unit = {},
    boxStyle: String = SubtitleStyleEngine.BOX_STYLE_PILL,
    onBoxStyleChange: (String) -> Unit = {},
    pillRadiusPercent: Int = 20,
    onPillRadiusPercentChange: (Int) -> Unit = {},
    assOverride: String = "force",
    onAssOverrideChange: (String) -> Unit = {},
    alignment: String,
    onAlignmentChange: (String) -> Unit,
    fitSubtitles: Boolean,
    onFitSubtitlesChange: (Boolean) -> Unit,
    liftSubtitlesAboveControls: Boolean = true,
    onLiftSubtitlesAboveControlsChange: (Boolean) -> Unit = {},
    liftMode: String = SubtitleStyleEngine.LIFT_MODE_AUTO,
    onLiftModeChange: (String) -> Unit = {},
    manualLiftAmount: Int = 60,
    onManualLiftAmountChange: (Int) -> Unit = {},
    shadowEnabled: Boolean,
    onShadowEnabledChange: (Boolean) -> Unit,
    advancedExpanded: Boolean,
    onAdvancedToggle: () -> Unit,
    scrollable: Boolean = true,
    showHeader: Boolean = true
) {
    val colors = LocalFreedomColors.current

    val colModifier = if (scrollable) {
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    } else {
        Modifier.fillMaxWidth()
    }

    Column(
        modifier = colModifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (showHeader) {
            // Header with Back Arrow
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onBack() }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BasicText(
                    "←",
                    style = TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                )
                BasicText(
                    "Subtitles Customization",
                    style = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                )
            }
        }

        // Section 1: Layout
        SectionHeader("Layout")

        // Alignment Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText("Alignment", style = TextStyle(color = Color.White, fontSize = 14.sp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Left", "Center", "Right").forEach { alignOpt ->
                    val isSelected = alignment == alignOpt
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) colors.accent else Color.White.copy(alpha = 0.12f))
                            .clickable { onAlignmentChange(alignOpt) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        BasicText(
                            alignOpt,
                            style = TextStyle(
                                color = if (isSelected) Color.Black else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                    }
                }
            }
        }

        // Vertical Position Slider (0..100%, 100% = Bottom Most)
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText("Vertical position", style = TextStyle(color = Color.White, fontSize = 14.sp))
                val posLabel = when (subPosition) {
                    100 -> "100% (Bottom)"
                    50 -> "50% (Center)"
                    0 -> "0% (Top)"
                    else -> "${subPosition}%"
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onSubPositionChange((subPosition - 5).coerceIn(0, 100)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("–", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                    BasicText(posLabel, style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onSubPositionChange((subPosition + 5).coerceIn(0, 100)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("+", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            SimpleSlider(
                value = subPosition.toFloat(),
                range = 0f..100f,
                onValueChange = { onSubPositionChange(it.roundToInt()) }
            )
        }

        // Bottom Margins Slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText("Bottom margins", style = TextStyle(color = Color.White, fontSize = 14.sp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onBottomMarginChange((bottomMargin - 5).coerceIn(0, 150)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("–", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                    BasicText("${bottomMargin}px", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onBottomMarginChange((bottomMargin + 5).coerceIn(0, 150)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("+", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            SimpleSlider(
                value = bottomMargin.toFloat(),
                range = 0f..150f,
                onValueChange = { onBottomMarginChange(it.roundToInt()) }
            )
        }

        // Fit subtitles into video size
        CheckboxRow(
            text = "Fit subtitles into video size",
            checked = fitSubtitles,
            onCheckedChange = onFitSubtitlesChange
        )

        // Lift subtitles above controls when visible
        CheckboxRow(
            text = "Lift subtitles above controls when visible",
            checked = liftSubtitlesAboveControls,
            onCheckedChange = onLiftSubtitlesAboveControlsChange
        )

        if (liftSubtitlesAboveControls) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText("Jump mode", style = TextStyle(color = Color.White, fontSize = 13.5.sp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            SubtitleStyleEngine.LIFT_MODE_AUTO to "Auto",
                            SubtitleStyleEngine.LIFT_MODE_MANUAL to "Manual"
                        ).forEach { (modeKey, label) ->
                            val isSelected = liftMode == modeKey
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) colors.accent else Color.White.copy(alpha = 0.12f))
                                    .clickable { onLiftModeChange(modeKey) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                BasicText(
                                    label,
                                    style = TextStyle(
                                        color = if (isSelected) Color.Black else Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                            }
                        }
                    }
                }

                if (liftMode == SubtitleStyleEngine.LIFT_MODE_MANUAL) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText("Jump height", style = TextStyle(color = Color.White, fontSize = 13.5.sp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable { onManualLiftAmountChange((manualLiftAmount - 10).coerceIn(0, 250)) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    BasicText("–", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                                }
                                BasicText("+${manualLiftAmount}px", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable { onManualLiftAmountChange((manualLiftAmount + 10).coerceIn(0, 250)) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    BasicText("+", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        SimpleSlider(
                            value = manualLiftAmount.toFloat(),
                            range = 0f..250f,
                            onValueChange = { onManualLiftAmountChange(it.roundToInt()) }
                        )
                    }
                }
            }
        }

        // Section 2: Text
        SectionHeader("Text")

        // Font Size Slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText("Size", style = TextStyle(color = Color.White, fontSize = 14.sp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onFontSizeChange((fontSize - 2f).coerceIn(16f, 72f)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("–", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                    BasicText("${fontSize.toInt()}", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onFontSizeChange((fontSize + 2f).coerceIn(16f, 72f)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("+", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            SimpleSlider(
                value = fontSize,
                range = 16f..72f,
                onValueChange = onFontSizeChange
            )
        }

        // Scale Slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText("Scale", style = TextStyle(color = Color.White, fontSize = 14.sp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onScaleChange((scale - 5).coerceIn(50, 200)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("–", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                    BasicText("${scale}%", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onScaleChange((scale + 5).coerceIn(50, 200)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("+", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            SimpleSlider(
                value = scale.toFloat(),
                range = 50f..200f,
                onValueChange = { onScaleChange(it.roundToInt()) }
            )
        }

        // Color Swatches & Bold
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText("Color", style = TextStyle(color = Color.White, fontSize = 14.sp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "#FFFFFF" to Color.White,
                    "#FFFF00" to Color(0xFFFFEB3B),
                    "#00FFFF" to Color(0xFF00E5FF),
                    "#76FF03" to Color(0xFF76FF03)
                ).forEach { (hex, col) ->
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .clickable { onColorHexChange(hex) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (colorHex == hex) 2.dp else 1.dp,
                                    color = if (colorHex == hex) colors.accent else Color.DarkGray,
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                CheckboxRow(
                    text = "Bold",
                    checked = isBold,
                    onCheckedChange = onBoldChange
                )
            }
        }

        // Border Toggle & Slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CheckboxRow(
                    text = "Border",
                    checked = borderEnabled,
                    onCheckedChange = onBorderEnabledChange
                )
                if (borderEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { onBorderSizeChange((borderSize - 1).coerceIn(1, 6)) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            BasicText("–", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                        }
                        BasicText("${borderSize * 25}%", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { onBorderSizeChange((borderSize + 1).coerceIn(1, 6)) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            BasicText("+", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
            if (borderEnabled) {
                Spacer(Modifier.height(4.dp))
                SimpleSlider(
                    value = borderSize.toFloat(),
                    range = 1f..6f,
                    onValueChange = { onBorderSizeChange(it.roundToInt()) }
                )
            }
        }

        // Background Box Style (Classic MPV vs Rounded Pill)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText("Box style", style = TextStyle(color = Color.White, fontSize = 14.sp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    SubtitleStyleEngine.BOX_STYLE_CLASSIC to "Classic",
                    SubtitleStyleEngine.BOX_STYLE_PILL to "Rounded Pill"
                ).forEach { (styleKey, label) ->
                    val isSelected = boxStyle == styleKey
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) colors.accent else Color.White.copy(alpha = 0.12f))
                            .clickable { onBoxStyleChange(styleKey) }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        BasicText(
                            label,
                            style = TextStyle(
                                color = if (isSelected) Color.Black else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                    }
                }
            }
        }

        if (boxStyle == SubtitleStyleEngine.BOX_STYLE_PILL) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText("Pill radius", style = TextStyle(color = Color.White, fontSize = 14.sp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { onPillRadiusPercentChange((pillRadiusPercent - 5).coerceIn(0, 50)) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            BasicText("–", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                        }
                        BasicText("${pillRadiusPercent}%", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { onPillRadiusPercentChange((pillRadiusPercent + 5).coerceIn(0, 50)) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            BasicText("+", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                SimpleSlider(
                    value = pillRadiusPercent.toFloat(),
                    range = 0f..50f,
                    onValueChange = { onPillRadiusPercentChange(it.roundToInt()) }
                )
            }
        }

        // Background Box Opacity Slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText("Background box", style = TextStyle(color = Color.White, fontSize = 14.sp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onBackgroundOpacityChange((backgroundOpacity - 10).coerceIn(0, 100)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("–", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                    BasicText("${backgroundOpacity}%", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onBackgroundOpacityChange((backgroundOpacity + 10).coerceIn(0, 100)) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText("+", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            SimpleSlider(
                value = backgroundOpacity.toFloat(),
                range = 0f..100f,
                onValueChange = { onBackgroundOpacityChange(it.roundToInt()) }
            )
        }

        // Section 3: Advanced
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .clickable { onAdvancedToggle() }
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader("Advanced")
            BasicText(
                if (advancedExpanded) "▲" else "▼",
                style = TextStyle(color = colors.accent, fontSize = 12.sp)
            )
        }

        if (advancedExpanded) {
            CheckboxRow(
                text = "Shadow",
                checked = shadowEnabled,
                onCheckedChange = onShadowEnabledChange
            )
            Spacer(Modifier.height(8.dp))
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                BasicText("Override Subtitle Styles (ASS)", style = TextStyle(color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium))
                Spacer(Modifier.height(2.dp))
                BasicText("Control styling and positioning in embedded .ass/.ssa files", style = TextStyle(color = Color.White.copy(alpha = 0.5f), fontSize = 11.5.sp))
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val assModes = listOf("force" to "Force", "strip" to "Strip", "no" to "Preserve")
                    assModes.forEach { (mode, label) ->
                        val isSelected = assOverride == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) colors.accent else Color.White.copy(alpha = 0.08f))
                                .clickable { onAssOverrideChange(mode) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                label,
                                style = TextStyle(
                                    color = if (isSelected) Color.Black else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}


// -------------------------------------------------------------------------------------------------
// IN-PANEL SUBTITLE CUSTOMIZATION PAGE (UNIFIED SLIDING SUITE)
// -------------------------------------------------------------------------------------------------
@Composable
fun SubtitleCustomizationMenuPage(
    state: PlayerState
) {
    val settings = state.effectiveSettings
    var advancedExpanded by remember { mutableStateOf(false) }

    val alignmentLabel = when (settings.subtitleAlignment.lowercase()) {
        "left" -> "Left"
        "right" -> "Right"
        else -> "Center"
    }

    SubtitleCustomizationMenu(
        onBack = {},
        fontSize = settings.subtitleFontSize.toFloat(),
        onFontSizeChange = { size ->
            state.updateSubtitleSettings { it.copy(subtitleFontSize = size.roundToInt().coerceIn(16, 72)) }
        },
        scale = (settings.subtitleScale * 100f).roundToInt(),
        onScaleChange = { sc ->
            state.updateSubtitleSettings { it.copy(subtitleScale = (sc / 100f).coerceIn(0.5f, 2.0f)) }
        },
        subPosition = settings.subtitlePosition,
        onSubPositionChange = { pos ->
            state.updateSubtitleSettings { it.copy(subtitlePosition = pos.coerceIn(0, 100)) }
        },
        bottomMargin = settings.subtitleMarginY,
        onBottomMarginChange = { margin ->
            state.updateSubtitleSettings { it.copy(subtitleMarginY = margin.coerceIn(0, 150)) }
        },
        isBold = settings.subtitleBold,
        onBoldChange = { bold ->
            state.updateSubtitleSettings { it.copy(subtitleBold = bold) }
        },
        colorHex = settings.subtitleTextColor,
        onColorHexChange = { hex ->
            state.updateSubtitleSettings { it.copy(subtitleTextColor = hex) }
        },
        borderEnabled = settings.subtitleBorderEnabled,
        onBorderEnabledChange = { en ->
            state.updateSubtitleSettings { it.copy(subtitleBorderEnabled = en) }
        },
        borderSize = settings.subtitleBorderSize,
        onBorderSizeChange = { bs ->
            state.updateSubtitleSettings { it.copy(subtitleBorderSize = bs.coerceIn(1, 6)) }
        },
        backgroundOpacity = settings.subtitleBackgroundOpacity,
        onBackgroundOpacityChange = { op ->
            state.updateSubtitleSettings { it.copy(subtitleBackgroundOpacity = op.coerceIn(0, 100)) }
        },
        boxStyle = settings.subtitleBoxStyle,
        onBoxStyleChange = { style ->
            state.updateSubtitleSettings { cur ->
                val nextOpacity = if (style == SubtitleStyleEngine.BOX_STYLE_PILL && cur.subtitleBackgroundOpacity == 0) 32 else cur.subtitleBackgroundOpacity
                cur.copy(subtitleBoxStyle = style, subtitleBackgroundOpacity = nextOpacity)
            }
        },
        pillRadiusPercent = settings.subtitlePillRadiusPercent,
        onPillRadiusPercentChange = { radius ->
            state.updateSubtitleSettings { it.copy(subtitlePillRadiusPercent = radius.coerceIn(0, 50)) }
        },
        assOverride = settings.subtitleAssOverride,
        onAssOverrideChange = { mode ->
            state.updateSubtitleSettings { it.copy(subtitleAssOverride = mode) }
        },
        alignment = alignmentLabel,
        onAlignmentChange = { align ->
            state.updateSubtitleSettings { it.copy(subtitleAlignment = align.lowercase()) }
        },
        fitSubtitles = settings.subtitleFitToVideo,
        onFitSubtitlesChange = { fit ->
            state.updateSubtitleSettings { it.copy(subtitleFitToVideo = fit) }
        },
        liftSubtitlesAboveControls = settings.liftSubtitlesAboveControls,
        onLiftSubtitlesAboveControlsChange = { lift ->
            state.updateSubtitleSettings { it.copy(liftSubtitlesAboveControls = lift) }
        },
        liftMode = settings.subtitleLiftMode,
        onLiftModeChange = { mode ->
            state.updateSubtitleSettings { it.copy(subtitleLiftMode = mode) }
        },
        manualLiftAmount = settings.subtitleManualLiftAmount,
        onManualLiftAmountChange = { amount ->
            state.updateSubtitleSettings { it.copy(subtitleManualLiftAmount = amount.coerceIn(0, 250)) }
        },
        shadowEnabled = settings.subtitleShadowEnabled,
        onShadowEnabledChange = { sh ->
            state.updateSubtitleSettings { it.copy(subtitleShadowEnabled = sh) }
        },
        advancedExpanded = advancedExpanded,
        onAdvancedToggle = { advancedExpanded = !advancedExpanded },
        scrollable = false,
        showHeader = false
    )
}

