package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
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
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.data.StudioPillContainerMode
import com.freedom.player.core.ui.components.ColorPickerPreviewMode
import com.freedom.player.core.ui.components.MaterialColorPickerDialog
import com.freedom.player.core.ui.components.MorpheRadioChoiceDialog
import com.freedom.player.core.ui.components.MorpheRadioOption
import com.freedom.player.core.ui.components.SeekbarThicknessDialog
import com.freedom.player.core.ui.components.SeekbarPinDialog
import com.freedom.player.core.ui.components.SeekbarPinDefaults
import com.freedom.player.core.ui.components.isCircularPinSeekbarStyle
import com.freedom.player.core.ui.components.formatSeekbarPinSummary
import com.freedom.player.core.ui.components.MorpheSwitch
import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.ui.components.CustomPillDesignerDialog
import com.freedom.player.core.ui.components.toUiPillSpec
import com.freedom.player.core.ui.components.toDataPillSpec

/**
 * Anchored Bottom Sheet for configuring Seekbar / Progress Bar styling in Layout Studio.
 * Anchors cleanly to the bottom so the live 16:9 video preview canvas remains unobstructed.
 */
@Composable
internal fun StudioSeekbarBottomSheet(
    token: StudioToken,
    config: StudioLayoutConfig = StudioLayoutConfig(),
    appSettings: AppSettings = AppSettings(),
    onUpdateConfig: (StudioLayoutConfig) -> Unit = {},
    onUpdateSettings: ((AppSettings) -> Unit)? = null,
    onUpdate: (StudioToken) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)

    // Snapshot initial state for full Cancel revertability
    val initialStyle = remember { (config.progressBarStyle ?: appSettings.progressBarStyle).ifBlank { "youtube" } }
    val initialThickness = remember { (config.progressBarThickness ?: appSettings.progressBarThickness).ifBlank { "medium" } }
    val initialColorHex = remember { if (config.progressBarColorHex.isNotBlank()) config.progressBarColorHex else "default" }
    val initialPinStyle = remember { config.progressBarPinStyle.ifBlank { appSettings.progressBarPinStyle }.ifBlank { SeekbarPinDefaults.PIN_STYLE_AUTO } }
    val initialPinSize = remember { config.progressBarPinSize.ifBlank { appSettings.progressBarPinSize }.ifBlank { SeekbarPinDefaults.PIN_SIZE_AUTO } }
    val initialPinExcitedSize = remember { config.progressBarPinExcitedSize.ifBlank { appSettings.progressBarPinExcitedSize }.ifBlank { SeekbarPinDefaults.PIN_EXCITED_SIZE_AUTO } }
    val initialPinColorHex = remember { config.progressBarPinColorHex.ifBlank { appSettings.progressBarPinColor }.ifBlank { SeekbarPinDefaults.PIN_COLOR_AUTO } }

    var showStyleDialog by remember { mutableStateOf(false) }
    var showThicknessDialog by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showCustomPillDesigner by remember { mutableStateOf(false) }

    val effectiveStyle = (config.progressBarStyle ?: appSettings.progressBarStyle).ifBlank { "youtube" }
    val effectiveThickness = (config.progressBarThickness ?: appSettings.progressBarThickness).ifBlank { "medium" }
    val effectiveColorHex = if (config.progressBarColorHex != "default" && config.progressBarColorHex.isNotBlank()) config.progressBarColorHex else (if (appSettings.progressBarColor.startsWith("#")) appSettings.progressBarColor else null)
    val effectivePinStyle = config.progressBarPinStyle.ifBlank { appSettings.progressBarPinStyle }.ifBlank { SeekbarPinDefaults.PIN_STYLE_AUTO }
    val effectivePinSize = config.progressBarPinSize.ifBlank { appSettings.progressBarPinSize }.ifBlank { SeekbarPinDefaults.PIN_SIZE_AUTO }
    val effectivePinExcitedSize = config.progressBarPinExcitedSize.ifBlank { appSettings.progressBarPinExcitedSize }.ifBlank { SeekbarPinDefaults.PIN_EXCITED_SIZE_AUTO }
    val effectivePinColorHex = config.progressBarPinColorHex.ifBlank { appSettings.progressBarPinColor }.ifBlank { SeekbarPinDefaults.PIN_COLOR_AUTO }

    val styleDisplayName = seekbarStyleDisplayName(effectiveStyle)

    val thicknessDisplayName = when (effectiveThickness.lowercase()) {
        "thin" -> if (effectiveStyle == "mx") "Thin (5dp)" else "Thin (1.8dp)"
        "medium" -> if (effectiveStyle == "mx") "Medium (8dp)" else "Medium (4dp)"
        "thick" -> if (effectiveStyle == "mx") "Thick (11dp)" else "Thick (7dp)"
        else -> {
            val floatVal = effectiveThickness.removePrefix("custom_").toFloatOrNull()
            if (floatVal != null) "Custom (${floatVal}dp)" else effectiveThickness.replaceFirstChar { it.uppercase() }
        }
    }

    val fallbackAccent = StudioDesignTokens.AccentPrimary
    val parsedColor = remember(effectiveColorHex, fallbackAccent) {
        try {
            if (!effectiveColorHex.isNullOrBlank()) Color(android.graphics.Color.parseColor(effectiveColorHex))
            else fallbackAccent
        } catch (e: IllegalArgumentException) {
            fallbackAccent
        }
    }

    fun revertToInitial() {
        onUpdateConfig(
            config.copy(
                progressBarStyle = initialStyle,
                progressBarThickness = initialThickness,
                progressBarColorHex = initialColorHex,
                progressBarPinStyle = initialPinStyle,
                progressBarPinSize = initialPinSize,
                progressBarPinExcitedSize = initialPinExcitedSize,
                progressBarPinColorHex = initialPinColorHex
            )
        )
        onUpdateSettings?.invoke(
            appSettings.copy(
                progressBarStyle = initialStyle,
                progressBarThickness = initialThickness,
                progressBarColor = initialColorHex ?: "default",
                progressBarPinStyle = initialPinStyle,
                progressBarPinSize = initialPinSize,
                progressBarPinExcitedSize = initialPinExcitedSize,
                progressBarPinColor = initialPinColorHex
            )
        )
    }

    Dialog(
        onDismissRequest = {
            revertToInitial()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioDesignTokens.ScrimModalDim)
                .clickable {
                    revertToInitial()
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
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .clickable(enabled = false) {}
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: Drag handle + Title + Reset [ ↺ ] + Close [ ✕ ]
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.18f))
                                    .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    "—",
                                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    "Seekbar Appearance",
                                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                BasicText(
                                    "Configure progress track styling & optics",
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Reset button [ ↺ ]
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(StudioDesignTokens.Surface3)
                                    .clickable {
                                        onUpdateConfig(
                                            config.copy(
                                                progressBarStyle = "youtube",
                                                progressBarThickness = "medium",
                                                progressBarColorHex = "default",
                                                progressBarPinStyle = SeekbarPinDefaults.PIN_STYLE_AUTO,
                                                progressBarPinSize = SeekbarPinDefaults.PIN_SIZE_AUTO,
                                                progressBarPinExcitedSize = SeekbarPinDefaults.PIN_EXCITED_SIZE_AUTO,
                                                progressBarPinColorHex = SeekbarPinDefaults.PIN_COLOR_AUTO
                                            )
                                        )
                                        onUpdateSettings?.invoke(
                                            appSettings.copy(
                                                progressBarStyle = "youtube",
                                                progressBarThickness = "medium",
                                                progressBarColor = "default",
                                                progressBarPinStyle = SeekbarPinDefaults.PIN_STYLE_AUTO,
                                                progressBarPinSize = SeekbarPinDefaults.PIN_SIZE_AUTO,
                                                progressBarPinExcitedSize = SeekbarPinDefaults.PIN_EXCITED_SIZE_AUTO,
                                                progressBarPinColor = SeekbarPinDefaults.PIN_COLOR_AUTO
                                            )
                                        )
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

                            // Close button [ ✕ ]
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(StudioDesignTokens.Surface3)
                                    .clickable {
                                        revertToInitial()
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
                }

                // Scrollable Body Container
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Progress Bar Style Card
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicText(
                        "Style Engine",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                            .clickable { showStyleDialog = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(
                                "Rendering Style",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Normal)
                            )
                            BasicText(
                                styleDisplayName,
                                style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                        BasicText(
                            "▼",
                            style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }

                // 2. Track Thickness Card
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicText(
                        "Track Geometry",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                            .clickable { showThicknessDialog = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(
                                "Track Thickness",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Normal)
                            )
                            BasicText(
                                thicknessDisplayName,
                                style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                        BasicText(
                            "▼",
                            style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }

                // 3. Accent Color Card
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicText(
                        "Illumination & Color",
                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                            .clickable { showColorDialog = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(parsedColor)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    "Scrubber Accent Color",
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Normal)
                                )
                                BasicText(
                                    if (!effectiveColorHex.isNullOrBlank()) effectiveColorHex.uppercase() else "Theme Default (#00E5FF)",
                                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                        BasicText(
                            "Customize ›",
                            style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                // 3b. Draggable Pin Card (Circular styles only)
                if (isCircularPinSeekbarStyle(effectiveStyle)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BasicText(
                            "Draggable Pin (Landscape)",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                                .clickable { showPinDialog = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                BasicText(
                                    "Pin Style, Size & Color",
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Normal),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                BasicText(
                                    formatSeekbarPinSummary(effectivePinStyle, effectivePinSize, effectivePinExcitedSize, effectivePinColorHex),
                                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicText(
                                "Customize ›",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }

                if (effectiveStyle.equals("capsule_groove", ignoreCase = true)) {
                    val effectiveHousing = config.progressBarCapsuleHousing.ifBlank { appSettings.progressBarCapsuleHousing }.ifBlank { "frosted_dark" }
                    CapsuleHousingTokenCard(
                        isDrivenByStudioPill = token.isPillVisible,
                        selectedHousing = effectiveHousing,
                        onSelectHousing = { newHousing ->
                            onUpdateConfig(config.copy(progressBarCapsuleHousing = newHousing))
                            onUpdateSettings?.invoke(appSettings.copy(progressBarCapsuleHousing = newHousing))
                        }
                    )
                }

                // 4. Container Style Card (Pill Container)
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
                        if (token.pillContainerMode == StudioPillContainerMode.CUSTOM) {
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
                        token.pillContainerMode == StudioPillContainerMode.CUSTOM -> StudioPillContainerMode.CUSTOM
                        !token.hasPill || token.pillContainerMode == StudioPillContainerMode.FRAMELESS -> StudioPillContainerMode.FRAMELESS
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
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        when (mode) {
                                            StudioPillContainerMode.INHERIT -> {
                                                onUpdate(
                                                    token.copy(
                                                        pillContainerMode = StudioPillContainerMode.INHERIT,
                                                        hasPill = true
                                                    )
                                                )
                                            }
                                            StudioPillContainerMode.FRAMELESS -> {
                                                onUpdate(
                                                    token.copy(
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

                    if (token.pillContainerMode == StudioPillContainerMode.CUSTOM) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface3)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                .clickable { showCustomPillDesigner = true }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    BasicText(
                                        "Custom Pill Style",
                                        style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    )
                                    BasicText(
                                        "Tap to edit shape, shadow, and optical tint",
                                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp)
                                    )
                                }
                                BasicText(
                                    "Edit ›",
                                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }

                // 5. Visual Scrubbing & Previews Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioDesignTokens.Surface2)
                        .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BasicText(
                        "VISUAL SCRUBBING & PREVIEWS",
                        style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false).padding(end = 12.dp)) {
                            BasicText(
                                "Floating Thumbnail Preview",
                                style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            BasicText(
                                "Show 16:9 scene preview card above thumb while scrubbing",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        MorpheSwitch(
                            checked = config.enableSeekbarThumbnailPreview,
                            onCheckedChange = {
                                onUpdateConfig(config.copy(enableSeekbarThumbnailPreview = it))
                                onUpdateSettings?.invoke(appSettings.copy(enableSeekbarThumbnailPreview = it))
                            },
                            accentColor = StudioDesignTokens.AccentPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false).padding(end = 12.dp)) {
                            BasicText(
                                "Pull-Up Filmstrip Gallery",
                                style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            BasicText(
                                "Expand continuous filmstrip shelf when pulling thumb upward",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.5.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        MorpheSwitch(
                            checked = config.enableSeekbarFilmstripGallery,
                            onCheckedChange = {
                                onUpdateConfig(config.copy(enableSeekbarFilmstripGallery = it))
                                onUpdateSettings?.invoke(appSettings.copy(enableSeekbarFilmstripGallery = it))
                            },
                            accentColor = StudioDesignTokens.AccentPrimary
                        )
                    }
                }

                }

                // Sticky Bottom Action Buttons: [ Cancel ] vs [ Apply Changes ]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Cancel
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                revertToInitial()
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

                    // Save / Apply Changes
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.AccentPrimary)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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

    if (showStyleDialog) {
        MorpheRadioChoiceDialog(
            title = "Progress Bar Style",
            description = "Select visual rendering style of the seekbar.",
            options = SEEKBAR_STYLE_OPTIONS,
            selectedKey = effectiveStyle,
            onSelect = { selectedStyle ->
                onUpdateConfig(config.copy(progressBarStyle = selectedStyle))
                onUpdateSettings?.invoke(appSettings.copy(progressBarStyle = selectedStyle))
                showStyleDialog = false
            },
            onDismiss = { showStyleDialog = false }
        )
    }

    if (showThicknessDialog) {
        SeekbarThicknessDialog(
            initialThickness = effectiveThickness,
            style = effectiveStyle,
            accentColor = parsedColor,
            pinStyle = effectivePinStyle,
            pinSizeMode = effectivePinSize,
            pinExcitedSizeMode = effectivePinExcitedSize,
            pinColorMode = effectivePinColorHex,
            themeAccentColor = StudioDesignTokens.AccentPrimary,
            onSelect = { selectedThickness ->
                onUpdateConfig(config.copy(progressBarThickness = selectedThickness))
                onUpdateSettings?.invoke(appSettings.copy(progressBarThickness = selectedThickness))
                showThicknessDialog = false
            },
            onDismiss = { showThicknessDialog = false }
        )
    }

    if (showPinDialog) {
        SeekbarPinDialog(
            initialPinStyle = effectivePinStyle,
            initialPinSize = effectivePinSize,
            initialPinExcitedSize = effectivePinExcitedSize,
            initialPinColor = effectivePinColorHex,
            seekbarStyle = effectiveStyle,
            seekbarThickness = effectiveThickness,
            trackAccentColor = parsedColor,
            themeAccentColor = StudioDesignTokens.AccentPrimary,
            onApply = { newPinStyle, newPinSize, newPinExcitedSize, newPinColor ->
                onUpdateConfig(
                    config.copy(
                        progressBarPinStyle = newPinStyle,
                        progressBarPinSize = newPinSize,
                        progressBarPinExcitedSize = newPinExcitedSize,
                        progressBarPinColorHex = newPinColor
                    )
                )
                onUpdateSettings?.invoke(
                    appSettings.copy(
                        progressBarPinStyle = newPinStyle,
                        progressBarPinSize = newPinSize,
                        progressBarPinExcitedSize = newPinExcitedSize,
                        progressBarPinColor = newPinColor
                    )
                )
                showPinDialog = false
            },
            onDismiss = { showPinDialog = false }
        )
    }

    if (showColorDialog) {
        MaterialColorPickerDialog(
            title = "Seekbar Accent Color",
            subtitle = "Choose a custom accent color for the seekbar progress track.",
            initialHex = effectiveColorHex ?: "#00E5FF",
            defaultColor = StudioDesignTokens.AccentPrimary,
            previewMode = ColorPickerPreviewMode.SEEKBAR,
            onColorSelected = { selectedHex ->
                onUpdateConfig(config.copy(progressBarColorHex = selectedHex))
                onUpdateSettings?.invoke(appSettings.copy(progressBarColor = selectedHex))
                showColorDialog = false
            },
            onDismiss = { showColorDialog = false }
        )
    }

    if (showCustomPillDesigner) {
        CustomPillDesignerDialog(
            initialSpec = token.customPillSpec?.toUiPillSpec(),
            targetTokenLabel = "Seek Bar",
            onApply = { newUiSpec ->
                onUpdate(
                    token.copy(
                        pillContainerMode = StudioPillContainerMode.CUSTOM,
                        hasPill = true,
                        customPillSpec = newUiSpec.toDataPillSpec()
                    )
                )
                showCustomPillDesigner = false
            },
            onResetToMaster = {
                onUpdate(
                    token.copy(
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

@Composable
internal fun CapsuleHousingTokenCard(
    isDrivenByStudioPill: Boolean,
    selectedHousing: String,
    onSelectHousing: (String) -> Unit
) {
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
                "CAPSULE HOUSING",
                style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
            if (isDrivenByStudioPill) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    BasicText(
                        text = "STUDIO PILL ACTIVE",
                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
        if (isDrivenByStudioPill) {
            BasicText(
                text = "Outer capsule housing is driven by your Master / Custom Pill settings. Switch Container Style to Frameless to use dedicated housing presets.",
                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp)
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SeekbarPinDefaults.CAPSULE_HOUSING_PRESETS.forEach { (key, label) ->
                    val isSelected = selectedHousing.equals(key, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                            .border(
                                1.dp,
                                if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                RoundedCornerShape(999.dp)
                            )
                            .clickable { onSelectHousing(key) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        BasicText(
                            text = label,
                            style = TextStyle(
                                color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkSecondary,
                                fontSize = 11.5.sp,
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

