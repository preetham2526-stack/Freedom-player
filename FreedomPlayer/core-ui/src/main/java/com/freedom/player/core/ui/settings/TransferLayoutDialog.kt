package com.freedom.player.core.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.style.TextOverflow


import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun TransferLayoutDialog(
    currentConfig: StudioLayoutConfig,
    savedPresets: List<NamedStudioPreset>,
    onImportConfig: (StudioLayoutConfig) -> Unit,
    onSaveNewPreset: ((String, StudioLayoutConfig) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val clipboardManager = LocalClipboardManager.current
    var inputCode by remember { mutableStateOf("") }
    var selectedPresetIndex by remember { mutableStateOf(-1) }
    var showDropdown by remember { mutableStateOf(false) }
    var saveToPresets by remember { mutableStateOf(true) }

    val activeTargetPreset = remember(selectedPresetIndex, currentConfig, savedPresets) {
        if (selectedPresetIndex >= 0 && selectedPresetIndex < savedPresets.size) {
            savedPresets[selectedPresetIndex]
        } else {
            NamedStudioPreset(name = "Current Active Layout", config = currentConfig)
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }
                if (!content.isNullOrBlank()) {
                    val preset = StudioPresetHelper.importFromJson(content)
                        ?: StudioPresetHelper.importFromString(content)
                    if (preset != null) {
                        onImportConfig(preset.config)
                        if (saveToPresets) {
                            onSaveNewPreset?.invoke(preset.name, preset.config)
                        }
                        Toast.makeText(context, "Layout '${preset.name}' imported successfully!", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    } else {
                        Toast.makeText(context, "Invalid layout file format! Please verify.", Toast.LENGTH_LONG).show()
                    }
                }
            }.onFailure {
                Toast.makeText(context, "Failed to read layout file: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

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
                text = "Transfer & Share Layout",
                style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(4.dp))
            BasicText(
                text = "Export your layout configurations as JSON files or codes to share with friends, or import a layout.",
                style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.5.sp, lineHeight = 16.sp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // ================= EXPORT SECTION =================
            BasicText(
                text = "EXPORT LAYOUT",
                style = TextStyle(color = colors.accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Dropdown Selector for Layout to Export
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                        .clickable { showDropdown = true }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_interface_layout),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.accent),
                            modifier = Modifier.size(16.dp)
                        )
                        BasicText(
                            text = activeTargetPreset.name,
                            style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Image(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Select layout",
                        colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.7f)),
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (showDropdown) {
                    Popup(
                        alignment = Alignment.TopStart,
                        offset = IntOffset(0, 44),
                        onDismissRequest = { showDropdown = false },
                        properties = PopupProperties(focusable = true)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceContainerHigh)
                                .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(vertical = 4.dp)
                        ) {
                            // Current Active Layout Option
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedPresetIndex = -1
                                        showDropdown = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (selectedPresetIndex == -1) {
                                    Image(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(colors.accent),
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(16.dp))
                                }
                                BasicText(
                                    text = "Current Active Layout",
                                    style = TextStyle(
                                        color = if (selectedPresetIndex == -1) colors.accent else colors.text,
                                        fontSize = 13.sp,
                                        fontWeight = if (selectedPresetIndex == -1) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                            }

                            // Saved presets options
                            savedPresets.forEachIndexed { idx, preset ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedPresetIndex = idx
                                            showDropdown = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (selectedPresetIndex == idx) {
                                        Image(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            colorFilter = ColorFilter.tint(colors.accent),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.size(16.dp))
                                    }
                                    BasicText(
                                        text = preset.name,
                                        style = TextStyle(
                                            color = if (selectedPresetIndex == idx) colors.accent else colors.text,
                                            fontSize = 13.sp,
                                            fontWeight = if (selectedPresetIndex == idx) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Export Actions (Share File & Copy Code)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Share File (.json) Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .clickable {
                            StudioPresetShareHelper.sharePresetFile(context, activeTargetPreset)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_share),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.accent),
                            modifier = Modifier.size(16.dp)
                        )
                        BasicText(
                            text = "Share File (.json)",
                            style = TextStyle(color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                // Copy Code Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .clickable {
                            val exportStr = StudioPresetHelper.exportToString(activeTargetPreset)
                            clipboardManager.setText(AnnotatedString(exportStr))
                            Toast.makeText(context, "Layout code for '${activeTargetPreset.name}' copied!", Toast.LENGTH_SHORT).show()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_content_copy),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.accent),
                            modifier = Modifier.size(16.dp)
                        )
                        BasicText(
                            text = "Copy Code",
                            style = TextStyle(color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // ================= IMPORT SECTION =================
            BasicText(
                text = "IMPORT LAYOUT",
                style = TextStyle(color = colors.accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Import Quick Actions (Import File & Paste Clipboard)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Import from File button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .clickable {
                            importFileLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_settings),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.accent),
                            modifier = Modifier.size(16.dp)
                        )
                        BasicText(
                            text = "Import File",
                            style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                // Paste from clipboard button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .clickable {
                            val clipText = clipboardManager.getText()?.text
                            if (!clipText.isNullOrBlank()) {
                                inputCode = clipText.trim()
                            } else {
                                Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_content_copy),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.8f)),
                            modifier = Modifier.size(16.dp)
                        )
                        BasicText(
                            text = "Paste Code",
                            style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Code input area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                if (inputCode.isEmpty()) {
                    BasicText(
                        text = "Or paste layout code / JSON here...",
                        style = TextStyle(color = Color.Gray, fontSize = 12.sp)
                    )
                }
                BasicTextField(
                    value = inputCode,
                    onValueChange = { inputCode = it },
                    textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Option C Checkbox: Save to my presets list
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { saveToPresets = !saveToPresets }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (saveToPresets) colors.accent else Color.White.copy(alpha = 0.1f))
                        .border(1.dp, if (saveToPresets) colors.accent else Color.White.copy(alpha = 0.3f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (saveToPresets) {
                        Image(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color.Black),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                BasicText(
                    text = "Save to my presets list",
                    style = TextStyle(color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons (Cancel / Import & Apply)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Cancel Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Cancel",
                        style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    )
                }

                // Import & Apply Button
                val canImport = inputCode.isNotBlank()
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (canImport) colors.accent else Color.White.copy(alpha = 0.1f))
                        .clickable(enabled = canImport) {
                            val preset = StudioPresetHelper.importFromString(inputCode)
                            if (preset != null) {
                                onImportConfig(preset.config)
                                if (saveToPresets) {
                                    onSaveNewPreset?.invoke(preset.name, preset.config)
                                }
                                Toast.makeText(context, "Layout imported successfully!", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            } else {
                                Toast.makeText(context, "Invalid layout code! Please verify format.", Toast.LENGTH_LONG).show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Import & Apply",
                        style = TextStyle(
                            color = if (canImport) Color.Black else Color.Gray,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

