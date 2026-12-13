@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.freedom.player.feature.browser
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.defaultMinSize
import com.freedom.player.core.ui.components.touchTarget
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.components.BackIcon
import com.freedom.player.core.ui.components.FolderIcon
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Fossify-inspired Sort Dialog.
 */

/**
 * Bottom sheet directory picker for Copy To / Move To operations.
 */
@Composable
internal fun FolderPickerBottomSheetV2(
    repo: MediaStoreRepository,
    title: String,
    confirmButtonText: String,
    onDismiss: () -> Unit,
    onSelectDestination: (File, String?) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current
    val scope = rememberCoroutineScope()

    val volumes = remember { repo.listStorageVolumes() }
    var selectedVolumeIndex by remember { mutableIntStateOf(0) }
    val currentVolume = volumes.getOrNull(selectedVolumeIndex) ?: volumes.firstOrNull()
    val volumeRootDir = remember(currentVolume) {
        currentVolume?.let { repo.getVolumeRootDir(it) } ?: Environment.getExternalStorageDirectory()
    }

    var currentDir by remember(volumeRootDir) { mutableStateOf(volumeRootDir) }
    var subDirs by remember { mutableStateOf<List<File>>(emptyList()) }
    var reloadKey by remember { mutableIntStateOf(0) }

    // Dialogs for creating / renaming folders
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var showRenameCurrentFolderDialog by remember { mutableStateOf(false) }
    var renameFolderName by remember { mutableStateOf("") }

    LaunchedEffect(currentDir, reloadKey) {
        withContext(Dispatchers.IO) {
            val list = repo.listDeviceDirectories(currentDir)
            withContext(Dispatchers.Main) {
                subDirs = list
            }
        }
    }

    val canGoUp = currentDir.parentFile != null && currentDir.absolutePath != volumeRootDir.absolutePath

    // Scrim overlay covering whole screen
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Bottom Sheet Card container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.72f)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(colors.surface)
                .clickable(enabled = false) {}
                .navigationBarsPadding()
        ) {
            // Drag handle
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.textSecondary.copy(alpha = 0.35f))
                    .align(Alignment.CenterHorizontally)
            )

            // Header: Title & Close Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = title,
                    style = TextStyle(
                        color = colors.text,
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.weight(1f)
                )

                // Close Button (X)
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val s = size.width
                        val stroke = 2f.dp.toPx()
                        drawLine(colors.textSecondary, Offset(0f, 0f), Offset(s, s), strokeWidth = stroke, cap = StrokeCap.Round)
                        drawLine(colors.textSecondary, Offset(s, 0f), Offset(0f, s), strokeWidth = stroke, cap = StrokeCap.Round)
                    }
                }
            }

            // Storage Volume Switcher Tabs (Internal Storage / SD Card)
            if (volumes.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    volumes.forEachIndexed { index, vol ->
                        val isSelected = index == selectedVolumeIndex
                        Box(
                            modifier = Modifier
                                .touchTarget(minHeight = 48.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) colors.playerAccent.copy(alpha = 0.18f) else colors.surfaceContainerHigh)
                                .clickable {
                                    selectedVolumeIndex = index
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            BasicText(
                                text = vol.label,
                                style = TextStyle(
                                    color = if (isSelected) colors.playerAccent else colors.textSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Breadcrumb Navigation & Action Ribbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.background)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back / Up Button
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (canGoUp) colors.surfaceContainer else Color.Transparent)
                        .clickable(enabled = canGoUp) {
                            currentDir.parentFile?.let { currentDir = it }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    BackIcon(color = if (canGoUp) colors.text else colors.textSecondary.copy(alpha = 0.3f))
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Current Directory Title
                val displayPath = if (currentDir.absolutePath == volumeRootDir.absolutePath) {
                    currentVolume?.label ?: "Internal Storage"
                } else {
                    currentDir.name
                }

                BasicText(
                    text = displayPath,
                    style = TextStyle(color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Add New Folder Action Button
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.playerAccent.copy(alpha = 0.16f))
                        .clickable {
                            newFolderName = ""
                            showCreateFolderDialog = true
                        }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "+ Folder",
                        style = TextStyle(color = colors.playerAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    )
                }

                // Rename current folder button (if inside a subfolder)
                if (canGoUp) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surfaceContainer)
                            .clickable {
                                renameFolderName = currentDir.name
                                showRenameCurrentFolderDialog = true
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Rename",
                            style = TextStyle(color = colors.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }

            // Scrollable Folder List
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                if (subDirs.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FolderIcon(color = colors.folderColor.copy(alpha = 0.35f), modifier = Modifier.size(44.dp, 32.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            BasicText(
                                text = "No subfolders in this directory",
                                style = TextStyle(color = colors.textSecondary.copy(alpha = 0.6f), fontSize = 13.sp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(subDirs, key = { it.absolutePath }) { dir ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { currentDir = dir }
                                    .padding(vertical = 10.dp, horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FolderIcon(color = colors.folderColor, modifier = Modifier.size(26.dp, 20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                BasicText(
                                    text = dir.name,
                                    style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Canvas(modifier = Modifier.size(10.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val stroke = 1.8f.dp.toPx()
                                    drawLine(colors.textSecondary.copy(alpha = 0.5f), Offset(w * 0.2f, 0f), Offset(w * 0.8f, h * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
                                    drawLine(colors.textSecondary.copy(alpha = 0.5f), Offset(w * 0.8f, h * 0.5f), Offset(w * 0.2f, h), strokeWidth = stroke, cap = StrokeCap.Round)
                                }
                            }
                        }
                    }
                }
            }

            // Divider before pinned bottom bar
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant.copy(alpha = 0.45f)))

            // Pinned Bottom Actions: Cancel and "Copy / Move Here"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .clickable { onDismiss() }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    BasicText(text = "Cancel", style = TextStyle(color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium))
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.playerAccent)
                        .clickable {
                            onSelectDestination(currentDir, currentVolume?.volumeName)
                        }
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                ) {
                    BasicText(
                        text = confirmButtonText,
                        style = TextStyle(color = contrastTextOn(colors.playerAccent), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // Inner Dialog: Create Folder
        if (showCreateFolderDialog) {
            val focusRequester = remember { FocusRequester() }
            val keyboardController = LocalSoftwareKeyboardController.current

            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(120)
                focusRequester.requestFocus()
                keyboardController?.show()
            }

            BaseModalV2(onDismiss = { showCreateFolderDialog = false }) {
                BasicText(text = "Create New Folder", style = TextStyle(color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainerHigh)
                        .clickable {
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    BasicTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.text, fontSize = 14.5.sp),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            autoCorrect = false,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                keyboardController?.hide()
                                if (newFolderName.isNotBlank()) {
                                    scope.launch(Dispatchers.IO) {
                                        val res = FileOperationHelper.createFolder(currentDir, newFolderName.trim())
                                        withContext(Dispatchers.Main) {
                                            if (res.isSuccess) {
                                                Toast.makeText(context, "Folder created", Toast.LENGTH_SHORT).show()
                                                reloadKey++
                                            } else {
                                                Toast.makeText(context, "Failed to create folder", Toast.LENGTH_SHORT).show()
                                            }
                                            showCreateFolderDialog = false
                                        }
                                    }
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                    if (newFolderName.isEmpty()) {
                        BasicText(
                            text = "Folder name",
                            style = TextStyle(color = colors.textSecondary.copy(alpha = 0.5f), fontSize = 14.5.sp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                ModalActionButtonsV2(
                    onCancel = { showCreateFolderDialog = false },
                    onConfirm = {
                        keyboardController?.hide()
                        if (newFolderName.isNotBlank()) {
                            scope.launch(Dispatchers.IO) {
                                val res = FileOperationHelper.createFolder(currentDir, newFolderName.trim())
                                withContext(Dispatchers.Main) {
                                    if (res.isSuccess) {
                                        Toast.makeText(context, "Folder created", Toast.LENGTH_SHORT).show()
                                        reloadKey++
                                    } else {
                                        Toast.makeText(context, "Failed to create folder", Toast.LENGTH_SHORT).show()
                                    }
                                    showCreateFolderDialog = false
                                }
                            }
                        }
                    },
                    confirmText = "Create"
                )
            }
        }

        // Inner Dialog: Rename Current Folder
        if (showRenameCurrentFolderDialog) {
            val focusRequester = remember { FocusRequester() }
            val keyboardController = LocalSoftwareKeyboardController.current

            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(120)
                focusRequester.requestFocus()
                keyboardController?.show()
            }

            BaseModalV2(onDismiss = { showRenameCurrentFolderDialog = false }) {
                BasicText(text = "Rename Folder", style = TextStyle(color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainerHigh)
                        .clickable {
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    BasicTextField(
                        value = renameFolderName,
                        onValueChange = { renameFolderName = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.text, fontSize = 14.5.sp),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            autoCorrect = false,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                keyboardController?.hide()
                                if (renameFolderName.isNotBlank()) {
                                    scope.launch(Dispatchers.IO) {
                                        val res = FileOperationHelper.renameDirectory(currentDir, renameFolderName.trim())
                                        withContext(Dispatchers.Main) {
                                            if (res.isSuccess) {
                                                val newTarget = res.getOrThrow()
                                                currentDir = newTarget
                                                Toast.makeText(context, "Folder renamed", Toast.LENGTH_SHORT).show()
                                                reloadKey++
                                            } else {
                                                Toast.makeText(context, "Failed to rename folder", Toast.LENGTH_SHORT).show()
                                            }
                                            showRenameCurrentFolderDialog = false
                                        }
                                    }
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                ModalActionButtonsV2(
                    onCancel = { showRenameCurrentFolderDialog = false },
                    onConfirm = {
                        keyboardController?.hide()
                        if (renameFolderName.isNotBlank()) {
                            scope.launch(Dispatchers.IO) {
                                val res = FileOperationHelper.renameDirectory(currentDir, renameFolderName.trim())
                                withContext(Dispatchers.Main) {
                                    if (res.isSuccess) {
                                        val newTarget = res.getOrThrow()
                                        currentDir = newTarget
                                        Toast.makeText(context, "Folder renamed", Toast.LENGTH_SHORT).show()
                                        reloadKey++
                                    } else {
                                        Toast.makeText(context, "Failed to rename folder", Toast.LENGTH_SHORT).show()
                                    }
                                    showRenameCurrentFolderDialog = false
                                }
                            }
                        }
                    },
                    confirmText = "Rename"
                )
            }
        }
    }
}

