package com.freedom.player.core.ui.settings

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*

@Composable
fun SettingsThemeSection(
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onShowThemeDialog: () -> Unit,
    onShowAccentColorDialog: () -> Unit,
    onShowFolderColorDialog: () -> Unit,
    onShowAppIconDialog: () -> Unit,
    onShowAnimationScaleDialog: () -> Unit,
    onShowRefreshRateDialog: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxWidth()) {
                                    M3SettingsGroupCard(title = "Theme & Color Palette") {
                                        MorphePreferenceRow(
                                            title = "App Theme",
                                            settingId = "app_theme",
                                            description = "Cinema Dark, OLED, Studio Monochrome, Charcoal, Warm Sepia, Fossify, Plum, Sapphire, Emerald, Crimson, Light",
                                            trailingValue = appSettings.appTheme.uppercase(),
                                            showChevron = true,
                                            onClick = { onShowThemeDialog() }
                                        )

                                        M3CardDivider()

                                        val isCustomAccent = appSettings.customAccentColorHex.isNotBlank()
                                        val currentAccentHex = if (isCustomAccent) {
                                            appSettings.customAccentColorHex
                                        } else {
                                            String.format("#%06X", (0xFFFFFF and colors.accent.toArgb()))
                                        }

                                        MorphePreferenceRow(
                                            title = "Custom Accent Color",
                                            settingId = "custom_accent_color",
                                            description = if (isCustomAccent) "Custom Tone: ${appSettings.customAccentColorHex.uppercase()}" else "Following theme preset ($currentAccentHex)",
                                            trailingContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (isCustomAccent) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(Color.White.copy(alpha = 0.08f))
                                                                .clickable {
                                                                    onUpdateSettings(appSettings.copy(customAccentColorHex = ""))
                                                                    Toast.makeText(context, "Accent reset to theme preset", Toast.LENGTH_SHORT).show()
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
                                                            .clickable { onShowAccentColorDialog() },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(colors.accent)
                                                                .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = { onShowAccentColorDialog() }
                                        )

                                        M3CardDivider()

                                        val isCustomFolder = appSettings.customFolderColorHex.isNotBlank()
                                        val currentFolderHex = if (isCustomFolder) {
                                            appSettings.customFolderColorHex
                                        } else {
                                            String.format("#%06X", (0xFFFFFF and colors.folderColor.toArgb()))
                                        }

                                        MorphePreferenceRow(
                                            title = "Folder Color",
                                            settingId = "folder_color",
                                            description = if (isCustomFolder) "Custom Tone: ${appSettings.customFolderColorHex.uppercase()}" else "Following theme preset ($currentFolderHex)",
                                            trailingContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (isCustomFolder) {
                                                        Box(
                                                            modifier = Modifier
                                                                .touchTarget()
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(Color.White.copy(alpha = 0.08f))
                                                                .clickable {
                                                                    onUpdateSettings(appSettings.copy(customFolderColorHex = ""))
                                                                    Toast.makeText(context, "Folder color reset to theme preset", Toast.LENGTH_SHORT).show()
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
                                                            .clickable { onShowFolderColorDialog() },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(colors.folderColor)
                                                                .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = { onShowFolderColorDialog() }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "App Identity & Launcher") {
                                        val activeIcon = remember(appSettings.appIcon) {
                                            AppIconManager.getIconById(appSettings.appIcon)
                                        }
                                        MorphePreferenceRow(
                                            title = "App Icon",
                                            settingId = "icon_selector",
                                            description = "${activeIcon.title} • ${activeIcon.badge}",
                                            trailingContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Image(
                                                        painter = painterResource(id = activeIcon.previewResId),
                                                        contentDescription = activeIcon.title,
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    BasicText("›", style = TextStyle(color = colors.textSecondary.copy(alpha = 0.5f), fontSize = 18.sp))
                                                }
                                            },
                                            onClick = { onShowAppIconDialog() }
                                        )
                                        M3CardDivider()
                                        MorphePreferenceRow(
                                            title = "Startup Splash Animation",
                                            settingId = "startup_animation",
                                            description = "Show animated FreedomPlayer branding intro on cold start",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.showStartupAnimation,
                                                    onCheckedChange = { isEnabled ->
                                                        onUpdateSettings(appSettings.copy(showStartupAnimation = isEnabled))
                                                    }
                                                )
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Display & Motion Performance") {
                                        MorphePreferenceRow(
                                            title = "Animation Scale",
                                            settingId = "animation_scale",
                                            description = "Global animation duration scale (${appSettings.animationScale}x)",
                                            trailingValue = "${appSettings.animationScale}x",
                                            showChevron = true,
                                            onClick = { onShowAnimationScaleDialog() }
                                        )
                                        M3CardDivider()
                                        MorphePreferenceRow(
                                            title = "Display Refresh Rate",
                                            settingId = "display_refresh_rate",
                                            description = when (appSettings.displayRefreshRateMode) {
                                                "high" -> "High / Smooth (90Hz / 120Hz)"
                                                "low" -> "Standard (60Hz battery saving)"
                                                else -> "Auto (System managed default)"
                                            },
                                            trailingValue = appSettings.displayRefreshRateMode.uppercase(),
                                            showChevron = true,
                                            onClick = { onShowRefreshRateDialog() }
                                        )
                                    }
    }
}
