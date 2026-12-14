package com.freedom.player.feature.player

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.*
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.playback.MpvChapter
import com.freedom.player.core.ui.components.LoopState
import `is`.xyz.mpv.MPVLib


/**
 * High-Performance, Stable State Controller for FreedomPlayer.
 *
 * Annotated with @Stable to guarantee smart recomposition skipping across all player UI trees.
 * Deconstructed into modular sub-engines:
 * - PlayerAudioEngine: 10-band equalizer, AV sync delay, night mode (DRC), pitch preservation, volume boost
 * - PlayerVideoEngine: MPV video equalizers (brightness, contrast, saturation, gamma, sharpen, grain, denoise, deband), orientation & flip
 * - PlayerTrackEngine: Audio/subtitle track querying and switching, subtitle delay/positioning, MediaInfo
 */
@Stable
class PlayerState(
    videoTitle: String,
    videoPath: String?,
    initialPositionMs: Long,
    initialSettings: com.freedom.player.core.data.AppSettings? = null,
    initialOrientation: PlayerOrientationMode = PlayerOrientationMode.LANDSCAPE
) : MPVLib.EventObserver {
    var effectiveSettings by mutableStateOf(
        initialSettings
            ?: com.freedom.player.core.data.MediaLibraryStore.cachedAppSettings
            ?: com.freedom.player.core.data.AppSettings()
    )
        internal set

    var pendingPersistentBackgroundPlayEnable by mutableStateOf(false)
    var onSelectYouTubeQuality: ((Int) -> Unit)? = null
    var onSelectYouTubeAudioTrack: ((Int) -> Unit)? = null
    var onSelectYouTubeRelatedVideo: ((com.freedom.player.core.network.youtube.YouTubeSearchItem) -> Unit)? = null
    var onRefreshExpiredYouTubeStream: ((Long) -> Unit)? = null
    var resolvingRelatedVideoId by mutableStateOf<String?>(null)
    var youTubeAudioTrackVersion by mutableIntStateOf(0)

    fun updateEffectiveSettings(newSettings: com.freedom.player.core.data.AppSettings) {
        effectiveSettings = newSettings
        isAutoplayNext = newSettings.autoPlayNext
        if (!isSessionBackgroundPlayActive) {
            backgroundPlay = newSettings.backgroundPlayDefault
        }
    }

    /**
     * Synchronizes all live UI, gesture, system-bar, seekbar, and preset state fields
     * on [PlayerState] from [newSettings] so preset switches or Settings changes
     * take effect immediately without leaving stale fields from a previous preset.
     */
    fun syncUiFromSettings(newSettings: com.freedom.player.core.data.AppSettings) {
        updateEffectiveSettings(newSettings)
        hdrMode = newSettings.hdrMode
        liftSubtitlesAboveControls = newSettings.liftSubtitlesAboveControls
        subtitleLiftMode = newSettings.subtitleLiftMode
        subtitleManualLiftAmount = newSettings.subtitleManualLiftAmount
        subPosition = newSettings.subtitlePosition
        subBackgroundOpacity = newSettings.subtitleBackgroundOpacity
        subAssOverride = newSettings.subtitleAssOverride
        landscapeControlsInCenter = newSettings.landscapeControlsInCenter
        landscapeCenterConfig = newSettings.landscapeCenterConfig
        landscapeBottomConfig = newSettings.landscapeBottomConfig
        isCustomModeActive = newSettings.isCustomModeActive
        customLandscapeLayout = newSettings.customLandscapeLayout
        activePresetName = newSettings.activePresetName ?: com.freedom.player.core.data.StudioTemplates.DEFAULT_PRESET_NAME
        customStudioLayout = newSettings.customStudioLayout
        fcastBroadcasterEnabled = newSettings.fcastBroadcasterEnabled
        fcastAutoServeSubtitles = newSettings.fcastAutoServeSubtitles
        controlsTimeoutSeconds = newSettings.controlsTimeoutSeconds
        controlsAnimation = newSettings.controlsAnimation
        progressBarStyle = newSettings.customStudioLayout?.progressBarStyle ?: newSettings.progressBarStyle
        progressBarThickness = newSettings.customStudioLayout?.progressBarThickness ?: newSettings.progressBarThickness
        progressBarColor = newSettings.customStudioLayout?.progressBarColorHex ?: newSettings.progressBarColor
        progressBarPinStyle = newSettings.customStudioLayout?.progressBarPinStyle ?: newSettings.progressBarPinStyle
        progressBarPinSize = newSettings.customStudioLayout?.progressBarPinSize ?: newSettings.progressBarPinSize
        progressBarPinExcitedSize = newSettings.customStudioLayout?.progressBarPinExcitedSize ?: newSettings.progressBarPinExcitedSize
        progressBarPinColor = newSettings.customStudioLayout?.progressBarPinColorHex ?: newSettings.progressBarPinColor
        progressBarCapsuleHousing = newSettings.customStudioLayout?.progressBarCapsuleHousing ?: newSettings.progressBarCapsuleHousing
        rememberBrightness = newSettings.rememberBrightness
        doubleTapSeekSeconds = newSettings.doubleTapSeekSeconds
        doubleTapSeekAnimation = newSettings.doubleTapSeekAnimation
        doubleTapCenterPlayPause = newSettings.doubleTapCenterPlayPause
        enableChaptersInSeekbar = newSettings.enableChaptersInSeekbar
        enableSeekbarThumbnailPreview = newSettings.customStudioLayout?.enableSeekbarThumbnailPreview ?: newSettings.enableSeekbarThumbnailPreview
        enableSeekbarFilmstripGallery = newSettings.customStudioLayout?.enableSeekbarFilmstripGallery ?: newSettings.enableSeekbarFilmstripGallery
        filmstripStyle = newSettings.customStudioLayout?.filmstripStyle ?: newSettings.filmstripStyle
        pressHold2x = newSettings.pressHold2x
        pressHoldSpeed = newSettings.pressHoldSpeed
        tapToSeek = newSettings.tapToSeek
        enableFineScrubbing = newSettings.enableFineScrubbing
        scrubbingEngine = newSettings.scrubbingEngine
        mpvSeekPrecision = newSettings.mpvSeekPrecision
        hapticFeedback = newSettings.hapticFeedback
        hapticSeek = newSettings.hapticSeek
        hapticSeekbar = newSettings.hapticSeekbar
        hapticVolumeBrightness = newSettings.hapticVolumeBrightness
        hapticLock = newSettings.hapticLock
        showStatusBarInPlayer = newSettings.showStatusBarInPlayer
        showNavBarInPlayer = newSettings.showNavBarInPlayer
        transparentStatusBarInLandscape = newSettings.transparentStatusBarInLandscape
        transparentNavBarInLandscape = newSettings.transparentNavBarInLandscape
        swipeOverlayStyle = newSettings.customStudioLayout?.swipeOverlayStyle ?: newSettings.swipeOverlayStyle
        swipeOverlayContainerMode = newSettings.customStudioLayout?.swipeOverlayContainerMode ?: newSettings.swipeOverlayContainerMode
        enableSpeedSwipe = newSettings.enableSpeedSwipe
        enableSeekSwipe = newSettings.enableSeekSwipe
        enableVolumeSwipe = newSettings.enableVolumeSwipe
        enableBrightnessSwipe = newSettings.enableBrightnessSwipe
        quickActionsStyle = newSettings.quickActionsStyle
        chaptersPanelLayout = newSettings.chaptersPanelLayout
    }

    // Sub-engine delegations
    val audioEngine = PlayerAudioEngine(
        initialPreset = effectiveSettings.defaultEqualizerPreset,
        initialGains = effectiveSettings.defaultAudioEqGains,
        initialPitchCorrection = effectiveSettings.audioPitchCorrection,
        initialDrc = effectiveSettings.audioDrc,
        initialVolumeBoost = effectiveSettings.enableVolumeBoost,
        showToast = { showToast(it) }
    )

    val videoEngine = PlayerVideoEngine(
        initialBrightness = effectiveSettings.defaultVideoBrightness,
        initialContrast = effectiveSettings.defaultVideoContrast,
        initialSaturation = effectiveSettings.defaultVideoSaturation,
        initialGamma = effectiveSettings.defaultVideoGamma,
        initialHue = effectiveSettings.defaultVideoHue,
        initialFilterPreset = effectiveSettings.defaultVideoFilterPreset,
        initialSharpen = effectiveSettings.defaultVideoSharpen,
        initialFilmGrain = effectiveSettings.defaultVideoFilmGrain,
        initialDenoise = effectiveSettings.defaultVideoDenoise,
        initialDeband = effectiveSettings.defaultVideoDeband,
        showToast = { showToast(it) }
    )

    val trackEngine = PlayerTrackEngine(
        initialSubPosition = effectiveSettings.subtitlePosition,
        initialSubOpacity = effectiveSettings.subtitleBackgroundOpacity,
        initialSubAssOverride = effectiveSettings.subtitleAssOverride,
        initialSubtitlesEnabled = effectiveSettings.subtitlesEnabledByDefault,
        showToast = { showToast(it) }
    )

    var videoTitle by mutableStateOf(videoTitle)
    var videoPath by mutableStateOf(videoPath)
    var orientationMode by mutableStateOf(initialOrientation)
    var isHdrVideo by mutableStateOf(false)
    var videoHdrType by mutableStateOf("SDR")
    var hdrMode by mutableStateOf(effectiveSettings.hdrMode)
    var liftSubtitlesAboveControls by mutableStateOf(effectiveSettings.liftSubtitlesAboveControls)
    var subtitleLiftMode by mutableStateOf(effectiveSettings.subtitleLiftMode)
    var subtitleManualLiftAmount by mutableIntStateOf(effectiveSettings.subtitleManualLiftAmount)
    var activeSubText by mutableStateOf("")
    var activeSubCodec by mutableStateOf<String?>(null)
    val isBitmapOrPreservedAssSub: Boolean
        get() = SubtitleStyleEngine.isBitmapOrPreservedAss(activeSubCodec, effectiveSettings.subtitleAssOverride)
    var bottomControlsHeightPx by mutableIntStateOf(0)

    var isPlaying by mutableStateOf(true)
    var isLocked by mutableStateOf(false)
    var controlsVisible by mutableStateOf(true)
    var landscapeControlsInCenter by mutableStateOf(effectiveSettings.landscapeControlsInCenter)
    var landscapeCenterConfig by mutableStateOf(effectiveSettings.landscapeCenterConfig)
    var landscapeBottomConfig by mutableStateOf(effectiveSettings.landscapeBottomConfig)
    var isCustomModeActive by mutableStateOf(effectiveSettings.isCustomModeActive)
    var customLandscapeLayout by mutableStateOf(effectiveSettings.customLandscapeLayout)
    var activePresetName by mutableStateOf(effectiveSettings.activePresetName ?: com.freedom.player.core.data.StudioTemplates.DEFAULT_PRESET_NAME)
    var customStudioLayout by mutableStateOf<StudioLayoutConfig?>(
        effectiveSettings.customStudioLayout
            ?: com.freedom.player.core.data.StudioTemplates.starterForPreset(effectiveSettings.activePresetName ?: com.freedom.player.core.data.StudioTemplates.DEFAULT_PRESET_NAME)
    )
    var isEditMode by mutableStateOf(false)
    var activeWorkbenchZone by mutableStateOf<String?>(null)
    var selectedEditZone by mutableStateOf<String?>(null)
    var selectedEditTokenIndex by mutableIntStateOf(-1)
    var controlsTimeoutSeconds by mutableStateOf(effectiveSettings.controlsTimeoutSeconds)
    var controlsAnimation by mutableStateOf(effectiveSettings.controlsAnimation)
    var progressBarStyle by mutableStateOf(effectiveSettings.progressBarStyle)
    var progressBarThickness by mutableStateOf(effectiveSettings.progressBarThickness)
    var progressBarColor by mutableStateOf(effectiveSettings.progressBarColor)
    var progressBarPinStyle by mutableStateOf(effectiveSettings.progressBarPinStyle)
    var progressBarPinSize by mutableStateOf(effectiveSettings.progressBarPinSize)
    var progressBarPinExcitedSize by mutableStateOf(effectiveSettings.progressBarPinExcitedSize)
    var progressBarPinColor by mutableStateOf(effectiveSettings.progressBarPinColor)
    var progressBarCapsuleHousing by mutableStateOf(effectiveSettings.progressBarCapsuleHousing)
    var doubleTapSeekSeconds by mutableStateOf(effectiveSettings.doubleTapSeekSeconds)
    var doubleTapSeekAnimation by mutableStateOf(effectiveSettings.doubleTapSeekAnimation)
    var doubleTapCenterPlayPause by mutableStateOf(effectiveSettings.doubleTapCenterPlayPause)
    var enableChaptersInSeekbar by mutableStateOf(effectiveSettings.enableChaptersInSeekbar)
    var enableSeekbarThumbnailPreview by mutableStateOf(effectiveSettings.enableSeekbarThumbnailPreview)
    var enableSeekbarFilmstripGallery by mutableStateOf(effectiveSettings.enableSeekbarFilmstripGallery)
    var filmstripStyle by mutableStateOf(effectiveSettings.filmstripStyle)
    var pressHold2x by mutableStateOf(effectiveSettings.pressHold2x)
    var pressHoldSpeed by mutableStateOf(effectiveSettings.pressHoldSpeed)
    var tapToSeek by mutableStateOf(effectiveSettings.tapToSeek)
    var enableFineScrubbing by mutableStateOf(effectiveSettings.enableFineScrubbing)
    var scrubbingEngine by mutableStateOf(effectiveSettings.scrubbingEngine)
    var mpvSeekPrecision by mutableStateOf(effectiveSettings.mpvSeekPrecision)
    var hapticFeedback by mutableStateOf(effectiveSettings.hapticFeedback)
    var hapticSeek by mutableStateOf(effectiveSettings.hapticSeek)
    var hapticSeekbar by mutableStateOf(effectiveSettings.hapticSeekbar)
    var hapticVolumeBrightness by mutableStateOf(effectiveSettings.hapticVolumeBrightness)
    var hapticLock by mutableStateOf(effectiveSettings.hapticLock)
    var showStatusBarInPlayer by mutableStateOf(effectiveSettings.showStatusBarInPlayer)
    var showNavBarInPlayer by mutableStateOf(effectiveSettings.showNavBarInPlayer)
    var transparentStatusBarInLandscape by mutableStateOf(effectiveSettings.transparentStatusBarInLandscape)
    var transparentNavBarInLandscape by mutableStateOf(effectiveSettings.transparentNavBarInLandscape)
    var swipeOverlayStyle by mutableStateOf(effectiveSettings.swipeOverlayStyle)
    var swipeOverlayContainerMode by mutableStateOf(effectiveSettings.swipeOverlayContainerMode)
    var enableSpeedSwipe by mutableStateOf(effectiveSettings.enableSpeedSwipe)
    var enableSeekSwipe by mutableStateOf(effectiveSettings.enableSeekSwipe)
    var enableVolumeSwipe by mutableStateOf(effectiveSettings.enableVolumeSwipe)
    var enableBrightnessSwipe by mutableStateOf(effectiveSettings.enableBrightnessSwipe)
    var onHapticFeedback: (() -> Unit)? = null
    var onHapticSeek: (() -> Unit)? = null
    var onHapticSeekbar: (() -> Unit)? = null
    var onHapticTick: (() -> Unit)? = null
    var onHapticLock: (() -> Unit)? = null

    fun triggerHaptic() {
        if (hapticFeedback) onHapticFeedback?.invoke()
    }

    fun triggerSeekHaptic() {
        if (hapticFeedback && hapticSeek) onHapticSeek?.invoke()
    }

    fun triggerSeekbarHaptic() {
        if (hapticFeedback && hapticSeekbar) onHapticSeekbar?.invoke()
    }

    fun triggerTickHaptic() {
        if (hapticFeedback && hapticVolumeBrightness) onHapticTick?.invoke()
    }

    fun triggerLockHaptic() {
        if (hapticFeedback && hapticLock) onHapticLock?.invoke()
    }

    var positionMs by mutableLongStateOf(initialPositionMs)
    var durationMs by mutableLongStateOf(1L)
    val progress: Float by derivedStateOf {
        if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    }

    var hasSignaledEnd by mutableStateOf(false)
    var chapters by mutableStateOf<List<MpvChapter>>(emptyList())
    var embeddedChapters by mutableStateOf<List<MpvChapter>>(emptyList())
    var customChapters by mutableStateOf<List<com.freedom.player.core.data.CustomChapter>>(emptyList())
    var overrideEmbeddedChapters by mutableStateOf(false)
    var bookmarks by mutableStateOf<List<com.freedom.player.core.data.Bookmark>>(emptyList())

    fun refreshEffectiveChapters() {
        chapters = if (customChapters.isNotEmpty() && (overrideEmbeddedChapters || embeddedChapters.isEmpty())) {
            customChapters.map { MpvChapter(it.title.ifBlank { "Chapter" }, it.timeMs) }
        } else {
            embeddedChapters
        }
    }

    var loopingChapterIndex by mutableIntStateOf(-1)
    var loopingBookmarkId by mutableStateOf<String?>(null)

    fun toggleLoopChapter(index: Int) {
        if (loopingChapterIndex == index) {
            loopingChapterIndex = -1
            showToast("Chapter loop: Off")
        } else if (index in chapters.indices) {
            loopingChapterIndex = index
            loopingBookmarkId = null
            val ch = chapters[index]
            positionMs = ch.timeMs
            `is`.xyz.mpv.MPVLib.command(arrayOf("seek", (ch.timeMs / 1000.0).toString(), "absolute+exact"))
            showToast("Looping: ${ch.title}")
        }
    }

    fun toggleLoopBookmark(bookmarkId: String) {
        if (loopingBookmarkId == bookmarkId) {
            loopingBookmarkId = null
            showToast("Bookmark loop: Off")
        } else {
            loopingBookmarkId = bookmarkId
            loopingChapterIndex = -1
            val bm = bookmarks.firstOrNull { it.id == bookmarkId }
            if (bm != null) {
                positionMs = bm.positionMs
                `is`.xyz.mpv.MPVLib.command(arrayOf("seek", (bm.positionMs / 1000.0).toString(), "absolute+exact"))
                showToast("Looping: ${bm.note.ifBlank { "Bookmark" }}")
            }
        }
    }

    var loopState by mutableStateOf(
        when (effectiveSettings.defaultLoopMode) {
            "SINGLE" -> LoopState.SINGLE
            "PLAYLIST" -> LoopState.PLAYLIST
            else -> LoopState.OFF
        }
    )
    var playbackSpeed by mutableFloatStateOf(effectiveSettings.defaultPlaybackSpeed)
    var isMuted by mutableStateOf(false)

    var aspectMode by mutableStateOf(
        when (effectiveSettings.defaultAspectMode) {
            "CROP" -> AspectMode.CROP
            "STRETCH" -> AspectMode.STRETCH
            "ORIGINAL" -> AspectMode.ORIGINAL
            "16:9" -> AspectMode.RATIO_16_9
            "4:3" -> AspectMode.RATIO_4_3
            "21:9" -> AspectMode.RATIO_21_9
            else -> AspectMode.FIT
        }
    )
    var showAspectDialog by mutableStateOf(false)
    var videoAspectRatio by mutableStateOf<Float?>(null)
    var mpvOsdWidthPx by mutableIntStateOf(0)
    var mpvOsdHeightPx by mutableIntStateOf(0)
    var mpvMarginLeftPx by mutableIntStateOf(0)
    var mpvMarginRightPx by mutableIntStateOf(0)
    var mpvMarginTopPx by mutableIntStateOf(0)
    var mpvMarginBottomPx by mutableIntStateOf(0)
    var bubbleGroupExpanded by mutableStateOf(false)
    var quickActionsStyle by mutableStateOf(effectiveSettings.quickActionsStyle)
    var chaptersPanelLayout by mutableStateOf(effectiveSettings.chaptersPanelLayout)
    var quickHeaderPanelOpen by mutableStateOf(false)
    var userInteractionToken by mutableIntStateOf(0)
    fun resetControlsTimeout() {
        userInteractionToken++
    }

    var backgroundPlay by mutableStateOf(effectiveSettings.backgroundPlayDefault)
    var isSessionBackgroundPlayActive by mutableStateOf(false)
    var onBackgroundPlayChanged: ((Boolean) -> Unit)? = null
    var onCheckNotificationPermission: (() -> Boolean)? = null
    var onRequestNotificationPermission: (() -> Unit)? = null

    fun toggleBackgroundPlay() {
        if (!backgroundPlay && onCheckNotificationPermission?.invoke() == false) {
            onRequestNotificationPermission?.invoke()
            return
        }
        backgroundPlay = !backgroundPlay
        isSessionBackgroundPlayActive = (backgroundPlay != effectiveSettings.backgroundPlayDefault)
        onBackgroundPlayChanged?.invoke(backgroundPlay)
        showToast(if (backgroundPlay) "Background Play: On" else "Background Play: Off")
    }

    fun forceEnableBackgroundPlay() {
        backgroundPlay = true
        isSessionBackgroundPlayActive = (!effectiveSettings.backgroundPlayDefault)
        onBackgroundPlayChanged?.invoke(true)
        showToast("Background Play: On")
    }

    fun resetSessionBackgroundPlay() {
        if (isSessionBackgroundPlayActive) {
            backgroundPlay = effectiveSettings.backgroundPlayDefault
            isSessionBackgroundPlayActive = false
            onBackgroundPlayChanged?.invoke(backgroundPlay)
        }
    }

    var brightnessLevel by mutableIntStateOf(50)
    var rememberBrightness by mutableStateOf(true)
    var mediaVolumeStep by mutableIntStateOf(-1) // -1 = uninitialized; synced with AudioManager.STREAM_MUSIC
    var videoZoom by mutableDoubleStateOf(0.0) // Synced with mpv video-zoom property (-0.5..2.0)

    private var pausedByOverlay = false
    fun pauseForOverlay() {
        if (isPlaying) {
            pausedByOverlay = true
            togglePlay()
        }
    }
    fun resumeFromOverlay() {
        if (pausedByOverlay && !isPlaying) togglePlay()
        pausedByOverlay = false
    }

    var panelOpen by mutableStateOf(false)
    var isLandscapeSidebarOpen by mutableStateOf(false)
    var isFilmstripGalleryOpen by mutableStateOf(false)

    fun openFilmstripGallery() {
        triggerSeekbarHaptic()
        isFilmstripGalleryOpen = true
        isScrubbing = false
        isSeekbarScrubbing = false
        controlsVisible = true
        pauseForOverlay()
    }

    fun closeFilmstripGallery() {
        triggerSeekbarHaptic()
        isFilmstripGalleryOpen = false
        resumeFromOverlay()
        resetControlsTimeout()
    }

    var activePanelTab by mutableStateOf("chapters")
    var showBookmarkDialog by mutableStateOf(false)
    var pendingBookmarkNote by mutableStateOf("")

    fun openPanel(tab: String) {
        activePanelTab = tab
        if (orientationMode == PlayerOrientationMode.PORTRAIT) {
            panelOpen = true
        } else {
            isLandscapeSidebarOpen = true
        }
    }

    fun togglePanel(tab: String) {
        if (orientationMode == PlayerOrientationMode.PORTRAIT) {
            if (panelOpen && activePanelTab == tab) {
                panelOpen = false
            } else {
                activePanelTab = tab
                panelOpen = true
            }
        } else {
            if (isLandscapeSidebarOpen && activePanelTab == tab) {
                isLandscapeSidebarOpen = false
            } else {
                activePanelTab = tab
                isLandscapeSidebarOpen = true
            }
        }
    }

    fun closePanels() {
        panelOpen = false
        isLandscapeSidebarOpen = false
    }

    // YouTube Portrait Mode (State 2) dedicated state
    var portraitVideoHeightDp by mutableStateOf<Float?>(null)
    var portraitDragFraction by mutableStateOf<Float?>(null)
    var portraitMotionProgress by mutableFloatStateOf(0f)
    var portraitVideoTravelPx by mutableFloatStateOf(0f)
    var portraitFeedScrollOffset by mutableIntStateOf(0)
    var isFeedAtTopAtGestureStart by mutableStateOf(false)
    var isMinimizingToMiniPlayer by mutableStateOf(false)
    var is2xSpeedActive by mutableStateOf(false)
    var speedBefore2x by mutableFloatStateOf(1.0f)
    var isAutoplayNext by mutableStateOf(effectiveSettings.autoPlayNext)
    var isAmbientModeEnabled by mutableStateOf(false)
    var isYouTubeSettingsOpen by mutableStateOf(false)
    var youTubeSettingsSubpage by mutableStateOf<String?>(null)
    var isYouTubeChaptersSheetOpen by mutableStateOf(false)
    var isMetadataExpanded by mutableStateOf(false)
    var returnToState1OnDockedSettingsDismiss by mutableStateOf(false)

    /**
     * Opens the State 2 solid-matte docked settings sheet directly from State 1 triggers
     * (3-dot menu, CC/decoder/media badges, quick action long-presses) and remembers to
     * collapse back to State 1 when dismissed.
     */
    fun openDockedSettingsFromPortraitState1(page: PlaybackMenuPage = PlaybackMenuPage.ROOT) {
        isYouTubeChaptersSheetOpen = false
        activeMenuPage = page
        returnToState1OnDockedSettingsDismiss = !panelOpen
        isYouTubeSettingsOpen = true
        threeDotMenuOpen = true
        panelOpen = true
    }

    /**
     * Closes the State 2 docked settings sheet and returns to State 1 when originally
     * invoked from State 1 (Option A), leaving State 2 open when invoked via its own gear button.
     */
    fun dismissDockedSettings() {
        val shouldCollapseToState1 = returnToState1OnDockedSettingsDismiss
        returnToState1OnDockedSettingsDismiss = false
        isYouTubeSettingsOpen = false
        threeDotMenuOpen = false
        activeMenuPage = PlaybackMenuPage.ROOT
        if (shouldCollapseToState1) {
            panelOpen = false
        }
    }

    fun start2xSpeed() {
        if (!is2xSpeedActive) {
            speedBefore2x = playbackSpeed
            is2xSpeedActive = true
            playbackSpeed = 2.0f
            MPVLib.setPropertyDouble("speed", 2.0)
            triggerSeekHaptic()
        }
    }

    fun stop2xSpeed() {
        if (is2xSpeedActive) {
            is2xSpeedActive = false
            playbackSpeed = speedBefore2x
            MPVLib.setPropertyDouble("speed", speedBefore2x.toDouble())
        }
    }

    fun skipToNextVideo() {
        onNextVideo?.invoke(positionMs, durationMs)
    }

    fun skipToPreviousVideo() {
        if (positionMs > 3000L) {
            seekTo(0f, exact = true)
        } else {
            onPreviousVideo?.invoke(positionMs, durationMs)
        }
    }

    var toastMessage by mutableStateOf<String?>(null)
    var toastToken by mutableIntStateOf(0)
    fun showToast(msg: String) {
        toastMessage = msg
        toastToken++
    }

    var threeDotMenuOpen by mutableStateOf(false)
    var activeMenuPage by mutableStateOf(PlaybackMenuPage.ROOT)
    var hwDecodeMode by mutableStateOf(
        when (effectiveSettings.hardwareDecodingProfile) {
            "mediacodec-copy" -> "HW+"
            "sw" -> "SW"
            else -> "HW"
        }
    )
    var activeDecoderMode by mutableStateOf<String?>(null)
    var isHwDecoderUnsupported by mutableStateOf(false)
    var requestedDecoderMode by mutableStateOf<String?>(null)
    val effectiveDecoderBadge: String
        get() = activeDecoderMode ?: hwDecodeMode

    var onUpdateDecoderPreference: ((String) -> Unit)? = null
    var onSubtitleSettingsUpdated: ((com.freedom.player.core.data.AppSettings) -> Unit)? = null

    fun updateSubtitleSettings(
        inState2: Boolean = (orientationMode == PlayerOrientationMode.PORTRAIT && panelOpen),
        transform: (com.freedom.player.core.data.AppSettings) -> com.freedom.player.core.data.AppSettings
    ) {
        val updated = transform(effectiveSettings)
        syncUiFromSettings(updated)
        SubtitleStyleEngine.applyToMpv(
            updated,
            inState2 = inState2,
            applyMarginY = false,
            isBitmapOrPreservedAss = SubtitleStyleEngine.isBitmapOrPreservedAss(activeSubCodec, updated.subtitleAssOverride)
        )
        onSubtitleSettingsUpdated?.invoke(updated)
    }

    fun setDecoderMode(mode: String, persist: Boolean = true) {
        val validMode = when (mode) {
            "HW+", "SW" -> mode
            else -> "HW"
        }
        requestedDecoderMode = validMode
        hwDecodeMode = validMode
        activeDecoderMode = validMode
        if (validMode == "SW") {
            isHwDecoderUnsupported = false
        }
        val hwdecValue = when (validMode) {
            "HW+" -> "mediacodec-copy"
            "HW" -> "mediacodec"
            "SW" -> "no"
            else -> "mediacodec"
        }
        try {
            MPVLib.setPropertyString("hwdec-codecs", com.freedom.player.core.playback.MpvInitializer.MPV_HWDEC_CODECS_WHITELIST)
            MPVLib.setPropertyString("hwdec", hwdecValue)
            MPVLib.command(arrayOf("video-reload"))
        } catch (e: Exception) {
            android.util.Log.w("PlayerState", "Failed to set mpv hwdec property", e)
        }
        val profile = when (validMode) {
            "HW+" -> "mediacodec-copy"
            "SW" -> "sw"
            else -> "mediacodec"
        }
        if (persist) {
            onUpdateDecoderPreference?.invoke(profile)
        }
        showToast("Decoder: $validMode")
    }

    fun cycleDecoderMode() {
        val modes = listOf("HW", "SW", "HW+")
        val currentIdx = modes.indexOf(effectiveDecoderBadge).coerceAtLeast(0)
        val nextMode = modes[(currentIdx + 1) % modes.size]
        setDecoderMode(nextMode, persist = true)
    }

    var showHwDecodeMenu by mutableStateOf(false)

    var showAvSyncDialog by mutableStateOf(false)
    var showSubSyncDialog by mutableStateOf(false)
    var showSubPosDialog by mutableStateOf(false)
    var showSubtitleDialog by mutableStateOf(false)
    var requestExternalSubtitle by mutableStateOf(false)
    var showCastMenu by mutableStateOf(false)
    var isCasting by mutableStateOf(false)
    var castingDeviceName by mutableStateOf<String?>(null)
    var castingProtocol by mutableStateOf<com.freedom.player.core.network.fcast.CastProtocol?>(null)
    var showActiveCastDialog by mutableStateOf(false)
    var fcastBroadcasterEnabled by mutableStateOf(true)
    var fcastAutoServeSubtitles by mutableStateOf(true)

    // --- Video Engine Delegated Properties & Methods ---
    var videoRotate: Int
        get() = videoEngine.videoRotate
        set(value) { videoEngine.videoRotate = value }
    var isFlippedHorizontally: Boolean
        get() = videoEngine.isFlippedHorizontally
        set(value) { videoEngine.isFlippedHorizontally = value }
    var videoBrightness: Int
        get() = videoEngine.videoBrightness
        set(value) { videoEngine.videoBrightness = value }
    var videoContrast: Int
        get() = videoEngine.videoContrast
        set(value) { videoEngine.videoContrast = value }
    var videoSaturation: Int
        get() = videoEngine.videoSaturation
        set(value) { videoEngine.videoSaturation = value }
    var videoGamma: Int
        get() = videoEngine.videoGamma
        set(value) { videoEngine.videoGamma = value }
    var videoHue: Int
        get() = videoEngine.videoHue
        set(value) { videoEngine.setHue(value) }
    var videoFilterPreset: String
        get() = videoEngine.videoFilterPreset
        set(value) { videoEngine.videoFilterPreset = value }
    var videoSharpen: Int
        get() = videoEngine.videoSharpen
        set(value) { videoEngine.videoSharpen = value }
    var videoFilmGrain: Int
        get() = videoEngine.videoFilmGrain
        set(value) { videoEngine.videoFilmGrain = value }
    var videoDenoise: String
        get() = videoEngine.videoDenoise
        set(value) { videoEngine.videoDenoise = value }
    var videoDeband: Boolean
        get() = videoEngine.videoDeband
        set(value) { videoEngine.videoDeband = value }

    var onVideoFilterPresetChanged: ((com.freedom.player.core.data.VideoFilterProfile) -> Unit)?
        get() = videoEngine.onVideoFilterPresetChanged
        set(value) { videoEngine.onVideoFilterPresetChanged = value }

    var onVideoAdjustmentsChanged: ((contrast: Int, brightness: Int, gamma: Int, saturation: Int, hue: Int) -> Unit)?
        get() = videoEngine.onVideoAdjustmentsChanged
        set(value) { videoEngine.onVideoAdjustmentsChanged = value }

    fun setVideoRotation(angle: Int) = videoEngine.setVideoRotation(angle)
    fun toggleHorizontalFlip() = videoEngine.toggleHorizontalFlip()
    fun resetRotationAndFlip(showFeedback: Boolean = true) = videoEngine.resetRotationAndFlip(showFeedback)
    fun setBrightness(value: Int) = videoEngine.setBrightness(value)
    fun setContrast(value: Int) = videoEngine.setContrast(value)
    fun setSaturation(value: Int) = videoEngine.setSaturation(value)
    fun setGamma(value: Int) = videoEngine.setGamma(value)
    fun setHue(value: Int) = videoEngine.setHue(value)
    fun applyVideoFilter(profile: com.freedom.player.core.data.VideoFilterProfile) = videoEngine.applyPreset(profile)
    fun setSharpen(value: Int) = videoEngine.setSharpen(value)
    fun setFilmGrain(value: Int) = videoEngine.setFilmGrain(value)
    fun setDenoise(preset: String) = videoEngine.setDenoise(preset)
    fun setDeband(enabled: Boolean) = videoEngine.setDeband(enabled)
    fun resetVideoAdjustments() = videoEngine.resetVideoAdjustments()
    fun centerVideo() = videoEngine.centerVideo()

    // --- Audio Engine Delegated Properties & Methods ---
    var audioDelaySec: Double
        get() = audioEngine.audioDelaySec
        set(value) { audioEngine.audioDelaySec = value }
    var equalizerPreset: String
        get() = audioEngine.equalizerPreset
        set(value) { audioEngine.equalizerPreset = value }
    var onEqualizerChanged: ((String) -> Unit)?
        get() = audioEngine.onEqualizerChanged
        set(value) { audioEngine.onEqualizerChanged = value }
    var onEqualizerGainsChanged: ((List<Int>) -> Unit)?
        get() = audioEngine.onEqualizerGainsChanged
        set(value) { audioEngine.onEqualizerGainsChanged = value }
    var onAudioDrcChanged: ((Boolean) -> Unit)?
        get() = audioEngine.onAudioDrcChanged
        set(value) { audioEngine.onAudioDrcChanged = value }
    var onAudioPitchCorrectionChanged: ((Boolean) -> Unit)?
        get() = audioEngine.onAudioPitchCorrectionChanged
        set(value) { audioEngine.onAudioPitchCorrectionChanged = value }
    var onVolumeBoostChanged: ((Boolean) -> Unit)?
        get() = audioEngine.onVolumeBoostChanged
        set(value) { audioEngine.onVolumeBoostChanged = value }
    val audioEqFrequencies: List<Int> get() = audioEngine.audioEqFrequencies
    val audioEqGains: androidx.compose.runtime.snapshots.SnapshotStateList<Int> get() = audioEngine.audioEqGains
    var audioPitchCorrection: Boolean
        get() = audioEngine.audioPitchCorrection
        set(value) { audioEngine.audioPitchCorrection = value }
    var audioDrc: Boolean
        get() = audioEngine.audioDrc
        set(value) { audioEngine.audioDrc = value }
    var enableVolumeBoost: Boolean
        get() = audioEngine.enableVolumeBoost
        set(value) { audioEngine.enableVolumeBoost = value }
    var softwareBoostVolume: Int
        get() = audioEngine.softwareBoostVolume
        set(value) { audioEngine.softwareBoostVolume = value }

    fun adjustAudioDelay(deltaSec: Double) = audioEngine.adjustAudioDelay(deltaSec)
    fun resetAudioDelay() = audioEngine.resetAudioDelay()
    fun toggleAudioPitchCorrection() = audioEngine.toggleAudioPitchCorrection()
    fun toggleAudioDrc() = audioEngine.toggleAudioDrc()
    fun toggleVolumeBoost() = audioEngine.toggleVolumeBoost()
    fun applyAudioEqFilter() = audioEngine.applyAudioEqFilter()
    fun setAudioBandGain(index: Int, gainDb: Int) = audioEngine.setAudioBandGain(index, gainDb)
    fun resetAudioEqualizer() = audioEngine.resetAudioEqualizer()
    fun applyEqualizerPreset(preset: String) = audioEngine.applyEqualizerPreset(preset)
    fun cycleEqualizer() = audioEngine.cycleEqualizer()

    // --- Track Engine Delegated Properties & Methods ---
    var subDelaySec: Double
        get() = trackEngine.subDelaySec
        set(value) { trackEngine.subDelaySec = value }
    var subPosition: Int
        get() = trackEngine.subPosition
        set(value) { trackEngine.subPosition = value }
    var subBackgroundOpacity: Int
        get() = trackEngine.subBackgroundOpacity
        set(value) { trackEngine.subBackgroundOpacity = value }
    var subAssOverride: String
        get() = trackEngine.subAssOverride
        set(value) { trackEngine.subAssOverride = value }
    var lastLoadedSubtitlePath: String?
        get() = trackEngine.lastLoadedSubtitlePath
        set(value) { trackEngine.lastLoadedSubtitlePath = value }
    var subtitlesEnabled: Boolean
        get() = trackEngine.subtitlesEnabled
        set(value) { trackEngine.setSubtitlesVisibility(value, notifyUser = false) }

    fun toggleSubtitlesVisibility(notifyUser: Boolean = true): Boolean = trackEngine.toggleSubtitlesVisibility(notifyUser)
    fun setSubtitlesVisibility(visible: Boolean, notifyUser: Boolean = false) = trackEngine.setSubtitlesVisibility(visible, notifyUser)
    var currentAudioTrackId: Int?
        get() = trackEngine.currentAudioTrackId
        set(value) { trackEngine.currentAudioTrackId = value }
    var currentSubtitleTrackId: Int?
        get() = trackEngine.currentSubtitleTrackId
        set(value) { trackEngine.currentSubtitleTrackId = value }
    var trackListVersion: Int
        get() = trackEngine.trackListVersion
        set(value) { trackEngine.trackListVersion = value }

    fun adjustSubDelay(deltaSec: Double) = trackEngine.adjustSubDelay(deltaSec)
    fun resetSubDelay() = trackEngine.resetSubDelay()
    fun adjustSubPosition(delta: Int) = trackEngine.adjustSubPosition(delta)
    fun resetSubPosition() = trackEngine.resetSubPosition()
    fun setSubtitleBackgroundOpacity(opacity: Int) = trackEngine.setSubtitleBackgroundOpacity(opacity)
    fun setSubtitleAssOverride(mode: String) = trackEngine.setSubtitleAssOverride(mode)
    fun getAudioTracks(): List<MpvTrack> = trackEngine.getAudioTracks()
    fun selectAudioTrack(id: Int?) = trackEngine.selectAudioTrack(id)
    fun getSubtitleTracks(): List<MpvTrack> = trackEngine.getSubtitleTracks()
    fun selectSubtitleTrack(id: Int?) = trackEngine.selectSubtitleTrack(id)
    fun getMediaInfo(): MediaInfo = trackEngine.getMediaInfo(videoPath, videoTitle, durationMs)

    // Sleep Timer
    var sleepTimerOption by mutableStateOf(SleepTimerOption.OFF)
    var sleepTimerRemainingSec by mutableStateOf<Int?>(null)

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerOption = option
        if (option == SleepTimerOption.OFF) {
            sleepTimerRemainingSec = null
            showToast("Sleep timer turned off")
        } else if (option == SleepTimerOption.END_OF_VIDEO) {
            sleepTimerRemainingSec = null
            showToast("Sleep timer: at end of video")
        } else {
            sleepTimerRemainingSec = option.minutes * 60
            showToast("Sleep timer: ${option.minutes} min")
        }
    }

    fun tickSleepTimer() {
        val rem = sleepTimerRemainingSec ?: return
        if (rem <= 1) {
            sleepTimerRemainingSec = null
            sleepTimerOption = SleepTimerOption.OFF
            if (isPlaying) togglePlay()
            showToast("Sleep timer reached: Paused")
        } else {
            sleepTimerRemainingSec = rem - 1
        }
    }

    val chapterBoundaryFractions: List<Float> by derivedStateOf {
        if (chapters.isEmpty() || durationMs <= 0) emptyList()
        else chapters.drop(1).map { (it.timeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) }
    }

    val bookmarkFractions: List<Float> by derivedStateOf {
        if (bookmarks.isEmpty() || durationMs <= 0) emptyList()
        else bookmarks.map { (it.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) }
    }

    val currentChapterIndex: Int by derivedStateOf {
        if (chapters.isEmpty()) -1
        else {
            var activeIdx = 0
            for (i in chapters.indices) {
                if (chapters[i].timeMs <= positionMs) {
                    activeIdx = i
                } else {
                    break
                }
            }
            activeIdx
        }
    }

    val currentChapterTitle: String by derivedStateOf {
        val idx = currentChapterIndex
        if (idx in chapters.indices) chapters[idx].title else "No chapters"
    }

    // Cast Callbacks
    var onCastSeek: ((positionSeconds: Double) -> Unit)? = null
    var onCastPlayPause: ((isPlaying: Boolean) -> Unit)? = null
    var onCastVolume: ((volume: Float) -> Unit)? = null
    var tvVolumePercent by mutableIntStateOf(50)
    var lastUserToggleTimeMs: Long = 0L

    fun play() {
        if (isCasting) {
            isPlaying = true
            onCastPlayPause?.invoke(true)
        } else {
            lastUserToggleTimeMs = SystemClock.uptimeMillis()
            isPlaying = true
            MPVLib.command(arrayOf("set", "pause", "no"))
        }
    }

    fun pause() {
        if (isCasting) {
            isPlaying = false
            onCastPlayPause?.invoke(false)
        } else {
            lastUserToggleTimeMs = SystemClock.uptimeMillis()
            isPlaying = false
            MPVLib.command(arrayOf("set", "pause", "yes"))
        }
    }

    fun togglePlay() {
        if (isCasting) {
            isPlaying = !isPlaying
            onCastPlayPause?.invoke(isPlaying)
        } else {
            val now = SystemClock.uptimeMillis()
            val targetPlay = if (now - lastUserToggleTimeMs < 300L) {
                // Rapid double-tap: invert optimistic UI state directly
                !isPlaying
            } else {
                // Reconcile with native MPV pause property: if paused, target is play
                val nativePaused = MPVLib.getPropertyBoolean("pause")
                if (nativePaused != null) nativePaused else !isPlaying
            }
            lastUserToggleTimeMs = now
            isPlaying = targetPlay
            MPVLib.command(arrayOf("set", "pause", if (targetPlay) "no" else "yes"))
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    override fun eventProperty(property: String) {
        when (property) {
            "sub-text" -> mainHandler.post { activeSubText = "" }
            "current-tracks/sub/codec" -> mainHandler.post {
                activeSubCodec = null
                SubtitleStyleEngine.applyToMpv(
                    effectiveSettings,
                    inState2 = (orientationMode == PlayerOrientationMode.PORTRAIT && panelOpen),
                    applyMarginY = false,
                    isBitmapOrPreservedAss = false
                )
            }
        }
    }
    override fun eventProperty(property: String, value: Long) {}
    override fun eventProperty(property: String, value: Double) {}
    override fun eventProperty(property: String, value: String) {
        when (property) {
            "media-title" -> mainHandler.post {
                if (value.isNotBlank() && (videoTitle == "External Video" || videoTitle == "Video" || videoTitle.isBlank())) {
                    videoTitle = value
                }
            }
            "sub-text" -> mainHandler.post {
                activeSubText = value
            }
            "current-tracks/sub/codec" -> mainHandler.post {
                activeSubCodec = value.ifBlank { null }
                SubtitleStyleEngine.applyToMpv(
                    effectiveSettings,
                    inState2 = (orientationMode == PlayerOrientationMode.PORTRAIT && panelOpen),
                    applyMarginY = false,
                    isBitmapOrPreservedAss = SubtitleStyleEngine.isBitmapOrPreservedAss(
                        activeSubCodec,
                        effectiveSettings.subtitleAssOverride
                    )
                )
            }
        }
    }
    override fun eventProperty(property: String, value: Boolean) {
        if (property == "pause") {
            mainHandler.post {
                if (!isScrubbing) {
                    val realIsPlaying = !value
                    val now = SystemClock.uptimeMillis()
                    if (now - lastUserToggleTimeMs >= 300L || realIsPlaying == isPlaying) {
                        isPlaying = realIsPlaying
                    }
                }
            }
        }
    }
    override fun event(eventId: Int) {
        if (eventId == MPVLib.MpvEvent.MPV_EVENT_FILE_LOADED) {
            mainHandler.post {
                val activePath = runCatching { MPVLib.getPropertyString("path") }.getOrNull() ?: videoPath
                val ytSession = com.freedom.player.core.network.youtube.YouTubeSessionStore.getSession(activePath)
                if (ytSession != null && com.freedom.player.core.network.NetworkPrivacyGate.isAllowed()) {
                    val activeYtAudio = ytSession.activeAudioTrack
                    val shouldAttachExternal = activeYtAudio != null && (
                        ytSession.activeQuality?.isMuxed != true ||
                            ytSession.resolved.audioTracks.size > 1 ||
                            ytSession.activeAudioTrackIndex > 0
                        )
                    val ytAudioUrl = if (shouldAttachExternal) {
                        activeYtAudio?.url ?: ytSession.activeQuality?.audioUrl
                    } else {
                        ytSession.activeQuality?.audioUrl
                    }
                    if (!ytAudioUrl.isNullOrBlank()) {
                        runCatching {
                            val labelArg = activeYtAudio?.label?.takeIf { it.isNotBlank() } ?: "Audio"
                            val langArg = activeYtAudio?.languageCode?.takeIf { it.isNotBlank() } ?: "und"
                            MPVLib.command(arrayOf("audio-add", ytAudioUrl, "select", labelArg, langArg))
                            MPVLib.setPropertyBoolean("mute", false)
                        }
                    }
                    youTubeAudioTrackVersion++
                    trackListVersion++
                }
                val nativePaused = MPVLib.getPropertyBoolean("pause") ?: false
                isPlaying = !nativePaused
                val mediaTitle = MPVLib.getPropertyString("media-title")
                if (!mediaTitle.isNullOrBlank() && (videoTitle == "External Video" || videoTitle == "Video" || videoTitle.isBlank())) {
                    videoTitle = mediaTitle
                }
                val hdrInfo = com.freedom.player.core.playback.DisplayHdrHelper.detectVideoHdr()
                isHdrVideo = hdrInfo.isHdr
                videoHdrType = hdrInfo.formatName
                activeSubCodec = runCatching { MPVLib.getPropertyString("current-tracks/sub/codec") }.getOrNull()?.ifBlank { null }
                SubtitleStyleEngine.applyToMpv(
                    effectiveSettings,
                    inState2 = (orientationMode == PlayerOrientationMode.PORTRAIT && panelOpen),
                    applyMarginY = false,
                    isBitmapOrPreservedAss = SubtitleStyleEngine.isBitmapOrPreservedAss(
                        activeSubCodec,
                        effectiveSettings.subtitleAssOverride
                    )
                )
            }
        }
    }

    var isScrubbing by mutableStateOf(false)
    var isSeekbarScrubbing by mutableStateOf(false)
    private var wasPlayingBeforeScrub = false

    /** True only when dragging the seekbar while floating thumbnail preview is enabled. */
    val shouldFadeChromeForScrub: Boolean
        get() = isSeekbarScrubbing && enableSeekbarThumbnailPreview

    fun pauseForScrub() {
        if (isCasting) {
            onCastPlayPause?.invoke(false)
        } else {
            MPVLib.command(arrayOf("set", "pause", "yes"))
        }
    }

    fun resumeFromScrub() {
        if (isCasting) {
            isPlaying = true
            onCastPlayPause?.invoke(true)
        } else {
            lastUserToggleTimeMs = SystemClock.uptimeMillis()
            isPlaying = true
            MPVLib.command(arrayOf("set", "pause", "no"))
        }
    }

    fun onSeekStarted() {
        triggerSeekbarHaptic()
        isScrubbing = true
        isSeekbarScrubbing = true
        wasPlayingBeforeScrub = isPlaying
        if (isPlaying) {
            pauseForScrub()
        }
        controlsVisible = true
    }

    fun seekTo(fraction: Float, exact: Boolean = false) {
        val targetMs = (fraction.coerceIn(0f, 1f) * durationMs).toLong()
        seekToTimestamp(targetMs, exact)
    }

    fun seekToTimestamp(targetMs: Long, exact: Boolean = false) {
        if (exact) {
            triggerSeekbarHaptic()
        }
        val target = targetMs.coerceIn(0L, durationMs)
        positionMs = target
        if (isCasting) {
            if (exact) {
                onCastSeek?.invoke(target / 1000.0)
            }
        } else {
            val flags = if (exact) {
                "absolute+exact"
            } else if (scrubbingEngine == "mpv") {
                if (mpvSeekPrecision == "fast") "absolute+keyframes" else "absolute+exact"
            } else {
                "absolute"
            }
            MPVLib.command(arrayOf("seek", (target / 1000.0).toString(), flags))
        }
    }

    fun onSeekEnded(fraction: Float) {
        seekTo(fraction, exact = true)
        isScrubbing = false
        isSeekbarScrubbing = false
        resetControlsTimeout()
        if (loopingChapterIndex in chapters.indices) {
            val ch = chapters[loopingChapterIndex]
            val nextTime = chapters.getOrNull(loopingChapterIndex + 1)?.timeMs ?: durationMs
            if (positionMs < ch.timeMs - 1500L || positionMs > nextTime + 1500L) {
                loopingChapterIndex = -1
            }
        }
        if (loopingBookmarkId != null) {
            val curBm = bookmarks.firstOrNull { it.id == loopingBookmarkId }
            if (curBm != null) {
                val sorted = bookmarks.sortedBy { it.positionMs }
                val idx = sorted.indexOfFirst { it.id == loopingBookmarkId }
                val nextTime = if (idx != -1 && idx < sorted.size - 1) sorted[idx + 1].positionMs else durationMs
                if (positionMs < curBm.positionMs - 1500L || positionMs > nextTime + 1500L) {
                    loopingBookmarkId = null
                }
            } else {
                loopingBookmarkId = null
            }
        }
        if (wasPlayingBeforeScrub) {
            resumeFromScrub()
            wasPlayingBeforeScrub = false
        }
    }

    fun seekBy(deltaMs: Long, exact: Boolean = false) {
        val target = (positionMs + deltaMs).coerceIn(0L, durationMs)
        positionMs = target
        if (isCasting) {
            onCastSeek?.invoke(target / 1000.0)
        } else {
            MPVLib.command(arrayOf("seek", (deltaMs / 1000.0).toString(), "relative"))
        }
        if (exact) {
            triggerSeekHaptic()
        }
    }

    var onNextVideo: ((currentPosMs: Long, durationMs: Long) -> Unit)? = null
    var onPreviousVideo: ((currentPosMs: Long, durationMs: Long) -> Unit)? = null
    var onNextFolderVideo: ((currentPosMs: Long, durationMs: Long) -> Unit)? = null
    var onPreviousFolderVideo: ((currentPosMs: Long, durationMs: Long) -> Unit)? = null
    var onAutoplayNextChanged: ((Boolean) -> Unit)? = null

    fun jumpChapter(forward: Boolean) {
        if (loopingChapterIndex != -1) {
            loopingChapterIndex = -1
        }
        if (loopingBookmarkId != null) {
            loopingBookmarkId = null
        }
        if (chapters.isNotEmpty()) {
            val target = if (forward) {
                chapters.firstOrNull { it.timeMs > positionMs + 1000 }?.timeMs
            } else {
                chapters.lastOrNull { it.timeMs < positionMs - 1500 }?.timeMs
            }
            if (target != null) {
                positionMs = target
                if (isCasting) {
                    onCastSeek?.invoke(target / 1000.0)
                } else {
                    MPVLib.command(arrayOf("seek", (target / 1000.0).toString(), "absolute+exact"))
                }
                return
            }
        }
        if (forward) {
            onNextVideo?.invoke(positionMs, durationMs)
        } else {
            onPreviousVideo?.invoke(positionMs, durationMs)
        }
    }

    fun cycleLoop() {
        loopState = when (loopState) {
            LoopState.OFF -> LoopState.PLAYLIST
            LoopState.PLAYLIST -> LoopState.SINGLE
            LoopState.SINGLE -> LoopState.OFF
        }
        MPVLib.setPropertyString("loop-file", if (loopState == LoopState.SINGLE) "inf" else "no")
    }

    var isShuffleOn by mutableStateOf(false)

    fun toggleShuffle() {
        isShuffleOn = !isShuffleOn
        if (isShuffleOn) {
            MPVLib.command(arrayOf("playlist-shuffle"))
        } else {
            MPVLib.command(arrayOf("playlist-unshuffle"))
        }
        showToast(if (isShuffleOn) "Shuffle: On" else "Shuffle: Off")
    }

    private val speedSteps = listOf(1f, 1.25f, 1.5f, 2f, 3f, 0.5f)
    fun cycleSpeed() {
        val idx = speedSteps.indexOf(playbackSpeed).let { if (it < 0) 0 else it }
        playbackSpeed = speedSteps[(idx + 1) % speedSteps.size]
        MPVLib.setPropertyDouble("speed", playbackSpeed.toDouble())
    }

    fun toggleMute() {
        isMuted = !isMuted
        MPVLib.setPropertyBoolean("mute", isMuted)
    }

    // Immutable UDF Snapshots for fine-grained recomposition isolation
    fun progressSnapshot(): PlaybackProgressSnapshot = PlaybackProgressSnapshot(positionMs, durationMs, progress)
    fun videoAdjustmentSnapshot(): VideoAdjustmentSnapshot = videoEngine.toSnapshot()
    fun audioEqSnapshot(): AudioEqSnapshot = audioEngine.toSnapshot()
    fun subtitleSnapshot(): SubtitleSnapshot = trackEngine.toSnapshot()
}

@Composable
fun rememberPlayerState(
    videoTitle: String,
    videoPath: String?,
    initialPositionMs: Long,
    initialSettings: com.freedom.player.core.data.AppSettings? = null,
    initialOrientation: PlayerOrientationMode = PlayerOrientationMode.LANDSCAPE
): PlayerState {
    return remember(videoPath) { PlayerState(videoTitle, videoPath, initialPositionMs, initialSettings, initialOrientation) }
}
