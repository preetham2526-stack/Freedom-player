package com.freedom.player.core.ui.settings

import androidx.compose.material.icons.filled.*


import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.components.*

@Composable
fun MorpheVideoAdjustDialog(
    initialFilterPreset: String = VideoFilterPresets.PRESET_OFF,
    initialBrightness: Int,
    initialContrast: Int,
    initialSaturation: Int,
    initialGamma: Int,
    initialSharpen: Int,
    initialFilmGrain: Int,
    initialDenoise: String,
    initialDeband: Boolean,
    onSave: (
        filterPreset: String,
        brightness: Int,
        contrast: Int,
        saturation: Int,
        gamma: Int,
        sharpen: Int,
        filmGrain: Int,
        denoise: String,
        deband: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
    var activeTab by remember { mutableStateOf(0) }
    var filterPreset by remember { mutableStateOf(initialFilterPreset) }
    var brightness by remember { mutableStateOf(initialBrightness) }
    var contrast by remember { mutableStateOf(initialContrast) }
    var saturation by remember { mutableStateOf(initialSaturation) }
    var gamma by remember { mutableStateOf(initialGamma) }
    var sharpen by remember { mutableStateOf(initialSharpen) }
    var filmGrain by remember { mutableStateOf(initialFilmGrain) }
    var denoise by remember { mutableStateOf(initialDenoise) }
    var deband by remember { mutableStateOf(initialDeband) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    BasicText("Video Equalizer & Texture", style = TextStyle(color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold))
                    BasicText("Set default image processing filters for all playback", style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.5.sp))
                }
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(colors.text.copy(alpha = 0.08f))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("✕", style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }
            }

            Spacer(Modifier.height(14.dp))

            // Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(colors.text.copy(alpha = 0.06f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (activeTab == 0) colors.accent else Color.Transparent)
                        .clickable { activeTab = 0 }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("Color & Exposure", maxLines = 1, style = TextStyle(color = if (activeTab == 0) onAccentColor else colors.text, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (activeTab == 1) colors.accent else Color.Transparent)
                        .clickable { activeTab = 1 }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("Texture & Clarity", maxLines = 1, style = TextStyle(color = if (activeTab == 1) onAccentColor else colors.text, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                }
            }

            Spacer(Modifier.height(12.dp))

            // Scrollable sliders container
            val adjustScrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 380.dp)
                    .morpheScrollbar(adjustScrollState)
                    .verticalScroll(adjustScrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeTab == 0) {
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                "Filter Presets",
                                style = TextStyle(color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            )
                            val currentProfile = VideoFilterPresets.getProfile(filterPreset)
                            BasicText(
                                currentProfile.name,
                                style = TextStyle(color = colors.accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            items(VideoFilterPresets.ALL_PRESETS) { preset ->
                                val isSelected = filterPreset.equals(preset.id, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (isSelected) colors.accent else colors.text.copy(alpha = 0.08f))
                                        .border(
                                            1.dp,
                                            if (isSelected) colors.accent else colors.outlineVariant,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable {
                                            val profile = VideoFilterPresets.getProfile(preset.id)
                                            filterPreset = profile.id
                                            brightness = profile.brightness
                                            contrast = profile.contrast
                                            saturation = profile.saturation
                                            gamma = profile.gamma
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        preset.name,
                                        maxLines = 1,
                                        style = TextStyle(
                                            color = if (isSelected) onAccentColor else colors.text,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }

                    MorpheSliderStepperRow("Brightness", brightness, -100..100) { brightness = it; filterPreset = VideoFilterPresets.PRESET_CUSTOM }
                    MorpheSliderStepperRow("Contrast", contrast, -100..100) { contrast = it; filterPreset = VideoFilterPresets.PRESET_CUSTOM }
                    MorpheSliderStepperRow("Saturation", saturation, -100..100) { saturation = it; filterPreset = VideoFilterPresets.PRESET_CUSTOM }
                    MorpheSliderStepperRow("Gamma", gamma, -100..100) { gamma = it; filterPreset = VideoFilterPresets.PRESET_CUSTOM }
                } else {
                    MorpheSliderStepperRow("Sharpness", sharpen, -10..10) { sharpen = it }
                    MorpheSliderStepperRow("Film Grain", filmGrain, 0..100, unit = "%") { filmGrain = it }

                    Spacer(Modifier.height(4.dp))
                    BasicText("Denoise (Noise Smoothing)", style = TextStyle(color = colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Off", "Light", "Medium", "High").forEach { option ->
                            val isSelected = denoise == option
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) colors.accent else colors.text.copy(alpha = 0.08f))
                                    .clickable { denoise = option }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    option,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = if (isSelected) onAccentColor else colors.text,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText("Deband Filter", style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                            BasicText("Removes color banding from flat gradients", style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp))
                        }
                        MorpheSwitch(checked = deband, onCheckedChange = { deband = it })
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.text.copy(alpha = 0.08f))
                        .clickable {
                            filterPreset = VideoFilterPresets.PRESET_OFF
                            brightness = 0
                            contrast = 0
                            saturation = 0
                            gamma = 0
                            sharpen = 0
                            filmGrain = 0
                            denoise = "Off"
                            deband = false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("Reset Defaults", maxLines = 1, style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }

                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .clickable {
                            onSave(filterPreset, brightness, contrast, saturation, gamma, sharpen, filmGrain, denoise, deband)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("Save & Apply", maxLines = 1, style = TextStyle(color = onAccentColor, fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun MorpheSliderStepperRow(
    label: String,
    value: Int,
    range: IntRange,
    unit: String = "",
    onValueChange: (Int) -> Unit
) {
    val colors = LocalFreedomColors.current
    val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.text.copy(alpha = 0.05f))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(label, style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium))
            BasicText("$value$unit", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold))
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Minus stepper
            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { onValueChange((value - 1).coerceIn(range.first, range.last)) },
                contentAlignment = Alignment.Center
            ) {
                BasicText("–", style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }

            // Progress track
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.text.copy(alpha = 0.15f))
                )
                val totalSpan = (range.last - range.first).toFloat().coerceAtLeast(1f)
                val frac = (value - range.first) / totalSpan
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac.coerceIn(0.01f, 1f))
                        .height(5.dp)
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.accent)
                )
            }

            // Plus stepper
            Box(
                modifier = Modifier
                    .touchTarget()
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { onValueChange((value + 1).coerceIn(range.first, range.last)) },
                contentAlignment = Alignment.Center
            ) {
                BasicText("+", style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

