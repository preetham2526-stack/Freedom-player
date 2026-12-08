package com.freedom.player.core.ui.settings

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.freedom.player.core.data.NamedStudioPreset
import com.freedom.player.core.data.StudioIconSet
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.data.StudioPresetHelper
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.MorpheSwitch
import com.freedom.player.core.ui.components.touchTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun showTransferSafeToast(context: Context, message: String, duration: Int) {
    val mainLooper = Looper.getMainLooper()
    if (Looper.myLooper() == mainLooper) {
        Toast.makeText(context, message, duration).show()
    } else {
        Handler(mainLooper).post {
            Toast.makeText(context, message, duration).show()
        }
    }
}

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
    val scope = rememberCoroutineScope()

    var selectedPresetIndex by remember { mutableStateOf(-1) }
    var showDropdown by remember { mutableStateOf(false) }
    var saveToPresets by remember { mutableStateOf(true) }
    var stagedPreset by remember { mutableStateOf<NamedStudioPreset?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White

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
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                        val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                            stream.bufferedReader(Charsets.UTF_8).readText()
                        }
                        if (content.isNullOrBlank()) {
                            throw IllegalArgumentException("Selected file is empty or unreadable")
                        }
                        StudioPresetHelper.importFromJson(content)
                            ?: StudioPresetHelper.importFromString(content)
                            ?: throw IllegalArgumentException("Invalid layout file format")
                    }
                }
                parsed.onSuccess { preset ->
                    stagedPreset = preset
                    statusMessage = "Loaded '${preset.name}'. Tap 'Import & Apply' to apply."
                    isError = false
                    showTransferSafeToast(context, "Layout '${preset.name}' ready!", Toast.LENGTH_SHORT)
                }.onFailure { err ->
                    statusMessage = err.message ?: "Failed to read layout file"
                    isError = true
                    showTransferSafeToast(context, "Invalid layout file format!", Toast.LENGTH_LONG)
                }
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
                        painter = painterResource(id = com.freedom.player.core.ui.R.drawable.ic_m3_share),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.accent),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f, fill = true)) {
                    BasicText(
                        text = "Transfer & Share Layout",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    BasicText(
                        text = "Export or import Mode 5 layouts",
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

            // Scrollable middle body keeps Header & Bottom Action Row pinned in landscape
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                if (statusMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isError) FreedomPalette.DangerRed.copy(alpha = 0.16f)
                                else colors.accent.copy(alpha = 0.14f)
                            )
                            .border(
                                1.dp,
                                if (isError) FreedomPalette.DangerRed.copy(alpha = 0.6f)
                                else colors.accent.copy(alpha = 0.4f),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        BasicText(
                            text = statusMessage ?: "",
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                color = if (isError) FreedomPalette.DangerRed else colors.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // ================= EXPORT CARD =================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BasicText(
                        text = "EXPORT LAYOUT",
                        maxLines = 1,
                        style = TextStyle(
                            color = colors.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    )

                    // Dropdown Selector
                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.text.copy(alpha = 0.05f))
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(14.dp))
                                .clickable { showDropdown = true }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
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
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                    style = TextStyle(
                                        color = colors.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                            Image(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Select layout",
                                colorFilter = ColorFilter.tint(colors.onSurfaceVariant),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (showDropdown) {
                            Popup(
                                alignment = Alignment.TopStart,
                                offset = IntOffset(0, 48),
                                onDismissRequest = { showDropdown = false },
                                properties = PopupProperties(focusable = true)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.surfaceContainerHigh)
                                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                                        .padding(vertical = 4.dp)
                                ) {
                                    TransferDropdownRow(
                                        label = "Current Active Layout",
                                        isSelected = selectedPresetIndex == -1,
                                        onClick = {
                                            selectedPresetIndex = -1
                                            showDropdown = false
                                        }
                                    )
                                    savedPresets.forEachIndexed { idx, preset ->
                                        TransferDropdownRow(
                                            label = preset.name,
                                            isSelected = selectedPresetIndex == idx,
                                            onClick = {
                                                selectedPresetIndex = idx
                                                showDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Export Actions (Share File & Copy Code)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .touchTarget(minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.accent.copy(alpha = 0.16f))
                                .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .clickable {
                                    StudioPresetShareHelper.sharePresetFile(context, activeTargetPreset)
                                }
                                .padding(horizontal = 10.dp),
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
                                    modifier = Modifier.size(15.dp)
                                )
                                BasicText(
                                    text = "Share File",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                    style = TextStyle(
                                        color = colors.accent,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .touchTarget(minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.text.copy(alpha = 0.07f))
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(50))
                                .clickable {
                                    val exportStr = StudioPresetHelper.exportToString(activeTargetPreset)
                                    if (exportStr.toByteArray(Charsets.UTF_8).size > 512_000) {
                                        statusMessage = "Layout too large for clipboard. Use Share File."
                                        isError = true
                                    } else {
                                        runCatching {
                                            clipboardManager.setText(AnnotatedString(exportStr))
                                        }.onSuccess {
                                            statusMessage = "Layout code for '${activeTargetPreset.name}' copied"
                                            isError = false
                                            Toast.makeText(context, "Layout code copied!", Toast.LENGTH_SHORT).show()
                                        }.onFailure {
                                            statusMessage = "Clipboard limit exceeded. Use Share File."
                                            isError = true
                                        }
                                    }
                                }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(
                                    painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_content_copy),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(colors.text),
                                    modifier = Modifier.size(15.dp)
                                )
                                BasicText(
                                    text = "Copy Code",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                    style = TextStyle(
                                        color = colors.text,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // ================= IMPORT CARD =================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BasicText(
                        text = "IMPORT LAYOUT",
                        maxLines = 1,
                        style = TextStyle(
                            color = colors.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .touchTarget(minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.text.copy(alpha = 0.07f))
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(50))
                                .clickable {
                                    importFileLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                                }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(
                                    painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_folder),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(colors.accent),
                                    modifier = Modifier.size(15.dp)
                                )
                                BasicText(
                                    text = "Import File",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                    style = TextStyle(
                                        color = colors.text,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .touchTarget(minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.text.copy(alpha = 0.07f))
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(50))
                                .clickable {
                                    val clipText = clipboardManager.getText()?.text
                                    if (!clipText.isNullOrBlank()) {
                                        scope.launch {
                                            val parsed = withContext(Dispatchers.IO) {
                                                runCatching {
                                                    StudioPresetHelper.importFromJson(clipText)
                                                        ?: StudioPresetHelper.importFromString(clipText)
                                                        ?: throw IllegalArgumentException("Invalid layout code format")
                                                }
                                            }
                                            parsed.onSuccess { preset ->
                                                stagedPreset = preset
                                                statusMessage = "Loaded '${preset.name}'. Tap 'Import & Apply' to apply."
                                                isError = false
                                            }.onFailure { err ->
                                                statusMessage = err.message ?: "Invalid layout code"
                                                isError = true
                                            }
                                        }
                                    } else {
                                        statusMessage = "Clipboard is empty"
                                        isError = true
                                    }
                                }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(
                                    painter = painterResource(com.freedom.player.core.ui.R.drawable.ic_m3_content_copy),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(colors.text),
                                    modifier = Modifier.size(15.dp)
                                )
                                BasicText(
                                    text = "Paste Code",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                    style = TextStyle(
                                        color = colors.text,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }

                    // Staged Preset Summary Pill (avoids dumping giant layout JSON into BasicTextField)
                    val readyPreset = stagedPreset
                    if (readyPreset != null) {
                        val tokenCount = readyPreset.config.sections.sumOf { it.tokens.size }
                        val iconSuite = StudioIconSet.displayName(readyPreset.config.iconSet)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.accent.copy(alpha = 0.12f))
                                .border(1.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                BasicText(
                                    text = readyPreset.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        color = colors.accent,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                BasicText(
                                    text = "$tokenCount tokens • $iconSuite Icons",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        color = colors.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.text.copy(alpha = 0.08f))
                                    .clickable {
                                        stagedPreset = null
                                        statusMessage = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                BasicText(
                                    text = "Clear",
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = colors.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }

                    // M3E Switch: Save to my presets list
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { saveToPresets = !saveToPresets }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BasicText(
                            text = "Save to my presets list",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                            style = TextStyle(
                                color = colors.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        MorpheSwitch(
                            checked = saveToPresets,
                            onCheckedChange = { saveToPresets = it }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bottom M3E Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(42.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onDismiss() }
                        .padding(horizontal = 16.dp)
                ) {
                    BasicText(
                        text = "CANCEL",
                        maxLines = 1,
                        style = TextStyle(
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                val canImport = stagedPreset != null
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(42.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .alpha(if (canImport) 1f else 0.45f)
                        .clickable {
                            val preset = stagedPreset
                            if (preset == null) {
                                statusMessage = "Import a file or paste layout code first"
                                isError = true
                                return@clickable
                            }
                            onImportConfig(preset.config)
                            if (saveToPresets) {
                                onSaveNewPreset?.invoke(preset.name, preset.config)
                            }
                            Toast.makeText(context, "Layout imported successfully!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                        .padding(horizontal = 20.dp)
                ) {
                    BasicText(
                        text = "IMPORT & APPLY",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = onAccentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun TransferDropdownRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isSelected) {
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
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
            style = TextStyle(
                color = if (isSelected) colors.accent else colors.text,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
        )
    }
}
