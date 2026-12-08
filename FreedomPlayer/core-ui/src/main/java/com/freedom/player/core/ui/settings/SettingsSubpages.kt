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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.StudioTemplates
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.components.*

@Composable
fun SettingsFolderDefaultsSubpage(
    folderViewIsList: Boolean,
    folderColumnCount: Int,
    folderSortMode: String,
    folderSortAscending: Boolean,
    folderGroupBy: String,
    onToggleFolderViewIsList: ((Boolean) -> Unit)? = null,
    onShowFolderViewModeDialog: () -> Unit,
    onShowFolderColumnCountDialog: () -> Unit,
    onShowFolderSortDialog: () -> Unit,
    onShowFolderGroupDialog: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
                                        M3SettingsGroupCard(title = "Layout & Grid") {
                                            MorphePreferenceRow(
                                                title = "Default View Mode",
                                                settingId = "folder_default_view_mode",
                                                description = if (folderViewIsList) "List layout (Single column with detailed statistics)" else "Grid layout (Multi-column with folder thumbnails)",
                                                trailingContent = if (onToggleFolderViewIsList != null) {
                                                    {
                                                        OneUiSegmentedPill(
                                                            options = listOf("Grid", "List"),
                                                            selectedIndex = if (folderViewIsList) 1 else 0,
                                                            onOptionSelected = { idx -> onToggleFolderViewIsList(idx == 1) }
                                                        )
                                                    }
                                                } else null,
                                                trailingValue = if (onToggleFolderViewIsList == null) (if (folderViewIsList) "List" else "Grid") else null,
                                                showChevron = onToggleFolderViewIsList == null,
                                                onClick = if (onToggleFolderViewIsList != null) null else onShowFolderViewModeDialog
                                            )
                                            M3CardDivider()
                                            MorphePreferenceRow(
                                                title = "Grid Column Count",
                                                settingId = "folder_grid_column_count",
                                                description = "$folderColumnCount columns across folder browser grid",
                                                trailingValue = "$folderColumnCount Columns",
                                                showChevron = true,
                                                onClick = { onShowFolderColumnCountDialog() }
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        M3SettingsGroupCard(title = "Sorting & Grouping") {
                                            MorphePreferenceRow(
                                                title = "Default Sort Order",
                                                settingId = "folder_default_sort_order",
                                                description = "Folders sorted by $folderSortMode (${if (folderSortAscending) "Ascending" else "Descending"})",
                                                trailingValue = "${folderSortMode.replaceFirstChar { it.uppercase() }} ${if (folderSortAscending) "▲" else "▼"}",
                                                showChevron = true,
                                                onClick = { onShowFolderSortDialog() }
                                            )
                                            M3CardDivider()
                                            MorphePreferenceRow(
                                                title = "Default Grouping",
                                                settingId = "folder_default_grouping",
                                                description = folderGroupBy,
                                                trailingValue = if (folderGroupBy.contains("not", ignoreCase = true)) "None" else "Grouped",
                                                showChevron = true,
                                                onClick = { onShowFolderGroupDialog() }
                                            )
                                        }
    }
}

@Composable
fun SettingsVideoDefaultsSubpage(
    videoViewIsList: Boolean,
    videoColumnCount: Int,
    videoSortMode: String,
    videoSortAscending: Boolean,
    videoGroupBy: String,
    onToggleVideoViewIsList: ((Boolean) -> Unit)? = null,
    onShowVideoViewModeDialog: () -> Unit,
    onShowVideoColumnCountDialog: () -> Unit,
    onShowVideoSortDialog: () -> Unit,
    onShowVideoGroupDialog: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
                                        M3SettingsGroupCard(title = "Layout & Grid") {
                                            MorphePreferenceRow(
                                                title = "Default View Mode",
                                                settingId = "video_default_view_mode",
                                                description = if (videoViewIsList) "List layout (Single column with file details & resolution)" else "Grid layout (Card grid with 16:9 thumbnails)",
                                                trailingContent = if (onToggleVideoViewIsList != null) {
                                                    {
                                                        OneUiSegmentedPill(
                                                            options = listOf("Grid", "List"),
                                                            selectedIndex = if (videoViewIsList) 1 else 0,
                                                            onOptionSelected = { idx -> onToggleVideoViewIsList(idx == 1) }
                                                        )
                                                    }
                                                } else null,
                                                trailingValue = if (onToggleVideoViewIsList == null) (if (videoViewIsList) "List" else "Grid") else null,
                                                showChevron = onToggleVideoViewIsList == null,
                                                onClick = if (onToggleVideoViewIsList != null) null else onShowVideoViewModeDialog
                                            )
                                            M3CardDivider()
                                            MorphePreferenceRow(
                                                title = "Grid Column Count",
                                                settingId = "video_grid_column_count",
                                                description = "$videoColumnCount columns across video browser grid",
                                                trailingValue = "$videoColumnCount Columns",
                                                showChevron = true,
                                                onClick = { onShowVideoColumnCountDialog() }
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        M3SettingsGroupCard(title = "Sorting & Grouping") {
                                            MorphePreferenceRow(
                                                title = "Default Sort Order",
                                                settingId = "video_default_sort_order",
                                                description = "Videos sorted by $videoSortMode (${if (videoSortAscending) "Ascending" else "Descending"})",
                                                trailingValue = "${videoSortMode.replaceFirstChar { it.uppercase() }} ${if (videoSortAscending) "▲" else "▼"}",
                                                showChevron = true,
                                                onClick = { onShowVideoSortDialog() }
                                            )
                                            M3CardDivider()
                                            MorphePreferenceRow(
                                                title = "Default Grouping",
                                                settingId = "video_default_grouping",
                                                description = videoGroupBy,
                                                trailingValue = if (videoGroupBy.contains("not", ignoreCase = true)) "None" else "Grouped",
                                                showChevron = true,
                                                onClick = { onShowVideoGroupDialog() }
                                            )
                                        }
    }
}

@Composable
fun SettingsLandscapeLayoutsSubpage(
    appSettings: AppSettings,
    onShowResetCustomLayoutDialog: () -> Unit,
    onOpenLayoutStudio: () -> Unit,
    onShowPresetsDialog: () -> Unit,
    onShowTransferDialog: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        M3SettingsGroupCard(title = "Mode 5 Layout Studio") {
            MorphePreferenceRow(
                title = "Layout Studio (Mode 5 Custom Designer)",
                settingId = "layout_studio",
                description = "Interactive 6-zone layout editor with authentic YouTube or Freedom icon sets",
                trailingValue = "Open",
                showChevron = true,
                onClick = { onOpenLayoutStudio() }
            )
            M3CardDivider()
            MorphePreferenceRow(
                title = "Saved Layout Presets",
                settingId = "saved_layout_presets",
                description = if (appSettings.savedStudioPresets.isEmpty())
                    "No custom presets saved. Save your current layout as a preset."
                else
                    "${appSettings.savedStudioPresets.size} custom preset${if (appSettings.savedStudioPresets.size == 1) "" else "s"} saved",
                trailingValue = "Manage",
                showChevron = true,
                onClick = { onShowPresetsDialog() }
            )
            M3CardDivider()
            MorphePreferenceRow(
                title = "Transfer & Share Layout",
                settingId = "transfer_share_layout",
                description = "Export current layout via share sheet / clipboard or import from code",
                trailingValue = "Transfer",
                showChevron = true,
                onClick = { onShowTransferDialog() }
            )
            M3CardDivider()
            MorphePreferenceRow(
                title = "Reset Layout to Default",
                settingId = "reset_custom_layout",
                description = "Restore Mode 5 layout back to Classic Center defaults",
                trailingValue = "Reset",
                showChevron = true,
                onClick = { onShowResetCustomLayoutDialog() }
            )
        }
    }
}
