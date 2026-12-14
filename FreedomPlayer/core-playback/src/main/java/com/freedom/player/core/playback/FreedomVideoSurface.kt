package com.freedom.player.core.playback

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import `is`.xyz.mpv.MPVLib

object FreedomVideoSurfaceState {
    @Volatile
    var isSurfaceAttached: Boolean = false
}

@Composable
fun FreedomVideoSurface(
    modifier: Modifier = Modifier,
    videoPath: String? = null,
    hwdecProfile: String = "auto",
    mpvLogLevel: String = "warn",
    isPrivacyMode: Boolean = true,
    deferInitialLoad: Boolean = false,
    audioUrl: String? = null,
    // Read fresh on every surfaceCreated, not just the first — the OS can destroy and
    // recreate this SurfaceView (e.g. backgrounding to Recents and coming back), which
    // re-triggers surfaceCreated and re-issues loadfile. A fixed startPositionMs captured
    // once at composition would then always resume from wherever the user was on the
    // very first open, undoing however far they'd actually gotten (confirmed live: return
    // from Recents reverted playback to the original entry position).
    getResumePositionMs: () -> Long = { 0L }
) {
    val currentDeferInitialLoad by rememberUpdatedState(deferInitialLoad)
    LaunchedEffect(isPrivacyMode) {
        if (FreedomVideoSurfaceState.isSurfaceAttached) {
            runCatching {
                if (isPrivacyMode) {
                    MPVLib.setOptionString("network", "no")
                    MPVLib.setOptionString("demuxer-lavf-o", "protocol_whitelist=file,content,fd,archive")
                } else {
                    MPVLib.setOptionString("network", "yes")
                    MPVLib.setOptionString("demuxer-lavf-o", "")
                    MPVLib.setOptionString("tls-verify", "no")
                    MPVLib.setOptionString("user-agent", "FreedomPlayer")
                }
            }
        }
    }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            SurfaceView(context).apply {
                val isDisplayHdr = DisplayHdrHelper.isDisplayHdrSupported(context)
                val optimalFormat = DisplayHdrHelper.getOptimalSurfaceFormat(isDisplayHdr)
                holder.setFormat(optimalFormat)

                holder.addCallback(object : SurfaceHolder.Callback {
                    private var lastAppliedWidth: Int = 0
                    private var lastAppliedHeight: Int = 0
                    private var lastPausedRedrawMs: Long = 0L
                    private val settleRedrawRunnable = Runnable {
                        try {
                            if (MPVLib.getPropertyString("vo") == "gpu" && MPVLib.getPropertyBoolean("pause") == true) {
                                MPVLib.command(arrayOf("seek", "0", "relative+exact"))
                            }
                        } catch (_: Exception) {
                        }
                    }

                    override fun surfaceCreated(holder: SurfaceHolder) {
                        removeCallbacks(settleRedrawRunnable)
                        lastAppliedWidth = 0
                        lastAppliedHeight = 0
                        try {
                            MpvInitializer.ensureInitialized(context)
                            MPVLib.attachSurface(holder.surface)
                            FreedomVideoSurfaceState.isSurfaceAttached = true
                            MPVLib.setOptionString("force-window", "yes")

                            val currentlyPlayingPath = MPVLib.getPropertyString("path")
                            val isCurrentVideoAlreadyLoaded = !currentlyPlayingPath.isNullOrBlank() &&
                                (currentlyPlayingPath == videoPath || currentlyPlayingPath.trimEnd('/') == videoPath?.trimEnd('/'))

                            val resumeMs = getResumePositionMs()

                            if (isCurrentVideoAlreadyLoaded) {
                                // Video is already loaded in MPV (e.g. returning from background play,
                                // app switching, screen lock, or orientation change).
                                // Re-enable GPU video output pipeline if needed on the new surface and restore video track.
                                if (MPVLib.getPropertyString("vo") != "gpu") {
                                    MPVLib.setPropertyString("vo", "gpu")
                                }
                                val curVid = runCatching { MPVLib.getPropertyString("vid") }.getOrNull()
                                if (curVid == "no" || curVid == "0") {
                                    MPVLib.setPropertyString("vid", "auto")
                                }

                                val displayMaxLuminance = DisplayHdrHelper.getDisplayMaxLuminance(context)
                                val hdrInfo = DisplayHdrHelper.detectVideoHdr()
                                DisplayHdrHelper.configureMpvHdr(
                                    isHdrVideo = hdrInfo.isHdr,
                                    isDisplayHdr = isDisplayHdr,
                                    displayMaxLuminance = displayMaxLuminance
                                )

                                val isAtEof = runCatching { MPVLib.getPropertyBoolean("eof-reached") == true }.getOrDefault(false)
                                val curPos = runCatching { MPVLib.getPropertyInt("time-pos") ?: 0 }.getOrDefault(0)
                                val curDur = runCatching { MPVLib.getPropertyInt("duration") ?: 0 }.getOrDefault(0)
                                val isNearEnd = curDur > 0 && curPos >= (curDur - 2)

                                if (isAtEof || isNearEnd) {
                                    // Video reached EOF: seek to 0 absolute and unpause for repeat playback
                                    MPVLib.command(arrayOf("seek", "0", "absolute+exact"))
                                    MPVLib.setPropertyBoolean("pause", false)
                                } else if (MPVLib.getPropertyBoolean("pause") == true) {
                                    // If playback was paused mid-stream, trigger a zero-seek so MPV immediately redraws
                                    // the paused frame on the newly attached surface instead of staying blank
                                    MPVLib.command(arrayOf("seek", "0", "relative+exact"))
                                }
                                return
                            }

                            // Set optimal hardware decoding options according to user preference
                            val effectiveHwdec = when (hwdecProfile) {
                                "mediacodec" -> "mediacodec"
                                "sw" -> "no"
                                "mediacodec-copy" -> "mediacodec-copy"
                                else -> "mediacodec"
                            }
                            MPVLib.setOptionString("hwdec-codecs", MpvInitializer.MPV_HWDEC_CODECS_WHITELIST)
                            MPVLib.setPropertyString("hwdec-codecs", MpvInitializer.MPV_HWDEC_CODECS_WHITELIST)
                            MPVLib.setPropertyString("hwdec", effectiveHwdec)
                            MPVLib.setOptionString("msg-level", "all=$mpvLogLevel")
                            if (MPVLib.getPropertyString("vo") != "gpu") {
                                MPVLib.setPropertyString("vo", "gpu")
                            }

                            // Dynamic Adaptive HDR pipeline initialization:
                            val displayMaxLuminance = DisplayHdrHelper.getDisplayMaxLuminance(context)
                            DisplayHdrHelper.configureMpvHdr(
                                isHdrVideo = false, // Elevated dynamically once demuxer parses video metadata
                                isDisplayHdr = isDisplayHdr,
                                displayMaxLuminance = displayMaxLuminance
                            )

                            MPVLib.setOptionString("video-align-x", "0")
                            MPVLib.setOptionString("video-align-y", "0")
                            MPVLib.setOptionString("sub-use-margins", "no")
                            MPVLib.setOptionString("sub-margin-y", "30")
                            MPVLib.setOptionString("sub-pos", "100")
                            // mpv's native backward-playback ("play-dir=backward", used
                            // for the long-press reverse gesture in PlayerScreenLandscape.kt)
                            // depends on the demuxer cache being enabled — without it,
                            // reverse playback falls back to a much slower/choppier path.
                            // Harmless for normal forward playback either way.
                            MPVLib.setOptionString("cache", "yes")
                            // Without this, mpv's default end-of-file behavior can unload
                            // the file entirely once playback finishes, which would race
                            // against PlayerScreen.kt's "eof-reached" poll (the property
                            // read might land after mpv's already torn the file down).
                            // keep-open pauses at the last frame instead, giving a stable
                            // window to detect the end and decide what to do next
                            // (auto-advance to the next video, in the default case).
                            MPVLib.setOptionString("keep-open", "yes")
                            MPVLib.observeProperty("media-title", MPVLib.MpvFormat.MPV_FORMAT_STRING)
                            MPVLib.observeProperty("sub-text", MPVLib.MpvFormat.MPV_FORMAT_STRING)
                            MPVLib.observeProperty("current-tracks/sub/codec", MPVLib.MpvFormat.MPV_FORMAT_STRING)

                            // Resume at the saved/live position via mpv's own start option.
                            // When resumeMs <= 0, use "none" to clear sticky start offset without forcing
                            // an invalid byte-range seek on HTTP / HLS / live streams (crucial for Jellyfin).
                            if (resumeMs > 0) {
                                MPVLib.setOptionString("start", (resumeMs / 1000).toString())
                            } else {
                                MPVLib.setOptionString("start", "none")
                            }

                            // Same sticky-global-option reasoning as "start" above —
                            // force unpaused on every load.
                            MPVLib.setOptionString("pause", "no")

                            // Demuxer ring buffer & backward seek/reverse cache (required for play-dir=backward)
                            MPVLib.setOptionString("demuxer-max-bytes", "32MiB")
                            MPVLib.setOptionString("demuxer-max-back-bytes", "16MiB")
                            MPVLib.setOptionString("vid", "auto")

                            if (isPrivacyMode) {
                                // 100% Offline Privacy Mode: constrain MPV to local storage and disable network stack
                                MPVLib.setOptionString("network", "no")
                                MPVLib.setOptionString("demuxer-lavf-o", "protocol_whitelist=file,content,fd,archive")
                            } else {
                                // Network streaming & security options (Jellyfin, Emby, Plex, web streams)
                                MPVLib.setOptionString("tls-verify", "no")
                                MPVLib.setOptionString("user-agent", "FreedomPlayer")
                            }

                            if (!currentDeferInitialLoad && videoPath != null) {
                                val lower = videoPath.lowercase().trim()
                                val isRemote = lower.startsWith("http://") ||
                                        lower.startsWith("https://") ||
                                        lower.startsWith("rtsp://") ||
                                        lower.startsWith("rtmp://") ||
                                        lower.startsWith("ftp://") ||
                                        lower.startsWith("smb://") ||
                                        lower.startsWith("sftp://") ||
                                        lower.startsWith("m3u8") ||
                                        (lower.contains("://") && !lower.startsWith("file://") && !lower.startsWith("content://"))
                                if (isPrivacyMode && isRemote) {
                                    android.util.Log.w("FreedomVideoSurface", "Blocked remote URI playback: Privacy Mode is active ($videoPath)")
                                } else {
                                    MPVLib.command(arrayOf("loadfile", videoPath))
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("FreedomVideoSurface", "Surface operation failed", e)
                        }
                    }

                    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                        try {
                            if (width > 0 && height > 0) {
                                val prevWidth = lastAppliedWidth
                                val prevHeight = lastAppliedHeight
                                val dimensionsChanged = width != prevWidth || height != prevHeight
                                val isOrientationFlip = prevWidth > 0 && prevHeight > 0 && ((prevWidth > prevHeight) != (width > height))
                                lastAppliedWidth = width
                                lastAppliedHeight = height
                                MPVLib.setPropertyString("android-surface-size", "${width}x$height")
                                if (dimensionsChanged && MPVLib.getPropertyString("vo") == "gpu") {
                                    // Flush stale BLAST SurfaceView buffer when paused across orientation/layout resizes
                                    // so SurfaceFlinger doesn't hardware-scale the previous frame; rate-limit continuous
                                    // vertical drags (State 2 tall <-> 16:9) with a trailing settle redraw.
                                    if (MPVLib.getPropertyBoolean("pause") == true) {
                                        val now = android.os.SystemClock.uptimeMillis()
                                        if (isOrientationFlip || now - lastPausedRedrawMs >= 50L) {
                                            lastPausedRedrawMs = now
                                            MPVLib.command(arrayOf("seek", "0", "relative+exact"))
                                        }
                                        removeCallbacks(settleRedrawRunnable)
                                        postDelayed(settleRedrawRunnable, 65L)
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("FreedomVideoSurface", "Surface operation failed", e)
                        }
                    }

                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                        removeCallbacks(settleRedrawRunnable)
                        FreedomVideoSurfaceState.isSurfaceAttached = false
                        try {
                            // Disconnect video output before detaching surface so MPV cleanly drops the dead EGL context,
                            // preventing fatal "Missing surface pointer" crashes and black screens when scrubbing or leaving player
                            MPVLib.setPropertyString("vo", "null")
                            MPVLib.setPropertyString("force-window", "no")
                            MPVLib.detachSurface()
                        } catch (e: Exception) {
                            android.util.Log.e("FreedomVideoSurface", "Surface operation failed", e)
                        }
                    }
                })
            }
        },
        update = {
            try {
                if (videoPath != null) {
                    val currentlyPlaying = MPVLib.getPropertyString("path")
                    if (currentlyPlaying == videoPath || currentlyPlaying?.trimEnd('/') == videoPath.trimEnd('/')) {
                        MPVLib.setPropertyString("hwdec-codecs", MpvInitializer.MPV_HWDEC_CODECS_WHITELIST)
                        if (MPVLib.getPropertyString("vo") != "gpu") {
                            MPVLib.setPropertyString("vo", "gpu")
                        }
                        val curVid = runCatching { MPVLib.getPropertyString("vid") }.getOrNull()
                        if (curVid == "no" || curVid == "0") {
                            MPVLib.setPropertyString("vid", "auto")
                        }
                        if (MPVLib.getPropertyBoolean("pause") == true) {
                            MPVLib.command(arrayOf("seek", "0", "relative+exact"))
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("FreedomVideoSurface", "Surface update failed", e)
            }
        }
    )
}

