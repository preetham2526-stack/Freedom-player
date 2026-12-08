package com.freedom.player.core.ui.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.BackupImportResult
import com.freedom.player.core.data.BackupSummary
import com.freedom.player.core.data.LibraryPreferencesPayload
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.SettingsBackupManager
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.M3CardDivider
import com.freedom.player.core.ui.components.MorpheSwitch
import com.freedom.player.core.ui.components.touchTarget

private data class StagedBackupImport(
    val sourceLabel: String,
    val result: BackupImportResult,
    val summary: BackupSummary
)

private fun showSafeToast(context: android.content.Context, message: String, duration: Int) {
    val mainLooper = android.os.Looper.getMainLooper()
    if (android.os.Looper.myLooper() == mainLooper) {
        Toast.makeText(context, message, duration).show()
    } else {
        android.os.Handler(mainLooper).post {
            Toast.makeText(context, message, duration).show()
        }
    }
}

/**
 * Material 3 Expressive Settings Backup & Export/Import Dialog.
 * Performs all JSON serialization, DataStore/SQLite reads, and SAF I/O off the Main Thread
 * and never renders multi-thousand-line exported JSON into BasicTextField (prevents ANR/OOM).
 */
@Composable
fun MorpheSettingsBackupDialog(
    currentSettings: AppSettings,
    store: MediaLibraryStore? = null,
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

    var exportedJson by remember { mutableStateOf<String?>(null) }
    var exportSummary by remember { mutableStateOf<BackupSummary?>(null) }
    var isPreparingExport by remember { mutableStateOf(true) }

    var stagedImport by remember { mutableStateOf<StagedBackupImport?>(null) }
    var isRestoring by remember { mutableStateOf(false) }

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    // Prepare export payload asynchronously on Dispatchers.IO so the dialog opens instantaneously
    LaunchedEffect(includeBookmarks, includeWatchStates, currentSettings) {
        isPreparingExport = true
        val prepared = withContext(Dispatchers.IO) {
            runCatching {
                val presets = store?.getSavedStudioPresets() ?: currentSettings.savedStudioPresets
                val settingsToExport = if (presets.isNotEmpty()) {
                    currentSettings.copy(savedStudioPresets = presets)
                } else {
                    currentSettings
                }
                val libraryPrefs = store?.exportLibraryPreferences()
                val bookmarks = if (includeBookmarks) store?.getAllBookmarks() else null
                val watchStates = if (includeWatchStates) store?.getAllWatchStates() else null
                val playlists = store?.getUserPlaylists()?.takeIf { it.isNotEmpty() }
                val playerBrightness = store?.getPlayerBrightness()
                val quickSettingsJson = store?.getQuickSettingsJson()

                val jsonStr = SettingsBackupManager.exportToJson(
                    settings = settingsToExport,
                    libraryPreferences = libraryPrefs,
                    bookmarks = bookmarks,
                    watchStates = watchStates,
                    playlists = playlists,
                    playerBrightness = playerBrightness,
                    quickSettingsJson = quickSettingsJson
                )
                val summary = BackupSummary(
                    schemaVersion = 2,
                    presetCount = settingsToExport.savedStudioPresets.size,
                    hasLibraryPreferences = libraryPrefs != null,
                    bookmarkFileCount = bookmarks?.size ?: 0,
                    bookmarkTotalCount = bookmarks?.values?.sumOf { it.size } ?: 0,
                    watchHistoryCount = watchStates?.size ?: 0,
                    playlistCount = playlists?.size ?: 0,
                    sizeBytes = jsonStr.toByteArray(Charsets.UTF_8).size,
                    hasQuickSettings = !quickSettingsJson.isNullOrBlank()
                )
                jsonStr to summary
            }
        }
        prepared.onSuccess { (jsonStr, summary) ->
            exportedJson = jsonStr
            exportSummary = summary
        }.onFailure { err ->
            statusMessage = "Failed to prepare backup: ${err.message ?: "unknown error"}"
            isError = true
        }
        isPreparingExport = false
    }

    // SAF Create Document launcher for Exporting to file
    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val payload = exportedJson
        if (uri != null && payload != null) {
            scope.launch {
                val success = withContext(Dispatchers.IO) {
                    SettingsBackupManager.writeToUri(context, uri, payload)
                }
                if (success) {
                    statusMessage = "Backup exported to file"
                    isError = false
                    showSafeToast(context, "Settings exported successfully!", Toast.LENGTH_SHORT)
                } else {
                    statusMessage = "Failed to write backup file"
                    isError = true
                    showSafeToast(context, "Failed to write file", Toast.LENGTH_SHORT)
                }
            }
        }
    }

    // SAF Open Document launcher for Importing from file
    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val outcome = withContext(Dispatchers.IO) {
                    val raw = SettingsBackupManager.readFromUri(context, uri)
                    if (raw.isNullOrBlank()) {
                        Result.failure(IllegalArgumentException("Selected file is empty or unreadable"))
                    } else {
                        SettingsBackupManager.importFromJson(raw).map { parsed ->
                            StagedBackupImport(
                                sourceLabel = "Loaded from File",
                                result = parsed,
                                summary = SettingsBackupManager.summarize(
                                    parsed,
                                    raw.toByteArray(Charsets.UTF_8).size
                                )
                            )
                        }
                    }
                }
                outcome.onSuccess { staged ->
                    stagedImport = staged
                    statusMessage = "File validated. Tap 'Apply & Restore' to commit."
                    isError = false
                    showSafeToast(context, "Backup loaded. Tap Apply & Restore.", Toast.LENGTH_SHORT)
                }.onFailure { err ->
                    statusMessage = "Invalid backup: ${err.message ?: "parse error"}"
                    isError = true
                    showSafeToast(context, "Invalid settings file format", Toast.LENGTH_LONG)
                }
            }
        }
    }

    val activeSummary = stagedImport?.summary ?: exportSummary
    val isRestoreReady = !isRestoring && stagedImport != null

    Dialog(onDismissRequest = { if (!isRestoring) onDismiss() }) {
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
                        painter = painterResource(id = com.freedom.player.core.ui.R.drawable.ic_m3_sync),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.accent),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f, fill = true)) {
                    BasicText(
                        text = "Backup & Restore",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    BasicText(
                        text = "Schema v2 • Portable JSON",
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
                        .clickable(enabled = !isRestoring) { onDismiss() },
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

            // Scrollable middle body keeps Header & Action Row pinned in landscape mode
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
            // Status Banner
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

            // M3E Summary Card (Replaces giant BasicTextField JSON dump)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        text = stagedImport?.sourceLabel ?: "Current App Backup",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                        style = TextStyle(
                            color = if (stagedImport != null) colors.accent else colors.text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (stagedImport != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.text.copy(alpha = 0.08f))
                                    .clickable(enabled = !isRestoring) {
                                        stagedImport = null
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

                        val sizeLabel = when {
                            isPreparingExport && stagedImport == null -> "Preparing…"
                            activeSummary != null -> {
                                val kb = (activeSummary.sizeBytes / 1024.0)
                                if (kb >= 1.0) "${kb.toInt()} KB" else "${activeSummary.sizeBytes} B"
                            }
                            else -> "—"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.accent.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            BasicText(
                                text = sizeLabel,
                                maxLines = 1,
                                style = TextStyle(
                                    color = colors.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // Summary Metric Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackupMetricPill(
                        label = "Presets",
                        value = "${activeSummary?.presetCount ?: 0}",
                        modifier = Modifier.weight(1f)
                    )
                    BackupMetricPill(
                        label = "Playlists",
                        value = "${activeSummary?.playlistCount ?: 0}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackupMetricPill(
                        label = "Bookmarks",
                        value = "${activeSummary?.bookmarkTotalCount ?: 0}",
                        modifier = Modifier.weight(1f)
                    )
                    BackupMetricPill(
                        label = "History",
                        value = "${activeSummary?.watchHistoryCount ?: 0}",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (stagedImport != null) {
                    BasicText(
                        text = "Merges presets & playlists • Replaces bookmarks & history if included",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // M3E Optional Export Data Switches Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceContainer)
                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isRestoring) { includeBookmarks = !includeBookmarks }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        text = "Include Bookmarks",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                        style = TextStyle(color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    )
                    MorpheSwitch(
                        checked = includeBookmarks,
                        onCheckedChange = { if (!isRestoring) includeBookmarks = it }
                    )
                }

                M3CardDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isRestoring) { includeWatchStates = !includeWatchStates }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        text = "Include Watch History",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                        style = TextStyle(color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    )
                    MorpheSwitch(
                        checked = includeWatchStates,
                        onCheckedChange = { if (!isRestoring) includeWatchStates = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // File Transport Action Pills (M3E)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val canExport = !isPreparingExport && exportedJson != null && !isRestoring
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent.copy(alpha = if (canExport) 0.16f else 0.08f))
                        .border(
                            1.dp,
                            colors.accent.copy(alpha = if (canExport) 0.45f else 0.15f),
                            RoundedCornerShape(50)
                        )
                        .clickable(enabled = canExport) {
                            exportFileLauncher.launch(SettingsBackupManager.generateFileName())
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Export File",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = if (canExport) colors.accent else colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.text.copy(alpha = 0.08f))
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(50))
                        .clickable(enabled = !isRestoring) {
                            importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Import File",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Clipboard & Manual Paste Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val canCopy = !isPreparingExport && exportedJson != null && !isRestoring
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.text.copy(alpha = 0.05f))
                        .clickable(enabled = canCopy) {
                            exportedJson?.let { payload ->
                                val byteSize = payload.toByteArray(Charsets.UTF_8).size
                                if (byteSize > 512_000) {
                                    statusMessage = "Backup too large for clipboard (${byteSize / 1024} KB). Use Export File."
                                    isError = true
                                    return@clickable
                                }
                                runCatching {
                                    clipboardManager.setText(AnnotatedString(payload))
                                }.onSuccess {
                                    statusMessage = "Backup JSON copied to clipboard"
                                    isError = false
                                    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                }.onFailure {
                                    statusMessage = "Clipboard limit exceeded. Use Export File instead."
                                    isError = true
                                }
                            }
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Copy JSON",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = if (canCopy) colors.text else colors.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.text.copy(alpha = 0.05f))
                        .clickable(enabled = !isRestoring) {
                            val clip = clipboardManager.getText()?.text
                            if (!clip.isNullOrBlank()) {
                                scope.launch {
                                    val parsed = withContext(Dispatchers.IO) {
                                        SettingsBackupManager.importFromJson(clip).map { result ->
                                            StagedBackupImport(
                                                sourceLabel = "Pasted from Clipboard",
                                                result = result,
                                                summary = SettingsBackupManager.summarize(
                                                    result,
                                                    clip.toByteArray(Charsets.UTF_8).size
                                                )
                                            )
                                        }
                                    }
                                    parsed.onSuccess { staged ->
                                        stagedImport = staged
                                        statusMessage = "Clipboard validated. Tap 'Apply & Restore' to commit."
                                        isError = false
                                    }.onFailure { err ->
                                        statusMessage = "Invalid clipboard JSON: ${err.message ?: "parse error"}"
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
                    BasicText(
                        text = "Paste JSON",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            color = colors.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
            }

            Spacer(modifier = Modifier.height(18.dp))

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
                        .clickable(enabled = !isRestoring) { onDismiss() }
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

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(42.dp)
                        .touchTarget(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .alpha(if (isRestoreReady) 1f else 0.45f)
                        .clickable(enabled = !isRestoring) {
                            val staged = stagedImport
                            if (staged == null) {
                                statusMessage = "Import a file or paste JSON first"
                                isError = true
                                return@clickable
                            }

                            isRestoring = true
                            scope.launch {
                                val restoreOutcome = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val importResult = staged.result

                                        val existingPresets = store?.getSavedStudioPresets() ?: emptyList()
                                        val backupPresets = importResult.settings.savedStudioPresets
                                        val mergedPresets = if (backupPresets.isNotEmpty()) {
                                            val backupByName = backupPresets.associateBy { it.name }
                                            val existingNames = existingPresets.map { it.name }.toSet()
                                            existingPresets.map { backupByName[it.name] ?: it } +
                                                backupPresets.filter { it.name !in existingNames }
                                        } else {
                                            existingPresets
                                        }

                                        val finalSettings = importResult.settings.copy(savedStudioPresets = mergedPresets)

                                        if (store != null) {
                                            if (mergedPresets.isNotEmpty()) {
                                                store.saveSavedStudioPresets(mergedPresets)
                                            }
                                            store.syncEqualizerPrefsOnly(
                                                preset = finalSettings.defaultEqualizerPreset,
                                                gains = finalSettings.defaultAudioEqGains
                                            )
                                            store.setAppSettings(finalSettings)
                                            importResult.libraryPreferences?.let { store.restoreLibraryPreferences(it) }
                                            importResult.bookmarks?.let { store.restoreBookmarks(it) }
                                            importResult.watchStates?.let { store.restoreWatchStates(it) }
                                            importResult.playlists?.let { store.restorePlaylists(it) }
                                            importResult.playerBrightness?.let { store.setPlayerBrightness(it) }
                                            importResult.quickSettingsJson?.takeIf { it.isNotBlank() }?.let {
                                                store.setQuickSettingsJson(it)
                                            }
                                        }
                                        finalSettings to importResult.libraryPreferences
                                    }
                                }

                                isRestoring = false
                                restoreOutcome.onSuccess { (finalSettings, libPrefs) ->
                                    if (finalSettings.appIcon != currentSettings.appIcon) {
                                        AppIconManager.applyAppIcon(context, finalSettings.appIcon)
                                        context.getSharedPreferences("freedom_fast_settings", android.content.Context.MODE_PRIVATE)
                                            .edit()
                                            .putString("app_icon", finalSettings.appIcon)
                                            .apply()
                                    }
                                    onApplySettings(finalSettings)
                                    libPrefs?.let { onRefreshLibraryDefaults?.invoke(it) }
                                    showSafeToast(context, "Settings restored successfully!", Toast.LENGTH_SHORT)
                                    onDismiss()
                                }.onFailure { err ->
                                    statusMessage = "Restore failed: ${err.message ?: "invalid JSON"}"
                                    isError = true
                                    showSafeToast(context, "Invalid JSON structure", Toast.LENGTH_LONG)
                                }
                            }
                        }
                        .padding(horizontal = 20.dp)
                ) {
                    val onAccentColor = if (colors.accent.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
                    BasicText(
                        text = if (isRestoring) "RESTORING…" else "APPLY & RESTORE",
                        maxLines = 1,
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
private fun BackupMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalFreedomColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.text.copy(alpha = 0.05f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp),
            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp)
        )
        BasicText(
            text = value,
            maxLines = 1,
            style = TextStyle(color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        )
    }
}
