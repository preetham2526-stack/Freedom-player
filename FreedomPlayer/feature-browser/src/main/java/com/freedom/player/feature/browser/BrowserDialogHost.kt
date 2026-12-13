package com.freedom.player.feature.browser

import android.content.Context
import android.os.Environment
import android.widget.Toast
import androidx.compose.runtime.*
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.FolderSortPref
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.ResumePreference
import com.freedom.player.core.data.WatchState
import com.freedom.player.core.ui.FreedomColors
import com.freedom.player.core.ui.components.ColorPickerPreviewMode
import com.freedom.player.core.ui.components.MaterialColorPickerDialog
import com.freedom.player.core.ui.components.MorpheThemePaletteDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * State holder for all modal dialogs in BrowserScreenV2.
 */
@Stable
internal class BrowserDialogsState {
    var showSortDialog by mutableStateOf(false)
    var showViewTypeDialog by mutableStateOf(false)
    var showColumnCountDialog by mutableStateOf(false)
    var showGroupByDialog by mutableStateOf(false)
    var showDeleteConfirm by mutableStateOf(false)
    var showRenameDialog by mutableStateOf(false)
    var showBatchRenameDialog by mutableStateOf(false)
    var showPropertiesDialog by mutableStateOf(false)
    var showFolderPickerDialog by mutableStateOf(false)
    var isMoveOperation by mutableStateOf(false)
    var showAllFilesPermissionDialog by mutableStateOf(false)
    var pendingActionAfterPermission by mutableStateOf<(() -> Unit)?>(null)
    var showFolderColorDialog by mutableStateOf(false)
    var showBadgeColorDialog by mutableStateOf(false)
    var showMarkAsDialog by mutableStateOf(false)
    var showThemePicker by mutableStateOf(false)
    var showEqualizer by mutableStateOf(false)
    var showNetworkStream by mutableStateOf(false)
    var showHelp by mutableStateOf(false)
    var showFCast by mutableStateOf(false)

    fun hasAnyActiveDialog(): Boolean {
        return showSortDialog ||
            showViewTypeDialog ||
            showColumnCountDialog ||
            showGroupByDialog ||
            showDeleteConfirm ||
            showRenameDialog ||
            showBatchRenameDialog ||
            showPropertiesDialog ||
            showFolderPickerDialog ||
            showAllFilesPermissionDialog ||
            showFolderColorDialog ||
            showBadgeColorDialog ||
            showMarkAsDialog ||
            showThemePicker ||
            showEqualizer ||
            showNetworkStream ||
            showHelp ||
            showFCast
    }
}

/**
 * State holder for floating copy/move operations.
 */
@Stable
internal class BrowserCopyMoveState {
    var copyJob by mutableStateOf<Job?>(null)
    var isCopyingInProgress by mutableStateOf(false)
    var isCopyMinimized by mutableStateOf(false)
    var copyTitle by mutableStateOf("")
    var copyCurrentFileName by mutableStateOf("")
    var copyItemIndex by mutableIntStateOf(0)
    var copyTotalItems by mutableIntStateOf(0)
    var copyBytesCopied by mutableStateOf(0L)
    var copyTotalBytes by mutableStateOf(0L)
}

/**
 * Host component rendering all 17 modal dialogs for BrowserScreenV2.
 */
@Composable
internal fun BrowserDialogHost(
    dialogsState: BrowserDialogsState,
    copyMoveState: BrowserCopyMoveState,
    currentFolderId: String?,
    currentFolderRelativePath: String,
    displayFolders: List<MediaFolder>,
    folderVideos: List<MediaFile>,
    selectedFolderIds: Set<String>,
    selectedVideoIds: Set<Long>,
    onClearSelection: () -> Unit,
    folderSortMode: SortMode,
    folderSortAscending: Boolean,
    activeVideoSortMode: SortMode,
    activeVideoSortAscending: Boolean,
    isCurrentFolderCustomSort: Boolean,
    isListView: Boolean,
    isCurrentFolderCustomViewType: Boolean,
    folderColumnCount: Int,
    activeVideoColumnCount: Int,
    isCurrentFolderCustomColumnCount: Boolean,
    folderGroupByOption: String,
    folderGroupByAscending: Boolean,
    activeVideoGroupByOption: String,
    activeVideoGroupByAscending: Boolean,
    isCurrentFolderCustomGroup: Boolean,
    appSettings: AppSettings,
    colors: FreedomColors,
    libraryStore: MediaLibraryStore,
    repo: MediaStoreRepository,
    context: Context,
    scope: CoroutineScope,
    onRefresh: () -> Unit,
    onSettingsUpdated: ((AppSettings) -> Unit)?,
    onPlayVideo: (title: String, path: String?, mediaId: Long, dateModifiedMs: Long, isPortrait: Boolean) -> Unit,
    onUpdateAppSettings: (AppSettings) -> Unit,
    onUpdateFolderSort: (String, Boolean) -> Unit,
    onUpdateGlobalVideoSort: (String, Boolean) -> Unit,
    onUpdatePerFolderSortMap: (Map<String, FolderSortPref>) -> Unit,
    onUpdateFolderViewType: (Boolean) -> Unit,
    onUpdateGlobalVideoViewType: (Boolean) -> Unit,
    onUpdatePerFolderViewTypeMap: (Map<String, Boolean>) -> Unit,
    onUpdateFolderColumnCount: (Int) -> Unit,
    onUpdateGlobalVideoColumnCount: (Int) -> Unit,
    onUpdatePerFolderColumnCountMap: (Map<String, Int>) -> Unit,
    onUpdateFolderGroupBy: (String, Boolean) -> Unit,
    onUpdateGlobalVideoGroupBy: (String, Boolean) -> Unit,
    watchStates: Map<String, WatchState>,
    unplayedCounts: Map<String, Int>,
    onUpdateWatchStates: (Map<String, WatchState>) -> Unit,
    onUpdateUnplayedCounts: (Map<String, Int>) -> Unit
) {
    with(dialogsState) {
        with(copyMoveState) {
        // Sort Dialog
        if (showSortDialog) {
            val isFolderView = currentFolderId == null
            SortDialogV2(
                isFolderView = isFolderView,
                sortMode = if (isFolderView) folderSortMode else activeVideoSortMode,
                sortAscending = if (isFolderView) folderSortAscending else activeVideoSortAscending,
                initialApplyToAll = if (isFolderView) false else !isCurrentFolderCustomSort,
                onDismiss = { showSortDialog = false },
                onApply = { mode, asc, applyToAll ->
                    showSortDialog = false
                    if (isFolderView) {
                        onUpdateFolderSort(mode.name, asc)
                        scope.launch {
                            libraryStore.saveFolderSort(mode.name, asc)
                            if (applyToAll) {
                                onUpdateGlobalVideoSort(mode.name, asc)
                                libraryStore.saveGlobalVideoSort(mode.name, asc)
                            }
                        }
                    } else {
                        val fid = currentFolderId
                        if (!applyToAll && fid != null) {
                            // Apply to this folder only
                            scope.launch {
                                libraryStore.savePerFolderSort(fid, mode.name, asc)
                                onUpdatePerFolderSortMap(libraryStore.getPerFolderSortMapSync())
                            }
                        } else {
                            // Apply to all folders
                            onUpdateGlobalVideoSort(mode.name, asc)
                            scope.launch {
                                libraryStore.saveGlobalVideoSort(mode.name, asc)
                                if (fid != null) {
                                    libraryStore.clearFolderSort(fid)
                                }
                                onUpdatePerFolderSortMap(libraryStore.getPerFolderSortMapSync())
                            }
                        }
                    }
                }
            )
        }

        // Change View Type Dialog
        if (showViewTypeDialog) {
            val isFolderView = currentFolderId == null
            ViewTypeDialogV2(
                isFolderView = isFolderView,
                currentIsList = isListView,
                initialFolderOnly = if (isFolderView) false else isCurrentFolderCustomViewType,
                onDismiss = { showViewTypeDialog = false },
                onApply = { isList, folderOnly ->
                    showViewTypeDialog = false
                    if (isFolderView) {
                        onUpdateFolderViewType(isList)
                        scope.launch {
                            libraryStore.saveFolderViewType(isList)
                            if (folderOnly) {
                                onUpdateGlobalVideoViewType(isList)
                                libraryStore.saveGlobalVideoViewType(isList)
                            }
                        }
                    } else {
                        val fid = currentFolderId
                        if (folderOnly && fid != null) {
                            // Use for this folder only
                            scope.launch {
                                libraryStore.savePerFolderViewType(fid, isList)
                                onUpdatePerFolderViewTypeMap(libraryStore.getPerFolderViewTypeMapSync())
                            }
                        } else {
                            // Apply to every folder
                            onUpdateGlobalVideoViewType(isList)
                            scope.launch {
                                libraryStore.saveGlobalVideoViewType(isList)
                                if (fid != null) {
                                    libraryStore.clearFolderViewType(fid)
                                }
                                onUpdatePerFolderViewTypeMap(libraryStore.getPerFolderViewTypeMapSync())
                            }
                        }
                    }
                }
            )
        }

        // Column Count Dialog (Option A - Fossify Style with "Use for this folder only" / "Apply to all folders too" tick box)
        if (showColumnCountDialog) {
            val isFolderView = currentFolderId == null
            val currentCount = if (isFolderView) folderColumnCount else activeVideoColumnCount
            val initFolderOnly = if (isFolderView) false else isCurrentFolderCustomColumnCount

            ColumnCountDialogV2(
                isFolderView = isFolderView,
                currentCount = currentCount,
                initialFolderOnly = initFolderOnly,
                onDismiss = { showColumnCountDialog = false },
                onApply = { count, folderOnly ->
                    showColumnCountDialog = false
                    val fid = currentFolderId
                    scope.launch(Dispatchers.IO) {
                        if (isFolderView) {
                            onUpdateFolderColumnCount(count)
                            libraryStore.saveFolderColumnCount(count)
                            if (folderOnly) {
                                // "Apply to all folders too" is ticked
                                onUpdateGlobalVideoColumnCount(count)
                                libraryStore.saveGlobalVideoColumnCount(count)
                                libraryStore.clearAllFolderColumnCountOverrides()
                                withContext(Dispatchers.Main) {
                                    onUpdatePerFolderColumnCountMap(emptyMap())
                                }
                            }
                        } else {
                            if (folderOnly && fid != null) {
                                // "Use for this folder only" is ticked
                                libraryStore.savePerFolderColumnCount(fid, count)
                            } else {
                                // "Use for this folder only" is NOT ticked: apply as global default for all folders
                                onUpdateGlobalVideoColumnCount(count)
                                libraryStore.saveGlobalVideoColumnCount(count)
                                if (fid != null) {
                                    libraryStore.clearFolderColumnCount(fid)
                                }
                            }
                            val updatedMap = libraryStore.getPerFolderColumnCountMapSync()
                            withContext(Dispatchers.Main) {
                                onUpdatePerFolderColumnCountMap(updatedMap)
                            }
                        }
                    }
                }
            )
        }

        // Group By Dialog (Option A - Fossify Style with "Use for this folder only" / "Apply to all folders too" tick box)
        if (showGroupByDialog) {
            val isFolderView = currentFolderId == null
            val currentGroup = if (isFolderView) folderGroupByOption else activeVideoGroupByOption
            val currentAsc = if (isFolderView) folderGroupByAscending else activeVideoGroupByAscending
            val initFolderOnly = if (isFolderView) false else isCurrentFolderCustomGroup

            GroupByDialogV2(
                isFolderView = isFolderView,
                currentGroup = currentGroup,
                currentAscending = currentAsc,
                initialFolderOnly = initFolderOnly,
                onDismiss = { showGroupByDialog = false },
                onConfirm = { opt, asc, folderOnly ->
                    showGroupByDialog = false
                    val fid = currentFolderId
                    scope.launch(Dispatchers.IO) {
                        if (isFolderView) {
                            onUpdateFolderGroupBy(opt, asc)
                            libraryStore.saveFolderGroupBy(opt, asc)
                            if (folderOnly) {
                                // "Apply to all folders too" is ticked
                                onUpdateGlobalVideoGroupBy(opt, asc)
                                libraryStore.saveGlobalVideoGroupBy(opt, asc)
                                libraryStore.clearAllFolderGroups()
                            }
                        } else {
                            if (folderOnly && fid != null) {
                                // "Use for this folder only" is ticked
                                libraryStore.savePerFolderGroup(fid, opt, asc)
                            } else {
                                // Apply to all folders
                                onUpdateGlobalVideoGroupBy(opt, asc)
                                libraryStore.saveGlobalVideoGroupBy(opt, asc)
                                if (fid != null) {
                                    libraryStore.clearFolderGroup(fid)
                                }
                            }
                        }
                        withContext(Dispatchers.Main) {
                            onRefresh()
                        }
                    }
                }
            )
        }

        // Delete Confirm Dialog
        if (showDeleteConfirm) {
            val selectedCount = if (currentFolderId == null) selectedFolderIds.size else selectedVideoIds.size
            DeleteConfirmDialogV2(
                count = selectedCount,
                onDismiss = { showDeleteConfirm = false },
                onConfirm = {
                    showDeleteConfirm = false
                    scope.launch(Dispatchers.IO) {
                        var deletedCount = 0
                        var failedCount = 0
                        if (currentFolderId == null) {
                            // Delete selected folders
                            val toDelete = displayFolders.filter { selectedFolderIds.contains(it.id) }
                            toDelete.forEach { folder ->
                                val vids = repo.getVideosInFolder(folder.id)
                                vids.forEach {
                                    val res = FileOperationHelper.deleteFile(context, it)
                                    if (res.isSuccess) deletedCount++ else failedCount++
                                }
                            }
                        } else {
                            // Delete selected videos
                            val toDelete = folderVideos.filter { selectedVideoIds.contains(it.id) }
                            toDelete.forEach {
                                val res = FileOperationHelper.deleteFile(context, it)
                                if (res.isSuccess) deletedCount++ else failedCount++
                            }
                        }
                        withContext(Dispatchers.Main) {
                            onClearSelection()
                            if (deletedCount > 0) onRefresh()
                            if (failedCount == 0 && deletedCount > 0) {
                                Toast.makeText(context, "Deleted $deletedCount item(s)", Toast.LENGTH_SHORT).show()
                            } else if (deletedCount > 0) {
                                Toast.makeText(context, "Deleted $deletedCount item(s), $failedCount failed", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Delete failed (permission required on Android 10+)", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            )
        }

        // Rename Dialog
        if (showRenameDialog) {
            val currentName = if (currentFolderId == null) {
                displayFolders.find { it.id == selectedFolderIds.firstOrNull() }?.name ?: ""
            } else {
                folderVideos.find { it.id == selectedVideoIds.firstOrNull() }?.name ?: ""
            }
            RenameDialogV2(
                currentName = currentName,
                onDismiss = { showRenameDialog = false },
                onRename = { newName ->
                    showRenameDialog = false
                    scope.launch(Dispatchers.IO) {
                        var success = false
                        var errorMsg: String? = null
                        if (currentFolderId == null) {
                            val folder = displayFolders.find { it.id == selectedFolderIds.firstOrNull() }
                            if (folder != null) {
                                if (folder.relativePath.isBlank() || folder.relativePath == "/" || folder.name == "Internal Storage") {
                                    errorMsg = "Cannot rename root storage directory"
                                } else {
                                    val volumes = repo.listStorageVolumes()
                                    val matchedVol = volumes.find { it.label == folder.storageLabel }
                                    val rootDir = if (matchedVol != null) repo.getVolumeRootDir(matchedVol) else Environment.getExternalStorageDirectory()
                                    val targetDir = File(rootDir, folder.relativePath)
                                    val res = FileOperationHelper.renameDirectory(targetDir, newName)
                                    success = res.isSuccess
                                    if (res.isFailure) errorMsg = res.exceptionOrNull()?.message
                                }
                            }
                        } else {
                            val video = folderVideos.find { it.id == selectedVideoIds.firstOrNull() }
                            if (video != null) {
                                val originalExt = video.name.substringAfterLast('.', "")
                                val finalNewName = if (originalExt.isNotEmpty() && !newName.contains('.')) {
                                    "$newName.$originalExt"
                                } else {
                                    newName
                                }
                                val res = FileOperationHelper.renameFile(context, video, finalNewName)
                                success = res.isSuccess
                                if (res.isFailure) errorMsg = res.exceptionOrNull()?.message
                            }
                        }
                        withContext(Dispatchers.Main) {
                            onClearSelection()
                            if (success) {
                                onRefresh()
                                Toast.makeText(context, "Renamed successfully", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, errorMsg ?: "Failed to rename", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            )
        }

        // Batch Rename Dialog (Fossify multi-item rename parity)
        if (showBatchRenameDialog) {
            val sampleName = if (currentFolderId == null) {
                displayFolders.find { it.id == selectedFolderIds.firstOrNull() }?.name ?: ""
            } else {
                folderVideos.find { it.id == selectedVideoIds.firstOrNull() }?.name ?: ""
            }
            val itemCount = if (currentFolderId == null) selectedFolderIds.size else selectedVideoIds.size

            BatchRenameDialogV2(
                itemCount = itemCount,
                sampleOriginalName = sampleName,
                onDismiss = { showBatchRenameDialog = false },
                onBatchRename = { valueToAdd, append ->
                    showBatchRenameDialog = false
                    scope.launch(Dispatchers.IO) {
                        var successCount = 0
                        if (currentFolderId == null) {
                            val selectedFolders = displayFolders.filter { selectedFolderIds.contains(it.id) }
                            val volumes = repo.listStorageVolumes()
                            for (folder in selectedFolders) {
                                if (folder.relativePath.isBlank() || folder.relativePath == "/" || folder.name == "Internal Storage") continue
                                val matchedVol = volumes.find { it.label == folder.storageLabel }
                                val rootDir = if (matchedVol != null) repo.getVolumeRootDir(matchedVol) else Environment.getExternalStorageDirectory()
                                val targetDir = File(rootDir, folder.relativePath)
                                val newFolderName = if (append) "${folder.name}$valueToAdd" else "$valueToAdd${folder.name}"
                                val res = FileOperationHelper.renameDirectory(targetDir, newFolderName)
                                if (res.isSuccess) successCount++
                            }
                        } else {
                            val selectedVids = folderVideos.filter { selectedVideoIds.contains(it.id) }
                            for (video in selectedVids) {
                                val dotAt = video.name.lastIndexOf('.')
                                val finalNewName = if (dotAt != -1) {
                                    val base = video.name.substring(0, dotAt)
                                    val ext = video.name.substring(dotAt)
                                    if (append) "$base$valueToAdd$ext" else "$valueToAdd${video.name}"
                                } else {
                                    if (append) "${video.name}$valueToAdd" else "$valueToAdd${video.name}"
                                }
                                val res = FileOperationHelper.renameFile(context, video, finalNewName)
                                if (res.isSuccess) successCount++
                            }
                        }
                        withContext(Dispatchers.Main) {
                            onClearSelection()
                            onRefresh()
                            Toast.makeText(context, "Renamed $successCount item(s)", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
        }

        // Properties Dialog (Supports both single item and multi-selection aggregate)
        if (showPropertiesDialog) {
            if (currentFolderId == null) {
                if (selectedFolderIds.size > 1) {
                    val sel = displayFolders.filter { selectedFolderIds.contains(it.id) }
                    val totalVids = sel.sumOf { it.videoCount }
                    PropertiesDialogV2(
                        title = "Folder Properties (${sel.size} items)",
                        name = "${sel.size} folders selected",
                        path = "Multiple storage locations",
                        sizeBytes = 0L,
                        detailLabel = "Total Videos",
                        detailValue = "$totalVids",
                        dateMs = 0L,
                        onDismiss = { showPropertiesDialog = false }
                    )
                } else {
                    val folder = displayFolders.find { it.id == selectedFolderIds.firstOrNull() }
                    PropertiesDialogV2(
                        title = "Folder Properties",
                        name = folder?.name ?: "",
                        path = folder?.relativePath ?: "",
                        sizeBytes = 0L,
                        detailLabel = "Videos",
                        detailValue = "${folder?.videoCount ?: 0}",
                        dateMs = 0L,
                        onDismiss = { showPropertiesDialog = false }
                    )
                }
            } else {
                if (selectedVideoIds.size > 1) {
                    val sel = folderVideos.filter { selectedVideoIds.contains(it.id) }
                    val totalBytes = sel.sumOf { it.sizeBytes }
                    val totalDuration = sel.sumOf { it.durationMillis }
                    val latestModified = sel.maxOfOrNull { it.dateModifiedMs } ?: 0L
                    PropertiesDialogV2(
                        title = "Video Properties (${sel.size} items)",
                        name = "${sel.size} videos selected",
                        path = currentFolderRelativePath.ifBlank { "Current folder" },
                        sizeBytes = totalBytes,
                        detailLabel = "Total Duration",
                        detailValue = formatDuration(totalDuration),
                        dateMs = latestModified,
                        onDismiss = { showPropertiesDialog = false }
                    )
                } else {
                    val video = folderVideos.find { it.id == selectedVideoIds.firstOrNull() }
                    PropertiesDialogV2(
                        title = "Video Properties",
                        name = video?.name ?: "",
                        path = video?.path ?: "",
                        sizeBytes = video?.sizeBytes ?: 0L,
                        detailLabel = "Duration",
                        detailValue = formatDuration(video?.durationMillis ?: 0L),
                        dateMs = video?.dateModifiedMs ?: 0L,
                        onDismiss = { showPropertiesDialog = false }
                    )
                }
            }
        }

        // Copy To / Move To Bottom Sheet (Option A - Fossify Style)
        if (showFolderPickerDialog) {
            FolderPickerBottomSheetV2(
                repo = repo,
                title = if (isMoveOperation) "Move to folder" else "Copy to folder",
                confirmButtonText = if (isMoveOperation) "Move Here" else "Copy Here",
                onDismiss = { showFolderPickerDialog = false },
                onSelectDestination = { targetDir, targetVolumeName ->
                    showFolderPickerDialog = false
                    copyJob = scope.launch(Dispatchers.IO) {
                        data class OperationItem(val file: MediaFile, val destSubDir: java.io.File, val destRelPath: String)
                        val itemsToProcess = mutableListOf<OperationItem>()

                        val matchedVol = repo.listStorageVolumes().firstOrNull { it.volumeName == targetVolumeName }
                        val volRoot = matchedVol?.let { repo.getVolumeRootDir(it) } ?: Environment.getExternalStorageDirectory()
                        val baseDestRelPath = FileOperationHelper.getRelativePathForDir(targetDir, volRoot)

                        if (currentFolderId == null) {
                            // Folders are selected! Preserve folder hierarchy inside target directory
                            val selFolders = displayFolders.filter { selectedFolderIds.contains(it.id) }
                            for (f in selFolders) {
                                val folderDestDir = java.io.File(targetDir, f.name)
                                val folderRelPath = if (baseDestRelPath.isBlank()) "${f.name}/" else "${baseDestRelPath.trimEnd('/')}/${f.name}/"
                                val vids = repo.getVideosInFolder(f.id)
                                for (v in vids) {
                                    itemsToProcess.add(OperationItem(v, folderDestDir, folderRelPath))
                                }
                            }
                        } else {
                            // Individual videos are selected inside a folder
                            val selVideos = folderVideos.filter { selectedVideoIds.contains(it.id) }
                            for (v in selVideos) {
                                itemsToProcess.add(OperationItem(v, targetDir, baseDestRelPath))
                            }
                        }

                        if (itemsToProcess.isEmpty()) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "No videos selected to ${if (isMoveOperation) "move" else "copy"}", Toast.LENGTH_SHORT).show()
                            }
                            return@launch
                        }

                        val actionName = if (isMoveOperation) "Moving" else "Copying"
                        withContext(Dispatchers.Main) {
                            copyTitle = "$actionName ${itemsToProcess.size} item(s)"
                            copyTotalItems = itemsToProcess.size
                            copyTotalBytes = itemsToProcess.sumOf { maxOf(1L, it.file.sizeBytes) }
                            copyBytesCopied = 0L
                            copyItemIndex = 0
                            isCopyingInProgress = true
                            isCopyMinimized = false
                        }

                        var overallCopiedBeforeThis = 0L
                        var errorOccurred = false

                        for ((idx, item) in itemsToProcess.withIndex()) {
                            withContext(Dispatchers.Main) {
                                copyItemIndex = idx + 1
                                copyCurrentFileName = item.file.name
                            }
                            val fileSize = maxOf(1L, item.file.sizeBytes)
                            val res = if (isMoveOperation) {
                                FileOperationHelper.moveFileWithProgress(context, item.file, item.destSubDir, item.destRelPath, targetVolumeName) { copied, _ ->
                                    copyBytesCopied = overallCopiedBeforeThis + copied
                                }
                            } else {
                                FileOperationHelper.copyFileWithProgress(context, item.file, item.destSubDir, item.destRelPath, targetVolumeName) { copied, _ ->
                                    copyBytesCopied = overallCopiedBeforeThis + copied
                                }
                            }
                            if (res.isFailure) {
                                errorOccurred = true
                                break
                            }
                            overallCopiedBeforeThis += fileSize
                            copyBytesCopied = overallCopiedBeforeThis
                        }

                        withContext(Dispatchers.Main) {
                            isCopyingInProgress = false
                            onClearSelection()
                            onRefresh()
                            val finishedAction = if (isMoveOperation) "Moved" else "Copied"
                            if (errorOccurred) {
                                Toast.makeText(context, "Failed to complete $finishedAction operation", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "$finishedAction ${itemsToProcess.size} items to ${targetDir.name}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            )
        }

        // All Files Access Permission Dialog
        if (showAllFilesPermissionDialog) {
            AllFilesPermissionDialog(
                onDismiss = {
                    showAllFilesPermissionDialog = false
                    pendingActionAfterPermission = null
                },
                onGrant = {
                    StoragePermissionHelper.openAllFilesAccessSettings(context)
                }
            )
        }

        // Material 3 Folder Color Dialog
        if (showFolderColorDialog) {
            MaterialColorPickerDialog(
                title = "Folder Color",
                subtitle = "Choose an eye-friendly, balanced tone for folders.",
                initialHex = appSettings.customFolderColorHex,
                defaultColor = colors.folderColor,
                previewMode = ColorPickerPreviewMode.FOLDER,
                onColorSelected = { hex ->
                    showFolderColorDialog = false
                    scope.launch(Dispatchers.IO) {
                        libraryStore.saveCustomFolderColor(hex)
                        val updated = libraryStore.getAppSettings()
                        withContext(Dispatchers.Main) {
                            onUpdateAppSettings(updated)
                        }
                    }
                },
                onDismiss = { showFolderColorDialog = false }
            )
        }

        // Material 3 Badge Color Dialog
        if (showBadgeColorDialog) {
            MaterialColorPickerDialog(
                title = "Badge Color",
                subtitle = "Choose a color for folder counts and NEW video badges.",
                initialHex = appSettings.customBadgeColorHex,
                defaultColor = colors.accent,
                previewMode = ColorPickerPreviewMode.ACCENT,
                onColorSelected = { hex ->
                    showBadgeColorDialog = false
                    scope.launch(Dispatchers.IO) {
                        libraryStore.saveCustomBadgeColor(hex)
                        val updated = libraryStore.getAppSettings()
                        withContext(Dispatchers.Main) {
                            onUpdateAppSettings(updated)
                        }
                    }
                },
                onDismiss = { showBadgeColorDialog = false }
            )
        }

        // Mark As... Dialog
        if (showMarkAsDialog) {
            MarkAsDialogV2(
                onDismiss = { showMarkAsDialog = false },
                onApply = { mode ->
                    showMarkAsDialog = false
                    val selFolderIds = selectedFolderIds
                    val selVideoIds = selectedVideoIds
                    val isFolderView = currentFolderId == null

                    // 1. Optimistic UI updates (0ms badge and status reflection)
                    if (isFolderView) {
                        val updated = unplayedCounts.toMutableMap()
                        selFolderIds.forEach { fid ->
                            if (mode == MarkAsOption.Finished) {
                                updated[fid] = 0
                            } else if (mode == MarkAsOption.New || mode == MarkAsOption.None) {
                                val total = displayFolders.find { it.id == fid }?.videoCount ?: 0
                                updated[fid] = total
                            }
                        }
                        onUpdateUnplayedCounts(updated)
                        libraryStore.saveFastUnplayedCounts(updated)
                    } else {
                        val updatedWStates = watchStates.toMutableMap()
                        val vids = folderVideos.filter { selVideoIds.contains(it.id) }
                        vids.forEach { v ->
                            when (mode) {
                                MarkAsOption.Finished -> {
                                    val ws = updatedWStates[v.path]
                                    updatedWStates[v.path] = WatchState(
                                        positionMs = v.durationMillis,
                                        durationMs = v.durationMillis,
                                        isFinished = true,
                                        lastPlayedAtMs = System.currentTimeMillis(),
                                        resumePreference = ws?.resumePreference ?: ResumePreference.ALWAYS_ASK
                                    )
                                }
                                MarkAsOption.New -> {
                                    val ws = updatedWStates[v.path]
                                    updatedWStates[v.path] = WatchState(
                                        positionMs = 0L,
                                        durationMs = v.durationMillis,
                                        isFinished = false,
                                        lastPlayedAtMs = 0L,
                                        resumePreference = ws?.resumePreference ?: ResumePreference.ALWAYS_ASK
                                    )
                                }
                                MarkAsOption.None -> {
                                    updatedWStates.remove(v.path)
                                }
                                MarkAsOption.LastPlayed -> {
                                    val ws = updatedWStates[v.path]
                                    updatedWStates[v.path] = WatchState(
                                        positionMs = ws?.positionMs ?: 0L,
                                        durationMs = v.durationMillis,
                                        isFinished = ws?.isFinished ?: false,
                                        lastPlayedAtMs = System.currentTimeMillis(),
                                        resumePreference = ws?.resumePreference ?: ResumePreference.ALWAYS_ASK
                                    )
                                }
                            }
                        }
                        onUpdateWatchStates(updatedWStates)

                        // Also update folder unplayed count optimistically
                        currentFolderId?.let { fid ->
                            val unplayed = folderVideos.count { v ->
                                val ws = updatedWStates[v.path]
                                ws == null || (!ws.isFinished && ws.positionMs == 0L)
                            }
                            val updated = unplayedCounts.toMutableMap()
                            updated[fid] = unplayed
                            onUpdateUnplayedCounts(updated)
                            libraryStore.saveFastUnplayedCounts(updated)
                        }
                    }

                    // Immediately clear selection mode so UI snaps back with 0ms delay
                    onClearSelection()

                    // 2. Batch write to DataStore in single atomic background transaction
                    scope.launch(Dispatchers.IO) {
                        val videosToUpdate = if (isFolderView) {
                            val selFolders = displayFolders.filter { selFolderIds.contains(it.id) }
                            selFolders.flatMap { repo.getVideosInFolder(it.id) }
                        } else {
                            folderVideos.filter { selVideoIds.contains(it.id) }
                        }

                        if (mode == MarkAsOption.Finished || mode == MarkAsOption.New) {
                            val allExisting = libraryStore.getAllWatchStates()
                            val batchUpdates = mutableMapOf<String, WatchState>()
                            val now = System.currentTimeMillis()
                            videosToUpdate.forEach { video ->
                                val ws = allExisting[video.path]
                                val pos = if (mode == MarkAsOption.Finished) video.durationMillis else 0L
                                val finished = mode == MarkAsOption.Finished
                                val playedAt = if (mode == MarkAsOption.New) 0L else now
                                batchUpdates[video.path] = WatchState(
                                    positionMs = pos,
                                    durationMs = video.durationMillis,
                                    isFinished = finished,
                                    lastPlayedAtMs = playedAt,
                                    resumePreference = ws?.resumePreference ?: ResumePreference.ALWAYS_ASK
                                )
                            }
                            libraryStore.setWatchStatesBatch(batchUpdates)
                        } else if (mode == MarkAsOption.None) {
                            libraryStore.deleteWatchStatesBatch(videosToUpdate.map { it.path })
                        } else if (mode == MarkAsOption.LastPlayed) {
                            videosToUpdate.firstOrNull()?.let { targetVid ->
                                val allExisting = libraryStore.getAllWatchStates()
                                val ws = allExisting[targetVid.path]
                                val now = System.currentTimeMillis()
                                libraryStore.setWatchState(
                                    targetVid.path,
                                    WatchState(
                                        positionMs = ws?.positionMs ?: 0L,
                                        durationMs = targetVid.durationMillis,
                                        isFinished = ws?.isFinished ?: false,
                                        lastPlayedAtMs = now,
                                        resumePreference = ws?.resumePreference ?: ResumePreference.ALWAYS_ASK
                                    )
                                )
                                libraryStore.setLastPlayed(targetVid.path, targetVid.name)
                            }
                        }

                        withContext(Dispatchers.Main) {
                            onRefresh()
                            Toast.makeText(context, "Watch state updated", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
        }

        // Theme Picker Dialog (Unified M3E Palette from core-ui)
        if (showThemePicker) {
            MorpheThemePaletteDialog(
                selectedThemeKey = appSettings.appTheme,
                onDismiss = { showThemePicker = false },
                onSelectTheme = { themeKey ->
                    showThemePicker = false
                    scope.launch(Dispatchers.IO) {
                        val updated = appSettings.copy(appTheme = themeKey)
                        libraryStore.saveAppSettings(updated)
                        withContext(Dispatchers.Main) {
                            onUpdateAppSettings(updated)
                            onSettingsUpdated?.invoke(updated)
                        }
                    }
                }
            )
        }

        // Equalizer Dialog
        if (showEqualizer) {
            EqualizerDialogV2(
                libraryStore = libraryStore,
                onDismiss = { showEqualizer = false }
            )
        }

        // Network Stream Dialog
        if (showNetworkStream) {
            NetworkStreamDialogV2(
                onDismiss = { showNetworkStream = false },
                onPlayStream = { url ->
                    if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed() &&
                        com.freedom.player.core.network.NetworkPrivacyGate.isRemoteUri(url)
                    ) {
                        android.widget.Toast.makeText(
                            context,
                            "Blocked: Privacy Mode is active 🔒",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        showNetworkStream = false
                    } else {
                        showNetworkStream = false
                        onPlayVideo("Network Stream", url, -1L, 0L, false)
                    }
                }
            )
        }

        // Help Dialog
        if (showHelp) {
            HelpDialogV2(onDismiss = { showHelp = false })
        }

        // FCast Dialog
        if (showFCast) {
            val livePrivacyMode by com.freedom.player.core.network.NetworkPrivacyGate.isPrivacyMode.collectAsState()
            FCastReceiverDialog(
                privacyMode = livePrivacyMode,
                receiverEnabled = appSettings.fcastReceiverEnabled,
                backgroundListenEnabled = appSettings.fcastReceiverBackground,
                deviceName = appSettings.fcastDeviceName,
                onToggleReceiverEnabled = { enabled ->
                    val updated = appSettings.copy(fcastReceiverEnabled = enabled)
                    onUpdateAppSettings(updated)
                    onSettingsUpdated?.invoke(updated)
                },
                onToggleBackgroundListen = { enabled ->
                    val updated = appSettings.copy(fcastReceiverBackground = enabled)
                    onUpdateAppSettings(updated)
                    onSettingsUpdated?.invoke(updated)
                },
                onUpdateDeviceName = { newName ->
                    val updated = appSettings.copy(fcastDeviceName = newName)
                    onUpdateAppSettings(updated)
                    onSettingsUpdated?.invoke(updated)
                },
                onDismiss = { showFCast = false }
            )
        }


        }
    }
}
