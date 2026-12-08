package com.freedom.player.core.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.components.MorpheSwitch

data class BottomNavTabItem(
    val id: String,
    val title: String,
    val description: String,
    val iconRes: Int
)

val ALL_BOTTOM_NAV_TABS = listOf(
    BottomNavTabItem("local", "Local Media", "Device folders and video library", R.drawable.ic_m3_folder),
    BottomNavTabItem("network", "Network Storage", "SMB, WebDAV, FTP shares", R.drawable.ic_m3_cloud),
    BottomNavTabItem("recent", "Recent Videos", "Watch history & resume playback", R.drawable.ic_m3_history),
    BottomNavTabItem("playlist", "Playlists & Favorites", "Custom playlists & starred videos", R.drawable.ic_m3_star),
    BottomNavTabItem("search", "Search", "Quick in-place search for folders and videos", R.drawable.ic_m3_search),
    BottomNavTabItem("settings", "Settings Shortcut", "Direct launcher for settings screen", R.drawable.ic_m3_settings)
)

@Composable
fun BottomNavConfigDialog(
    appSettings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    val colors = LocalFreedomColors.current

    // Parse current order
    val defaultOrder = listOf("local", "network", "recent", "playlist", "search", "settings")
    val initialOrder = remember(appSettings.bottomNavTabsOrder) {
        val parsed = appSettings.bottomNavTabsOrder.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val combined = parsed + defaultOrder.filter { it !in parsed }
        combined.distinct()
    }
    val initialEnabled = remember(appSettings.bottomNavTabsEnabled) {
        val parsed = appSettings.bottomNavTabsEnabled.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        parsed.toSet()
    }

    var order by remember { mutableStateOf(initialOrder) }
    var enabledSet by remember { mutableStateOf(initialEnabled) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                // Header
                BasicText(
                    text = "Bottom Navigation Bar",
                    style = TextStyle(
                        color = colors.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = "Turn tabs on/off and use ▲ ▼ to reorder",
                    style = TextStyle(
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Scrollable List of Tabs
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    order.forEachIndexed { index, tabId ->
                        val item = ALL_BOTTOM_NAV_TABS.find { it.id == tabId }
                        if (item != null) {
                            val isEnabled = enabledSet.contains(tabId)
                            val isPrimary = tabId == "local"

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceContainer.copy(alpha = 0.5f))
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Up / Down Reorder buttons
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    // Move Up ▲
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = index > 0) {
                                                val mutable = order.toMutableList()
                                                val temp = mutable[index]
                                                mutable[index] = mutable[index - 1]
                                                mutable[index - 1] = temp
                                                order = mutable
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            text = "▲",
                                            style = TextStyle(
                                                color = if (index > 0) colors.accent else colors.textSecondary.copy(alpha = 0.3f),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    // Move Down ▼
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = index < order.size - 1) {
                                                val mutable = order.toMutableList()
                                                val temp = mutable[index]
                                                mutable[index] = mutable[index + 1]
                                                mutable[index + 1] = temp
                                                order = mutable
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            text = "▼",
                                            style = TextStyle(
                                                color = if (index < order.size - 1) colors.accent else colors.textSecondary.copy(alpha = 0.3f),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }

                                // Icon
                                Image(
                                    painter = painterResource(item.iconRes),
                                    contentDescription = item.title,
                                    colorFilter = ColorFilter.tint(if (isEnabled) colors.accent else colors.textSecondary.copy(alpha = 0.4f)),
                                    modifier = Modifier.size(22.dp)
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                // Title & Description
                                Column(modifier = Modifier.weight(1f)) {
                                    BasicText(
                                        text = item.title,
                                        style = TextStyle(
                                            color = if (isEnabled) colors.text else colors.textSecondary,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    BasicText(
                                        text = item.description,
                                        style = TextStyle(
                                            color = colors.textSecondary.copy(alpha = 0.7f),
                                            fontSize = 11.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Switch
                                MorpheSwitch(
                                    checked = isEnabled,
                                    onCheckedChange = { checked ->
                                        if (isPrimary && !checked) {
                                            // Local media stays on per Rule A
                                            return@MorpheSwitch
                                        }
                                        enabledSet = if (checked) {
                                            enabledSet + tabId
                                        } else {
                                            enabledSet - tabId
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Buttons: Cancel & Done
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDismiss() }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Cancel",
                            style = TextStyle(
                                color = colors.textSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.accent)
                            .clickable {
                                // Guarantee local media remains enabled
                                val finalEnabled = if ("local" !in enabledSet) enabledSet + "local" else enabledSet
                                val updated = appSettings.copy(
                                    bottomNavTabsOrder = order.joinToString(","),
                                    bottomNavTabsEnabled = finalEnabled.joinToString(","),
                                    showRecentTab = "recent" in finalEnabled
                                )
                                onSave(updated)
                                onDismiss()
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Save",
                            maxLines = 1,
                            style = TextStyle(
                                color = onAccentColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}
