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
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.components.*

@Composable
fun MorpheAudioEqualizerDialog(
    initialPreset: String,
    initialGains: List<Int>,
    onSave: (preset: String, gains: List<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val freqLabels = AudioEqualizerPresets.FREQUENCY_LABELS
    var currentPreset by remember { mutableStateOf(initialPreset) }
    var customCurve by remember {
        mutableStateOf(
            if (initialGains.size == 10 && (initialPreset == "Custom" || initialGains.any { it != 0 })) {
                initialGains
            } else {
                listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
            }
        )
    }
    val currentGains = remember {
        mutableStateListOf<Int>().apply {
            if (initialGains.size == 10) addAll(initialGains)
            else addAll(listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0))
        }
    }

    fun applyPreset(preset: String) {
        currentPreset = preset
        val gains = AudioEqualizerPresets.getGainsForPreset(preset, customCurve)
        for (i in currentGains.indices) {
            currentGains[i] = gains.getOrElse(i) { 0 }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f)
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
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = "10-Band Graphic Equalizer",
                        style = TextStyle(color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicText(
                        text = "Fine-tune 31Hz - 16kHz frequencies (-12dB .. +12dB)",
                        style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp)
                    )
                }
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.text.copy(alpha = 0.08f))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "✕",
                        style = TextStyle(color = colors.text.copy(alpha = 0.85f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Presets Horizontal Chip Bar (including Custom with live A/B restoration)
            val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
            val presets = AudioEqualizerPresets.ALL_PRESETS
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(presets) { p ->
                    val isSel = (currentPreset == p)
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(if (isSel) colors.accent else colors.text.copy(alpha = 0.08f))
                            .border(
                                width = 1.dp,
                                color = if (isSel) colors.accent else colors.outlineVariant,
                                shape = RoundedCornerShape(17.dp)
                            )
                            .clickable { applyPreset(p) }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = p,
                            maxLines = 1,
                            style = TextStyle(
                                color = if (isSel) onAccentColor else colors.text,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 10 Frequency Sliders
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .morpheScrollbar(scrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (index in freqLabels.indices) {
                    val freq = freqLabels[index]
                    val gain = currentGains.getOrElse(index) { 0 }
                    val sign = if (gain > 0) "+" else ""

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.text.copy(alpha = 0.05f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(freq, style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                            BasicText("$sign$gain dB", style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Minus stepper
                            Box(
                                modifier = Modifier
                                    .touchTarget()
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.text.copy(alpha = 0.08f))
                                    .clickable {
                                        currentGains[index] = (gain - 1).coerceIn(-12, 12)
                                        currentPreset = "Custom"
                                        customCurve = currentGains.toList()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("-", style = TextStyle(color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                            }

                            // Visual bar
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(colors.text.copy(alpha = 0.15f))
                                )
                                val fraction = (gain + 12f) / 24f
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction.coerceIn(0.01f, 1f))
                                        .height(6.dp)
                                        .align(Alignment.CenterStart)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(colors.accent)
                                )
                            }

                            // Plus stepper
                            Box(
                                modifier = Modifier
                                    .touchTarget()
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.text.copy(alpha = 0.08f))
                                    .clickable {
                                        currentGains[index] = (gain + 1).coerceIn(-12, 12)
                                        currentPreset = "Custom"
                                        customCurve = currentGains.toList()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("+", style = TextStyle(color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Reset EQ Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.text.copy(alpha = 0.08f))
                        .clickable { applyPreset("Flat") },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("Reset EQ", maxLines = 1, style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }

                // Save & Apply Button
                Box(
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .clickable {
                            onSave(currentPreset, currentGains.toList())
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("Save & Apply", maxLines = 1, style = TextStyle(color = onAccentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

