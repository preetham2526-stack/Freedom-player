@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.freedom.player.feature.browser
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import com.freedom.player.core.ui.FreedomPalette
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.ui.LocalFreedomColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Fossify-inspired Sort Dialog.
 */

/**
 * File operation modal dialogs: Delete Confirm, Single Rename, Batch Rename, Properties.
 */
@Composable
internal fun DeleteConfirmDialogV2(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LocalFreedomColors.current
    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = "Delete items",
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(12.dp))

        val textMsg = if (count == 1) "Delete 1 selected item? This cannot be undone."
        else "Delete $count selected items? This cannot be undone."

        BasicText(
            text = textMsg,
            style = TextStyle(color = colors.textSecondary, fontSize = 14.sp, lineHeight = 18.sp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        ModalActionButtonsV2(
            onCancel = onDismiss,
            onConfirm = onConfirm,
            confirmText = "Delete",
            confirmColor = FreedomPalette.DangerRed
        )
    }
}

/**
 * Text input dialog for renaming single item.
 */
@Composable
internal fun RenameDialogV2(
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

    BaseModalV2(onDismiss = onDismiss) {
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

        ModalActionButtonsV2(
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
 * Fossify-style Batch Rename modal for multiple selected items.
 */
@Composable
internal fun BatchRenameDialogV2(
    itemCount: Int,
    sampleOriginalName: String,
    onDismiss: () -> Unit,
    onBatchRename: (valueToAdd: String, append: Boolean) -> Unit
) {
    val colors = LocalFreedomColors.current
    var valueToAdd by remember { mutableStateOf("") }
    var append by remember { mutableStateOf(true) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(120)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val samplePreview = remember(valueToAdd, append, sampleOriginalName) {
        if (valueToAdd.isBlank()) {
            sampleOriginalName
        } else {
            val dotAt = sampleOriginalName.lastIndexOf('.')
            if (dotAt != -1) {
                val base = sampleOriginalName.substring(0, dotAt)
                val ext = sampleOriginalName.substring(dotAt)
                if (append) "$base$valueToAdd$ext" else "$valueToAdd$sampleOriginalName"
            } else {
                if (append) "$sampleOriginalName$valueToAdd" else "$valueToAdd$sampleOriginalName"
            }
        }
    }

    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = "Rename ($itemCount items)",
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
                value = valueToAdd,
                onValueChange = { valueToAdd = it },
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
                        if (valueToAdd.isNotBlank()) onBatchRename(valueToAdd.trim(), append)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
            if (valueToAdd.isEmpty()) {
                BasicText(
                    text = "String to add",
                    style = TextStyle(color = colors.textSecondary.copy(alpha = 0.5f), fontSize = 14.5.sp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Live preview of sample file
        if (sampleOriginalName.isNotBlank()) {
            BasicText(
                text = "Preview: $samplePreview",
                style = TextStyle(color = colors.textSecondary, fontSize = 12.sp)
            )
            Spacer(modifier = Modifier.height(10.dp))
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }

        // Radio choices: Append vs Prepend (Fossify parity)
        RadioRowV2(
            label = "Append to filenames",
            selected = append,
            onClick = { append = true }
        )
        RadioRowV2(
            label = "Prepend to filenames",
            selected = !append,
            onClick = { append = false }
        )

        Spacer(modifier = Modifier.height(18.dp))

        ModalActionButtonsV2(
            onCancel = onDismiss,
            onConfirm = {
                keyboardController?.hide()
                if (valueToAdd.isNotBlank()) onBatchRename(valueToAdd.trim(), append)
            },
            confirmText = "Rename"
        )
    }
}

/**
 * Item Properties modal.
 */
@Composable
internal fun PropertiesDialogV2(
    title: String,
    name: String,
    path: String,
    sizeBytes: Long,
    detailLabel: String,
    detailValue: String,
    dateMs: Long,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val dateStr = if (dateMs > 0) SimpleDateFormat("MMM dd, yyyy  HH:mm", Locale.getDefault()).format(Date(dateMs)) else "Unknown"

    BaseModalV2(onDismiss = onDismiss) {
        BasicText(
            text = title,
            style = TextStyle(color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(14.dp))

        PropertyItemV2("Name", name)
        PropertyItemV2("Path", path)
        if (sizeBytes > 0) PropertyItemV2("Size", formatSize(sizeBytes))
        PropertyItemV2(detailLabel, detailValue)
        if (dateMs > 0) PropertyItemV2("Last modified", dateStr)

        Spacer(modifier = Modifier.height(18.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.accent.copy(alpha = 0.18f))
                    .clickable { onDismiss() }
                    .padding(horizontal = 20.dp, vertical = 9.dp)
            ) {
                BasicText(text = "Close", style = TextStyle(color = colors.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}


/**
 * Folder Picker Bottom Sheet for Copy to / Move to operations (Option A - Fossify Style).
 * - Slides up from bottom with dark translucent backdrop
 * - Storage volume tabs / chips (Internal Storage, SD Card, USB)
 * - Breadcrumbs path bar with one-tap Back/Up navigation
 * - Quick "+ New Folder" action
 * - Full-height scrollable folder list with Fossify folder icons
 * - Pinned bottom bar with "Cancel" and active "Copy Here / Move Here" button
 */
