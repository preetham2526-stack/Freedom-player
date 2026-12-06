package com.freedom.player.core.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*

@Composable
fun SettingsAudioSection(
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onShowEqualizerPresetDialog: () -> Unit,
    onShow10BandEqDialog: () -> Unit,
    onShowAudioLanguageDialog: () -> Unit,
    onShowSpeedDialog: () -> Unit,
    onShowLoopModeDialog: () -> Unit
) {
    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            onUpdateSettings(appSettings.copy(backgroundPlayDefault = true))
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
                                    M3SettingsGroupCard(title = "Audio Acoustics & Processing") {
                                        MorphePreferenceRow(
                                            title = "Equalizer Preset",
                                            settingId = "audio_equalizer_preset",
                                            description = "Active sound signature: ${appSettings.defaultEqualizerPreset}",
                                            trailingValue = appSettings.defaultEqualizerPreset.replaceFirstChar { it.uppercase() },
                                            showChevron = true,
                                            onClick = { onShowEqualizerPresetDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "10-Band Graphic Audio Equalizer",
                                            settingId = "audio_equalizer_10band",
                                            description = "Interactive 31Hz – 16kHz hardware sliders with decibel steppers",
                                            trailingValue = "Configure",
                                            showChevron = true,
                                            onClick = { onShow10BandEqDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Preferred Audio Language",
                                            settingId = "audio_language",
                                            description = "Default language priority for dual or multi-audio video tracks (${appSettings.defaultAudioLanguage.uppercase()})",
                                            trailingValue = appSettings.defaultAudioLanguage.uppercase(),
                                            showChevron = true,
                                            onClick = { onShowAudioLanguageDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Dynamic Range Compression (Night Mode)",
                                            settingId = "audio_drc",
                                            description = "EBU R128 loudness normalization for clear dialogue and controlled loud action",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.audioDrc,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(audioDrc = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Audio Pitch Preservation (Time-Stretching)",
                                            settingId = "audio_pitch",
                                            description = "Preserves natural human vocal pitch when playing at high speed via scaletempo",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.audioPitchCorrection,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(audioPitchCorrection = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Volume Boost (>100%)",
                                            settingId = "volume_boost",
                                            description = "Enables software audio amplification up to 200% for quiet recordings",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.enableVolumeBoost,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(enableVolumeBoost = it)) }
                                                )
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Playback Automation & Timing") {
                                        MorphePreferenceRow(
                                            title = "Background Play by Default",
                                            settingId = "background_play_default",
                                            description = if (appSettings.backgroundPlayDefault)
                                                "Always continue playing audio with system media notification when minimized"
                                            else
                                                "Pause playback when exiting app or turning off screen",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.backgroundPlayDefault,
                                                    onCheckedChange = { enable ->
                                                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                        } else {
                                                            onUpdateSettings(appSettings.copy(backgroundPlayDefault = enable))
                                                        }
                                                    }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Default Playback Speed",
                                            settingId = "default_playback_speed",
                                            description = "Initial speed when playing videos (${appSettings.defaultPlaybackSpeed}x)",
                                            trailingValue = "${appSettings.defaultPlaybackSpeed}x",
                                            showChevron = true,
                                            onClick = { onShowSpeedDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Default Repeat Mode",
                                            settingId = "default_loop_mode",
                                            description = when (appSettings.defaultLoopMode) {
                                                "SINGLE" -> "Repeat current video continuously"
                                                "PLAYLIST" -> "Repeat all videos in folder"
                                                else -> "Do not repeat (advance or stop)"
                                            },
                                            trailingValue = when (appSettings.defaultLoopMode) {
                                                "SINGLE" -> "Repeat One"
                                                "PLAYLIST" -> "Repeat All"
                                                else -> "Off"
                                            },
                                            showChevron = true,
                                            onClick = { onShowLoopModeDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Play Next Video Automatically",
                                            settingId = "auto_play_next",
                                            description = "Seamlessly advance to next file in active folder based on active sort order",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.autoPlayNext,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(autoPlayNext = it)) }
                                                )
                                            }
                                        )
                                    }

    }
}
