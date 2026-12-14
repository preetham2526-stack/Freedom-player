package com.freedom.player.feature.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.util.LruCache
import com.freedom.player.core.playback.NativeThumbnailer
import com.freedom.player.core.playback.MpvChapter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * Frame-at-timestamp thumbnails for chapter/bookmark cards, Up Next feed, and the bookmark-creation
 * dialog.
 * Backed primarily by high-performance native FFmpeg decoders (NativeThumbnailer) supporting AV1, VP9,
 * HEVC, and MKV with zero codec missing errors, with MediaMetadataRetriever as fallback.
 * Cached in memory (1/16th max heap) for instant 60/120fps display.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
object FrameThumbnailer {

    private val chapterThumbnailDispatcher = Dispatchers.IO.limitedParallelism(1)
    private val scrubberThumbnailDispatcher = Dispatchers.IO.limitedParallelism(2)
    private val preloadScope = CoroutineScope(chapterThumbnailDispatcher + SupervisorJob())
    private var preloadJob: Job? = null

    private val memoryCache: LruCache<String, Bitmap> by lazy {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024 / 16).toInt()
        object : LruCache<String, Bitmap>(maxKb) {
            override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
        }
    }

    private val durationCache: LruCache<String, Long> by lazy {
        LruCache<String, Long>(500)
    }

    private val storyboardSheetCache: LruCache<String, Bitmap> by lazy {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024 / 32).toInt().coerceAtLeast(2048)
        object : LruCache<String, Bitmap>(maxKb) {
            override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
        }
    }

    fun getCachedBitmap(bookmarkId: String?, videoPath: String?, timeMs: Long): Bitmap? {
        val key = if (bookmarkId != null) "bm_$bookmarkId" else "${videoPath}_$timeMs"
        return memoryCache.get(key)
    }

    /**
     * Fast synchronously-available scrubber thumbnail from memory cache.
     * Uses 1-second bucketing to maximize cache hit rates during live drag gestures.
     */
    fun getScrubberThumbnail(videoPath: String?, timeMs: Long): Bitmap? {
        if (videoPath.isNullOrBlank()) return null
        val bucketedMs = (timeMs.coerceAtLeast(0L) / 1000L) * 1000L
        return memoryCache.get("${videoPath}_$bucketedMs")
    }

    /**
     * Asynchronously extracts or loads from disk/native decoders the scrubber thumbnail for timeMs.
     * Capped to 2 concurrent worker threads to guarantee MPV video/audio playback threads never stutter.
     */
    suspend fun loadScrubberThumbnail(
        context: Context,
        videoPath: String,
        timeMs: Long
    ): Bitmap? = withContext(scrubberThumbnailDispatcher) {
        if (videoPath.isBlank()) return@withContext null
        val bucketedMs = (timeMs.coerceAtLeast(0L) / 1000L) * 1000L
        frameAtInternal(videoPath, bucketedMs, context, exactFrame = false, writeToDisk = false)
    }

    fun preloadChapters(context: Context, videoPath: String, chapters: List<MpvChapter>) {
        preloadJob?.cancel()
        if (videoPath.isBlank() || chapters.isEmpty()) return
        val appContext = context.applicationContext
        preloadJob = preloadScope.launch {
            runCatching { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND) }
            // Clean up any stale dev254 15% thumbnails if present
            runCatching {
                File(appContext.cacheDir, "thumbnails_v3")
                    .listFiles { _, name -> name.startsWith("ch_") && !name.startsWith("ch_v4_") }
                    ?.forEach { it.delete() }
            }
            for (chapter in chapters) {
                val key = "${videoPath}_${chapter.timeMs}"
                if (memoryCache.get(key) != null) continue
                frameAt(videoPath, chapter.timeMs, appContext)
            }
        }
    }

    fun saveBookmarkThumbnail(context: Context, bookmarkId: String, bitmap: Bitmap) {
        val key = "bm_$bookmarkId"
        memoryCache.put(key, bitmap)
        val cacheDir = File(context.cacheDir, "thumbnails_v3").also { it.mkdirs() }
        val cacheFile = File(cacheDir, "$key.jpg")
        try {
            cacheFile.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
        } catch (e: Exception) {
            android.util.Log.w("FrameThumbnailer", "Failed to write bookmark thumbnail $key", e)
        }
    }

    suspend fun getBookmarkThumbnail(
        context: Context,
        bookmarkId: String,
        videoPath: String?,
        timeMs: Long
    ): Bitmap? = withContext(chapterThumbnailDispatcher) {
        val key = "bm_$bookmarkId"
        memoryCache.get(key)?.let { return@withContext it }

        val cacheFile = File(File(context.cacheDir, "thumbnails_v3"), "$key.jpg")
        if (cacheFile.exists() && cacheFile.length() > 0) {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
            val bmp = runCatching { BitmapFactory.decodeFile(cacheFile.absolutePath, opts) }.getOrNull()
            if (bmp != null) {
                memoryCache.put(key, bmp)
                return@withContext bmp
            }
        }

        if (videoPath != null) {
            frameAt(videoPath, timeMs, context)
        } else null
    }

    fun deleteBookmarkThumbnail(context: Context, bookmarkId: String) {
        val key = "bm_$bookmarkId"
        memoryCache.remove(key)
        runCatching {
            val cacheFile = File(File(context.cacheDir, "thumbnails_v3"), "$key.jpg")
            if (cacheFile.exists()) cacheFile.delete()
        }
    }

    suspend fun durationOf(videoPath: String): Long = withContext(Dispatchers.IO) {
        durationCache.get(videoPath)?.let { return@withContext it }
        val retriever = MediaMetadataRetriever()
        val dur = try {
            retriever.setDataSource(videoPath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            0L
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
        if (dur > 0L) {
            durationCache.put(videoPath, dur)
        }
        dur
    }

    fun formatDurationBadge(durationMs: Long): String {
        if (durationMs <= 0L) return "--:--"
        val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
        val seconds = totalSeconds % 60
        val minutes = (totalSeconds / 60) % 60
        val hours = totalSeconds / 3600
        return if (hours > 0) {
            String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    suspend fun thumbnailFor(
        context: Context,
        mediaId: Long,
        dateModifiedMs: Long,
        videoPath: String
    ): Bitmap? = withContext(Dispatchers.IO) {
        // 1. Check if ThumbnailEngine already cached it on disk in thumbnails_v3
        if (mediaId > 0) {
            val pct = 15
            val cacheKey = "${mediaId}_${dateModifiedMs}_p${pct}"
            memoryCache.get(cacheKey)?.let { return@withContext it }

            val cacheFile = File(File(context.cacheDir, "thumbnails_v3"), "$cacheKey.jpg")
            if (cacheFile.exists() && cacheFile.length() > 0) {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val bmp = runCatching { BitmapFactory.decodeFile(cacheFile.absolutePath, opts) }.getOrNull()
                if (bmp != null) {
                    memoryCache.put(cacheKey, bmp)
                    return@withContext bmp
                }
            }
        }

        // 2. Decode via native FFmpeg or retriever at 5s
        val frame = frameAt(videoPath, 5000L, context)
        if (frame != null && mediaId > 0) {
            // Save to thumbnails_v3 disk cache so browser screen also shares it!
            val pct = 15
            val cacheKey = "${mediaId}_${dateModifiedMs}_p${pct}"
            val cacheDir = File(context.cacheDir, "thumbnails_v3").also { it.mkdirs() }
            val cacheFile = File(cacheDir, "$cacheKey.jpg")
            try {
                cacheFile.outputStream().use { out ->
                    frame.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
            } catch (_: Exception) {}
        }
        frame
    }

    suspend fun frameAt(videoPath: String, timeMs: Long, context: Context? = null): Bitmap? = withContext(chapterThumbnailDispatcher) {
        frameAtInternal(videoPath, timeMs, context, exactFrame = false, writeToDisk = true)
    }

    private fun frameAtInternal(
        videoPath: String,
        timeMs: Long,
        context: Context? = null,
        exactFrame: Boolean = false,
        writeToDisk: Boolean = true
    ): Bitmap? {
        runCatching { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND) }
        val key = "${videoPath}_$timeMs"
        memoryCache.get(key)?.let { return it }

        // Fast disk cache check for chapter frames (v4 key prevents reading stale 15% dev254 frames)
        val diskCacheFile = if (writeToDisk) {
            context?.let { ctx ->
                val cacheDir = File(ctx.cacheDir, "thumbnails_v3").also { it.mkdirs() }
                val safeHash = (videoPath.hashCode().toLong() and 0xFFFFFFFFL).toString(16)
                File(cacheDir, "ch_v4_${safeHash}_$timeMs.jpg")
            }
        } else null

        if (diskCacheFile != null && diskCacheFile.exists() && diskCacheFile.length() > 0) {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
            val bmp = runCatching { BitmapFactory.decodeFile(diskCacheFile.absolutePath, opts) }.getOrNull()
            if (bmp != null) {
                memoryCache.put(key, bmp)
                return bmp
            }
        }

        // Tier 0: Privacy-gated YouTube chapter preview images & storyboard framesets
        val isHttpRemote = videoPath.startsWith("http://", ignoreCase = true) ||
            videoPath.startsWith("https://", ignoreCase = true)
        if (isHttpRemote && com.freedom.player.core.network.NetworkPrivacyGate.isPrivacyMode.value) {
            return null
        }
        val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(videoPath)
        if (ytSession != null) {
            val ytBmp = extractYouTubeThumbnailBlocking(ytSession, timeMs)
            if (ytBmp != null) {
                memoryCache.put(key, ytBmp)
                if (diskCacheFile != null) {
                    runCatching {
                        diskCacheFile.outputStream().use { out ->
                            ytBmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
                        }
                    }
                }
            }
            return ytBmp
        }

        // Tier 1: High-fidelity Native FFmpeg Thumbnailer (handles AV1, VP9, HEVC, MKV, WebM)
        // Direct local POSIX file paths only (FFmpeg cannot open Android content:// URIs directly)
        if (!videoPath.startsWith("content://") && NativeThumbnailer.isAvailable()) {
            val nativeThumb = try {
                val seekUs = maxOf(1L, timeMs) * 1000L
                NativeThumbnailer.extractFrame(
                    filePath = videoPath,
                    percent = 0.0f,
                    timeUs = seekUs,
                    width = 320,
                    height = 180,
                    exactFrame = exactFrame
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                android.util.Log.w("FrameThumbnailer", "Native frame extraction failed for $videoPath at ${timeMs}ms", e)
                null
            }
            if (nativeThumb != null) {
                memoryCache.put(key, nativeThumb)
                if (diskCacheFile != null) {
                    runCatching {
                        diskCacheFile.outputStream().use { out ->
                            nativeThumb.compress(Bitmap.CompressFormat.JPEG, 85, out)
                        }
                    }
                }
                return nativeThumb
            }
        }

        // Tier 2: MediaMetadataRetriever Fallback (handles Android content:// URIs and legacy formats)
        val retriever = MediaMetadataRetriever()
        val bitmap = try {
            if (videoPath.startsWith("content://") && context != null) {
                retriever.setDataSource(context, android.net.Uri.parse(videoPath))
            } else {
                retriever.setDataSource(videoPath)
            }
            val seekUs = maxOf(1L, timeMs) * 1000L
            val raw = if (!exactFrame) {
                retriever.getFrameAtTime(seekUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(seekUs, MediaMetadataRetriever.OPTION_CLOSEST)
            } else {
                retriever.getFrameAtTime(seekUs, MediaMetadataRetriever.OPTION_CLOSEST)
            }
            if (raw != null && (raw.width > 320 || raw.height > 180)) {
                val aspect = raw.width.toFloat() / raw.height.toFloat().coerceAtLeast(1f)
                val targetW: Int
                val targetH: Int
                if (aspect >= (16f / 9f)) {
                    targetW = 320
                    targetH = (320f / aspect).roundToInt().coerceAtLeast(1)
                } else {
                    targetH = 180
                    targetW = (180f * aspect).roundToInt().coerceAtLeast(1)
                }
                val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
                if (scaled != raw) raw.recycle()
                scaled
            } else {
                raw
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            android.util.Log.w("FrameThumbnailer", "Failed to extract frame at ${timeMs}ms for $videoPath", e)
            null
        } finally {
            try { retriever.release() } catch (e: Exception) {
                android.util.Log.w("FrameThumbnailer", "Failed to release retriever", e)
            }
        }

        if (bitmap != null) {
            memoryCache.put(key, bitmap)
            if (diskCacheFile != null) {
                runCatching {
                    diskCacheFile.outputStream().use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                }
            }
        }
        return bitmap
    }

    internal fun extractYouTubeThumbnailBlocking(
        ytSession: com.freedom.player.core.network.youtube.YouTubePlaybackSession,
        timeMs: Long
    ): Bitmap? {
        if (com.freedom.player.core.network.NetworkPrivacyGate.isPrivacyMode.value) return null

        // 1. Official YouTube chapter thumbnail URL (when timeMs corresponds to a chapter)
        val matchingChapter = ytSession.resolved.chapters.firstOrNull { ch ->
            !ch.previewUrl.isNullOrBlank() && kotlin.math.abs(ch.startTimeMs - timeMs) <= 1500L
        }
        val previewUrl = matchingChapter?.previewUrl
        if (!previewUrl.isNullOrBlank()) {
            val bytes = com.freedom.player.core.network.youtube.YouTubeExtractorService.fetchThumbnailBytesBlocking(previewUrl)
            val bmp = bytes?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size) }.getOrNull() }
            if (bmp != null) return bmp
        }

        // 2. YouTube storyboard sprite-sheet crop (lightweight JPEG/WebP grid)
        val fs = ytSession.resolved.storyboardFramesets.firstOrNull() ?: return null
        if (fs.urls.isEmpty() || fs.durationPerFrameMs <= 0 || fs.framesPerPageX <= 0 || fs.framesPerPageY <= 0) {
            return null
        }
        val totalFrames = fs.totalCount.coerceAtLeast(1)
        val frameIdx = (timeMs.coerceAtLeast(0L) / fs.durationPerFrameMs.toLong())
            .toInt()
            .coerceIn(0, totalFrames - 1)
        val perPage = (fs.framesPerPageX * fs.framesPerPageY).coerceAtLeast(1)
        val pageIdx = (frameIdx / perPage).coerceIn(0, fs.urls.size - 1)
        val inPage = frameIdx % perPage
        val row = inPage / fs.framesPerPageX
        val col = inPage % fs.framesPerPageX
        val sheetUrl = fs.urls.getOrNull(pageIdx) ?: return null

        val sheet = storyboardSheetCache.get(sheetUrl) ?: run {
            val bytes = com.freedom.player.core.network.youtube.YouTubeExtractorService.fetchThumbnailBytesBlocking(sheetUrl)
                ?: return null
            val decoded = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                ?: return null
            storyboardSheetCache.put(sheetUrl, decoded)
            decoded
        }

        val cellW = if (fs.frameWidth > 0 && fs.frameWidth * fs.framesPerPageX <= sheet.width) {
            fs.frameWidth
        } else {
            (sheet.width / fs.framesPerPageX).coerceAtLeast(1)
        }
        val cellH = if (fs.frameHeight > 0 && fs.frameHeight * fs.framesPerPageY <= sheet.height) {
            fs.frameHeight
        } else {
            (sheet.height / fs.framesPerPageY).coerceAtLeast(1)
        }
        val x = (col * cellW).coerceIn(0, (sheet.width - 1).coerceAtLeast(0))
        val y = (row * cellH).coerceIn(0, (sheet.height - 1).coerceAtLeast(0))
        val cropW = cellW.coerceAtMost(sheet.width - x)
        val cropH = cellH.coerceAtMost(sheet.height - y)
        if (cropW <= 0 || cropH <= 0) return null
        return runCatching { Bitmap.createBitmap(sheet, x, y, cropW, cropH) }.getOrNull()
    }
}
