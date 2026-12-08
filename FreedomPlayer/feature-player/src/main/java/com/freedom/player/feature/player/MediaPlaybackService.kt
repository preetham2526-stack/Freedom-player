package com.freedom.player.feature.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.MediaMetadataRetriever
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.os.IBinder
import com.freedom.player.core.ui.components.LoopState
import com.freedom.player.core.ui.settings.NotificationSlotAction
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import java.io.File

data class MediaPlaylistItem(
    val title: String,
    val path: String,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val mediaId: Long = -1L,
    val dateModifiedMs: Long = 0L
)

interface MediaPlaylistBridge {
    suspend fun getNextVideo(currentPath: String, loopState: LoopState): Pair<String, String>?
    suspend fun getPreviousVideo(currentPath: String, loopState: LoopState): Pair<String, String>?
    suspend fun getFolderVideos(currentPath: String): List<MediaPlaylistItem> = emptyList()
    suspend fun onVideoFinished(path: String, title: String, positionMs: Long, durationMs: Long)
}

/**
 * High-Performance Foreground Media Playback Service.
 * - Powers Android 13/14/15 System Media Control Player (MediaSession + MediaStyle notification).
 * - Authentic 5-Button Transport Suite: Repeat, Previous Video, Play/Pause, Next Video, Close (X).
 * - Runs with FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK to guarantee zero audio jitters or CPU starvation.
 */
class MediaPlaybackService : Service(), MPVLib.EventObserver {

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var mediaSession: MediaSession? = null

    companion object {
        const val CHANNEL_ID = "freedom_media_playback"
        const val NOTIFICATION_ID = 2001

        const val ACTION_START = "com.freedom.player.action.START_PLAYBACK"
        const val ACTION_UPDATE = "com.freedom.player.action.UPDATE_PLAYBACK"
        const val ACTION_STOP = "com.freedom.player.action.STOP_PLAYBACK"

        const val ACTION_REPEAT = "com.freedom.player.action.REPEAT"
        const val ACTION_PREV_VIDEO = "com.freedom.player.action.PREV_VIDEO"
        const val ACTION_PLAY_PAUSE = "com.freedom.player.action.PLAY_PAUSE"
        const val ACTION_NEXT_VIDEO = "com.freedom.player.action.NEXT_VIDEO"
        const val ACTION_SEEK_BACK_10 = "com.freedom.player.action.SEEK_BACK_10"
        const val ACTION_SEEK_FWD_10 = "com.freedom.player.action.SEEK_FWD_10"
        const val ACTION_SEEK_BACK_5 = "com.freedom.player.action.SEEK_BACK_5"
        const val ACTION_SEEK_FWD_5 = "com.freedom.player.action.SEEK_FWD_5"
        const val ACTION_CLOSE = "com.freedom.player.action.CLOSE"

        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_IS_PLAYING = "extra_is_playing"
        const val EXTRA_POSITION_MS = "extra_position_ms"
        const val EXTRA_DURATION_MS = "extra_duration_ms"
        const val EXTRA_PATH = "extra_path"
        const val EXTRA_LOOP_STATE = "extra_loop_state"
        const val EXTRA_PAUSE_ON_STOP = "extra_pause_on_stop"
        const val EXTRA_CLEAN_TITLE = "extra_clean_title"
        const val EXTRA_SHOW_THUMBNAIL = "extra_show_thumbnail"
        const val EXTRA_CUSTOM_SLOTS = "extra_custom_slots"

        @Volatile
        var isServiceRunning = false
            private set

        @Volatile
        var currentLoopState: LoopState = LoopState.OFF

        @Volatile
        private var activeInstance: MediaPlaybackService? = null

        val currentVideoPath: String? get() = activeInstance?.currentPath
        val currentVideoTitle: String get() = activeInstance?.currentTitle ?: "Freedom Player"

        // Playlist navigation & loop listeners connected to PlayerScreen / MainActivity
        var playlistBridge: MediaPlaylistBridge? = null
        var onTrackChangedListener: ((newTitle: String, newPath: String) -> Unit)? = null
        var onSkipNextListener: (() -> Unit)? = null
        var onSkipPrevListener: (() -> Unit)? = null
        var onLoopStateChanged: ((LoopState) -> Unit)? = null

        fun playTrack(newTitle: String, newPath: String, resumeMs: Long = 0L, issueLoadFile: Boolean = true) {
            val inst = activeInstance
            if (inst != null) {
                inst.switchToTrack(newTitle, newPath, resumeMs, issueLoadFile)
            } else {
                if (issueLoadFile) {
                    try {
                        if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed() &&
                            com.freedom.player.core.network.NetworkPrivacyGate.isRemoteUri(newPath)
                        ) {
                            android.util.Log.w("MediaPlaybackService", "Blocked remote track loadfile: Privacy Mode is active ($newPath)")
                        } else {
                            if (MPVLib.getPropertyString("vo") != "gpu") {
                                MPVLib.setPropertyString("vo", "gpu")
                            }
                            val curVid = runCatching { MPVLib.getPropertyString("vid") }.getOrNull()
                            if (curVid == "no" || curVid == "0") {
                                MPVLib.setPropertyString("vid", "auto")
                            }
                            MPVLib.setOptionString("vid", "auto")
                            if (resumeMs > 0L) {
                                MPVLib.setOptionString("start", (resumeMs / 1000.0).toString())
                            } else {
                                MPVLib.setOptionString("start", "none")
                            }
                            MPVLib.command(arrayOf("loadfile", newPath, "replace"))
                            if (resumeMs <= 0L) {
                                MPVLib.command(arrayOf("seek", "0", "absolute+exact"))
                            }
                            MPVLib.setPropertyBoolean("pause", false)
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("MediaPlaybackService", "Failed to loadfile in MPV", e)
                    }
                }
                onTrackChangedListener?.invoke(newTitle, newPath)
            }
        }

        fun start(
            context: Context,
            title: String,
            isPlaying: Boolean,
            posMs: Long,
            durMs: Long,
            path: String? = null,
            loopState: LoopState = LoopState.OFF,
            cleanTitle: Boolean? = null,
            showThumbnail: Boolean? = null,
            customSlots: List<String>? = null
        ) {
            val intent = Intent(context, MediaPlaybackService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_IS_PLAYING, isPlaying)
                putExtra(EXTRA_POSITION_MS, posMs)
                putExtra(EXTRA_DURATION_MS, durMs)
                putExtra(EXTRA_PATH, path)
                putExtra(EXTRA_LOOP_STATE, loopState.name)
                cleanTitle?.let { putExtra(EXTRA_CLEAN_TITLE, it) }
                showThumbnail?.let { putExtra(EXTRA_SHOW_THUMBNAIL, it) }
                customSlots?.let { putStringArrayListExtra(EXTRA_CUSTOM_SLOTS, ArrayList(it)) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun update(context: Context, isPlaying: Boolean, posMs: Long, durMs: Long) {
            if (!isServiceRunning) return
            val intent = Intent(context, MediaPlaybackService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_IS_PLAYING, isPlaying)
                putExtra(EXTRA_POSITION_MS, posMs)
                putExtra(EXTRA_DURATION_MS, durMs)
            }
            context.startService(intent)
        }

        fun stop(context: Context, pausePlayback: Boolean = false) {
            if (!isServiceRunning) return
            val intent = Intent(context, MediaPlaybackService::class.java).apply {
                action = ACTION_STOP
                putExtra(EXTRA_PAUSE_ON_STOP, pausePlayback)
            }
            context.startService(intent)
        }
    }

    private var currentTitle = "Freedom Player"
    private var currentPath: String? = null
    private var isPlaying = true
    private var positionMs = 0L
    private var durationMs = 0L
    private var videoThumbnail: Bitmap? = null
    private var cleanTitleEnabled = true
    private var showThumbnailEnabled = true
    private var customSlots: List<String> = listOf("REPEAT", "PREV_VIDEO", "PLAY_PAUSE", "NEXT_VIDEO", "CLOSE")

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
        isServiceRunning = true
        createNotificationChannel()
        initMediaSession()
        MPVLib.addObserver(this)
        startPlaybackTicker()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Media Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background video and audio playback notification"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    private fun initMediaSession() {
        mediaSession = MediaSession(this, "FreedomPlayerMediaSession").apply {
            @Suppress("DEPRECATION")
            setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    handlePlayPause(true)
                }

                override fun onPause() {
                    handlePlayPause(false)
                }

                override fun onSkipToPrevious() {
                    handlePreviousVideo()
                }

                override fun onSkipToNext() {
                    handleNextVideo()
                }

                override fun onFastForward() {
                    seekRelative(10)
                }

                override fun onRewind() {
                    seekRelative(-10)
                }

                override fun onSeekTo(pos: Long) {
                    MPVLib.command(arrayOf("seek", "${pos / 1000.0}", "absolute"))
                    positionMs = pos
                    updateMediaSessionState()
                }

                override fun onStop() {
                    stopPlaybackService(pausePlayback = true)
                }

                override fun onCustomAction(action: String, extras: Bundle?) {
                    when (action) {
                        ACTION_REPEAT -> cycleRepeatMode()
                        ACTION_SEEK_BACK_10 -> seekRelative(-10)
                        ACTION_SEEK_FWD_10 -> seekRelative(10)
                        ACTION_SEEK_BACK_5 -> seekRelative(-5)
                        ACTION_SEEK_FWD_5 -> seekRelative(5)
                        ACTION_CLOSE -> stopPlaybackService(pausePlayback = true)
                    }
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_STICKY

        when (action) {
            ACTION_START -> {
                val store = com.freedom.player.core.data.MediaLibraryStore(this)
                val defaultSettings = store.getInitialAppSettings()

                cleanTitleEnabled = intent.getBooleanExtra(EXTRA_CLEAN_TITLE, defaultSettings.notificationCleanTitle)
                showThumbnailEnabled = intent.getBooleanExtra(EXTRA_SHOW_THUMBNAIL, defaultSettings.notificationShowThumbnail)
                val slotsExtra = intent.getStringArrayListExtra(EXTRA_CUSTOM_SLOTS)
                customSlots = if (!slotsExtra.isNullOrEmpty() && slotsExtra.size == 5) {
                    slotsExtra
                } else {
                    defaultSettings.notificationCustomSlots
                }

                currentTitle = intent.getStringExtra(EXTRA_TITLE) ?: currentTitle
                val loopName = intent.getStringExtra(EXTRA_LOOP_STATE)
                if (loopName != null) {
                    currentLoopState = runCatching { LoopState.valueOf(loopName) }.getOrDefault(LoopState.OFF)
                }
                val newPath = intent.getStringExtra(EXTRA_PATH)
                if (showThumbnailEnabled && newPath != null && newPath != currentPath) {
                    currentPath = newPath
                    videoThumbnail = null
                    loadThumbnailIfNeeded(currentPath)
                } else if (!showThumbnailEnabled) {
                    videoThumbnail = null
                }
                val nativePaused = MPVLib.getPropertyBoolean("pause")
                isPlaying = if (nativePaused != null) !nativePaused else intent.getBooleanExtra(EXTRA_IS_PLAYING, true)
                positionMs = intent.getLongExtra(EXTRA_POSITION_MS, 0L)
                durationMs = intent.getLongExtra(EXTRA_DURATION_MS, 0L)

                updateMediaSessionState()
                startForegroundWithNotification()
            }

            ACTION_UPDATE -> {
                isPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, isPlaying)
                positionMs = intent.getLongExtra(EXTRA_POSITION_MS, positionMs)
                durationMs = intent.getLongExtra(EXTRA_DURATION_MS, durationMs)

                updateMediaSessionState()
                val notification = buildNotification()
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.notify(NOTIFICATION_ID, notification)
            }

            ACTION_PLAY_PAUSE -> {
                handlePlayPause(!isPlaying)
            }

            ACTION_PREV_VIDEO -> {
                handlePreviousVideo()
            }

            ACTION_NEXT_VIDEO -> {
                handleNextVideo()
            }

            ACTION_SEEK_BACK_10 -> {
                seekRelative(-10)
            }

            ACTION_SEEK_FWD_10 -> {
                seekRelative(10)
            }

            ACTION_SEEK_BACK_5 -> {
                seekRelative(-5)
            }

            ACTION_SEEK_FWD_5 -> {
                seekRelative(5)
            }

            ACTION_REPEAT -> {
                cycleRepeatMode()
            }

            ACTION_STOP -> {
                val pausePlayback = intent.getBooleanExtra(EXTRA_PAUSE_ON_STOP, false)
                stopPlaybackService(pausePlayback = pausePlayback)
            }

            ACTION_CLOSE -> {
                stopPlaybackService(pausePlayback = true)
            }
        }

        return START_NOT_STICKY
    }

    private fun handlePlayPause(play: Boolean) {
        isPlaying = play
        MPVLib.command(arrayOf("set", "pause", if (play) "no" else "yes"))
        val currentPosSec = MPVLib.getPropertyDouble("time-pos")
        if (currentPosSec != null && currentPosSec >= 0) {
            positionMs = (currentPosSec * 1000).toLong()
        }
        val currentDurSec = MPVLib.getPropertyDouble("duration")
        if (currentDurSec != null && currentDurSec > 0) {
            durationMs = (currentDurSec * 1000).toLong()
        }
        updateMediaSessionState()
        val notification = buildNotification()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIFICATION_ID, notification)
    }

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

    private fun resolveNextFallback(currentPath: String, loopState: LoopState): Pair<String, String>? {
        val parent = File(currentPath).parentFile ?: return null
        if (!parent.isDirectory) return null
        val files = parent.listFiles { f -> f.isFile && videoExtensions.contains(f.extension.lowercase()) }
            ?.sortedWith { f1, f2 -> naturalOrderCompare(f1.name, f2.name) }
            ?: return null
        val currentIndex = files.indexOfFirst { it.absolutePath == currentPath }
        return when {
            currentIndex in 0 until files.lastIndex -> files[currentIndex + 1].let { it.name to it.absolutePath }
            currentIndex == files.lastIndex -> if (loopState == LoopState.PLAYLIST) files.first().let { it.name to it.absolutePath } else null
            files.isNotEmpty() -> files.first().let { it.name to it.absolutePath }
            else -> null
        }
    }

    private fun resolvePrevFallback(currentPath: String, loopState: LoopState): Pair<String, String>? {
        val parent = File(currentPath).parentFile ?: return null
        if (!parent.isDirectory) return null
        val files = parent.listFiles { f -> f.isFile && videoExtensions.contains(f.extension.lowercase()) }
            ?.sortedWith { f1, f2 -> naturalOrderCompare(f1.name, f2.name) }
            ?: return null
        val currentIndex = files.indexOfFirst { it.absolutePath == currentPath }
        return when {
            currentIndex > 0 -> files[currentIndex - 1].let { it.name to it.absolutePath }
            currentIndex == 0 -> if (loopState == LoopState.PLAYLIST) files.last().let { it.name to it.absolutePath } else null
            files.isNotEmpty() -> files.last().let { it.name to it.absolutePath }
            else -> null
        }
    }

    private fun handleNextVideo() {
        val current = currentPath ?: MPVLib.getPropertyString("path")
        if (current.isNullOrBlank()) {
            if (onSkipNextListener != null) {
                onSkipNextListener?.invoke()
            } else {
                MPVLib.command(arrayOf("playlist-next"))
            }
            return
        }
        serviceScope.launch(Dispatchers.IO) {
            val next = playlistBridge?.getNextVideo(current, currentLoopState)
                ?: resolveNextFallback(current, currentLoopState)

            if (next != null) {
                playlistBridge?.onVideoFinished(current, currentTitle, positionMs, durationMs)
                withContext(Dispatchers.Main) {
                    switchToTrack(next.first, next.second)
                }
            } else if (onSkipNextListener != null) {
                withContext(Dispatchers.Main) {
                    onSkipNextListener?.invoke()
                }
            } else {
                android.util.Log.d("MediaPlaybackService", "End of playlist reached; no next video")
            }
        }
    }

    private fun handlePreviousVideo() {
        val current = currentPath ?: MPVLib.getPropertyString("path")
        if (current.isNullOrBlank()) {
            if (onSkipPrevListener != null) {
                onSkipPrevListener?.invoke()
            } else {
                MPVLib.command(arrayOf("playlist-prev"))
            }
            return
        }
        serviceScope.launch(Dispatchers.IO) {
            val prev = playlistBridge?.getPreviousVideo(current, currentLoopState)
                ?: resolvePrevFallback(current, currentLoopState)

            if (prev != null) {
                playlistBridge?.onVideoFinished(current, currentTitle, positionMs, durationMs)
                withContext(Dispatchers.Main) {
                    switchToTrack(prev.first, prev.second)
                }
            } else if (onSkipPrevListener != null) {
                withContext(Dispatchers.Main) {
                    onSkipPrevListener?.invoke()
                }
            } else {
                withContext(Dispatchers.Main) {
                    MPVLib.command(arrayOf("seek", "0", "absolute+exact"))
                    positionMs = 0L
                    updateMediaSessionState()
                    val notification = buildNotification()
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    nm?.notify(NOTIFICATION_ID, notification)
                }
            }
        }
    }

    private fun switchToTrack(newTitle: String, newPath: String, resumeMs: Long = 0L, issueLoadFile: Boolean = true) {
        currentTitle = newTitle
        currentPath = newPath
        positionMs = resumeMs
        durationMs = 0L
        videoThumbnail = null

        if (issueLoadFile) {
            try {
                if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed() &&
                    com.freedom.player.core.network.NetworkPrivacyGate.isRemoteUri(newPath)
                ) {
                    android.util.Log.w("MediaPlaybackService", "Blocked remote track loadfile: Privacy Mode is active ($newPath)")
                    return
                }
                if (MPVLib.getPropertyString("vo") != "gpu") {
                    MPVLib.setPropertyString("vo", "gpu")
                }
                val curVid = runCatching { MPVLib.getPropertyString("vid") }.getOrNull()
                if (curVid == "no" || curVid == "0") {
                    MPVLib.setPropertyString("vid", "auto")
                }
                MPVLib.setOptionString("vid", "auto")
                if (resumeMs > 0L) {
                    MPVLib.setOptionString("start", (resumeMs / 1000.0).toString())
                } else {
                    MPVLib.setOptionString("start", "none")
                }
                MPVLib.command(arrayOf("loadfile", newPath, "replace"))
                if (resumeMs <= 0L) {
                    MPVLib.command(arrayOf("seek", "0", "absolute+exact"))
                }
                MPVLib.setPropertyBoolean("pause", false)
            } catch (e: Exception) {
                android.util.Log.e("MediaPlaybackService", "Failed to loadfile in MPV", e)
            }
        }

        isPlaying = true
        updateMediaSessionState()
        val notification = buildNotification()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIFICATION_ID, notification)

        if (showThumbnailEnabled) {
            loadThumbnailIfNeeded(newPath)
        }

        onTrackChangedListener?.invoke(newTitle, newPath)
    }

    private var tickerJob: Job? = null

    private fun startPlaybackTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                if (isPlaying) {
                    val posSec = MPVLib.getPropertyDouble("time-pos")
                    if (posSec != null && posSec >= 0) {
                        positionMs = (posSec * 1000).toLong()
                    }
                    val durSec = MPVLib.getPropertyDouble("duration")
                    if (durSec != null && durSec > 0) {
                        val newDur = (durSec * 1000).toLong()
                        if (durationMs != newDur) {
                            durationMs = newDur
                            updateMediaSessionState()
                        }
                    }
                    val isEof = MPVLib.getPropertyBoolean("eof-reached") == true
                    if (isEof && durationMs > 0 && positionMs >= (durationMs - 2500L)) {
                        handleEof()
                    }
                }
            }
        }
    }

    private fun handleEof() {
        if (currentLoopState == LoopState.SINGLE) {
            MPVLib.command(arrayOf("seek", "0", "absolute+exact"))
            MPVLib.command(arrayOf("set", "pause", "no"))
            return
        }
        val store = com.freedom.player.core.data.MediaLibraryStore(this)
        val settings = store.getInitialAppSettings()
        if (settings.autoPlayNext || currentLoopState == LoopState.PLAYLIST) {
            handleNextVideo()
        } else {
            handlePlayPause(false)
        }
    }

    private fun seekRelative(seconds: Int) {
        MPVLib.command(arrayOf("seek", "$seconds", "relative"))
        positionMs = (positionMs + seconds * 1000L).coerceIn(0L, durationMs)
        updateMediaSessionState()
        val notification = buildNotification()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIFICATION_ID, notification)
    }

    private fun cycleRepeatMode() {
        currentLoopState = when (currentLoopState) {
            LoopState.OFF -> LoopState.PLAYLIST
            LoopState.PLAYLIST -> LoopState.SINGLE
            LoopState.SINGLE -> LoopState.OFF
        }
        MPVLib.setPropertyString("loop-file", if (currentLoopState == LoopState.SINGLE) "inf" else "no")
        onLoopStateChanged?.invoke(currentLoopState)
        updateMediaSessionState()
        val notification = buildNotification()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIFICATION_ID, notification)
    }

    private fun formatTitle(title: String): String {
        val raw = title.substringAfterLast('/').substringAfterLast('\\')
        return if (cleanTitleEnabled) {
            raw.replace(Regex("\\.(mp4|mkv|webm|avi|mov|flv|wmv|ts|m4v|3gp|iso)$", RegexOption.IGNORE_CASE), "")
        } else {
            raw
        }
    }

    private fun isBlackFrame(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return true
        val samplePixels = intArrayOf(
            bitmap.getPixel(w / 2, h / 2),
            bitmap.getPixel(w / 3, h / 3),
            bitmap.getPixel((w * 2) / 3, (h * 2) / 3),
            bitmap.getPixel(w / 3, (h * 2) / 3),
            bitmap.getPixel((w * 2) / 3, h / 3)
        )
        return samplePixels.all { (it and 0x00FFFFFF) == 0 }
    }

    private fun loadThumbnailIfNeeded(path: String?) {
        if (path == null) return
        serviceScope.launch {
            val thumb = withContext(Dispatchers.IO) {
                runCatching {
                    var baseBitmap: Bitmap? = null

                    // 1. Check if thumbnails_v3 disk cache already has a rendered thumbnail
                    val cacheDir = File(cacheDir, "thumbnails_v3")
                    if (cacheDir.exists()) {
                        val fileMod = runCatching { File(path).lastModified() }.getOrDefault(0L)
                        val pathKey = "path_${path.hashCode()}_${fileMod}_p15"
                        val candidate = File(cacheDir, "$pathKey.jpg")
                        if (candidate.exists() && candidate.length() > 0) {
                            val opts = android.graphics.BitmapFactory.Options().apply {
                                inPreferredConfig = Bitmap.Config.RGB_565
                            }
                            val cached = runCatching { android.graphics.BitmapFactory.decodeFile(candidate.absolutePath, opts) }.getOrNull()
                            if (cached != null && !isBlackFrame(cached)) {
                                baseBitmap = cached
                            }
                        }
                    }

                    // 2. Check Tier 0 Embedded Picture via NativeThumbnailer (attached picture MJPEG/PNG)
                    if (baseBitmap == null && com.freedom.player.core.playback.NativeThumbnailer.isAvailable()) {
                        val nativeThumb = runCatching {
                            com.freedom.player.core.playback.NativeThumbnailer.extractFrame(
                                filePath = path,
                                percent = 0.15f,
                                timeUs = 0L,
                                width = 512,
                                height = 288
                            )
                        }.getOrNull()
                        if (nativeThumb != null && !isBlackFrame(nativeThumb)) {
                            baseBitmap = nativeThumb
                        }
                    }

                    // 3. Check Tier 0 Embedded Picture via MediaMetadataRetriever (APIC/ID3/MP4 covr)
                    if (baseBitmap == null) {
                        val retriever = MediaMetadataRetriever()
                        try {
                            if (path.startsWith("content://")) {
                                retriever.setDataSource(applicationContext, android.net.Uri.parse(path))
                            } else {
                                retriever.setDataSource(path)
                            }

                            val embeddedBytes = runCatching { retriever.embeddedPicture }.getOrNull()
                            if (embeddedBytes != null && embeddedBytes.isNotEmpty()) {
                                val opts = android.graphics.BitmapFactory.Options().apply {
                                    inPreferredConfig = Bitmap.Config.RGB_565
                                }
                                val embedded = runCatching { android.graphics.BitmapFactory.decodeByteArray(embeddedBytes, 0, embeddedBytes.size, opts) }.getOrNull()
                                if (embedded != null && !isBlackFrame(embedded)) {
                                    baseBitmap = embedded
                                }
                            }

                            // 4. Fallback to video frame seek with anti-black frame detection
                            if (baseBitmap == null) {
                                val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                                val sampleUs = if (durMs > 10_000L) 3_000_000L else 1_000_000L
                                var frame = retriever.getFrameAtTime(sampleUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                if (frame == null || isBlackFrame(frame)) {
                                    frame?.recycle()
                                    val altUs = if (durMs > 10_000L) (durMs * 0.15 * 1000.0).toLong() else 2_000_000L
                                    frame = retriever.getFrameAtTime(altUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                }
                                if (frame != null && !isBlackFrame(frame)) {
                                    baseBitmap = frame
                                }
                            }
                        } finally {
                            runCatching { retriever.release() }
                        }
                    }

                    // 5. Center-crop to 1:1 square for Android SystemUI / Notification large icon
                    if (baseBitmap != null) {
                        val width = baseBitmap.width
                        val height = baseBitmap.height
                        val size = minOf(width, height)
                        val x = (width - size) / 2
                        val y = (height - size) / 2
                        val square = Bitmap.createBitmap(baseBitmap, x, y, size, size)
                        val finalSquare = if (size > 512) Bitmap.createScaledBitmap(square, 512, 512, true) else square
                        if (square != baseBitmap && square != finalSquare) square.recycle()
                        if (baseBitmap != finalSquare) baseBitmap.recycle()
                        finalSquare
                    } else null
                }.getOrNull()
            }
            if (thumb != null && !isBlackFrame(thumb)) {
                videoThumbnail = thumb
                updateMediaSessionState()
                val notification = buildNotification()
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.notify(NOTIFICATION_ID, notification)
            }
        }
    }

    private fun updateMediaSessionState() {
        val session = mediaSession ?: return

        // 1. PlaybackState (Scrubbable timeline & SystemUI custom action slots)
        val playbackActions = PlaybackState.ACTION_PLAY or
                PlaybackState.ACTION_PAUSE or
                PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                PlaybackState.ACTION_SKIP_TO_NEXT or
                PlaybackState.ACTION_SEEK_TO or
                PlaybackState.ACTION_FAST_FORWARD or
                PlaybackState.ACTION_REWIND or
                PlaybackState.ACTION_STOP

        val stateInt = if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val stateBuilder = PlaybackState.Builder()
            .setActions(playbackActions)
            .setState(stateInt, positionMs, if (isPlaying) 1.0f else 0.0f)

        val (repeatIcon, repeatLabel) = when (currentLoopState) {
            LoopState.SINGLE -> Pair(com.freedom.player.core.ui.R.drawable.ic_loop_one, "Repeat: One")
            LoopState.PLAYLIST -> Pair(com.freedom.player.core.ui.R.drawable.ic_loop_all, "Repeat: All")
            LoopState.OFF -> Pair(com.freedom.player.core.ui.R.drawable.ic_loop_off, "Repeat: Off")
        }

        // Add custom actions according to user's configured slots (Android allows up to 2 custom actions in SystemUI)
        var customActionCount = 0
        if (customSlots.contains("REPEAT") && customActionCount < 2) {
            stateBuilder.addCustomAction(
                PlaybackState.CustomAction.Builder(ACTION_REPEAT, repeatLabel, repeatIcon).build()
            )
            customActionCount++
        }
        if (customSlots.contains("SEEK_BACK_10") && customActionCount < 2) {
            stateBuilder.addCustomAction(
                PlaybackState.CustomAction.Builder(ACTION_SEEK_BACK_10, "Rewind 10s", com.freedom.player.core.ui.R.drawable.ic_m3_seek_back_10).build()
            )
            customActionCount++
        }
        if (customSlots.contains("SEEK_FWD_10") && customActionCount < 2) {
            stateBuilder.addCustomAction(
                PlaybackState.CustomAction.Builder(ACTION_SEEK_FWD_10, "Forward 10s", com.freedom.player.core.ui.R.drawable.ic_m3_seek_fwd_10).build()
            )
            customActionCount++
        }
        if (customSlots.contains("CLOSE") && customActionCount < 2) {
            stateBuilder.addCustomAction(
                PlaybackState.CustomAction.Builder(ACTION_CLOSE, "Close", com.freedom.player.core.ui.R.drawable.ic_m3_close).build()
            )
        }

        session.setPlaybackState(stateBuilder.build())

        // 2. Metadata (Clean title, artist, duration, album art)
        if (durationMs <= 0) {
            val mpvDur = MPVLib.getPropertyDouble("duration")
            if (mpvDur != null && mpvDur > 0) {
                durationMs = (mpvDur * 1000).toLong()
            }
        }

        val metaBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, formatTitle(currentTitle))
            .putString(MediaMetadata.METADATA_KEY_ARTIST, "Freedom Player")
            .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs)

        if (showThumbnailEnabled && videoThumbnail != null) {
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, videoThumbnail)
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ART, videoThumbnail)
        }

        session.setMetadata(metaBuilder.build())
    }

    private fun buildNotification(): Notification {
        val session = mediaSession
        val token = session?.sessionToken

        // Intent to return back to player activity
        val contentIntent = runCatching {
            val intent = Intent(this, Class.forName("com.freedom.player.MainActivity")).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }.getOrNull()

        val playPauseIcon = if (isPlaying) com.freedom.player.core.ui.R.drawable.ic_pause else com.freedom.player.core.ui.R.drawable.ic_play
        val playPauseText = if (isPlaying) "Pause" else "Play"

        val (repeatIcon, repeatLabel) = when (currentLoopState) {
            LoopState.SINGLE -> Pair(com.freedom.player.core.ui.R.drawable.ic_loop_one, "Repeat: One")
            LoopState.PLAYLIST -> Pair(com.freedom.player.core.ui.R.drawable.ic_loop_all, "Repeat: All")
            LoopState.OFF -> Pair(com.freedom.player.core.ui.R.drawable.ic_loop_off, "Repeat: Off")
        }

        // Build notification
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val smallIconRes = runCatching {
            val prefs = getSharedPreferences("freedom_fast_settings", Context.MODE_PRIVATE)
            val iconId = prefs.getString("app_icon", "bow") ?: "bow"
            when (iconId.lowercase()) {
                "falcon" -> com.freedom.player.core.ui.R.drawable.ic_launcher_falcon_monochrome
                "prism" -> com.freedom.player.core.ui.R.drawable.ic_launcher_prism_monochrome
                "geometric" -> com.freedom.player.core.ui.R.drawable.ic_launcher_geometric_monochrome
                "pulse" -> com.freedom.player.core.ui.R.drawable.ic_launcher_pulse_monochrome
                else -> com.freedom.player.core.ui.R.drawable.ic_launcher_bow_monochrome
            }
        }.getOrDefault(com.freedom.player.core.ui.R.drawable.ic_launcher_bow_monochrome)

        builder.setContentTitle(formatTitle(currentTitle))
            .setContentText("Freedom Player")
            .setSmallIcon(smallIconRes)
            .setContentIntent(contentIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)

        if (showThumbnailEnabled && videoThumbnail != null) {
            builder.setLargeIcon(videoThumbnail)
        }

        // Build actions based on customSlots (up to 5 actions supported by Notification.MediaStyle)
        var actionIndex = 0
        var playPauseIndex = -1

        for (slotId in customSlots) {
            val actionType = NotificationSlotAction.fromId(slotId)
            if (actionType == NotificationSlotAction.NONE) continue

            when (actionType) {
                NotificationSlotAction.REPEAT -> {
                    val repeatPI = PendingIntent.getService(this, 10, Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_REPEAT }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, repeatIcon), repeatLabel, repeatPI).build())
                    actionIndex++
                }
                NotificationSlotAction.PREV_VIDEO -> {
                    val prevVideoPI = PendingIntent.getService(this, 11, Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_PREV_VIDEO }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, com.freedom.player.core.ui.R.drawable.ic_skip_prev), "Previous", prevVideoPI).build())
                    actionIndex++
                }
                NotificationSlotAction.PLAY_PAUSE -> {
                    playPauseIndex = actionIndex
                    val playPausePI = PendingIntent.getService(this, 12, Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_PLAY_PAUSE }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, playPauseIcon), playPauseText, playPausePI).build())
                    actionIndex++
                }
                NotificationSlotAction.NEXT_VIDEO -> {
                    val nextVideoPI = PendingIntent.getService(this, 13, Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_NEXT_VIDEO }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, com.freedom.player.core.ui.R.drawable.ic_skip_next), "Next", nextVideoPI).build())
                    actionIndex++
                }
                NotificationSlotAction.SEEK_BACK_10 -> {
                    val seekBack10PI = PendingIntent.getService(this, 15, Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_SEEK_BACK_10 }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, com.freedom.player.core.ui.R.drawable.ic_m3_seek_back_10), "Rewind 10s", seekBack10PI).build())
                    actionIndex++
                }
                NotificationSlotAction.SEEK_FWD_10 -> {
                    val seekFwd10PI = PendingIntent.getService(this, 16, Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_SEEK_FWD_10 }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, com.freedom.player.core.ui.R.drawable.ic_m3_seek_fwd_10), "Forward 10s", seekFwd10PI).build())
                    actionIndex++
                }
                NotificationSlotAction.SEEK_BACK_5 -> {
                    val seekBack5PI = PendingIntent.getService(this, 17, Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_SEEK_BACK_5 }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_media_rew), "Rewind 5s", seekBack5PI).build())
                    actionIndex++
                }
                NotificationSlotAction.SEEK_FWD_5 -> {
                    val seekFwd5PI = PendingIntent.getService(this, 18, Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_SEEK_FWD_5 }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_media_ff), "Forward 5s", seekFwd5PI).build())
                    actionIndex++
                }
                NotificationSlotAction.CLOSE -> {
                    val closePI = PendingIntent.getService(this, 14, Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_CLOSE }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    builder.addAction(Notification.Action.Builder(Icon.createWithResource(this, com.freedom.player.core.ui.R.drawable.ic_m3_close), "Close", closePI).build())
                    actionIndex++
                }
                NotificationSlotAction.NONE -> {}
            }
        }

        // Attach MediaStyle (Compact view shows up to 3 actions, prioritizing Play/Pause)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val mediaStyle = Notification.MediaStyle()
            if (actionIndex <= 3) {
                mediaStyle.setShowActionsInCompactView(*((0 until actionIndex).toList().toIntArray()))
            } else if (playPauseIndex >= 0) {
                val compact = mutableListOf<Int>()
                if (playPauseIndex - 1 >= 0) compact.add(playPauseIndex - 1)
                compact.add(playPauseIndex)
                if (playPauseIndex + 1 < actionIndex) compact.add(playPauseIndex + 1)
                mediaStyle.setShowActionsInCompactView(*(compact.toIntArray()))
            } else {
                mediaStyle.setShowActionsInCompactView(0, 1, 2)
            }
            if (token != null) {
                mediaStyle.setMediaSession(token)
            }
            builder.style = mediaStyle
        }

        return builder.build()
    }

    private fun startForegroundWithNotification() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopPlaybackService(pausePlayback: Boolean = false) {
        if (activeInstance == this) {
            activeInstance = null
        }
        playlistBridge = null
        onTrackChangedListener = null
        tickerJob?.cancel()
        serviceScope.coroutineContext.cancelChildren()
        isServiceRunning = false
        onSkipNextListener = null
        onSkipPrevListener = null
        onLoopStateChanged = null
        MPVLib.removeObserver(this)
        if (pausePlayback) {
            runCatching { MPVLib.command(arrayOf("set", "pause", "yes")) }
        }
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    /**
     * Clean teardown when app is swiped away from recent apps.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        stopPlaybackService(pausePlayback = true)
        super.onTaskRemoved(rootIntent)
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun eventProperty(property: String) {}
    override fun eventProperty(property: String, value: Long) {}
    override fun eventProperty(property: String, value: Double) {}
    override fun eventProperty(property: String, value: String) {}
    override fun eventProperty(property: String, value: Boolean) {
        if (property == "pause") {
            val play = !value
            mainHandler.post {
                if (isPlaying != play) {
                    isPlaying = play
                    updateMediaSessionState()
                    val notification = buildNotification()
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    nm?.notify(NOTIFICATION_ID, notification)
                }
            }
        }
    }
    override fun event(eventId: Int) {}

    override fun onDestroy() {
        serviceScope.cancel()
        stopPlaybackService(pausePlayback = false)
        super.onDestroy()
    }
}
