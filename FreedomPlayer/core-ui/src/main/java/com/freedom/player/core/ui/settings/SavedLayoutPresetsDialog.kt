package com.freedom.player.core.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.IntOffset


import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.components.*
import java.io.File

@Composable
fun SavedLayoutPresetsDialog(
    savedPresets: List<NamedStudioPreset>,
    activePresetName: String? = null,
    onSaveNewPreset: (name: String) -> Unit,
    onApplyPreset: (NamedStudioPreset) -> Unit,
    onDeletePreset: (NamedStudioPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val clipboardManager = LocalClipboardManager.current
    var presetNameInput by remember { mutableStateOf("") }
    var activeMenuIndex by remember { mutableStateOf<Int?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(24.dp)
        ) {
            BasicText(
                text = "Saved Layout Presets",
                style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(4.dp))
            BasicText(
                text = "Save, switch, and manage custom Mode 5 layout configurations.",
                style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.5.sp, lineHeight = 16.sp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Save Current Layout Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (presetNameInput.isEmpty()) {
                        BasicText(
                            text = "New preset name (e.g. My Setup)",
                            style = TextStyle(color = colors.textSecondary, fontSize = 13.sp)
                        )
                    }
                    BasicTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        textStyle = TextStyle(color = colors.text, fontSize = 13.sp),
                        cursorBrush = SolidColor(colors.accent),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (presetNameInput.isNotBlank()) colors.accent else Color.White.copy(alpha = 0.1f))
                        .clickable(enabled = presetNameInput.isNotBlank()) {
                            onSaveNewPreset(presetNameInput.trim())
                            presetNameInput = ""
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Save",
                        style = TextStyle(
                            color = if (presetNameInput.isNotBlank()) Color.Black else Color.Gray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Presets List
            if (savedPresets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "No saved presets yet.\nEnter a name above to save your current layout.",
                        style = TextStyle(color = colors.textSecondary, fontSize = 12.5.sp, textAlign = TextAlign.Center)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(savedPresets) { index, preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                .clickable { onApplyPreset(preset) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BasicText(
                                        text = preset.name,
                                        style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    )
                                    if (preset.name.equals(activePresetName, ignoreCase = true)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(colors.accent.copy(alpha = 0.18f))
                                                .border(1.dp, colors.accent.copy(alpha = 0.60f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            BasicText("ACTIVE", style = TextStyle(color = colors.accent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                val zoneCount = if (preset.config.sections.isNotEmpty()) {
                                    preset.config.sections.sumOf { it.tokens.size }
                                } else {
                                    listOf(
                                        preset.config.topHeader.size,
                                        preset.config.toolShelf.size,
                                        preset.config.centerStage.size,
                                        preset.config.aboveProgress.size,
                                        preset.config.progressBar.size,
                                        preset.config.bottomTransport.size,
                                        preset.config.leftThumb.size,
                                        preset.config.rightThumb.size
                                    ).sum()
                                }
                                val suiteName = com.freedom.player.core.data.StudioIconSet.displayName(preset.config.iconSet)
                                BasicText(
                                    text = "$zoneCount tokens • $suiteName Icons",
                                    style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp)
                                )
                            }

                            // 3-dotted overflow menu button
                            Box {
                                Box(
                                    modifier = Modifier
                                        .touchTarget()
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .clickable { activeMenuIndex = if (activeMenuIndex == index) null else index },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Options",
                                        colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.8f)),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                if (activeMenuIndex == index) {
                                    Popup(
                                        alignment = Alignment.TopEnd,
                                        offset = IntOffset(0, 36),
                                        onDismissRequest = { activeMenuIndex = null },
                                        properties = PopupProperties(focusable = true)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .width(190.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.surfaceContainerHigh)
                                                .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                                .padding(vertical = 4.dp)
                                        ) {
                                            // Apply Layout
                                            PresetPopupItem(
                                                icon = {
                                                    Image(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = null,
                                                        colorFilter = ColorFilter.tint(colors.accent),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                label = "Apply Layout",
                                                labelColor = colors.text,
                                                onClick = {
                                                    activeMenuIndex = null
                                                    onApplyPreset(preset)
                                                }
                                            )

                                            // Share File (.json)
                                            PresetPopupItem(
                                                icon = {
                                                    Image(
                                                        painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_share),
                                                        contentDescription = null,
                                                        colorFilter = ColorFilter.tint(colors.accent),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                label = "Share File (.json)",
                                                labelColor = colors.text,
                                                onClick = {
                                                    activeMenuIndex = null
                                                    StudioPresetShareHelper.sharePresetFile(context, preset)
                                                }
                                            )

                                            // Copy Code
                                            PresetPopupItem(
                                                icon = {
                                                    Image(
                                                        painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_content_copy),
                                                        contentDescription = null,
                                                        colorFilter = ColorFilter.tint(colors.accent),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                label = "Copy Code",
                                                labelColor = colors.text,
                                                onClick = {
                                                    activeMenuIndex = null
                                                    val exportStr = StudioPresetHelper.exportToString(preset)
                                                    clipboardManager.setText(AnnotatedString(exportStr))
                                                    Toast.makeText(context, "Layout code for '${preset.name}' copied!", Toast.LENGTH_SHORT).show()
                                                }
                                            )

                                            // Delete Preset
                                            PresetPopupItem(
                                                icon = {
                                                    Image(
                                                        painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_delete),
                                                        contentDescription = null,
                                                        colorFilter = ColorFilter.tint(FreedomPalette.DangerRed),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                label = "Delete Preset",
                                                labelColor = FreedomPalette.DangerRed,
                                                onClick = {
                                                    activeMenuIndex = null
                                                    onDeletePreset(preset)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Close Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "Close",
                    style = TextStyle(color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                )
            }
        }
    }
}

@Composable
private fun PresetPopupItem(
    icon: @Composable () -> Unit,
    label: String,
    labelColor: Color = Color.White,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        icon()
        BasicText(
            text = label,
            style = TextStyle(color = labelColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        )
    }
}

