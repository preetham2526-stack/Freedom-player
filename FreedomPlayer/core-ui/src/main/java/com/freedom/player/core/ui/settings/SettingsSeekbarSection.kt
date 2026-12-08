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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*

internal val SEEKBAR_STYLE_OPTIONS: List<MorpheRadioOption<String>> = listOf(
    MorpheRadioOption("youtube", "YouTube (Classic)", "Segmented rounded track with circular thumb"),
    MorpheRadioOption("mpv-android", "mpv-android (Official)", "Neutral #8A8A8A track, matching accent fill & circular thumb with drag halo"),
    MorpheRadioOption("capsule", "Cinema Capsule (True Pill)", "Thick rounded pill housing with smooth inner fill"),
    MorpheRadioOption("capsule_groove", "Capsule Groove (3D)", "Frosted outer pill with carved recessed slot, color fill & rounded dot"),
    MorpheRadioOption("m3_wavy", "M3 Expressive", "Calm flat track at rest; waves only while dragging"),
    MorpheRadioOption("infuse", "Infuse (Thick-Over-Thin)", "Thin translucent rail with bold rounded progress bar & ringed knob"),
    MorpheRadioOption("ruler", "Timeline Ruler", "Rhythmic tick-mark ruler with crisp vertical playhead needle"),
    MorpheRadioOption("flow", "Flow (Pill Blocks)", "Discrete rounded capsule blocks across the timeline"),
    MorpheRadioOption("mx", "MX Player Pro", "Hollow 1px rectangular outline with flat played fill"),
    MorpheRadioOption("mpv", "MPV Player (Classic)", "Hollow rectangular bar with chapter ticks & vertical handle"),
    MorpheRadioOption("minimal", "Minimal Hairline", "Ultra-thin 1.5dp hairline; micro-dot blooms only on drag"),
    MorpheRadioOption("gradient", "Gradient Glow", "Neon gradient pill with soft outer glow")
)

internal fun seekbarStyleDisplayName(style: String): String {
    return SEEKBAR_STYLE_OPTIONS.firstOrNull { it.key.equals(style, ignoreCase = true) }?.title
        ?: style.replaceFirstChar { it.uppercase() }
}

@Composable
fun SettingsSeekbarSection(
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onShowProgressStyleDialog: () -> Unit,
    onShowProgressThicknessDialog: () -> Unit,
    onShowProgressColorDialog: () -> Unit,
    onShowProgressPinDialog: () -> Unit,
    onShowScrubbingEngineDialog: () -> Unit,
    onShowMpvSeekPrecisionDialog: () -> Unit,
    onShowFilmstripStyleDialog: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
                                    MorpheSectionHeader("Live Seekbar Preview")
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.surface)
                                            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
                                            .padding(16.dp)
                                    ) {
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                BasicText(
                                                    text = "${appSettings.progressBarStyle.uppercase()} (${appSettings.progressBarThickness.uppercase()})",
                                                    style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                )
                                                BasicText(
                                                    text = "04:32 / 12:45",
                                                    style = TextStyle(color = Color.Gray, fontSize = 12.sp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(14.dp))
                                            FreedomProgressBar(
                                                progress = 0.45f,
                                                onSeek = {},
                                                style = appSettings.progressBarStyle,
                                                thicknessMode = appSettings.progressBarThickness,
                                                activeColor = FreedomPalette.resolveProgressBarColor(appSettings.progressBarColor, colors.accent),
                                                pinStyle = appSettings.progressBarPinStyle,
                                                pinSizeMode = appSettings.progressBarPinSize,
                                                pinExcitedSizeMode = appSettings.progressBarPinExcitedSize,
                                                pinColorMode = appSettings.progressBarPinColor,
                                                capsuleHousingStyle = appSettings.progressBarCapsuleHousing,
                                                themeAccentColor = colors.accent,
                                                chapterBoundaries = if (appSettings.enableChaptersInSeekbar) listOf(0.2f, 0.5f, 0.8f) else emptyList(),
                                                bookmarkFractions = listOf(0.35f)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Seekbar Customization") {
                                        MorphePreferenceRow(
                                            title = "Progress Bar Style",
                                            settingId = "progress_style",
                                            description = "YouTube, mpv-android, Cinema Capsule, Capsule Groove, M3 Expressive, Infuse, Ruler, Flow, MX, MPV, Minimal, Gradient",
                                            trailingValue = seekbarStyleDisplayName(appSettings.progressBarStyle),
                                            showChevron = true,
                                            onClick = { onShowProgressStyleDialog() }
                                        )

                                        if (appSettings.progressBarStyle.equals("capsule_groove", ignoreCase = true)) {
                                            M3CardDivider()
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                BasicText(
                                                    text = "Capsule Housing Preset",
                                                    style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    SeekbarPinDefaults.CAPSULE_HOUSING_PRESETS.forEach { (key, label) ->
                                                        val selected = appSettings.progressBarCapsuleHousing.equals(key, ignoreCase = true)
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(999.dp))
                                                                .background(if (selected) colors.accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f))
                                                                .border(
                                                                    1.dp,
                                                                    if (selected) colors.accent else Color.White.copy(alpha = 0.14f),
                                                                    RoundedCornerShape(999.dp)
                                                                )
                                                                .clickable {
                                                                    onUpdateSettings(appSettings.copy(progressBarCapsuleHousing = key))
                                                                }
                                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                                        ) {
                                                            BasicText(
                                                                text = label,
                                                                style = TextStyle(
                                                                    color = if (selected) colors.accent else colors.textSecondary,
                                                                    fontSize = 12.sp,
                                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                                ),
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        M3CardDivider()

                                        val isMx = appSettings.progressBarStyle.lowercase() == "mx"
                                        val thicknessTrailing = when (appSettings.progressBarThickness.lowercase()) {
                                            "thin" -> if (isMx) "Thin (5dp)" else "Thin (1.8dp)"
                                            "medium" -> if (isMx) "Medium (8dp)" else "Medium (4dp)"
                                            "thick" -> if (isMx) "Thick (11dp)" else "Thick (7dp)"
                                            else -> {
                                                val floatVal = appSettings.progressBarThickness.removePrefix("custom_").toFloatOrNull()
                                                if (floatVal != null) "$floatVal dp" else appSettings.progressBarThickness.replaceFirstChar { it.uppercase() }
                                            }
                                        }
                                        MorphePreferenceRow(
                                            title = "Progress Bar Thickness",
                                            settingId = "progress_thickness",
                                            description = if (isMx) "Thin (5dp), Medium (8dp), Thick (11dp) or custom" else "Thin (1.8dp), Medium (4dp), Thick (7dp) or custom",
                                            trailingValue = thicknessTrailing,
                                            showChevron = true,
                                            onClick = { onShowProgressThicknessDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Progress Bar Color",
                                            settingId = "progress_color",
                                            description = "Choose accent color for the seekbar fill",
                                            trailingContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(FreedomPalette.resolveProgressBarColor(appSettings.progressBarColor, colors.accent))
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    BasicText(
                                                        text = appSettings.progressBarColor.replaceFirstChar { it.uppercase() },
                                                        style = TextStyle(color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Normal)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    BasicText("›", style = TextStyle(color = colors.textSecondary.copy(alpha = 0.5f), fontSize = 18.sp))
                                                }
                                            },
                                            onClick = { onShowProgressColorDialog() }
                                        )

                                        if (isCircularPinSeekbarStyle(appSettings.progressBarStyle)) {
                                            M3CardDivider()

                                            MorphePreferenceRow(
                                                title = "Seekbar Pin (Landscape)",
                                                settingId = "progress_pin",
                                                description = "Circular dot style, rest & excited size, and color",
                                                trailingValue = formatSeekbarPinSummary(
                                                    pinStyle = appSettings.progressBarPinStyle,
                                                    pinSize = appSettings.progressBarPinSize,
                                                    pinExcitedSize = appSettings.progressBarPinExcitedSize,
                                                    pinColor = appSettings.progressBarPinColor
                                                ),
                                                showChevron = true,
                                                onClick = { onShowProgressPinDialog() }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Behaviors & Markers") {
                                        MorphePreferenceRow(
                                            title = "Enable Chapters in Seekbar",
                                            settingId = "enable_chapters",
                                            description = "Render vertical boundary notches for video chapters",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.enableChaptersInSeekbar,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(enableChaptersInSeekbar = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Floating Thumbnail Preview",
                                            settingId = "seekbar_thumbnail_preview",
                                            description = "Show 16:9 scene preview card above the thumb while scrubbing",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.enableSeekbarThumbnailPreview,
                                                    onCheckedChange = {
                                                        val updatedLayout = appSettings.customStudioLayout?.copy(enableSeekbarThumbnailPreview = it)
                                                        onUpdateSettings(appSettings.copy(enableSeekbarThumbnailPreview = it, customStudioLayout = updatedLayout))
                                                    }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Pull-Up Filmstrip Gallery",
                                            settingId = "seekbar_filmstrip_gallery",
                                            description = "Expand continuous filmstrip shelf when pulling the thumb upward",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.enableSeekbarFilmstripGallery,
                                                    onCheckedChange = {
                                                        val updatedLayout = appSettings.customStudioLayout?.copy(enableSeekbarFilmstripGallery = it)
                                                        onUpdateSettings(appSettings.copy(enableSeekbarFilmstripGallery = it, customStudioLayout = updatedLayout))
                                                    }
                                                )
                                            }
                                        )

                                        if (appSettings.enableSeekbarFilmstripGallery) {
                                            M3CardDivider()

                                            MorphePreferenceRow(
                                                title = "Filmstrip Style",
                                                settingId = "filmstrip_style",
                                                description = if (appSettings.filmstripStyle == "ribbon") {
                                                    "Proportional Filmstrip (Full-length continuous ribbon with movable playhead line)"
                                                } else {
                                                    "Carousel Cards (Discrete 16:9 thumbnail cards with fixed center needle)"
                                                },
                                                trailingValue = if (appSettings.filmstripStyle == "ribbon") "Proportional" else "Carousel Cards",
                                                showChevron = true,
                                                onClick = { onShowFilmstripStyleDialog() }
                                            )
                                        }

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Scrubbing Engine",
                                            settingId = "scrubbing_engine",
                                            description = if (appSettings.scrubbingEngine == "mpv") {
                                                "MPV Player Style (Direct 1:1 timeline tracking, instantaneous frame feedback)"
                                            } else {
                                                "YouTube Style (Blooming thumb, vertical fine-scrub speed control)"
                                            },
                                            trailingValue = if (appSettings.scrubbingEngine == "mpv") "MPV" else "YouTube",
                                            showChevron = true,
                                            onClick = { onShowScrubbingEngineDialog() }
                                        )

                                        if (appSettings.scrubbingEngine == "mpv") {
                                            M3CardDivider()

                                            MorphePreferenceRow(
                                                title = "MPV Seeking Precision",
                                                settingId = "mpv_seek_precision",
                                            description = if (appSettings.mpvSeekPrecision == "fast") {
                                                    "Fast / Keyframes (Instantaneous response; snaps to I-frames without GOP delay)"
                                                } else {
                                                    "Smooth / Exact (Decodes exact frames continuously during scrub)"
                                                },
                                                trailingValue = if (appSettings.mpvSeekPrecision == "fast") "Fast" else "Smooth",
                                                showChevron = true,
                                                onClick = { onShowMpvSeekPrecisionDialog() }
                                            )
                                        }

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Tap to Seek",
                                            settingId = "tap_to_seek",
                                            description = "Instantly jump playback when tapping anywhere on the seekbar",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.tapToSeek,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(tapToSeek = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Vertical Fine Scrubbing",
                                            settingId = "enable_fine_scrubbing",
                                            description = if (appSettings.scrubbingEngine == "mpv") {
                                                "Inactive in MPV Scrubbing mode (1:1 tracking active)"
                                            } else {
                                                "Pull finger up while dragging to slow down seeking speed (0.5x, 0.25x, 0.1x)"
                                            },
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.enableFineScrubbing && appSettings.scrubbingEngine != "mpv",
                                                    onCheckedChange = {
                                                        if (appSettings.scrubbingEngine != "mpv") {
                                                            onUpdateSettings(appSettings.copy(enableFineScrubbing = it))
                                                        }
                                                    }
                                                )
                                            }
                                        )
                                    }

    }
}
