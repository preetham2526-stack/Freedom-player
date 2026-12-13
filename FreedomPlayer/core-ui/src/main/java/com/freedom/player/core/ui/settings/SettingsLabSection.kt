package com.freedom.player.core.ui.settings

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.components.*

@Composable
fun SettingsLabSection(
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onShowHwdecDialog: () -> Unit,
    onShowBackupDialog: () -> Unit,
    onShowResetSettingsDialog: () -> Unit,
    onShowClearSubCacheDialog: () -> Unit,
    onShowLogLevelDialog: () -> Unit,
    onShowHdrModeDialog: () -> Unit = {},
    onShowReceiverHub: () -> Unit = {},
    onShowDeviceNameDialog: () -> Unit = {},
    onReplayOnboardingTour: () -> Unit = {}
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    Column(modifier = Modifier.fillMaxWidth()) {
                                    val isPrivacyOn by com.freedom.player.core.network.NetworkPrivacyGate.isPrivacyMode.collectAsState()

                                    // Wireless Casting & FCast Hub Group Card
                                    M3SettingsGroupCard(title = "Wireless Casting (FCast Hub)") {
                                        // 1. FCast Broadcaster
                                        MorphePreferenceRow(
                                            title = "FCast Broadcaster (Cast to Screens)",
                                            settingId = "fcast_broadcaster",
                                            description = if (isPrivacyOn) "Disabled in Privacy Mode 🔒" else "Broadcast local videos from player to Smart TVs, FCast, Chromecast & AirPlay receivers",
                                            enabled = !isPrivacyOn,
                                            modifier = if (isPrivacyOn) Modifier.alpha(0.38f) else Modifier,
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.fcastBroadcasterEnabled && !isPrivacyOn,
                                                    onCheckedChange = { if (!isPrivacyOn) onUpdateSettings(appSettings.copy(fcastBroadcasterEnabled = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        // 2. Broadcast Subtitles
                                        MorphePreferenceRow(
                                            title = "Broadcast Subtitles",
                                            settingId = "fcast_subtitles",
                                            description = if (isPrivacyOn) "Disabled in Privacy Mode 🔒" else "Automatically stream sibling subtitle files (.srt, .vtt, .ass) when casting to TV",
                                            enabled = !isPrivacyOn && appSettings.fcastBroadcasterEnabled,
                                            modifier = if (isPrivacyOn || !appSettings.fcastBroadcasterEnabled) Modifier.alpha(0.38f) else Modifier,
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.fcastAutoServeSubtitles && !isPrivacyOn && appSettings.fcastBroadcasterEnabled,
                                                    onCheckedChange = { if (!isPrivacyOn && appSettings.fcastBroadcasterEnabled) onUpdateSettings(appSettings.copy(fcastAutoServeSubtitles = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        // 3. FCast Receiver (Master Opt-In Gate)
                                        MorphePreferenceRow(
                                            title = "FCast Receiver (Allow Receiving Casts)",
                                            settingId = "fcast_receiver_enabled",
                                            description = if (isPrivacyOn) "Disabled in Privacy Mode 🔒" else "Advertise this device on Wi-Fi to receive incoming cast streams",
                                            enabled = !isPrivacyOn,
                                            modifier = if (isPrivacyOn) Modifier.alpha(0.38f) else Modifier,
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.fcastReceiverEnabled && !isPrivacyOn,
                                                    onCheckedChange = { if (!isPrivacyOn) onUpdateSettings(appSettings.copy(fcastReceiverEnabled = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        // 4. FCast Receiver (Background Listening)
                                        val canBackgroundListen = !isPrivacyOn && appSettings.fcastReceiverEnabled
                                        MorphePreferenceRow(
                                            title = "FCast Receiver (Background Listening)",
                                            settingId = "fcast_receiver",
                                            description = when {
                                                isPrivacyOn -> "Disabled in Privacy Mode 🔒"
                                                !appSettings.fcastReceiverEnabled -> "Turn on FCast Receiver above to allow background listening"
                                                else -> "Listen for incoming cast streams in background even when FreedomPlayer is minimized"
                                            },
                                            enabled = canBackgroundListen,
                                            modifier = if (!canBackgroundListen) Modifier.alpha(0.38f) else Modifier,
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.fcastReceiverBackground && canBackgroundListen,
                                                    onCheckedChange = { enabled ->
                                                        if (canBackgroundListen) {
                                                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                                            ) {
                                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                            }
                                                            onUpdateSettings(appSettings.copy(fcastReceiverBackground = enabled))
                                                        }
                                                    }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        // 4. Device Display Name
                                        val effectiveDeviceName = appSettings.fcastDeviceName.ifBlank { "FreedomPlayer (${Build.MODEL})" }
                                        MorphePreferenceRow(
                                            title = "Device Display Name",
                                            settingId = "fcast_device_name",
                                            description = effectiveDeviceName,
                                            trailingContent = {
                                                BasicText("›", style = TextStyle(color = colors.textSecondary.copy(alpha = 0.5f), fontSize = 18.sp))
                                            },
                                            onClick = onShowDeviceNameDialog
                                        )

                                        M3CardDivider()

                                        // 5. FCast Receiver Pairing Hub
                                        MorphePreferenceRow(
                                            title = "FCast Receiver Pairing Hub",
                                            settingId = "fcast_pairing_hub",
                                            description = if (isPrivacyOn) "Disabled in Privacy Mode 🔒" else "Open QR code pairing and live receiver standby screen",
                                            enabled = !isPrivacyOn,
                                            modifier = if (isPrivacyOn) Modifier.alpha(0.38f) else Modifier,
                                            trailingContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .background(if (isPrivacyOn) colors.accent.copy(alpha = 0.14f) else Color(0xFF00E676).copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        BasicText(
                                                            if (isPrivacyOn) "OFFLINE 🔒" else "QR HUB",
                                                            style = TextStyle(
                                                                color = if (isPrivacyOn) colors.accent else Color(0xFF00E676),
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    BasicText("›", style = TextStyle(color = colors.textSecondary.copy(alpha = 0.5f), fontSize = 18.sp))
                                                }
                                            },
                                            onClick = {
                                                if (isPrivacyOn) {
                                                    Toast.makeText(context, "Casting is disabled while Privacy Mode is active.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    onShowReceiverHub()
                                                }
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Network & Privacy Infrastructure") {
                                        MorphePreferenceRow(
                                            title = "Privacy / Total Local Mode",
                                            settingId = "privacy_mode",
                                            description = "Totally cuts off all internet & local network access. Silences casting, online subtitles, stream playback, and LAN discovery. Zero outbound/inbound requests.",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = isPrivacyOn,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(privacyMode = it)) }
                                                )
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Hardware & Video Engine") {
                                        MorphePreferenceRow(
                                            title = "Hardware Decoding Profile",
                                            settingId = "hwdec_profile",
                                            description = when (appSettings.hardwareDecodingProfile) {
                                                "mediacodec-copy" -> "HW+ (Hardware Copy)"
                                                "sw" -> "SW (Software CPU decoding)"
                                                else -> "HW (Direct Surface) - Recommended"
                                            },
                                            trailingValue = when (appSettings.hardwareDecodingProfile) {
                                                "mediacodec-copy" -> "HW+"
                                                "sw" -> "SW"
                                                else -> "HW"
                                            },
                                            showChevron = true,
                                            onClick = { onShowHwdecDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "HDR Video Output Mode",
                                            settingId = "hdr_mode",
                                            description = when (appSettings.hdrMode) {
                                                "hdr" -> "Always HDR (Force 10-bit HDR output)"
                                                "sdr" -> "SDR Only (Disable HDR & tone-map)"
                                                else -> "Auto (Dynamic Adaptive - Recommended)"
                                            },
                                            trailingValue = when (appSettings.hdrMode) {
                                                "hdr" -> "Always HDR"
                                                "sdr" -> "SDR Only"
                                                else -> "Auto"
                                            },
                                            showChevron = true,
                                            onClick = { onShowHdrModeDialog() }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Settings Backup & Migration") {
                                        MorphePreferenceRow(
                                            title = "Backup & Export/Import Settings",
                                            settingId = "settings_backup",
                                            description = "Export all settings, custom layouts, bookmarks, and watch history as portable JSON (Schema v2), or restore a backup",
                                            iconRes = com.freedom.player.core.ui.R.drawable.ic_m3_sync,
                                            trailingContent = {
                                                BasicText("›", style = TextStyle(color = Color.Gray, fontSize = 20.sp))
                                            },
                                            onClick = { onShowBackupDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Reset All Settings to Defaults",
                                            settingId = "reset_settings",
                                            description = "Restore factory default preferences for all player, subtitle, gesture, and library settings",
                                            trailingContent = {
                                                BasicText("RESET", style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                                            },
                                            onClick = { onShowResetSettingsDialog() }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Cache & Storage Management") {
                                        MorphePreferenceRow(
                                            title = "Subtitle Download Cache",
                                            settingId = "clear_sub_cache",
                                            description = "Temporarily downloaded online subtitle cache",
                                            trailingContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    BasicText("Clear", style = TextStyle(color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                                                }
                                            },
                                            onClick = { onShowClearSubCacheDialog() }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Diagnostics & About") {
                                        MorphePreferenceRow(
                                            title = "Copy System Diagnostics",
                                            settingId = "copy_diagnostics",
                                            description = "Copies device model, Android OS version, MPV library build, and decoder status to clipboard",
                                            trailingContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    BasicText("Copy", style = TextStyle(color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                                                }
                                            },
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                val appVer = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.0-dev120"
                                                val diag = "FreedomPlayer $appVer\nDevice: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} (Android ${android.os.Build.VERSION.RELEASE}, API ${android.os.Build.VERSION.SDK_INT})\nABI: ${android.os.Build.SUPPORTED_ABIS.joinToString()}\nHWDEC: ${appSettings.hardwareDecodingProfile}\nMPV Log: ${appSettings.mpvLogLevel}"
                                                cm?.setPrimaryClip(android.content.ClipData.newPlainText("FreedomPlayer Diagnostics", diag))
                                                Toast.makeText(context, "Diagnostics copied to clipboard", Toast.LENGTH_SHORT).show()
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "MPV Engine Log Level",
                                            settingId = "mpv_log_level",
                                            description = "Console logging verbosity for player engine events (${appSettings.mpvLogLevel.uppercase()})",
                                            trailingValue = appSettings.mpvLogLevel.uppercase(),
                                            showChevron = true,
                                            onClick = { onShowLogLevelDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Replay Welcome Tour",
                                            settingId = "replay_onboarding_tour",
                                            description = "Re-open the 4-step FreedomPlayer setup & feature tour",
                                            showChevron = true,
                                            onClick = { onReplayOnboardingTour() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "About FreedomPlayer",
                                            settingId = "about_freedom_player",
                                            description = "FreedomPlayer v1.0 • Standalone open-source offline media player • Zero telemetry",
                                            trailingContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    val appVerBadge = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.0-dev120"
                                                    BasicText("v$appVerBadge", style = TextStyle(color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                                }
                                            }
                                        )
                                    }
    }
}
