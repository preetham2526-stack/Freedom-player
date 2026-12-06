package com.freedom.player.feature.browser

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.coroutines.resume

object FileScannerHelper {

    suspend fun scanFilesSuspend(context: Context, paths: List<String>) = withContext(Dispatchers.IO) {
        val validPaths = paths.filter { it.isNotBlank() }
        if (validPaths.isEmpty()) return@withContext

        withTimeoutOrNull(3500L) {
            suspendCancellableCoroutine<Unit> { cont ->
                var remaining = validPaths.size
                val lock = Any()
                android.media.MediaScannerConnection.scanFile(
                    context,
                    validPaths.toTypedArray(),
                    null
                ) { _, _ ->
                    synchronized(lock) {
                        remaining--
                        if (remaining <= 0 && cont.isActive) {
                            cont.resume(Unit)
                        }
                    }
                }
            }
        }
    }

    fun getNonCollidingTargetFile(destDir: File, originalName: String): File {
        val target = File(destDir, originalName)
        if (!target.exists()) return target

        val dotIndex = originalName.lastIndexOf('.')
        val baseName = if (dotIndex > 0) originalName.substring(0, dotIndex) else originalName
        val extension = if (dotIndex > 0) originalName.substring(dotIndex) else ""

        var counter = 1
        while (true) {
            val candidate = File(destDir, "$baseName ($counter)$extension")
            if (!candidate.exists()) return candidate
            counter++
        }
    }

    fun findCompanionSubtitles(videoFile: File): List<File> {
        val parent = videoFile.parentFile ?: return emptyList()
        val baseName = videoFile.nameWithoutExtension
        val extensions = listOf("srt", "vtt", "ass", "ssa", "sub", "smi")
        return extensions.mapNotNull { ext ->
            val candidate = File(parent, "$baseName.$ext")
            if (candidate.exists() && candidate.isFile) candidate else null
        }
    }

    /** Simple internal-vs-removable heuristic: is this path under the primary shared
     *  storage root, or on a different (SD card / USB) mount? Good enough for the
     *  Properties dialog's "Storage type" row — this app has no separate real detection
     *  of which physical volume a path lives on. */
    fun storageTypeLabel(absolutePath: String): String {
        val primaryRoot = Environment.getExternalStorageDirectory().absolutePath
        return if (absolutePath.startsWith(primaryRoot)) "Internal" else "SD Card"
    }

    fun getRelativePathForDir(dir: File, volumeRoot: File? = null): String {
        val root = volumeRoot ?: Environment.getExternalStorageDirectory()
        val rootPath = root.absolutePath.trimEnd('/')
        val dirPath = dir.absolutePath.trimEnd('/')
        if (dirPath == rootPath) return ""
        if (dirPath.startsWith(rootPath)) {
            val rel = dirPath.removePrefix(rootPath).removePrefix("/")
            return if (rel.isBlank()) "" else rel.trim('/') + "/"
        }
        // Fallback for secondary volumes or symlinked mounts
        val rel = dir.relativeToOrNull(root)?.path
        return if (rel.isNullOrBlank()) "" else rel.trim('/') + "/"
    }

    fun getRelativePath(absolutePath: String, volumeRoot: File? = null): String {
        val f = File(absolutePath)
        if (f.isDirectory) {
            return getRelativePathForDir(f, volumeRoot)
        }
        val parent = f.parentFile ?: return ""
        return getRelativePathForDir(parent, volumeRoot)
    }

    fun getFileNameWithoutExtension(fileName: String): String {
        return fileName.substringBeforeLast(".")
    }

    fun formatFileSize(sizeBytes: Long): String {
        return when {
            sizeBytes < 1024 -> "$sizeBytes B"
            sizeBytes < 1024 * 1024 -> "${sizeBytes / 1024} KB"
            sizeBytes < 1024L * 1024 * 1024 -> "${sizeBytes / (1024 * 1024)} MB"
            else -> String.format("%.1f GB", sizeBytes / (1024.0 * 1024 * 1024))
        }
    }

    fun formatDuration(durationMillis: Long): String {
        val totalSeconds = durationMillis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }
}
