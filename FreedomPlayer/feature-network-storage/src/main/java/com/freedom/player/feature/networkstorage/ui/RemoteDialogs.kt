@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.freedom.player.feature.networkstorage.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import com.freedom.player.core.ui.R as CoreUiR
import com.freedom.player.core.ui.contrastTextOn
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.feature.networkstorage.model.RemoteMarkAsOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RemoteSortMode {
    NAME,
    DATE,
    SIZE,
    DURATION
}

@Composable
internal fun RemoteBaseModal(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalFreedomColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceContainerHigh)
                    .border(0.8.dp, colors.outlineVariant, RoundedCornerShape(24.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun RemoteModalActionButtons(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmText: String = "Done",
    confirmColor: Color? = null
) {
    val colors = LocalFreedomColors.current
    val finalConfirmColor = confirmColor ?: colors.accent
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.surfaceContainer)
                .clickable(onClick = onCancel)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            BasicText(
                text = "Cancel",
                style = TextStyle(color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(finalConfirmColor)
                .clickable(onClick = onConfirm)
                .padding(horizontal = 22.dp, vertical = 10.dp)
        ) {
            BasicText(
                text = confirmText,
                maxLines = 1,
                style = TextStyle(color = contrastTextOn(finalConfirmColor), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
internal fun RemoteRadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalFreedomColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(
                    width = 2.dp,
                    color = if (selected) colors.accent else colors.textSecondary.copy(alpha = 0.6f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(colors.accent, CircleShape)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        BasicText(
            text = label,
            style = TextStyle(
                color = colors.text,
                fontSize = 14.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        )
    }
}

@Composable
internal fun RemoteCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalFreedomColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(
                    width = 2.dp,
                    color = if (checked) colors.accent else colors.textSecondary.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(6.dp)
                )
                .background(if (checked) colors.accent else Color.Transparent, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Image(
                    painter = painterResource(CoreUiR.drawable.ic_m3_check),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(contrastTextOn(colors.accent)),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        BasicText(
            text = label,
            style = TextStyle(color = colors.text, fontSize = 14.sp)
        )
    }
}

@Composable
internal fun RemoteSortDialog(
    isFolderView: Boolean,
    currentMode: RemoteSortMode,
    currentAscending: Boolean,
    initialApplyToAll: Boolean = false,
    onDismiss: () -> Unit,
    onApply: (mode: RemoteSortMode, ascending: Boolean, applyToAll: Boolean) -> Unit
) {
    val colors = LocalFreedomColors.current
    var selectedMode by remember { mutableStateOf(currentMode) }
    var selectedAsc by remember { mutableStateOf(currentAscending) }
    var applyToAll by remember { mutableStateOf(initialApplyToAll) }

    RemoteBaseModal(onDismiss = onDismiss) {
        BasicText(
            text = if (isFolderView) "Sort folders by" else "Sort by",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        RemoteRadioRow("Name", selectedMode == RemoteSortMode.NAME) { selectedMode = RemoteSortMode.NAME }
        RemoteRadioRow("Date modified", selectedMode == RemoteSortMode.DATE) { selectedMode = RemoteSortMode.DATE }
        if (isFolderView) {
            RemoteRadioRow("Video count", selectedMode == RemoteSortMode.DURATION || selectedMode == RemoteSortMode.SIZE) {
                selectedMode = RemoteSortMode.DURATION
            }
        } else {
            RemoteRadioRow("Size", selectedMode == RemoteSortMode.SIZE) { selectedMode = RemoteSortMode.SIZE }
            RemoteRadioRow("Duration", selectedMode == RemoteSortMode.DURATION) { selectedMode = RemoteSortMode.DURATION }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
        Spacer(modifier = Modifier.height(10.dp))

        RemoteRadioRow("Ascending", selectedAsc) { selectedAsc = true }
        RemoteRadioRow("Descending", !selectedAsc) { selectedAsc = false }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
        Spacer(modifier = Modifier.height(10.dp))

        BasicText(
            text = "Apply to",
            style = TextStyle(color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (isFolderView) {
            RemoteRadioRow("Folder list only", !applyToAll) { applyToAll = false }
            RemoteRadioRow("All folders & video files", applyToAll) { applyToAll = true }
        } else {
            RemoteRadioRow("This folder only", !applyToAll) { applyToAll = false }
            RemoteRadioRow("All folders", applyToAll) { applyToAll = true }
        }

        Spacer(modifier = Modifier.height(16.dp))

        RemoteModalActionButtons(
            onCancel = onDismiss,
            onConfirm = {
                onApply(selectedMode, selectedAsc, applyToAll)
                onDismiss()
            }
        )
    }
}

@Composable
internal fun RemoteViewTypeDialog(
    isFolderView: Boolean,
    currentIsList: Boolean,
    initialFolderOnly: Boolean = !isFolderView,
    onDismiss: () -> Unit,
    onApply: (isList: Boolean, folderOnly: Boolean) -> Unit
) {
    val colors = LocalFreedomColors.current
    var selectedIsList by remember { mutableStateOf(currentIsList) }
    var folderOnly by remember { mutableStateOf(initialFolderOnly) }

    RemoteBaseModal(onDismiss = onDismiss) {
        BasicText(
            text = "Change view type",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        RemoteRadioRow("Grid", !selectedIsList) { selectedIsList = false }
        RemoteRadioRow("List", selectedIsList) { selectedIsList = true }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
        Spacer(modifier = Modifier.height(10.dp))

        RemoteCheckboxRow(
            label = if (isFolderView) "Apply to all folders too" else "Use for this folder only",
            checked = folderOnly,
            onCheckedChange = { folderOnly = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        RemoteModalActionButtons(
            onCancel = onDismiss,
            onConfirm = {
                onApply(selectedIsList, folderOnly)
                onDismiss()
            }
        )
    }
}

@Composable
internal fun RemoteColumnCountDialog(
    isFolderView: Boolean,
    currentCount: Int,
    initialFolderOnly: Boolean = !isFolderView,
    onDismiss: () -> Unit,
    onApply: (count: Int, folderOnly: Boolean) -> Unit
) {
    val colors = LocalFreedomColors.current
    val options = if (isFolderView) listOf(2, 3, 4) else listOf(1, 2, 3, 4)
    val defaultCount = if (isFolderView) RemoteBrowserViewPrefs.DEFAULT_FOLDER_COLUMNS else RemoteBrowserViewPrefs.DEFAULT_VIDEO_COLUMNS
    var count by remember { mutableIntStateOf(currentCount.coerceIn(options.first(), options.last())) }
    var folderOnly by remember { mutableStateOf(initialFolderOnly) }

    RemoteBaseModal(onDismiss = onDismiss) {
        BasicText(
            text = if (isFolderView) "Folder column count" else "Video column count",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        options.forEach { c ->
            val base = "$c column${if (c > 1) "s" else ""}"
            val label = if (c == defaultCount) "$base (Default)" else base
            RemoteRadioRow(label, count == c) {
                count = c
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
        Spacer(modifier = Modifier.height(10.dp))

        RemoteCheckboxRow(
            label = if (isFolderView) "Apply to all folders too" else "Use for this folder only",
            checked = folderOnly,
            onCheckedChange = { folderOnly = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        RemoteModalActionButtons(
            onCancel = onDismiss,
            onConfirm = {
                onApply(count, folderOnly)
                onDismiss()
            }
        )
    }
}

@Composable
internal fun RemoteGroupByDialog(
    isFolderView: Boolean,
    currentGroup: String,
    currentAscending: Boolean,
    initialFolderOnly: Boolean = !isFolderView,
    onDismiss: () -> Unit,
    onConfirm: (groupOption: String, ascending: Boolean, folderOnly: Boolean) -> Unit
) {
    val colors = LocalFreedomColors.current
    var selectedGroup by remember { mutableStateOf(currentGroup) }
    var selectedAsc by remember { mutableStateOf(currentAscending) }
    var folderOnly by remember { mutableStateOf(initialFolderOnly) }

    val options = listOf(
        "Do not group files",
        "Last modified (daily)",
        "Last modified (monthly)"
    )

    RemoteBaseModal(onDismiss = onDismiss) {
        BasicText(
            text = "Group by",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        options.forEach { opt ->
            RemoteRadioRow(opt, selectedGroup == opt) { selectedGroup = opt }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
        Spacer(modifier = Modifier.height(10.dp))

        BasicText(
            text = "Order",
            style = TextStyle(color = colors.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(6.dp))

        RemoteRadioRow("Ascending", selectedAsc) { selectedAsc = true }
        RemoteRadioRow("Descending", !selectedAsc) { selectedAsc = false }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
        Spacer(modifier = Modifier.height(10.dp))

        RemoteCheckboxRow(
            label = if (isFolderView) "Apply to all folders too" else "Use for this folder only",
            checked = folderOnly,
            onCheckedChange = { folderOnly = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        RemoteModalActionButtons(
            onCancel = onDismiss,
            onConfirm = {
                onConfirm(selectedGroup, selectedAsc, folderOnly)
                onDismiss()
            }
        )
    }
}

@Composable
internal fun RemotePropertyRow(label: String, value: String) {
    val colors = LocalFreedomColors.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        BasicText(
            text = label,
            style = TextStyle(color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        )
        Spacer(modifier = Modifier.height(2.dp))
        BasicText(
            text = value,
            style = TextStyle(color = colors.text, fontSize = 14.5.sp, fontWeight = FontWeight.Normal)
        )
    }
}

@Composable
internal fun RemotePropertiesDialog(
    title: String,
    name: String,
    path: String,
    sizeBytes: Long,
    detailLabel: String = "",
    detailValue: String = "",
    dateMs: Long = 0L,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val dateStr = if (dateMs > 0) SimpleDateFormat("MMM dd, yyyy  HH:mm", Locale.getDefault()).format(Date(dateMs)) else "Unknown"

    RemoteBaseModal(onDismiss = onDismiss) {
        BasicText(
            text = title,
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        RemotePropertyRow("Name", name)
        RemotePropertyRow("Remote Path", path)
        if (sizeBytes > 0) {
            val sizeStr = when {
                sizeBytes >= 1024L * 1024 * 1024 -> String.format(Locale.US, "%.2f GB", sizeBytes / (1024.0 * 1024.0 * 1024.0))
                sizeBytes >= 1024L * 1024 -> String.format(Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
                else -> String.format(Locale.US, "%.1f KB", sizeBytes / 1024.0)
            }
            RemotePropertyRow("Size", sizeStr)
        }
        if (detailLabel.isNotBlank() && detailValue.isNotBlank()) {
            RemotePropertyRow(detailLabel, detailValue)
        }
        if (dateMs > 0) {
            RemotePropertyRow("Last modified", dateStr)
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.accent.copy(alpha = 0.18f))
                    .clickable { onDismiss() }
                    .padding(horizontal = 20.dp, vertical = 9.dp)
            ) {
                BasicText(
                    text = "Close",
                    style = TextStyle(color = colors.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
internal fun RemoteDeleteConfirmDialog(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LocalFreedomColors.current
    RemoteBaseModal(onDismiss = onDismiss) {
        BasicText(
            text = "Delete items",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(12.dp))

        val textMsg = if (count == 1) "Delete 1 selected item from server? This cannot be undone."
        else "Delete $count selected items from server? This cannot be undone."

        BasicText(
            text = textMsg,
            style = TextStyle(color = colors.textSecondary, fontSize = 14.sp, lineHeight = 18.sp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        RemoteModalActionButtons(
            onCancel = onDismiss,
            onConfirm = onConfirm,
            confirmText = "Delete",
            confirmColor = FreedomPalette.DangerRed
        )
    }
}

@Composable
internal fun RemoteRenameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit
) {
    val colors = LocalFreedomColors.current
    var newName by remember { mutableStateOf(currentName) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(120)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    RemoteBaseModal(onDismiss = onDismiss) {
        BasicText(
            text = "Rename",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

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
                value = newName,
                onValueChange = { newName = it },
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
                        if (newName.isNotBlank()) onRename(newName.trim())
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        RemoteModalActionButtons(
            onCancel = onDismiss,
            onConfirm = {
                keyboardController?.hide()
                if (newName.isNotBlank()) onRename(newName.trim())
            },
            confirmText = "Rename"
        )
    }
}

/**
 * Mark As... Dialog for batch updating network watch state.
 */
@Composable
internal fun RemoteMarkAsDialog(
    onDismiss: () -> Unit,
    onApply: (RemoteMarkAsOption) -> Unit
) {
    val colors = LocalFreedomColors.current
    var selectedOption by remember { mutableStateOf(RemoteMarkAsOption.Finished) }

    RemoteBaseModal(onDismiss = onDismiss) {
        BasicText(
            text = "Mark as...",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        RemoteRadioRow("Mark as finished", selectedOption == RemoteMarkAsOption.Finished) {
            selectedOption = RemoteMarkAsOption.Finished
        }
        RemoteRadioRow("Mark as new", selectedOption == RemoteMarkAsOption.New) {
            selectedOption = RemoteMarkAsOption.New
        }
        RemoteRadioRow("Mark as last played", selectedOption == RemoteMarkAsOption.LastPlayed) {
            selectedOption = RemoteMarkAsOption.LastPlayed
        }
        RemoteRadioRow("None (Clear watch state)", selectedOption == RemoteMarkAsOption.None) {
            selectedOption = RemoteMarkAsOption.None
        }

        Spacer(modifier = Modifier.height(16.dp))

        RemoteModalActionButtons(
            onCancel = onDismiss,
            onConfirm = { onApply(selectedOption) },
            confirmText = "Apply"
        )
    }
}
