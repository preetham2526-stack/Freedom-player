package com.freedom.player.feature.player

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.runtime.*
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.playback.readMpvChapters
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.File

@Composable
fun PlayerPlaybackTicker(
    playerState: PlayerState,
    videoPath: String?,
    initialSubtitlePath: String?,
    initialSubtitleTrack: Int?,
    store: MediaLibraryStore,
    startInPortrait: Boolean,
    onVideoEnded: (finalDurationMs: Long, inPortrait: Boolean, inYouTubePortrait: Boolean, activePath: String?, activeTitle: String) -> Unit,
    onPlaybackThumbnailCaptured: ((Bitmap) -> Unit)?,
    onPersistWatchState: suspend (Boolean) -> Unit
) {
DisposableEffect(playerState) {
        MPVLib.addObserver(playerState)
        onDispose { MPVLib.removeObserver(playerState) }
    }

    // Aspect-cycle side effects on the actual mpv output. Only Zoom needs mpv to do its
    // OWN letterbox-then-crop internally (panscan=1 requires keepaspect=yes to know the
    // true source ratio to crop against). Every other mode — Original/16:9/4:3/1:1 —
    // already gets an exact-fit Compose `aspectRatio()` box (see forcedRatio below), so
    // telling mpv to ALSO keepaspect=yes there meant two independent systems were both
    // trying to letterbox: if mpv's own internal ratio calculation disagreed with ours
    // by even a little (rounding, non-square pixels), mpv would render its own
    // letterboxed image and that whole image would then get stretched to fill Compose's
    // differently-shaped box — visible as "stretched/squished". Since the Compose box is
    // already the exact right shape for those modes, mpv should just fill it exactly
    // (keepaspect=no) rather than adding its own competing letterbox on top.
    // Native MPV GPU Aspect Ratio, Zoom & Centering Engine (Option A)
    // Delegates all letterboxing, DAR/SAR compensation, scaling, and cropping to MPV's GPU compositor.
    // In YouTube portrait mode (panelOpen), always enforces Fit (panscan = 0, keepaspect = yes, native container aspect)
    // so that videos are never cropped or headroom lost.
    fun syncMpvOsdMargins() {
        val osdW = runCatching { MPVLib.getPropertyInt("osd-dimensions/w") }.getOrNull() ?: 0
        val osdH = runCatching { MPVLib.getPropertyInt("osd-dimensions/h") }.getOrNull() ?: 0
        if (osdW > 0 && osdH > 0) {
            val ml = (runCatching { MPVLib.getPropertyInt("osd-dimensions/ml") }.getOrNull() ?: 0).coerceAtLeast(0)
            val mr = (runCatching { MPVLib.getPropertyInt("osd-dimensions/mr") }.getOrNull() ?: 0).coerceAtLeast(0)
            val mt = (runCatching { MPVLib.getPropertyInt("osd-dimensions/mt") }.getOrNull() ?: 0).coerceAtLeast(0)
            val mb = (runCatching { MPVLib.getPropertyInt("osd-dimensions/mb") }.getOrNull() ?: 0).coerceAtLeast(0)
            if (playerState.mpvOsdWidthPx != osdW) playerState.mpvOsdWidthPx = osdW
            if (playerState.mpvOsdHeightPx != osdH) playerState.mpvOsdHeightPx = osdH
            if (playerState.mpvMarginLeftPx != ml) playerState.mpvMarginLeftPx = ml
            if (playerState.mpvMarginRightPx != mr) playerState.mpvMarginRightPx = mr
            if (playerState.mpvMarginTopPx != mt) playerState.mpvMarginTopPx = mt
            if (playerState.mpvMarginBottomPx != mb) playerState.mpvMarginBottomPx = mb
        }
    }

    LaunchedEffect(playerState.aspectMode, playerState.panelOpen) {
        try {
            val isYouTubeMode = playerState.panelOpen
            val effectivePanscan = if (isYouTubeMode) 0.0 else playerState.aspectMode.panscan
            val effectiveKeepAspect = if (isYouTubeMode) true else playerState.aspectMode.keepAspect
            val effectiveAspect = if (isYouTubeMode) "-1" else playerState.aspectMode.mpvAspect
            val effectiveUnscaled = if (isYouTubeMode) false else playerState.aspectMode.unscaled

            android.util.Log.d(
                "AspectDiag",
                "APPLY mode=${playerState.aspectMode.name} panelOpen=${playerState.panelOpen} orient=${playerState.orientationMode} " +
                    "-> panscan=$effectivePanscan keepaspect=$effectiveKeepAspect aspect=$effectiveAspect unscaled=$effectiveUnscaled"
            )

            MPVLib.setPropertyDouble("panscan", effectivePanscan)
            MPVLib.setPropertyString("keepaspect", if (effectiveKeepAspect) "yes" else "no")
            MPVLib.setPropertyString("video-aspect-override", effectiveAspect)
            MPVLib.setPropertyString("video-unscaled", if (effectiveUnscaled) "yes" else "no")
            MPVLib.setPropertyDouble("video-align-x", 0.0)
            MPVLib.setPropertyDouble("video-align-y", 0.0)
            delay(48L)
            syncMpvOsdMargins()

            val rbAspect = runCatching { MPVLib.getPropertyString("video-aspect-override") }.getOrNull()
            val rbPanscan = runCatching { MPVLib.getPropertyDouble("panscan") }.getOrNull()
            val rbKeep = runCatching { MPVLib.getPropertyString("keepaspect") }.getOrNull()
            val rbUnscaled = runCatching { MPVLib.getPropertyString("video-unscaled") }.getOrNull()
            val rbDw = runCatching { MPVLib.getPropertyInt("dwidth") }.getOrNull()
            val rbDh = runCatching { MPVLib.getPropertyInt("dheight") }.getOrNull()
            val rbOsdW = runCatching { MPVLib.getPropertyInt("osd-dimensions/w") }.getOrNull()
            val rbOsdH = runCatching { MPVLib.getPropertyInt("osd-dimensions/h") }.getOrNull()
            val rbMl = runCatching { MPVLib.getPropertyInt("osd-dimensions/ml") }.getOrNull()
            val rbMr = runCatching { MPVLib.getPropertyInt("osd-dimensions/mr") }.getOrNull()
            val rbMt = runCatching { MPVLib.getPropertyInt("osd-dimensions/mt") }.getOrNull()
            val rbMb = runCatching { MPVLib.getPropertyInt("osd-dimensions/mb") }.getOrNull()
            val rbVo = runCatching { MPVLib.getPropertyString("vo") }.getOrNull()
            val rbPause = runCatching { MPVLib.getPropertyBoolean("pause") }.getOrNull()
            android.util.Log.d(
                "AspectDiag",
                "READBACK vo=$rbVo pause=$rbPause aspect=$rbAspect panscan=$rbPanscan keep=$rbKeep unscaled=$rbUnscaled " +
                    "d=${rbDw}x${rbDh} osd=${rbOsdW}x${rbOsdH} margins=($rbMl,$rbMt,$rbMr,$rbMb)"
            )
        } catch (e: Exception) {
            android.util.Log.w("PlayerPlaybackTicker", "Failed to update MPV aspect ratio properties", e)
        }
    }

    LaunchedEffect(playerState.videoZoom) {
        delay(32L)
        syncMpvOsdMargins()
    }


    // Poll mpv position/duration, load chapters/bookmarks once, auto-save periodically
    // while playing. MediaLibraryStore keeps every video's watch state in one JSON blob
    // under a single DataStore key, so each autosave rewrites the WHOLE library's watch
    // history to disk, not just this one entry — a 3s interval (the HTML prototype's
    // setInterval(savePlaybackPosition, 3000), fine for its synchronous localStorage) gets
    // visibly expensive here as the library grows. Widened to ~15s and skipped entirely
    // while paused, since position isn't moving and there's nothing new to persist.
    val currentVideoPath = playerState.videoPath ?: videoPath
    LaunchedEffect(currentVideoPath, initialSubtitlePath, initialSubtitleTrack) {
        playerState.videoAspectRatio = null
        playerState.mpvOsdWidthPx = 0
        playerState.mpvOsdHeightPx = 0
        playerState.mpvMarginLeftPx = 0
        playerState.mpvMarginRightPx = 0
        playerState.mpvMarginTopPx = 0
        playerState.mpvMarginBottomPx = 0
        playerState.isHdrVideo = false
        playerState.videoHdrType = "SDR"
        playerState.loopingChapterIndex = -1
        playerState.loopingBookmarkId = null
        val activeYtSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(currentVideoPath)
        val ytEmbeddedChapters = activeYtSession?.resolved?.chapters?.map { ch ->
            com.freedom.player.core.playback.MpvChapter(title = ch.title, timeMs = ch.startTimeMs)
        }.orEmpty()
        playerState.embeddedChapters = ytEmbeddedChapters
        playerState.overrideEmbeddedChapters = false
        playerState.chapters = ytEmbeddedChapters
        if (currentVideoPath != null) {
            val storageKey = com.freedom.player.core.network.youtube.YouTubeSessionStore
                .getStableStorageKey(currentVideoPath) ?: currentVideoPath
            playerState.bookmarks = store.getBookmarks(storageKey)
            playerState.customChapters = store.getCustomChapters(storageKey)
            playerState.refreshEffectiveChapters()
            val watchState = store.getWatchState(currentVideoPath)
            val subToLoad = initialSubtitlePath ?: watchState?.lastSubtitlePath
            if (!subToLoad.isNullOrBlank() && File(subToLoad).exists()) {
                playerState.lastLoadedSubtitlePath = subToLoad
                MPVLib.command(arrayOf("sub-add", subToLoad, "select"))
                playerState.subtitlesEnabled = true
            } else if (initialSubtitleTrack != null && initialSubtitleTrack > 0) {
                MPVLib.setPropertyInt("sid", initialSubtitleTrack)
                playerState.subtitlesEnabled = true
            }
        }
        var chapterAttempts = 0
        var hasAutoOriented = false
        var hasCapturedThumbnail = false
        var hasAttemptedStreamRecovery = false
        var tick = 0
        while (isActive) {
            val pos = MPVLib.getPropertyInt("time-pos")
            val dur = MPVLib.getPropertyInt("duration")
            if (!hasCapturedThumbnail && onPlaybackThumbnailCaptured != null && pos != null && pos >= 4) {
                val bmp = MPVLib.grabThumbnail(384)
                if (bmp != null) {
                    hasCapturedThumbnail = true
                    onPlaybackThumbnailCaptured(bmp)
                }
            }
            // Safety net for PlayerState's mpv "pause" property observer (see
            // PlayerState.kt): that observer is the sole source of truth for isPlaying,
            // and it's never been verified live that the underlying native binding
            // actually fires boolean/flag property-change callbacks for this specific
            // property — if it silently doesn't, isPlaying gets stuck forever and Play
            // does nothing no matter how many times it's tapped. Reconciling from mpv's
            // real state directly here, on the same cadence as everything else already
            // being polled, means the UI can't get permanently stuck out of sync even if
            // that callback turns out to be dead.
            if (playerState.isCasting) {
                // Real receiver position is synced via activeCastController.playbackStatus
            } else {
                if (!playerState.isScrubbing) {
                    val now = SystemClock.uptimeMillis()
                    if (now - playerState.lastUserToggleTimeMs >= 300L) {
                        MPVLib.getPropertyBoolean("pause")?.let { paused ->
                            if (playerState.isPlaying == paused) playerState.isPlaying = !paused
                        }
                    }
                }
                // keep-open=yes (FreedomVideoSurface.kt) means mpv pauses at the last frame
                // instead of unloading on end-of-file, so this can safely poll rather than
                // race a one-shot event. hasSignaledEnd guards against firing repeatedly
                // every tick while paused there — see its doc comment in PlayerState.kt.
                // Also ensure durationMs > 0 and position is at the end to prevent stale EOF skips.
                val isEof = MPVLib.getPropertyBoolean("eof-reached") == true
                if (playerState.hasSignaledEnd && !isEof && playerState.durationMs > 0 && playerState.positionMs < (playerState.durationMs - 5000L)) {
                    playerState.hasSignaledEnd = false
                }
                if (!playerState.hasSignaledEnd && isEof && playerState.durationMs > 0 && playerState.positionMs >= (playerState.durationMs - 2500L)) {
                    if (playerState.loopingChapterIndex != -1 || playerState.loopingBookmarkId != null) {
                        // Looping chapter or bookmark is active; do not signal video end
                    } else if (playerState.sleepTimerOption == SleepTimerOption.END_OF_VIDEO) {
                        playerState.sleepTimerOption = SleepTimerOption.OFF
                        playerState.hasSignaledEnd = true
                        playerState.pause()
                        playerState.showToast("Sleep timer: Stopped at end of video")
                    } else {
                        playerState.hasSignaledEnd = true
                        val inPortrait = playerState.orientationMode == PlayerOrientationMode.PORTRAIT
                        val inState2 = inPortrait && playerState.panelOpen
                        onVideoEnded(
                            playerState.durationMs,
                            inPortrait,
                            inState2,
                            playerState.videoPath ?: currentVideoPath,
                            playerState.videoTitle
                        )
                    }
                } else if (!hasAttemptedStreamRecovery && !playerState.hasSignaledEnd &&
                    playerState.loopingChapterIndex == -1 && playerState.loopingBookmarkId == null
                ) {
                    val activePath = playerState.videoPath ?: currentVideoPath
                    val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(activePath)
                    if (ytSession != null && !ytSession.resolved.isLive && com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
                        val unexpectedEarlyEof = isEof && dur != null && dur > 0 && playerState.positionMs < (dur * 1000L - 15_000L)
                        val idleAbortOnLoad = (dur == null || dur <= 0) && tick >= 6 && (MPVLib.getPropertyBoolean("idle-active") == true)
                        if (unexpectedEarlyEof || idleAbortOnLoad) {
                            hasAttemptedStreamRecovery = true
                            playerState.onRefreshExpiredYouTubeStream?.invoke(playerState.positionMs.coerceAtLeast(0L))
                        }
                    }
                }
            }
            // Query video display dimensions continuously so that ratio updates if a new video loads or resolution changes.
            syncMpvOsdMargins()
            val w = MPVLib.getPropertyInt("dwidth")
            val h = MPVLib.getPropertyInt("dheight")
            if (w != null && h != null && w > 0 && h > 0) {
                val currentRatio = w.toFloat() / h.toFloat()
                if (playerState.videoAspectRatio == null || Math.abs((playerState.videoAspectRatio ?: 0f) - currentRatio) > 0.01f) {
                    playerState.videoAspectRatio = currentRatio
                }
                if (!playerState.isHdrVideo) {
                    val hdrInfo = com.freedom.player.core.playback.DisplayHdrHelper.detectVideoHdr()
                    if (hdrInfo.isHdr) {
                        playerState.isHdrVideo = true
                        playerState.videoHdrType = hdrInfo.formatName
                    }
                }
                if (!hasAutoOriented) {
                    hasAutoOriented = true
                    if (h > w && playerState.orientationMode != PlayerOrientationMode.PORTRAIT) {
                        playerState.orientationMode = PlayerOrientationMode.PORTRAIT
                    }
                }
            }

            // Reconcile active hardware/software decoding from mpv runtime
            val currentHwdec = runCatching { MPVLib.getPropertyString("hwdec-current") }.getOrNull()
            if (!currentHwdec.isNullOrEmpty()) {
                val detectedMode = when (currentHwdec) {
                    "mediacodec" -> "HW"
                    "mediacodec-copy" -> "HW+"
                    "no" -> "SW"
                    else -> if (currentHwdec.contains("mediacodec")) "HW" else "SW"
                }
                if (detectedMode == "SW") {
                    if (playerState.requestedDecoderMode in listOf("HW", "HW+")) {
                        // User specifically requested HW or HW+, but media/chipset failed and fell back to SW
                        playerState.isHwDecoderUnsupported = true
                        playerState.hwDecodeMode = "SW"
                        playerState.activeDecoderMode = "SW"
                        playerState.requestedDecoderMode = null
                        playerState.showToast("Hardware decoding unsupported for this format (Active: SW)")
                    } else if (playerState.hwDecodeMode in listOf("HW", "HW+")) {
                        // Engine fell back to SW on initial media load with default HW setting
                        playerState.isHwDecoderUnsupported = true
                        playerState.hwDecodeMode = "SW"
                        playerState.activeDecoderMode = "SW"
                    } else {
                        playerState.activeDecoderMode = "SW"
                    }
                } else {
                    // Hardware decode succeeded
                    playerState.isHwDecoderUnsupported = false
                    playerState.activeDecoderMode = detectedMode
                    playerState.hwDecodeMode = detectedMode
                    playerState.requestedDecoderMode = null
                }
            }
            if (dur != null && dur > 0) {
                playerState.durationMs = dur * 1000L
                if (!playerState.isCasting && pos != null && !playerState.isScrubbing) {
                    playerState.positionMs = pos * 1000L
                }
                // mpv reports a valid duration slightly before chapter-list finishes
                // populating for some containers, so a single read-on-first-tick could
                // permanently miss real chapters (confirmed live: a file with chapters
                // still showed "No chapters"). Keep retrying for a few ticks until we
                // actually see some, then stop — no point polling forever on a file that
                // genuinely has none.
                if (playerState.embeddedChapters.isEmpty() && chapterAttempts < 10) {
                    val read = readMpvChapters()
                    if (read.isNotEmpty()) {
                        playerState.embeddedChapters = read
                        playerState.refreshEffectiveChapters()
                    }
                    chapterAttempts++
                }
            }
            tick++
            if (tick % 2 == 0) {
                playerState.tickSleepTimer()
            }
            if (tick % 30 == 0 && playerState.isPlaying) { // every ~15s (500ms * 30), only while playing
                val finished = playerState.durationMs > 0 &&
                    playerState.positionMs >= playerState.durationMs - 1000L
                onPersistWatchState(finished)
            }
            delay(500)
        }
    }

    // High-responsiveness (150ms) loop checker when chapter or bookmark looping is active
    LaunchedEffect(playerState.loopingChapterIndex, playerState.loopingBookmarkId, playerState.isPlaying) {
        val loopIdx = playerState.loopingChapterIndex
        val loopBmId = playerState.loopingBookmarkId
        if ((loopIdx != -1 || loopBmId != null) && playerState.isPlaying) {
            while (isActive && playerState.loopingChapterIndex == loopIdx && playerState.loopingBookmarkId == loopBmId) {
                if (!playerState.isScrubbing) {
                    val pos = MPVLib.getPropertyInt("time-pos")
                    if (pos != null) {
                        val posMs = pos * 1000L
                        if (loopIdx != -1) {
                            val curCh = playerState.chapters.getOrNull(loopIdx)
                            if (curCh != null) {
                                val nextTimeMs = playerState.chapters.getOrNull(loopIdx + 1)?.timeMs ?: playerState.durationMs
                                val isEof = MPVLib.getPropertyBoolean("eof-reached") == true
                                if (isEof || (nextTimeMs > curCh.timeMs && posMs >= nextTimeMs - 250L)) {
                                    MPVLib.command(arrayOf("seek", (curCh.timeMs / 1000.0).toString(), "absolute+exact"))
                                    playerState.positionMs = curCh.timeMs
                                }
                            }
                        } else if (loopBmId != null) {
                            val curBm = playerState.bookmarks.firstOrNull { it.id == loopBmId }
                            if (curBm != null) {
                                val sorted = playerState.bookmarks.sortedBy { it.positionMs }
                                val idx = sorted.indexOfFirst { it.id == loopBmId }
                                val nextTimeMs = if (idx != -1 && idx < sorted.size - 1) sorted[idx + 1].positionMs else playerState.durationMs
                                val isEof = MPVLib.getPropertyBoolean("eof-reached") == true
                                if (isEof || (nextTimeMs > curBm.positionMs && posMs >= nextTimeMs - 250L)) {
                                    MPVLib.command(arrayOf("seek", (curBm.positionMs / 1000.0).toString(), "absolute+exact"))
                                    playerState.positionMs = curBm.positionMs
                                }
                            }
                        }
                    }
                }
                delay(150)
            }
        }
    }
}
