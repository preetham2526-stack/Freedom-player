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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*

@Composable
fun SettingsSubtitlesSection(
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onShowSubFontSizeDialog: () -> Unit,
    onShowSubColorDialog: () -> Unit,
    onShowSubBackgroundOpacityDialog: () -> Unit,
    onShowSubPositionDialog: () -> Unit,
    onShowSubMarginDialog: () -> Unit,
    onShowSubAssOverrideDialog: () -> Unit,
    onShowSubLanguageDialog: () -> Unit,
    onShowSubEncodingDialog: () -> Unit,
    onShowSubProviderDialog: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxWidth()) {
                                    MorpheSectionHeader("Live Subtitle Preview")
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(96.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF0F141C))
                                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        val subColor = try {
                                            Color(android.graphics.Color.parseColor(appSettings.subtitleTextColor))
                                        } catch (e: IllegalArgumentException) { Color.White }
                                        val isPill = appSettings.subtitleBoxStyle == "pill"
                                        val bgAlpha = (appSettings.subtitleBackgroundOpacity / 100f).coerceIn(0f, 1f)
                                        val subBg = if (bgAlpha > 0f) Color.Black.copy(alpha = bgAlpha) else Color.Transparent
                                        val previewShape = if (isPill) {
                                            RoundedCornerShape(percent = appSettings.subtitlePillRadiusPercent.coerceIn(0, 50))
                                        } else {
                                            RoundedCornerShape(0.dp)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .padding(bottom = (appSettings.subtitleMarginY / 2).coerceIn(6, 24).dp)
                                                .clip(previewShape)
                                                .background(subBg, previewShape)
                                                .then(
                                                    if (isPill) Modifier.border(0.75.dp, Color.White.copy(alpha = 0.16f), previewShape)
                                                    else Modifier
                                                )
                                                .padding(horizontal = if (isPill) 14.dp else 10.dp, vertical = if (isPill) 6.dp else 4.dp)
                                        ) {
                                            BasicText(
                                                text = "The quick brown fox jumps over the lazy dog",
                                                style = TextStyle(
                                                    color = subColor,
                                                    fontSize = (appSettings.subtitleFontSize * 0.38f).coerceIn(12f, 20f).sp,
                                                    fontWeight = if (appSettings.subtitleBold) FontWeight.Bold else FontWeight.Normal
                                                )
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Subtitle Styling & Appearance") {
                                        MorphePreferenceRow(
                                            title = "Subtitle Font Size",
                                            settingId = "subtitle_font_size",
                                            description = "Scale subtitle text size (${appSettings.subtitleFontSize}pt)",
                                            trailingValue = "${appSettings.subtitleFontSize} pt",
                                            showChevron = true,
                                            onClick = { onShowSubFontSizeDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Subtitle Text Color",
                                            settingId = "subtitle_text_color",
                                            description = "Primary foreground color for subtitle typography",
                                            trailingContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    val parsedColor = try {
                                                        Color(android.graphics.Color.parseColor(appSettings.subtitleTextColor))
                                                    } catch (e: IllegalArgumentException) { Color.White }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(parsedColor)
                                                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    BasicText(
                                                        text = appSettings.subtitleTextColor.uppercase(),
                                                        style = TextStyle(color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Normal)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    BasicText("›", style = TextStyle(color = colors.textSecondary.copy(alpha = 0.5f), fontSize = 18.sp))
                                                }
                                            },
                                            onClick = { onShowSubColorDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Subtitle Box Style",
                                            settingId = "subtitle_box_style",
                                            description = if (appSettings.subtitleBoxStyle == "pill") {
                                                "Rounded Pill overlay with ${appSettings.subtitlePillRadiusPercent}% corners"
                                            } else {
                                                "Classic MPV text / rectangular background box"
                                            },
                                            trailingValue = if (appSettings.subtitleBoxStyle == "pill") "Rounded Pill" else "Classic",
                                            showChevron = true,
                                            onClick = {
                                                val nextStyle = if (appSettings.subtitleBoxStyle == "pill") "classic" else "pill"
                                                val nextOpacity = if (nextStyle == "pill" && appSettings.subtitleBackgroundOpacity == 0) 32 else appSettings.subtitleBackgroundOpacity
                                                onUpdateSettings(appSettings.copy(subtitleBoxStyle = nextStyle, subtitleBackgroundOpacity = nextOpacity))
                                            }
                                        )

                                        if (appSettings.subtitleBoxStyle == "pill") {
                                            M3CardDivider()

                                            MorphePreferenceRow(
                                                title = "Pill Corner Radius",
                                                settingId = "subtitle_pill_radius",
                                                description = "Corner roundness of the subtitle pill background",
                                                trailingContent = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(Color.White.copy(alpha = 0.08f))
                                                                .clickable {
                                                                    val next = (appSettings.subtitlePillRadiusPercent - 5).coerceIn(0, 50)
                                                                    onUpdateSettings(appSettings.copy(subtitlePillRadiusPercent = next))
                                                                }
                                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                                        ) {
                                                            BasicText("–", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                                        }
                                                        BasicText(
                                                            "${appSettings.subtitlePillRadiusPercent}%",
                                                            style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(Color.White.copy(alpha = 0.08f))
                                                                .clickable {
                                                                    val next = (appSettings.subtitlePillRadiusPercent + 5).coerceIn(0, 50)
                                                                    onUpdateSettings(appSettings.copy(subtitlePillRadiusPercent = next))
                                                                }
                                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                                        ) {
                                                            BasicText("+", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                                        }
                                                    }
                                                }
                                            )
                                        }

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Subtitle Background Box",
                                            settingId = "subtitle_background_box",
                                            description = "Background scrim opacity behind text (${appSettings.subtitleBackgroundOpacity}%)",
                                            trailingValue = "${appSettings.subtitleBackgroundOpacity}%",
                                            showChevron = true,
                                            onClick = { onShowSubBackgroundOpacityDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Bold Subtitles",
                                            settingId = "subtitle_bold",
                                            description = "Render subtitles with bold typography for maximum visibility",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.subtitleBold,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(subtitleBold = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Text Outline & Border",
                                            settingId = "subtitle_border",
                                            description = "High-contrast dark border stroke around characters",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.subtitleBorderEnabled,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(subtitleBorderEnabled = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Vertical Position",
                                            settingId = "subtitle_position",
                                            description = "Vertical screen placement (${appSettings.subtitlePosition}%)",
                                            trailingValue = "${appSettings.subtitlePosition}%",
                                            showChevron = true,
                                            onClick = { onShowSubPositionDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Bottom Margin",
                                            settingId = "subtitle_margin",
                                            description = "Pixel margin from screen edge (${appSettings.subtitleMarginY}px)",
                                            trailingValue = "${appSettings.subtitleMarginY} px",
                                            showChevron = true,
                                            onClick = { onShowSubMarginDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Lift Above Controls",
                                            settingId = "subtitle_lift_above_controls",
                                            description = "Lift subtitles dynamically when playback controls are visible",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.liftSubtitlesAboveControls,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(liftSubtitlesAboveControls = it)) }
                                                )
                                            }
                                        )

                                        if (appSettings.liftSubtitlesAboveControls) {
                                            M3CardDivider()

                                            MorphePreferenceRow(
                                                title = "Subtitle Jump Mode",
                                                settingId = "subtitle_lift_mode",
                                                description = if (appSettings.subtitleLiftMode == "manual") {
                                                    "Manual fixed offset (+${appSettings.subtitleManualLiftAmount}px when controls visible)"
                                                } else {
                                                    "Auto geometry-aware clearance above seekbar"
                                                },
                                                trailingValue = if (appSettings.subtitleLiftMode == "manual") "Manual" else "Auto",
                                                showChevron = true,
                                                onClick = {
                                                    val nextMode = if (appSettings.subtitleLiftMode == "manual") "auto" else "manual"
                                                    onUpdateSettings(appSettings.copy(subtitleLiftMode = nextMode))
                                                }
                                            )

                                            if (appSettings.subtitleLiftMode == "manual") {
                                                M3CardDivider()

                                                MorphePreferenceRow(
                                                    title = "Manual Jump Height",
                                                    settingId = "subtitle_manual_lift_amount",
                                                    description = "Extra vertical jump added above bottom margin",
                                                    trailingContent = {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .background(Color.White.copy(alpha = 0.08f))
                                                                    .clickable {
                                                                        val next = (appSettings.subtitleManualLiftAmount - 10).coerceIn(0, 250)
                                                                        onUpdateSettings(appSettings.copy(subtitleManualLiftAmount = next))
                                                                    }
                                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                                            ) {
                                                                BasicText("–", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                                            }
                                                            BasicText(
                                                                "+${appSettings.subtitleManualLiftAmount}px",
                                                                style = TextStyle(color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                            )
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .background(Color.White.copy(alpha = 0.08f))
                                                                    .clickable {
                                                                        val next = (appSettings.subtitleManualLiftAmount + 10).coerceIn(0, 250)
                                                                        onUpdateSettings(appSettings.copy(subtitleManualLiftAmount = next))
                                                                    }
                                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                                            ) {
                                                                BasicText("+", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                                                            }
                                                        }
                                                    }
                                                )
                                            }
                                        }

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Override Subtitle Styles",
                                            settingId = "subtitle_ass_override",
                                            description = when (appSettings.subtitleAssOverride) {
                                                "strip" -> "Strip formatting tags from .ass subtitles"
                                                "no" -> "Preserve embedded styling and positions"
                                                else -> "Force player font size, colors & margins (Default)"
                                            },
                                            trailingValue = when (appSettings.subtitleAssOverride) {
                                                "strip" -> "Strip"
                                                "no" -> "Preserve"
                                                else -> "Force"
                                            },
                                            showChevron = true,
                                            onClick = { onShowSubAssOverrideDialog() }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Synchronization & Transcription") {
                                        MorphePreferenceRow(
                                            title = "Preferred Subtitle Language",
                                            settingId = "subtitle_language",
                                            description = "Priority track language for embedded subtitles (${appSettings.defaultSubtitleLanguage.uppercase()})",
                                            trailingValue = appSettings.defaultSubtitleLanguage.uppercase(),
                                            showChevron = true,
                                            onClick = { onShowSubLanguageDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Subtitle Character Encoding",
                                            settingId = "subtitle_encoding",
                                            description = "Codepage for non-UTF-8 external subtitle files (${appSettings.subtitleEncoding.uppercase()})",
                                            trailingValue = appSettings.subtitleEncoding.uppercase(),
                                            showChevron = true,
                                            onClick = { onShowSubEncodingDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Device Live Transcription",
                                            settingId = "live_caption",
                                            description = "Open Android on-device Live Caption accessibility system settings",
                                            trailingValue = "System",
                                            showChevron = true,
                                            onClick = {
                                                try {
                                                    val intent = android.content.Intent(android.provider.Settings.ACTION_CAPTIONING_SETTINGS)
                                                    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    context.startActivity(intent)
                                                } catch (e: Exception) {
                                                    android.util.Log.w("SettingsSubtitles", "Failed to launch caption settings intent", e)
                                                    Toast.makeText(context, "System caption settings unavailable", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Online Search & Downloads") {
                                        MorphePreferenceRow(
                                            title = "Subtitles Enabled by Default",
                                            settingId = "subtitles_enabled_default",
                                            description = "Automatically enable subtitles when available on video load",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.subtitlesEnabledByDefault,
                                                    onCheckedChange = { onUpdateSettings(appSettings.copy(subtitlesEnabledByDefault = it)) }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Online Subtitles Provider",
                                            settingId = "subtitle_provider",
                                            description = "Default search engine for downloading external subtitles",
                                            trailingValue = appSettings.subtitleDefaultProvider,
                                            showChevron = true,
                                            onClick = { onShowSubProviderDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Subtitles Storage Directory",
                                            settingId = "subtitle_directory",
                                            description = "Downloaded subtitles are saved to Downloads/FreedomSubtitles",
                                            trailingContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    BasicText("LOCAL", style = TextStyle(color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                                                }
                                            }
                                        )
                                    }

    }
}
