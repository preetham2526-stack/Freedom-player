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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.StudioActionRegistry
import com.freedom.player.core.data.StudioAlignment
import com.freedom.player.core.data.StudioTextOverflow
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.data.StudioTokenSize
import com.freedom.player.core.data.resolveMaxTextWidthDp
import com.freedom.player.core.data.StudioPillContainerMode
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.ui.components.CustomPillDesignerDialog
import com.freedom.player.core.ui.components.toUiPillSpec
import com.freedom.player.core.ui.components.toDataPillSpec

/**
 * Anchored Bottom Sheet for configuring Furniture text tokens (Video Title & Timestamps).
 * Provides fluid font scaling (up to 40sp for title), weights, monospace/tabular numbers,
 * color styling, pill toggling, and interactive tap/long-press gesture routing.
 */
@Composable
internal fun StudioTextTokenBottomSheet(
    token: StudioToken,
    zoneId: String = "",
    onUpdate: (StudioToken) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)
    val colors = LocalFreedomColors.current
    val geometry = rememberStudioDeviceGeometry()
    val physicalLandscapeWidth = geometry.physicalWidthDp.coerceAtLeast(320f)

    // Snapshot initial state for Cancel revertability
    val initialToken = remember { token }
    var currentToken by remember { mutableStateOf(initialToken) }

    var activeTab by remember { mutableStateOf("appearance") } // "appearance" vs "gestures"
    var showTapDropdown by remember { mutableStateOf(false) }
    var showLongPressDropdown by remember { mutableStateOf(false) }
    var showCustomPillDesigner by remember { mutableStateOf(false) }

    val tapOptions = remember(token.canonicalId) {
        StudioActionRegistry.getTapActions(token.canonicalId)
    }

    val longPressOptions = remember(token.canonicalId) {
        StudioActionRegistry.getLongPressActions(token.canonicalId)
    }

    val displayName = remember(token.canonicalId, token.label) {
        when (token.canonicalId) {
            "video_title" -> "Video Title"
            "time_combined" -> "Combined Timestamp (00:00 / 00:00)"
            "time_elapsed" -> "Elapsed Time Badge"
            "time_duration" -> "Total Duration Badge"
            else -> token.label.ifBlank { token.canonicalId }
        }
    }

    fun applyChange(updated: StudioToken) {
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
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(StudioDesignTokens.Surface1)
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .clickable(enabled = false) {}
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Drag handle + Header
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(StudioDesignTokens.InkMuted.copy(alpha = 0.4f))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.18f))
                                    .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    "T",
                                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                            BasicText(
                                displayName,
                                style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Reset button
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                    .clickable {
                                        val resetToken = if (token.canonicalId == "video_title") {
                                            token.copy(
                                                fontSizeSp = 14f,
                                                fontWeightTier = "normal",
                                                fontColorMode = "white",
                                                isMonospace = false,
                                                maxLines = 1,
                                                textOverflowStyle = StudioTextOverflow.ELLIPSIS,
                                                maxTextWidthDp = null,
                                                hasPill = true,
                                                alignment = StudioAlignment.LEFT,
                                                horizontalOffsetDp = 0f,
                                                tapActionId = null,
                                                longPressActionId = null
                                            )
                                        } else {
                                            token.copy(
                                                size = StudioTokenSize.M,
                                                fontSizeSp = null,
                                                fontWeightTier = "medium",
                                                fontColorMode = "white",
                                                isMonospace = false,
                                                hasPill = true,
                                                horizontalOffsetDp = 0f,
                                                tapActionId = null,
                                                longPressActionId = null
                                            )
                                        }
                                        applyChange(resetToken)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    .padding(horizontal = 9.dp, vertical = 4.5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    "Reset",
                                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                )
                            }

                            // Close button [ ✕ ]
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .touchTarget()
                                    .clip(CircleShape)
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                    .clickable {
                                        onUpdate(initialToken)
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("✕", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                // 2 Navigation Tabs: Appearance vs Gestures
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioDesignTokens.Surface2)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Tab 1: Appearance
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (activeTab == "appearance") StudioDesignTokens.Surface3 else Color.Transparent)
                            .clickable { activeTab = "appearance" }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Appearance",
                            style = TextStyle(
                                color = if (activeTab == "appearance") StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                fontSize = 12.sp,
                                fontWeight = if (activeTab == "appearance") FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }

                    // Tab 2: Gestures
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (activeTab == "gestures") StudioDesignTokens.Surface3 else Color.Transparent)
                            .clickable { activeTab = "gestures" }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "Gestures",
                            style = TextStyle(
                                color = if (activeTab == "gestures") StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                fontSize = 12.sp,
                                fontWeight = if (activeTab == "gestures") FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                }

                // Scrollable Body Container
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (activeTab == "appearance") {
                    // TAB 1: APPEARANCE & TYPOGRAPHY

                    // 1. Font Size
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val currentSp = currentToken.fontSizeSp ?: (if (currentToken.canonicalId == "video_title") 14f else 12f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                "Font Size",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            )
                            BasicText(
                                "${currentSp.toInt()} sp",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        if (currentToken.canonicalId == "video_title") {
                            // Fluid Slider from 10sp to 40sp for Video Title
                            StudioSliderTrack(
                                value = currentSp,
                                range = 10f..40f,
                                step = 1f,
                                onValueChange = { newSp ->
                                    applyChange(currentToken.copy(fontSizeSp = newSp))
                                }
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(12f, 14f, 16f, 18f, 22f, 26f, 32f, 36f).forEach { chipSp ->
                                    val isCurrent = currentSp == chipSp
                                    Box(
                                        modifier = Modifier
                                            .widthIn(min = 38.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f) else StudioDesignTokens.Surface3)
                                            .border(0.75.dp, if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                            .clickable {
                                                applyChange(currentToken.copy(fontSizeSp = chipSp))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            "${chipSp.toInt()}",
                                            style = TextStyle(
                                                color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else {
                            // Fluid Slider from 10sp to 28sp for Timestamps
                            StudioSliderTrack(
                                value = currentSp.coerceIn(10f, 28f),
                                range = 10f..28f,
                                step = 1f,
                                onValueChange = { newSp ->
                                    applyChange(currentToken.copy(fontSizeSp = newSp))
                                }
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(10f, 11f, 12f, 13.5f, 15f, 18f, 22f, 26f).forEach { chipSp ->
                                    val isCurrent = Math.abs(currentSp - chipSp) < 0.6f
                                    Box(
                                        modifier = Modifier
                                            .widthIn(min = 38.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f) else StudioDesignTokens.Surface3)
                                            .border(0.75.dp, if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                            .clickable {
                                                applyChange(currentToken.copy(fontSizeSp = chipSp))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val chipLabel = if (chipSp % 1f == 0f) "${chipSp.toInt()}" else "$chipSp"
                                        BasicText(
                                            chipLabel,
                                            style = TextStyle(
                                                color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Font Weight
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText(
                            "Font Weight",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "light" to "Light",
                                "normal" to "Regular",
                                "medium" to "Medium",
                                "bold" to "Bold"
                            ).forEach { (tier, label) ->
                                val isSelected = currentToken.fontWeightTier == tier
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                        .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                        .clickable {
                                            applyChange(currentToken.copy(fontWeightTier = tier))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 3. Font Family & Monospace Toggle
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    "Font Family",
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                )
                                BasicText(
                                    if (currentToken.isMonospace) "Monospace (Tabular Numbers)" else "Standard (Clean Sans)",
                                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (!currentToken.isMonospace) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                        .clickable { applyChange(currentToken.copy(isMonospace = false)) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    BasicText(
                                        "Sans",
                                        style = TextStyle(color = if (!currentToken.isMonospace) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (currentToken.isMonospace) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                        .clickable { applyChange(currentToken.copy(isMonospace = true)) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    BasicText(
                                        "Monospace",
                                        style = TextStyle(color = if (currentToken.isMonospace) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    // 4. Font Color
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText(
                            "Text Color",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "white" to ("White" to Color.White),
                                "accent" to ("Accent" to colors.playerAccent),
                                "amber" to ("Amber" to Color(0xFFF59E0B)),
                                "muted" to ("Muted" to Color(0xFF94A3B8)),
                                "cyan" to ("Cyan" to Color(0xFF06B6D4))
                            ).forEach { (mode, pair) ->
                                val (label, sampleColor) = pair
                                val isSelected = (currentToken.fontColorMode.ifBlank { "white" }) == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f) else StudioDesignTokens.Surface3)
                                        .border(1.5.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                        .clickable {
                                            applyChange(currentToken.copy(fontColorMode = mode))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(sampleColor)
                                        )
                                        BasicText(
                                            label,
                                            style = TextStyle(
                                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Container Style (3-Way: Master / Frameless / Custom)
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
                                "CONTAINER STYLE",
                                style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                            if (currentToken.pillContainerMode == StudioPillContainerMode.CUSTOM) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.18f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    BasicText(
                                        text = "DETACHED CUSTOM",
                                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        val currentMode = when {
                            currentToken.pillContainerMode == StudioPillContainerMode.CUSTOM -> StudioPillContainerMode.CUSTOM
                            !currentToken.hasPill || currentToken.pillContainerMode == StudioPillContainerMode.FRAMELESS -> StudioPillContainerMode.FRAMELESS
                            else -> StudioPillContainerMode.INHERIT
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
                                            when (mode) {
                                                StudioPillContainerMode.INHERIT -> {
                                                    applyChange(
                                                        currentToken.copy(
                                                            pillContainerMode = StudioPillContainerMode.INHERIT,
                                                            hasPill = true
                                                        )
                                                    )
                                                }
                                                StudioPillContainerMode.FRAMELESS -> {
                                                    applyChange(
                                                        currentToken.copy(
                                                            pillContainerMode = StudioPillContainerMode.FRAMELESS,
                                                            hasPill = false
                                                        )
                                                    )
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

                        if (currentToken.pillContainerMode == StudioPillContainerMode.CUSTOM) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioDesignTokens.Surface3)
                                    .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                                    .clickable {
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
                                        text = "Active: ${currentToken.customPillSpec?.recipe ?: "Custom"}",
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

                    // 6. Video Title Specific: Max Lines & Alignment
                    if (currentToken.canonicalId == "video_title") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BasicText(
                                "Line Count",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    1 to "Single Line",
                                    2 to "Two Lines (Wrapped)"
                                ).forEach { (lines, label) ->
                                    val isSelected = currentToken.maxLines == lines
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                            .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, CircleShape)
                                            .clickable {
                                                applyChange(currentToken.copy(maxLines = lines))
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

                            Spacer(Modifier.height(4.dp))

                            BasicText(
                                "Overflow Style",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
                                            .clip(CircleShape)
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                            .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, CircleShape)
                                            .clickable {
                                                applyChange(currentToken.copy(textOverflowStyle = style))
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

                        // Alignment
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BasicText(
                                "Title Alignment",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    StudioAlignment.LEFT to "Left",
                                    StudioAlignment.CENTER to "Center",
                                    StudioAlignment.RIGHT to "Right"
                                ).forEach { (alignTier, label) ->
                                    val isSelected = (currentToken.alignment.ifBlank { StudioAlignment.LEFT }) == alignTier
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                            .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, CircleShape)
                                            .clickable {
                                                applyChange(currentToken.copy(alignment = alignTier))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            label,
                                            style = TextStyle(
                                                color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkPrimary,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // Max Text Wall Length (Compartment Width Limit)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val currentVal = currentToken.resolveMaxTextWidthDp(physicalLandscapeWidth)
                            val currentPct = currentToken.maxTextWidthPercent ?: if (currentToken.maxTextWidthDp != null) ((currentToken.maxTextWidthDp!! / physicalLandscapeWidth) * 100f).coerceIn(10f, 85f) else null

                            fun updateTextWidthDp(newDp: Float?) {
                                if (newDp == null) {
                                    applyChange(currentToken.copy(maxTextWidthDp = null, maxTextWidthPercent = null))
                                } else {
                                    val clampedDp = newDp.coerceIn(60f, 600f)
                                    val newPct = (clampedDp / physicalLandscapeWidth * 100f).coerceIn(10f, 85f)
                                    applyChange(currentToken.copy(maxTextWidthDp = clampedDp, maxTextWidthPercent = newPct))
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
                                        "Max Text Wall Length",
                                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    )
                                    val subtitleText = if (currentVal != null && currentPct != null) {
                                        "Capped at ${currentPct.toInt()}% (~${currentVal.toInt()} dp)"
                                    } else {
                                        "Auto (Fill Compartment)"
                                    }
                                    BasicText(
                                        subtitleText,
                                        style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
                                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    )

                                    if (currentVal != null) {
                                        // Stepper [-10]
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(StudioDesignTokens.Surface3)
                                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                                                .clickable {
                                                    updateTextWidthDp(currentVal - 10f)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText("-", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                        }

                                        // Stepper [+10]
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(StudioDesignTokens.Surface3)
                                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(4.dp))
                                                .clickable {
                                                    updateTextWidthDp(currentVal + 10f)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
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
                                    120f to "15% (120 dp)",
                                    180f to "22% (180 dp)",
                                    240f to "30% (240 dp)",
                                    320f to "40% (320 dp)",
                                    420f to "52% (420 dp)"
                                ).forEach { (presetVal, chipLabel) ->
                                    val isSelected = if (presetVal == null) {
                                        currentToken.maxTextWidthDp == null
                                    } else {
                                        currentVal != null && Math.abs(currentVal - presetVal) < 2.0f
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f) else StudioDesignTokens.Surface3)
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
                } else {
                    // TAB 2: GESTURES & ACTIONS

                    // 1. Single Tap Action Dropdown
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText(
                            "Single Tap Action",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        )

                        val currentTapId = currentToken.tapActionId ?: "default"
                        val selectedTapOption = tapOptions.find { it.id == currentTapId } ?: tapOptions.firstOrNull()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface3)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                .clickable { showTapDropdown = !showTapDropdown }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    selectedTapOption?.label ?: "Default Action",
                                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                )
                                BasicText(
                                    selectedTapOption?.description ?: "",
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Normal)
                                )
                            }
                            BasicText(
                                if (showTapDropdown) "▲" else "▼",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        if (showTapDropdown) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioDesignTokens.Surface3)
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                tapOptions.forEach { opt ->
                                    val isCurrent = opt.id == currentTapId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                applyChange(currentToken.copy(tapActionId = opt.id))
                                                showTapDropdown = false
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.2f) else Color.Transparent)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            BasicText(
                                                opt.label,
                                                style = TextStyle(
                                                    color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                            BasicText(
                                                opt.description,
                                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp)
                                            )
                                        }
                                        if (isCurrent) {
                                            BasicText("✓", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Long Press Action Dropdown
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText(
                            "Long Press Action",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        )

                        val currentLongPressId = currentToken.longPressActionId ?: "default"
                        val selectedLongOption = longPressOptions.find { it.id == currentLongPressId } ?: longPressOptions.firstOrNull()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface3)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                .clickable { showLongPressDropdown = !showLongPressDropdown }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    selectedLongOption?.label ?: "Default Action",
                                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                )
                                BasicText(
                                    selectedLongOption?.description ?: "",
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Normal)
                                )
                            }
                            BasicText(
                                if (showLongPressDropdown) "▲" else "▼",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        if (showLongPressDropdown) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioDesignTokens.Surface3)
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                longPressOptions.forEach { opt ->
                                    val isCurrent = opt.id == currentLongPressId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                applyChange(currentToken.copy(longPressActionId = opt.id))
                                                showLongPressDropdown = false
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.2f) else Color.Transparent)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            BasicText(
                                                opt.label,
                                                style = TextStyle(
                                                    color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                            BasicText(
                                                opt.description,
                                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp)
                                            )
                                        }
                                        if (isCurrent) {
                                            BasicText("✓", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                }

                // Sticky Bottom Action Buttons: [ ✕ Cancel ] vs [ ✓ Save ]
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Cancel
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                            .clickable {
                                onUpdate(initialToken)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "✕ Cancel",
                            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        )
                    }

                    // Save / Done
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.AccentPrimary)
                            .clickable {
                                onUpdate(currentToken)
                                onDismiss()
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "✓ Save",
                            style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }

    if (showCustomPillDesigner) {
        CustomPillDesignerDialog(
            initialSpec = currentToken.customPillSpec?.toUiPillSpec(),
            targetTokenLabel = displayName,
            onApply = { newUiSpec ->
                applyChange(
                    currentToken.copy(
                        pillContainerMode = StudioPillContainerMode.CUSTOM,
                        hasPill = true,
                        customPillSpec = newUiSpec.toDataPillSpec()
                    )
                )
                showCustomPillDesigner = false
            },
            onResetToMaster = {
                applyChange(
                    currentToken.copy(
                        pillContainerMode = StudioPillContainerMode.INHERIT,
                        hasPill = true,
                        customPillSpec = null
                    )
                )
                showCustomPillDesigner = false
            },
            onDismiss = { showCustomPillDesigner = false }
        )
    }
}

