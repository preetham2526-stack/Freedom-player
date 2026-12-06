package com.freedom.player.core.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.MorphePreferenceRow
import com.freedom.player.core.ui.components.MorpheSwitch
import com.freedom.player.core.ui.components.M3SettingsGroupCard
import com.freedom.player.core.ui.components.M3CardDivider
import com.freedom.player.core.ui.R

enum class NotificationSlotAction(
    val id: String,
    val title: String,
    val iconRes: Int?
) {
    REPEAT("REPEAT", "Repeat Mode", R.drawable.ic_loop_all),
    PREV_VIDEO("PREV_VIDEO", "Previous Video", R.drawable.ic_skip_prev),
    PLAY_PAUSE("PLAY_PAUSE", "Play / Pause", R.drawable.ic_play),
    NEXT_VIDEO("NEXT_VIDEO", "Next Video", R.drawable.ic_skip_next),
    SEEK_BACK_10("SEEK_BACK_10", "Seek -10s", R.drawable.ic_m3_seek_back_10),
    SEEK_FWD_10("SEEK_FWD_10", "Seek +10s", R.drawable.ic_m3_seek_fwd_10),
    SEEK_BACK_5("SEEK_BACK_5", "Seek -5s", android.R.drawable.ic_media_rew),
    SEEK_FWD_5("SEEK_FWD_5", "Seek +5s", android.R.drawable.ic_media_ff),
    CLOSE("CLOSE", "Close Player", R.drawable.ic_m3_close),
    NONE("NONE", "Disabled", null);

    companion object {
        fun fromId(id: String): NotificationSlotAction {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: NONE
        }
    }
}

val DEFAULT_NOTIFICATION_SLOTS = listOf("REPEAT", "PREV_VIDEO", "PLAY_PAUSE", "NEXT_VIDEO", "CLOSE")

@Composable
fun SettingsNotificationSection(
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current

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

    val currentSlots = remember(appSettings.notificationCustomSlots) {
        val raw = appSettings.notificationCustomSlots
        if (raw.size == 5) raw else DEFAULT_NOTIFICATION_SLOTS
    }

    var selectedSlotIndexForDialog by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {

        // =========================================================================
        // 1. LIVE VISUAL PREVIEW CARD
        // =========================================================================
        NotificationLivePreviewCard(
            appSettings = appSettings,
            slots = currentSlots,
            onSlotClick = { index -> selectedSlotIndexForDialog = index }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // =========================================================================
        // 2. PLAYBACK AUTOMATION & PERMISSIONS
        // =========================================================================
        M3SettingsGroupCard(title = "Automation & Permissions") {
            MorphePreferenceRow(
                title = "Background Play by Default",
                settingId = "background_play_default",
                                            description = if (appSettings.backgroundPlayDefault)
                    "Always continue audio with media notification when app minimizes"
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

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                M3CardDivider()

                MorphePreferenceRow(
                    title = "System Notification Permission",
                    description = if (hasNotificationPermission)
                        "Active: Android system media controls can display in notification shade & lockscreen"
                    else
                        "Required: Android 13+ requires notification permission to show background media controls",
                    trailingContent = {
                        if (hasNotificationPermission) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.15f))
                                    .border(1.dp, Color(0xFF10B981).copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                BasicText(
                                    text = "Granted ✓",
                                    style = TextStyle(
                                        color = Color(0xFF10B981),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.accent)
                                    .clickable { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                BasicText(
                                    text = "Grant Permission",
                                    style = TextStyle(
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // =========================================================================
        // 3. DISPLAY & ARTWORK
        // =========================================================================
        M3SettingsGroupCard(title = "Display & Content") {
            MorphePreferenceRow(
                title = "Video Thumbnail Artwork",
                settingId = "notification_show_thumbnail",
                                            description = if (appSettings.notificationShowThumbnail)
                    "Show 1:1 squircle video frame cover art in notification"
                else
                    "Show monochrome app icon instead of video thumbnail",
                trailingContent = {
                    MorpheSwitch(
                        checked = appSettings.notificationShowThumbnail,
                        onCheckedChange = { onUpdateSettings(appSettings.copy(notificationShowThumbnail = it)) }
                    )
                }
            )

            M3CardDivider()

            MorphePreferenceRow(
                title = "Clean Video Title",
                settingId = "notification_clean_title",
                                            description = if (appSettings.notificationCleanTitle)
                    "Strip file extensions (.mp4, .mkv) for clean readable titles"
                else
                    "Show complete raw filename with file extension",
                trailingContent = {
                    MorpheSwitch(
                        checked = appSettings.notificationCleanTitle,
                        onCheckedChange = { onUpdateSettings(appSettings.copy(notificationCleanTitle = it)) }
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // =========================================================================
        // 4. BUTTON SLOTS SUITE (FULL CUSTOMIZATION)
        // =========================================================================
        M3SettingsGroupCard(title = "Notification Buttons Suite (5 Slots)") {
            val slotLabels = listOf(
                "Slot 1 (Far Left)",
                "Slot 2 (Inner Left)",
                "Slot 3 (Center)",
                "Slot 4 (Inner Right)",
                "Slot 5 (Far Right)"
            )

            currentSlots.forEachIndexed { index, slotActionId ->
                val action = NotificationSlotAction.fromId(slotActionId)
                if (index > 0) M3CardDivider()

                MorphePreferenceRow(
                    title = slotLabels.getOrElse(index) { "Slot ${index + 1}" },
                    settingId = if (index == 0) "notification_custom_slots" else "notification_slot_${index + 1}",
                    description = "Assigned action: ${action.title}",
                    trailingValue = action.title,
                    iconRes = action.iconRes,
                    showChevron = true,
                    onClick = { selectedSlotIndexForDialog = index }
                )
            }

            M3CardDivider()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onUpdateSettings(appSettings.copy(notificationCustomSlots = DEFAULT_NOTIFICATION_SLOTS))
                    }
                    .padding(vertical = 14.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "Reset Buttons to Defaults",
                    style = TextStyle(
                        color = colors.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
    }

    // =========================================================================
    // SLOT ACTION PICKER DIALOG
    // =========================================================================
    if (selectedSlotIndexForDialog != null) {
        val slotIndex = selectedSlotIndexForDialog!!
        val currentActionId = currentSlots.getOrElse(slotIndex) { "NONE" }

        Dialog(onDismissRequest = { selectedSlotIndexForDialog = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF1C1C1E))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BasicText(
                        text = "Customize Slot ${slotIndex + 1}",
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    BasicText(
                        text = "Select the action button to display in this slot",
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    NotificationSlotAction.entries.forEach { action ->
                        val isSelected = action.id.equals(currentActionId, ignoreCase = true)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) colors.accent.copy(alpha = 0.15f) else Color.Transparent)
                                .clickable {
                                    val mutableList = currentSlots.toMutableList()
                                    if (slotIndex in mutableList.indices) {
                                        mutableList[slotIndex] = action.id
                                        onUpdateSettings(appSettings.copy(notificationCustomSlots = mutableList))
                                    }
                                    selectedSlotIndexForDialog = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (action.iconRes != null) {
                                androidx.compose.foundation.Image(
                                    painter = painterResource(id = action.iconRes),
                                    contentDescription = action.title,
                                    modifier = Modifier.size(20.dp),
                                    colorFilter = ColorFilter.tint(if (isSelected) colors.accent else Color.White.copy(alpha = 0.8f))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            } else {
                                Box(modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                            }

                            BasicText(
                                text = action.title,
                                modifier = Modifier.weight(1f),
                                style = TextStyle(
                                    color = if (isSelected) colors.accent else Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            )

                            if (isSelected) {
                                BasicText(
                                    text = "✓",
                                    style = TextStyle(
                                        color = colors.accent,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { selectedSlotIndexForDialog = null }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Cancel",
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Visual interactive preview card simulating the Android SystemUI Media Notification.
 */
@Composable
private fun NotificationLivePreviewCard(
    appSettings: AppSettings,
    slots: List<String>,
    onSlotClick: (Int) -> Unit
) {
    val colors = LocalFreedomColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF141416))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        // Top row: App branding & device label
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(colors.accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(id = R.drawable.ic_launcher_bow_monochrome),
                    contentDescription = null,
                    modifier = Modifier.size(11.dp),
                    colorFilter = ColorFilter.tint(colors.accent)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            BasicText(
                text = "Media Player Preview",
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            )

            Spacer(modifier = Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                BasicText(
                    text = "Live",
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Center card: Artwork & Titles
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Squircle Artwork simulation
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (appSettings.notificationShowThumbnail) colors.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.1f))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Image(
                    painter = painterResource(
                        id = if (appSettings.notificationShowThumbnail) R.drawable.ic_m3_movie else R.drawable.ic_launcher_bow_monochrome
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    colorFilter = ColorFilter.tint(Color.White)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = if (appSettings.notificationCleanTitle) "Sample Video Title" else "Sample Video Title.mp4",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(modifier = Modifier.height(2.dp))

                BasicText(
                    text = "Freedom Player",
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 5-Slot Action Buttons Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            slots.forEachIndexed { index, slotId ->
                val action = NotificationSlotAction.fromId(slotId)
                val isCenter = index == 2

                Box(
                    modifier = Modifier
                        .size(if (isCenter) 44.dp else 38.dp)
                        .clip(CircleShape)
                        .background(if (isCenter) colors.accent else Color.White.copy(alpha = 0.08f))
                        .clickable { onSlotClick(index) },
                    contentAlignment = Alignment.Center
                ) {
                    if (action.iconRes != null) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(id = action.iconRes),
                            contentDescription = action.title,
                            modifier = Modifier.size(if (isCenter) 22.dp else 18.dp),
                            colorFilter = ColorFilter.tint(Color.White)
                        )
                    } else {
                        BasicText(
                            text = "–",
                            style = TextStyle(color = Color.White.copy(alpha = 0.3f), fontSize = 16.sp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Progress bar simulation
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.15f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.35f)
                        .fillMaxHeight()
                        .background(colors.accent)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BasicText("07:22", style = TextStyle(color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp))
                BasicText("21:02", style = TextStyle(color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp))
            }
        }
    }
}
