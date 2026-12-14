package com.freedom.player.feature.player

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.ui.FreedomPalette
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.VideoFilterPresets
import com.freedom.player.core.data.VideoFilterProfile
import com.freedom.player.core.network.fcast.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*
import `is`.xyz.mpv.MPVLib
import kotlin.math.roundToInt


// -------------------------------------------------------------------------------------------------
// CATEGORY 2: VIDEO & DISPLAY
// -------------------------------------------------------------------------------------------------
@Composable
internal fun VideoDisplayCategoryPage(
    state: PlayerState,
    isPortrait: Boolean,
    onNavigate: (PlaybackMenuPage) -> Unit
) {
    val currentPreset = VideoFilterPresets.getProfile(state.videoFilterPreset)
    val equalizerBadge = if (state.videoFilterPreset != VideoFilterPresets.PRESET_OFF && state.videoFilterPreset != VideoFilterPresets.PRESET_CUSTOM) {
        currentPreset.name
    } else if (state.videoFilterPreset == VideoFilterPresets.PRESET_CUSTOM || state.videoBrightness != 0 || state.videoContrast != 0 || state.videoSaturation != 0 || state.videoGamma != 0 || state.videoHue != 0 || state.videoSharpen != 0 || state.videoFilmGrain != 0) {
        "Custom"
    } else {
        "Normal"
    }

    val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(state.videoPath)
    if (ytSession != null) {
        MenuOptionRow(
            icon = { HardwareChipIcon(color = Color(0xFFEF4444)) },
            title = "Video Quality",
            badge = ytSession.activeQuality?.label ?: "Auto",
            onClick = { onNavigate(PlaybackMenuPage.YOUTUBE_QUALITY) }
        )
    }

    MenuOptionRow(
        icon = { AspectRatioIcon(color = Color(0xFFFBBF24)) },
        title = "Aspect Ratio",
        badge = state.aspectMode.label,
        onClick = { onNavigate(PlaybackMenuPage.ASPECT) }
    )
    MenuOptionRow(
        icon = { EqualizerSlidersIcon(color = Color(0xFFFB7185)) },
        title = "Video Equalizer & Filters",
        badge = equalizerBadge,
        onClick = { onNavigate(PlaybackMenuPage.VIDEO_ADJUST) }
    )
    MenuOptionRow(
        icon = { InterfaceGridIcon(color = Color(0xFF38BDF8)) },
        title = "Interface Icons & Layout",
        badge = "Customize",
        onClick = { onNavigate(PlaybackMenuPage.INTERFACE_ICONS) }
    )
    MenuOptionRow(
        icon = { HardwareChipIcon(color = Color(0xFFA78BFA)) },
        title = "Hardware Decoder",
        badge = state.effectiveDecoderBadge,
        onClick = { onNavigate(PlaybackMenuPage.DECODER) }
    )
    MenuOptionRow(
        icon = { ScreenRotateIcon(color = Color(0xFF10B981)) },
        title = "Video Rotation & Flip",
        badge = if (state.videoRotate == 0 && !state.isFlippedHorizontally) "0° (Standard)" else "${state.videoRotate}°" + (if (state.isFlippedHorizontally) " • Flipped" else ""),
        onClick = { onNavigate(PlaybackMenuPage.VIDEO_ROTATION) }
    )
    MenuOptionRow(
        icon = { ScreenRotateIcon(color = Color(0xFF34D399)) },
        title = "Screen Orientation",
        badge = if (isPortrait) "Switch to Landscape" else "Switch to Portrait",
        hasArrow = false,
        onClick = {
            state.orientationMode = if (isPortrait) PlayerOrientationMode.LANDSCAPE else PlayerOrientationMode.PORTRAIT
        }
    )
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: ASPECT RATIO
// -------------------------------------------------------------------------------------------------
@Composable
internal fun AspectMenuPage(state: PlayerState) {
    AspectMode.entries.forEach { mode ->
        MenuRadioRow(
            label = mode.label,
            subtitle = mode.description,
            selected = (state.aspectMode == mode),
            onSelect = {
                state.aspectMode = mode
                MPVLib.setPropertyString("video-aspect-override", mode.mpvAspect)
                MPVLib.setPropertyDouble("panscan", mode.panscan)
                MPVLib.setPropertyBoolean("keepaspect", mode.keepAspect)
                MPVLib.setPropertyBoolean("video-unscaled", mode.unscaled)
                state.showToast("Aspect: ${mode.label}")
            }
        )
    }
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: VIDEO EQUALIZER & TEXTURE (SPLIT TABS & HORIZONTAL-ONLY DRAGS)
// -------------------------------------------------------------------------------------------------
@Composable
internal fun VideoAdjustMenuPage(state: PlayerState) {
    val colors = LocalFreedomColors.current
    var activeTab by remember { mutableStateOf(0) } // 0: Color & Exposure, 1: Texture & Clarity

    // Action bar: Reset All & Center Video
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .touchTarget()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { state.resetVideoAdjustments() }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            BasicText("Reset All", style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 12.sp, fontWeight = FontWeight.Bold))
        }

        Box(
            modifier = Modifier
                .touchTarget()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { state.centerVideo(); state.showToast("Video Centered") }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            BasicText("Center Video", style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold))
        }
    }

    val currentPreset = VideoFilterPresets.getProfile(state.videoFilterPreset)

    // Preset Selector Row (Horizontal Capsule Chips)
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Filter Presets",
                style = TextStyle(color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            )
            BasicText(
                currentPreset.name,
                style = TextStyle(color = colors.accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
        ) {
            items(VideoFilterPresets.ALL_PRESETS) { preset ->
                val isSelected = (state.videoFilterPreset.equals(preset.id, ignoreCase = true))
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) colors.accent else Color.White.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            if (isSelected) colors.accent else Color.White.copy(alpha = 0.12f),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            state.applyVideoFilter(preset)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        preset.name,
                        style = TextStyle(
                            color = if (isSelected) Color.Black else Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        BasicText(
            currentPreset.description,
            style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }

    // Segmented Tab Switcher (Color & Exposure vs Texture & Clarity)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (activeTab == 0) colors.accent else Color.Transparent)
                .clickable { activeTab = 0 }
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                "Color & Exposure",
                style = TextStyle(
                    color = if (activeTab == 0) Color.Black else Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (activeTab == 1) colors.accent else Color.Transparent)
                .clickable { activeTab = 1 }
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                "Texture & Clarity",
                style = TextStyle(
                    color = if (activeTab == 1) Color.Black else Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }

    Spacer(Modifier.height(10.dp))

    if (activeTab == 0) {
        // Tab 0: Color & Exposure (5 Sliders: Brightness, Contrast, Saturation, Gamma, Hue)
        MenuSliderRow(
            label = "Brightness",
            valueText = "${state.videoBrightness}",
            value = state.videoBrightness.toFloat(),
            valueRange = -100f..100f,
            onValueChange = { 
                state.setBrightness(it.roundToInt())
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            },
            onStep = { delta -> 
                state.setBrightness(state.videoBrightness + delta)
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            },
            onReset = { 
                state.setBrightness(0)
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            }
        )

        MenuSliderRow(
            label = "Contrast",
            valueText = "${state.videoContrast}",
            value = state.videoContrast.toFloat(),
            valueRange = -100f..100f,
            onValueChange = { 
                state.setContrast(it.roundToInt())
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            },
            onStep = { delta -> 
                state.setContrast(state.videoContrast + delta)
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            },
            onReset = { 
                state.setContrast(0)
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            }
        )

        MenuSliderRow(
            label = "Saturation",
            valueText = "${state.videoSaturation}",
            value = state.videoSaturation.toFloat(),
            valueRange = -100f..100f,
            onValueChange = { 
                state.setSaturation(it.roundToInt())
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            },
            onStep = { delta -> 
                state.setSaturation(state.videoSaturation + delta)
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            },
            onReset = { 
                state.setSaturation(0)
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            }
        )

        MenuSliderRow(
            label = "Gamma",
            valueText = "${state.videoGamma}",
            value = state.videoGamma.toFloat(),
            valueRange = -100f..100f,
            onValueChange = { 
                state.setGamma(it.roundToInt())
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            },
            onStep = { delta -> 
                state.setGamma(state.videoGamma + delta)
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            },
            onReset = { 
                state.setGamma(0)
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            }
        )

        MenuSliderRow(
            label = "Hue (Color Tint)",
            valueText = "${state.videoHue}",
            value = state.videoHue.toFloat(),
            valueRange = -100f..100f,
            onValueChange = { 
                state.setHue(it.roundToInt())
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            },
            onStep = { delta -> 
                state.setHue(state.videoHue + delta)
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            },
            onReset = { 
                state.setHue(0)
                state.videoFilterPreset = VideoFilterPresets.PRESET_CUSTOM
            }
        )
    } else {
        // Tab 1: Texture & Clarity
        MenuSliderRow(
            label = "Sharpness",
            valueText = "${state.videoSharpen}",
            value = state.videoSharpen.toFloat(),
            valueRange = -10f..10f,
            onValueChange = { state.setSharpen(it.roundToInt()) },
            onStep = { delta -> state.setSharpen(state.videoSharpen + delta) },
            onReset = { state.setSharpen(0) }
        )

        MenuSliderRow(
            label = "Film Grain / Texture",
            valueText = "${state.videoFilmGrain}%",
            value = state.videoFilmGrain.toFloat(),
            valueRange = 0f..100f,
            onValueChange = { state.setFilmGrain(it.roundToInt()) },
            onStep = { delta -> state.setFilmGrain(state.videoFilmGrain + delta) },
            onReset = { state.setFilmGrain(0) }
        )

        Spacer(Modifier.height(6.dp))
        BasicText("Denoise (Noise Smoothing)", style = TextStyle(color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Medium))
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Off", "Light", "Medium", "High").forEach { preset ->
                val isSelected = (state.videoDenoise == preset)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) colors.accent else Color.White.copy(alpha = 0.08f))
                        .clickable { state.setDenoise(preset) }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        preset,
                        style = TextStyle(
                            color = if (isSelected) Color.Black else Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        MenuSwitchRow(
            title = "Deband Filter",
            subtitle = "Smooth out harsh video color gradients",
            checked = state.videoDeband,
            onCheckedChange = { state.setDeband(it) }
        )
    }
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: HARDWARE DECODER
// -------------------------------------------------------------------------------------------------
@Composable
internal fun DecoderMenuPage(state: PlayerState) {
    val colors = LocalFreedomColors.current
    val decoderOptions = listOf(
        Triple("HW", "Direct Surface (Recommended)", "Zero-copy hardware decoding • Lowest battery"),
        Triple("HW+", "Hardware Copy", "Hardware decoding with texture copy for video filters"),
        Triple("SW", "Software Decoding", "CPU-based decoding • Maximum compatibility")
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        decoderOptions.forEach { (code, title, desc) ->
            val isSelected = (state.effectiveDecoderBadge == code)
            val isUnsupported = (code != "SW" && state.isHwDecoderUnsupported)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) colors.accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f))
                    .border(
                        1.dp,
                        if (isSelected) colors.accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        state.setDecoderMode(code)
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) colors.accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        HardwareChipIcon(
                            color = if (isSelected) colors.accent else Color.White,
                            size = 18.dp
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BasicText(
                                code,
                                style = TextStyle(
                                    color = if (isSelected) colors.accent else Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            BasicText(
                                "• $title",
                                style = TextStyle(
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            desc,
                            style = TextStyle(
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Radio circle
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(
                                if (isSelected) colors.accent else Color.Transparent,
                                CircleShape
                            )
                            .border(
                                1.5.dp,
                                if (isSelected) colors.accent else Color.White.copy(alpha = 0.35f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(Color.Black, CircleShape)
                            )
                        }
                    }
                }

                // If unsupported on this device for the current video: round slash "no entry" icon on the card corner
                if (isUnsupported) {
                    ProhibitedSlashIcon(
                        color = Color(0xFFFFB74D),
                        size = 14.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                    )
                }
            }
        }
    }
}


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: VIDEO ROTATION & FLIP
// -------------------------------------------------------------------------------------------------
@Composable
internal fun VideoRotationMenuPage(state: PlayerState) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        BasicText(
            text = "Video Frame Correction applies only to the current video. Next videos automatically start in standard 0° orientation.",
            style = TextStyle(color = Color.White.copy(alpha = 0.65f), fontSize = 11.5.sp)
        )
    }
    Spacer(Modifier.height(10.dp))

    MenuSectionTitle("ROTATION ANGLE")
    val angles = listOf(
        0 to "0° (Standard)",
        90 to "90° (Clockwise)",
        180 to "180° (Inverted)",
        270 to "270° (Counter-Clockwise)"
    )

    angles.forEach { (deg, label) ->
        MenuRadioRow(
            label = label,
            selected = state.videoRotate == deg,
            onSelect = { state.setVideoRotation(deg) }
        )
    }

    Spacer(Modifier.height(14.dp))
    MenuSectionTitle("FLIP & MIRROR")

    MenuSwitchRow(
        title = "Flip Video Horizontally (Mirror)",
        checked = state.isFlippedHorizontally,
        onCheckedChange = { state.toggleHorizontalFlip() }
    )

    BasicText(
        text = "Fixes reversed front-camera recordings or mirrored web streams by horizontally inverting the GPU video pipeline.",
        style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 11.5.sp),
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
    )

    Spacer(Modifier.height(16.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { state.resetRotationAndFlip() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            "↺ Reset Rotation & Mirror",
            style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
internal fun YouTubeQualityMenuPage(
    state: PlayerState,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val session = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(state.videoPath)
    if (session == null) {
        BasicText(
            text = "Quality selection is only available for YouTube streams.",
            style = TextStyle(color = colors.textSecondary, fontSize = 13.sp),
            modifier = Modifier.padding(16.dp)
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        session.resolved.qualities.forEachIndexed { index, quality ->
            val isSelected = index == session.activeQualityIndex
            val subtitle = buildString {
                if (quality.codecLabel.isNotBlank()) append(quality.codecLabel)
                if (quality.formatName.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(quality.formatName)
                }
                if (!quality.isMuxed) {
                    if (isNotEmpty()) append(" • ")
                    append("DASH + Audio")
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) colors.playerAccent.copy(alpha = 0.16f) else colors.surfaceContainer)
                    .border(
                        width = if (isSelected) 1.dp else 0.dp,
                        color = if (isSelected) colors.playerAccent.copy(alpha = 0.5f) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        if (!isSelected) {
                            state.onSelectYouTubeQuality?.invoke(index)
                        }
                        onDismiss()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = quality.label,
                        style = TextStyle(
                            color = if (isSelected) colors.playerAccent else colors.text,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        BasicText(
                            text = subtitle,
                            style = TextStyle(color = colors.textSecondary, fontSize = 11.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isSelected) {
                    BasicText(
                        text = "✓",
                        style = TextStyle(color = colors.playerAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

