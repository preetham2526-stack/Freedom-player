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
 * Anchored Bottom Sheet for configuring a Stepper / Nudge Pill token in Layout Studio.
 * Supports 8 precision functions, Horizontal/Vertical orientation, contextual step sizes,
 * accent color picker, Master/Custom/Frameless capsule pill, center tap bonus, and hold-to-repeat.
 */
@Composable
internal fun StudioStepperBottomSheet(
    token: StudioToken,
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
    var showCustomPillDesigner by remember { mutableStateOf(false) }

    fun applyChange(updated: StudioToken) {
        currentToken = updated
        onUpdate(updated)
    }

    val fallbackAccent = StudioDesignTokens.AccentPrimary
    val parsedColor = remember(currentToken.stepperColorHex, fallbackAccent) {
        try {
            val hex = currentToken.stepperColorHex
            if (!hex.isNullOrBlank()) Color(android.graphics.Color.parseColor(hex))
            else fallbackAccent
        } catch (_: IllegalArgumentException) {
            fallbackAccent
        }
    }

    val stepPresets: List<Pair<Float, String>> = remember(currentToken.stepperFunction) {
        when (currentToken.stepperFunction) {
            StudioStepperFunction.SEEK -> listOf(
                1f to "1s", 5f to "5s", 10f to "10s", 15f to "15s", 30f to "30s", 60f to "60s", 85f to "85s"
            )
            StudioStepperFunction.SUB_SYNC, StudioStepperFunction.AUDIO_SYNC -> listOf(
                0.05f to "0.05s", 0.1f to "0.1s", 0.25f to "0.25s", 0.5f to "0.5s", 1.0f to "1.0s"
            )
            StudioStepperFunction.SPEED -> listOf(
                0.05f to "0.05x", 0.1f to "0.1x", 0.25f to "0.25x", 0.5f to "0.5x"
            )
            StudioStepperFunction.VOLUME -> listOf(
                1f to "1 step", 2f to "2 steps", 3f to "3 steps"
            )
            StudioStepperFunction.BRIGHTNESS -> listOf(
                1f to "1%", 5f to "5%", 10f to "10%", 15f to "15%"
            )
            else -> emptyList()
        }
    }

    val effectiveStep = currentToken.stepperStepSize ?: StudioStepperFunction.defaultStep(currentToken.stepperFunction)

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
                            StudioStepperFunction.displayName(currentToken.stepperFunction),
                            style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            "Precision [ − | value | + ] nudge pill",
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
                                            stepperFunction = StudioStepperFunction.SEEK,
                                            stepperOrientation = "horizontal",
                                            stepperButtonMode = "both",
                                            stepperStepSize = null,
                                            stepperShowCenterLabel = true,
                                            stepperCenterTapBonus = true,
                                            stepperHoldToRepeat = true,
                                            stepperColorHex = null,
                                            pillContainerMode = StudioPillContainerMode.INHERIT,
                                            hasPill = true,
                                            customPillSpec = null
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
                    // 1. Function Picker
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
                            BasicText("Stepper Function", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp))
                            BasicText(
                                StudioStepperFunction.displayName(currentToken.stepperFunction),
                                style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicText("▼", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                    }

                    // 2. Button Mode (Combined / - Only / + Only)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText("Button Mode", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "both" to "Combined (− / +)",
                                "minus_only" to "− Only",
                                "plus_only" to "+ Only"
                            ).forEach { (mode, label) ->
                                val selected = currentToken.stepperButtonMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.22f) else StudioDesignTokens.Surface3)
                                        .border(1.dp, if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            applyChange(currentToken.copy(stepperButtonMode = mode))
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

                    // 3. Orientation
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
                                val selected = currentToken.stepperOrientation == key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.22f) else StudioDesignTokens.Surface3)
                                        .border(1.dp, if (selected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            applyChange(currentToken.copy(stepperOrientation = key))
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

                    // 3. Step Increment Presets
                    if (stepPresets.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BasicText("Step Increment", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                stepPresets.forEach { (stepVal, stepLabel) ->
                                    val isCurrent = kotlin.math.abs(effectiveStep - stepVal) < 0.005f
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f) else StudioDesignTokens.Surface3)
                                            .border(0.75.dp, if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                            .clickable {
                                                applyChange(currentToken.copy(stepperStepSize = stepVal))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            stepLabel,
                                            style = TextStyle(
                                                color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Accent Color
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
                            BasicText("Button / Value Accent Color", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp))
                            BasicText(
                                currentToken.stepperColorHex ?: "Theme Accent (Default)",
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

                    // 5. Capsule Pill Style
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

                    // 6. Behavior Toggles
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BasicText("Behavior & Readout", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                BasicText("Show Center Readout", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium))
                                BasicText("Display live value or step badge between − and +", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            MorpheSwitch(
                                checked = currentToken.stepperShowCenterLabel,
                                onCheckedChange = { applyChange(currentToken.copy(stepperShowCenterLabel = it)) }
                            )
                        }

                        if (currentToken.stepperShowCenterLabel) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    BasicText("Center Tap Bonus", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium))
                                    BasicText("Tap center to Reset (0.0s / 1.0x) or Toggle", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                MorpheSwitch(
                                    checked = currentToken.stepperCenterTapBonus,
                                    onCheckedChange = { applyChange(currentToken.copy(stepperCenterTapBonus = it)) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                BasicText("Hold to Repeat", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium))
                                BasicText("Long-press − or + to continuously step", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            MorpheSwitch(
                                checked = currentToken.stepperHoldToRepeat,
                                onCheckedChange = { applyChange(currentToken.copy(stepperHoldToRepeat = it)) }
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
            MorpheRadioOption(StudioStepperFunction.SEEK, "Seek Nudge", "Jump backward/forward by exact seconds (1s–85s)"),
            MorpheRadioOption(StudioStepperFunction.SUB_SYNC, "Subtitle Sync", "Nudge subtitle timing (-0.1s / +0.1s), tap center to reset"),
            MorpheRadioOption(StudioStepperFunction.AUDIO_SYNC, "Audio Sync", "Nudge audio delay (-0.1s / +0.1s), tap center to reset"),
            MorpheRadioOption(StudioStepperFunction.SPEED, "Speed Stepper", "Step playback speed cleanly, tap center for 1.0x"),
            MorpheRadioOption(StudioStepperFunction.VOLUME, "Volume Stepper", "Step media volume precisely, tap center to Mute"),
            MorpheRadioOption(StudioStepperFunction.BRIGHTNESS, "Brightness Stepper", "Step screen brightness precisely, tap center for 50%"),
            MorpheRadioOption(StudioStepperFunction.FRAME_STEP, "Frame Step (-1f / +1f)", "Step single video frames backward or forward"),
            MorpheRadioOption(StudioStepperFunction.CHAPTER, "Chapter Stepper", "Jump previous/next chapter, tap center for Chapters")
        )
        MorpheRadioChoiceDialog(
            title = "Stepper Function",
            description = "Choose what − and + control during playback.",
            options = options,
            selectedKey = currentToken.stepperFunction,
            onSelect = { selected ->
                applyChange(currentToken.copy(stepperFunction = selected, stepperStepSize = null))
                showFunctionDialog = false
            },
            onDismiss = { showFunctionDialog = false }
        )
    }

    if (showColorDialog) {
        MaterialColorPickerDialog(
            title = "Stepper Accent Color",
            subtitle = "Choose an accent color for the stepper buttons.",
            initialHex = currentToken.stepperColorHex ?: "#00E5FF",
            defaultColor = StudioDesignTokens.AccentPrimary,
            previewMode = ColorPickerPreviewMode.SEEKBAR,
            onColorSelected = { selectedHex ->
                applyChange(currentToken.copy(stepperColorHex = selectedHex))
                showColorDialog = false
            },
            onDismiss = { showColorDialog = false }
        )
    }

    if (showCustomPillDesigner) {
        CustomPillDesignerDialog(
            initialSpec = currentToken.customPillSpec?.toUiPillSpec(),
            targetTokenLabel = StudioStepperFunction.displayName(currentToken.stepperFunction),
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
