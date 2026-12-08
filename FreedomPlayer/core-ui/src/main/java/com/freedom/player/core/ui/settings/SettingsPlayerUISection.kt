package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.SmartResume
import com.freedom.player.core.data.VideoFilterPresets
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*

@Composable
fun SettingsPlayerUISection(
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onNavigateSubpage: (String) -> Unit,
    onShowTimeoutDialog: () -> Unit,
    onShowQuickActionsStyleDialog: () -> Unit,
    onShowChaptersLayoutDialog: () -> Unit,
    onShowAspectModeDialog: () -> Unit,
    onShowVideoAdjustDialog: () -> Unit,
    onShowResumePlaybackDialog: () -> Unit = {}
) {
    val colors = LocalFreedomColors.current
    val normalizedResumeMode = SmartResume.normalizeMode(appSettings.resumePlaybackMode)
    val resumeLabel = when (normalizedResumeMode) {
        SmartResume.MODE_RESUME -> "Always resume"
        SmartResume.MODE_START_OVER -> "Always start over"
        else -> "Ask every time"
    }
    val resumeDescription = when (normalizedResumeMode) {
        SmartResume.MODE_RESUME -> "Automatically resume where you stopped"
        SmartResume.MODE_START_OVER -> "Always start videos from the beginning"
        else -> "Show resume prompt for partially watched videos"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
                                    M3SettingsGroupCard(title = "Playback & Resume") {
                                        MorphePreferenceRow(
                                            title = "Resume Playback",
                                            settingId = "resume_playback",
                                            description = resumeDescription,
                                            trailingContent = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    if (normalizedResumeMode != SmartResume.MODE_ASK) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(colors.accent.copy(alpha = 0.14f))
                                                                .border(1.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                                                .clickable {
                                                                    onUpdateSettings(appSettings.copy(resumePlaybackMode = SmartResume.MODE_ASK))
                                                                }
                                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            BasicText(
                                                                text = "RESET",
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                style = TextStyle(
                                                                    color = colors.accent,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            )
                                                        }
                                                    }
                                                    MorpheTrailingValue(text = resumeLabel)
                                                }
                                            },
                                            showChevron = true,
                                            onClick = { onShowResumePlaybackDialog() }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Controls & Overlays") {
                                        MorphePreferenceRow(
                                            title = "Controls Timeout",
                                            settingId = "controls_timeout",
                                            description = "Auto-hide player controls after inactivity (${appSettings.controlsTimeoutSeconds}s)",
                                            trailingValue = "${appSettings.controlsTimeoutSeconds}s",
                                            showChevron = true,
                                            onClick = { onShowTimeoutDialog() }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Layouts & Modes") {
                                        val activePresetLabel = appSettings.activePresetName?.takeIf { it.isNotBlank() } ?: "Custom"
                                        MorphePreferenceRow(
                                            title = "Landscape Controls & Layouts",
                                            settingId = "landscape_controls",
                                            description = "Mode 5 Layout Studio • Active: $activePresetLabel",
                                            trailingValue = activePresetLabel,
                                            showChevron = true,
                                            onClick = { onNavigateSubpage("LANDSCAPE_LAYOUTS") }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Quick Actions Style (Portrait)",
                                            settingId = "quick_actions_style",
                                            description = if (appSettings.quickActionsStyle == "header_dropdown")
                                                "Header Dropdown Panel (NewPipe style glass shelf under top bar)"
                                            else
                                                "Floating Bubbles (Classic floating pill bar in portrait)",
                                            trailingValue = if (appSettings.quickActionsStyle == "header_dropdown") "Header Panel" else "Bubbles",
                                            showChevron = true,
                                            onClick = { onShowQuickActionsStyleDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Chapters & Bookmarks Panel Layout",
                                            settingId = "chapters_panel_layout",
                                            description = if (appSettings.chaptersPanelLayout == "squeeze")
                                                "Squeeze Video Window (Side-by-side video scaling when panel opens)"
                                            else
                                                "Floating Frosted Glass Overlay (Full-screen video with zero resizing)",
                                            trailingValue = if (appSettings.chaptersPanelLayout == "squeeze") "Squeeze" else "Overlay",
                                            showChevron = true,
                                            onClick = { onShowChaptersLayoutDialog() }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "System Bars") {
                                        MorphePreferenceRow(
                                            title = "Show Status Bar with Controls",
                                            settingId = "show_status_bar",
                                            description = if (appSettings.showStatusBarInPlayer)
                                                "Status bar (clock, battery) appears when controls appear"
                                            else
                                                "Status bar stays hidden (swipe top edge to reveal)",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.showStatusBarInPlayer,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(showStatusBarInPlayer = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Show Navigation Bar with Controls",
                                            settingId = "show_nav_bar",
                                            description = if (appSettings.showNavBarInPlayer)
                                                "Navigation bar appears when controls appear"
                                            else
                                                "Controls extend edge-to-edge; navigation bar stays hidden until swiped from edge",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.showNavBarInPlayer,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(showNavBarInPlayer = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Transparent Landscape Status Bar",
                                            settingId = "transparent_landscape_status_bar",
                                            description = if (appSettings.transparentStatusBarInLandscape)
                                                "Status bar background is transparent (overlays video)"
                                            else
                                                "Status bar background is solid black",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.transparentStatusBarInLandscape,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(transparentStatusBarInLandscape = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Transparent Landscape Navigation Bar",
                                            settingId = "transparent_landscape_nav_bar",
                                            description = if (appSettings.transparentNavBarInLandscape)
                                                "Navigation bar background is transparent (overlays video)"
                                            else
                                                "Navigation bar background is solid black",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.transparentNavBarInLandscape,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(transparentNavBarInLandscape = it)) }
                                                )
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Brightness & Display") {
                                        MorphePreferenceRow(
                                            title = "Remember Brightness",
                                            settingId = "remember_brightness",
                                            description = "Restore last used video player brightness level across sessions",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.rememberBrightness,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(rememberBrightness = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Default Aspect Ratio",
                                            settingId = "default_aspect_mode",
                                            description = "Initial scaling mode applied when video begins playing",
                                            trailingValue = when (appSettings.defaultAspectMode) {
                                                "CROP" -> "Crop"
                                                "STRETCH" -> "Stretch"
                                                "ORIGINAL" -> "100%"
                                                "16:9" -> "16:9"
                                                "4:3" -> "4:3"
                                                "21:9" -> "21:9"
                                                else -> "Fit"
                                            },
                                            showChevron = true,
                                            onClick = { onShowAspectModeDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Video Equalizer & Texture Defaults",
                                            settingId = "video_adjust_defaults",
                                            description = "Configure default brightness, contrast, saturation, gamma, sharpness & denoise",
                                            trailingValue = VideoFilterPresets.getProfile(appSettings.defaultVideoFilterPreset).name,
                                            showChevron = true,
                                            onClick = { onShowVideoAdjustDialog() }
                                        )
                                    }

    }
}
