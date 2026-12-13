@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.freedom.player.feature.browser
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.ui.LocalFreedomColors
import java.util.Date

/**
 * Fossify-inspired Sort Dialog.
 */

/**
 * View configuration modal dialogs: Sort, View Type, Group By, Column Count.
 */
@Composable
internal fun SortDialogV2(
    isFolderView: Boolean,
    sortMode: SortMode,
    sortAscending: Boolean,
    initialApplyToAll: Boolean = false,
    onDismiss: () -> Unit,
    onApply: (SortMode, Boolean, Boolean) -> Unit
) {
    val colors = LocalFreedomColors.current
    var selectedMode by remember { mutableStateOf(sortMode) }
    var selectedAsc by remember { mutableStateOf(sortAscending) }
    var applyToAll by remember { mutableStateOf(initialApplyToAll) }

    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = if (isFolderView) "Sort folders by" else "Sort by",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        RadioRowV2("Name", selectedMode == SortMode.Title) { selectedMode = SortMode.Title }
        RadioRowV2("Date modified", selectedMode == SortMode.Date) { selectedMode = SortMode.Date }
        if (isFolderView) {
            RadioRowV2("Video count", selectedMode == SortMode.Duration || selectedMode == SortMode.Size) {
                selectedMode = SortMode.Duration
            }
        } else {
            RadioRowV2("Size", selectedMode == SortMode.Size) { selectedMode = SortMode.Size }
            RadioRowV2("Duration", selectedMode == SortMode.Duration) { selectedMode = SortMode.Duration }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant.copy(alpha = 0.45f)))
        Spacer(modifier = Modifier.height(10.dp))

        RadioRowV2("Ascending", selectedAsc) { selectedAsc = true }
        RadioRowV2("Descending", !selectedAsc) { selectedAsc = false }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant.copy(alpha = 0.45f)))
        Spacer(modifier = Modifier.height(10.dp))

        BasicText(
            text = "Apply to",
            style = TextStyle(color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (isFolderView) {
            RadioRowV2("Folder list only", !applyToAll) { applyToAll = false }
            RadioRowV2("All folders & video files", applyToAll) { applyToAll = true }
        } else {
            RadioRowV2("This folder only", !applyToAll) { applyToAll = false }
            RadioRowV2("All folders", applyToAll) { applyToAll = true }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ModalActionButtonsV2(
            onCancel = onDismiss,
            onConfirm = { onApply(selectedMode, selectedAsc, applyToAll) },
            confirmText = "Done"
        )
    }
}

/**
 * Fossify-inspired Change View Type Dialog.
 */
@Composable
internal fun ViewTypeDialogV2(
    isFolderView: Boolean,
    currentIsList: Boolean,
    initialFolderOnly: Boolean = !isFolderView,
    onDismiss: () -> Unit,
    onApply: (isList: Boolean, folderOnly: Boolean) -> Unit
) {
    val colors = LocalFreedomColors.current
    var selectedIsList by remember { mutableStateOf(currentIsList) }
    var folderOnly by remember { mutableStateOf(initialFolderOnly) }

    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = "Change view type",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        RadioRowV2("Grid", !selectedIsList) { selectedIsList = false }
        RadioRowV2("List", selectedIsList) { selectedIsList = true }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant.copy(alpha = 0.45f)))
        Spacer(modifier = Modifier.height(10.dp))

        CheckboxRowV2(
            label = if (isFolderView) "Apply to all folders too" else "Use for this folder only",
            checked = folderOnly,
            onCheckedChange = { folderOnly = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        ModalActionButtonsV2(
            onCancel = onDismiss,
            onConfirm = { onApply(selectedIsList, folderOnly) },
            confirmText = "Done"
        )
    }
}

/**
 * Fossify-inspired Group By Dialog with "Use for this folder only" / "Apply to all folders too" scope tick.
 */
@Composable
internal fun GroupByDialogV2(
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

    val options = if (isFolderView) {
        listOf(
            "Do not group files",
            "Last modified (daily)",
            "Last modified (monthly)"
        )
    } else {
        listOf(
            "Do not group files",
            "Last modified (daily)",
            "Last modified (monthly)",
            "Date taken (daily)",
            "Date taken (monthly)"
        )
    }

    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = "Group by",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        options.forEach { opt ->
            RadioRowV2(opt, selectedGroup == opt) { selectedGroup = opt }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant.copy(alpha = 0.45f)))
        Spacer(modifier = Modifier.height(10.dp))

        BasicText(
            text = "Order",
            style = TextStyle(color = colors.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(6.dp))

        RadioRowV2("Ascending", selectedAsc) { selectedAsc = true }
        RadioRowV2("Descending", !selectedAsc) { selectedAsc = false }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant.copy(alpha = 0.45f)))
        Spacer(modifier = Modifier.height(10.dp))

        CheckboxRowV2(
            label = if (isFolderView) "Apply to all folders too" else "Use for this folder only",
            checked = folderOnly,
            onCheckedChange = { folderOnly = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        ModalActionButtonsV2(
            onCancel = onDismiss,
            onConfirm = { onConfirm(selectedGroup, selectedAsc, folderOnly) },
            confirmText = "Done"
        )
    }
}

/**
 * Column count picker dialog (Independent for folders & videos with Fossify-style scope control).
 */
@Composable
internal fun ColumnCountDialogV2(
    isFolderView: Boolean,
    currentCount: Int,
    initialFolderOnly: Boolean = !isFolderView,
    onDismiss: () -> Unit,
    onApply: (count: Int, folderOnly: Boolean) -> Unit
) {
    val colors = LocalFreedomColors.current
    val options = if (isFolderView) listOf(2, 3, 4) else listOf(1, 2, 3, 4)
    var selectedCount by remember { mutableStateOf(currentCount) }
    var folderOnly by remember { mutableStateOf(initialFolderOnly) }

    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = if (isFolderView) "Folder column count" else "Video column count",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        options.forEach { count ->
            val label = if (count == (if (isFolderView) 3 else 2)) "$count columns (Default)" else "$count columns"
            RadioRowV2(label, selectedCount == count) { selectedCount = count }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant.copy(alpha = 0.45f)))
        Spacer(modifier = Modifier.height(10.dp))

        CheckboxRowV2(
            label = if (isFolderView) "Apply to all folders too" else "Use for this folder only",
            checked = folderOnly,
            onCheckedChange = { folderOnly = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        ModalActionButtonsV2(
            onCancel = onDismiss,
            onConfirm = { onApply(selectedCount, folderOnly) },
            confirmText = "Done"
        )
    }
}

/**
 * Confirmation dialog for item deletion.
 */
