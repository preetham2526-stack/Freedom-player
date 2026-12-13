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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.ui.components.touchTarget
import kotlin.math.roundToInt

/**
 * Dedicated Atmosphere Bottom Sheet for configuring Ambient Glow (Reactive Bias Light).
 * 
 * Provides:
 * 1. Master Toggle (Enabled / Disabled) with live haptic feedback.
 * 2. Visual WYSIWYG Miniature Preview showing the glow falloff in letterbox or perimeter mode.
 * 3. Color Source (Player Accent, Cinema Warm 2700K, Cinema Daylight 6500K, Custom Hex/Swatches).
 * 4. Target Area (Letterbox Voids only vs Full Perimeter Surround).
 * 5. Intensity / Opacity slider (5% to 60%).
 * 6. Glow Spread / Falloff Radius (20dp to 140dp).
 * 7. Visibility Mode (Always During Playback, Controls Only, Playback Only).
 * 8. Sticky Action Bar: [ ✕ Cancel ] and [ ✓ Save & Apply ].
 */
@Composable
fun StudioAmbientGlowBottomSheet(
    config: StudioLayoutConfig,
    onUpdateConfig: (StudioLayoutConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)

    var enabled by remember { mutableStateOf(config.ambientGlowEnabled) }
    var mode by remember {
        mutableStateOf(if (config.ambientGlowMode == "accent" || config.ambientGlowMode.isBlank()) "cool_cinema" else config.ambientGlowMode)
    }
    var colorHex by remember { mutableStateOf(config.ambientGlowColorHex) }
    var intensity by remember { mutableStateOf(config.ambientGlowIntensity) }
    var spreadDp by remember { mutableStateOf(config.ambientGlowSpreadDp) }
    var target by remember { mutableStateOf(config.ambientGlowTarget) }
    var visibility by remember { mutableStateOf(config.ambientGlowVisibility) }

    val resolvedColor = remember(mode, colorHex) {
        when (mode) {
            "cinema_warm" -> Color(0xFFFFE0B2) // 2700K Warm Bias
            "cinema_daylight" -> Color(0xFFE0F7FA) // 6500K Reference Neutral Bias
            "custom" -> runCatching { Color(android.graphics.Color.parseColor(colorHex)) }.getOrDefault(Color(0xFF4FC3F7))
            else -> Color(0xFF4FC3F7) // "cool_cinema" (never tied to playerAccent)
        }
    }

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
                                "AMBIENT GLOW / BIAS LIGHT",
                                style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (enabled) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                BasicText(
                                    if (enabled) "ON" else "OFF",
                                    style = TextStyle(
                                        color = if (enabled) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        BasicText(
                            "Atmospheric diffuse lighting for letterbox voids and display borders",
                            style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 11.5.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(StudioDesignTokens.Surface2)
                                .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText("✕", style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                }

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Live Miniature Stage
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                            .border(1.dp, StudioDesignTokens.HairlineStrong, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (enabled) {
                            val glowAlpha = (intensity * 1.4f).coerceIn(0.1f, 0.85f)
                            val washColor = resolvedColor.copy(alpha = glowAlpha)
                            when (target) {
                                "sides" -> {
                                    Box(modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight().width(42.dp).background(washColor))
                                    Box(modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(42.dp).background(washColor))
                                }
                                "letterbox" -> {
                                    Box(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(30.dp).background(washColor))
                                    Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(30.dp).background(washColor))
                                }
                                else -> {
                                    Box(modifier = Modifier.fillMaxSize().background(washColor))
                                }
                            }
                        }

                        // Simulated 16:9 or 21:9 Video Frame in the middle
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF1E212D))
                                .border(0.75.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "VIDEO SURFACE",
                                style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }

                    // 2. Master Toggle Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, if (enabled) StudioDesignTokens.AccentPrimary.copy(alpha = 0.4f) else StudioDesignTokens.BorderHairline, RoundedCornerShape(12.dp))
                            .clickable {
                                enabled = !enabled
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                "Enable Ambient Glow",
                                style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            )
                            BasicText(
                                "Projects smooth diffused bias illumination around playback canvas",
                                style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 11.5.sp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(width = 46.dp, height = 26.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (enabled) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface4)
                                .padding(2.dp),
                            contentAlignment = if (enabled) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (enabled) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.InkMuted)
                            )
                        }
                    }

                    // 3. Color Source Mode
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BasicText("GLOW COLOR SOURCE", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "cool_cinema" to "Cool Cinema",
                                "cinema_warm" to "2700K Warm",
                                "cinema_daylight" to "6500K Day",
                                "custom" to "Custom"
                            ).forEach { (mKey, mLabel) ->
                                val isSelected = mode == mKey
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface2)
                                        .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            mode = mKey
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        mLabel,
                                        style = TextStyle(
                                            color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Custom color swatches when custom is active
                        if (mode == "custom") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    "#00E5FF", // Cyan
                                    "#FFB300", // Amber
                                    "#D500F9", // Purple
                                    "#00E676", // Emerald
                                    "#FF1744", // Crimson
                                    "#3D5AFE", // Indigo
                                    "#FFFFFF"  // Pure White
                                ).forEach { hex ->
                                    val isColorSelected = colorHex.equals(hex, ignoreCase = true)
                                    val chipColor = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.White)
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(chipColor)
                                            .border(if (isColorSelected) 2.5.dp else 1.dp, if (isColorSelected) Color.White else Color.Black.copy(alpha = 0.4f), CircleShape)
                                            .clickable {
                                                colorHex = hex
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                    )
                                }
                            }
                        }
                    }

                    // 4. Target Area
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BasicText("TARGET AREA", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "sides" to "Sides (Pillarbox)",
                                "letterbox" to "Top & Bottom",
                                "perimeter" to "360° Surround"
                            ).forEach { (tKey, tLabel) ->
                                val isSelected = target == tKey
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface2)
                                        .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            target = tKey
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        tLabel,
                                        style = TextStyle(
                                            color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextPrimary,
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

                    // 5. Opacity / Intensity
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText("GLOW INTENSITY", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            BasicText("${(intensity * 100).roundToInt()}%", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.15f to "15% Subtle", 0.25f to "25% Balanced", 0.40f to "40% Rich", 0.55f to "55% Vivid").forEach { (v, lbl) ->
                                val isSel = (intensity * 100).roundToInt() == (v * 100).roundToInt()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface2)
                                        .border(1.dp, if (isSel) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            intensity = v
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        lbl,
                                        style = TextStyle(
                                            color = if (isSel) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 6. Glow Spread Falloff
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText("GLOW SPREAD RADIUS", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            BasicText("${spreadDp.roundToInt()}dp", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(30f to "30dp Tight", 60f to "60dp Medium", 90f to "90dp Wide", 120f to "120dp Deep").forEach { (v, lbl) ->
                                val isSel = spreadDp.roundToInt() == v.roundToInt()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface2)
                                        .border(1.dp, if (isSel) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            spreadDp = v
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        lbl,
                                        style = TextStyle(
                                            color = if (isSel) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 7. Visibility Trigger
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BasicText("ACTIVE TIMING", style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "always" to "Always (Playback)",
                                "controls_only" to "Controls Only",
                                "playback_only" to "Controls Hidden"
                            ).forEach { (vKey, vLabel) ->
                                val isSelected = visibility == vKey
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface2)
                                        .border(1.dp, if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline, RoundedCornerShape(8.dp))
                                        .clickable {
                                            visibility = vKey
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        vLabel,
                                        style = TextStyle(
                                            color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextPrimary,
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
                }

                // Sticky Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Cancel
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface3)
                            .border(1.dp, StudioDesignTokens.HairlineStrong, RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✕  Cancel", style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }

                    // Save & Apply
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.AccentPrimary)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val updated = config.copy(
                                    ambientGlowEnabled = enabled,
                                    ambientGlowMode = mode,
                                    ambientGlowColorHex = colorHex,
                                    ambientGlowIntensity = intensity,
                                    ambientGlowSpreadDp = spreadDp,
                                    ambientGlowTarget = target,
                                    ambientGlowVisibility = visibility
                                )
                                onUpdateConfig(updated)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✓  Save & Apply", style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinSpacer() {
    Spacer(Modifier.height(0.dp))
}
