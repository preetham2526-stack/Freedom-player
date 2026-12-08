package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.MorpheSwitch
import com.freedom.player.core.ui.components.SeekbarPinDialog
import com.freedom.player.core.ui.components.SeekbarPinDefaults
import com.freedom.player.core.ui.components.formatSeekbarPinSummary
import com.freedom.player.core.ui.components.isCircularPinSeekbarStyle

/**
 * Dedicated modal inside Layout Studio for viewing and tweaking all 28 Playback & Gesture
 * experience settings encapsulated within the active StudioLayoutConfig preset.
 */
@Composable
fun StudioExperienceSettingsModal(
    config: StudioLayoutConfig,
    onUpdateConfig: (StudioLayoutConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var showSeekbarPinDialog by remember { mutableStateOf(false) }
    val colors = LocalFreedomColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioDesignTokens.ScrimModalDim)
                .clickable { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.90f)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(Color(0xFF14171A))
                    .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .clickable(enabled = false) {} // Catch click bubbling
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Drag Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp, bottom = 6.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                )
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        BasicText(
                            text = "Playback & Gesture Settings",
                            style = TextStyle(
                                color = StudioDesignTokens.InkPrimary,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = "Saved directly into this preset package.",
                            style = TextStyle(
                                color = StudioDesignTokens.InkMuted,
                                fontSize = 11.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Close [ ✕ ] button
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "✕",
                            style = TextStyle(
                                color = StudioDesignTokens.InkSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Scrollable Settings Content
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // SECTION 1: WINDOW & INSETS
                    item {
                        ExperienceSectionHeader("1. Controls & Display Insets")
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Controls Timeout",
                            options = listOf("2s" to 2, "3s" to 3, "5s" to 5, "10s" to 10),
                            selected = config.controlsTimeoutSeconds,
                            onSelect = { onUpdateConfig(config.copy(controlsTimeoutSeconds = it)) }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Controls Animation",
                            options = listOf(
                                "Fade" to "fade",
                                "YT Fade" to "youtube_fade",
                                "Staggered" to "staggered",
                                "Dissolve" to "dissolve",
                                "Instant" to "instant"
                            ),
                            selected = config.controlsAnimation,
                            onSelect = { onUpdateConfig(config.copy(controlsAnimation = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Show Status Bar with Controls",
                            description = "Keep system clock and battery visible during OSD",
                            checked = config.showStatusBarInPlayer,
                            onCheckedChange = { onUpdateConfig(config.copy(showStatusBarInPlayer = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Show Navigation Bar with Controls",
                            description = if (config.showNavBarInPlayer)
                                "Keep Android navigation bar visible during OSD"
                            else
                                "Controls extend edge-to-edge; navigation bar stays hidden until swiped from edge",
                            checked = config.showNavBarInPlayer,
                            onCheckedChange = { onUpdateConfig(config.copy(showNavBarInPlayer = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Transparent Landscape Status Bar",
                            description = "Overlay status bar seamlessly over video in landscape",
                            checked = config.transparentStatusBarInLandscape,
                            onCheckedChange = { onUpdateConfig(config.copy(transparentStatusBarInLandscape = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Transparent Landscape Navigation Bar",
                            description = "Overlay navigation bar seamlessly over video in landscape",
                            checked = config.transparentNavBarInLandscape,
                            onCheckedChange = { onUpdateConfig(config.copy(transparentNavBarInLandscape = it)) }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Default Aspect Ratio",
                            options = listOf("FIT" to "FIT", "STRETCH" to "STRETCH", "CROP" to "CROP", "16:9" to "16:9", "4:3" to "4:3"),
                            selected = config.defaultAspectMode,
                            onSelect = { onUpdateConfig(config.copy(defaultAspectMode = it)) }
                        )
                    }

                    // SECTION 2: TIMELINE & SEEKBAR
                    item {
                        ExperienceSectionHeader("2. Timeline & Seekbar")
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Seekbar Style",
                            options = listOf(
                                "YouTube" to "youtube",
                                "mpv" to "mpv-android",
                                "Flow" to "flow",
                                "MX" to "mx",
                                "Minimal" to "minimal",
                                "Glow" to "gradient"
                            ),
                            selected = config.progressBarStyle,
                            onSelect = { onUpdateConfig(config.copy(progressBarStyle = it)) }
                        )
                    }
                    item {
                        val isMx = config.progressBarStyle.lowercase() == "mx"
                        val thicknessOptions = if (isMx) {
                            listOf("Thin (5dp)" to "thin", "Med (8dp)" to "medium", "Thick (11dp)" to "thick")
                        } else {
                            listOf("Thin (1.8dp)" to "thin", "Med (4dp)" to "medium", "Thick (7dp)" to "thick")
                        }
                        val isPreset = config.progressBarThickness.lowercase() in listOf("thin", "medium", "thick")
                        ExperienceSegmentedRow(
                            label = "Seekbar Thickness",
                            options = thicknessOptions,
                            selected = if (isPreset) config.progressBarThickness.lowercase() else "",
                            onSelect = { onUpdateConfig(config.copy(progressBarThickness = it)) }
                        )
                    }
                    item {
                        val isMx = config.progressBarStyle.lowercase() == "mx"
                        val currentThicknessFloat = when (config.progressBarThickness.lowercase()) {
                            "thin" -> if (isMx) 5.0f else 1.8f
                            "thick" -> if (isMx) 11.0f else 7.0f
                            "medium" -> if (isMx) 8.0f else 4.0f
                            else -> config.progressBarThickness.removePrefix("custom_").toFloatOrNull() ?: (if (isMx) 8.0f else 4.0f)
                        }
                        val minDp = if (isMx) 3.0f else 1.0f
                        val maxDp = if (isMx) 16.0f else 14.0f
                        ExperienceThicknessSliderRow(
                            label = "Fine-Tune Thickness",
                            value = currentThicknessFloat,
                            range = minDp..maxDp,
                            onValueChange = { newFloat ->
                                val rounded = (newFloat * 10f).roundToInt() / 10f
                                val modeStr = when {
                                    !isMx && rounded == 1.8f -> "thin"
                                    !isMx && rounded == 4.0f -> "medium"
                                    !isMx && rounded == 7.0f -> "thick"
                                    isMx && rounded == 5.0f -> "thin"
                                    isMx && rounded == 8.0f -> "medium"
                                    isMx && rounded == 11.0f -> "thick"
                                    else -> rounded.toString()
                                }
                                onUpdateConfig(config.copy(progressBarThickness = modeStr))
                            }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Seekbar Color",
                            options = listOf(
                                "Default" to "default",
                                "Cyan" to "#00E5FF",
                                "Red" to "#FF0033",
                                "Amber" to "#FFB300",
                                "Green" to "#00E676"
                            ),
                            selected = config.progressBarColorHex,
                            onSelect = { onUpdateConfig(config.copy(progressBarColorHex = it)) }
                        )
                    }
                    if (isCircularPinSeekbarStyle(config.progressBarStyle)) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                    .clickable { showSeekbarPinDialog = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f, fill = false).padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    BasicText(
                                        text = "Draggable Pin (Landscape)",
                                        style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    BasicText(
                                        text = formatSeekbarPinSummary(
                                            pinStyle = config.progressBarPinStyle,
                                            pinSize = config.progressBarPinSize,
                                            pinExcitedSize = config.progressBarPinExcitedSize,
                                            pinColor = config.progressBarPinColorHex
                                        ),
                                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicText(
                                    text = "Customize ›",
                                    style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Enable Chapters in Seekbar",
                            description = "Draw chapter tick dividers across timeline track",
                            checked = config.enableChaptersInSeekbar,
                            onCheckedChange = { onUpdateConfig(config.copy(enableChaptersInSeekbar = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Floating Thumbnail Preview",
                            description = "Show 16:9 scene preview card above thumb while scrubbing",
                            checked = config.enableSeekbarThumbnailPreview,
                            onCheckedChange = { onUpdateConfig(config.copy(enableSeekbarThumbnailPreview = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Pull-Up Filmstrip Gallery",
                            description = "Expand continuous filmstrip shelf when pulling thumb upward",
                            checked = config.enableSeekbarFilmstripGallery,
                            onCheckedChange = { onUpdateConfig(config.copy(enableSeekbarFilmstripGallery = it)) }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Scrubbing Engine",
                            options = listOf("YouTube Engine" to "youtube", "MPV Engine" to "mpv"),
                            selected = config.scrubbingEngine,
                            onSelect = { onUpdateConfig(config.copy(scrubbingEngine = it)) }
                        )
                    }
                    if (config.scrubbingEngine == "mpv") {
                        item {
                            ExperienceSegmentedRow(
                                label = "MPV Seeking Precision",
                                options = listOf("Fast (Keyframe)" to "fast", "Exact" to "exact"),
                                selected = config.mpvSeekPrecision,
                                onSelect = { onUpdateConfig(config.copy(mpvSeekPrecision = it)) }
                            )
                        }
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Tap to Seek",
                            description = "Instantly jump playhead to tapped coordinate on seekbar",
                            checked = config.tapToSeek,
                            onCheckedChange = { onUpdateConfig(config.copy(tapToSeek = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Fine Scrubbing",
                            description = "Vertical drag expands timeline resolution for micro-seeking",
                            checked = config.enableFineScrubbing,
                            onCheckedChange = { onUpdateConfig(config.copy(enableFineScrubbing = it)) }
                        )
                    }

                    // SECTION 3: GESTURES & HUD
                    item {
                        ExperienceSectionHeader("3. Gestures & Swipe HUDs")
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Swipe Indicator Style",
                            options = listOf(
                                "Default" to "vertical_default",
                                "Morphe" to "morphe_vertical",
                                "iOS Pill" to "ios_pill",
                                "Flow Wavy" to "m3_wavy",
                                "Ring" to "circular"
                            ),
                            selected = config.swipeOverlayStyle,
                            onSelect = { style ->
                                onUpdateConfig(config.copy(swipeOverlayStyle = style))
                            }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Swipe HUD Container",
                            options = listOf(
                                "Default" to "default",
                                "Studio Pill" to "studio_pill",
                                "Frameless" to "frameless"
                            ),
                            selected = config.swipeOverlayContainerMode,
                            onSelect = { mode ->
                                onUpdateConfig(config.copy(swipeOverlayContainerMode = mode))
                            }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Horizontal Swipe to Seek",
                            description = "Slide finger left/right across display to seek position",
                            checked = config.enableSeekSwipe,
                            onCheckedChange = { onUpdateConfig(config.copy(enableSeekSwipe = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Volume Swipe (Right Edge)",
                            description = "Vertical swipe on right half adjusts media volume",
                            checked = config.enableVolumeSwipe,
                            onCheckedChange = { onUpdateConfig(config.copy(enableVolumeSwipe = it)) }
                        )
                    }
                    if (config.enableVolumeSwipe) {
                        item {
                            ExperienceSegmentedRow(
                                label = "Volume HUD Color",
                                options = listOf(
                                    "Default" to "",
                                    "Cyan" to "#00E5FF",
                                    "Amber" to "#FFB300",
                                    "Green" to "#00E676",
                                    "Purple" to "#B388FF"
                                ),
                                selected = config.customVolumeColorHex,
                                onSelect = { onUpdateConfig(config.copy(customVolumeColorHex = it)) }
                            )
                        }
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Brightness Swipe (Left Edge)",
                            description = "Vertical swipe on left half adjusts screen backlight",
                            checked = config.enableBrightnessSwipe,
                            onCheckedChange = { onUpdateConfig(config.copy(enableBrightnessSwipe = it)) }
                        )
                    }
                    if (config.enableBrightnessSwipe) {
                        item {
                            ExperienceSegmentedRow(
                                label = "Brightness HUD Color",
                                options = listOf(
                                    "Default" to "",
                                    "Amber" to "#FFB300",
                                    "Cyan" to "#00E5FF",
                                    "Green" to "#00E676",
                                    "Purple" to "#B388FF"
                                ),
                                selected = config.customBrightnessColorHex,
                                onSelect = { onUpdateConfig(config.copy(customBrightnessColorHex = it)) }
                            )
                        }
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Top Zone Swipe for Speed",
                            description = "Swipe left/right on top 15% edge to modulate playback rate",
                            checked = config.enableSpeedSwipe,
                            onCheckedChange = { onUpdateConfig(config.copy(enableSpeedSwipe = it)) }
                        )
                    }

                    // SECTION 4: TAP PHYSICS & HOLD VELOCITY
                    item {
                        ExperienceSectionHeader("4. Tap & Hold Physics")
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Double Tap Seek Interval",
                            options = listOf("5s" to 5, "10s" to 10, "15s" to 15, "20s" to 20, "30s" to 30),
                            selected = config.doubleTapSeekSeconds,
                            onSelect = { onUpdateConfig(config.copy(doubleTapSeekSeconds = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Double Tap Seek Animation",
                            description = "Display animated ripple arrows on quick jump taps",
                            checked = config.doubleTapSeekAnimation,
                            onCheckedChange = { onUpdateConfig(config.copy(doubleTapSeekAnimation = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Double Tap Center to Play/Pause",
                            description = "Double tap display center to toggle playback",
                            checked = config.doubleTapCenterPlayPause,
                            onCheckedChange = { onUpdateConfig(config.copy(doubleTapCenterPlayPause = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Enable Press & Hold Acceleration",
                            description = "Long pressing display accelerates playback rate",
                            checked = config.pressHold2x,
                            onCheckedChange = { onUpdateConfig(config.copy(pressHold2x = it)) }
                        )
                    }
                    if (config.pressHold2x) {
                        item {
                            ExperienceSegmentedRow(
                                label = "Press & Hold Speed Multiplier",
                                options = listOf("1.5x" to 1.5f, "2.0x" to 2.0f, "2.5x" to 2.5f, "3.0x" to 3.0f),
                                selected = config.pressHoldSpeed,
                                onSelect = { onUpdateConfig(config.copy(pressHoldSpeed = it)) }
                            )
                        }
                    }

                    // SECTION 5: HAPTICS & AUTOMATION
                    item {
                        ExperienceSectionHeader("5. Tactile Haptics & Automation")
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Master Haptic Feedback",
                            description = "Vibrate subtly on gestures and interactive control hits",
                            checked = config.hapticFeedback,
                            onCheckedChange = { onUpdateConfig(config.copy(hapticFeedback = it)) }
                        )
                    }
                    if (config.hapticFeedback) {
                        item {
                            ExperienceSwitchRow(
                                label = "Haptic on Double Tap Seek",
                                checked = config.hapticSeek,
                                onCheckedChange = { onUpdateConfig(config.copy(hapticSeek = it)) }
                            )
                        }
                        item {
                            ExperienceSwitchRow(
                                label = "Haptic on Seekbar Scrubbing",
                                checked = config.hapticSeekbar,
                                onCheckedChange = { onUpdateConfig(config.copy(hapticSeekbar = it)) }
                            )
                        }
                        item {
                            ExperienceSwitchRow(
                                label = "Haptic on Volume / Brightness Limit",
                                checked = config.hapticVolumeBrightness,
                                onCheckedChange = { onUpdateConfig(config.copy(hapticVolumeBrightness = it)) }
                            )
                        }
                        item {
                            ExperienceSwitchRow(
                                label = "Haptic on Screen Lock Toggle",
                                checked = config.hapticLock,
                                onCheckedChange = { onUpdateConfig(config.copy(hapticLock = it)) }
                            )
                        }
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Play Next Video Automatically",
                            description = "Seamlessly roll into next library item when playback ends",
                            checked = config.autoPlayNext,
                            onCheckedChange = { onUpdateConfig(config.copy(autoPlayNext = it)) }
                        )
                    }

                    // SECTION 6: SUBTITLES & LANGUAGE
                    item {
                        ExperienceSectionHeader("6. Subtitles & Typography")
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Subtitles Enabled by Default",
                            description = "Automatically activate first available subtitle track on launch",
                            checked = config.subtitlesEnabledByDefault,
                            onCheckedChange = { onUpdateConfig(config.copy(subtitlesEnabledByDefault = it)) }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Default Subtitle Language",
                            options = listOf("Auto" to "auto", "English" to "en", "Japanese" to "ja", "Spanish" to "es"),
                            selected = config.defaultSubtitleLanguage,
                            onSelect = { onUpdateConfig(config.copy(defaultSubtitleLanguage = it)) }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Subtitle Font Size",
                            options = listOf("28sp" to 28, "34sp" to 34, "40sp" to 40, "48sp" to 48, "56sp" to 56),
                            selected = config.subtitleFontSize,
                            onSelect = { onUpdateConfig(config.copy(subtitleFontSize = it)) }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Subtitle Text Color",
                            options = listOf("White" to "#FFFFFF", "Yellow" to "#FFFF00", "Cyan" to "#00E5FF", "Green" to "#00E676"),
                            selected = config.subtitleTextColor,
                            onSelect = { onUpdateConfig(config.copy(subtitleTextColor = it)) }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Background Box Opacity",
                            options = listOf("None (0%)" to 0, "25%" to 25, "50%" to 50, "75%" to 75),
                            selected = config.subtitleBackgroundOpacity,
                            onSelect = { onUpdateConfig(config.copy(subtitleBackgroundOpacity = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "Bold Subtitle Text",
                            checked = config.subtitleBold,
                            onCheckedChange = { onUpdateConfig(config.copy(subtitleBold = it)) }
                        )
                    }
                    item {
                        ExperienceSwitchRow(
                            label = "High-Contrast Border Outline",
                            checked = config.subtitleBorderEnabled,
                            onCheckedChange = { onUpdateConfig(config.copy(subtitleBorderEnabled = it)) }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "ASS Override Mode",
                            options = listOf("Force" to "force", "Never" to "no", "Sign/Captions" to "yes"),
                            selected = config.subtitleAssOverride,
                            onSelect = { onUpdateConfig(config.copy(subtitleAssOverride = it)) }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Text Encoding",
                            options = listOf("Auto" to "auto", "UTF-8" to "UTF-8"),
                            selected = config.subtitleEncoding,
                            onSelect = { onUpdateConfig(config.copy(subtitleEncoding = it)) }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Vertical Screen Position",
                            options = listOf("Bottom (100)" to 100, "Mid-Low (90)" to 90, "Center (50)" to 50),
                            selected = config.subtitlePosition,
                            onSelect = { onUpdateConfig(config.copy(subtitlePosition = it)) }
                        )
                    }
                    item {
                        ExperienceSegmentedRow(
                            label = "Vertical Margin Y",
                            options = listOf("15" to 15, "30" to 30, "50" to 50, "80" to 80),
                            selected = config.subtitleMarginY,
                            onSelect = { onUpdateConfig(config.copy(subtitleMarginY = it)) }
                        )
                    }
                    item {
                        Spacer(Modifier.height(16.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Bottom Action Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioDesignTokens.AccentPrimary)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Done",
                        style = TextStyle(
                            color = Color.Black,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }

    if (showSeekbarPinDialog) {
        val trackColor = FreedomPalette.resolveProgressBarColor(config.progressBarColorHex, colors.playerAccent)
        SeekbarPinDialog(
            initialPinStyle = config.progressBarPinStyle,
            initialPinSize = config.progressBarPinSize,
            initialPinExcitedSize = config.progressBarPinExcitedSize,
            initialPinColor = config.progressBarPinColorHex,
            seekbarStyle = config.progressBarStyle.ifBlank { "youtube" },
            seekbarThickness = config.progressBarThickness.ifBlank { "medium" },
            trackAccentColor = trackColor,
            themeAccentColor = colors.playerAccent,
            onApply = { pinStyle, pinSize, pinExcitedSize, pinColor ->
                onUpdateConfig(
                    config.copy(
                        progressBarPinStyle = pinStyle,
                        progressBarPinSize = pinSize,
                        progressBarPinExcitedSize = pinExcitedSize,
                        progressBarPinColorHex = pinColor
                    )
                )
                showSeekbarPinDialog = false
            },
            onDismiss = { showSeekbarPinDialog = false }
        )
    }
}

@Composable
private fun ExperienceSectionHeader(title: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 4.dp)
    ) {
        BasicText(
            text = title.uppercase(),
            style = TextStyle(
                color = StudioDesignTokens.AccentPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(StudioDesignTokens.Hairline)
        )
    }
}

@Composable
private fun ExperienceSwitchRow(
    label: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(end = 12.dp)
        ) {
            BasicText(
                text = label,
                style = TextStyle(
                    color = StudioDesignTokens.InkPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = description,
                    style = TextStyle(
                        color = StudioDesignTokens.InkMuted,
                        fontSize = 10.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        MorpheSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            accentColor = StudioDesignTokens.AccentPrimary
        )
    }
}

@Composable
private fun <T> ExperienceSegmentedRow(
    label: String,
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        BasicText(
            text = label,
            style = TextStyle(
                color = StudioDesignTokens.InkSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(5.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(StudioDesignTokens.Surface2)
                .border(0.75.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                .padding(2.5.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            options.forEach { (name, value) ->
                val isSelected = selected == value
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) StudioDesignTokens.AccentPrimary else Color.Transparent)
                        .clickable { onSelect(value) },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = name,
                        style = TextStyle(
                            color = if (isSelected) Color.Black else StudioDesignTokens.InkMuted,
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

@Composable
private fun ExperienceThicknessSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val density = LocalDensity.current
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    val knobWidthPx = with(density) { 14.dp.toPx() }
    val knobOffsetDp = with(density) { ((fraction * (trackWidthPx - knobWidthPx)).coerceAtLeast(0f)).toDp() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = label,
                style = TextStyle(
                    color = StudioDesignTokens.InkSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f))
                    .border(1.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                BasicText(
                    text = "${(value * 10f).roundToInt() / 10f} dp",
                    style = TextStyle(
                        color = StudioDesignTokens.AccentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(Modifier.height(5.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Minus button
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioDesignTokens.Surface2)
                    .border(0.75.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                    .clickable {
                        val next = ((value - 0.5f) * 10f).roundToInt() / 10f
                        onValueChange(next.coerceIn(range.start, range.endInclusive))
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText("–", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }

            // Slider Track
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .onSizeChanged { trackWidthPx = it.width.toFloat() }
                    .pointerInput(range) {
                        detectTapGestures { offset ->
                            if (trackWidthPx > 0f) {
                                val f = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                                val raw = range.start + f * (range.endInclusive - range.start)
                                val rounded = ((raw * 10f).roundToInt() / 10f).coerceIn(range.start, range.endInclusive)
                                onValueChange(rounded)
                            }
                        }
                    }
                    .pointerInput(range) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            if (trackWidthPx > 0f) {
                                val f = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                                val raw = range.start + f * (range.endInclusive - range.start)
                                val rounded = ((raw * 10f).roundToInt() / 10f).coerceIn(range.start, range.endInclusive)
                                onValueChange(rounded)
                            }
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceAtLeast(0.01f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(StudioDesignTokens.AccentPrimary)
                )
                Box(
                    modifier = Modifier
                        .offset(x = knobOffsetDp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(StudioDesignTokens.AccentPrimary)
                        .border(1.5.dp, Color.White, CircleShape)
                )
            }

            // Plus button
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioDesignTokens.Surface2)
                    .border(0.75.dp, StudioDesignTokens.Hairline, RoundedCornerShape(6.dp))
                    .clickable {
                        val next = ((value + 0.5f) * 10f).roundToInt() / 10f
                        onValueChange(next.coerceIn(range.start, range.endInclusive))
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}


