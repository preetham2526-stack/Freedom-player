package com.freedom.player.core.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.ui.components.PlayerShadowTokens
import com.freedom.player.core.ui.components.touchTarget

/**
 * Dedicated Atmosphere & Contrast Dialog for High-Key Glare Protection.
 *
 * Provides:
 * 1. Live Split-Scene Stage: 50% dark video / 50% daylight white glare previewing text & bare icons in real time.
 * 2. Text Drop Shadow Toggle: YouTube-style downward micro-shadow for video title, timestamps, and chapter labels.
 * 3. Icon & Glyph Silhouette Shadow Toggle: 1.2dp downward 70% black silhouette underlay for frameless icons.
 * 4. Master Reset & Save Actions: Synchronously updates the Studio layout configuration.
 */
@Composable
fun StudioAtmosphereContrastDialog(
    config: StudioLayoutConfig,
    onApply: (enableTextShadow: Boolean, enableIconShadow: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)

    var textShadowState by remember { mutableStateOf(config.enableTextShadow) }
    var iconShadowState by remember { mutableStateOf(config.enableIconShadow) }

    val isAnyActive = textShadowState || iconShadowState

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.70f))
                .clickable { onDismiss() },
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BasicText(
                                "ATMOSPHERE & CONTRAST",
                                style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isAnyActive) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                BasicText(
                                    if (isAnyActive) "ACTIVE" else "OFF",
                                    style = TextStyle(
                                        color = if (isAnyActive) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        BasicText(
                            "Micro-contrast grounding for text and icons against high-key video glare",
                            style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 11.5.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface3)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✕", style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }
                }

                // Scrollable Content Deck
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Live Split-Scene Stage Preview
                    AtmosphereSplitStagePreview(
                        textShadow = textShadowState,
                        iconShadow = iconShadowState
                    )

                    // 2. Text Drop Shadow Control Card
                    AtmosphereToggleCard(
                        title = "Text Drop Shadow",
                        subtitle = "YouTube-style downward micro shadow for floating titles, timestamps, and chapter labels.",
                        isActive = textShadowState,
                        onToggle = {
                            textShadowState = !textShadowState
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )

                    // 3. Icon & Glyph Silhouette Shadow Control Card
                    AtmosphereToggleCard(
                        title = "Icon & Glyph Silhouette Shadow",
                        subtitle = "1.2dp downward grounding silhouette underlay for frameless floating action icons and chapter glyphs.",
                        isActive = iconShadowState,
                        onToggle = {
                            iconShadowState = !iconShadowState
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    )
                }

                // Sticky Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Reset to Defaults
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .touchTarget(minHeight = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioDesignTokens.Surface3)
                            .clickable {
                                textShadowState = true
                                iconShadowState = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Reset Defaults",
                            style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                    }

                    // Apply & Save
                    Box(
                        modifier = Modifier
                            .weight(1.4f)
                            .touchTarget(minHeight = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioDesignTokens.AccentPrimary)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onApply(textShadowState, iconShadowState)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Save Atmosphere",
                            style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Split-scene preview card showing text and bare glyph rendering over 50% dark video and 50% daylight glare.
 */
@Composable
private fun AtmosphereSplitStagePreview(
    textShadow: Boolean,
    iconShadow: Boolean
) {
    val activeShadow = if (textShadow) PlayerShadowTokens.TextShadow else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, StudioDesignTokens.BorderHairline, RoundedCornerShape(14.dp))
            .background(Color(0xFF0F1115))
    ) {
        // Stage Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
        ) {
            // Split Background: Left Dark / Right Daylight Glare
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color(0xFF111418))
                        .padding(8.dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    BasicText(
                        "DARK SCENE",
                        style = TextStyle(color = Color.White.copy(alpha = 0.35f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color(0xFFF3F5F9))
                        .padding(8.dp),
                    contentAlignment = Alignment.TopEnd
                ) {
                    BasicText(
                        "DAYLIGHT WHITE",
                        style = TextStyle(color = Color.Black.copy(alpha = 0.40f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            // Floating Target Showcase (Centered Across Seam)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Row 1: Floating Video Title
                BasicText(
                    text = "High Contrast Video Title — 4K HDR",
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = activeShadow
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Row 2: Floating Action Items & Timestamp
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Bare Action Glyph: Play
                    AtmosphereSampleGlyph(
                        text = "▶",
                        iconShadow = iconShadow
                    )

                    // Bare Timestamp
                    BasicText(
                        text = "01:24 / 18:45",
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            shadow = activeShadow
                        )
                    )

                    // Bare Action Glyph: Settings
                    AtmosphereSampleGlyph(
                        text = "⚙",
                        iconShadow = iconShadow
                    )
                }
            }
        }

        // Explanatory Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioDesignTokens.Surface2)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            BasicText(
                text = if (textShadow && iconShadow) {
                    "✓ Micro-shadows active: Clean readability on both night and high-glare scenes."
                } else if (textShadow) {
                    "Text shadow active. Bare icons may wash out on bright scenes."
                } else if (iconShadow) {
                    "Icon shadow active. Text may wash out on bright scenes."
                } else {
                    "⚠ Shadows disabled: High glare risk on bright video scenes."
                },
                style = TextStyle(
                    color = if (textShadow || iconShadow) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Sample glyph with downward silhouette underlay simulation.
 */
@Composable
private fun AtmosphereSampleGlyph(
    text: String,
    iconShadow: Boolean
) {
    Box(contentAlignment = Alignment.Center) {
        if (iconShadow) {
            // Layer 1: Downward 1.2dp 70% black silhouette underlay
            BasicText(
                text = text,
                style = TextStyle(
                    color = Color.Black.copy(alpha = 0.70f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.offset(x = 0.dp, y = 1.2.dp)
            )
        }
        // Layer 2: Foreground crisp white glyph
        BasicText(
            text = text,
            style = TextStyle(
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

/**
 * Standardized Atmosphere ON/OFF Toggle Card.
 */
@Composable
private fun AtmosphereToggleCard(
    title: String,
    subtitle: String,
    isActive: Boolean,
    onToggle: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioDesignTokens.Surface2)
            .border(1.dp, StudioDesignTokens.HairlineStrong, RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    title,
                    style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BasicText(
                    subtitle,
                    style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 10.5.sp)
                )
            }

            Spacer(Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .touchTarget(minHeight = 44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isActive) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                    .border(
                        1.dp,
                        if (isActive) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { onToggle() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    if (isActive) "ON" else "OFF",
                    style = TextStyle(
                        color = if (isActive) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}
