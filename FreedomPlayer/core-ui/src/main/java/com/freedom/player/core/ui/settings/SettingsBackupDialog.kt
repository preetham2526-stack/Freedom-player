package com.freedom.player.core.ui.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.LibraryPreferencesPayload
import com.freedom.player.core.data.SettingsBackupManager
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.components.touchTarget

/**
 * Authentic Morphe-style Settings Backup & Export/Import Dialog.
 * Direct benchmark from YouTube Morphe's AbstractPreferenceFragment.java (lines 570-720).
 */
@Composable
fun MorpheSettingsBackupDialog(
    currentSettings: AppSettings,
    store: com.freedom.player.core.data.MediaLibraryStore? = null,
    onApplySettings: (AppSettings) -> Unit,
    onRefreshLibraryDefaults: ((LibraryPreferencesPayload) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val colors = LocalFreedomColors.current
    val scope = rememberCoroutineScope()

    var includeBookmarks by remember { mutableStateOf(false) }
    var includeWatchStates by remember { mutableStateOf(false) }

    var jsonText by remember {
        val initialPresets = store?.getSavedStudioPresets() ?: currentSettings.savedStudioPresets
        val initialSettings = if (initialPresets.isNotEmpty()) currentSettings.copy(savedStudioPresets = initialPresets) else currentSettings
        mutableStateOf(SettingsBackupManager.exportToJson(initialSettings))
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    // Dynamically regenerate exported JSON when settings or optional user data toggles change
    LaunchedEffect(includeBookmarks, includeWatchStates, currentSettings) {
        val presets = store?.getSavedStudioPresets() ?: currentSettings.savedStudioPresets
        val settingsToExport = if (presets.isNotEmpty()) currentSettings.copy(savedStudioPresets = presets) else currentSettings
        val libraryPrefs = store?.exportLibraryPreferences()
        val bookmarks = if (includeBookmarks) store?.getAllBookmarks() else null
        val watchStates = if (includeWatchStates) store?.getAllWatchStates() else null
        val playlists = store?.getUserPlaylists()?.takeIf { it.isNotEmpty() }
        val playerBrightness = store?.getPlayerBrightness()
        jsonText = SettingsBackupManager.exportToJson(
            settings = settingsToExport,
            libraryPreferences = libraryPrefs,
            bookmarks = bookmarks,
            watchStates = watchStates,
            playlists = playlists,
            playerBrightness = playerBrightness
        )
    }

    // SAF Create Document launcher for Exporting to file
    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val success = SettingsBackupManager.writeToUri(context, uri, jsonText)
            if (success) {
                statusMessage = "Settings exported successfully to file"
                isError = false
                Toast.makeText(context, "Settings exported successfully!", Toast.LENGTH_SHORT).show()
            } else {
                statusMessage = "Failed to export settings to file"
                isError = true
                Toast.makeText(context, "Failed to write file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // SAF Open Document launcher for Importing from file
    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val importedText = SettingsBackupManager.readFromUri(context, uri)
            if (!importedText.isNullOrBlank()) {
                val parsedResult = SettingsBackupManager.importFromJson(importedText)
                if (parsedResult.isSuccess) {
                    jsonText = importedText
                    statusMessage = "Settings loaded from file! Tap 'Apply & Restore' to save."
                    isError = false
                    Toast.makeText(context, "File loaded. Tap Apply & Restore to save.", Toast.LENGTH_SHORT).show()
                } else {
                    statusMessage = "Invalid backup file: " + (parsedResult.exceptionOrNull()?.message ?: "parse error")
                    isError = true
                    Toast.makeText(context, "Invalid settings file format", Toast.LENGTH_LONG).show()
                }
            } else {
                statusMessage = "Selected file is empty or unreadable"
                isError = true
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "Backup & Export/Import",
                    style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    BasicText(
                        text = "✕",
                        style = TextStyle(color = Color.Gray, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            BasicText(
                text = "Export your settings and layout configurations as JSON to transfer to another device, or restore a previous backup.",
                style = TextStyle(color = Color.Gray, fontSize = 12.sp, lineHeight = 16.sp)
            )

            // Status notification badge
            if (statusMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isError) FreedomPalette.DangerRed.copy(alpha = 0.2f) else colors.accent.copy(alpha = 0.15f))
                        .border(
                            1.dp,
                            if (isError) FreedomPalette.DangerRed else colors.accent.copy(alpha = 0.4f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    BasicText(
                        text = statusMessage ?: "",
                        style = TextStyle(
                            color = if (isError) FreedomPalette.DangerRed.copy(alpha = 0.85f) else colors.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // File Transport Action Buttons (Morphe style)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Export to File Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .clickable {
                            exportFileLauncher.launch(SettingsBackupManager.generateFileName())
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "💾 Export File",
                        style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    )
                }

                // Import from File Button
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .clickable {
                            importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "📂 Import File",
                        style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Clipboard Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Copy to Clipboard
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .clickable {
                            clipboardManager.setText(AnnotatedString(jsonText))
                            statusMessage = "JSON copied to clipboard!"
                            isError = false
                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "📋 Copy JSON",
                        style = TextStyle(color = Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    )
                }

                // Paste from Clipboard
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .clickable {
                            val clip = clipboardManager.getText()?.text
                            if (!clip.isNullOrBlank()) {
                                jsonText = clip
                                statusMessage = "Pasted from clipboard. Tap 'Apply & Restore' to save."
                                isError = false
                            } else {
                                statusMessage = "Clipboard is empty"
                                isError = true
                            }
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "📥 Paste JSON",
                        style = TextStyle(color = Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // User Data Inclusion Checkboxes (Schema v2)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Bookmarks Checkbox
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { includeBookmarks = !includeBookmarks }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (includeBookmarks) colors.accent else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, if (includeBookmarks) colors.accent else Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (includeBookmarks) {
                            BasicText("✓", style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    BasicText("Include Bookmarks", style = TextStyle(color = Color.LightGray, fontSize = 12.sp))
                }

                // Watch States Checkbox
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { includeWatchStates = !includeWatchStates }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (includeWatchStates) colors.accent else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, if (includeWatchStates) colors.accent else Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (includeWatchStates) {
                            BasicText("✓", style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    BasicText("Include Watch History", style = TextStyle(color = Color.LightGray, fontSize = 12.sp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Raw JSON Editor Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.4f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                BasicTextField(
                    value = jsonText,
                    onValueChange = {
                        jsonText = it
                        statusMessage = null
                    },
                    textStyle = TextStyle(
                        color = colors.text,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 15.sp
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Buttons: Close and Apply & Restore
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
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 14.dp)
                ) {
                    BasicText(
                        text = "CANCEL",
                        style = TextStyle(color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(42.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accent)
                        .clickable {
                            val result = SettingsBackupManager.importFromJson(jsonText)
                            if (result.isSuccess) {
                                val importResult = result.getOrThrow()

                                // Merge layout presets: update matching-name presets from backup and append new ones
                                val existingPresets = store?.getSavedStudioPresets() ?: emptyList()
                                val backupPresets = importResult.settings.savedStudioPresets
                                val mergedPresets = if (backupPresets.isNotEmpty()) {
                                    val backupByName = backupPresets.associateBy { it.name }
                                    val existingNames = existingPresets.map { it.name }.toSet()
                                    existingPresets.map { backupByName[it.name] ?: it } + backupPresets.filter { it.name !in existingNames }
                                } else {
                                    existingPresets
                                }
                                if (mergedPresets.isNotEmpty()) {
                                    store?.saveSavedStudioPresets(mergedPresets)
                                }

                                val finalSettings = importResult.settings.copy(savedStudioPresets = mergedPresets)
                                onApplySettings(finalSettings)

                                scope.launch {
                                    if (store != null) {
                                        withContext(Dispatchers.IO) {
                                            // Synchronize fastPrefs equalizer preset and gains
                                            store.saveEqualizerState(
                                                preset = finalSettings.defaultEqualizerPreset,
                                                gains = finalSettings.defaultAudioEqGains
                                            )

                                            importResult.libraryPreferences?.let { libPrefs ->
                                                store.restoreLibraryPreferences(libPrefs)
                                                withContext(Dispatchers.Main) {
                                                    onRefreshLibraryDefaults?.invoke(libPrefs)
                                                }
                                            }
                                            importResult.bookmarks?.let { store.restoreBookmarks(it) }
                                            importResult.watchStates?.let { store.restoreWatchStates(it) }
                                            importResult.playlists?.forEach { store.saveUserPlaylist(it) }
                                            importResult.playerBrightness?.let { store.setPlayerBrightness(it) }
                                        }
                                    }
                                    Toast.makeText(context, "Settings restored successfully!", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                            } else {
                                statusMessage = "Failed to parse JSON: " + (result.exceptionOrNull()?.message ?: "")
                                isError = true
                                Toast.makeText(context, "Invalid JSON structure", Toast.LENGTH_LONG).show()
                            }
                        }
                        .padding(horizontal = 16.dp)
                ) {
                    BasicText(
                        text = "APPLY & RESTORE",
                        style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
