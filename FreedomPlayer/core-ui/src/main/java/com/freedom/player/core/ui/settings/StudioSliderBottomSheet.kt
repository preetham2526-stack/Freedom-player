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
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.components.*

/**
 * Anchored Bottom Sheet for configuring a Control Slider token in Layout Studio.
 * Supports function selection, orientation, 2dp..1000dp length (1dp stepper),
 * 2dp..8dp thickness (1dp stepper), accent color picker, capsule pill mode,
 * associated icon (auto/custom), icon tap bonus, and live value readout.
 */
@Composable
internal fun StudioSliderBottomSheet(
    token: StudioToken,
    iconSet: String = StudioIconSet.FREEDOM,
    onUpdate: (StudioToken) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)

    val initialToken = remember { token }
    var currentToken by remember { mutableStateOf(initialToken) }

    var showFunctionDialog by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    var showTrackColorDialog by remember { mutableStateOf(false) }
    var showCustomPillDesigner by remember { mutableStateOf(false) }
    var showCustomIconDesigner by remember { mutableStateOf(false) }

    fun applyChange(updated: StudioToken) {
        currentToken = updated
        onUpdate(updated)
    }

    val fallbackAccent = StudioDesignTokens.AccentPrimary
    val parsedColor = remember(currentToken.sliderColorHex, fallbackAccent) {
        try {
            val hex = currentToken.sliderColorHex
            if (!hex.isNullOrBlank()) Color(android.graphics.Color.parseColor(hex))
            else fallbackAccent
        } catch (_: IllegalArgumentException) {
            fallbackAccent
        }
    }

    val parsedTrackColor = remember(currentToken.sliderTrackColorHex) {
        try {
            val hex = currentToken.sliderTrackColorHex
            if (!hex.isNullOrBlank()) Color(android.graphics.Color.parseColor(hex))
            else Color.White.copy(alpha = 0.28f)
        } catch (_: IllegalArgumentException) {
            Color.White.copy(alpha = 0.28f)
        }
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
                // Drag Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .background(StudioDesignTokens.HairlineStrong, CircleShape)
                )

                // Header Row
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
                            "${StudioSliderFunction.displayName(currentToken.sliderFunction)} Slider",
                            style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            "Configure function, size, color, capsule & icon",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Reset [ ↺ ]
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .clickable {
                                    applyChange(
                                        currentToken.copy(
                                            sliderFunction = StudioSliderFunction.VOLUME,
                                            sliderOrientation = "horizontal",
                                            sliderLengthMode = "fixed",
                                            sliderLengthDp = 120f,
                                            sliderThicknessDp = 4f,
                                            sliderColorHex = null,
                                            sliderTrackColorHex = null,
                                            sliderIconPlacement = StudioSliderIconPlacement.START,
                                            sliderIconMode = "auto",
                                            sliderShowValue = false,
                                            sliderShowTooltip = false,
                                            sliderIconTapBonus = true,
                                            pillContainerMode = StudioPillContainerMode.INHERIT,
                                            hasPill = true,
                                            customPillSpec = null,
                                            iconVariant = null,
                                            iconWeight = null,
                                            iconScalePercent = null
                                        )
                                    )
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("↺", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 15.sp, fontWeight = FontWeight.Bold))
                        }

                        // Cancel [ ✕ ]
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface3)
                                .clickable {
                                    onUpdate(initialToken)
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("✕", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Function Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                            .clickable { showFunctionDialog = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText("Slider Function", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp))
                            BasicText(
                                StudioSliderFunction.displayName(currentToken.sliderFunction),
                                style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicText("▼", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                    }

                    // 2. Orientation Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText("Orientation", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("horizontal" to "Horizontal", "vertical" to "Vertical").forEach { (key, label) ->
                                val selected = currentToken.sliderOrientation == key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.22f) else StudioDesignTokens.Surface3)
                                        .border(1.dp, if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            applyChange(currentToken.copy(sliderOrientation = key))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 3. Length (Fixed 2dp..1000dp or Flex Fill)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("fixed" to "Fixed (2–1000 dp)", "flex" to "Flex (Fill Space)").forEach { (mode, label) ->
                                val selected = currentToken.sliderLengthMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.22f) else StudioDesignTokens.Surface3)
                                        .border(1.dp, if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            applyChange(currentToken.copy(sliderLengthMode = mode))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 7.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (currentToken.sliderLengthMode != "flex") {
                            val lenDp = currentToken.sliderLengthDp.toInt().coerceIn(2, 1000)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText("Length", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StepperButton("-") {
                                        applyChange(currentToken.copy(sliderLengthDp = (lenDp - 1).coerceIn(2, 1000).toFloat()))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    BasicText(
                                        "$lenDp dp",
                                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    )
                                    StepperButton("+") {
                                        applyChange(currentToken.copy(sliderLengthDp = (lenDp + 1).coerceIn(2, 1000).toFloat()))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }

                            StudioSliderTrack(
                                value = lenDp.toFloat().coerceIn(2f, 400f),
                                range = 2f..400f,
                                step = 1f,
                                onValueChange = { newVal ->
                                    applyChange(currentToken.copy(sliderLengthDp = newVal.toInt().coerceIn(2, 1000).toFloat()))
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(60, 100, 140, 200, 300, 500).forEach { preset ->
                                    val isCurrent = lenDp == preset
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f) else StudioDesignTokens.Surface3)
                                            .border(0.75.dp, if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                            .clickable {
                                                applyChange(currentToken.copy(sliderLengthDp = preset.toFloat()))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText("${preset}dp", style = TextStyle(color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp))
                                    }
                                }
                            }
                        } else {
                            BasicText(
                                "Automatically stretches between neighbors (like − and +)",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp)
                            )
                        }
                    }

                    // 4. Thickness (2dp .. 8dp with 1dp stepper)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val thickDp = currentToken.sliderThicknessDp.toInt().coerceIn(2, 8)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText("Thickness (2 – 8 dp)", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StepperButton("-") {
                                    applyChange(currentToken.copy(sliderThicknessDp = (thickDp - 1).coerceIn(2, 8).toFloat()))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                BasicText(
                                    "$thickDp dp",
                                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                )
                                StepperButton("+") {
                                    applyChange(currentToken.copy(sliderThicknessDp = (thickDp + 1).coerceIn(2, 8).toFloat()))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (2..8).forEach { dpVal ->
                                val isCurrent = thickDp == dpVal
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f) else StudioDesignTokens.Surface3)
                                        .border(0.75.dp, if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                        .clickable {
                                            applyChange(currentToken.copy(sliderThicknessDp = dpVal.toFloat()))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("${dpVal}", style = TextStyle(color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                                }
                            }
                        }
                    }

                    // 5. Slider Colors (Active Fill & Inactive Track)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                            .clickable { showColorDialog = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText("Active Fill Color", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp))
                            BasicText(
                                currentToken.sliderColorHex ?: "Theme Accent (Default)",
                                style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(parsedColor)
                                .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                            .clickable { showTrackColorDialog = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText("Unfilled Track Color", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp))
                            BasicText(
                                currentToken.sliderTrackColorHex ?: "Translucent White (Default)",
                                style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(parsedTrackColor)
                                .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        )
                    }

                    // 6. Capsule Pill Container (Master / Frameless / Custom)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText("Capsule Pill Style", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                StudioPillContainerMode.INHERIT to "Follow Master",
                                StudioPillContainerMode.FRAMELESS to "Frameless",
                                StudioPillContainerMode.CUSTOM to "Custom Pill"
                            ).forEach { (mode, label) ->
                                val selected = currentToken.pillContainerMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.22f) else StudioDesignTokens.Surface3)
                                        .border(1.dp, if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (mode == StudioPillContainerMode.CUSTOM) {
                                                showCustomPillDesigner = true
                                            } else {
                                                applyChange(
                                                    currentToken.copy(
                                                        pillContainerMode = mode,
                                                        hasPill = mode != StudioPillContainerMode.FRAMELESS
                                                    )
                                                )
                                            }
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 7. Associated Icon & Bonus
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BasicText("Associated Icon & Bonus", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                StudioSliderIconPlacement.NONE to "No Icon",
                                StudioSliderIconPlacement.START to "Start / Top",
                                StudioSliderIconPlacement.END to "End / Bottom"
                            ).forEach { (placement, label) ->
                                val selected = currentToken.sliderIconPlacement == placement
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.22f) else StudioDesignTokens.Surface3)
                                        .border(1.dp, if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            applyChange(currentToken.copy(sliderIconPlacement = placement))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 7.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (currentToken.sliderIconPlacement != StudioSliderIconPlacement.NONE) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("auto" to "Auto Icon", "custom" to "Pick Custom Icon").forEach { (mode, label) ->
                                    val selected = currentToken.sliderIconMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.22f) else StudioDesignTokens.Surface3)
                                            .border(1.dp, if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (mode == "custom") {
                                                    showCustomIconDesigner = true
                                                } else {
                                                    applyChange(currentToken.copy(sliderIconMode = "auto", iconVariant = null))
                                                }
                                            }
                                            .padding(vertical = 7.dp, horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            label,
                                            style = TextStyle(
                                                color = if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    BasicText("Icon Tap Bonus", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium))
                                    BasicText("Tap icon to Mute / Reset / Play-Pause", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                MorpheSwitch(
                                    checked = currentToken.sliderIconTapBonus,
                                    onCheckedChange = { applyChange(currentToken.copy(sliderIconTapBonus = it)) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                BasicText("Show Live Value", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium))
                                BasicText("Display %, 1.5x, or delay readout", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            MorpheSwitch(
                                checked = currentToken.sliderShowValue,
                                onCheckedChange = { applyChange(currentToken.copy(sliderShowValue = it)) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                BasicText("Drag Tooltip", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium))
                                BasicText("Show floating value bubble while dragging", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            MorpheSwitch(
                                checked = currentToken.sliderShowTooltip,
                                onCheckedChange = { applyChange(currentToken.copy(sliderShowTooltip = it)) }
                            )
                        }
                    }
                }

                // Bottom Apply Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(StudioDesignTokens.AccentPrimary)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("Apply Changes", style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }

    if (showFunctionDialog) {
        val options = listOf(
            MorpheRadioOption(StudioSliderFunction.VOLUME, "Volume", "Adjust media stream volume (Tap icon to Mute)"),
            MorpheRadioOption(StudioSliderFunction.BRIGHTNESS, "Brightness", "Adjust screen brightness (Tap icon to reset 50%)"),
            MorpheRadioOption(StudioSliderFunction.SPEED, "Playback Speed", "Adjust speed 0.25x – 3.0x (Tap icon to reset 1.0x)"),
            MorpheRadioOption(StudioSliderFunction.SEEK, "Seek / Progress", "Scrub video position (Tap icon to Play/Pause)"),
            MorpheRadioOption(StudioSliderFunction.AUDIO_SYNC, "Audio Sync", "Adjust audio delay -5.0s .. +5.0s (Tap icon to reset)"),
            MorpheRadioOption(StudioSliderFunction.SUB_SYNC, "Subtitle Sync", "Adjust subtitle delay -5.0s .. +5.0s (Tap icon to reset)"),
            MorpheRadioOption(StudioSliderFunction.VIDEO_ZOOM, "Video Zoom", "Adjust video zoom scale (Tap icon to reset)")
        )
        MorpheRadioChoiceDialog(
            title = "Slider Function",
            description = "Choose what this slider controls during playback.",
            options = options,
            selectedKey = currentToken.sliderFunction,
            onSelect = { selected ->
                applyChange(currentToken.copy(sliderFunction = selected))
                showFunctionDialog = false
            },
            onDismiss = { showFunctionDialog = false }
        )
    }

    if (showColorDialog) {
        MaterialColorPickerDialog(
            title = "Active Fill Color",
            subtitle = "Choose a custom active fill color for this control slider.",
            initialHex = currentToken.sliderColorHex ?: "#00E5FF",
            defaultColor = StudioDesignTokens.AccentPrimary,
            previewMode = ColorPickerPreviewMode.SEEKBAR,
            onColorSelected = { selectedHex ->
                applyChange(currentToken.copy(sliderColorHex = selectedHex))
                showColorDialog = false
            },
            onDismiss = { showColorDialog = false }
        )
    }

    if (showTrackColorDialog) {
        MaterialColorPickerDialog(
            title = "Unfilled Track Color",
            subtitle = "Choose the background track color when not filled.",
            initialHex = currentToken.sliderTrackColorHex ?: "#47FFFFFF",
            defaultColor = Color.White.copy(alpha = 0.28f),
            previewMode = ColorPickerPreviewMode.SEEKBAR,
            onColorSelected = { selectedHex ->
                applyChange(currentToken.copy(sliderTrackColorHex = selectedHex))
                showTrackColorDialog = false
            },
            onDismiss = { showTrackColorDialog = false }
        )
    }

    if (showCustomPillDesigner) {
        CustomPillDesignerDialog(
            initialSpec = currentToken.customPillSpec?.toUiPillSpec(),
            targetTokenLabel = "${StudioSliderFunction.displayName(currentToken.sliderFunction)} Slider",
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

    if (showCustomIconDesigner) {
        CustomIconDesignerDialog(
            initialToken = currentToken,
            iconSet = iconSet,
            targetTokenLabel = "Slider Icon",
            onApply = { updated ->
                applyChange(updated.copy(sliderIconMode = "custom"))
                showCustomIconDesigner = false
            },
            onResetToMaster = {
                applyChange(currentToken.copy(sliderIconMode = "auto", iconVariant = null, iconWeight = null, iconScalePercent = null))
                showCustomIconDesigner = false
            },
            onDismiss = { showCustomIconDesigner = false }
        )
    }
}

@Composable
private fun StepperButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(StudioDesignTokens.Surface3)
            .border(0.75.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        BasicText(symbol, style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
    }
}
