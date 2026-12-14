package com.freedom.player.core.ui.settings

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
import com.freedom.player.core.ui.components.touchTarget
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.components.MaterialColorPickerDialog
import com.freedom.player.core.ui.components.ColorPickerPreviewMode
import com.freedom.player.core.ui.components.MorpheRadioChoiceDialog
import com.freedom.player.core.ui.components.MorpheRadioOption
import com.freedom.player.core.ui.components.SeekbarThicknessDialog
import com.freedom.player.core.ui.components.SeekbarPinDialog
import com.freedom.player.core.ui.components.SeekbarPinDefaults
import com.freedom.player.core.ui.components.isCircularPinSeekbarStyle
import com.freedom.player.core.ui.components.formatSeekbarPinSummary
import com.freedom.player.core.ui.components.MorpheSwitch
import com.freedom.player.core.ui.components.CustomPillDesignerDialog
import com.freedom.player.core.ui.components.PillRecipe
import com.freedom.player.core.ui.components.toUiPillSpec
import com.freedom.player.core.ui.components.toDataPillSpec


/**
 * Dedicated Options Dialog for Studio tokens.
 * Opened from the 3-dotted menu (â‹®) or center status badge on any card.
 * Features:
 * - Alignment dialog: Left, Center, Right
 * - Icon size adjustment dialog: S, M, L, XL
 * - Stepper with illuminated gauge & preset chips for Spacers & Stoppers
 * - Reset to defaults
 */
@Composable
internal fun StudioTokenOptionsModal(
    token: StudioToken,
    zoneId: String,
    config: StudioLayoutConfig = StudioLayoutConfig(),
    onUpdate: (StudioToken) -> Unit,
    onUpdateConfig: (StudioLayoutConfig) -> Unit = {},
    appSettings: AppSettings = AppSettings(),
    onUpdateSettings: ((AppSettings) -> Unit)? = null,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val geometry = rememberStudioDeviceGeometry()
    val physicalLandscapeHeight = geometry.physicalHeightDp.coerceAtLeast(320f)
    var showCustomPillDesigner by remember { mutableStateOf(false) }
    var targetScope by remember(token.id) { mutableStateOf("primary") } // "primary" vs "companion"

    val displayName = remember(token.canonicalId, token.label, token.type) {
        when (token.canonicalId) {
            "video_title" -> "Video Title"
            "play_pause" -> "Play / Pause"
            "prev" -> "Previous"
            "next" -> "Next"
            "seek_back_10" -> "Seek -10s"
            "seek_fwd_10" -> "Seek +10s"
            "back" -> "Back Button"
            "overflow_menu" -> "Menu (⋮)"
            "subtitles" -> "Subtitles"
            "quality" -> "Quality"
            "cast" -> "Cast"
            "aspect_ratio" -> "Aspect Ratio"
            "loop" -> "Loop"
            "mute" -> "Mute"
            "speed" -> "Speed"
            "pip" -> "PiP"
            "bookmark" -> "Add Bookmark"
            "chapter_pill" -> "Chapter / Bookmarks"
            "chapters" -> "Chapters"
            "audio_track" -> "Audio Track"
            "lock" -> "Lock Screen"
            "rotate" -> "Screen Rotation"
            "screenshot" -> "Screenshot"
            "media_info" -> "Media Info"
            "share" -> "Share"
            "equalizer" -> "Equalizer"
            "background_play" -> "Background Play"
            "hw_decoder" -> "HW Decoder"
            "super_button" -> "Super Button"
            "island_container" -> "Island Capsule"
            "seek_bar" -> "Seek Bar"
            "time_elapsed" -> "Elapsed Time"
            "time_duration" -> "Duration"
            "time_combined" -> "Timestamp (00:00 / 00:00)"
            else -> if (token.type == StudioTokenType.SPACER) "Spacer"
                    else if (token.type == StudioTokenType.RIGID_STOPPER) "Rigid Stopper"
                    else if (token.type == StudioTokenType.SEPARATOR) "Separator"
                    else token.label.ifBlank { token.canonicalId }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioDesignTokens.ScrimModalDim)
                .clickable { onDismiss() }
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioDesignTokens.Surface1)
                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                    .verticalScroll(rememberScrollState())
                    .clickable(enabled = false) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header: Title + Reset Button + Close [ ✕ ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BasicText(
                        displayName,
                        style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    )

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
                                if (token.canonicalId == "seek_bar") {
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
                                }
                                onReset()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            .padding(horizontal = 9.dp, vertical = 4.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "↺ Reset",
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
                                .clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("✕", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }

                // 1. Alignment & Horizontal Nudge Dialogue
                val supportsAlignment = (zoneId == StudioZoneId.TOOL_SHELF ||
                        zoneId == StudioZoneId.ABOVE_PROGRESS ||
                        token.canonicalId == "video_title") && token.canonicalId != "seek_bar"

                if (supportsAlignment) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BasicText(
                            "Alignment",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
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
                                val isSelected = (token.alignment.ifBlank { StudioAlignment.LEFT }) == alignTier
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface2)
                                        .border(
                                            1.dp,
                                            if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            onUpdate(token.copy(alignment = alignTier))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }

                        // Horizontal Nudge Slider (-120dp to +120dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText(
                                    "Horizontal Nudge",
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                )
                                val offsetVal = token.horizontalOffsetDp.toInt()
                                val offsetDisplay = when {
                                    offsetVal > 0 -> "+$offsetVal dp (Right)"
                                    offsetVal < 0 -> "$offsetVal dp (Left)"
                                    else -> "0 dp (Default)"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BasicText(
                                        offsetDisplay,
                                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    )
                                    if (offsetVal != 0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(StudioDesignTokens.Surface3)
                                                .clickable {
                                                    onUpdate(token.copy(horizontalOffsetDp = 0f))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            BasicText(
                                                "Reset",
                                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                            )
                                        }
                                    }
                                }
                            }
                            StudioSliderTrack(
                                value = token.horizontalOffsetDp,
                                range = -120f..120f,
                                step = 2f,
                                onValueChange = { newOffset ->
                                    onUpdate(token.copy(horizontalOffsetDp = newOffset))
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf(-60f, -24f, 0f, 24f, 60f).forEach { chipOffset ->
                                    val isCurrent = token.horizontalOffsetDp == chipOffset
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f) else StudioDesignTokens.Surface3)
                                            .clickable {
                                                onUpdate(token.copy(horizontalOffsetDp = chipOffset))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        val chipLabel = when {
                                            chipOffset > 0f -> "+${chipOffset.toInt()}"
                                            chipOffset < 0f -> "${chipOffset.toInt()}"
                                            else -> "0"
                                        }
                                        BasicText(
                                            chipLabel,
                                            style = TextStyle(
                                                color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 1c. Dropdown Chevron Panel Vertical Position (1dp Stepper, Slider & Preset Chips)
                if (token.canonicalId == "dropdown_chevron" || token.canonicalId == "quick_actions") {
                    val currentPercent = token.dropdownYOffsetPercent ?: ((token.dropdownYOffsetDp / physicalLandscapeHeight) * 100f).coerceIn(-40f, 80f)
                    val offsetVal = token.resolveDropdownYOffsetDp(physicalLandscapeHeight).toInt()

                    fun updateOffsetDp(newDp: Float) {
                        val clampedDp = newDp.coerceIn(-220f, 500f)
                        val newPct = (clampedDp / physicalLandscapeHeight * 100f).coerceIn(-40f, 80f)
                        onUpdate(token.copy(dropdownYOffsetDp = clampedDp, dropdownYOffsetPercent = newPct))
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Title + Value Readout + Reset
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                "Opened Panel Vertical Offset",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            )
                            val pctRounded = currentPercent.toInt()
                            val offsetDisplay = when {
                                pctRounded > 0 -> "+$pctRounded% (~+$offsetVal dp)"
                                pctRounded < 0 -> "$pctRounded% (~$offsetVal dp)"
                                else -> "0% (0 dp Default)"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BasicText(
                                    offsetDisplay,
                                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                )
                                if (offsetVal != 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(StudioDesignTokens.Surface3)
                                            .clickable {
                                                onUpdate(token.copy(dropdownYOffsetDp = 0f, dropdownYOffsetPercent = 0f))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        BasicText(
                                            "Reset",
                                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                        )
                                    }
                                }
                            }
                        }

                        // 1dp Stepper Controls: [-10] [-1] Slider [+1] [+10]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // -10 dp
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioDesignTokens.Surface3)
                                    .clickable {
                                        updateOffsetDp(offsetVal - 10f)
                                    }
                                    .padding(horizontal = 7.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("-10", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                            }
                            // -1 dp
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioDesignTokens.Surface3)
                                    .clickable {
                                        updateOffsetDp(offsetVal - 1f)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("-1", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold))
                            }

                            // Interactive slider track with 1dp step
                            Box(modifier = Modifier.weight(1f)) {
                                StudioSliderTrack(
                                    value = offsetVal.toFloat().coerceIn(-220f, 500f),
                                    range = -220f..500f,
                                    step = 1f,
                                    onValueChange = { newOffset ->
                                        updateOffsetDp(newOffset)
                                    }
                                )
                            }

                            // +1 dp
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioDesignTokens.Surface3)
                                    .clickable {
                                        updateOffsetDp(offsetVal + 1f)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("+1", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold))
                            }
                            // +10 dp
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(StudioDesignTokens.Surface3)
                                    .clickable {
                                        updateOffsetDp(offsetVal + 10f)
                                    }
                                    .padding(horizontal = 7.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("+10", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium))
                            }
                        }

                        // Preset quick chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf(-20f, 0f, 24f, 48f, 72f, 120f).forEach { chipOffset ->
                                val isCurrent = Math.abs(offsetVal - chipOffset.toInt()) < 2
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f) else StudioDesignTokens.Surface3)
                                        .clickable {
                                            updateOffsetDp(chipOffset)
                                        }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    val chipLabel = when {
                                        chipOffset > 0f -> "+${chipOffset.toInt()}"
                                        chipOffset < 0f -> "${chipOffset.toInt()}"
                                        else -> "Default"
                                    }
                                    BasicText(
                                        chipLabel,
                                        style = TextStyle(
                                            color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 1b. Video Title Typography Engine (Font Size, Weight, Max Lines)
                if (token.canonicalId == "video_title") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Title Font Size
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                "Title Font Size",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            )
                            BasicText(
                                "${token.effectiveFontSizeSp.toInt()} sp",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                        StudioSliderTrack(
                            value = token.effectiveFontSizeSp,
                            range = 10f..26f,
                            step = 1f,
                            onValueChange = { newSp ->
                                onUpdate(token.copy(fontSizeSp = newSp))
                            }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf(11f, 13f, 14f, 16f, 18f, 22f).forEach { chipSp ->
                                val isCurrent = token.effectiveFontSizeSp == chipSp
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f) else StudioDesignTokens.Surface3)
                                        .clickable {
                                            onUpdate(token.copy(fontSizeSp = chipSp))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    BasicText(
                                        "${chipSp.toInt()}sp",
                                        style = TextStyle(
                                            color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }

                        // Title Font Weight
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    val isSelected = token.fontWeightTier == tier
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                            .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                            .clickable {
                                                onUpdate(token.copy(fontWeightTier = tier))
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            label,
                                            style = TextStyle(
                                                color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // Max Lines (Single line vs Wrapped)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                1 to "Single Line",
                                2 to "Two Lines"
                            ).forEach { (lines, label) ->
                                val isSelected = token.maxLines == lines
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3)
                                        .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                        .clickable {
                                            onUpdate(token.copy(maxLines = lines))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Icon / Button Size Adjustment Dialogue (Continuous 12dp to 58dp + Presets)
                if (token.type != StudioTokenType.SPACER && token.type != StudioTokenType.SEPARATOR && token.type != StudioTokenType.RIGID_STOPPER && token.type != StudioTokenType.STOPPER && token.canonicalId != "video_title" && token.canonicalId != "seek_bar") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                "Icon / Button Size",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            )
                            val currentDp = token.effectiveIconSizeDp()
                            BasicText(
                                "${currentDp.toInt()} dp",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                        StudioSliderTrack(
                            value = token.effectiveIconSizeDp(),
                            range = 12f..58f,
                            step = 2f,
                            onValueChange = { newDp ->
                                val tier = when {
                                    newDp < 21f -> StudioTokenSize.S
                                    newDp < 28f -> StudioTokenSize.M
                                    newDp < 37f -> StudioTokenSize.L
                                    else -> StudioTokenSize.XL
                                }
                                onUpdate(token.copy(sizeDp = newDp, size = tier))
                            }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf(
                                18f to "S (18dp)",
                                24f to "M (24dp)",
                                32f to "L (32dp)",
                                42f to "XL (42dp)",
                                54f to "Hero (54dp)"
                            ).forEach { (presetDp, label) ->
                                val isCurrent = (token.effectiveIconSizeDp() - presetDp).let { Math.abs(it) < 1.5f }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.25f) else StudioDesignTokens.Surface3)
                                        .clickable {
                                            val tier = when {
                                                presetDp < 21f -> StudioTokenSize.S
                                                presetDp < 28f -> StudioTokenSize.M
                                                presetDp < 37f -> StudioTokenSize.L
                                                else -> StudioTokenSize.XL
                                            }
                                            onUpdate(token.copy(sizeDp = presetDp, size = tier))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    BasicText(
                                        label,
                                        style = TextStyle(
                                            color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                
                // 2c. Dedicated Seekbar Appearance & Style Engine (Progress Bar Style, Thickness, Color)
                if (token.canonicalId == "seek_bar") {
                    var showStyleDialog by remember { mutableStateOf(false) }
                    var showThicknessDialog by remember { mutableStateOf(false) }
                    var showColorDialog by remember { mutableStateOf(false) }
                    var showPinDialog by remember { mutableStateOf(false) }

                    val effectiveStyle = (config.progressBarStyle ?: appSettings.progressBarStyle).ifBlank { "youtube" }
                    val effectiveThickness = (config.progressBarThickness ?: appSettings.progressBarThickness).ifBlank { "medium" }
                    val effectiveColorHex = config.progressBarColorHex ?: (if (appSettings.progressBarColor.startsWith("#")) appSettings.progressBarColor else null)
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

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BasicText(
                            "Seekbar Appearance & Style",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        )

                        // 1. Style Dropdown
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                .clickable { showStyleDialog = true }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    "Progress Bar Style",
                                    style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Normal)
                                )
                                BasicText(
                                    styleDisplayName,
                                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                            BasicText(
                                "▼",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        // 2. Thickness Dropdown
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                .clickable { showThicknessDialog = true }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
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
                                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                            BasicText(
                                "▼",
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        // 3. Accent Color Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                .clickable { showColorDialog = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(parsedColor)
                                        .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    BasicText(
                                        "Accent Color",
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
                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            )
                        }

                        // 3b. Draggable Pin Row (Circular styles only)
                        if (isCircularPinSeekbarStyle(effectiveStyle)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                    .clickable { showPinDialog = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    BasicText(
                                        "Draggable Pin (Landscape)",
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
                                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                )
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

                        // Visual Scrubbing & Previews Card
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                    "Show 16:9 scene preview card above thumb",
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                    "Expand continuous filmstrip shelf when pulling upward",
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
                }

                // 2b. Button / Element Container Style (Honors global Studio theme)
                if (token.type != StudioTokenType.SPACER && token.type != StudioTokenType.SEPARATOR && token.type != StudioTokenType.RIGID_STOPPER && token.type != StudioTokenType.STOPPER) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isComposite = token.canonicalId in setOf("quick_actions", "dropdown_chevron")
                        if (isComposite) {
                            val (primaryLabel, companionLabel) = if (token.canonicalId == "quick_actions") {
                                val leadName = (token.leadTokenId ?: "rotate").replace('_', ' ').replaceFirstChar { it.uppercase() }
                                "✦ $leadName" to "› Arrow"
                            } else {
                                "⌄ Chevron" to "⬭ Shelf Tools"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioDesignTokens.Surface3)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("primary" to primaryLabel, "companion" to companionLabel).forEach { (scope, label) ->
                                    val isSelected = targetScope == scope
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary else Color.Transparent)
                                            .clickable {
                                                targetScope = scope
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            .padding(vertical = 6.dp),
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
                        }

                        val editingCompanion = isComposite && targetScope == "companion"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val containerTitle = if (editingCompanion) {
                                if (token.canonicalId == "quick_actions") "ARROW CONTAINER" else "SHELF TOOLS CONTAINER"
                            } else "CONTAINER STYLE"
                            BasicText(
                                containerTitle,
                                style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                            val hasCustomPill = if (editingCompanion) {
                                token.companionPillMode == StudioPillContainerMode.CUSTOM
                            } else {
                                token.pillContainerMode == StudioPillContainerMode.CUSTOM
                            }
                            if (hasCustomPill) {
                                val activeRecipe = if (editingCompanion) {
                                    token.companionPillSpec?.recipe ?: "custom"
                                } else {
                                    token.customPillSpec?.recipe ?: "custom"
                                }
                                val badgeLabel = PillRecipe.getRecipeDisplayName(activeRecipe)
                                val isLockedPreset = PillRecipe.isLocked(activeRecipe)
                                val badgeColor = if (isLockedPreset) Color(0xFFF59E0B) else StudioDesignTokens.AccentPrimary
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(badgeColor.copy(alpha = 0.18f))
                                        .border(1.dp, badgeColor.copy(alpha = 0.40f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    BasicText(
                                        text = if (isLockedPreset) "🔒 $badgeLabel" else badgeLabel,
                                        style = TextStyle(color = badgeColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        val currentMode = if (editingCompanion) {
                            when {
                                token.companionPillMode == StudioPillContainerMode.CUSTOM -> StudioPillContainerMode.CUSTOM
                                token.companionPillMode == StudioPillContainerMode.FRAMELESS -> StudioPillContainerMode.FRAMELESS
                                else -> StudioPillContainerMode.INHERIT
                            }
                        } else {
                            when {
                                token.pillContainerMode == StudioPillContainerMode.CUSTOM -> StudioPillContainerMode.CUSTOM
                                !token.hasPill || token.pillContainerMode == StudioPillContainerMode.FRAMELESS -> StudioPillContainerMode.FRAMELESS
                                else -> StudioPillContainerMode.INHERIT
                            }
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
                                                    if (editingCompanion) {
                                                        onUpdate(
                                                            token.copy(
                                                                companionPillMode = StudioPillContainerMode.INHERIT,
                                                                companionPillSpec = null
                                                            )
                                                        )
                                                    } else {
                                                        onUpdate(
                                                            token.copy(
                                                                pillContainerMode = StudioPillContainerMode.INHERIT,
                                                                hasPill = true
                                                            )
                                                        )
                                                    }
                                                }
                                                StudioPillContainerMode.FRAMELESS -> {
                                                    if (editingCompanion) {
                                                        onUpdate(
                                                            token.copy(
                                                                companionPillMode = StudioPillContainerMode.FRAMELESS,
                                                                companionPillSpec = null
                                                            )
                                                        )
                                                    } else {
                                                        onUpdate(
                                                            token.copy(
                                                                pillContainerMode = StudioPillContainerMode.FRAMELESS,
                                                                hasPill = false
                                                            )
                                                        )
                                                    }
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

                        val isCurrentCustom = if (editingCompanion) {
                            token.companionPillMode == StudioPillContainerMode.CUSTOM
                        } else {
                            token.pillContainerMode == StudioPillContainerMode.CUSTOM
                        }
                        val currentCustomRecipe = if (editingCompanion) {
                            token.companionPillSpec?.recipe ?: "custom"
                        } else {
                            token.customPillSpec?.recipe ?: "custom"
                        }
                        val friendlyRecipeName = when (currentCustomRecipe) {
                            "ios_avplayer" -> "Apple iOS Glass"
                            "infuse_cinema" -> "Infuse Cinema"
                            "frosted_white" -> "Frosted White Glass"
                            "pitch_black_oled" -> "Pitch Black OLED"
                            "midnight_slate" -> "Midnight Slate"
                            "hairline_wireframe" -> "Hairline Wireframe"
                            "youtube_hud" -> "YouTube Fast HUD"
                            "mx_compact_badge" -> "MX Compact"
                            "samsung_one_ui" -> "Samsung One UI"
                            "custom" -> "Custom"
                            else -> currentCustomRecipe.replace('_', ' ').replaceFirstChar { it.uppercase() }
                        }

                        if (isCurrentCustom) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioDesignTokens.Surface3)
                                    .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                                        text = "Active: $friendlyRecipeName",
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
                }

                // 3. Stepper with Big Adjustment Pill (for Spacer)
                if (token.type == StudioTokenType.SPACER) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BasicText(
                            "Spacer Width & Mode",
                            style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        )

                        // Mode Selector: Fixed vs Elastic
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isElastic = token.spacerMode == StudioSpacerMode.ELASTIC
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (!isElastic) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface2)
                                    .border(1.dp, if (!isElastic) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                    .clickable {
                                        onUpdate(token.copy(spacerMode = StudioSpacerMode.FIXED))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    "Fixed Width",
                                    style = TextStyle(color = if (!isElastic) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isElastic) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface2)
                                    .border(1.dp, if (isElastic) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                    .clickable {
                                        onUpdate(token.copy(spacerMode = StudioSpacerMode.ELASTIC))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    "Elastic (Auto Expand)",
                                    style = TextStyle(color = if (isElastic) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        if (token.spacerMode != StudioSpacerMode.ELASTIC) {
                            // Big Stepper Pill with Continuous Slider
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioDesignTokens.Surface2)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Decrement Stepper [-2]
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .touchTarget()
                                                .clip(CircleShape)
                                                .background(StudioDesignTokens.Surface3)
                                                .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                                .clickable {
                                                    val next = (token.spacerDp - 2f).coerceIn(2f, 300f)
                                                    onUpdate(token.copy(spacerDp = next, spacerMode = StudioSpacerMode.FIXED))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText("−", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                                        }

                                        // Big Gauge with live dp display
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            BasicText(
                                                "${token.spacerDp.toInt()} dp",
                                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                            )
                                            BasicText(
                                                "Spacer Range (2dp – 300dp)",
                                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp)
                                            )
                                        }

                                        // Increment Stepper [+2]
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .touchTarget()
                                                .clip(CircleShape)
                                                .background(StudioDesignTokens.Surface3)
                                                .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                                .clickable {
                                                    val next = (token.spacerDp + 2f).coerceIn(2f, 300f)
                                                    onUpdate(token.copy(spacerDp = next, spacerMode = StudioSpacerMode.FIXED))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                                        }
                                    }

                                    // Continuous Slider 2dp to 300dp
                                    StudioSliderTrack(
                                        value = token.spacerDp,
                                        range = 2f..300f,
                                        step = 2f,
                                        onValueChange = { newDp ->
                                            onUpdate(token.copy(spacerDp = newDp, spacerMode = StudioSpacerMode.FIXED))
                                        }
                                    )
                                }
                            }

                            // Preset Chips (2 rows for broad 4dp..300dp range)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(4f, 8f, 16f, 24f, 32f, 48f).forEach { chipDp ->
                                        val isCurrent = token.spacerDp == chipDp
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                                .border(
                                                    0.75.dp,
                                                    if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .clickable {
                                                    onUpdate(token.copy(spacerDp = chipDp, spacerMode = StudioSpacerMode.FIXED))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(
                                                "${chipDp.toInt()}",
                                                style = TextStyle(
                                                    color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(64f, 96f, 128f, 200f, 300f).forEach { chipDp ->
                                        val isCurrent = token.spacerDp == chipDp
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isCurrent) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                                .border(
                                                    0.75.dp,
                                                    if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .clickable {
                                                    onUpdate(token.copy(spacerDp = chipDp, spacerMode = StudioSpacerMode.FIXED))
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .padding(vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText(
                                                "${chipDp.toInt()}",
                                                style = TextStyle(
                                                    color = if (isCurrent) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkSecondary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Stepper with Big Adjustment Pill (for Stopper)
                if (token.type == StudioTokenType.STOPPER || token.type == StudioTokenType.RIGID_STOPPER) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                "Barrier Boundary (X from Section Left)",
                                style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            )

                            // Quick lock toggle
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (token.isLocked) StudioDesignTokens.AccentAmber.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                    .border(1.dp, if (token.isLocked) StudioDesignTokens.AccentAmber else StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                                    .clickable {
                                        onUpdate(token.copy(isLocked = !token.isLocked))
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    if (token.isLocked) "🔒 Locked" else "🔓 Unlocked",
                                    style = TextStyle(color = if (token.isLocked) StudioDesignTokens.AccentAmber else StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        // Big Stepper Pill for Stopper (Always X from left)
                        val currentX = token.stopperOffsetDp ?: token.barrierValue
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.AccentDanger.copy(alpha = 0.50f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Decrement [-]
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .touchTarget()
                                        .clip(CircleShape)
                                        .background(StudioDesignTokens.Surface3)
                                        .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                        .clickable {
                                            val next = (currentX - 8f).coerceIn(10f, 1200f)
                                            onUpdate(token.copy(barrierMode = StudioBarrierMode.DP_LEFT, barrierValue = next, stopperOffsetDp = next))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("−", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                                }

                                // Value
                                BasicText(
                                    "${currentX.toInt()} dp",
                                    style = TextStyle(color = StudioDesignTokens.AccentDanger, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                )

                                // Increment [+]
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .touchTarget()
                                        .clip(CircleShape)
                                        .background(StudioDesignTokens.Surface3)
                                        .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                                        .clickable {
                                            val next = (currentX + 8f).coerceIn(10f, 1200f)
                                            onUpdate(token.copy(barrierMode = StudioBarrierMode.DP_LEFT, barrierValue = next, stopperOffsetDp = next))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        // Presets Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(80f, 160f, 320f, 540f, 720f, 960f, 1100f).forEach { presetDp ->
                                val isCurrent = currentX.toInt() == presetDp.toInt()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isCurrent) StudioDesignTokens.AccentDanger.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                        .border(
                                            0.75.dp,
                                            if (isCurrent) StudioDesignTokens.AccentDanger else StudioDesignTokens.Hairline,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .clickable {
                                            onUpdate(token.copy(barrierMode = StudioBarrierMode.DP_LEFT, barrierValue = presetDp, stopperOffsetDp = presetDp))
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        "${presetDp.toInt()}",
                                        style = TextStyle(
                                            color = if (isCurrent) StudioDesignTokens.AccentDanger else StudioDesignTokens.InkSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Done Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(StudioDesignTokens.AccentPrimary)
                        .clickable { onDismiss() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "Done",
                        style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    if (showCustomPillDesigner) {
        val isComposite = token.canonicalId in setOf("quick_actions", "dropdown_chevron")
        val editingCompanion = isComposite && targetScope == "companion"
        val activeInitialSpec = if (editingCompanion) {
            token.companionPillSpec?.toUiPillSpec()
        } else {
            token.customPillSpec?.toUiPillSpec()
        }
        val targetLabel = if (editingCompanion) {
            "$displayName (${if (token.canonicalId == "quick_actions") "Arrow" else "Shelf Tools"})"
        } else {
            displayName
        }
        CustomPillDesignerDialog(
            initialSpec = activeInitialSpec,
            targetTokenLabel = targetLabel,
            onApply = { newUiSpec ->
                if (editingCompanion) {
                    onUpdate(
                        token.copy(
                            companionPillMode = StudioPillContainerMode.CUSTOM,
                            companionPillSpec = newUiSpec.toDataPillSpec()
                        )
                    )
                } else {
                    onUpdate(
                        token.copy(
                            pillContainerMode = StudioPillContainerMode.CUSTOM,
                            hasPill = true,
                            customPillSpec = newUiSpec.toDataPillSpec()
                        )
                    )
                }
                showCustomPillDesigner = false
            },
            onResetToMaster = {
                if (editingCompanion) {
                    onUpdate(
                        token.copy(
                            companionPillMode = StudioPillContainerMode.INHERIT,
                            companionPillSpec = null
                        )
                    )
                } else {
                    onUpdate(
                        token.copy(
                            pillContainerMode = StudioPillContainerMode.INHERIT,
                            hasPill = true,
                            customPillSpec = null
                        )
                    )
                }
                showCustomPillDesigner = false
            },
            onDismiss = { showCustomPillDesigner = false }
        )
    }
}

