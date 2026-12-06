package com.freedom.player.feature.browser

import android.content.Context
import java.io.File

/**
 * File Operations Architecture Coordinator & Backward-Compatibility Facade:
 * Monolithic 430 LOC God Object successfully partitioned into 2 focused domain engines:
 * 1. [FileScannerHelper.kt] (MediaScanner sync, companion subtitles, target collision avoidance, path & format helpers)
 * 2. [FileMutationEngine.kt] (Atomic file/folder delete, rename, folder creation, stream copy with cancellation, cross-volume move)
 */
object FileOperationHelper {

    suspend fun scanFilesSuspend(context: Context, paths: List<String>) =
        FileScannerHelper.scanFilesSuspend(context, paths)

    fun getNonCollidingTargetFile(destDir: File, originalName: String): File =
        FileScannerHelper.getNonCollidingTargetFile(destDir, originalName)

    fun storageTypeLabel(absolutePath: String): String =
        FileScannerHelper.storageTypeLabel(absolutePath)

    fun getRelativePathForDir(dir: File, volumeRoot: File? = null): String =
        FileScannerHelper.getRelativePathForDir(dir, volumeRoot)

    fun getRelativePath(absolutePath: String, volumeRoot: File? = null): String =
        FileScannerHelper.getRelativePath(absolutePath, volumeRoot)

    fun getFileNameWithoutExtension(fileName: String): String =
        FileScannerHelper.getFileNameWithoutExtension(fileName)

    fun formatFileSize(sizeBytes: Long): String =
        FileScannerHelper.formatFileSize(sizeBytes)

    fun formatDuration(durationMillis: Long): String =
        FileScannerHelper.formatDuration(durationMillis)

    suspend fun deleteFile(context: Context, file: MediaFile): Result<Unit> =
        FileMutationEngine.deleteFile(context, file)

    suspend fun renameFile(context: Context, file: MediaFile, newName: String): Result<Unit> =
        FileMutationEngine.renameFile(context, file, newName)

    suspend fun renameFolder(
        context: Context,
        folder: MediaFolder,
        newName: String,
        filesInFolder: List<MediaFile>
    ): Result<Unit> =
        FileMutationEngine.renameFolder(context, folder, newName, filesInFolder)

    suspend fun copyFileWithProgress(
        context: Context,
        source: MediaFile,
        destDir: File,
        destRelativePath: String,
        destVolumeName: String? = null,
        onProgress: (bytesCopied: Long, totalBytes: Long) -> Unit
    ): Result<Unit> =
        FileMutationEngine.copyFileWithProgress(context, source, destDir, destRelativePath, destVolumeName, onProgress)

    suspend fun moveFileWithProgress(
        context: Context,
        source: MediaFile,
        destDir: File,
        destRelativePath: String,
        destVolumeName: String? = null,
        onProgress: (bytesCopied: Long, totalBytes: Long) -> Unit
    ): Result<Unit> =
        FileMutationEngine.moveFileWithProgress(context, source, destDir, destRelativePath, destVolumeName, onProgress)

    suspend fun createFolder(parentDir: File, folderName: String): Result<File> =
        FileMutationEngine.createFolder(parentDir, folderName)

    suspend fun renameDirectory(dir: File, newName: String): Result<File> =
        FileMutationEngine.renameDirectory(dir, newName)
}
