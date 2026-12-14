package com.freedom.player.feature.player

import android.Manifest
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.data.WatchState
import com.freedom.player.core.data.SmartResume
import com.freedom.player.core.data.ResumePreference
import com.freedom.player.core.data.isNetworkPath
import com.freedom.player.core.network.fcast.*
import com.freedom.player.core.playback.FreedomVideoSurface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.freedom.player.core.ui.components.LoopState
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Reactive `statusBarsPadding()`/`navigationBarsPadding()` track the bar's *current*
 * live inset — ~0 while hidden, jumping to its real size the instant it's shown. Now
 * that the status/nav bars are touch-coupled again (see the LaunchedEffect below), that
 * jump happens in the same frame as our header/footer's own fade-in, so on top of the
 * intentional opacity fade the chrome was ALSO snapping to a new position — read live as
 * "the header still slides in/out" even after the chrome itself was switched to a plain
 * fade. This latches to the largest inset ever actually observed and never shrinks back
 * to 0 when the bar hides, so once it's captured (immediately — the bar starts shown
 * when a video first opens) the chrome's own position never moves again, only its
 * opacity fades; the OS's bar animation (confirmed via frame-by-frame video comparison
 * against MX Player to already be a smooth native fade) plays independently on top.
 */
/**
 * Remembers the physical display rotation (ROTATION_0, ROTATION_90, ROTATION_180, ROTATION_270)
 * reactively using DisplayManager.DisplayListener so 180-degree flips trigger instantaneous recomposition.
 */
@Composable


fun PlayerScreen(
    videoTitle: String,
    videoPath: String? = null,
    startPositionMs: Long = 0L,
    trackSwitchToken: Long = 0L,
    preserveWatchHistory: Boolean = false,
    bookmarkSeekToken: Long = 0L,
    startInPortrait: Boolean = false,
    startInYouTubePortrait: Boolean = false,
    expandToken: Int = 0,
    externalSubtitleUrls: List<String> = emptyList(),
    initialSettings: com.freedom.player.core.data.AppSettings? = null,
    // Reports the final live position/duration back to the caller, which must persist
    // it using a scope that outlives this composable (see handleBack below — this
    // screen's own rememberCoroutineScope() is cancelled as soon as it leaves
    // composition, which raced with the final save actually completing).
    initialSubtitleTrack: Int? = null,
    initialSubtitlePath: String? = null,
    onBack: (finalPositionMs: Long, finalDurationMs: Long, activePath: String?, activeTitle: String) -> Unit,
    // Fired once, from the polling loop, when mpv reaches end-of-file naturally (not a
    // manual back) — the default is to auto-advance to the next video in the current
    // folder (honoring that next video's own resume-dialog decision), falling back to
    // the folder view if this was the last video. Same "caller persists with its own
    // longer-lived scope" reasoning as onBack.
    onVideoEnded: (finalDurationMs: Long, inPortrait: Boolean, inYouTubePortrait: Boolean, activePath: String?, activeTitle: String) -> Unit = { _, _, _, _, _ -> },
    onOpenSettings: (currentPosMs: Long, openStudio: Boolean, activeSubTrack: Int?, activeSubPath: String?, activePath: String?, activeTitle: String, inPortrait: Boolean, inState2: Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onNextVideo: ((currentPosMs: Long, durationMs: Long, inPortrait: Boolean, inYouTubePortrait: Boolean, activePath: String?, activeTitle: String) -> Unit)? = null,
    onPreviousVideo: ((currentPosMs: Long, durationMs: Long, inPortrait: Boolean, inYouTubePortrait: Boolean, activePath: String?, activeTitle: String) -> Unit)? = null,
    onNextFolderVideo: ((currentPosMs: Long, durationMs: Long, inPortrait: Boolean, inYouTubePortrait: Boolean, activePath: String?, activeTitle: String) -> Unit)? = null,
    onPreviousFolderVideo: ((currentPosMs: Long, durationMs: Long, inPortrait: Boolean, inYouTubePortrait: Boolean, activePath: String?, activeTitle: String) -> Unit)? = null,
    castController: FCastController? = null,
    onKeepCastingAndBrowse: (() -> Unit)? = null,
    onPlaybackThumbnailCaptured: ((Bitmap) -> Unit)? = null,
    onMinimizeToMiniPlayer: ((title: String, path: String, positionMs: Long) -> Unit)? = null,
    slidingPlayerState: com.freedom.player.feature.player.miniplayer.SlidingPlayerState? = null,
    startPaused: Boolean = false,
    initialResumeWatchState: WatchState? = null,
    onInitialResumeConfirmed: ((startPosMs: Long) -> Unit)? = null,
    onCancelInitialResume: (() -> Unit)? = null,
    onVideoChanged: ((newTitle: String, newPath: String) -> Unit)? = null,
    onOrientationChanged: ((inPortrait: Boolean, inYouTubePortrait: Boolean) -> Unit)? = null,
    onSettingsUpdated: ((com.freedom.player.core.data.AppSettings) -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val store = remember { MediaLibraryStore(context) }
    var appSettingsState by remember { mutableStateOf(initialSettings ?: store.getInitialAppSettings()) }
    val effectiveSettings = appSettingsState

    var isInPipMode by remember {
        mutableStateOf(
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                activity?.isInPictureInPictureMode == true
            } else false
        )
    }

    DisposableEffect(activity) {
        val componentActivity = activity as? androidx.activity.ComponentActivity
        if (componentActivity != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val listener = androidx.core.util.Consumer<androidx.core.app.PictureInPictureModeChangedInfo> { info ->
                isInPipMode = info.isInPictureInPictureMode
            }
            componentActivity.addOnPictureInPictureModeChangedListener(listener)
            onDispose {
                componentActivity.removeOnPictureInPictureModeChangedListener(listener)
            }
        } else {
            onDispose {}
        }
    }

    val initialOrientation = if (startInPortrait || startInYouTubePortrait || expandToken > 0) PlayerOrientationMode.PORTRAIT else PlayerOrientationMode.LANDSCAPE
    val playerState = remember {
        PlayerState(videoTitle, videoPath, startPositionMs, effectiveSettings, initialOrientation).apply {
            if (startInYouTubePortrait || expandToken > 0) {
                orientationMode = PlayerOrientationMode.PORTRAIT
                panelOpen = true
            }
        }
    }
    var awaitingInitialResume by remember(videoPath, trackSwitchToken) {
        mutableStateOf(initialResumeWatchState != null)
    }
    var pendingResumeCandidate by remember(videoPath, trackSwitchToken) {
        mutableStateOf(
            if (initialResumeWatchState != null && videoPath != null) {
                ResumeCandidate(
                    path = videoPath,
                    title = videoTitle,
                    watchState = initialResumeWatchState,
                    exitOnCancel = true
                )
            } else {
                null
            }
        )
    }
    LaunchedEffect(awaitingInitialResume) {
        if (awaitingInitialResume) {
            playerState.controlsVisible = true
        }
    }
    val view = androidx.compose.ui.platform.LocalView.current

    LaunchedEffect(playerState, view, context) {
        playerState.onHapticFeedback = {
            com.freedom.player.core.ui.components.TactileHaptics.click(view, context)
        }
        playerState.onHapticSeek = {
            com.freedom.player.core.ui.components.TactileHaptics.click(view, context)
        }
        playerState.onHapticSeekbar = {
            com.freedom.player.core.ui.components.TactileHaptics.click(view, context)
        }
        playerState.onHapticTick = {
            com.freedom.player.core.ui.components.TactileHaptics.tick(view, context)
        }
        playerState.onHapticLock = {
            com.freedom.player.core.ui.components.TactileHaptics.heavyClick(view, context)
        }
    }

    val activeCastController = castController ?: remember { FCastController(context) }
    DisposableEffect(activeCastController) {
        onDispose {
            if (castController == null) {
                activeCastController.release()
            }
        }
    }
    var showExitWhileCastingDialog by remember { mutableStateOf(false) }

    // If an existing cast session is active when entering PlayerScreen, synchronize state
    LaunchedEffect(activeCastController) {
        if (activeCastController.state == CastConnectionState.CASTING) {
            playerState.isCasting = true
            playerState.castingDeviceName = activeCastController.connectedDeviceName
            playerState.castingProtocol = activeCastController.connectedProtocol
            MPVLib.command(arrayOf("set", "pause", "yes"))
            val path = videoPath
            val dev = activeCastController.activeDevice
            if (path != null && dev != null && activeCastController.currentFilePath != path) {
                activeCastController.castFile(dev, path, startPositionMs / 1000.0, videoTitle)
            }
        }
    }

    LaunchedEffect(activeCastController) {
        playerState.onCastSeek = { sec ->
            scope.launch { activeCastController.seek(sec) }
        }
        playerState.onCastPlayPause = { play ->
            scope.launch { if (play) activeCastController.resume() else activeCastController.pause() }
        }
        playerState.onCastVolume = { vol ->
            scope.launch { activeCastController.setVolume(vol.toDouble()) }
        }
    }

    // Subscribe to live receiver status packets
    LaunchedEffect(activeCastController) {
        activeCastController.playbackStatus.collect { status ->
            if (status != null && playerState.isCasting) {
                if (!playerState.isScrubbing) {
                    playerState.positionMs = (status.timeSeconds * 1000.0).toLong()
                }
                if (status.durationSeconds > 0) {
                    playerState.durationMs = (status.durationSeconds * 1000.0).toLong()
                }
                playerState.isPlaying = status.isPlaying
            }
        }
    }

    DisposableEffect(activeCastController) {
        onDispose {
            if (castController == null) {
                scope.launch { activeCastController.stopCasting() }
            }
        }
    }

    // FCast Receiver Bridge — allows remote senders to control FreedomPlayer and receive playback status
    val receiverManager = remember { FCastReceiverManager.getInstance(context) }
    val activeReceiverSession by receiverManager.activeSession.collectAsState()

    LaunchedEffect(Unit) {
        receiverManager.commands.collect { cmd ->
            when (cmd) {
                is FCastReceiverCommand.Pause -> {
                    playerState.pause()
                }
                is FCastReceiverCommand.Resume -> {
                    playerState.play()
                }
                is FCastReceiverCommand.Seek -> {
                    playerState.seekToTimestamp((cmd.seconds * 1000.0).toLong(), exact = true)
                }
                is FCastReceiverCommand.SetVolume -> {
                    val volPercent = (cmd.volume * 100.0).coerceIn(0.0, 100.0)
                    runCatching { MPVLib.setPropertyDouble("volume", volPercent) }
                }
                is FCastReceiverCommand.SetSpeed -> {
                    playerState.playbackSpeed = cmd.speed.toFloat()
                    runCatching { MPVLib.setPropertyDouble("speed", cmd.speed) }
                }
                is FCastReceiverCommand.Stop -> {
                    receiverManager.endActiveSession()
                    val curPath = playerState.videoPath ?: videoPath
                    val curTitle = playerState.videoTitle.ifBlank { videoTitle }
                    onBack(playerState.positionMs, playerState.durationMs, curPath, curTitle)
                }
            }
        }
    }

    LaunchedEffect(activeReceiverSession) {
        if (activeReceiverSession != null) {
            while (isActive) {
                receiverManager.sendPlaybackStatus(
                    timeSeconds = playerState.positionMs / 1000.0,
                    durationSeconds = playerState.durationMs / 1000.0,
                    isPlaying = playerState.isPlaying,
                    speed = playerState.playbackSpeed.toDouble()
                )
                kotlinx.coroutines.delay(500L)
            }
        }
    }

    fun handleDisconnectCast() {
        scope.launch {
            receiverManager.endActiveSession()
            activeCastController.stopCasting()
            playerState.isCasting = false
            playerState.castingDeviceName = null
            playerState.castingProtocol = null
            MPVLib.command(arrayOf("seek", (playerState.positionMs / 1000.0).toString(), "absolute+exact"))
            playerState.play()
            playerState.showToast("Casting stopped - playing on phone")
        }
    }

    LaunchedEffect(startInYouTubePortrait) {
        if (startInYouTubePortrait) {
            playerState.panelOpen = true
        }
    }

    LaunchedEffect(expandToken) {
        if (expandToken > 0) {
            playerState.orientationMode = PlayerOrientationMode.PORTRAIT
            playerState.panelOpen = true
        }
    }

    LaunchedEffect(playerState.orientationMode, playerState.panelOpen) {
        val inPortrait = playerState.orientationMode == PlayerOrientationMode.PORTRAIT
        val inState2 = inPortrait && playerState.panelOpen
        onOrientationChanged?.invoke(inPortrait, inState2)

        if (inState2) {
            // In State 2 (split portrait / comments & feed):
            // Release window brightness to system ambient brightness so reading is comfortable
            activity?.window?.attributes = activity?.window?.attributes?.apply {
                screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        } else {
            // In State 1 (Fullscreen Portrait) or Landscape:
            // Restore player brightness if rememberBrightness is true
            if (playerState.rememberBrightness) {
                val step = Math.round((playerState.brightnessLevel / 100f) * 15).toInt().coerceIn(0, 15)
                val effectiveBrightness = if (step == 0) 0.01f else (step / 15f).coerceIn(0.01f, 1f)
                activity?.window?.attributes = activity?.window?.attributes?.apply {
                    screenBrightness = effectiveBrightness
                }
            }
        }
    }

    LaunchedEffect(onNextVideo, onPreviousVideo, onNextFolderVideo, onPreviousFolderVideo, playerState.orientationMode, playerState.panelOpen) {
        val inPortrait = playerState.orientationMode == PlayerOrientationMode.PORTRAIT
        val inState2 = inPortrait && playerState.panelOpen
        playerState.onNextVideo = { pos, dur ->
            val curPath = playerState.videoPath ?: videoPath
            val curTitle = playerState.videoTitle.ifBlank { videoTitle }
            onNextVideo?.invoke(pos, dur, inPortrait, inState2, curPath, curTitle)
        }
        playerState.onPreviousVideo = { pos, dur ->
            val curPath = playerState.videoPath ?: videoPath
            val curTitle = playerState.videoTitle.ifBlank { videoTitle }
            onPreviousVideo?.invoke(pos, dur, inPortrait, inState2, curPath, curTitle)
        }
        playerState.onNextFolderVideo = { pos, dur ->
            val curPath = playerState.videoPath ?: videoPath
            val curTitle = playerState.videoTitle.ifBlank { videoTitle }
            onNextFolderVideo?.invoke(pos, dur, inPortrait, inState2, curPath, curTitle)
        }
        playerState.onPreviousFolderVideo = { pos, dur ->
            val curPath = playerState.videoPath ?: videoPath
            val curTitle = playerState.videoTitle.ifBlank { videoTitle }
            onPreviousFolderVideo?.invoke(pos, dur, inPortrait, inState2, curPath, curTitle)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            if (playerState.pendingPersistentBackgroundPlayEnable) {
                playerState.pendingPersistentBackgroundPlayEnable = false
                val updated = appSettingsState.copy(backgroundPlayDefault = true)
                appSettingsState = updated
                onSettingsUpdated?.invoke(updated)
                scope.launch { store.setAppSettings(updated) }
                playerState.updateEffectiveSettings(updated)
                playerState.backgroundPlay = true
                playerState.isSessionBackgroundPlayActive = false
                playerState.onBackgroundPlayChanged?.invoke(true)
                playerState.showToast("Background Play: Always On")
            } else {
                playerState.forceEnableBackgroundPlay()
            }
        } else {
            playerState.pendingPersistentBackgroundPlayEnable = false
            playerState.showToast("Notification permission required for background playback controls")
        }
    }

    DisposableEffect(playerState) {
        playerState.onCheckNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }
        playerState.onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        MediaPlaybackService.onSkipNextListener = {
            scope.launch(Dispatchers.Main) {
                playerState.onNextVideo?.invoke(playerState.positionMs, playerState.durationMs)
            }
        }
        MediaPlaybackService.onSkipPrevListener = {
            scope.launch(Dispatchers.Main) {
                playerState.onPreviousVideo?.invoke(playerState.positionMs, playerState.durationMs)
            }
        }
        MediaPlaybackService.onLoopStateChanged = { newLoop ->
            scope.launch(Dispatchers.Main) {
                playerState.loopState = newLoop
            }
        }
        MediaPlaybackService.onTrackChangedListener = { newTitle, newPath ->
            scope.launch(Dispatchers.Main) {
                playerState.videoTitle = newTitle
                playerState.videoPath = newPath
                playerState.positionMs = 0L
                playerState.durationMs = 0L
                playerState.hasSignaledEnd = false
                val ytChapters = com.freedom.player.core.network.youtube.YouTubeSessionStore
                    .getSession(newPath)?.resolved?.chapters?.map { ch ->
                        com.freedom.player.core.playback.MpvChapter(title = ch.title, timeMs = ch.startTimeMs)
                    }.orEmpty()
                playerState.embeddedChapters = ytChapters
                playerState.overrideEmbeddedChapters = false
                playerState.chapters = ytChapters
                val storageKey = com.freedom.player.core.network.youtube.YouTubeSessionStore
                    .getStableStorageKey(newPath) ?: newPath
                playerState.bookmarks = store.getBookmarks(storageKey)
                playerState.customChapters = store.getCustomChapters(storageKey)
                playerState.refreshEffectiveChapters()
                // Option A: Clean Auto-Reset - Every new video starts at 0° unflipped
                playerState.resetRotationAndFlip(showFeedback = false)
                if (!preserveWatchHistory && !newPath.startsWith("http://") && !newPath.startsWith("https://")) {
                    store.setLastPlayed(newPath, newTitle)
                }
            }
        }
        onDispose {
            playerState.onCheckNotificationPermission = null
            playerState.onRequestNotificationPermission = null
            MediaPlaybackService.onSkipNextListener = null
            MediaPlaybackService.onSkipPrevListener = null
            MediaPlaybackService.onLoopStateChanged = null
            MediaPlaybackService.onTrackChangedListener = null
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                activity?.window?.colorMode = android.content.pm.ActivityInfo.COLOR_MODE_DEFAULT
            }
            // Option A: Purge rotation & flip from native MPV on player exit
            runCatching { MPVLib.setPropertyInt("video-rotate", 0) }
            runCatching { MPVLib.command(arrayOf("vf", "remove", "hflip")) }
        }
    }

    LaunchedEffect(playerState.videoTitle, playerState.videoPath) {
        if (MediaPlaybackService.isServiceRunning) {
            val appSettings = store.getInitialAppSettings()
            MediaPlaybackService.start(
                context,
                playerState.videoTitle,
                playerState.isPlaying,
                playerState.positionMs,
                playerState.durationMs,
                playerState.videoPath,
                playerState.loopState,
                cleanTitle = appSettings.notificationCleanTitle,
                showThumbnail = appSettings.notificationShowThumbnail,
                customSlots = appSettings.notificationCustomSlots
            )
        }
    }

    LaunchedEffect(playerState.videoPath, playerState.chapters) {
        val path = playerState.videoPath ?: videoPath
        val chs = playerState.chapters
        if (!path.isNullOrBlank() && chs.isNotEmpty()) {
            FrameThumbnailer.preloadChapters(context, path, chs)
        }
    }
    suspend fun persistWatchState(finished: Boolean = false) {
        if (preserveWatchHistory) return
        val currentPath = playerState.videoPath ?: videoPath ?: return
        val currentTitle = playerState.videoTitle.ifBlank { videoTitle }
        val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(currentPath)
        if (isNetworkPath(currentPath) && ytSession == null) return
        val watchKey = ytSession?.let { "yt:${it.resolved.videoId}" } ?: currentPath
        val existing = store.getWatchState(watchKey)
        store.setWatchState(
            watchKey,
            WatchState(
                positionMs = if (finished) 0L else playerState.positionMs,
                durationMs = playerState.durationMs,
                isFinished = finished,
                lastPlayedAtMs = System.currentTimeMillis(),
                resumePreference = existing?.resumePreference ?: com.freedom.player.core.data.ResumePreference.ALWAYS_ASK,
                lastSubtitlePath = playerState.lastLoadedSubtitlePath ?: existing?.lastSubtitlePath
            )
        )
        if (ytSession == null) {
            store.setLastPlayed(currentPath, currentTitle)
        }
    }


    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val subDir = File(context.cacheDir, "subtitles").also { it.mkdirs() }
                    val tempFile = File(subDir, "sub_${System.currentTimeMillis()}.srt")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        tempFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    MPVLib.command(arrayOf("sub-add", tempFile.absolutePath, "select"))
                    playerState.subtitlesEnabled = true
                    playerState.lastLoadedSubtitlePath = tempFile.absolutePath
                    playerState.showToast("Subtitle loaded")
                }.onFailure {
                    playerState.showToast("Failed to load subtitle")
                }
            }
        }
    }

    LaunchedEffect(playerState.requestExternalSubtitle) {
        if (playerState.requestExternalSubtitle) {
            playerState.requestExternalSubtitle = false
            subtitlePickerLauncher.launch(arrayOf("*/*"))
        }
    }

    LaunchedEffect(playerState.lastLoadedSubtitlePath) {
        if (playerState.lastLoadedSubtitlePath != null) {
            persistWatchState()
        }
    }

    // Automatically load any external subtitles passed via intent (e.g. from Jellyfin)
    LaunchedEffect(externalSubtitleUrls) {
        if (externalSubtitleUrls.isNotEmpty()) {
            for (subUrl in externalSubtitleUrls) {
                MPVLib.command(arrayOf("sub-add", subUrl, "auto"))
            }
            playerState.subtitlesEnabled = true
        }
    }

    // Computed exactly once here, at the one composable that's mounted for the video's
    // entire session — never torn down by controlsVisible/panelOpen toggling the way
    // LandscapeTopBar/LandscapeBottomSection/PortraitTopBar/PortraitBottomControls/
    // PortraitBottomPanel are (each of those used to call
    // rememberLatchedSystemBarsPadding() itself, but Compose disposes their `remember`
    // state every time they're hidden, so the latch was silently restarting from 0 and
    // re-climbing on every single show — a small resize on every toggle, not just once
    // ever). Threaded down as a parameter instead of letting each of them call it.
    val latchedBars = rememberLatchedSystemBarsPadding()

    // The brightness swipe (both orientations) writes directly to
    // activity.window.attributes.screenBrightness — since this is one Activity with
    // Compose screens swapped inside it (not separate Activities per screen), that
    // override otherwise bleeds into the folder browser and every other screen once
    // set, with nothing ever resetting it. One reset here covers both chromes.

    PlayerAudioAndLifecycleEffects(
        playerState = playerState,
        videoPath = videoPath,
        context = context,
        activity = activity
    )
    // Restore the last brightness the user set in the player (not the system default) —
    // without this, every new video started at "use system brightness" because the
    // dispose effect above always resets the override before the next video's own
    // LaunchedEffect(Unit) here would run, so there was nothing to read the previous
    // level FROM. Applied to the window immediately so playback starts at the right
    // level instead of a flash of system brightness first.

    // Geometry-Aware Subtitle Engine:
    // When playback controls appear, dynamically lifts the subtitle above the bottom seekbar/controls
    // based on real measured geometry, video aspect ratio, and letterboxing, with an exact 9-10dp cushion.
    // In State 2 (Split Portrait / YouTube mode), subtitles are lifted above the YouTube scrubber and
    // time badge (~37dp) and font size is scaled down (sub-scale=0.85) to fit the compact 230dp video window.
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    LaunchedEffect(
        playerState.controlsVisible,
        playerState.panelOpen,
        playerState.liftSubtitlesAboveControls,
        playerState.subtitleLiftMode,
        playerState.subtitleManualLiftAmount,
        playerState.bottomControlsHeightPx,
        playerState.orientationMode,
        playerState.videoAspectRatio,
        appSettingsState.subtitleMarginY,
        appSettingsState.subtitleScale,
        configuration.orientation,
        configuration.screenWidthDp,
        configuration.screenHeightDp
    ) {
        val baseline = appSettingsState.subtitleMarginY
        val isPortrait = playerState.orientationMode == PlayerOrientationMode.PORTRAIT ||
                configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
        val inState2 = isPortrait && playerState.panelOpen

        // Proportioned font scaling in State 2 (Split Portrait / YouTube mode),
        // respecting the user's configured subtitleScale.
        val targetSubScale = SubtitleStyleEngine.computeEffectiveSubScale(
            baseScale = appSettingsState.subtitleScale,
            inState2 = inState2
        )
        MPVLib.setPropertyDouble("sub-scale", targetSubScale)

        val controlsHeightDp = if (playerState.bottomControlsHeightPx > 0) {
            with(density) { playerState.bottomControlsHeightPx.toDp().value }
        } else {
            0f
        }

        val dynamicMargin = SubtitleStyleEngine.computeDynamicMarginY(
            baselineMarginY = baseline,
            liftEnabled = playerState.liftSubtitlesAboveControls,
            liftMode = playerState.subtitleLiftMode,
            manualLiftAmount = playerState.subtitleManualLiftAmount,
            controlsVisible = playerState.controlsVisible,
            isPortrait = isPortrait,
            panelOpen = playerState.panelOpen,
            screenWidthDp = configuration.screenWidthDp.toFloat(),
            screenHeightDp = configuration.screenHeightDp.toFloat(),
            videoAspectRatio = playerState.videoAspectRatio,
            bottomControlsHeightDp = controlsHeightDp
        )

        MPVLib.setPropertyInt("sub-margin-y", dynamicMargin)
    }
    LaunchedEffect(initialSettings) {
        if (initialSettings != null) {
            appSettingsState = initialSettings
            playerState.syncUiFromSettings(initialSettings)
        }
    }
    LaunchedEffect(playerState.hdrMode) {
        store.saveHdrMode(playerState.hdrMode)
    }
    LaunchedEffect(startPaused) {
        if (startPaused) {
            playerState.pause()
        }
    }
    LaunchedEffect(Unit) {
        val appSettings = store.getAppSettings()
        appSettingsState = appSettings
        playerState.syncUiFromSettings(appSettings)

        if (appSettings.rememberBrightness) {
            val saved = store.getPlayerBrightness()
            if (saved != null) {
                val clampedSaved = saved.coerceIn(0.01f, 1f)
                playerState.brightnessLevel = (clampedSaved * 100).toInt()
                if (!playerState.panelOpen) {
                    activity?.window?.attributes = activity?.window?.attributes?.apply {
                        screenBrightness = clampedSaved
                    }
                }
            }
        }

        // Restore saved equalizer preset & register persist callback
        val savedEq = store.getEqualizerPreset()
        if (savedEq != "Custom") {
            playerState.applyEqualizerPreset(savedEq)
        } else {
            val savedGains = store.getEqualizerGainsSync()
            for (i in playerState.audioEqGains.indices) {
                playerState.audioEqGains[i] = savedGains.getOrElse(i) { 0 }
            }
            playerState.equalizerPreset = "Custom"
            playerState.applyAudioEqFilter()
        }
        playerState.onEqualizerChanged = { newPreset ->
            scope.launch {
                store.saveEqualizerState(newPreset, playerState.audioEqGains.toList())
                appSettingsState = appSettingsState.copy(defaultEqualizerPreset = newPreset, defaultAudioEqGains = playerState.audioEqGains.toList())
            }
        }
        playerState.onEqualizerGainsChanged = { newGains ->
            scope.launch {
                store.saveEqualizerState(playerState.equalizerPreset, newGains)
                appSettingsState = appSettingsState.copy(defaultEqualizerPreset = playerState.equalizerPreset, defaultAudioEqGains = newGains)
            }
        }
        playerState.onAudioDrcChanged = { enabled ->
            scope.launch {
                store.saveAudioDrc(enabled)
                appSettingsState = appSettingsState.copy(audioDrc = enabled)
            }
        }
        playerState.onAudioPitchCorrectionChanged = { enabled ->
            scope.launch {
                store.saveAudioPitchCorrection(enabled)
                appSettingsState = appSettingsState.copy(audioPitchCorrection = enabled)
            }
        }
        playerState.onVolumeBoostChanged = { enabled ->
            scope.launch {
                store.saveVolumeBoost(enabled)
                appSettingsState = appSettingsState.copy(enableVolumeBoost = enabled)
            }
        }
        playerState.onVideoFilterPresetChanged = { profile ->
            val updated = appSettingsState.copy(
                defaultVideoFilterPreset = profile.id,
                defaultVideoContrast = profile.contrast,
                defaultVideoBrightness = profile.brightness,
                defaultVideoGamma = profile.gamma,
                defaultVideoSaturation = profile.saturation,
                defaultVideoHue = profile.hue
            )
            appSettingsState = updated
            onSettingsUpdated?.invoke(updated)
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                store.saveVideoFilterProfile(
                    presetId = profile.id,
                    contrast = profile.contrast,
                    brightness = profile.brightness,
                    gamma = profile.gamma,
                    saturation = profile.saturation,
                    hue = profile.hue
                )
            }
        }
        playerState.onBackgroundPlayChanged = { _ ->
            // In-player quick toggles act strictly as session overrides and do not overwrite permanent App Settings
        }
        playerState.onAutoplayNextChanged = { enabled ->
            val updated = appSettingsState.copy(autoPlayNext = enabled)
            appSettingsState = updated
            onSettingsUpdated?.invoke(updated)
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                store.setAppSettings(updated)
            }
            playerState.updateEffectiveSettings(updated)
        }
        playerState.onUpdateDecoderPreference = { newProfile ->
            val updated = appSettingsState.copy(hardwareDecodingProfile = newProfile)
            appSettingsState = updated
            onSettingsUpdated?.invoke(updated)
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                store.setAppSettings(updated)
            }
        }
        playerState.onSubtitleSettingsUpdated = { updated ->
            appSettingsState = updated
            onSettingsUpdated?.invoke(updated)
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                store.setAppSettings(updated)
            }
        }

        // Restore audio engine preferences (Pitch preservation, DRC, preferred language)
        playerState.audioPitchCorrection = appSettings.audioPitchCorrection
        MPVLib.setPropertyString("audio-pitch-correction", if (appSettings.audioPitchCorrection) "yes" else "no")
        playerState.audioDrc = appSettings.audioDrc
        playerState.enableVolumeBoost = appSettings.enableVolumeBoost
        if (appSettings.audioDrc) {
            playerState.applyAudioEqFilter()
        }
        if (appSettings.defaultAudioLanguage.isNotBlank() && appSettings.defaultAudioLanguage != "auto") {
            MPVLib.setPropertyString("alang", appSettings.defaultAudioLanguage)
        }

        // Restore subtitle preferences & apply to MPV (only if not maintaining an active subtitle from playback session)
        if (initialSubtitleTrack == null && initialSubtitlePath == null) {
            playerState.setSubtitlesVisibility(appSettings.subtitlesEnabledByDefault, notifyUser = false)
            if (!appSettings.subtitlesEnabledByDefault) {
                MPVLib.setPropertyString("sid", "no")
            } else if (appSettings.defaultSubtitleLanguage != "auto" && appSettings.defaultSubtitleLanguage != "none") {
                MPVLib.setPropertyString("slang", appSettings.defaultSubtitleLanguage)
            }
        }
        playerState.syncUiFromSettings(appSettings)
        val startupInState2 = playerState.orientationMode == PlayerOrientationMode.PORTRAIT && playerState.panelOpen
        SubtitleStyleEngine.applyToMpv(
            appSettings,
            inState2 = startupInState2,
            applyMarginY = true,
            isBitmapOrPreservedAss = playerState.isBitmapOrPreservedAssSub
        )

        // Restore playback speed & loop defaults
        if (appSettings.defaultPlaybackSpeed != 1.0f) {
            playerState.playbackSpeed = appSettings.defaultPlaybackSpeed
            MPVLib.setPropertyDouble("speed", appSettings.defaultPlaybackSpeed.toDouble())
        }
        if (playerState.loopState == LoopState.SINGLE) {
            MPVLib.setPropertyString("loop-file", "inf")
        }

        // Restore video adjustments (MPV Video Equalizer & Texture Suite)
        if (appSettings.defaultVideoFilterPreset != "off") {
            val profile = com.freedom.player.core.data.VideoFilterPresets.getProfile(appSettings.defaultVideoFilterPreset)
            playerState.applyVideoFilter(profile)
        } else {
            MPVLib.setPropertyInt("brightness", appSettings.defaultVideoBrightness)
            MPVLib.setPropertyInt("contrast", appSettings.defaultVideoContrast)
            MPVLib.setPropertyInt("saturation", appSettings.defaultVideoSaturation)
            MPVLib.setPropertyInt("gamma", appSettings.defaultVideoGamma)
            MPVLib.setPropertyInt("hue", appSettings.defaultVideoHue)
        }
        if (appSettings.defaultVideoSharpen != 0) MPVLib.setPropertyDouble("sharpen", appSettings.defaultVideoSharpen.toDouble())
        if (appSettings.defaultVideoFilmGrain > 0) {
            MPVLib.setPropertyInt("deband-grain", kotlin.math.round((appSettings.defaultVideoFilmGrain * 2.56)).toInt())
            MPVLib.setPropertyString("deband", "yes")
        } else if (appSettings.defaultVideoDeband) {
            MPVLib.setPropertyString("deband", "yes")
        }
        if (appSettings.defaultVideoDenoise != "Off") {
            playerState.setDenoise(appSettings.defaultVideoDenoise)
        }

        // Option A: Clean Auto-Reset - Every newly mounted video starts at 0° and unflipped
        playerState.resetRotationAndFlip(showFeedback = false)
    }
    LaunchedEffect(playerState.landscapeControlsInCenter) {
        val appSettings = store.getAppSettings()
        if (appSettings.landscapeControlsInCenter != playerState.landscapeControlsInCenter) {
            store.setAppSettings(appSettings.copy(landscapeControlsInCenter = playerState.landscapeControlsInCenter))
        }
    }
    // Debounced persist: restarts on every brightnessLevel change (a drag emits many),
    // only the write after 300ms of no further change actually happens — avoids a
    // DataStore write per drag-frame while still saving promptly after the user lets go.
    LaunchedEffect(playerState.brightnessLevel) {
        delay(300)
        if (playerState.rememberBrightness) {
            val step = Math.round((playerState.brightnessLevel / 100f) * 15).toInt().coerceIn(0, 15)
            val effectiveBrightness = if (step == 0) 0.01f else (step / 15f).coerceIn(0.01f, 1f)
            store.setPlayerBrightness(effectiveBrightness)
        }
    }

    fun launchPlayTrack(
        newPath: String,
        newTitle: String,
        resumeMs: Long,
        durationMs: Long,
        skipPersistPrevious: Boolean = false
    ) {
        scope.launch {
            if (!skipPersistPrevious) {
                persistWatchState()
            }
            if (!preserveWatchHistory && !newPath.startsWith("http://") && !newPath.startsWith("https://")) {
                store.setLastPlayed(newPath, newTitle)
                store.recordPlaybackStart(newPath, newTitle, durationMs)
            }
            val ytChapters = com.freedom.player.core.network.youtube.YouTubeSessionStore
                .getSession(newPath)?.resolved?.chapters?.map { ch ->
                    com.freedom.player.core.playback.MpvChapter(title = ch.title, timeMs = ch.startTimeMs)
                }.orEmpty()
            playerState.embeddedChapters = ytChapters
            playerState.overrideEmbeddedChapters = false
            playerState.chapters = ytChapters
            playerState.videoTitle = newTitle
            playerState.videoPath = newPath
            playerState.positionMs = resumeMs
            playerState.durationMs = 0L
            playerState.hasSignaledEnd = false
            val storageKey = com.freedom.player.core.network.youtube.YouTubeSessionStore
                .getStableStorageKey(newPath) ?: newPath
            playerState.bookmarks = store.getBookmarks(storageKey)
            playerState.customChapters = store.getCustomChapters(storageKey)
            playerState.lastLoadedSubtitlePath = null
            playerState.currentSubtitleTrackId = null

            if (com.freedom.player.core.playback.FreedomVideoSurfaceState.isSurfaceAttached) {
                try {
                    val effectiveHwdec = when (appSettingsState.hardwareDecodingProfile) {
                    "mediacodec" -> "mediacodec"
                    "sw" -> "no"
                    "mediacodec-copy" -> "mediacodec-copy"
                    else -> "mediacodec"
                }
                MPVLib.setOptionString("hwdec-codecs", com.freedom.player.core.playback.MpvInitializer.MPV_HWDEC_CODECS_WHITELIST)
                MPVLib.setPropertyString("hwdec-codecs", com.freedom.player.core.playback.MpvInitializer.MPV_HWDEC_CODECS_WHITELIST)
                MPVLib.setPropertyString("hwdec", effectiveHwdec)
                if (MPVLib.getPropertyString("vo") != "gpu") {
                    MPVLib.setPropertyString("vo", "gpu")
                }
                val curVid = runCatching { MPVLib.getPropertyString("vid") }.getOrNull()
                if (curVid == "no" || curVid == "0") {
                    MPVLib.setPropertyString("vid", "auto")
                }
                MPVLib.setOptionString("vid", "auto")

                if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed() &&
                    com.freedom.player.core.network.NetworkPrivacyGate.isRemoteUri(newPath)
                ) {
                    android.util.Log.w("PlayerScreen", "Blocked remote track loadfile: Privacy Mode is active ($newPath)")
                } else {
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
                    playerState.isPlaying = true
                }
                } catch (e: Exception) {
                    android.util.Log.e("PlayerScreen", "Failed to loadfile in MPV for $newPath", e)
                }
            } else {
                // SurfaceView hasn't completed surfaceCreated yet on cold open;
                // FreedomVideoSurface.surfaceCreated will attachSurface -> set vo=gpu -> loadfile at playerState.positionMs.
                playerState.isPlaying = true
            }

            if (MediaPlaybackService.isServiceRunning) {
                MediaPlaybackService.playTrack(newTitle, newPath, resumeMs, issueLoadFile = false)
            }
            onVideoChanged?.invoke(newTitle, newPath)
        }
    }

    var lastHandledToken by remember { mutableStateOf<Long?>(null) }
    var lastLoadedPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(playerState.videoPath) {
        val curPath = playerState.videoPath
        val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(curPath)
        if (ytSession != null) {
            if (ytSession.resolved.chapters.isNotEmpty()) {
                val ytChapters = ytSession.resolved.chapters.map { ch ->
                    com.freedom.player.core.playback.MpvChapter(
                        title = ch.title,
                        timeMs = ch.startTimeMs
                    )
                }
                playerState.embeddedChapters = ytChapters
                playerState.refreshEffectiveChapters()
            }
            if (ytSession.resolved.captions.isNotEmpty() && com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
                // Wait until MPV has actually opened the remote stream before calling sub-add
                var waitTicks = 0
                while (waitTicks < 40) {
                    val trackCount = runCatching { MPVLib.getPropertyInt("track-list/count") ?: 0 }.getOrDefault(0)
                    val dur = runCatching { MPVLib.getPropertyDouble("duration") ?: 0.0 }.getOrDefault(0.0)
                    if (trackCount > 0 || dur > 0.0) break
                    kotlinx.coroutines.delay(250)
                    waitTicks++
                }
                val loadedFiles = com.freedom.player.core.network.youtube.YouTubeExtractorService
                    .downloadCaptionsToCache(
                        cacheDir = context.cacheDir,
                        videoId = ytSession.resolved.videoId,
                        captions = ytSession.resolved.captions
                    )
                loadedFiles.forEachIndexed { idx, (cap, localPath) ->
                    runCatching {
                        val flag = if (idx == 0 && playerState.effectiveSettings.subtitlesEnabledByDefault) "select" else "auto"
                        MPVLib.command(arrayOf("sub-add", localPath, flag, cap.languageName, cap.languageCode))
                    }.onFailure { err ->
                        android.util.Log.w("PlayerScreen", "sub-add failed for ${cap.languageCode}: ${err.message}")
                    }
                }
                if (loadedFiles.isNotEmpty()) {
                    playerState.getSubtitleTracks()
                    playerState.trackListVersion++
                    if (playerState.effectiveSettings.subtitlesEnabledByDefault) {
                        playerState.setSubtitlesVisibility(true, notifyUser = false)
                    }
                }
            }
        }
    }

    LaunchedEffect(playerState) {
        playerState.onSelectYouTubeQuality = { qualityIdx ->
            val curPath = playerState.videoPath ?: videoPath
            val updated = com.freedom.player.core.network.youtube.YouTubeSessionStore.selectQuality(curPath, qualityIdx)
            val newQ = updated?.activeQuality
            if (newQ != null && com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
                val resumeMs = playerState.positionMs.coerceAtLeast(0L)
                playerState.videoPath = newQ.videoUrl
                runCatching {
                    MPVLib.setOptionString("start", if (resumeMs > 0L) (resumeMs / 1000.0).toString() else "none")
                    MPVLib.command(arrayOf("loadfile", newQ.videoUrl, "replace"))
                    MPVLib.setPropertyBoolean("pause", false)
                    playerState.isPlaying = true
                }
                playerState.showToast("Quality: ${newQ.label}")
            }
        }
        playerState.onSelectYouTubeAudioTrack = { audioIdx ->
            val curPath = playerState.videoPath ?: videoPath
            val updated = com.freedom.player.core.network.youtube.YouTubeSessionStore.selectAudioTrack(curPath, audioIdx)
            val newAudio = updated?.activeAudioTrack
            if (newAudio != null && com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
                runCatching {
                    val count = MPVLib.getPropertyInt("track-list/count") ?: 0
                    val prevAid = MPVLib.getPropertyInt("aid")
                    val wasExternal = prevAid != null && (0 until count).any { i ->
                        MPVLib.getPropertyString("track-list/$i/type") == "audio" &&
                            MPVLib.getPropertyInt("track-list/$i/id") == prevAid &&
                            MPVLib.getPropertyBoolean("track-list/$i/external") == true
                    }
                    MPVLib.command(
                        arrayOf(
                            "audio-add",
                            newAudio.url,
                            "select",
                            newAudio.label,
                            newAudio.languageCode.ifBlank { "und" }
                        )
                    )
                    if (wasExternal && prevAid != null) {
                        MPVLib.command(arrayOf("audio-remove", prevAid.toString()))
                    }
                    MPVLib.setPropertyBoolean("mute", false)
                    if (playerState.currentAudioTrackId == null) {
                        playerState.currentAudioTrackId = prevAid ?: 1
                    }
                    playerState.youTubeAudioTrackVersion++
                    playerState.trackListVersion++
                }
                scope.launch {
                    kotlinx.coroutines.delay(350L)
                    playerState.getAudioTracks()
                    playerState.youTubeAudioTrackVersion++
                    playerState.trackListVersion++
                }
                playerState.showToast("Audio: ${newAudio.label}")
            }
        }
        playerState.onSelectYouTubeRelatedVideo = { related ->
            if (!com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
                playerState.showToast("Blocked: Privacy Mode is active")
            } else if (playerState.resolvingRelatedVideoId == null) {
                playerState.resolvingRelatedVideoId = related.videoId
                scope.launch {
                    val res = com.freedom.player.core.network.youtube.YouTubeExtractorService.resolveVideo(
                        urlOrId = related.url,
                        preferredMaxHeight = appSettingsState.youtubeDefaultQualityHeight,
                        preferredCodec = appSettingsState.youtubePreferredCodec
                    )
                    playerState.resolvingRelatedVideoId = null
                    res.onSuccess { resolved ->
                        val session = com.freedom.player.core.network.youtube.YouTubeSessionStore.registerResolvedVideo(resolved)
                        val streamUrl = session.activeQuality?.videoUrl
                        if (streamUrl != null) {
                            persistWatchState()
                            val existingWatchState = store.getWatchState("yt:${resolved.videoId}")
                            when (val decision = SmartResume.decide(existingWatchState, appSettingsState.resumePlaybackMode)) {
                                is SmartResume.Decision.Ask -> {
                                    pendingResumeCandidate = ResumeCandidate(streamUrl, resolved.title, decision.watchState)
                                }
                                is SmartResume.Decision.StartFresh -> {
                                    launchPlayTrack(streamUrl, resolved.title, 0L, resolved.durationMs, skipPersistPrevious = true)
                                }
                                is SmartResume.Decision.ResumeAutomatically -> {
                                    launchPlayTrack(streamUrl, resolved.title, decision.watchState.positionMs, resolved.durationMs, skipPersistPrevious = true)
                                }
                            }
                        }
                    }.onFailure { err ->
                        playerState.showToast(err.message ?: "Failed to load related video")
                    }
                }
            }
        }
        playerState.onRefreshExpiredYouTubeStream = { resumePosMs ->
            val curPath = playerState.videoPath ?: videoPath
            val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(curPath)
            if (ytSession != null && com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
                val targetHeight = ytSession.activeQuality?.height ?: appSettingsState.youtubeDefaultQualityHeight
                playerState.showToast("Refreshing expired YouTube stream...")
                scope.launch {
                    val res = com.freedom.player.core.network.youtube.YouTubeExtractorService.resolveVideo(
                        urlOrId = ytSession.resolved.canonicalUrl,
                        preferredMaxHeight = targetHeight,
                        preferredCodec = appSettingsState.youtubePreferredCodec
                    )
                    res.onSuccess { resolved ->
                        val matchingIdx = resolved.qualities.indexOfFirst { it.height <= targetHeight }
                            .takeIf { it >= 0 } ?: resolved.defaultQualityIndex
                        val refreshed = com.freedom.player.core.network.youtube.YouTubeSessionStore
                            .registerResolvedVideo(resolved, matchingIdx, ytSession.activeAudioTrackIndex)
                        val newQ = refreshed.activeQuality
                        if (newQ != null && com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
                            playerState.videoPath = newQ.videoUrl
                            runCatching {
                                MPVLib.setOptionString("start", if (resumePosMs > 0L) (resumePosMs / 1000.0).toString() else "none")
                                MPVLib.command(arrayOf("loadfile", newQ.videoUrl, "replace"))
                                MPVLib.setPropertyBoolean("pause", false)
                                playerState.isPlaying = true
                            }
                        }
                    }.onFailure { err ->
                        playerState.showToast(err.message ?: "Failed to refresh YouTube stream")
                    }
                }
            }
        }
    }

    LaunchedEffect(videoPath, trackSwitchToken, startPositionMs, awaitingInitialResume) {
        if (videoPath != null && !awaitingInitialResume) {
            val currentMpvPath = runCatching { MPVLib.getPropertyString("path") }.getOrNull()
            val isSamePath = currentMpvPath != null && (currentMpvPath == videoPath || currentMpvPath.trimEnd('/') == videoPath.trimEnd('/'))
            val isTokenChanged = lastHandledToken != null && lastHandledToken != trackSwitchToken
            val isPathChanged = lastLoadedPath != null && lastLoadedPath != videoPath
            val isStartOverNeeded = isSamePath && bookmarkSeekToken == 0L && startPositionMs == 0L && (runCatching { MPVLib.getPropertyDouble("time-pos") ?: 0.0 }.getOrDefault(0.0)) > 1.0

            if (!isSamePath || isTokenChanged || isPathChanged || isStartOverNeeded) {
                lastHandledToken = trackSwitchToken
                lastLoadedPath = videoPath
                launchPlayTrack(videoPath, videoTitle, startPositionMs, 0L)
            } else {
                lastHandledToken = trackSwitchToken
                lastLoadedPath = videoPath
            }
        }
    }

    LaunchedEffect(bookmarkSeekToken) {
        if (bookmarkSeekToken != 0L && videoPath != null) {
            val currentMpvPath = runCatching { MPVLib.getPropertyString("path") }.getOrNull()
            val isSamePath = currentMpvPath != null && (currentMpvPath == videoPath || currentMpvPath.trimEnd('/') == videoPath.trimEnd('/'))
            if (isSamePath) {
                runCatching {
                    MPVLib.command(arrayOf("seek", (startPositionMs / 1000.0).toString(), "absolute"))
                    MPVLib.setPropertyBoolean("pause", false)
                }
                playerState.positionMs = startPositionMs
                playerState.isPlaying = true
            }
        }
    }

    // Orientation lock follows the active mode. Activity requestedOrientation is set, and
    // SurfaceView handles the rotation animation natively without tearing down the EGL pipeline.
    val targetIsLandscape = playerState.orientationMode == PlayerOrientationMode.LANDSCAPE
    
    androidx.compose.runtime.LaunchedEffect(targetIsLandscape) {
        activity?.requestedOrientation = if (targetIsLandscape) {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    // "Status bar visible when controls shown, hides with controls on timeout" per
    // design-choices.md — without this, Compose hiding its own chrome (top/bottom bars)
    // left Android's real status/navigation bars sitting on screen regardless, which
    // isn't a true auto-hide. This only applies to LANDSCAPE — the Portrait Mode section
    // is explicit that status/nav bars "shall not be hidden, shall always be shown" in
    // both portrait states, unlike landscape.

    PlayerSystemBarsEffect(
        playerState = playerState,
        activity = activity
    )

    // Drives PlayerState.isPlaying from mpv's real "pause" property (observation started
    // once in MainActivity) instead of letting Compose taps optimistically guess at it.

    PlayerPlaybackTicker(
        playerState = playerState,
        videoPath = videoPath,
        initialSubtitlePath = initialSubtitlePath,
        initialSubtitleTrack = initialSubtitleTrack,
        store = store,
        startInPortrait = startInPortrait,
        onVideoEnded = onVideoEnded,
        onPlaybackThumbnailCaptured = onPlaybackThumbnailCaptured,
        onPersistWatchState = { finished -> persistWatchState(finished) }
    )

    fun activePath(): String? = playerState.videoPath ?: videoPath
    fun activeStorageKey(): String? = activePath()?.let {
        com.freedom.player.core.network.youtube.YouTubeSessionStore.getStableStorageKey(it) ?: it
    }

    fun handleAddBookmark(note: String, posMs: Long = playerState.positionMs) {
        val path = activeStorageKey() ?: return
        scope.launch {
            val bm = store.addBookmark(path, posMs, note)
            val liveBmp = runCatching { `is`.xyz.mpv.MPVLib.grabThumbnail(384) }.getOrNull()
            if (liveBmp != null) {
                FrameThumbnailer.saveBookmarkThumbnail(context, bm.id, liveBmp)
            }
            playerState.bookmarks = store.getBookmarks(path)
            // Auto-select the Bookmarks tab so the one just created is actually visible
            playerState.activePanelTab = "bookmarks"
            playerState.showToast("Bookmark added at ${formatClockShort(posMs)}")
        }
    }

    fun handleDeleteBookmark(bookmarkId: String) {
        val path = activeStorageKey() ?: return
        scope.launch {
            FrameThumbnailer.deleteBookmarkThumbnail(context, bookmarkId)
            store.removeBookmark(path, bookmarkId)
            playerState.bookmarks = store.getBookmarks(path)
            playerState.showToast("Bookmark deleted")
        }
    }

    fun handleUpdateBookmark(bookmarkId: String, newPosMs: Long, newNote: String) {
        val path = activeStorageKey() ?: return
        scope.launch {
            store.updateBookmark(path, bookmarkId, newPosMs, newNote)
            playerState.bookmarks = store.getBookmarks(path)
            playerState.showToast("Bookmark updated")
        }
    }

    fun handleAddChapter(title: String, timeMs: Long = playerState.positionMs) {
        val path = activeStorageKey() ?: return
        scope.launch {
            store.addCustomChapter(path, timeMs, title)
            playerState.customChapters = store.getCustomChapters(path)
            playerState.overrideEmbeddedChapters = true
            playerState.refreshEffectiveChapters()
            playerState.activePanelTab = "chapters"
            playerState.showToast("Chapter added: $title")
        }
    }

    fun handleDeleteChapter(chapterId: String) {
        val path = activeStorageKey() ?: return
        scope.launch {
            store.removeCustomChapter(path, chapterId)
            playerState.customChapters = store.getCustomChapters(path)
            playerState.refreshEffectiveChapters()
            playerState.showToast("Chapter deleted")
        }
    }

    fun handleUpdateChapter(chapterId: String, newTimeMs: Long, newTitle: String) {
        val path = activeStorageKey() ?: return
        scope.launch {
            store.updateCustomChapter(path, chapterId, newTimeMs, newTitle)
            playerState.customChapters = store.getCustomChapters(path)
            playerState.refreshEffectiveChapters()
            playerState.showToast("Chapter updated")
        }
    }

    fun handleClearCustomChapters() {
        val path = activeStorageKey() ?: return
        scope.launch {
            store.clearCustomChapters(path)
            playerState.customChapters = emptyList()
            playerState.overrideEmbeddedChapters = false
            playerState.refreshEffectiveChapters()
            playerState.showToast("Custom chapters cleared")
        }
    }

    fun handleRestoreOriginalChapters() {
        playerState.overrideEmbeddedChapters = false
        playerState.refreshEffectiveChapters()
        playerState.showToast("Restored original video chapters")
    }

    fun handleConvertBookmarksToChapters() {
        val path = activeStorageKey() ?: return
        if (playerState.bookmarks.isEmpty()) {
            playerState.showToast("No bookmarks to convert")
            return
        }
        scope.launch {
            val sortedBookmarks = playerState.bookmarks.sortedBy { it.positionMs }
            val newChapters = mutableListOf<com.freedom.player.core.data.CustomChapter>()
            val now = System.currentTimeMillis()

            // If first bookmark does not start at 00:00 (tolerance: > 1000ms), auto-insert "Intro" at 0ms
            if (sortedBookmarks.first().positionMs > 1000L) {
                newChapters.add(
                    com.freedom.player.core.data.CustomChapter(
                        id = "${path.hashCode()}_0_${now}_intro",
                        timeMs = 0L,
                        title = "Intro",
                        createdAtMs = now
                    )
                )
            }

            sortedBookmarks.forEachIndexed { index, bm ->
                newChapters.add(
                    com.freedom.player.core.data.CustomChapter(
                        id = "${path.hashCode()}_${bm.positionMs}_${now}_$index",
                        timeMs = bm.positionMs,
                        title = bm.note.ifBlank { "Chapter ${newChapters.size + 1}" },
                        createdAtMs = now
                    )
                )
            }

            store.setCustomChapters(path, newChapters)
            playerState.customChapters = newChapters
            playerState.overrideEmbeddedChapters = true
            playerState.refreshEffectiveChapters()
            playerState.activePanelTab = "chapters"
            playerState.showToast("Created ${newChapters.size} chapters from bookmarks")
        }
    }

    fun handleExportChapters() {
        val path = videoPath ?: return
        if (playerState.chapters.isEmpty()) {
            playerState.showToast("No chapters to export")
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                val videoFile = File(path)
                val parentDir = videoFile.parentFile ?: context.cacheDir
                val exportFile = File(parentDir, "${videoFile.nameWithoutExtension}.chapters.txt")

                val sb = StringBuilder()
                sb.append(";FFMETADATA1\n")
                sb.append("title=${videoFile.nameWithoutExtension}\n\n")

                playerState.chapters.forEachIndexed { index, ch ->
                    val nextTimeMs = playerState.chapters.getOrNull(index + 1)?.timeMs ?: playerState.durationMs
                    sb.append("[CHAPTER]\n")
                    sb.append("TIMEBASE=1/1000\n")
                    sb.append("START=${ch.timeMs}\n")
                    sb.append("END=${nextTimeMs.coerceAtLeast(ch.timeMs)}\n")
                    sb.append("title=${ch.title}\n\n")
                }

                exportFile.writeText(sb.toString())
                withContext(Dispatchers.Main) {
                    playerState.showToast("Exported to: ${exportFile.name}")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    playerState.showToast("Export failed: ${e.localizedMessage}")
                }
            }
        }
    }

    // Deliberately does NOT save here — this composable's own scope is about to be
    // cancelled as part of leaving composition, so a save launched here can lose the
    // race against that cancellation. The caller persists using a longer-lived scope.
    fun handleBack() {
        val currentPath = playerState.videoPath ?: videoPath
        val currentTitle = playerState.videoTitle.ifBlank { videoTitle }
        try {
            MPVLib.command(arrayOf("stop"))
        } catch (e: Exception) {
            android.util.Log.w("PlayerScreen", "Failed to issue MPV stop on back", e)
        }
        MediaPlaybackService.stop(context)
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onBack(playerState.positionMs, playerState.durationMs, currentPath, currentTitle)
    }

    // Hardware back always closes this Activity by default with no back stack of its own.
    // When casting is active, prompts the user to prevent accidental disconnects.
    BackHandler(enabled = !isInPipMode) {
        val activeResume = pendingResumeCandidate
        if (activeResume != null) {
            if (activeResume.exitOnCancel) {
                pendingResumeCandidate = null
                awaitingInitialResume = false
                onCancelInitialResume?.invoke() ?: handleBack()
            } else {
                pendingResumeCandidate = null
            }
        } else if (playerState.isCasting) {
            showExitWhileCastingDialog = true
        } else if (playerState.isFilmstripGalleryOpen) {
            playerState.closeFilmstripGallery()
        } else if (playerState.isLandscapeSidebarOpen) {
            playerState.isLandscapeSidebarOpen = false
            if (!playerState.isPlaying) {
                playerState.controlsVisible = true
            }
        } else if (playerState.orientationMode == PlayerOrientationMode.LANDSCAPE) {
            handleBack()
        } else if (playerState.panelOpen) {
            playerState.panelOpen = false
        } else {
            handleBack()
        }
    }

    // The video surface is hosted ONCE, at this single stable composition slot, for the
    // entire lifetime of PlayerScreen. Only its size/position (via Modifier) changes when
    // toggling landscape<->portrait or opening/closing the chapters panel — Compose just
    // relays out the same SurfaceView (mpv handles a live resize natively), so switching
    // modes never destroys/recreates the surface and never reloads the file.
    val baseColors = com.freedom.player.core.ui.LocalFreedomColors.current
    val playerUiColors = remember(baseColors, effectiveSettings.appTheme) {
        if (effectiveSettings.appTheme.equals("light", ignoreCase = true)) {
            com.freedom.player.core.ui.getFreedomColors("dark").copy(
                accent = baseColors.accent,
                playerAccent = baseColors.playerAccent,
                badgeColor = baseColors.badgeColor,
                volumeColor = baseColors.volumeColor,
                brightnessColor = baseColors.brightnessColor
            )
        } else {
            baseColors
        }
    }

    CompositionLocalProvider(com.freedom.player.core.ui.LocalFreedomColors provides playerUiColors) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Derived from the *actual measured* container shape, not directly from
        // playerState.orientationMode — orientationMode only drives the real OS
        // rotation request (below); the physical window doesn't resize instantly when
        // that's set, it takes Android a few frames to actually apply it. Picking the
        // chrome/box-shape from the state flag directly meant the new-shaped UI could
        // render inside the still-old-shaped container for those frames (visible as
        // overlapping/mismatched "several windows" during the transition). Reading it
        // from maxWidth/maxHeight instead means the displayed UI always matches
        // whatever the container's real shape actually is right now.
        val isDeviceLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val isTargetLandscape = playerState.orientationMode == PlayerOrientationMode.LANDSCAPE
        // Chrome/state uses target mode so UI chrome exits before rotation; physical SurfaceView geometry
        // follows the ACTUAL measured window shape (isPhysicalPortrait) so switching Portrait -> Landscape
        // never stretches the SurfaceView to full portrait height (1080x2400) before OS rotation finishes.
        val isPortrait = !isTargetLandscape && !isDeviceLandscape
        val isPhysicalPortrait = !isDeviceLandscape || maxWidth < maxHeight
        val rawSettledLandscape = isTargetLandscape && isDeviceLandscape && maxWidth >= maxHeight
        val enteredFromPortrait = remember { configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE }
        var isLandscapeSettled by remember { mutableStateOf(!enteredFromPortrait && rawSettledLandscape) }

        LaunchedEffect(rawSettledLandscape) {
            if (rawSettledLandscape) {
                if (!isLandscapeSettled) {
                    // Shield chrome during Android WindowManager ScreenRotationAnimation (250-300ms)
                    // so the rotating window buffer remains clean black with zero diagonal glitching
                    delay(280)
                    isLandscapeSettled = true
                }
            } else {
                isLandscapeSettled = false
            }
        }
        var wasLandscape by remember { mutableStateOf(isDeviceLandscape) }
        LaunchedEffect(isDeviceLandscape) {
            if (isDeviceLandscape) {
                wasLandscape = true
                playerState.isLandscapeSidebarOpen = false
                if (playerState.panelOpen) {
                    playerState.panelOpen = false
                }
                onOrientationChanged?.invoke(false, false)
            } else if (wasLandscape) {
                // Exiting device landscape into portrait:
                // Option A: Leaving fullscreen landscape ALWAYS transitions into State 1 (Fullscreen Portrait)
                wasLandscape = false
                playerState.orientationMode = PlayerOrientationMode.PORTRAIT
                playerState.panelOpen = false
                playerState.isLandscapeSidebarOpen = false
                onOrientationChanged?.invoke(true, false)
            }
        }
        val rootMaxWidthDp = maxWidth.value
        // Landscape side panel width: 40% of available width, capped at 340dp on wide screens/tablets
        val sidebarWidth = if (!isPhysicalPortrait) (maxWidth * 0.40f).coerceAtMost(340.dp) else 0.dp

        // Animate video height and top offset in portrait:
        // State 1 (fullscreen): video fills screen from 0.dp to maxHeight.
        // State 2 (YouTube mode): video top snaps below status bar, height adapts to video aspect ratio (zero letterboxing).
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val (portraitMin16x9Dp, portraitNaturalTallDp) = resolvePortraitVideoHeightsDp(
            containerWidthDp = maxWidth.value,
            containerHeightDp = maxHeight.value,
            videoAspectRatio = playerState.videoAspectRatio
        )
        val standard16x9Height = if (isPhysicalPortrait) portraitMin16x9Dp.dp else maxHeight
        val staticPortraitVideoHeight = if (isPhysicalPortrait) portraitNaturalTallDp.dp else maxHeight

        // Video squeeze behavior: squeezes when chapters/bookmarks panel is active AND layout preference is set to "squeeze"
        val shouldSqueezeLandscape = !isPhysicalPortrait && (
            (playerState.isLandscapeSidebarOpen && playerState.chaptersPanelLayout == "squeeze") ||
            (playerState.threeDotMenuOpen && playerState.activeMenuPage == PlaybackMenuPage.BOOKMARKS && playerState.chaptersPanelLayout == "squeeze")
        )
        val landscapeSqueezeProgress by animateFloatAsState(
            targetValue = if (shouldSqueezeLandscape) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (shouldSqueezeLandscape) 280 else 250,
                easing = FastOutSlowInEasing
            ),
            label = "landscapeSqueezeProgress"
        )
        val animatedLandscapeSidebarSpace by animateDpAsState(
            targetValue = if (shouldSqueezeLandscape) sidebarWidth else 0.dp,
            animationSpec = tween(
                durationMillis = if (shouldSqueezeLandscape) 280 else 250,
                easing = FastOutSlowInEasing
            ),
            label = "animatedLandscapeSidebarSpace"
        )
        val landscapeSqueezeScale = if (!isPortrait && maxWidth > sidebarWidth && maxWidth.value > 0f) {
            ((maxWidth - sidebarWidth) / maxWidth).coerceIn(0.1f, 1f)
        } else 1f

        // -----------------------------------------------------------------------------------------
        // SINGLE PERSISTENT VIDEO SURFACE (Mounted once, never unmounted across orientation/mode changes)
        // -----------------------------------------------------------------------------------------
        val portraitMaxHeightPx = with(density) { maxHeight.toPx() }
        val portraitStatusBarTopPx = with(density) { statusBarTop.toPx() }
        val portraitActiveVideoHeightPx = with(density) { staticPortraitVideoHeight.toPx() }
        val portraitState1VideoTopPx = ((portraitMaxHeightPx - portraitActiveVideoHeightPx) / 2f).coerceAtLeast(0f)
        val calculatedVideoTravelPx = (portraitState1VideoTopPx - portraitStatusBarTopPx).coerceAtLeast(0f)

        val videoSurfaceModifier = if (isInPipMode) {
            Modifier.fillMaxSize()
        } else if (isPhysicalPortrait) {
            Modifier
                .align(Alignment.TopStart)
                .padding(top = statusBarTop)
                .fillMaxWidth()
                .height(staticPortraitVideoHeight)
                .graphicsLayer {
                    val p = playerState.portraitDragFraction ?: playerState.portraitMotionProgress
                    val travel = if (playerState.portraitVideoTravelPx > 0f) playerState.portraitVideoTravelPx else calculatedVideoTravelPx
                    val minPx = with(density) { portraitMin16x9Dp.dp.toPx() }.coerceAtLeast(1f)
                    val tallPx = portraitActiveVideoHeightPx.coerceAtLeast(1f)
                    val livePx = (playerState.portraitVideoHeightDp?.let { with(density) { it.dp.toPx() } } ?: tallPx)
                        .coerceIn(minPx, tallPx)
                    val targetScale = (livePx / tallPx).coerceIn(0.1f, 1f)
                    val s = 1f - p * (1f - targetScale)
                    scaleX = s
                    scaleY = s
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                    translationY = (1f - p) * travel
                }
        } else {
            Modifier
                .align(Alignment.TopStart)
                .fillMaxSize()
                .graphicsLayer {
                    val p = landscapeSqueezeProgress
                    val scale = 1f - p * (1f - landscapeSqueezeScale)
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                }
        }

        Box(modifier = videoSurfaceModifier) {
            FreedomVideoSurface(
                modifier = Modifier.fillMaxSize(),
                videoPath = playerState.videoPath ?: videoPath,
                hwdecProfile = appSettingsState.hardwareDecodingProfile,
                mpvLogLevel = appSettingsState.mpvLogLevel,
                isPrivacyMode = appSettingsState.privacyMode,
                deferInitialLoad = awaitingInitialResume,
                audioUrl = com.freedom.player.core.network.youtube.YouTubeSessionStore.getAudioUrlForPath(playerState.videoPath ?: videoPath),
                getResumePositionMs = { playerState.positionMs }
            )

            SubtitlePillOverlay(
                state = playerState,
                settings = appSettingsState,
                isInPipMode = isInPipMode
            )

            if (!isInPipMode && playerState.isCasting) {
                val oledDimAlpha = if (playerState.controlsVisible) 0.85f else 0.98f
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = oledDimAlpha)),
                    contentAlignment = Alignment.Center
                ) {
                    CastingActiveBanner(
                        state = playerState,
                        onDisconnect = ::handleDisconnectCast,
                        showDisconnectButton = false
                    )
                }
            }
        }

        if (isInPipMode) {
            // Chrome is hidden in PiP mode; video fills PiP window
        } else if (isPortrait) {
            val handleMinimize = {
                val currentPath = playerState.videoPath ?: videoPath
                if (onMinimizeToMiniPlayer != null && currentPath != null) {
                    playerState.isMinimizingToMiniPlayer = true
                    playerState.orientationMode = PlayerOrientationMode.PORTRAIT
                    playerState.panelOpen = true
                    onMinimizeToMiniPlayer(playerState.videoTitle, currentPath, playerState.positionMs)
                } else {
                    playerState.panelOpen = false
                }
            }
            YouTubePortraitMotionHost(
                playerState = playerState,
                maxHeight = maxHeight,
                maxWidth = maxWidth,
                statusBarTop = statusBarTop,
                staticPortraitVideoHeight = staticPortraitVideoHeight,
                animationScale = appSettingsState.animationScale,
                swipeDownAction = appSettingsState.portraitSwipeDownAction,
                slidingPlayerState = slidingPlayerState,
                onMinimizeToMiniPlayer = handleMinimize,
                onSwitchToLandscape = {
                    playerState.orientationMode = PlayerOrientationMode.LANDSCAPE
                    playerState.panelOpen = false
                    playerState.isLandscapeSidebarOpen = false
                    onOrientationChanged?.invoke(false, false)
                },
                videoSurface = {},
                state1Controls = {
                    PortraitVideoChrome(
                        state = playerState,
                        onBack = ::handleBack,
                        onSwitchToLandscape = {
                            playerState.orientationMode = PlayerOrientationMode.LANDSCAPE
                            playerState.panelOpen = false
                            playerState.isLandscapeSidebarOpen = false
                            onOrientationChanged?.invoke(false, false)
                        },
                        latchedBars = latchedBars,
                        onOpenSettings = {
                            val currentSid = runCatching { MPVLib.getPropertyInt("sid") }.getOrNull()
                            val curPath = playerState.videoPath ?: videoPath
                            val curTitle = playerState.videoTitle.ifBlank { videoTitle }
                            onOpenSettings(playerState.positionMs, false, currentSid, playerState.lastLoadedSubtitlePath, curPath, curTitle, true, false)
                        }
                    )
                },
                state2Controls = {
                    YouTubePortraitVideoOverlay(
                        state = playerState,
                        onCollapse = {
                            playerState.panelOpen = false
                        },
                        onMinimizeToMiniPlayer = handleMinimize,
                        onSwitchToLandscape = {
                            playerState.orientationMode = PlayerOrientationMode.LANDSCAPE
                            playerState.panelOpen = false
                            playerState.isLandscapeSidebarOpen = false
                            onOrientationChanged?.invoke(false, false)
                        },
                        latchedBars = latchedBars,
                        onOpenSettings = {
                            val currentSid = runCatching { MPVLib.getPropertyInt("sid") }.getOrNull()
                            val curPath = playerState.videoPath ?: videoPath
                            val curTitle = playerState.videoTitle.ifBlank { videoTitle }
                            onOpenSettings(playerState.positionMs, false, currentSid, playerState.lastLoadedSubtitlePath, curPath, curTitle, true, true)
                        }
                    )
                },
                bottomContent = { hostModifier ->
                    YouTubePortraitBottomContent(
                        state = playerState,
                        maxHeight = maxHeight,
                        standard16x9Height = standard16x9Height,
                        onAddBookmark = { note, posMs -> handleAddBookmark(note, posMs) },
                        onDeleteBookmark = ::handleDeleteBookmark,
                        onUpdateBookmark = ::handleUpdateBookmark,
                        onAddChapter = { title, posMs -> handleAddChapter(title, posMs) },
                        onDeleteChapter = ::handleDeleteChapter,
                        onUpdateChapter = ::handleUpdateChapter,
                        onClearCustomChapters = ::handleClearCustomChapters,
                        onRestoreOriginalChapters = ::handleRestoreOriginalChapters,
                        onConvertBookmarksToChapters = ::handleConvertBookmarksToChapters,
                        onExportChapters = ::handleExportChapters,
                        latchedBars = latchedBars,
                        onBrowseFolder = handleMinimize,
                        appSettings = appSettingsState,
                        onUpdateSettings = { newSettings ->
                            appSettingsState = newSettings
                            onSettingsUpdated?.invoke(newSettings)
                            scope.launch { store.setAppSettings(newSettings) }
                            playerState.syncUiFromSettings(newSettings)
                        },
                        onOpenSettings = { openStudio ->
                            if (openStudio) playerState.pause()
                            val currentSid = runCatching { MPVLib.getPropertyInt("sid") }.getOrNull()
                            val curPath = playerState.videoPath ?: videoPath
                            val curTitle = playerState.videoTitle.ifBlank { videoTitle }
                            onOpenSettings(playerState.positionMs, openStudio, currentSid, playerState.lastLoadedSubtitlePath, curPath, curTitle, false, false)
                        },
                        fcastController = activeCastController,
                        onDisconnectCast = ::handleDisconnectCast,
                        onSelectFolderVideo = { newPath ->
                            val newTitle = File(newPath).nameWithoutExtension
                            scope.launch {
                                val existingNewWatchState = store.getWatchState(newPath)
                                when (val decision = SmartResume.decide(existingNewWatchState, appSettingsState.resumePlaybackMode)) {
                                    is SmartResume.Decision.Ask -> {
                                        pendingResumeCandidate = ResumeCandidate(newPath, newTitle, decision.watchState)
                                    }
                                    is SmartResume.Decision.StartFresh -> {
                                        launchPlayTrack(newPath, newTitle, 0L, existingNewWatchState?.durationMs ?: 0L)
                                    }
                                    is SmartResume.Decision.ResumeAutomatically -> {
                                        launchPlayTrack(newPath, newTitle, decision.watchState.positionMs, decision.watchState.durationMs)
                                    }
                                }
                            }
                        },
                        modifier = hostModifier
                    )
                }
            )
        } else {
            val totalSidebarSpace = animatedLandscapeSidebarSpace
            val videoBoxModifier = Modifier.align(Alignment.TopStart).fillMaxHeight().width(maxWidth - totalSidebarSpace)

            AnimatedVisibility(
                visible = isLandscapeSettled,
                enter = fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)),
                exit = fadeOut(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = videoBoxModifier) {
                        LandscapeVideoChrome(
                            state = playerState,
                            onBack = ::handleBack,
                            onSwitchToPortrait = {
                                wasLandscape = false
                                playerState.orientationMode = PlayerOrientationMode.PORTRAIT
                                playerState.panelOpen = false
                                playerState.isLandscapeSidebarOpen = false
                                onOrientationChanged?.invoke(true, false)
                            },
                            onAddBookmark = ::handleAddBookmark,
                            latchedBars = latchedBars,
                            fullWidthDp = if (shouldSqueezeLandscape) rootMaxWidthDp else null,
                            onOpenSettings = {
                                val currentSid = runCatching { MPVLib.getPropertyInt("sid") }.getOrNull()
                                val curPath = playerState.videoPath ?: videoPath
                                val curTitle = playerState.videoTitle.ifBlank { videoTitle }
                                onOpenSettings(playerState.positionMs, false, currentSid, playerState.lastLoadedSubtitlePath, curPath, curTitle, false, false)
                            },
                            onSaveCustomLayout = { updatedLayout ->
                                val updated = appSettingsState.copy(customLandscapeLayout = updatedLayout)
                                appSettingsState = updated
                                playerState.customLandscapeLayout = updatedLayout
                                scope.launch { store.setAppSettings(updated) }
                            }
                        )
                    }

                    if (!isInPipMode) {
                        AnimatedVisibility(
                            visible = !isPortrait && playerState.isLandscapeSidebarOpen,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .width(sidebarWidth)
                                .fillMaxHeight(),
                            enter = slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                            ),
                            exit = slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                            )
                        ) {
                            if (playerState.activePanelTab == "playlist" || playerState.activePanelTab == "folder") {
                                LandscapeQueueSidebar(
                                    state = playerState,
                                    onClose = {
                                        playerState.isLandscapeSidebarOpen = false
                                        if (!playerState.isPlaying) {
                                            playerState.controlsVisible = true
                                        }
                                    },
                                    onSelectVideo = { newPath, newTitle ->
                                        scope.launch {
                                            val existingNewWatchState = store.getWatchState(newPath)
                                            when (val decision = SmartResume.decide(existingNewWatchState, appSettingsState.resumePlaybackMode)) {
                                                is SmartResume.Decision.Ask -> {
                                                    pendingResumeCandidate = ResumeCandidate(newPath, newTitle, decision.watchState)
                                                }
                                                is SmartResume.Decision.StartFresh -> {
                                                    launchPlayTrack(newPath, newTitle, 0L, existingNewWatchState?.durationMs ?: 0L)
                                                }
                                                is SmartResume.Decision.ResumeAutomatically -> {
                                                    launchPlayTrack(newPath, newTitle, decision.watchState.positionMs, decision.watchState.durationMs)
                                                }
                                            }
                                        }
                                    },
                                    latchedBars = latchedBars
                                )
                            } else {
                                ChaptersSidebar(
                                    state = playerState,
                                    onClose = {
                                        playerState.isLandscapeSidebarOpen = false
                                        if (!playerState.isPlaying) {
                                            playerState.controlsVisible = true
                                        }
                                    },
                                    onAddBookmark = { note, posMs -> handleAddBookmark(note, posMs) },
                                    onDeleteBookmark = ::handleDeleteBookmark,
                                    onUpdateBookmark = ::handleUpdateBookmark,
                                    onAddChapter = { title, posMs -> handleAddChapter(title, posMs) },
                                    onDeleteChapter = ::handleDeleteChapter,
                                    onUpdateChapter = ::handleUpdateChapter,
                                    onClearCustomChapters = ::handleClearCustomChapters,
                                    onRestoreOriginalChapters = ::handleRestoreOriginalChapters,
                                    onConvertBookmarksToChapters = ::handleConvertBookmarksToChapters,
                                    onExportChapters = ::handleExportChapters,
                                    latchedBars = latchedBars
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pull-Up Filmstrip Shelf: Carousel Cards (YouTube) vs Proportional Filmstrip Ribbon (Editor)
        if (playerState.filmstripStyle == "ribbon") {
            ProportionalFilmstripRibbon(state = playerState)
        } else {
            SeekbarFilmstripGalleryShelf(state = playerState)
        }

            if (playerState.showAvSyncDialog) {
                SyncAdjustmentDialog(
                    title = "AV Sync (Audio Delay)",
                    currentValueText = "${(playerState.audioDelaySec * 1000).toInt()} ms",
                    stepDownLabel = "-50ms",
                    stepUpLabel = "+50ms",
                    onStepDown = { playerState.adjustAudioDelay(-0.05) },
                    onReset = { playerState.resetAudioDelay() },
                    onStepUp = { playerState.adjustAudioDelay(0.05) },
                    onDismiss = { playerState.showAvSyncDialog = false; playerState.resumeFromOverlay() }
                )
            }

            if (playerState.showSubSyncDialog) {
                SubtitleSyncDialog(
                    currentDelaySec = playerState.subDelaySec,
                    onAdjust = { playerState.adjustSubDelay(it) },
                    onReset = { playerState.resetSubDelay() },
                    onDismiss = { playerState.showSubSyncDialog = false; playerState.resumeFromOverlay() }
                )
            }

            if (playerState.showSubPosDialog) {
                SyncAdjustmentDialog(
                    title = "Subtitle Position",
                    currentValueText = "${playerState.subPosition}%",
                    stepDownLabel = "▲ Higher",
                    stepUpLabel = "▼ Lower",
                    onStepDown = { playerState.adjustSubPosition(-5) },
                    onReset = { playerState.resetSubPosition() },
                    onStepUp = { playerState.adjustSubPosition(5) },
                    onDismiss = { playerState.showSubPosDialog = false; playerState.resumeFromOverlay() }
                )
            }

            CastDialogHost(
                state = playerState,
                controller = activeCastController,
                onDisconnectCast = ::handleDisconnectCast
            )

            if (showExitWhileCastingDialog) {
                ExitWhileCastingDialog(
                    deviceName = playerState.castingDeviceName ?: "TV",
                    onKeepCastingAndBrowse = {
                        showExitWhileCastingDialog = false
                        if (onKeepCastingAndBrowse != null) {
                            onKeepCastingAndBrowse()
                        } else {
                            handleBack()
                        }
                    },
                    onStopAndExit = {
                        showExitWhileCastingDialog = false
                        handleDisconnectCast()
                        handleBack()
                    },
                    onDismiss = { showExitWhileCastingDialog = false }
                )
            }

            if (playerState.showAspectDialog) {
                AspectSelectorModalV2(
                    state = playerState,
                    onDismiss = { playerState.showAspectDialog = false }
                )
            }

            LaunchedEffect(playerState.threeDotMenuOpen) {
                if (!isPortrait && playerState.threeDotMenuOpen && playerState.isLandscapeSidebarOpen) {
                    playerState.isLandscapeSidebarOpen = false
                }
            }
            LaunchedEffect(playerState.isLandscapeSidebarOpen) {
                if (!isPortrait && playerState.isLandscapeSidebarOpen && playerState.threeDotMenuOpen) {
                    playerState.threeDotMenuOpen = false
                }
            }

            LaunchedEffect(isPortrait, playerState.threeDotMenuOpen, playerState.panelOpen) {
                if (isPortrait && playerState.threeDotMenuOpen && !playerState.panelOpen) {
                    playerState.openDockedSettingsFromPortraitState1(playerState.activeMenuPage)
                }
            }
            LaunchedEffect(playerState.panelOpen) {
                if (!playerState.panelOpen) {
                    playerState.portraitVideoHeightDp = null
                    if (playerState.isYouTubeSettingsOpen || playerState.isYouTubeChaptersSheetOpen || playerState.returnToState1OnDockedSettingsDismiss) {
                        playerState.isYouTubeSettingsOpen = false
                        playerState.threeDotMenuOpen = false
                        playerState.isYouTubeChaptersSheetOpen = false
                        playerState.returnToState1OnDockedSettingsDismiss = false
                        playerState.activeMenuPage = PlaybackMenuPage.ROOT
                    }
                }
            }

            AnimatedVisibility(
                visible = playerState.threeDotMenuOpen && !isPortrait,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(200))
            ) {
                PlaybackMenuSheet(
                    state = playerState,
                    isPortrait = isPortrait,
                    fcastController = activeCastController,
                    onDisconnectCast = ::handleDisconnectCast,
                    appSettings = appSettingsState,
                    onUpdateSettings = { newSettings ->
                        appSettingsState = newSettings
                        onSettingsUpdated?.invoke(newSettings)
                        scope.launch { store.setAppSettings(newSettings) }
                        playerState.syncUiFromSettings(newSettings)
                        // Subtitles & Styling live MPV sync
                        val settingsInState2 = playerState.orientationMode == PlayerOrientationMode.PORTRAIT && playerState.panelOpen
                        SubtitleStyleEngine.applyToMpv(
                            newSettings,
                            inState2 = settingsInState2,
                            applyMarginY = false,
                            isBitmapOrPreservedAss = playerState.isBitmapOrPreservedAssSub
                        )
                        playerState.setSubtitlesVisibility(newSettings.subtitlesEnabledByDefault, notifyUser = false)
                        if (!newSettings.subtitlesEnabledByDefault) {
                            MPVLib.setPropertyString("sid", "no")
                        } else if (MPVLib.getPropertyString("sid") == "no") {
                            MPVLib.setPropertyString("sid", "auto")
                        }

                        // Audio engine live MPV sync
                        playerState.equalizerPreset = newSettings.defaultEqualizerPreset
                        if (newSettings.defaultEqualizerPreset != "Custom") {
                            playerState.applyEqualizerPreset(newSettings.defaultEqualizerPreset)
                        }
                        newSettings.defaultAudioEqGains.forEachIndexed { i, g -> if (i in playerState.audioEqGains.indices) playerState.audioEqGains[i] = g }
                        playerState.audioDrc = newSettings.audioDrc
                        playerState.applyAudioEqFilter()
                        playerState.audioPitchCorrection = newSettings.audioPitchCorrection
                        MPVLib.setPropertyString("audio-pitch-correction", if (newSettings.audioPitchCorrection) "yes" else "no")

                        playerState.enableVolumeBoost = newSettings.enableVolumeBoost
                    },
                    onOpenSettings = { openStudio ->
                        if (openStudio) playerState.pause()
                        scope.launch { persistWatchState() }
                        val currentSid = runCatching { MPVLib.getPropertyInt("sid") }.getOrNull()
                        val curPath = playerState.videoPath ?: videoPath
                        val curTitle = playerState.videoTitle.ifBlank { videoTitle }
                        val inPortrait = playerState.orientationMode == PlayerOrientationMode.PORTRAIT
                        val inState2 = inPortrait && playerState.panelOpen
                        onOpenSettings(playerState.positionMs, openStudio, currentSid, playerState.lastLoadedSubtitlePath, curPath, curTitle, inPortrait, inState2)
                    },
                    onAddBookmark = ::handleAddBookmark,
                    onDeleteBookmark = ::handleDeleteBookmark,
                    onUpdateBookmark = ::handleUpdateBookmark,
                    latchedBars = latchedBars,
                    panelWidth = sidebarWidth,
                    visibilityScope = this,
                    onDismiss = {
                        playerState.threeDotMenuOpen = false
                        if (!playerState.isPlaying) {
                            playerState.controlsVisible = true
                        }
                    }
                )
            }

            // Universal In-Player Resume Card: displays directly over video window in State 2 / Sidebar,
            // or over black video + dimmed preset controls in State 1 / Landscape
            val resumeTarget = pendingResumeCandidate
            if (resumeTarget != null && !isInPipMode) {
                val isSplitState2 = isPortrait && playerState.panelOpen
                val isLandscapeSidebar = !isPortrait && playerState.isLandscapeSidebarOpen
                InPlayerResumeCard(
                    title = resumeTarget.title,
                    watchState = resumeTarget.watchState,
                    modifier = Modifier.align(Alignment.TopStart),
                    onCancel = {
                        if (resumeTarget.exitOnCancel) {
                            pendingResumeCandidate = null
                            awaitingInitialResume = false
                            onCancelInitialResume?.invoke() ?: handleBack()
                        } else {
                            pendingResumeCandidate = null
                        }
                    },
                    onStartOver = { useByDefault ->
                        val target = resumeTarget
                        val wasInitialResume = target.exitOnCancel
                        pendingResumeCandidate = null
                        awaitingInitialResume = false
                        if (useByDefault) {
                            val updated = appSettingsState.copy(resumePlaybackMode = SmartResume.MODE_START_OVER)
                            appSettingsState = updated
                            onSettingsUpdated?.invoke(updated)
                        }
                        scope.launch {
                            if (useByDefault) store.setResumePlaybackMode(SmartResume.MODE_START_OVER)
                            if (wasInitialResume) onInitialResumeConfirmed?.invoke(0L)
                            launchPlayTrack(target.path, target.title, 0L, target.watchState.durationMs, skipPersistPrevious = wasInitialResume)
                        }
                    },
                    onResume = { useByDefault ->
                        val target = resumeTarget
                        val wasInitialResume = target.exitOnCancel
                        pendingResumeCandidate = null
                        awaitingInitialResume = false
                        if (useByDefault) {
                            val updated = appSettingsState.copy(resumePlaybackMode = SmartResume.MODE_RESUME)
                            appSettingsState = updated
                            onSettingsUpdated?.invoke(updated)
                        }
                        scope.launch {
                            if (useByDefault) store.setResumePlaybackMode(SmartResume.MODE_RESUME)
                            if (wasInitialResume) onInitialResumeConfirmed?.invoke(target.watchState.positionMs)
                            launchPlayTrack(target.path, target.title, target.watchState.positionMs, target.watchState.durationMs, skipPersistPrevious = wasInitialResume)
                        }
                    },
                    videoWindowTop = if (isSplitState2) statusBarTop else 0.dp,
                    videoWindowHeight = if (isSplitState2) staticPortraitVideoHeight else null,
                    videoWindowWidth = if (isLandscapeSidebar) (maxWidth - sidebarWidth) else null
                )
            }
        }
    }
    }

