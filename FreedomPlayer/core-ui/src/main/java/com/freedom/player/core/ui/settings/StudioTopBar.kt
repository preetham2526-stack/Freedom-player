package com.freedom.player.core.ui.settings

import androidx.compose.foundation.Image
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.freedom.player.core.data.StudioTemplates
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.components.BackIcon
import com.freedom.player.core.ui.components.MorpheConfirmationDialog
import com.freedom.player.core.ui.components.touchTarget

/**
 * Material 3 Expressive Top Action Bar for Layout Studio.
 * Adapts to the active FreedomTheme and provides a self-explanatory 3-dot menu
 * with icons and concise subtitles so any user can understand every studio tool.
 */
@Composable
internal fun StudioTopBar(
    onClose: () -> Unit,
    onOpenTemplates: () -> Unit,
    activePresetName: String? = null,
    onUpdatePreset: (() -> Unit)? = null,
    onSaveAsPreset: () -> Unit,
    onOpenPillTheming: () -> Unit,
    onOpenMasterIconStyle: () -> Unit = {},
    onOpenAtmosphereContrast: () -> Unit = {},
    onOpenExperienceSettings: () -> Unit = {},
    onResetFullLayout: () -> Unit,
    onSave: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        MorpheConfirmationDialog(
            title = "Reset Entire Layout?",
            message = "This will revert all changes made during this studio session back to the starting state of the currently loaded preset.",
            confirmButtonText = "REVERT SESSION",
            isDestructive = true,
            onConfirm = {
                onResetFullLayout()
                showResetConfirm = false
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .background(StudioDesignTokens.Surface1)
            .border(width = 0.75.dp, color = StudioDesignTokens.Hairline)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .touchTarget()
                    .clickable { onClose() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(StudioDesignTokens.Surface3)
                        .border(1.dp, StudioDesignTokens.Hairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    BackIcon(color = StudioDesignTokens.InkPrimary, thickness = 3.6f, size = 18.dp, onClick = null)
                }
            }

            Column(modifier = Modifier.weight(1f, fill = false)) {
                BasicText(
                    text = "Layout Studio",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = StudioDesignTokens.InkPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (!activePresetName.isNullOrBlank()) {
                    BasicText(
                        text = activePresetName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = StudioDesignTokens.InkMuted,
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Primary M3E Save & Done Pill
            Box(
                modifier = Modifier
                    .touchTarget(minHeight = 48.dp)
                    .clickable { onSave() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .background(StudioDesignTokens.AccentPrimary)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        BasicText(
                            text = "✓",
                            maxLines = 1,
                            style = TextStyle(
                                color = StudioDesignTokens.OnAccentPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        BasicText(
                            text = "Done",
                            maxLines = 1,
                            style = TextStyle(
                                color = StudioDesignTokens.OnAccentPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // 3-Dot Studio Menu
            Box {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .clickable { showMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface3)
                            .border(1.dp, StudioDesignTokens.Hairline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .size(3.5.dp)
                                        .clip(CircleShape)
                                        .background(StudioDesignTokens.InkPrimary)
                                )
                            }
                        }
                    }
                }

                if (showMenu) {
                    Popup(
                        alignment = Alignment.TopEnd,
                        offset = IntOffset(0, 48),
                        onDismissRequest = { showMenu = false },
                        properties = PopupProperties(focusable = true)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(268.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(22.dp))
                                .padding(vertical = 8.dp)
                        ) {
                            StudioMenuItem(
                                label = "Choose Preset / Template",
                                subtitle = "Switch layout or load a saved preset",
                                iconRes = R.drawable.ic_m3_interface_layout,
                                labelColor = StudioDesignTokens.InkPrimary,
                                onClick = {
                                    showMenu = false
                                    onOpenTemplates()
                                }
                            )
                            val isFactory = StudioTemplates.isFactoryPreset(activePresetName)
                            if (!isFactory && activePresetName != null) {
                                StudioMenuItem(
                                    label = "Update '$activePresetName'",
                                    subtitle = "Save current changes to this preset",
                                    iconRes = R.drawable.ic_m3_sync,
                                    labelColor = StudioDesignTokens.AccentPrimary,
                                    isBold = true,
                                    onClick = {
                                        showMenu = false
                                        onUpdatePreset?.invoke()
                                    }
                                )
                            }
                            StudioMenuItem(
                                label = "Save as New Preset",
                                subtitle = "Keep a copy under a custom name",
                                iconRes = R.drawable.ic_m3_folder,
                                labelColor = if (isFactory) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                                isBold = isFactory,
                                onClick = {
                                    showMenu = false
                                    onSaveAsPreset()
                                }
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                                    .height(1.dp)
                                    .background(StudioDesignTokens.Hairline)
                            )

                            StudioMenuItem(
                                label = "Master Pill & Glass",
                                subtitle = "Global button shape, blur & border",
                                iconRes = R.drawable.ic_m3_palette,
                                labelColor = StudioDesignTokens.InkPrimary,
                                onClick = {
                                    showMenu = false
                                    onOpenPillTheming()
                                }
                            )
                            StudioMenuItem(
                                label = "Master Icon Style",
                                subtitle = "Icon pack, size & stroke weight",
                                iconRes = R.drawable.ic_m3_star,
                                labelColor = StudioDesignTokens.InkPrimary,
                                onClick = {
                                    showMenu = false
                                    onOpenMasterIconStyle()
                                }
                            )
                            StudioMenuItem(
                                label = "Atmosphere & Contrast",
                                subtitle = "Backdrop scrims & ambient glow",
                                iconRes = R.drawable.ic_m3_brightness,
                                labelColor = StudioDesignTokens.InkPrimary,
                                onClick = {
                                    showMenu = false
                                    onOpenAtmosphereContrast()
                                }
                            )
                            StudioMenuItem(
                                label = "Playback & Gestures",
                                subtitle = "Timeouts, swipe & seek behavior",
                                iconRes = R.drawable.ic_m3_settings,
                                labelColor = StudioDesignTokens.InkPrimary,
                                onClick = {
                                    showMenu = false
                                    onOpenExperienceSettings()
                                }
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                                    .height(1.dp)
                                    .background(StudioDesignTokens.Hairline)
                            )

                            StudioMenuItem(
                                label = "Reset Entire Layout",
                                subtitle = "Revert edits back to session start",
                                iconRes = R.drawable.ic_m3_history,
                                labelColor = StudioDesignTokens.AccentAmber,
                                onClick = {
                                    showMenu = false
                                    showResetConfirm = true
                                }
                            )
                            StudioMenuItem(
                                label = "Exit Layout Studio",
                                subtitle = "Return to Settings",
                                iconRes = R.drawable.ic_m3_close,
                                labelColor = StudioDesignTokens.AccentPrimary,
                                isBold = true,
                                onClick = {
                                    showMenu = false
                                    onClose()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StudioMenuItem(
    label: String,
    labelColor: Color = StudioDesignTokens.InkPrimary,
    isBold: Boolean = false,
    subtitle: String? = null,
    iconRes: Int? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (iconRes != null) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(labelColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(labelColor),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f, fill = true)) {
            BasicText(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    color = labelColor,
                    fontSize = 13.sp,
                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium
                )
            )
            if (!subtitle.isNullOrBlank()) {
                BasicText(
                    text = subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = StudioDesignTokens.InkMuted,
                        fontSize = 10.5.sp
                    )
                )
            }
        }
    }
}
