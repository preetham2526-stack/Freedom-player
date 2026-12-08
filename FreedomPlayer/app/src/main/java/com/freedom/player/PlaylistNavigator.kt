package com.freedom.player

import android.content.Context
import android.widget.Toast
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.ResumePreference
import com.freedom.player.core.data.WatchState
import com.freedom.player.core.data.isNetworkPath
import com.freedom.player.core.ui.components.LoopState
import com.freedom.player.feature.browser.MediaStoreRepository
import com.freedom.player.feature.browser.QuickSettingsState
import com.freedom.player.feature.browser.SortMode
import com.freedom.player.feature.browser.sortedByQuickSettings
import com.freedom.player.feature.player.MediaPlaybackService
import com.freedom.player.feature.player.MediaPlaylistBridge
import com.freedom.player.feature.player.MediaPlaylistItem
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File

/**
 * Handles playlist traversal, folder video discovery, auto-advance on playback completion,
 * and next/previous track navigation across app library and external files.
 */
class PlaylistNavigator(
    private val context: Context,
    private val mediaStore: MediaLibraryStore,
    private val mediaRepo: MediaStoreRepository,
    private val scope: CoroutineScope,
    private val onPlayVideo: (title: String, path: String, startInPortrait: Boolean, startInYouTubePortrait: Boolean, forcePlay: Boolean) -> Unit,
    private val onReturnToBrowser: () -> Unit
) : MediaPlaylistBridge {

    private val videoExtensions = setOf("mp4", "mkv", "webm", "avi", "mov", "flv", "ts", "m4v", "3gp", "wmv", "iso")
    private val naturalOrderRegex = Regex("(\\d+)|(\\D+)")

    private fun naturalOrderCompare(a: String, b: String): Int {
        val aTokens = naturalOrderRegex.findAll(a).map { it.value }.toList()
        val bTokens = naturalOrderRegex.findAll(b).map { it.value }.toList()
        val minSize = minOf(aTokens.size, bTokens.size)
        for (i in 0 until minSize) {
            val aToken = aTokens[i]
            val bToken = bTokens[i]
            val aNum = aToken.toLongOrNull()
            val bNum = bToken.toLongOrNull()
            if (aNum != null && bNum != null) {
                val cmp = aNum.compareTo(bNum)
                if (cmp != 0) return cmp
            } else {
                val cmp = aToken.compareTo(bToken, ignoreCase = true)
                if (cmp != 0) return cmp
            }
        }
        return aTokens.size.compareTo(bTokens.size)
    }

    override suspend fun getNextVideo(currentPath: String, loopState: LoopState): Pair<String, String>? {
        val queue = mediaStore.activePlayQueue
        if (queue != null && queue.items.isNotEmpty()) {
            val currentIndex = queue.items.indexOfFirst { it.path == currentPath }
            if (currentIndex >= 0) {
                return when {
                    currentIndex in 0 until queue.items.lastIndex -> queue.items[currentIndex + 1].let { it.title to it.path }
                    currentIndex == queue.items.lastIndex -> if (loopState == LoopState.PLAYLIST) queue.items.first().let { it.title to it.path } else null
                    else -> null
                }
            }
        }
        val videos = resolvePlaylistVideos(currentPath)
        if (videos.isEmpty()) return null
        val currentIndex = videos.indexOfFirst { it.second == currentPath }
        return when {
            currentIndex in 0 until videos.lastIndex -> videos[currentIndex + 1]
            currentIndex == videos.lastIndex -> if (loopState == LoopState.PLAYLIST) videos.first() else null
            videos.isNotEmpty() -> videos.first()
            else -> null
        }
    }

    override suspend fun getPreviousVideo(currentPath: String, loopState: LoopState): Pair<String, String>? {
        val queue = mediaStore.activePlayQueue
        if (queue != null && queue.items.isNotEmpty()) {
            val currentIndex = queue.items.indexOfFirst { it.path == currentPath }
            if (currentIndex >= 0) {
                return when {
                    currentIndex > 0 -> queue.items[currentIndex - 1].let { it.title to it.path }
                    currentIndex == 0 -> if (loopState == LoopState.PLAYLIST) queue.items.last().let { it.title to it.path } else null
                    else -> null
                }
            }
        }
        val videos = resolvePlaylistVideos(currentPath)
        if (videos.isEmpty()) return null
        val currentIndex = videos.indexOfFirst { it.second == currentPath }
        return when {
            currentIndex > 0 -> videos[currentIndex - 1]
            currentIndex == 0 -> if (loopState == LoopState.PLAYLIST) videos.last() else null
            videos.isNotEmpty() -> videos.last()
            else -> null
        }
    }

    override suspend fun onVideoFinished(path: String, title: String, positionMs: Long, durationMs: Long) {
        persistCurrentState(path, title, positionMs, durationMs)
    }

    /**
     * Skips to the next video in the current folder or directory.
     */
    fun skipToNextVideo(
        currentPath: String,
        currentTitle: String,
        currentPositionMs: Long,
        durationMs: Long,
        inPortrait: Boolean = false,
        loopState: LoopState = MediaPlaybackService.currentLoopState,
        inYouTubePortrait: Boolean = false
    ) {
        scope.launch {
            persistCurrentState(currentPath, currentTitle, currentPositionMs, durationMs)

            val next = getNextVideo(currentPath, loopState)
            if (next != null) {
                onPlayVideo(next.first, next.second, inPortrait, inYouTubePortrait, false)
            } else {
                Toast.makeText(context, "End of playlist", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Skips to the previous video in the current folder, or rewinds to beginning if at the first video.
     */
    fun skipToPreviousVideo(
        currentPath: String,
        currentTitle: String,
        currentPositionMs: Long,
        durationMs: Long,
        inPortrait: Boolean = false,
        loopState: LoopState = MediaPlaybackService.currentLoopState,
        inYouTubePortrait: Boolean = false
    ) {
        scope.launch {
            persistCurrentState(currentPath, currentTitle, currentPositionMs, durationMs)

            val prev = getPreviousVideo(currentPath, loopState)
            if (prev != null) {
                onPlayVideo(prev.first, prev.second, inPortrait, inYouTubePortrait, false)
            } else {
                try {
                    MPVLib.command(arrayOf("seek", "0", "absolute+exact"))
                } catch (e: Exception) {
                    android.util.Log.w("PlaylistNavigator", "Failed to seek to 0", e)
                }
                Toast.makeText(context, "First video in playlist", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Skips explicitly to the next video in the physical folder on disk, bypassing any active playlist queue.
     */
    fun skipToNextFolderVideo(
        currentPath: String,
        currentTitle: String,
        currentPositionMs: Long,
        durationMs: Long,
        inPortrait: Boolean = false,
        loopState: LoopState = MediaPlaybackService.currentLoopState,
        inYouTubePortrait: Boolean = false
    ) {
        scope.launch {
            persistCurrentState(currentPath, currentTitle, currentPositionMs, durationMs)
            val videos = resolvePlaylistVideos(currentPath)
            if (videos.isNotEmpty()) {
                val currentIndex = videos.indexOfFirst { it.second == currentPath }
                val next = when {
                    currentIndex in 0 until videos.lastIndex -> videos[currentIndex + 1]
                    currentIndex == videos.lastIndex -> if (loopState == LoopState.PLAYLIST) videos.first() else null
                    else -> videos.first()
                }
                if (next != null) {
                    onPlayVideo(next.first, next.second, inPortrait, inYouTubePortrait, false)
                    return@launch
                }
            }
            Toast.makeText(context, "End of folder", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Skips explicitly to the previous video in the physical folder on disk, bypassing any active playlist queue.
     */
    fun skipToPreviousFolderVideo(
        currentPath: String,
        currentTitle: String,
        currentPositionMs: Long,
        durationMs: Long,
        inPortrait: Boolean = false,
        loopState: LoopState = MediaPlaybackService.currentLoopState,
        inYouTubePortrait: Boolean = false
    ) {
        scope.launch {
            persistCurrentState(currentPath, currentTitle, currentPositionMs, durationMs)
            val videos = resolvePlaylistVideos(currentPath)
            if (videos.isNotEmpty()) {
                val currentIndex = videos.indexOfFirst { it.second == currentPath }
                val prev = when {
                    currentIndex > 0 -> videos[currentIndex - 1]
                    currentIndex == 0 -> if (loopState == LoopState.PLAYLIST) videos.last() else null
                    else -> videos.last()
                }
                if (prev != null) {
                    onPlayVideo(prev.first, prev.second, inPortrait, inYouTubePortrait, false)
                    return@launch
                }
            }
            try {
                MPVLib.command(arrayOf("seek", "0", "absolute+exact"))
            } catch (e: Exception) {
                android.util.Log.w("PlaylistNavigator", "Failed to seek to 0", e)
            }
            Toast.makeText(context, "First video in folder", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Handles playback reaching the end of the video: auto-advances if autoPlayNext is enabled
     * or loopState is PLAYLIST, otherwise returns to the media browser.
     */
    fun playNextOrBack(
        finishedTitle: String,
        finishedPath: String,
        finalDurationMs: Long,
        inPortrait: Boolean = false,
        loopState: LoopState = MediaPlaybackService.currentLoopState,
        inYouTubePortrait: Boolean = false,
        preserveWatchHistory: Boolean = false
    ) {
        scope.launch {
            if (!preserveWatchHistory) {
                persistCurrentState(finishedPath, finishedTitle, finalDurationMs, finalDurationMs)
            }

            if (loopState == LoopState.SINGLE) {
                try {
                    MPVLib.command(arrayOf("seek", "0", "absolute+exact"))
                    MPVLib.command(arrayOf("set", "pause", "no"))
                } catch (e: Exception) {
                    android.util.Log.w("PlaylistNavigator", "Failed to replay single video", e)
                }
                return@launch
            }

            val latestSettings = mediaStore.getAppSettings()
            if (!latestSettings.autoPlayNext && loopState != LoopState.PLAYLIST) {
                onReturnToBrowser()
                return@launch
            }

            val next = getNextVideo(finishedPath, loopState)
            if (next != null) {
                onPlayVideo(next.first, next.second, inPortrait, inYouTubePortrait, false)
            } else {
                onReturnToBrowser()
            }
        }
    }

    private suspend fun persistCurrentState(
        currentPath: String,
        currentTitle: String,
        currentPositionMs: Long,
        durationMs: Long
    ) {
        if (isNetworkPath(currentPath)) return
        val existing = mediaStore.getWatchState(currentPath)
        val finished = durationMs > 0 && currentPositionMs >= durationMs - 1000L
        val isQuickExit = currentPositionMs < 5_000L && !finished
        val posToSave = if (isQuickExit && existing != null) existing.positionMs else (if (finished) 0L else currentPositionMs)
        val finishedToSave = if (isQuickExit && existing != null) existing.isFinished else finished
        val durationToSave = if (durationMs > 0L) durationMs else (existing?.durationMs ?: 0L)
        mediaStore.setWatchState(
            currentPath,
            WatchState(
                positionMs = posToSave,
                durationMs = durationToSave,
                isFinished = finishedToSave,
                lastPlayedAtMs = System.currentTimeMillis(),
                resumePreference = existing?.resumePreference ?: ResumePreference.ALWAYS_ASK
            )
        )
        mediaStore.setLastPlayed(currentPath, currentTitle)
    }

    override suspend fun getFolderVideos(currentPath: String): List<MediaPlaylistItem> {
        val folderId = mediaRepo.getFolderIdForPath(currentPath)
        return if (folderId != null) {
            val (sortModeStr, sortAsc) = mediaStore.getVideoSortForFolder(folderId)
            val sortMode = runCatching { SortMode.valueOf(sortModeStr) }.getOrDefault(SortMode.Title)
            val quickSettings = QuickSettingsState(sortMode = sortMode, sortAscending = sortAsc)
            mediaRepo.getVideosInFolder(folderId).sortedByQuickSettings(quickSettings).map { file ->
                MediaPlaylistItem(
                    title = file.name,
                    path = file.path,
                    durationMs = file.durationMillis,
                    sizeBytes = file.sizeBytes,
                    mediaId = file.id,
                    dateModifiedMs = file.dateModifiedMs
                )
            }
        } else {
            val parent = File(currentPath).parentFile
            if (parent != null && parent.isDirectory) {
                parent.listFiles { f -> f.isFile && videoExtensions.contains(f.extension.lowercase()) }
                    ?.sortedWith { f1, f2 -> naturalOrderCompare(f1.name, f2.name) }
                    ?.map { f ->
                        MediaPlaylistItem(
                            title = f.nameWithoutExtension,
                            path = f.absolutePath,
                            durationMs = 0L,
                            sizeBytes = f.length(),
                            mediaId = -1L,
                            dateModifiedMs = f.lastModified()
                        )
                    } ?: emptyList()
            } else emptyList()
        }
    }

    suspend fun resolvePlaylistVideos(currentPath: String): List<Pair<String, String>> {
        return getFolderVideos(currentPath).map { it.title to it.path }
    }
}
