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
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*

@Composable
fun SettingsLibrarySection(
    appSettings: AppSettings,
    folderViewIsList: Boolean,
    folderColumnCount: Int,
    videoViewIsList: Boolean,
    videoColumnCount: Int,
    thumbnailCacheSizeMb: Double,
    onNavigateSubpage: (String) -> Unit,
    onUpdateSettings: (AppSettings) -> Unit,
    onAdaptiveThumbnailsToggled: (Boolean) -> Unit,
    onShowSearchBarStyleDialog: () -> Unit,
    onShowRefreshMethodDialog: () -> Unit,
    onShowThumbnailPositionDialog: () -> Unit,
    onShowClearHistoryDialog: () -> Unit,
    onShowClearCacheDialog: () -> Unit,
    onShowClearNetworkCacheDialog: () -> Unit = {},
    onShowResetNetworkPrefsDialog: () -> Unit = {},
    onShowBottomNavConfigDialog: () -> Unit = {},
    onShowBadgeColorDialog: () -> Unit = {},
    onShowYoutubeQualityDialog: () -> Unit = {},
    onShowYoutubeCodecDialog: () -> Unit = {}
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth()) {
                                    M3SettingsGroupCard(title = "Screen Defaults") {
                                        MorphePreferenceRow(
                                            title = "Folder Screen Defaults",
                                            settingId = "folder_defaults",
                                            description = "Default view mode (${if (folderViewIsList) "List" else "Grid"}), ${folderColumnCount} cols, sort & grouping",
                                            trailingValue = if (folderViewIsList) "List" else "Grid",
                                            showChevron = true,
                                            onClick = { onNavigateSubpage("FOLDER_DEFAULTS") }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Video Browser Defaults",
                                            settingId = "video_defaults",
                                            description = "Default view mode (${if (videoViewIsList) "List" else "Grid"}), ${videoColumnCount} cols, sort & grouping",
                                            trailingValue = if (videoViewIsList) "List" else "Grid",
                                            showChevron = true,
                                            onClick = { onNavigateSubpage("VIDEO_DEFAULTS") }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Display & Interaction") {
                                        MorphePreferenceRow(
                                            title = "Search Bar Style",
                                            settingId = "search_bar_style",
                                            description = if (appSettings.searchBarStyle == "capsule") "Classic Capsule (Pill)" else "Modern Squarish (Fossify)",
                                            trailingContent = {
                                                OneUiSegmentedPill(
                                                    options = listOf("Capsule", "Squarish"),
                                                    selectedIndex = if (appSettings.searchBarStyle == "capsule") 0 else 1,
                                                    onOptionSelected = { idx ->
                                                        val chosen = if (idx == 0) "capsule" else "fossify"
                                                        onUpdateSettings(appSettings.copy(searchBarStyle = chosen))
                                                    }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Refresh Method",
                                            settingId = "refresh_method",
                                            description = when (appSettings.refreshMethod) {
                                                "PULL_TO_REFRESH" -> "Swipe down only"
                                                "AUTO_RELOAD" -> "Auto reload on resume only"
                                                "MANUAL" -> "Manual only (via 3-dot menu)"
                                                else -> "Swipe down + Auto reload (Both)"
                                            },
                                            trailingValue = when (appSettings.refreshMethod) {
                                                "PULL_TO_REFRESH" -> "Swipe"
                                                "AUTO_RELOAD" -> "Auto"
                                                "MANUAL" -> "Manual"
                                                else -> "Both"
                                            },
                                            showChevron = true,
                                            onClick = { onShowRefreshMethodDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Bottom Navigation Bar",
                                            settingId = "bottom_nav_bar_config",
                                            description = "Configure tabs, visibility, and rearrange ribbon order",
                                            showChevron = true,
                                            onClick = { onShowBottomNavConfigDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Folder Unplayed Badges",
                                            settingId = "folder_unplayed_badge",
                                            description = "Display unplayed video count badge on folder cards",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.showFolderUnplayedBadge,
                                                    onCheckedChange = { isChecked ->
                                                        onUpdateSettings(appSettings.copy(showFolderUnplayedBadge = isChecked))
                                                    }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Scroll to Last Played Video",
                                            settingId = "scroll_folder_to_last_played",
                                            description = "Jump to most recently played video when entering a folder",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.scrollFolderToLastPlayed,
                                                    onCheckedChange = { isChecked ->
                                                        onUpdateSettings(appSettings.copy(scrollFolderToLastPlayed = isChecked))
                                                    }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Adaptive Scene Thumbnails",
                                            description = "Extract representative scene with non-black luminance analysis and multi-frame fallback",
                                            settingId = "vivid_thumbnails",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.vividThumbnails,
                                                    onCheckedChange = { isEnabled ->
                                                        onAdaptiveThumbnailsToggled(isEnabled)
                                                    }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Thumbnail Frame Position",
                                            settingId = "thumbnail_frame_position",
                                            description = "Capture frame at ${((appSettings.thumbnailFramePosition) * 100).toInt()}% of video duration",
                                            trailingValue = "${((appSettings.thumbnailFramePosition) * 100).toInt()}%",
                                            showChevron = true,
                                            onClick = { onShowThumbnailPositionDialog() }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "File Scanner & Badges") {
                                        MorphePreferenceRow(
                                            title = "Show Hidden Files & Folders",
                                            settingId = "show_hidden_files",
                                            description = "Scan dotfiles and .nomedia directories in media library",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.showHiddenFiles,
                                                    onCheckedChange = { isChecked ->
                                                        onUpdateSettings(appSettings.copy(showHiddenFiles = isChecked))
                                                    }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Highlight Newly Added Videos",
                                            settingId = "newly_added_tag",
                                            description = "Display prominent 'NEW' badge on unopened videos",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.newlyAddedTag,
                                                    onCheckedChange = { isChecked ->
                                                        onUpdateSettings(appSettings.copy(newlyAddedTag = isChecked))
                                                    }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Highlight Played Videos",
                                            settingId = "already_played_tag",
                                            description = "Display 'WATCHED' badge overlay on finished videos",
                                            trailingContent = {
                                                MorpheSwitch(
                                                    checked = appSettings.alreadyPlayedTag,
                                                    onCheckedChange = { isChecked ->
                                                        onUpdateSettings(appSettings.copy(alreadyPlayedTag = isChecked))
                                                    }
                                                )
                                            }
                                        )

                                        M3CardDivider()

                                        val isCustomBadge = appSettings.customBadgeColorHex.isNotBlank()
                                        val currentBadgeHex = if (isCustomBadge) {
                                            appSettings.customBadgeColorHex
                                        } else {
                                            String.format("#%06X", (0xFFFFFF and colors.badgeColor.toArgb()))
                                        }

                                        MorphePreferenceRow(
                                            title = "Badge Color",
                                            settingId = "badge_color",
                                            description = if (isCustomBadge) "Custom Tone: ${appSettings.customBadgeColorHex.uppercase()}" else "Following theme accent ($currentBadgeHex)",
                                            trailingContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (isCustomBadge) {
                                                        Box(
                                                            modifier = Modifier
                                                                .touchTarget()
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(colors.surfaceContainerHigh)
                                                                .clickable {
                                                                    onUpdateSettings(appSettings.copy(customBadgeColorHex = ""))
                                                                    Toast.makeText(context, "Badge color reset to theme accent", Toast.LENGTH_SHORT).show()
                                                                }
                                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            BasicText(
                                                                text = "RESET",
                                                                style = TextStyle(color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .touchTarget()
                                                            .clickable { onShowBadgeColorDialog() },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(CircleShape)
                                                                .background(colors.badgeColor)
                                                                .border(1.5.dp, colors.outlineVariant, CircleShape)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = { onShowBadgeColorDialog() }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    M3SettingsGroupCard(title = "Data & Maintenance") {
                                        MorphePreferenceRow(
                                            title = "Clear Watch History",
                                            settingId = "clear_history",
                                            description = "Wipes smart resume positions & last played history",
                                            trailingContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .background(FreedomPalette.DangerRed.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    BasicText("Clear", style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                                                }
                                            },
                                            onClick = { onShowClearHistoryDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Clear Thumbnail Cache",
                                            settingId = "clear_cache",
                                            description = if (thumbnailCacheSizeMb > 0.05)
                                                String.format(java.util.Locale.US, "Frees up storage space (Currently %.1f MB cached)", thumbnailCacheSizeMb)
                                            else
                                                "Frees up storage space (Currently 0 MB cached)",
                                            trailingContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    BasicText("Clear", style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                                                }
                                            },
                                            onClick = { onShowClearCacheDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Default YouTube Quality",
                                            settingId = "youtube_default_quality",
                                            description = "Applies to all new YouTube videos; per-video changes stay temporary",
                                            trailingValue = when (appSettings.youtubeDefaultQualityHeight) {
                                                0 -> "Highest"
                                                1440 -> "1440p (2K)"
                                                2160 -> "2160p (4K)"
                                                else -> "${appSettings.youtubeDefaultQualityHeight}p"
                                            },
                                            showChevron = true,
                                            onClick = { onShowYoutubeQualityDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Preferred YouTube Codec",
                                            settingId = "youtube_preferred_codec",
                                            description = "Prefer AV1, VP9, or H.264 when available at the target resolution",
                                            trailingValue = when (appSettings.youtubePreferredCodec.lowercase()) {
                                                "av1" -> "AV1"
                                                "vp9" -> "VP9"
                                                "h264" -> "H.264"
                                                else -> "Auto"
                                            },
                                            showChevron = true,
                                            onClick = { onShowYoutubeCodecDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Clear Network Cache & Memory",
                                            settingId = "clear_network_cache",
                                            description = "Clears scanned remote folders, durations, thumbnail RAM/disk cache, and active stream proxies",
                                            trailingContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    BasicText("Clear", style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                                                }
                                            },
                                            onClick = { onShowClearNetworkCacheDialog() }
                                        )

                                        M3CardDivider()

                                        MorphePreferenceRow(
                                            title = "Reset Network View Preferences",
                                            settingId = "reset_network_prefs",
                                            description = "Restores per-server and per-folder view, column, sort, and group-by settings",
                                            trailingContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .background(FreedomPalette.DangerRed.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    BasicText("Reset", style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                                                }
                                            },
                                            onClick = { onShowResetNetworkPrefsDialog() }
                                        )
                                    }

    }
}
