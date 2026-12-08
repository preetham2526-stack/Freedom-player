package com.freedom.player.core.ui.settings

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.freedom.player.core.data.NamedStudioPreset
import com.freedom.player.core.data.StudioIconSet
import com.freedom.player.core.data.StudioPresetHelper
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.touchTarget

@Composable
fun SavedLayoutPresetsDialog(
    savedPresets: List<NamedStudioPreset>,
    activePresetName: String? = null,
    onSaveNewPreset: (name: String) -> Unit,
    onApplyPreset: (NamedStudioPreset) -> Unit,
    onDeletePreset: (NamedStudioPreset) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        SavedLayoutPresetsContent(
            savedPresets = savedPresets,
            activePresetName = activePresetName,
            onSaveNewPreset = onSaveNewPreset,
            onApplyPreset = onApplyPreset,
            onDeletePreset = onDeletePreset,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun SavedLayoutPresetsContent(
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

    val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White

        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            // M3E Header with expressive icon badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = com.freedom.player.core.ui.R.drawable.ic_m3_interface_layout),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.accent),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f, fill = true)) {
                    BasicText(
                        text = "Saved Layout Presets",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    BasicText(
                        text = "Mode 5 Studio Configurations",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.text.copy(alpha = 0.06f))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "✕",
                        maxLines = 1,
                        style = TextStyle(
                            color = colors.onSurfaceVariant,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // M3E Save Current Layout Input Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (presetNameInput.isEmpty()) {
                        BasicText(
                            text = "New preset name (e.g. My Setup)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.sp)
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

                val canSave = presetNameInput.isNotBlank()
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (canSave) colors.accent else colors.text.copy(alpha = 0.08f))
                        .clickable(enabled = canSave) {
                            onSaveNewPreset(presetNameInput.trim())
                            presetNameInput = ""
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Save",
                        maxLines = 1,
                        style = TextStyle(
                            color = if (canSave) onAccentColor else colors.onSurfaceVariant,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Presets List (bounded weight keeps header & bottom Close pinned in landscape)
            if (savedPresets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surfaceContainer)
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "No saved presets yet.\nEnter a name above to save your current layout.",
                        style = TextStyle(
                            color = colors.onSurfaceVariant,
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(savedPresets) { index, preset ->
                        val isActive = preset.name.equals(activePresetName, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surfaceContainer)
                                .border(
                                    1.dp,
                                    if (isActive) colors.accent.copy(alpha = 0.55f) else colors.outlineVariant.copy(alpha = 0.5f),
                                    RoundedCornerShape(18.dp)
                                )
                                .clickable { onApplyPreset(preset) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BasicText(
                                        text = preset.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                        style = TextStyle(
                                            color = colors.text,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    if (isActive) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(colors.accent.copy(alpha = 0.16f))
                                                .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(50))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            BasicText(
                                                text = "ACTIVE",
                                                maxLines = 1,
                                                style = TextStyle(
                                                    color = colors.accent,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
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
                                val suiteName = StudioIconSet.displayName(preset.config.iconSet)
                                BasicText(
                                    text = "$zoneCount tokens • $suiteName Icons",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.5.sp)
                                )
                            }

                            // 3-dot overflow menu button
                            Box {
                                Box(
                                    modifier = Modifier
                                        .touchTarget()
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(colors.text.copy(alpha = 0.06f))
                                        .clickable { activeMenuIndex = if (activeMenuIndex == index) null else index },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Options",
                                        colorFilter = ColorFilter.tint(colors.onSurfaceVariant),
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
                                                .width(196.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(colors.surfaceContainerHigh)
                                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                                                .padding(vertical = 4.dp)
                                        ) {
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
                                                    if (exportStr.toByteArray(Charsets.UTF_8).size > 512_000) {
                                                        Toast.makeText(context, "Preset too large for clipboard. Use Share File.", Toast.LENGTH_LONG).show()
                                                    } else {
                                                        runCatching {
                                                            clipboardManager.setText(AnnotatedString(exportStr))
                                                        }.onSuccess {
                                                            Toast.makeText(context, "Layout code for '${preset.name}' copied!", Toast.LENGTH_SHORT).show()
                                                        }.onFailure {
                                                            Toast.makeText(context, "Clipboard failed. Use Share File.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                }
                                            )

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

            Spacer(modifier = Modifier.height(16.dp))

            // Bottom M3E Close Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .height(42.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.text.copy(alpha = 0.08f))
                        .clickable { onDismiss() }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "CLOSE",
                        maxLines = 1,
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
}

@Composable
private fun PresetPopupItem(
    icon: @Composable () -> Unit,
    label: String,
    labelColor: Color,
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
            style = TextStyle(color = labelColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        )
    }
}
