package com.freedom.player.feature.player

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import `is`.xyz.mpv.MPVLib

@Composable
fun PlayerAudioAndLifecycleEffects(
    playerState: PlayerState,
    videoPath: String?,
    context: Context,
    activity: Activity?,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
) {
    DisposableEffect(videoPath) {
        onDispose {
            activity?.window?.attributes = activity?.window?.attributes?.apply {
                screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                activity?.window?.colorMode = android.content.pm.ActivityInfo.COLOR_MODE_DEFAULT
            }
            com.freedom.player.core.playback.DisplayHdrHelper.configureMpvHdr(isHdrVideo = false, isDisplayHdr = false)
            if (!playerState.backgroundPlay && !playerState.isMinimizingToMiniPlayer) {
                try {
                    MPVLib.command(arrayOf("stop"))
                } catch (e: Exception) {
                    android.util.Log.w("PlayerScreen", "Failed to issue MPV stop on dispose", e)
                }
            }
        }
    }

    // Dynamic Adaptive HDR Lifecycle Engine (Approach A)
    val isDisplayHdr = remember(context) { com.freedom.player.core.playback.DisplayHdrHelper.isDisplayHdrSupported(context) }
    val displayMaxLuminance = remember(context) { com.freedom.player.core.playback.DisplayHdrHelper.getDisplayMaxLuminance(context) }

    LaunchedEffect(playerState.isHdrVideo, isDisplayHdr, playerState.hdrMode, playerState.isMinimizingToMiniPlayer) {
        val shouldActivateHdr = isDisplayHdr && !playerState.isMinimizingToMiniPlayer && when (playerState.hdrMode) {
            "sdr" -> false
            "hdr" -> true
            else -> playerState.isHdrVideo // "auto"
        }
        com.freedom.player.core.playback.DisplayHdrHelper.configureMpvHdr(
            isHdrVideo = if (playerState.hdrMode == "sdr") false else (playerState.hdrMode == "hdr" || playerState.isHdrVideo),
            isDisplayHdr = isDisplayHdr,
            displayMaxLuminance = displayMaxLuminance
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val targetColorMode = if (shouldActivateHdr) {
                com.freedom.player.core.playback.DisplayHdrHelper.getOptimalHdrColorMode()
            } else {
                android.content.pm.ActivityInfo.COLOR_MODE_DEFAULT
            }
            if (activity?.window?.colorMode != targetColorMode) {
                activity?.window?.colorMode = targetColorMode
            }
        }
    }

    // Auto-pause playback when headphones unplug or Bluetooth disconnects (ACTION_AUDIO_BECOMING_NOISY)
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                    if (playerState.isPlaying) {
                        playerState.pause()
                        playerState.showToast("Headphones disconnected")
                    }
                }
            }
        }
        val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        context.registerReceiver(receiver, filter)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    // Audio Focus & App Lifecycle — actively manages exclusive audio focus so that
    // background audio (YouTube, Spotify, etc.) pauses whenever FreedomPlayer plays sound,
    // and video auto-pauses when switching apps.
    val audioManager = remember { context.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager }
    val focusListener = remember {
        AudioManager.OnAudioFocusChangeListener { focusChange ->
            when (focusChange) {
                AudioManager.AUDIOFOCUS_LOSS,
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                    // Another app took audio focus (e.g. YouTube, Spotify, phone call) -> auto-pause
                    playerState.pause()
                }
                AudioManager.AUDIOFOCUS_GAIN -> {
                    // Focus regained — wait for user to press play
                }
            }
        }
    }

    val focusRequest = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusListener)
                .setWillPauseWhenDucked(true)
                .build()
        } else null
    }

    fun requestAudioFocus(): Boolean {
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.requestAudioFocus(it) } ?: AudioManager.AUDIOFOCUS_REQUEST_FAILED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusListener)
        }
    }

    // Whenever playback starts or is unpaused, actively request audio focus to pause any background audio (YouTube, Spotify, etc.)
    LaunchedEffect(playerState.isPlaying) {
        if (playerState.isPlaying) {
            requestAudioFocus()
        }
    }

    // PiP Actions Broadcast Receiver (Play/Pause, Seek Back, Seek Forward)
    DisposableEffect(context) {
        val pipReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.action) {
                    PipHelper.ACTION_PIP_PLAY_PAUSE -> {
                        playerState.togglePlay()
                        PipHelper.updatePipActions(activity, playerState.isPlaying, playerState.videoAspectRatio)
                    }
                    PipHelper.ACTION_PIP_SEEK_BACK -> {
                        playerState.seekBy(-5000L)
                    }
                    PipHelper.ACTION_PIP_SEEK_FORWARD -> {
                        playerState.seekBy(5000L)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(PipHelper.ACTION_PIP_PLAY_PAUSE)
            addAction(PipHelper.ACTION_PIP_SEEK_BACK)
            addAction(PipHelper.ACTION_PIP_SEEK_FORWARD)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(pipReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(pipReceiver, filter)
        }
        onDispose {
            runCatching { context.unregisterReceiver(pipReceiver) }
        }
    }

    LaunchedEffect(playerState.isPlaying) {
        PipHelper.updatePipActions(activity, playerState.isPlaying, playerState.videoAspectRatio)
    }

    // Lifecycle observer to handle app switching (e.g. switching between YouTube and FreedomPlayer)
    val lifecycleOwner = LocalLifecycleOwner.current
    var wasPlayingBeforePause by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    playerState.loopState = MediaPlaybackService.currentLoopState
                    MediaPlaybackService.stop(context, pausePlayback = false)
                    if (playerState.isCasting) {
                        // While casting, keep local MPV engine paused; audio/video plays on TV
                        MPVLib.command(arrayOf("set", "pause", "yes"))
                        abandonAudioFocus()
                    } else {
                        // Synchronize immediately with native MPV pause property
                        val isMpvPaused = MPVLib.getPropertyBoolean("pause") ?: false
                        playerState.isPlaying = !isMpvPaused

                        if (wasPlayingBeforePause) {
                            wasPlayingBeforePause = false
                            requestAudioFocus()
                            playerState.play()
                        } else if (playerState.isPlaying) {
                            requestAudioFocus()
                        }
                    }

                    // Auto-reset one-time session background play back to off silently
                    playerState.resetSessionBackgroundPlay()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    val inPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        activity?.isInPictureInPictureMode == true
                    } else false
                    if (playerState.isCasting) {
                        // Cast stream continues seamlessly on TV in background
                        abandonAudioFocus()
                    } else if (playerState.backgroundPlay && !inPip) {
                        val appSettings = com.freedom.player.core.data.MediaLibraryStore(context).getInitialAppSettings()
                        // Foreground service with MediaSession prevents CPU starvation & jitter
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
                    } else if (!playerState.backgroundPlay && !inPip) {
                        val isActuallyPlaying = playerState.isPlaying || MPVLib.getPropertyBoolean("pause") == false
                        if (isActuallyPlaying) {
                            wasPlayingBeforePause = true
                            playerState.pause()
                        }
                        abandonAudioFocus()
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    if (playerState.isCasting) {
                        abandonAudioFocus()
                    } else if (playerState.backgroundPlay) {
                        MediaPlaybackService.update(
                            context,
                            playerState.isPlaying,
                            playerState.positionMs,
                            playerState.durationMs
                        )
                    } else if (!playerState.backgroundPlay) {
                        val isActuallyPlaying = playerState.isPlaying || MPVLib.getPropertyBoolean("pause") == false
                        if (isActuallyPlaying) {
                            wasPlayingBeforePause = true
                            playerState.pause()
                        }
                        abandonAudioFocus()
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            abandonAudioFocus()
            if (!playerState.backgroundPlay) {
                MediaPlaybackService.stop(context, pausePlayback = false)
            }
        }
    }

}
