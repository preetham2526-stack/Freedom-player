package com.freedom.player.core.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*

@Composable
fun SettingsGesturesSection(
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onShowSwipeStyleDialog: () -> Unit,
    onShowVolumeColorDialog: () -> Unit,
    onShowBrightnessColorDialog: () -> Unit,
    onShowDoubleTapSeekDialog: () -> Unit,
    onShowPressHoldSpeedDialog: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxWidth()) {
                                    M3SettingsGroupCard(title = "Swipe Controls") {
                                        MorphePreferenceRow(
                                            title = "Swipe Indicator Style",
                                            settingId = "swipe_indicator_style",
                                            description = getSwipeStyleLabel(appSettings.swipeOverlayStyle),
                                            trailingValue = getSwipeStyleShortName(appSettings.swipeOverlayStyle),
                                            showChevron = true,
                                            onClick = { onShowSwipeStyleDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Horizontal Swipe to Seek",
                                            settingId = "enable_seek_swipe",
                                            description = "Swipe horizontally across video to scrub and jump timeline",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.enableSeekSwipe,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(enableSeekSwipe = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Volume Swipe (Right Edge)",
                                            settingId = "enable_volume_swipe",
                                            description = "Swipe vertically on the right half to adjust volume steps",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.enableVolumeSwipe,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(enableVolumeSwipe = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        val isCustomVolumeColor = appSettings.customVolumeColorHex.isNotBlank()
                                        val currentVolHex = if (isCustomVolumeColor) {
                                            appSettings.customVolumeColorHex
                                        } else {
                                            String.format("#%06X", (0xFFFFFF and colors.volumeColor.toArgb()))
                                        }
                                        MorphePreferenceRow(
                                            title = "Volume HUD Color",
                                            settingId = "volume_hud_color",
                                            description = if (isCustomVolumeColor) "Custom: ${appSettings.customVolumeColorHex.uppercase()}" else "Theme default ($currentVolHex)",
                                            trailingContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (isCustomVolumeColor) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(Color.White.copy(alpha = 0.08f))
                                                                .clickable {
                                                                    onUpdateSettings(appSettings.copy(customVolumeColorHex = ""))
                                                                    Toast.makeText(context, "Volume color reset to default", Toast.LENGTH_SHORT).show()
                                                                }
                                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            BasicText(
                                                                text = "RESET",
                                                                style = TextStyle(color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .touchTarget()
                                                            .clickable { onShowVolumeColorDialog() },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(colors.volumeColor)
                                                                .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = { onShowVolumeColorDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Brightness Swipe (Left Edge)",
                                            settingId = "enable_brightness_swipe",
                                            description = "Swipe vertically on the left half to adjust screen brightness",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.enableBrightnessSwipe,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(enableBrightnessSwipe = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        val isCustomBrightnessColor = appSettings.customBrightnessColorHex.isNotBlank()
                                        val currentBriHex = if (isCustomBrightnessColor) {
                                            appSettings.customBrightnessColorHex
                                        } else {
                                            String.format("#%06X", (0xFFFFFF and colors.brightnessColor.toArgb()))
                                        }
                                        MorphePreferenceRow(
                                            title = "Brightness HUD Color",
                                            settingId = "brightness_hud_color",
                                            description = if (isCustomBrightnessColor) "Custom: ${appSettings.customBrightnessColorHex.uppercase()}" else "Theme default ($currentBriHex)",
                                            trailingContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (isCustomBrightnessColor) {
                                                        Box(
                                                            modifier = Modifier
                                                                .touchTarget()
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(Color.White.copy(alpha = 0.08f))
                                                                .clickable {
                                                                    onUpdateSettings(appSettings.copy(customBrightnessColorHex = ""))
                                                                    Toast.makeText(context, "Brightness color reset to default", Toast.LENGTH_SHORT).show()
                                                                }
                                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            BasicText(
                                                                text = "RESET",
                                                                style = TextStyle(color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .touchTarget()
                                                            .clickable { onShowBrightnessColorDialog() },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(colors.brightnessColor)
                                                                .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = { onShowBrightnessColorDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Top Zone Swipe for Speed",
                                            settingId = "enable_speed_swipe",
                                            description = "Swipe horizontally in the top zone to adjust playback speed",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.enableSpeedSwipe,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(enableSpeedSwipe = it)) }
                                                )
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Double-Tap & Playback Gestures") {
                                        MorphePreferenceRow(
                                            title = "Double Tap Seek Interval",
                                            settingId = "double_tap_seek",
                                            description = "Duration skipped when double-tapping left or right (${appSettings.doubleTapSeekSeconds}s)",
                                            trailingValue = "${appSettings.doubleTapSeekSeconds}s",
                                            showChevron = true,
                                            onClick = { onShowDoubleTapSeekDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Double Tap Seek Animation",
                                            settingId = "double_tap_animation",
                                            description = "Show YouTube-style ripple arc with chevrons on screen edges (off: classic center OSD)",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.doubleTapSeekAnimation,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(doubleTapSeekAnimation = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Double Tap Center to Play / Pause",
                                            settingId = "double_tap_center_play_pause",
                                            description = "Double-tap the center zone of the screen to quickly play or pause playback",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.doubleTapCenterPlayPause,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(doubleTapCenterPlayPause = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Press & Hold Speed Multiplier",
                                            settingId = "press_hold_speed",
                                            description = "Hold finger on right half of video screen to temporarily speed up (${appSettings.pressHoldSpeed}x)",
                                            trailingValue = "${appSettings.pressHoldSpeed}x",
                                            showChevron = true,
                                            onClick = { onShowPressHoldSpeedDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Enable Press & Hold Acceleration",
                                            settingId = "press_hold_2x",
                                            description = "Master toggle for long-press speed boost",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.pressHold2x,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(pressHold2x = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Portrait Video Swipe-Down",
                                            settingId = "portrait_swipe_down_action",
                                            description = if (appSettings.portraitSwipeDownAction == "minimize_miniplayer") {
                                                "Minimizes video into docked tablet mini-player"
                                            } else {
                                                "Collapses to Fullscreen Portrait Player (State 1)"
                                            },
                                            trailingValue = if (appSettings.portraitSwipeDownAction == "minimize_miniplayer") "Miniplayer" else "Collapse",
                                            showChevron = true,
                                            onClick = {
                                                val next = if (appSettings.portraitSwipeDownAction == "minimize_miniplayer") "collapse_state_1" else "minimize_miniplayer"
                                                onUpdateSettings(appSettings.copy(portraitSwipeDownAction = next))
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Tactile Haptic Engine") {
                                        MorphePreferenceRow(
                                            title = "Haptic Feedback (Master)",
                                            settingId = "haptics",
                                            description = "Master toggle for tactile feedback across player gestures",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.hapticFeedback,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(hapticFeedback = it)) }
                                                )
                                            }
                                        )
                                        if (appSettings.hapticFeedback) {
                                            M3CardDivider()
                                            MorphePreferenceRow(
                                                title = "Double-Tap Seek Click",
                                                settingId = "haptic_seek",
                                            description = "Crisp tactile shutter snap on double-tap seek",
                                                trailingContent = {
                                                    MorpheSwitch(
                                                        checked = appSettings.hapticSeek,
                                                        onCheckedChange = { onUpdateSettings(appSettings.copy(hapticSeek = it)) }
                                                    )
                                                }
                                            )
                                            M3CardDivider()
                                            MorphePreferenceRow(
                                                title = "Seekbar Tap & Scrub Click",
                                                settingId = "haptic_seekbar",
                                            description = "Decoupled tactile click when tapping or starting to scrub timeline",
                                                trailingContent = {
                                                    MorpheSwitch(
                                                        checked = appSettings.hapticSeekbar,
                                                        onCheckedChange = { onUpdateSettings(appSettings.copy(hapticSeekbar = it)) }
                                                    )
                                                }
                                            )
                                            M3CardDivider()
                                            MorphePreferenceRow(
                                                title = "Volume & Brightness Ticks",
                                                settingId = "haptic_vol_bright",
                                            description = "Analog micro-ticks when swiping 0–15 steps",
                                                trailingContent = {
                                                    MorpheSwitch(
                                                        checked = appSettings.hapticVolumeBrightness,
                                                        onCheckedChange = { onUpdateSettings(appSettings.copy(hapticVolumeBrightness = it)) }
                                                    )
                                                }
                                            )
                                            M3CardDivider()
                                            MorphePreferenceRow(
                                                title = "Screen Lock Click",
                                                settingId = "haptic_lock",
                                            description = "Solid mechanical latch click on lock / unlock",
                                                trailingContent = {
                                                    MorpheSwitch(
                                                        checked = appSettings.hapticLock,
                                                        onCheckedChange = { onUpdateSettings(appSettings.copy(hapticLock = it)) }
                                                    )
                                                }
                                            )
                                        }
                                    }

    }
}
