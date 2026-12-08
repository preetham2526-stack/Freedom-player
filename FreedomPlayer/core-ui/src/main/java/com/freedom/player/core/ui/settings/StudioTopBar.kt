package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.Modifier
import com.freedom.player.core.ui.components.touchTarget
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.IntOffset
import com.freedom.player.core.ui.components.BackIcon
import com.freedom.player.core.ui.components.MorpheConfirmationDialog
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.LocalFreedomColors


/**
 * Top action bar with back navigation and clean 3-dot overflow menu (Option A).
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
            .height(56.dp)
            .background(StudioDesignTokens.Surface1)
            .border(width = 0.75.dp, color = StudioDesignTokens.Hairline, shape = androidx.compose.ui.graphics.RectangleShape)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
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
                        .background(StudioDesignTokens.Surface2)
                        .border(1.dp, StudioDesignTokens.Hairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    BackIcon(color = StudioDesignTokens.InkPrimary, thickness = 3.6f, size = 18.dp, onClick = null)
                }
            }

            BasicText(
                "Layout Studio",
                style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Clean unconstrained Save button
            Box(
                modifier = Modifier
                    .touchTarget(minHeight = 48.dp)
                    .clickable { onSave() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(StudioDesignTokens.AccentPrimary)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        BasicText(
                            "✓",
                            style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        )
                        BasicText(
                            "Done",
                            style = TextStyle(color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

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
                            .background(StudioDesignTokens.Surface2)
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
                                .width(230.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(16.dp))
                                .padding(vertical = 6.dp)
                        ) {
                            StudioMenuItem(
                                label = "Choose Preset / Template...",
                                labelColor = StudioDesignTokens.InkPrimary,
                                onClick = {
                                    showMenu = false
                                    onOpenTemplates()
                                }
                            )
                            val isFactory = com.freedom.player.core.data.StudioTemplates.isFactoryPreset(activePresetName)
                            if (!isFactory && activePresetName != null) {
                                StudioMenuItem(
                                    label = "Update '$activePresetName'",
                                    labelColor = StudioDesignTokens.AccentPrimary,
                                    isBold = true,
                                    onClick = {
                                        showMenu = false
                                        onUpdatePreset?.invoke()
                                    }
                                )
                            }
                            StudioMenuItem(
                                label = "Save as New Preset...",
                                labelColor = if (isFactory) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkPrimary,
                                isBold = isFactory,
                                onClick = {
                                    showMenu = false
                                    onSaveAsPreset()
                                }
                            )
                            StudioMenuItem(
                                label = "Master Pill Theming & Optics...",
                                labelColor = StudioDesignTokens.InkPrimary,
                                onClick = {
                                    showMenu = false
                                    onOpenPillTheming()
                                }
                            )
                            StudioMenuItem(
                                label = "Master Icon Style...",
                                labelColor = StudioDesignTokens.InkPrimary,
                                onClick = {
                                    showMenu = false
                                    onOpenMasterIconStyle()
                                }
                            )
                            StudioMenuItem(
                                label = "Atmosphere & Contrast...",
                                labelColor = StudioDesignTokens.InkPrimary,
                                onClick = {
                                    showMenu = false
                                    onOpenAtmosphereContrast()
                                }
                            )
                            StudioMenuItem(
                                label = "Playback & Gesture Settings...",
                                labelColor = StudioDesignTokens.InkPrimary,
                                onClick = {
                                    showMenu = false
                                    onOpenExperienceSettings()
                                }
                            )

                            StudioMenuItem(
                                label = "Reset Entire Layout",
                                labelColor = StudioDesignTokens.AccentAmber,
                                onClick = {
                                    showMenu = false
                                    showResetConfirm = true
                                }
                            )
                            StudioMenuItem(
                                label = "Exit Layout Studio",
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
    labelColor: Color = Color.White,
    isBold: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicText(
            label,
            style = TextStyle(
                color = labelColor,
                fontSize = 13.5.sp,
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
            )
        )
    }
}

