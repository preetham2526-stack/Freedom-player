package com.freedom.player.feature.browser

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object FileMutationEngine {

    suspend fun deleteFile(context: Context, file: MediaFile): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val srcFile = File(file.path)
            var deletedOnDisk = false
            if (srcFile.exists()) {
                deletedOnDisk = srcFile.delete()
            }
            val mediaStoreDeleted = runCatching {
                context.contentResolver.delete(file.uri, null, null)
            }.getOrDefault(0)

            // Rescan via MediaScannerConnection so the OS gallery & MediaStore removes the index
            android.media.MediaScannerConnection.scanFile(
                context,
                arrayOf(file.path),
                null,
                null
            )

            if (!deletedOnDisk && mediaStoreDeleted <= 0 && srcFile.exists()) {
                throw IllegalStateException("Delete failed for ${file.name}")
            }
        }
    }

    suspend fun renameFile(context: Context, file: MediaFile, newName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val srcFile = File(file.path)
            if (srcFile.exists()) {
                val targetFile = File(srcFile.parentFile, newName)
                if (targetFile.exists()) throw IllegalStateException("A file named $newName already exists")
                val renamed = srcFile.renameTo(targetFile)
                if (renamed) {
                    FileScannerHelper.scanFilesSuspend(context, listOf(srcFile.absolutePath, targetFile.absolutePath))
                    return@runCatching
                }
            }
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, newName)
            }
            val updated = context.contentResolver.update(file.uri, values, null, null)
            if (updated <= 0) throw IllegalStateException("Rename returned 0 rows affected")
        }
    }

    suspend fun renameFolder(
        context: Context,
        folder: MediaFolder,
        newName: String,
        filesInFolder: List<MediaFile>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val firstFile = filesInFolder.firstOrNull()
            val folderDir = firstFile?.let { File(it.path).parentFile }
            if (folderDir != null && folderDir.exists() && folderDir.name == folder.name) {
                val parentDir = folderDir.parentFile ?: throw IllegalStateException("Folder has no parent directory")
                val targetDir = File(parentDir, newName)
                if (targetDir.exists()) throw IllegalStateException("A folder with this name already exists")
                val renamed = folderDir.renameTo(targetDir)
                if (renamed) {
                    val pathsToScan = mutableListOf<String>()
                    targetDir.walkTopDown().filter { it.isFile }.forEach { pathsToScan.add(it.absolutePath) }
                    filesInFolder.forEach { pathsToScan.add(it.path) }
                    android.media.MediaScannerConnection.scanFile(
                        context,
                        pathsToScan.toTypedArray(),
                        null,
                        null
                    )
                    return@runCatching
                }
            }

            val oldRel = folder.relativePath
            val parentPath = if (oldRel.endsWith("${folder.name}/")) {
                oldRel.removeSuffix("${folder.name}/")
            } else if (oldRel.contains(folder.name)) {
                oldRel.substringBeforeLast(folder.name)
            } else {
                oldRel
            }
            val newRel = "$parentPath$newName/"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                filesInFolder.forEach { file ->
                    val values = ContentValues().apply {
                        put(MediaStore.Video.Media.RELATIVE_PATH, newRel)
                    }
                    context.contentResolver.update(file.uri, values, null, null)
                }
            } else {
                filesInFolder.forEach { file ->
                    val src = File(file.path)
                    val targetDir = File(src.parentFile?.parentFile, newName)
                    if (!targetDir.exists()) targetDir.mkdirs()
                    val target = File(targetDir, src.name)
                    src.renameTo(target)
                }
            }
            Unit
        }
    }

    suspend fun copyFileWithProgress(
        context: Context,
        source: MediaFile,
        destDir: File,
        destRelativePath: String,
        destVolumeName: String? = null,
        onProgress: (bytesCopied: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val totalBytes = if (source.sizeBytes > 0) source.sizeBytes else 1L

            // 1. Direct filesystem strategy: if destDir exists or can be created and is writable
            if (!destDir.exists()) destDir.mkdirs()
            val targetFile = File(destDir, source.name)

            if (targetFile.absolutePath == File(source.path).absolutePath) {
                // Source and destination are the exact same file
                onProgress(totalBytes, totalBytes)
                return@runCatching
            }

            val canWriteDirectly = runCatching {
                if (targetFile.exists()) true else targetFile.createNewFile()
            }.getOrDefault(false)

            if (canWriteDirectly) {
                var copied = 0L
                val inputStream = context.contentResolver.openInputStream(source.uri)
                    ?: if (File(source.path).exists()) FileInputStream(File(source.path)) else null

                inputStream?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(65536)
                        var read: Int
                        while (input.read(buffer).also { read = it } >= 0) {
                            if (!this@withContext.isActive) {
                                targetFile.delete()
                                throw kotlinx.coroutines.CancellationException("Copy canceled by user")
                            }
                            if (read > 0) {
                                output.write(buffer, 0, read)
                                copied += read
                                onProgress(copied, totalBytes)
                            }
                        }
                        output.flush()
                    }
                } ?: throw IllegalStateException("Failed to read source file: ${source.name}")

                // Synchronously notify MediaStore of the new file
                FileScannerHelper.scanFilesSuspend(context, listOf(targetFile.absolutePath))
                return@runCatching
            }

            // 2. MediaStore Scoped Storage strategy (fallback if direct write wasn't granted)
            val destValues = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, source.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/*")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && destRelativePath.isNotBlank()) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, destRelativePath)
                }
            }
            val destCollection = if (destVolumeName != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(destVolumeName)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val destUri = context.contentResolver.insert(
                destCollection, destValues
            ) ?: throw IllegalStateException("Failed to create destination entry")

            var copied = 0L

            context.contentResolver.openInputStream(source.uri)?.use { input ->
                context.contentResolver.openOutputStream(destUri)?.use { output ->
                    val buffer = ByteArray(65536) // 64KB buffer
                    var read: Int
                    while (input.read(buffer).also { read = it } >= 0) {
                        if (!this@withContext.isActive) {
                            context.contentResolver.delete(destUri, null, null)
                            throw kotlinx.coroutines.CancellationException("Copy canceled by user")
                        }
                        if (read > 0) {
                            output.write(buffer, 0, read)
                            copied += read
                            onProgress(copied, totalBytes)
                        }
                    }
                    output.flush()
                }
            } ?: throw IllegalStateException("Failed to read source file")
            Unit
        }
    }

    suspend fun moveFileWithProgress(
        context: Context,
        source: MediaFile,
        destDir: File,
        destRelativePath: String,
        destVolumeName: String? = null,
        onProgress: (bytesCopied: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val totalBytes = if (source.sizeBytes > 0) source.sizeBytes else 1L

            if (!destDir.exists()) destDir.mkdirs()
            val srcFile = File(source.path)
            if (!srcFile.exists()) {
                throw IllegalStateException("Source file does not exist: ${source.path}")
            }

            // Generate non-colliding target file if a file already exists in destDir
            val targetFile = FileScannerHelper.getNonCollidingTargetFile(destDir, source.name)

            if (srcFile.absolutePath == targetFile.absolutePath) {
                onProgress(totalBytes, totalBytes)
                return@runCatching
            }

            val companionSubtitles = FileScannerHelper.findCompanionSubtitles(srcFile)
            val movedSubtitleDestPaths = mutableListOf<String>()

            // 1. Direct atomic filesystem rename/move
            val renamed = runCatching { srcFile.renameTo(targetFile) }.getOrDefault(false)
            if (renamed && targetFile.exists()) {
                onProgress(totalBytes, totalBytes)

                // Move companion subtitles if any
                companionSubtitles.forEach { sub ->
                    val subDest = File(destDir, "${targetFile.nameWithoutExtension}.${sub.extension}")
                    if (sub.renameTo(subDest)) {
                        movedSubtitleDestPaths.add(subDest.absolutePath)
                    }
                }

                // Await MediaScanner synchronously to register new path and clean old path
                val pathsToScan = mutableListOf(srcFile.absolutePath, targetFile.absolutePath)
                companionSubtitles.forEach { pathsToScan.add(it.absolutePath) }
                pathsToScan.addAll(movedSubtitleDestPaths)

                FileScannerHelper.scanFilesSuspend(context, pathsToScan)
                return@runCatching
            }

            // 2. Cross-volume move fallback: stream copy and delete
            copyFileWithProgress(context, source, destDir, destRelativePath, destVolumeName, onProgress).getOrThrow()

            // Verify copied destination file exists and is not empty
            if (!targetFile.exists() || (source.sizeBytes > 0 && targetFile.length() == 0L)) {
                if (targetFile.exists()) targetFile.delete()
                throw IllegalStateException("Move verification failed: target file missing or empty")
            }

            // Copy companion subtitles
            companionSubtitles.forEach { sub ->
                val subDest = File(destDir, "${targetFile.nameWithoutExtension}.${sub.extension}")
                runCatching {
                    sub.copyTo(subDest, overwrite = true)
                    movedSubtitleDestPaths.add(subDest.absolutePath)
                    sub.delete()
                }
            }

            // Delete original source file directly from disk
            val srcDeleted = srcFile.delete()

            // Synchronously scan old and new paths
            val pathsToScan = mutableListOf(srcFile.absolutePath, targetFile.absolutePath)
            companionSubtitles.forEach { pathsToScan.add(it.absolutePath) }
            pathsToScan.addAll(movedSubtitleDestPaths)
            FileScannerHelper.scanFilesSuspend(context, pathsToScan)

            if (!srcDeleted && srcFile.exists()) {
                runCatching { context.contentResolver.delete(source.uri, null, null) }
            }
        }
    }

    suspend fun createFolder(parentDir: File, folderName: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val newDir = File(parentDir, folderName)
            if (!newDir.exists()) {
                val ok = newDir.mkdirs()
                if (!ok && !newDir.exists()) throw IllegalStateException("Could not create folder ${newDir.absolutePath}")
            }
            newDir
        }
    }

    suspend fun renameDirectory(dir: File, newName: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val parent = dir.parentFile ?: throw IllegalStateException("Directory has no parent")
            val target = File(parent, newName)
            if (target.exists()) throw IllegalStateException("Folder with name $newName already exists")
            val ok = dir.renameTo(target)
            if (!ok) throw IllegalStateException("Could not rename folder to $newName")
            target
        }
    }
}
