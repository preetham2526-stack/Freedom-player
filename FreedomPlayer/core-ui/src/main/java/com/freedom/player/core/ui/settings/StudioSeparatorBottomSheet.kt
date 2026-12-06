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
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.ui.LocalFreedomColors

/**
 * Ergonomic Bottom Sheet for configuring a Hairline Separator token in Layout Studio.
 *
 * Features:
 * - Anchored bottom sheet: keeps live upper video preview canvas completely unobstructed.
 * - Live update dispatch: every change reflects immediately on the live preview.
 * - Height: Range 8 dp to 48 dp with steppers, slider, and quick presets.
 * - Thickness: Steppers and chips (1.0 dp, 1.5 dp, 2.0 dp, 3.0 dp, 4.0 dp).
 * - Opacity: Range 10% to 100% with steppers, slider, and quick presets.
 * - Color Mode: Segmented control (Pure White, Theme Accent, Muted Gray).
 * - Reset to defaults in overflow menu [ ⋮ ].
 * - Revertable [ ✕ Cancel ] and [ ✓ Save ] guarantees.
 */
@Composable
internal fun StudioSeparatorBottomSheet(
    token: StudioToken,
    onUpdate: (StudioToken) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)
    val colors = LocalFreedomColors.current
    val initialToken = remember { token }
    var currentToken by remember { mutableStateOf(token) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    fun applyTokenChange(updated: StudioToken) {
        currentToken = updated
        onUpdate(updated)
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
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(StudioDesignTokens.Surface1)
                    .border(
                        StudioDesignTokens.HairlineStroke,
                        StudioDesignTokens.BorderHairline,
                        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    )
                    .clickable(enabled = false) {}
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Drag Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .background(StudioDesignTokens.HairlineStrong, CircleShape)
                )

                // 2. Header Row: [ │ ] Badge + Title + Overflow [ ⋮ ] + Close [ ✕ ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Badge: Hairline vertical stroke icon
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.18f))
                                .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(13.dp)
                                    .background(StudioDesignTokens.AccentPrimary, RoundedCornerShape(1.dp))
                            )
                        }

                        BasicText(
                            "Hairline Separator",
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
                            "Reset to defaults (24dp, 1.5dp, 35% white)",
                            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.5.sp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(StudioDesignTokens.Surface4)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                .clickable {
                                    val resetToken = currentToken.copy(
                                        separatorHeightDp = 24f,
                                        separatorWidthDp = 1.5f,
                                        separatorAlpha = 0.35f,
                                        separatorColorMode = "white"
                                    )
                                    applyTokenChange(resetToken)
                                    showOverflowMenu = false
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "Reset",
                                style = TextStyle(
                                    color = StudioDesignTokens.AccentDanger,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // Scrollable control content container
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // SECTION 1: HEIGHT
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
                            BasicText(
                                "HEIGHT",
                                style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BasicText(
                                    "${currentToken.separatorHeightDp.toInt()} dp",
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
                                            val next = (currentToken.separatorHeightDp - 1f).coerceIn(8f, 48f)
                                            applyTokenChange(currentToken.copy(separatorHeightDp = next))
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
                                            val next = (currentToken.separatorHeightDp + 1f).coerceIn(8f, 48f)
                                            applyTokenChange(currentToken.copy(separatorHeightDp = next))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        // Height Slider
                        StudioSliderTrack(
                            value = currentToken.separatorHeightDp.coerceIn(8f, 48f),
                            range = 8f..48f,
                            step = 1f,
                            activeColor = StudioDesignTokens.AccentPrimary,
                            enabled = true,
                            onValueChange = { stepped ->
                                applyTokenChange(currentToken.copy(separatorHeightDp = stepped))
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                        )

                        // Height Quick Presets Row
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(12f, 16f, 20f, 24f, 32f, 40f, 48f).forEach { preset ->
                                val isSelected = Math.abs(currentToken.separatorHeightDp - preset) < 0.5f
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                        .border(0.75.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                        .clickable {
                                            applyTokenChange(currentToken.copy(separatorHeightDp = preset))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        "${preset.toInt()} dp" + if (preset == 24f) " •" else "",
                                        style = TextStyle(
                                            color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // SECTION 2: THICKNESS (WIDTH)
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
                            BasicText(
                                "THICKNESS",
                                style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                            BasicText(
                                "${currentToken.separatorWidthDp} dp",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        // Thickness Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1.0f, 1.5f, 2.0f, 3.0f, 4.0f).forEach { thickness ->
                                val isSelected = Math.abs(currentToken.separatorWidthDp - thickness) < 0.1f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                        .border(0.75.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                        .clickable {
                                            applyTokenChange(currentToken.copy(separatorWidthDp = thickness))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        "$thickness dp",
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

                    // SECTION 3: OPACITY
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
                            BasicText(
                                "OPACITY",
                                style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BasicText(
                                    "${(currentToken.separatorAlpha * 100).toInt()}%",
                                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                )

                                // Micro Stepper [-5%]
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(StudioDesignTokens.Surface4)
                                        .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                                        .clickable {
                                            val next = (currentToken.separatorAlpha - 0.05f).coerceIn(0.10f, 1.0f)
                                            applyTokenChange(currentToken.copy(separatorAlpha = next))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("-", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                                }

                                // Micro Stepper [+5%]
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(StudioDesignTokens.Surface4)
                                        .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                                        .clickable {
                                            val next = (currentToken.separatorAlpha + 0.05f).coerceIn(0.10f, 1.0f)
                                            applyTokenChange(currentToken.copy(separatorAlpha = next))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        // Opacity Slider
                        StudioSliderTrack(
                            value = currentToken.separatorAlpha.coerceIn(0.10f, 1.0f),
                            range = 0.10f..1.0f,
                            step = 0.05f,
                            activeColor = StudioDesignTokens.AccentPrimary,
                            enabled = true,
                            onValueChange = { stepped ->
                                applyTokenChange(currentToken.copy(separatorAlpha = stepped))
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                        )

                        // Opacity Presets Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                0.20f to "20% Subtle",
                                0.35f to "35% Default",
                                0.60f to "60% Medium",
                                1.00f to "100% Solid"
                            ).forEach { (alphaVal, label) ->
                                val isSelected = Math.abs(currentToken.separatorAlpha - alphaVal) < 0.04f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                        .border(0.75.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                        .clickable {
                                            applyTokenChange(currentToken.copy(separatorAlpha = alphaVal))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // SECTION 4: COLOR MODE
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
                            "COLOR",
                            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "white" to "Pure White",
                                "accent" to "Theme Accent",
                                "muted" to "Muted Gray"
                            ).forEach { (modeKey, modeTitle) ->
                                val isSelected = currentToken.separatorColorMode == modeKey
                                val swatchColor = when (modeKey) {
                                    "accent" -> colors.accent
                                    "muted" -> StudioDesignTokens.InkMuted
                                    else -> Color.White
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.18f) else StudioDesignTokens.Surface3)
                                        .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            applyTokenChange(currentToken.copy(separatorColorMode = modeKey))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(0.5.dp, StudioDesignTokens.Hairline, CircleShape)
                                        )
                                        BasicText(
                                            modeTitle,
                                            style = TextStyle(
                                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Bottom Action Buttons: [ ✕ Cancel ] vs [ ✓ Save ]
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Revert / Cancel Button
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
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✕ Cancel", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                    }

                    // Save / Apply Button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.AccentPrimary)
                            .clickable {
                                onUpdate(currentToken)
                                onDismiss()
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✓ Save", style = TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}
