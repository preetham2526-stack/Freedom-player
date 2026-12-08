package com.freedom.player.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.settings.StudioDesignTokens
import kotlin.math.roundToInt

/**
 * Harmonized Seekbar Thickness Dialog supporting unified Thin / Medium / Thick presets
 * alongside a continuous fine-tune slider (1.0dp - 14.0dp) and live interactive preview.
 * Synchronized across Main Settings, Studio 3-dots, and Token BottomSheet.
 */
@Composable
fun SeekbarThicknessDialog(
    initialThickness: String,
    style: String = "youtube",
    accentColor: Color = StudioDesignTokens.AccentPrimary,
    pinStyle: String = SeekbarPinDefaults.PIN_STYLE_AUTO,
    pinSizeMode: String = SeekbarPinDefaults.PIN_SIZE_AUTO,
    pinExcitedSizeMode: String = SeekbarPinDefaults.PIN_EXCITED_SIZE_AUTO,
    pinColorMode: String = SeekbarPinDefaults.PIN_COLOR_AUTO,
    themeAccentColor: Color = accentColor,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val isMx = style.lowercase() == "mx"

    // Initial value resolution
    val initialFloat = remember(initialThickness, isMx) {
        val parsed = initialThickness.removePrefix("custom_").toFloatOrNull()
        if (parsed != null) {
            parsed
        } else {
            when (initialThickness.lowercase()) {
                "thin" -> if (isMx) 5.0f else 1.8f
                "thick" -> if (isMx) 11.0f else 7.0f
                else -> if (isMx) 8.0f else 4.0f
            }
        }
    }

    var currentThicknessDp by remember { mutableFloatStateOf(initialFloat) }
    val minDp = if (isMx) 3.0f else 1.0f
    val maxDp = if (isMx) 16.0f else 14.0f

    // Current mode representation for live preview and selection
    val currentModeString = remember(currentThicknessDp, isMx) {
        val rounded = (currentThicknessDp * 10f).roundToInt() / 10f
        when {
            !isMx && rounded == 1.8f -> "thin"
            !isMx && rounded == 4.0f -> "medium"
            !isMx && rounded == 7.0f -> "thick"
            isMx && rounded == 5.0f -> "thin"
            isMx && rounded == 8.0f -> "medium"
            isMx && rounded == 11.0f -> "thick"
            else -> rounded.toString()
        }
    }

    val presets = remember(isMx) {
        if (isMx) {
            listOf(
                Triple("thin", "Thin (5dp)", 5.0f),
                Triple("medium", "Medium (8dp)", 8.0f),
                Triple("thick", "Thick (11dp)", 11.0f)
            )
        } else {
            listOf(
                Triple("thin", "Thin (1.8dp)", 1.8f),
                Triple("medium", "Medium (4dp)", 4.0f),
                Triple("thick", "Thick (7dp)", 7.0f)
            )
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp)
                .wrapContentHeight()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            // Header
            BasicText(
                text = "Progress Bar Thickness",
                style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(4.dp))
            BasicText(
                text = "Choose a unified standard preset or fine-tune with the slider.",
                style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.5.sp, lineHeight = 17.sp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Interactive Preview Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = "LIVE PREVIEW",
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                        BasicText(
                            text = "${(currentThicknessDp * 10f).roundToInt() / 10f} dp",
                            style = TextStyle(color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    FreedomProgressBar(
                        progress = 0.45f,
                        onSeek = {},
                        style = style,
                        thicknessMode = currentModeString,
                        activeColor = accentColor,
                        pinStyle = pinStyle,
                        pinSizeMode = pinSizeMode,
                        pinExcitedSizeMode = pinExcitedSizeMode,
                        pinColorMode = pinColorMode,
                        themeAccentColor = themeAccentColor,
                        chapterBoundaries = listOf(0.25f, 0.70f),
                        bookmarkFractions = listOf(0.38f),
                        barContainerHeight = 36.dp
                    )
                }

                // Presets Segmented Buttons
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText(
                        text = "STANDARD PRESETS",
                        style = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    )

                    val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { (modeKey, label, targetDp) ->
                            val isSelected = currentModeString == modeKey
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) colors.accent else colors.text.copy(alpha = 0.06f))
                                    .border(1.dp, if (isSelected) colors.accent else colors.outlineVariant, RoundedCornerShape(50))
                                    .clickable {
                                        currentThicknessDp = targetDp
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    text = label,
                                    style = TextStyle(
                                        color = if (isSelected) onAccentColor else colors.text,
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

                // Fine-Tune Slider Container
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = "FINE-TUNE CONTINUOUS SLIDER",
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.accent.copy(alpha = 0.16f))
                                .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            BasicText(
                                text = "${(currentThicknessDp * 10f).roundToInt() / 10f} dp",
                                style = TextStyle(color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    // Stepper + Slider Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Minus button
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable {
                                    val next = ((currentThicknessDp - 0.5f) * 10f).roundToInt() / 10f
                                    currentThicknessDp = next.coerceIn(minDp, maxDp)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("–", style = TextStyle(color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                        }

                        // Interactive Slider Track
                        val density = androidx.compose.ui.platform.LocalDensity.current
                        var trackWidthPx by remember { mutableFloatStateOf(0f) }
                        val fraction = ((currentThicknessDp - minDp) / (maxDp - minDp)).coerceIn(0f, 1f)
                        val knobWidthPx = with(density) { 16.dp.toPx() }
                        val knobOffsetDp = with(density) { ((fraction * (trackWidthPx - knobWidthPx)).coerceAtLeast(0f)).toDp() }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .onSizeChanged { trackWidthPx = it.width.toFloat() }
                                .pointerInput(minDp, maxDp) {
                                    detectTapGestures { offset ->
                                        if (trackWidthPx > 0f) {
                                            val f = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                                            val raw = minDp + f * (maxDp - minDp)
                                            currentThicknessDp = ((raw * 10f).roundToInt() / 10f).coerceIn(minDp, maxDp)
                                        }
                                    }
                                }
                                .pointerInput(minDp, maxDp) {
                                    detectDragGestures { change, _ ->
                                        change.consume()
                                        if (trackWidthPx > 0f) {
                                            val f = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                                            val raw = minDp + f * (maxDp - minDp)
                                            currentThicknessDp = ((raw * 10f).roundToInt() / 10f).coerceIn(minDp, maxDp)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            // Inactive track trough
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colors.text.copy(alpha = 0.15f))
                            )
                            // Active track
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction.coerceAtLeast(0.01f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colors.accent)
                            )
                            // Knob
                            Box(
                                modifier = Modifier
                                    .offset(x = knobOffsetDp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent)
                                    .border(2.dp, Color.White, CircleShape)
                            )
                        }

                        // Plus button
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.text.copy(alpha = 0.08f))
                                .clickable {
                                    val next = ((currentThicknessDp + 0.5f) * 10f).roundToInt() / 10f
                                    currentThicknessDp = next.coerceIn(minDp, maxDp)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("+", style = TextStyle(color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Actions Row
            val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Cancel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.text.copy(alpha = 0.08f))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("Cancel", maxLines = 1, style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium))
                }

                // Apply
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .clickable {
                            onSelect(currentModeString)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("Apply", maxLines = 1, style = TextStyle(color = onAccentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
